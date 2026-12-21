package com.valier.magic.fae;

import net.minecraftforge.common.config.Configuration;

/**
 * The fae's settings, category {@code fae.*} of {@code valiermagic.cfg}. Every number is a starting point for balance
 * (the design's rule), so each sits here and not in code.
 */
public final class FaeConfig {

    private FaeConfig() {}

    // ---- the cycle and the clock
    /** Ticks in a cycle (the design: about every 27 seconds, Forestry's pace). */
    public static int cycleTicks = 550;
    /** Bowers the fae clock handles at most per tick, every world together (the rest the next tick). */
    public static int clockBowersPerTick = 64;
    /** ...and at most this long (ms) a tick. */
    public static double clockBudgetMs = 0.25;
    /** Cycles a Bower catches up at most when its chunk loads (its Sovereign's life and output space also limit). */
    public static int catchUpMaxCycles = 200;

    // ---- the Bower
    /** Blocks round a Bower (each way across, and down 2, up 3) it looks for its Sovereign's fancy in. */
    public static int fancyRadius = 4;
    /** Cycles between looks for the fancy when nothing near changed (growth fires no event): met, and not met. */
    public static int fancyRecheckCycles = 20, fancyRecheckWaiting = 4;
    /** Every dust chance is multiplied by this. */
    public static double dustFactor = 1.0;
    /** Every mutation chance is multiplied by this. */
    public static double mutationFactor = 1.0;
    /** Blocks a Tending boon tries to grow each cycle. */
    public static int tendingTries = 4;
    /** Backlash stage (1 faint, 2 rising, 3 strong) at which fae grow restless and age twice as fast; 0: never. */
    public static int restlessStage = 2;

    // ---- the Fairy Lens
    /** Verdure a Lens holds, and what reading a fae, a tree or crop, and a chunk's backlash costs. */
    public static int lensCapacity = 256, lensFaeCost = 2, lensBacklashCost = 1;
    /** Verdure a glowstone dust and a redstone dust refill (or craft into) a Lens. */
    public static int lensGlowstone = 32, lensRedstone = 16;

    // ---- world-gen
    /** Place Fairy Hollows in new chunks (until the RWG2 fork places them itself). */
    public static boolean hollows = true;
    /** Fairy Hollows per chunk in their biomes, as a factor. */
    public static double hollowDensity = 1.0;

    // ---- the creatures: the model (client), wild fairies, the Bower's fae
    /**
     * The model clients draw fairies with: "slim" (the user's pick, 4 Dec, from fairy-compare-1). The chibi model stays
     * only behind a hidden dev switch (-Dvaliermagic.fairy.chibi=true) for comparison shots; players have no option.
     */
    public static String model = "slim";
    /** Wild fairies: real creatures near players, caught with a Fairy Net. */
    public static boolean wildFae = true;
    /** Ticks between spawn rounds (each round: one try per player, at most {@link #wildPlayersPerRound} players). */
    public static int wildInterval = 100;
    public static int wildPlayersPerRound = 16;
    /** Caps: wild fairies in one chunk, within {@link #wildRadius} of one player, and in a whole world. */
    public static int wildPerChunk = 2, wildPerPlayer = 6, wildMax = 64;
    /** A player's area (blocks across each way), and how far from every player a wild fairy vanishes. */
    public static int wildRadius = 32, wildDespawn = 48;
    /** Multiplies each biome's spawn chance a try (its Fairy Hollows a chunk: 0.6 Faewood, 0.15 most, 0.03 plain). */
    public static double wildChance = 1.0;
    /** Seconds a wild fairy stays at most (each picks between half this and this), then flits away. */
    public static int wildLifeSeconds = 300;
    /** Fairy Nets: uses before one breaks. */
    public static int netUses = 64;
    /** Fae drawn round a working Bower (client only; 0: none), and within how many blocks. */
    public static int bowerFae = 3, bowerFaeBlocks = 32;
    /** 1.9 breeding: steps a trait gains when both parents have it the same (0: none). */
    public static int equalStep = 1;
    /** Arcane Bower: cycles one primal shard runs; primal essentia a cycle from jars beside it. */
    public static int arcaneShardCycles = 8, arcaneEssentia = 2;
    /** Electric Bower: EU a tick while it works, and the highest voltage it takes (128: MV). */
    public static int electricEUt = 64, electricVoltage = 128;

    /**
     * The model: slim, unless the hidden dev switch -Dvaliermagic.fairy.chibi=true asks for the chibi (no config
     * option: the user picked slim). The configuration isn't read; the parameter stays for callers.
     */
    public static void readModel(Configuration c) {
        model = Boolean.getBoolean("valiermagic.fairy.chibi") ? "chibi" : "slim";
    }

    static void load(Configuration c) {
        String k = "fairy";
        c.setCategoryComment(
            k,
            "The fae (decision 16): Fairy Bowers, Sovereigns, Heirs and Sprites, Fairy Dust, the Fairy Lens.");
        cycleTicks = c.getInt("cycleTicks", k, cycleTicks, 20, 72_000, "Ticks in a fae cycle (550 is about 27 s).");
        clockBowersPerTick = c.getInt(
            "clockBowersPerTick",
            k,
            clockBowersPerTick,
            1,
            100_000,
            "Bowers the fae clock handles at most per tick, every world together.");
        clockBudgetMs = c.get(k, "clockBudgetMs", clockBudgetMs, "Most milliseconds the fae clock spends a tick.")
            .getDouble();
        catchUpMaxCycles = c.getInt(
            "catchUpMaxCycles",
            k,
            catchUpMaxCycles,
            0,
            100_000,
            "Cycles a Bower catches up at most when its chunk loads.");
        fancyRadius = c.getInt("fancyRadius", k, fancyRadius, 1, 8, "Blocks round a Bower it looks for the fancy in.");
        fancyRecheckCycles = c.getInt(
            "fancyRecheckCycles",
            k,
            fancyRecheckCycles,
            1,
            10_000,
            "Cycles between looks for a met fancy when nothing near changed.");
        fancyRecheckWaiting = c.getInt(
            "fancyRecheckWaiting",
            k,
            fancyRecheckWaiting,
            1,
            10_000,
            "Cycles between looks for an unmet fancy when nothing near changed.");
        dustFactor = c.get(k, "dustFactor", dustFactor, "Multiplies every species' dust chance.")
            .getDouble();
        mutationFactor = c.get(k, "mutationFactor", mutationFactor, "Multiplies every mutation chance.")
            .getDouble();
        tendingTries = c.getInt("tendingTries", k, tendingTries, 0, 64, "Blocks a Tending boon tries each cycle.");
        restlessStage = c.getInt(
            "restlessStage",
            k,
            restlessStage,
            0,
            3,
            "Backlash stage at which fae grow restless and age twice as fast (0: never).");
        lensCapacity = c.getInt("lensCapacity", k, lensCapacity, 1, 1_000_000, "Verdure a Fairy Lens holds.");
        lensFaeCost = c.getInt("lensFairyCost", k, lensFaeCost, 0, 1000, "Verdure to read a fae.");
        lensBacklashCost = c
            .getInt("lensBacklashCost", k, lensBacklashCost, 0, 1000, "Verdure to read a chunk's backlash.");
        lensGlowstone = c.getInt("lensGlowstone", k, lensGlowstone, 0, 100_000, "Glimmer a glowstone dust refills.");
        lensRedstone = c.getInt("lensRedstone", k, lensRedstone, 0, 100_000, "Glimmer a redstone dust refills.");
        hollows = c.getBoolean("hollows", k, hollows, "Place Fairy Hollows in new chunks of their biomes.");
        hollowDensity = c
            .get(k, "hollowDensity", hollowDensity, "Fairy Hollows per chunk in their biomes, as a factor.")
            .getDouble();
        readModel(c);
        wildFae = c
            .getBoolean("wildFairies", k, wildFae, "Wild fairies: creatures near players, caught with a Fairy Net.");
        wildInterval = c.getInt("wildInterval", k, wildInterval, 1, 72_000, "Ticks between wild fairies spawn rounds.");
        wildPlayersPerRound = c.getInt(
            "wildPlayersPerRound",
            k,
            wildPlayersPerRound,
            1,
            1000,
            "Players a spawn round tries at most (one try each; the rest next round).");
        wildPerChunk = c.getInt("wildPerChunk", k, wildPerChunk, 0, 64, "Wild fairies in one chunk at most.");
        wildPerPlayer = c.getInt("wildPerPlayer", k, wildPerPlayer, 0, 256, "Wild fairies near one player at most.");
        wildMax = c.getInt("wildMax", k, wildMax, 0, 10_000, "Wild fairies in one world at most.");
        wildRadius = c.getInt("wildRadius", k, wildRadius, 8, 128, "Blocks round a player its wild fairies count in.");
        wildDespawn = c
            .getInt("wildDespawn", k, wildDespawn, 16, 256, "Blocks from every player at which a wild fairy vanishes.");
        wildChance = c.get(k, "wildChance", wildChance, "Multiplies every biome's wild fairies chance a try.")
            .getDouble();
        wildLifeSeconds = c
            .getInt("wildLifeSeconds", k, wildLifeSeconds, 10, 86_400, "Seconds a wild fairy stays at most.");
        netUses = c.getInt("netUses", k, netUses, 1, 100_000, "Uses before a Fairy Net breaks.");
        bowerFae = c.getInt("bowerFairies", k, bowerFae, 0, 8, "Client: fae drawn round a working Bower (0: none).");
        bowerFaeBlocks = c.getInt(
            "bowerFairyBlocks",
            k,
            bowerFaeBlocks,
            4,
            128,
            "Client: blocks within which a Bower's fae are drawn.");
        equalStep = c.getInt(
            "equalStep",
            k,
            equalStep,
            0,
            4,
            "Steps a trait (lifespan, glamour, brood, reach, weather) gains when both parents have it the same.");
        arcaneShardCycles = c.getInt(
            "arcaneShardCycles",
            k,
            arcaneShardCycles,
            1,
            10_000,
            "Arcane Bower: cycles one primal shard (Aer, Terra, Ignis, Aqua, Ordo, Perditio) runs.");
        arcaneEssentia = c.getInt(
            "arcaneEssentia",
            k,
            arcaneEssentia,
            0,
            64,
            "Arcane Bower: primal essentia a cycle from jars beside it, when it has no shard running (0: shards only).");
        electricEUt = c
            .getInt("electricEUt", k, electricEUt, 1, 1_000_000, "Electric Bower: EU a tick while it works.");
        electricVoltage = c.getInt(
            "electricVoltage",
            k,
            electricVoltage,
            8,
            2_147_483_647,
            "Electric Bower: the highest voltage it takes (128: MV); more is refused.");
    }
}
