package com.valier.magic.embers.ev;

import java.util.Map;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.perf.Cost;
import com.valier.magic.socket.SocketHosts;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;

/**
 * The EV hooks the socket events don't have: the Intelligent Apparatus's Xp (blocks and kills with the host in hand),
 * the Ashen set's fire immunity, and taking the Rune of Stillness's resistance off when nothing renews it. Registered
 * on both buses; each handler looks only at the item or player involved.
 */
public final class EvEvents {

    public static final EvEvents INSTANCE = new EvEvents();
    private static java.lang.reflect.Field xpField;

    private EvEvents() {}

    /** The Intelligent Apparatus's power in this host, or 0. */
    static double apparatus(ItemStack held) {
        if (held == null || EvContent.intelligentApparatusType == null || !SocketHosts.hasHeat(held)) return 0;
        Double p = SocketHosts.powerByType(held)
            .get(EvContent.intelligentApparatusType);
        return p == null ? 0 : p;
    }

    /** Blocks broken with the host give more Xp. */
    @SubscribeEvent(priority = EventPriority.LOW)
    public void onBreak(BlockEvent.BreakEvent e) {
        if (e.isCanceled() || e.getPlayer() == null || e.world.isRemote || e.getExpToDrop() <= 0) return;
        double p = apparatus(
            e.getPlayer()
                .getCurrentEquippedItem());
        if (p <= 0) return;
        e.setExpToDrop(e.getExpToDrop() + (int) Math.round(e.getExpToDrop() * EvEffects.IntelligentApparatus.bonus(p)));
    }

    /** Creatures killed with the host drop more Xp; returns the extra Xp dropped (self-tests call it directly). */
    @SubscribeEvent(priority = EventPriority.LOW)
    public void onDeath(LivingDeathEvent e) {
        if (e.isCanceled() || e.entityLiving.worldObj.isRemote) return;
        if (e.source.getEntity() instanceof EntityPlayer p) killBonus(p, e.entityLiving);
    }

    public static int killBonus(EntityPlayer p, EntityLivingBase dead) {
        if (!(dead instanceof EntityLiving l) || dead instanceof EntityPlayer) return 0;
        double power = apparatus(p.getCurrentEquippedItem());
        if (power <= 0) return 0;
        int base;
        try {
            if (xpField == null)
                xpField = ReflectionHelper.findField(EntityLiving.class, "experienceValue", "field_70728_aV");
            base = xpField.getInt(l);
        } catch (Exception ex) {
            base = 0;
        }
        int extra = (int) Math.round(base * EvEffects.IntelligentApparatus.bonus(power));
        if (extra <= 0) return 0;
        dead.worldObj.spawnEntityInWorld(new EntityXPOrb(dead.worldObj, dead.posX, dead.posY + 0.5, dead.posZ, extra));
        return extra;
    }

    /** The full Ashen set: fire and lava can't hurt you. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onAttack(LivingAttackEvent e) {
        if (e.entityLiving instanceof EntityPlayer p && !p.worldObj.isRemote && fireImmune(p, e.source))
            e.setCanceled(true);
    }

    public static boolean fireImmune(EntityPlayer p, DamageSource s) {
        return s != null && s.isFireDamage() && ItemAshenArmor.fullSet(p);
    }

    /** Once a second per player: the Ashen set puts you out; an unrenewed Stillness resistance comes off. */
    @SubscribeEvent
    public void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.worldObj.isRemote
            || (e.player.ticksExisted + e.player.getEntityId()) % 20 != 10) return;
        long t0 = Cost.start();
        if (e.player.isBurning() && ItemAshenArmor.fullSet(e.player)) e.player.extinguish();
        expire(e.player.worldObj.getTotalWorldTime());
        Cost.add("Sockets", t0);
    }

    static void expire(long now) {
        Map<EntityPlayer, Long> ex = EvContent.STILLNESS.expires;
        if (ex.isEmpty()) return;
        java.util.List<EntityPlayer> done = new java.util.ArrayList<>();
        for (Map.Entry<EntityPlayer, Long> en : ex.entrySet())
            if (en.getValue() < now && en.getKey() != null) done.add(en.getKey());
        for (EntityPlayer p : done) EvContent.STILLNESS.clear(p);
    }
}
