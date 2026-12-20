package com.valier.magic.fae.bower;

import java.util.PriorityQueue;
import java.util.function.Predicate;

import com.valier.magic.perf.MagicScheduler;

/**
 * A world's bookings: block positions and the world time each is due, earliest first (the 2.x Valier Core's
 * {@code BookingClock}, kept small here as 1.x has no core library). Server thread only.
 */
final class BookingQueue {

    static final class Booking implements Comparable<Booking> {

        final long due;
        final int x, y, z;

        Booking(long due, int x, int y, int z) {
            this.due = due;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public int compareTo(Booking o) {
            return Long.compare(due, o.due);
        }
    }

    private final PriorityQueue<Booking> q = new PriorityQueue<>();

    /** Ticks from {@code now} until {@code due}, at least 1 and within an int. */
    static int delay(long due, long now) {
        return (int) Math.max(1L, Math.min(Integer.MAX_VALUE, due - now));
    }

    void book(long due, int x, int y, int z) {
        q.add(new Booking(due, x, y, z));
    }

    int size() {
        return q.size();
    }

    boolean hasDue(long now) {
        Booking b = q.peek();
        return b != null && b.due <= now;
    }

    Booking poll() {
        return q.poll();
    }

    /** Ticks until the next booking, or {@link MagicScheduler#SLEEP} when there is none. */
    int nextDelay(long now) {
        Booking b = q.peek();
        return b == null ? MagicScheduler.SLEEP : delay(b.due, now);
    }

    /** Drops every booking {@code keep} refuses; how many went. */
    int compact(Predicate<Booking> keep) {
        int before = q.size();
        q.removeIf(b -> !keep.test(b));
        return before - q.size();
    }
}
