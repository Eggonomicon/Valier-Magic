package com.valier.magic.forgecraft;

import java.util.ArrayDeque;
import java.util.IdentityHashMap;
import java.util.Map;

import io.netty.buffer.ByteBuf;

/** Wire grammar and a bounded, connection-scoped handoff. No world, player, packet or buffer in the queue. */
final class RegaliaInput<K> {

    static final int ACTIONS = 8, MASK = 0xF0, BUDGET = 32;

    static boolean validAction(int n) {
        return n >= 0 && n < ACTIONS;
    }

    static int decode(ByteBuf data) {
        // FML hands the payload to the channel. Neither retain it nor change its reader index.
        return data != null && data.readableBytes() == 1 ? data.getUnsignedByte(data.readerIndex()) : -1;
    }

    static final class Order<K> {

        final K connection;
        final int action;

        Order(K connection, int action) {
            this.connection = connection;
            this.action = action;
        }
    }

    private static final class Session<K> {

        Order<K> pending;
        long nextInput, nextInspect;
    }

    private final Map<K, Session<K>> sessions = new IdentityHashMap<>();
    private final ArrayDeque<Order<K>> queue = new ArrayDeque<>();
    private long tick;

    // Only the login hook can create a slot. A late packet cannot resurrect a logged-out connection.
    synchronized void open(K connection) {
        if (connection != null && !sessions.containsKey(connection)) sessions.put(connection, new Session<>());
    }

    synchronized void invalidate(K connection) {
        Session<K> s = sessions.get(connection);
        if (s != null && s.pending != null) {
            queue.remove(s.pending);
            s.pending = null;
        }
    }

    synchronized void close(K connection) {
        invalidate(connection);
        sessions.remove(connection);
    }

    synchronized void clear() {
        queue.clear();
        sessions.clear();
        tick = 0;
    }

    synchronized boolean offer(K connection, int action) {
        if (!validAction(action)) return false;
        Session<K> s = sessions.get(connection);
        if (s == null || s.pending != null || tick < s.nextInput || action == 3 && tick < s.nextInspect) return false;
        s.pending = new Order<>(connection, action);
        queue.addLast(s.pending);
        return true;
    }

    synchronized int beginTick() {
        tick++;
        return Math.min(BUDGET, queue.size());
    }

    synchronized Order<K> poll() {
        Order<K> order = queue.pollFirst();
        if (order != null) {
            Session<K> s = sessions.get(order.connection);
            s.pending = null;
            s.nextInput = tick + 3; // next dispatch at least four server ticks later
            if (order.action == 3) s.nextInspect = tick + 19;
        }
        return order;
    }

    /** Prediction only. A late disconnect or packet from a different server cannot change the current mask. */
    static final class Mirror<K> {

        private K active;
        private volatile int flags = -1;

        synchronized void connect(K connection) {
            flags = -1;
            active = connection;
        }

        synchronized void disconnect(K connection) {
            if (active == connection) connect(null);
        }

        synchronized void accept(K connection, int mask) {
            if (active != null && active == connection && (mask & ~MASK) == 0) flags = mask;
        }

        int mask() {
            return flags & MASK; // unknown (-1) disables all predictions
        }

        boolean ready() {
            return flags >= 0;
        }
    }
}
