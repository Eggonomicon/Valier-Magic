package com.valier.magic.codex.client;

import java.util.ArrayList;
import java.util.List;

import com.valier.magic.codex.Research;

/**
 * Research just completed, waiting to be shown as a toast ("Research complete") at the top right; drawn by
 * {@link CodexClient}. Plain data: safe to touch on any side.
 */
public final class ResearchToasts {

    /** How long a toast stays, in ms; one at a time, the next after it. */
    static final long SHOW = 4000;
    static final List<Research> QUEUE = new ArrayList<>();
    static Research current;
    static long since;

    private ResearchToasts() {}

    public static synchronized void add(Research r) {
        QUEUE.add(r);
    }

    /** The toast to show now and how far along it is (0..1), or null. */
    static synchronized Research now(long ms) {
        if (current != null && ms - since > SHOW) current = null;
        if (current == null && !QUEUE.isEmpty()) {
            current = QUEUE.remove(0);
            since = ms;
            CodexClient.playToastSound();
        }
        return current;
    }

    static float progress(long ms) {
        return Math.min(1F, (ms - since) / (float) SHOW);
    }
}
