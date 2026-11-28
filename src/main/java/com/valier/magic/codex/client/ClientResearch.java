package com.valier.magic.codex.client;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Research;

/**
 * The client's copy of its own player's done research, from the server ({@code ResearchMessage}, which arrives on the
 * network thread and is applied on the next client tick by {@link CodexClient}). New research shows a toast. Plain
 * data: safe to read on any side (empty on a server).
 */
public final class ClientResearch {

    public static final Set<String> done = new LinkedHashSet<>();
    /** The tab the map was last open on. */
    public static String lastTab;
    /** Bumped on every change, so open screens know to look again. */
    public static int version;
    private static final ConcurrentLinkedQueue<Object[]> INBOX = new ConcurrentLinkedQueue<>();

    private ClientResearch() {}

    /** Network thread: queued for the client thread. */
    public static void receive(boolean full, List<String> ids) {
        INBOX.add(new Object[] { full, ids });
    }

    /** Client thread: applies what the server sent. */
    @SuppressWarnings("unchecked")
    static void drain() {
        Object[] m;
        while ((m = INBOX.poll()) != null) apply((Boolean) m[0], (List<String>) m[1]);
    }

    /** Client thread (and self-tests): the server's list, whole or new ids. */
    public static void apply(boolean full, List<String> ids) {
        if (full) done.clear();
        for (String id : ids) {
            if (done.add(id) && !full) {
                Research r = Codex.get(id);
                if (r != null) ResearchToasts.add(r);
            }
        }
        version++;
    }
}
