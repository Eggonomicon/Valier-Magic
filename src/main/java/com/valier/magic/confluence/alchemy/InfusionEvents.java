package com.valier.magic.confluence.alchemy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.perf.Cost;
import com.valier.magic.socket.SocketEffect;
import com.valier.magic.socket.SocketEvents;
import com.valier.magic.socket.SocketHosts;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Runs infusions: gear infusions through their tool traits' {@link SocketEffect} hooks (mining speed, drops, damage
 * dealt with the item in hand, damage taken wearing it, once a second), and self-infusions once a second and on damage
 * taken. An item with no {@code ValierInfusions} tag costs one NBT lookup. Registered on the Forge and FML buses.
 */
public final class InfusionEvents {

    public static final InfusionEvents INSTANCE = new InfusionEvents();
    /** Self-tests: hooks run. */
    public static long ran;

    private InfusionEvents() {}

    /** An infusion's effect and power on a host. */
    static final class Active {

        final SocketEffect effect;
        final double power;

        Active(SocketEffect effect, double power) {
            this.effect = effect;
            this.power = power;
        }
    }

    static List<Active> actives(ItemStack s) {
        if (s == null || !s.hasTagCompound()
            || !s.getTagCompound()
                .hasKey(Infusions.TAG))
            return java.util.Collections.emptyList();
        List<Map.Entry<String, Integer>> on = Infusions.on(s);
        List<Active> r = new ArrayList<>(on.size());
        int host = SocketHosts.hostTier(s);
        for (Map.Entry<String, Integer> e : on) {
            SocketEffect fx = ToolTraits.effect(e.getKey());
            if (fx != null) r.add(new Active(fx, ToolTraits.power(e.getValue(), host)));
        }
        return r;
    }

    @SubscribeEvent
    public void breakSpeed(PlayerEvent.BreakSpeed e) {
        ItemStack held = e.entityPlayer.getCurrentEquippedItem();
        List<Active> act = actives(held);
        if (act.isEmpty()) return;
        float speed = e.newSpeed;
        for (Active a : act) speed = a.effect.breakSpeed(e.entityPlayer, held, e.block, e.metadata, speed, a.power);
        e.newSpeed = speed;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void harvest(BlockEvent.HarvestDropsEvent e) {
        EntityPlayer p = e.harvester;
        if (p == null || e.world.isRemote) return;
        ItemStack held = p.getCurrentEquippedItem();
        List<Active> act = actives(held);
        if (act.isEmpty()) return;
        for (Active a : act) a.effect.harvest(p, held, e, a.power);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void hurt(LivingHurtEvent e) {
        if (SocketEvents.busy() || e.entityLiving.worldObj.isRemote) return;
        long t0 = Cost.start();
        if (e.source.getEntity() instanceof EntityPlayer p && e.source.getSourceOfDamage() == p) {
            ItemStack held = p.getCurrentEquippedItem();
            float dmg = e.ammount;
            for (Active a : actives(held)) {
                dmg = a.effect.attack(p, held, e.entityLiving, dmg, a.power);
                ran++;
            }
            e.ammount = dmg;
        }
        if (e.entityLiving instanceof EntityPlayer p) {
            float dmg = e.ammount;
            for (ItemStack armour : p.inventory.armorInventory) for (Active a : actives(armour)) {
                dmg = a.effect.defend(p, armour, e.source, dmg, a.power);
                ran++;
            }
            for (String id : Infusions.selfOf(p)) {
                Infusions.Infusion inf = Infusions.get(id);
                if (inf != null && inf.effect != null) dmg = inf.effect.hurt(p, e.source, dmg);
            }
            if (dmg <= 0) e.setCanceled(true);
            else e.ammount = dmg;
        }
        Cost.add("Infusions", t0);
    }

    /** Once a second per player, spread over the second by entity id. */
    @SubscribeEvent
    public void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.worldObj.isRemote
            || (e.player.ticksExisted + e.player.getEntityId()) % 20 != 0) return;
        tick(e.player);
    }

    /** One pass over a player's infused gear and self-infusions (also called by the self-tests). */
    public static void tick(EntityPlayer p) {
        long t0 = Cost.start();
        ItemStack held = p.getCurrentEquippedItem();
        for (Active a : actives(held)) {
            a.effect.tick(p, held, false, a.power);
            ran++;
        }
        for (ItemStack armour : p.inventory.armorInventory) for (Active a : actives(armour)) {
            a.effect.tick(p, armour, true, a.power);
            ran++;
        }
        for (String id : Infusions.selfOf(p)) {
            Infusions.Infusion inf = Infusions.get(id);
            if (inf != null && inf.effect != null) {
                inf.effect.tick(p);
                ran++;
            }
        }
        Cost.add("Infusions", t0);
    }

    /** Player's computer: "Infused: Keen II, Hallowed I". */
    @SubscribeEvent
    public void tooltip(ItemTooltipEvent e) {
        List<Map.Entry<String, Integer>> on = Infusions.on(e.itemStack);
        if (on.isEmpty()) return;
        StringBuilder b = new StringBuilder();
        for (Map.Entry<String, Integer> x : on) {
            if (b.length() > 0) b.append(", ");
            b.append(ToolTraits.name(x.getKey()))
                .append(' ')
                .append(roman(x.getValue()));
        }
        e.toolTip.add(
            EnumChatFormatting.LIGHT_PURPLE
                + StatCollector.translateToLocalFormatted("valiermagic.infusion.tooltip", b));
    }

    static String roman(int n) {
        String[] r = { "", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X" };
        return n >= 0 && n < r.length ? r[n] : Integer.toString(n);
    }
}
