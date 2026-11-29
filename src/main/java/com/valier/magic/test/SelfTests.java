package com.valier.magic.test;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import net.minecraft.command.ICommandSender;
import net.minecraft.util.ChatComponentText;

import com.valier.magic.ValierMagic;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Test-server-only checks, enabled with {@code -Dvaliermagic.selftest=true}. Each school registers its steps in preInit
 * with {@link #register}; {@code /vmagic selftest <id>} runs one step, {@code <prefix>*} (e.g. {@code embers.*}) runs,
 * comma-separated lists too,
 * every step with that prefix one after another, and {@code all} runs everything. Each check logs
 * {@code [ValierMagic SelfTest] PASS|FAIL <step>: <what>}, each step a {@code SUMMARY} line, and a run ends with a
 * {@code RUN DONE} line.
 */
public final class SelfTests {

    public static final boolean ENABLED = Boolean.getBoolean("valiermagic.selftest");
    public static final Ticker TICKER = new Ticker();

    private static final Map<String, Supplier<? extends SelfTestStep>> STEPS = new LinkedHashMap<>();

    private static final Deque<String> queue = new ArrayDeque<>();
    private static String currentId;
    private static SelfTestStep current;
    private static int ticks, passed, failed, runSteps, runFailedSteps, runChecks;
    private static final List<String> failures = new ArrayList<>();
    private static final List<String> failedSteps = new ArrayList<>();

    private SelfTests() {}

    public static void register(String id, Supplier<? extends SelfTestStep> step) {
        STEPS.put(id, step);
    }

    public static Set<String> ids() {
        return STEPS.keySet();
    }

    public static boolean running() {
        return current != null || !queue.isEmpty();
    }

    public static void run(ICommandSender sender, String spec) {
        if (running()) {
            sender.addChatMessage(new ChatComponentText("A self-test run is in progress (" + currentId + ")."));
            return;
        }
        List<String> ids = new ArrayList<>();
        // a step, a prefix ("embers.*"), "all", or several of those separated by commas: run in the order given, a
        // step named twice runs twice (repeat a perf step to tell a one-off pause from a cost of ours)
        for (String part : spec.split(",")) {
            String sp = part.trim();
            for (String id : STEPS.keySet()) if ("all".equals(sp) || id.equals(sp)
                || sp.endsWith("*") && id.startsWith(sp.substring(0, sp.length() - 1))) ids.add(id);
        }
        if (ids.isEmpty()) {
            sender.addChatMessage(
                new ChatComponentText("Steps: " + String.join(", ", STEPS.keySet()) + ", all, <prefix>*"));
            return;
        }
        runSteps = runFailedSteps = runChecks = 0;
        failedSteps.clear();
        queue.addAll(ids);
        log("RUN START " + spec + ": " + ids);
        startNext();
    }

    private static void startNext() {
        current = null;
        currentId = null;
        while (!queue.isEmpty()) {
            String id = queue.poll();
            currentId = id;
            passed = failed = ticks = 0;
            failures.clear();
            try {
                current = STEPS.get(id)
                    .get();
                log("STEP " + id);
                current.begin();
            } catch (Throwable t) {
                ValierMagic.LOG.error("Self-test step " + id + " threw", t);
                check(false, "exception: " + t);
                if (current != null) current.finished = true;
            }
            if (current != null && !current.finished) return; // continues on ticks
            endStep();
        }
        log(
            "RUN DONE: " + runSteps
                + " steps, "
                + runChecks
                + " checks, "
                + runFailedSteps
                + " failed steps "
                + failedSteps);
    }

    private static void endStep() {
        if (current != null) {
            try {
                current.cleanup();
            } catch (Throwable t) {
                ValierMagic.LOG.error("Self-test cleanup of " + currentId + " threw", t);
                check(false, "cleanup exception: " + t);
            }
        }
        log(
            "SUMMARY " + currentId
                + ": "
                + passed
                + " passed, "
                + failed
                + " failed"
                + (failures.isEmpty() ? "" : " " + failures));
        runSteps++;
        runChecks += passed + failed;
        if (failed > 0) {
            runFailedSteps++;
            failedSteps.add(currentId);
        }
        current = null;
    }

    static void tick() {
        if (current == null) return;
        // A 1.7.10 world with no players stops ticking entities and tile entities after 1200 ticks; tests need them.
        for (net.minecraft.world.WorldServer w : net.minecraftforge.common.DimensionManager.getWorlds())
            w.resetUpdateEntityTick();
        ticks++;
        try {
            if (ticks > current.timeoutTicks()) {
                check(false, "timeout after " + current.timeoutTicks() + " ticks");
                current.finished = true;
            } else current.tick(ticks);
        } catch (Throwable t) {
            ValierMagic.LOG.error("Self-test step " + currentId + " threw", t);
            check(false, "exception: " + t);
            current.finished = true;
        }
        if (current.finished) {
            endStep();
            startNext();
        }
    }

    public static void check(boolean ok, String what) {
        if (ok) passed++;
        else {
            failed++;
            failures.add(what);
        }
        log((ok ? "PASS " : "FAIL ") + currentId + ": " + what);
    }

    public static void log(String text) {
        ValierMagic.LOG.info("[ValierMagic SelfTest] " + text);
    }

    /** Registered on the FML bus only when self-tests are enabled. Public: FML's event handlers need that. */
    public static final class Ticker {

        @SubscribeEvent
        public void onTick(TickEvent.ServerTickEvent e) {
            if (e.phase == TickEvent.Phase.END) tick();
        }
    }
}
