package com.valier.magic.forgecraft;

/** Balance rules shared by the event handlers and the offline boundary tests. */
final class RegaliaRules {
    static final int DISABLE_MASK = 0xf0;
    static final int PAIR = 4, SWORD = 5, PICK = 6, AXE = 7;
    static final int COUNT = 14;

    @com.github.bsideup.jabel.Desugar
    record School(String name, String spell, String gift, String mark, String pair, String pick, String axe,
        String sword, int ember, int cool, int window, int hits, int seconds, int paircd, int step, int fly, int aer,
        int burn, int edge, float cap, int bladecd, int work) {}

    // Generated from powers.json. Durations are seconds. Index 0 is Steam. Cards start at cut 4.
    static final School[] SET = {
        new School("Kilnward", "Banked Heart", "douse", "slow", "ember", "low", "steady", "steady",
            0, 60, 8, 1, 2, 32, 3, 30, 16, 0, 4, 0.5f, 5, 5),
        new School("Sunrook", "First Light", "sight", "weak", "sun", "day", "high", "day",
            0, 58, 8, 1, 2, 31, 3, 40, 24, 0, 4, 0.75f, 5, 5),
        new School("Gloamveil", "Moon Mantle", "shadow", "slow", "moon", "low", "night", "night",
            40, 56, 8, 1, 2, 30, 4, 50, 40, 0, 5, 1f, 5, 6),
        new School("Stormtalon", "Thunderhead", "jump", "both", "storm", "wet", "high", "wet",
            65, 54, 9, 1, 2, 29, 5, 60, 56, 0, 5, 1.25f, 5, 7),
        new School("Solbrand", "Noon Brand", "sunward", "weak", "cinder", "day", "sun", "sun",
            100, 52, 9, 1, 2, 28, 5, 75, 0, 18, 6, 1.5f, 5, 7),
        new School("Tideglass", "Pearl Lung", "breath", "slow", "tide", "wet", "wet", "wet",
            150, 50, 9, 1, 3, 27, 6, 90, 0, 12, 7, 1.75f, 5, 8),
        new School("Briarflame", "Wild Renewal", "bloom", "weak", "briar", "steady", "day", "steady",
            220, 48, 10, 2, 3, 26, 7, 100, 0, 8, 7, 2f, 4, 9),
        new School("Novathorn", "Starbreaker", "nova", "both", "nova", "low", "hurt", "hurt",
            300, 46, 10, 2, 3, 25, 7, 105, 0, 7, 8, 2.25f, 4, 9),
        new School("Veilwalker", "Threshold", "veil", "slow", "veil", "night", "steady", "night",
            420, 44, 10, 2, 3, 24, 8, 110, 0, 6, 8, 2.5f, 4, 10),
        new School("Orrery Guard", "Grand Orbit", "orbit", "weak", "orbit", "high", "high", "high",
            600, 42, 11, 2, 3, 23, 9, 115, 0, 5, 9, 2.75f, 4, 11),
        new School("Zenith", "Zenith Choir", "zenith", "both", "star", "high", "sun", "high",
            850, 40, 11, 2, 4, 22, 9, 120, 0, 4, 10, 3f, 4, 11),
        new School("Hourkeeper", "Borrowed Hour", "time", "stasis", "hour", "steady", "night", "steady",
            1200, 38, 11, 2, 4, 21, 10, 125, 0, 3, 10, 3.25f, 4, 12),
        new School("Riftwarden", "Abyssal Seal", "abyss", "both", "rift", "night", "low", "low",
            1800, 36, 12, 3, 4, 20, 11, 130, 0, 2, 11, 3.5f, 3, 13),
        new School("Concord Eternal", "Manyfold Dawn", "concord", "stasis", "union", "any", "any", "any",
            2500, 34, 12, 3, 4, 19, 12, 135, 0, 1, 12, 3.75f, 3, 14),
    };

    private RegaliaRules() {}

    static boolean toggle(int key) { return key >= PAIR && key <= AXE; }
    static boolean disabled(int flags, int key) { return toggle(key) && (flags & (1 << key)) != 0; }
    static int flip(int flags, int key) { return (toggle(key) ? flags ^ (1 << key) : flags) & DISABLE_MASK; }

    // A single winning set. Four 4-bit counters cannot represent 14 ages, so use one nibble per age in a long.
    static long count(long counts, int age) {
        return age >= 0 && age < COUNT ? counts + (1L << (age << 2)) : counts;
    }
    static int pieces(long counts, int age) {
        return age < 0 || age >= COUNT ? 0 : (int)(counts >>> (age << 2)) & 15;
    }
    static int best(long counts) {
        int best = -1, n = 0;
        for (int i = 0; counts != 0 && i < COUNT; i++, counts >>>= 4)
            if ((counts & 15) >= n) { best = i; n = (int)(counts & 15); }
        return best;
    }
    static boolean full(long counts, int age) { return pieces(counts, age) == 4; }
    static boolean match(long counts, int age) { return pieces(counts, age) >= 2 && best(counts) == age; }

    // Absolute overworld ticks. Stale clocks outside the maximum window never mint a longer buff or lock.
    static int left(long now, long end, int maxSeconds) {
        if (now < 0 || end <= now || end - now > 20L * maxSeconds) return 0;
        return (int)((end - now + 19) / 20);
    }
    static boolean affinity(String key, double y, boolean day, boolean sneak, boolean wet, boolean fire, boolean hurt) {
        return switch (key) {
            case "any" -> true;
            case "day" -> day;
            case "night" -> !day;
            case "steady" -> sneak;
            case "wet" -> wet;
            case "sun" -> day || fire;
            case "hurt" -> hurt;
            case "high" -> y >= 80;
            case "low" -> y < 48;
            default -> false;
        };
    }
    static float add(float value, int percent, float cap, boolean pair) {
        if (!(value > 0) || !Float.isFinite(value)) return value;
        float plus = Math.min(cap, value * (percent * (pair ? .01f : .005f)));
        return value + plus;
    }
    static boolean flightAllowed(int age, boolean canLaunch, boolean chest, boolean external) {
        return age >= 0 && age < COUNT && canLaunch && chest && !external;
    }
    static int credit(int age, int seconds, boolean paid) {
        School s = SET[age];
        if (s.aer == 0) return paid ? 0 : -1;
        if (seconds > 0 && seconds <= s.aer) return seconds - 1;
        return paid ? s.aer - 1 : -1;
    }
    static float flySpeed(int age) { return .05f * SET[age].fly / 100f; }
}
