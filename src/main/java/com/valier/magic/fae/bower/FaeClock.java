package com.valier.magic.fae.bower;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.event.world.ChunkEvent;
import net.minecraftforge.event.world.WorldEvent;

import com.valier.magic.fae.FaeConfig;
import com.valier.magic.perf.MagicScheduler;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * The one clock every Fairy Bower of a world shares (the design: "a Bower never ticks; one worker wakes once a cycle").
 * A Bower books its next moment (its next cycle, about 27 s on); the clock is a single {@link MagicScheduler} worker
 * per
 * world that sleeps until the next booked moment, then handles at most {@link FaeConfig#clockBowersPerTick} Bowers and
 * {@link FaeConfig#clockBudgetMs} a tick (the rest the next tick). An empty Bower books nothing. Bookings of chunks
 * that unload are skipped when due (never loading a chunk); a chunk that loads books its Bowers again, and each catches
 * up on the cycles it missed. Modelled on Verdance's growth clock.
 */
public final class FaeClock implements MagicScheduler.Worker {

    /** A Bower (or, later, a Fairy Ring or the Grand Court) on the clock. */
    public interface Clocked {

        /** The moment (world time) this tile booked, or 0: older bookings for it are skipped. */
        long clockDue();

        void setClockDue(long due);

        /** Its moment came: work, then return the next moment to book, or 0 for none. */
        long onClock(long now);

        /** Its chunk loaded: the moment to book for catching up, or 0. */
        default long onChunkLoad(long now) {
            return now + 1;
        }
    }

    private static final Map<World, FaeClock> CLOCKS = new WeakHashMap<>();
    public static final Events EVENTS = new Events();

    /** For the self-tests and {@code /vmagic cost}: moments handled, and bookings skipped as stale. */
    public static long handled, stale;
    private static long budgetTick = -1, budgetStart;
    private static int budget;

    private final World world;
    private final BookingQueue queue = new BookingQueue();
    int superseded;

    private FaeClock(World w) {
        this.world = w;
    }

    public static FaeClock of(World w) {
        return CLOCKS.computeIfAbsent(w, FaeClock::new);
    }

    /** Books {@code te}'s next moment (world time); 0 or less books nothing. Server only. */
    public static void book(TileEntity te, long due) {
        World w = te.getWorldObj();
        if (w == null || w.isRemote || !(te instanceof Clocked c)) return;
        FaeClock clock = of(w);
        if (due <= 0) {
            if (c.clockDue() != 0) clock.superseded++;
            c.setClockDue(0);
            return;
        }
        if (c.clockDue() == due) return;
        if (c.clockDue() != 0 && ++clock.superseded > Math.max(1024, clock.queue.size() / 2)) clock.compact();
        c.setClockDue(due);
        clock.queue.book(due, te.xCoord, te.yCoord, te.zCoord);
        long now = w.getTotalWorldTime();
        MagicScheduler.INSTANCE.soon(w, clock, BookingQueue.delay(due, now));
    }

    /** Drops stale bookings in one pass, when replaced ones make up half the queue. */
    public void compact() {
        stale += queue.compact(b -> {
            if (!world.blockExists(b.x, b.y, b.z)) return false;
            return world.getTileEntity(b.x, b.y, b.z) instanceof Clocked c && c.clockDue() == b.due;
        });
        superseded = 0;
    }

    public int pending() {
        return queue.size();
    }

    @Override
    public int work(long tick) {
        long now = world.getTotalWorldTime();
        if (budgetTick != tick) {
            budgetTick = tick;
            budget = FaeConfig.clockBowersPerTick;
            budgetStart = System.nanoTime();
        }
        long maxNanos = (long) (FaeConfig.clockBudgetMs * 1_000_000);
        while (queue.hasDue(now)) {
            if (budget-- <= 0) return 1;
            if ((budget & 3) == 0 && System.nanoTime() - budgetStart > maxNanos) return 1;
            BookingQueue.Booking b = queue.poll();
            if (!world.blockExists(b.x, b.y, b.z)) {
                stale++;
                continue;
            }
            TileEntity te = world.getTileEntity(b.x, b.y, b.z);
            if (!(te instanceof Clocked c) || c.clockDue() != b.due) {
                stale++;
                continue;
            }
            c.setClockDue(0);
            handled++;
            long next = c.onClock(now);
            if (next > 0 && c.clockDue() == 0) {
                if (next <= now) next = now + 1;
                c.setClockDue(next);
                queue.book(next, b.x, b.y, b.z);
            }
        }
        return queue.nextDelay(now);
    }

    @Override
    public boolean isWorkerValid() {
        return true;
    }

    @Override
    public String costPart() {
        return "Fairy Bowers";
    }

    /** Public for Forge's event bus. */
    public static final class Events {

        @SubscribeEvent
        public void onChunkLoad(ChunkEvent.Load e) {
            World w = e.world;
            if (w == null || w.isRemote) return;
            Chunk c = e.getChunk();
            if (c.chunkTileEntityMap.isEmpty()) return;
            long now = w.getTotalWorldTime();
            for (Object o : c.chunkTileEntityMap.values()) {
                if (!(o instanceof Clocked cl)) continue;
                TileEntity te = (TileEntity) o;
                if (te.getWorldObj() == null) te.setWorldObj(w);
                book(te, cl.onChunkLoad(now));
            }
        }

        @SubscribeEvent
        public void onWorldUnload(WorldEvent.Unload e) {
            CLOCKS.remove(e.world);
        }
    }
}
