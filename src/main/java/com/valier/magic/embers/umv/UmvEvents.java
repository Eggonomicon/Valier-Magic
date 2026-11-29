package com.valier.magic.embers.umv;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.WorldEvent;

import com.valier.magic.embers.EmbersModule;
import com.valier.magic.perf.Cost;
import com.valier.magic.socket.SocketEvents;
import com.valier.magic.socket.SocketHosts;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The UMV hooks the socket events don't have: the Rune of Before turning a death into a rewind, Worldline's cut of a
 * blow (once a blow, not once a piece), and the few delayed effects (the Rune of After's echo, Hindsight's healing),
 * run at the end of a server tick when due. Registered on the Forge bus and the FML bus (ticks). Costs nothing while
 * no delayed effect is waiting.
 */
public final class UmvEvents {

    public static final UmvEvents INSTANCE = new UmvEvents();

    private UmvEvents() {}

    /** Most delayed effects waiting at once; the oldest is dropped past it. */
    public static final int MAX_TASKS = 512;

    private static final class Task {

        final World w;
        final long due;
        final Runnable r;

        Task(World w, long due, Runnable r) {
            this.w = w;
            this.due = due;
            this.r = r;
        }
    }

    private static final List<Task> TASKS = new ArrayList<>();

    /** Runs {@code r} on the server {@code ticks} world ticks from now (at the end of a server tick). */
    public static void later(World w, int ticks, Runnable r) {
        if (w == null || w.isRemote || r == null) return;
        if (TASKS.size() >= MAX_TASKS) TASKS.remove(0);
        TASKS.add(new Task(w, w.getTotalWorldTime() + Math.max(1, ticks), r));
    }

    /** Delayed effects waiting (self-tests). */
    public static int pending() {
        return TASKS.size();
    }

    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || TASKS.isEmpty()) return;
        long t0 = Cost.start();
        List<Task> due = null;
        for (Iterator<Task> it = TASKS.iterator(); it.hasNext();) {
            Task t = it.next();
            if (t.w.getTotalWorldTime() < t.due) continue;
            it.remove();
            if (due == null) due = new ArrayList<>();
            due.add(t);
        }
        if (due != null) for (Task t : due) {
            try {
                t.r.run();
            } catch (RuntimeException ex) {
                EmbersModule.LOG.warn("Embers UMV: a delayed effect failed", ex);
            }
        }
        Cost.add("Sockets", t0);
    }

    @SubscribeEvent
    public void worldUnload(WorldEvent.Unload e) {
        TASKS.removeIf(t -> t.w == e.world);
    }

    // ---- the Rune of Before

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onDeath(LivingDeathEvent e) {
        if (e.isCanceled() || !(e.entityLiving instanceof EntityPlayer p) || p.worldObj.isRemote) return;
        if (before(p, e.source)) e.setCanceled(true);
    }

    /** True if a worn Rune of Before wound the player back from {@code s} (self-tests call it directly). */
    public static boolean before(EntityPlayer p, DamageSource s) {
        if (UmvContent.beforeType == null) return false;
        double best = 0;
        ItemStack host = null;
        for (ItemStack armour : p.inventory.armorInventory) {
            if (!SocketHosts.hasHeat(armour) || !SocketHosts.socketsWork(armour)) continue;
            Double pw = SocketHosts.powerByType(armour)
                .get(UmvContent.beforeType);
            if (pw != null && pw > best) {
                best = pw;
                host = armour;
            }
        }
        return host != null && UmvContent.BEFORE.rewind(p, host, s, best);
    }

    // ---- Worldline: once a blow

    @SubscribeEvent(priority = EventPriority.LOW)
    public void hurt(LivingHurtEvent e) {
        if (SocketEvents.busy() || e.ammount <= 0 || !(e.entityLiving instanceof EntityPlayer p) || p.worldObj.isRemote)
            return;
        if (UmvEffects.Worldline.active(p)) e.ammount = UmvEffects.Worldline.cut(e.ammount);
    }
}
