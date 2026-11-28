package com.valier.magic.test;

/**
 * One self-test step. {@link #begin()} sets it up (or does everything and calls {@link #done()} at once); after that
 * {@link #tick(int)} runs at the end of every server tick until the step calls {@link #done()}. {@link #cleanup()}
 * always
 * runs at the end, even after an exception or a timeout. Each check logs one {@code PASS}/{@code FAIL} line.
 */
public abstract class SelfTestStep {

    boolean finished;

    /** Set up; may call {@link #done()} right away for a step that needs no ticks. */
    public abstract void begin() throws Exception;

    /** Called every server tick (t = 1, 2, ...) after {@link #begin()} until {@link #done()}. */
    public void tick(int t) throws Exception {}

    /** Removes what the step built. Always called once. */
    public void cleanup() {}

    /** The step fails with a timeout after this many ticks. */
    public int timeoutTicks() {
        return 2400;
    }

    protected final void done() {
        finished = true;
    }

    protected final void check(boolean ok, String what) {
        SelfTests.check(ok, what);
    }

    protected final void log(String text) {
        SelfTests.log(text);
    }
}
