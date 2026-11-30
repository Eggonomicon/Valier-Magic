package com.valier.magic.perf;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.WeakHashMap;

import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.event.world.WorldEvent;

import com.valier.magic.ValierMagic;
import com.valier.magic.config.MagicConfig;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * One bounded loop for every Valier Magic machine, as Valier's own blocks do it: machines don't tick (their tile
 * entities return {@code canUpdate() false} on the server); they are {@link Worker}s that say when they next have work,
 * or
 * sleep until something {@link #wake wakes} them (an item put in, ember arriving, a neighbour changing). At the end of
 * each
 * server tick the due workers run within a time budget ({@code perf.budgetMs}); what doesn't fit runs next tick. Idle
 * machines cost nothing.
 */
public final class MagicScheduler {

    public static final MagicScheduler INSTANCE = new MagicScheduler();
    /** Returned by {@link Worker#work} to sleep until {@link #wake}. */
    public static final int SLEEP = -1;

    public interface Worker {

        /**
         * Does the work that is due. Returns how many ticks until it should run again (1 or more), or {@link #SLEEP} to
         * wait until something calls {@link MagicScheduler#wake}.
         */
        int work(long now);

        /** False once it is gone (its tile entity invalid): it is dropped. */
        boolean isWorkerValid();

        /** For {@code /vmagic cost}: which part this counts toward (e.g. "Embers machines"). */
        default String costPart() {
            return "Machines";
        }
    }

    private static final class Entry implements Comparable<Entry> {

        final Worker w;
        long due;
        long seq;

        /** True while the entry is in the due queue (never twice; its due time only changes outside it). */
        boolean queued;

        Entry(Worker w) {
            this.w = w;
        }

        @Override
        public int compareTo(Entry o) {
            int c = Long.compare(due, o.due);
            return c != 0 ? c : Long.compare(seq, o.seq);
        }
    }

    private static final class Queue {

        final PriorityQueue<Entry> due = new PriorityQueue<>();
        final Map<Worker, Entry> all = new IdentityHashMap<>();
    }

    private final Map<World, Queue> queues = new WeakHashMap<>();
    private long tick, seq;
    public long calls, lastTickNanos, maxTickNanos, slipped;
    /**
     * The last tick's slowest single machine call (ns) and that machine's class, and its number of calls: a long tick
     * made of one slow call is our work; one made of many short calls is the budget's to cap.
     */
    public long lastWorstCallNanos;
    public String lastWorstCall = "";
    public int lastTickCalls;
    /**
     * Only while a perf self-test asks (off otherwise, so it costs a live server nothing): the garbage collector's
     * pause time (ms, as the JVM counts it) that fell inside the last tick's loop.
     */
    public boolean detail;
    public long lastTickGcMs;

    private MagicScheduler() {}

    private Queue q(World w) {
        return queues.computeIfAbsent(w, k -> new Queue());
    }

    /** Runs the worker {@code delay} ticks from now (at least 1), replacing any earlier plan. Server only. */
    public void schedule(World w, Worker k, int delay) {
        if (w == null || w.isRemote) return;
        Queue q = q(w);
        Entry e = q.all.get(k);
        if (e == null) {
            e = new Entry(k);
            q.all.put(k, e);
        } else if (e.queued) q.due.remove(e);
        e.due = tick + Math.max(1, delay);
        e.seq = seq++;
        q.due.add(e);
        e.queued = true;
    }

    /** Makes a sleeping (or later) worker run next tick. Cheap when it is already due sooner. Server only. */
    public void wake(World w, Worker k) {
        if (w == null || w.isRemote) return;
        Queue q = queues.get(w);
        Entry e = q == null ? null : q.all.get(k);
        if (e != null && e.queued && e.due <= tick + 1) return;
        schedule(w, k, 1);
    }

    /** Runs the worker within {@code delay} ticks: keeps an earlier plan, otherwise brings it forward. Server only. */
    public void soon(World w, Worker k, int delay) {
        if (w == null || w.isRemote) return;
        Queue q = queues.get(w);
        Entry e = q == null ? null : q.all.get(k);
        if (e != null && e.queued && e.due <= tick + Math.max(1, delay)) return;
        schedule(w, k, delay);
    }

    public void remove(World w, Worker k) {
        Queue q = queues.get(w);
        if (q == null) return;
        Entry e = q.all.remove(k);
        if (e != null && e.queued) {
            q.due.remove(e);
            e.queued = false;
        }
    }

    public boolean isScheduled(World w, Worker k) {
        Queue q = queues.get(w);
        Entry e = q == null ? null : q.all.get(k);
        return e != null && e.queued;
    }

    public int workers(World w) {
        Queue q = queues.get(w);
        return q == null ? 0 : q.all.size();
    }

    public int pending(World w) {
        Queue q = queues.get(w);
        return q == null ? 0 : q.due.size();
    }

    public void clear() {
        queues.clear();
    }

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        tick++;
        if (queues.isEmpty()) return;
        long start = System.nanoTime(), budget = (long) (MagicConfig.perfBudgetMs * 1_000_000L);
        long gc0 = detail ? gcPauseMs() : 0;
        long worst = 0;
        String worstName = "";
        int n = 0;
        for (WorldServer w : DimensionManager.getWorlds()) {
            Queue q = queues.get(w);
            if (q == null) continue;
            while (!q.due.isEmpty() && q.due.peek().due <= tick) {
                if (System.nanoTime() - start > budget) {
                    slipped++;
                    break;
                }
                Entry en = q.due.poll();
                en.queued = false;
                if (!en.w.isWorkerValid()) {
                    q.all.remove(en.w);
                    continue;
                }
                long t0 = System.nanoTime();
                int next;
                try {
                    next = en.w.work(tick);
                } catch (Throwable t) {
                    ValierMagic.LOG.error("Valier Magic machine failed; it sleeps until woken", t);
                    next = SLEEP;
                }
                calls++;
                n++;
                long took = System.nanoTime() - t0;
                if (took > worst) {
                    worst = took;
                    worstName = en.w.getClass()
                        .getSimpleName();
                }
                Cost.add(en.w.costPart(), t0);
                if (en.queued) {
                    // the worker planned a run itself while it worked (wake, soon, schedule): keep the earlier one
                    if (next > 0 && tick + next < en.due) {
                        q.due.remove(en);
                        en.due = tick + next;
                        en.seq = seq++;
                        q.due.add(en);
                    }
                } else if (next > 0) {
                    en.due = tick + next;
                    en.seq = seq++;
                    q.due.add(en);
                    en.queued = true;
                }
            }
        }
        lastTickNanos = System.nanoTime() - start;
        if (lastTickNanos > maxTickNanos) maxTickNanos = lastTickNanos;
        lastWorstCallNanos = worst;
        lastWorstCall = worstName;
        lastTickCalls = n;
        lastTickGcMs = detail ? gcPauseMs() - gc0 : 0;
    }

    private static List<GarbageCollectorMXBean> pauseBeans;

    /**
     * The collectors' pause time so far (ms). ZGC and Shenandoah report their concurrent cycles apart from their
     * pauses ("ZGC Minor Pauses"); only the pauses stop the server thread, so only they are counted when present.
     */
    static long gcPauseMs() {
        if (pauseBeans == null) {
            List<GarbageCollectorMXBean> all = ManagementFactory.getGarbageCollectorMXBeans(),
                pauses = new ArrayList<>();
            for (GarbageCollectorMXBean b : all) if (b.getName()
                .contains("Pauses")) pauses.add(b);
            pauseBeans = pauses.isEmpty() ? all : pauses;
        }
        long t = 0;
        for (GarbageCollectorMXBean b : pauseBeans) t += Math.max(0, b.getCollectionTime());
        return t;
    }

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload e) {
        queues.remove(e.world);
    }

    /** The scheduler's own tick counter (for workers that keep clocks). */
    public long now() {
        return tick;
    }
}
