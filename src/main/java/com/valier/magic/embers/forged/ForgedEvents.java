package com.valier.magic.embers.forged;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.codex.Codex;
import com.valier.magic.perf.Cost;
import com.valier.magic.socket.SocketEvents;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Where forged tools' traits run: the same Forge events as the socket framework ({@link SocketEvents}), each looking
 * only at the held item and doing nothing for anything that isn't a working forged tool, so other items are never
 * touched and sockets keep running from {@link SocketEvents} as on any host. A trait runs with its total power, as a
 * socketed type does. Registered on the Forge bus and the FML bus (ticks, pick-ups).
 */
public final class ForgedEvents {

    public static final ForgedEvents INSTANCE = new ForgedEvents();
    /** Self-tests: trait hook calls made. */
    public static long calls;

    private ForgedEvents() {}

    /** The traits of a working forged tool, or an empty list. */
    static List<ToolStats.Active> traits(ItemStack held) {
        if (!ForgedTools.isTool(held) || ForgedTools.isBroken(held)) return java.util.Collections.emptyList();
        return ForgedTools.stats(held).actives;
    }

    @SubscribeEvent
    public void breakSpeed(PlayerEvent.BreakSpeed e) {
        ItemStack held = e.entityPlayer.getCurrentEquippedItem();
        List<ToolStats.Active> act = traits(held);
        if (act.isEmpty()) return;
        float speed = e.newSpeed;
        for (ToolStats.Active a : act)
            speed = a.effect.breakSpeed(e.entityPlayer, held, e.block, e.metadata, speed, a.power);
        e.newSpeed = speed;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void harvest(BlockEvent.HarvestDropsEvent e) {
        EntityPlayer p = e.harvester;
        if (p == null || e.world.isRemote) return;
        ItemStack held = p.getCurrentEquippedItem();
        List<ToolStats.Active> act = traits(held);
        if (act.isEmpty()) return;
        long t0 = Cost.start();
        for (ToolStats.Active a : act) {
            a.effect.harvest(p, held, e, a.power);
            calls++;
        }
        Cost.add("Sockets", t0);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void hurt(LivingHurtEvent e) {
        if (SocketEvents.busy() || e.entityLiving.worldObj.isRemote) return;
        if (!(e.source.getEntity() instanceof EntityPlayer p) || e.source.getSourceOfDamage() != p) return;
        ItemStack held = p.getCurrentEquippedItem();
        List<ToolStats.Active> act = traits(held);
        if (act.isEmpty()) return;
        long t0 = Cost.start();
        float dmg = e.ammount;
        for (ToolStats.Active a : act) {
            dmg = a.effect.attack(p, held, e.entityLiving, dmg, a.power);
            calls++;
        }
        e.ammount = dmg;
        Cost.add("Sockets", t0);
    }

    @SubscribeEvent
    public void use(PlayerInteractEvent e) {
        if (e.action != PlayerInteractEvent.Action.RIGHT_CLICK_AIR || e.entityPlayer.worldObj.isRemote) return;
        ItemStack held = e.entityPlayer.getCurrentEquippedItem();
        for (ToolStats.Active a : traits(held)) {
            a.effect.use(e.entityPlayer, held, a.power);
            calls++;
        }
    }

    /** Once a second per player, as the socket tick hook: the held forged tool's traits. */
    @SubscribeEvent
    public void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.worldObj.isRemote
            || (e.player.ticksExisted + e.player.getEntityId()) % 20 != 0) return;
        ItemStack held = e.player.getCurrentEquippedItem();
        for (ToolStats.Active a : traits(held)) {
            a.effect.tick(e.player, held, false, a.power);
            calls++;
        }
    }

    /** Picking up a part (from the Stamper's gap, a chest-less floor) counts as making one, for the research. */
    @SubscribeEvent
    public void pickUp(cpw.mods.fml.common.gameevent.PlayerEvent.ItemPickupEvent e) {
        ItemStack s = e.pickedUp == null ? null : e.pickedUp.getEntityItem();
        if (!ToolParts.isPartItem(s) || e.player.worldObj.isRemote) return;
        int k = ToolParts.kind(s);
        if (k >= 0) Codex.event(e.player, "embers.tool.part." + ToolParts.KIND_NAMES[k]);
    }
}
