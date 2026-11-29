package com.valier.magic.config;

import java.io.File;

import net.minecraftforge.common.config.Configuration;

/** {@code config/valiermagic.cfg}: the shared world-gen, retro-gen and structure-safety settings. */
public final class MagicConfig {

    private MagicConfig() {}

    public static Configuration config;

    // retrogen
    public static boolean retrogenEnabled = true;
    public static double retrogenBudgetMs = 0.5;
    public static int retrogenMaxChunksPerTick = 4;
    public static int retrogenScanPerTick = 64;
    /** Dimension ids, plus "space" for Galacticraft/GalaxySpace planets. Personal Spaces are always excluded. */
    public static String[] retrogenDimensions = { "0", "-1", "1", "space" };
    // retro-gen sweep (/vmagic retrogen sweep)
    public static double sweepBudgetMs = 15.0, sweepBudgetBusyMs = 2.0, sweepMaxMeanTickMs = 40.0,
        sweepRetrogenBudgetMs = 10.0;
    public static int sweepMaxLoadsPerTick = 32, sweepRetrogenChunksPerTick = 64;
    /** off: by command only; whenEmpty: starts itself, runs only with nobody online; always: also with players on. */
    public static String sweepAuto = "whenEmpty";

    // performance
    public static double perfBudgetMs = 1.0;

    // sockets
    public static int socketHeatBase = 300, socketMaxSlots = 8, socketGradeXpBase = 400;
    public static double socketHeatGrowth = 1.6, socketTierStep = 1.6, socketGradeStep = 0.15, socketHostStep = 0.1;
    /** Each constellation's share of a multi-constellation gem's power with two, three and four constellations. */
    public static double socketShare2 = 0.7, socketShare3 = 0.6, socketShare4 = 0.5;

    // structures
    /** Add Valier Magic's own quest line to BetterQuesting by itself when it is missing or out of date. */
    public static boolean questsAutoInstall = true;
    public static int structureClaimRadius = 4;
    public static long structureMaxInhabitedTicks = 12000;
    public static int structureMargin = 3;

    /** Config floats as clean doubles (1.6f is 1.600000023...). */
    static double round4(float f) {
        return Math.round(f * 10000.0) / 10000.0;
    }

    public static void load(File file) {
        config = new Configuration(file);
        Configuration c = config;
        String rg = "retrogen";
        c.setCategoryComment(
            rg,
            "Retro-gen: Valier Magic features (ruins, ores, ...) are added once to chunks that existed before, when a chunk "
                + "loads. A marker in the chunk (Level.ValierMagic) keeps it to once per feature version. It never loads a chunk.");
        retrogenEnabled = c.getBoolean("enabled", rg, true, "Add features to old chunks as they load.");
        retrogenBudgetMs = c
            .getFloat("budgetMs", rg, 0.5f, 0.05f, 20f, "Milliseconds per server tick for retro-gen work.");
        retrogenMaxChunksPerTick = c
            .getInt("maxChunksPerTick", rg, 4, 1, 256, "Most chunks worked on per server tick.");
        retrogenScanPerTick = c.getInt(
            "scanPerTick",
            rg,
            64,
            1,
            4096,
            "Most queued chunks looked at per tick (a chunk whose neighbours aren't loaded yet waits in the queue).");
        retrogenDimensions = c.getStringList(
            "dimensions",
            rg,
            new String[] { "0", "-1", "1", "space" },
            "Dimension ids that get retro-gen; \"space\" = Galacticraft and GalaxySpace planets and moons. Personal Space "
                + "dimensions never do. Each feature can narrow this further.");
        String sw = "retrogen_sweep";
        c.setCategoryComment(
            sw,
            "/vmagic retrogen sweep [dim|all] fills in all land generated before Valier Magic, once, without waiting for "
                + "players to visit it: it loads old chunks a few at a time, lets retro-gen work them, and unloads them. "
                + "Progress is saved, so a restart resumes it. See docs/wiki/pages/core/retrogen-sweep.md.");
        sweepBudgetMs = c.getFloat(
            "budgetMs",
            sw,
            15.0f,
            0.5f,
            40f,
            "Milliseconds per server tick for the sweep's own work (reading chunk saves, loading chunks) while nobody is online.");
        sweepBudgetBusyMs = c.getFloat(
            "budgetWithPlayersMs",
            sw,
            2.0f,
            0.1f,
            20f,
            "The same while players are online (only with auto = always).");
        sweepMaxMeanTickMs = c.getFloat(
            "maxMeanTickMs",
            sw,
            40f,
            10f,
            50f,
            "The sweep waits (5 s at a time) while the server's mean tick over the last 100 ticks is above this (50 ms = 20 TPS).");
        sweepRetrogenBudgetMs = c.getFloat(
            "retrogenBudgetMs",
            sw,
            10.0f,
            0.05f,
            20f,
            "While the sweep runs and nobody is online, retro-gen may use this many ms a tick (instead of retrogen.budgetMs).");
        sweepRetrogenChunksPerTick = c.getInt(
            "retrogenChunksPerTick",
            sw,
            64,
            1,
            256,
            "While the sweep runs and nobody is online, retro-gen may work this many chunks a tick.");
        sweepMaxLoadsPerTick = c.getInt("maxLoadsPerTick", sw, 32, 1, 256, "Most chunks the sweep loads in one tick.");
        sweepAuto = c.getString(
            "auto",
            sw,
            "whenEmpty",
            "whenEmpty: the sweep starts by itself at server start for every retro-gen dimension not done yet, and runs only "
                + "while nobody is online: it stops the moment a player joins (its chunks are unloaded) and carries on "
                + "when the server is empty again, until every dimension is done. Players are never slowed by it. "
                + "always: the same, but it also runs while players are online, with budgetWithPlayersMs and retro-gen's "
                + "own budget. off: it never starts by itself; /vmagic retrogen sweep starts it, and it then runs only "
                + "while nobody is online. In every mode ops can pause, resume or stop it; a stop holds (also over "
                + "restarts) until an op starts it again.",
            new String[] { "off", "whenEmpty", "always" });
        String pf = "performance";
        c.setCategoryComment(
            pf,
            "Valier Magic machines run in one bounded loop each tick instead of ticking one by one.");
        perfBudgetMs = c.getFloat(
            "budgetMs",
            pf,
            1.0f,
            0.1f,
            20f,
            "Most milliseconds per server tick for all Valier Magic machines together; the rest waits for the next tick.");
        String st = "structures";
        c.setCategoryComment(st, "Where structures may appear (new chunks and old chunks alike).");
        structureClaimRadius = c.getInt(
            "claimRadiusChunks",
            st,
            4,
            0,
            32,
            "No structure within this many chunks of a ServerUtilities claim.");
        structureMaxInhabitedTicks = c.getInt(
            "maxInhabitedTicks",
            st,
            12000,
            0,
            Integer.MAX_VALUE,
            "No structure in or next to a chunk players have spent more than this many ticks in (20 ticks = 1 s).");
        structureMargin = c.getInt(
            "marginBlocks",
            st,
            3,
            0,
            8,
            "Around a structure, this many blocks must be natural too (no player blocks, no tile entities).");
        String so = "sockets";
        c.setCategoryComment(
            so,
            "Equipment sockets: a host takes heat with use and is tempered to open sockets; socketed augments, gems and "
                + "runes get power = 1.6^tier x grade x host (see docs/VALIER-MAGIC-PROPOSAL.md).");
        socketHeatBase = c.getInt("heatBase", so, 300, 1, 1000000, "Heat to temper a host from level 0 to 1.");
        socketHeatGrowth = round4(
            c.getFloat("heatGrowth", so, 1.6f, 1f, 10f, "Each level needs this many times more heat."));
        socketMaxSlots = c.getInt(
            "maxSockets",
            so,
            8,
            1,
            12,
            "Most sockets any host can have (a host's own limit is 1 + its tier; 8 from UV).");
        socketTierStep = round4(
            c.getFloat("tierStep", so, 1.6f, 1f, 4f, "Power factor per GregTech tier of a socketed item."));
        socketGradeStep = round4(
            c.getFloat("gradeStep", so, 0.15f, 0f, 2f, "Extra power per grade above I (grades grow with use)."));
        socketHostStep = round4(
            c.getFloat(
                "hostStep",
                so,
                0.1f,
                0f,
                2f,
                "Extra power per tier of the host (its tool or armour material)."));
        socketGradeXpBase = c
            .getInt("gradeXpBase", so, 400, 1, 1000000, "Use needed for grade II (III 3x, IV 7x, V 15x).");
        socketShare2 = round4(
            c.getFloat(
                "share2",
                so,
                0.7f,
                0.5f,
                1f,
                "Each constellation's share of a two-constellation gem's power (constellation forging, ZPM)."));
        socketShare3 = round4(
            c.getFloat(
                "share3",
                so,
                0.6f,
                0.34f,
                1f,
                "Each constellation's share of a three-constellation gem's power (Nova Crucible, UHV)."));
        socketShare4 = round4(
            c.getFloat(
                "share4",
                so,
                0.5f,
                0.25f,
                1f,
                "Each constellation's share of a four-constellation gem's power (Constellation Forge Prime, UXV)."));
        String qu = "quests";
        c.setCategoryComment(qu, "Valier Magic's BetterQuesting quest line (only used when BetterQuesting is loaded).");
        questsAutoInstall = c.getBoolean(
            "autoInstall",
            qu,
            true,
            "At server start and after /bq_admin default load (e.g. after a pack update replaced DefaultQuests), add "
                + "Valier Magic's own quests and quest line when they are missing or out of date. It touches only "
                + "Valier Magic's own quest and line ids, never progress, writes nothing when they are current, and "
                + "backs up the quest database to <world>/betterquesting/backup/valiermagic-<time> before any change. "
                + "Off: install by hand with tools/install_quests.py or /vmagic quests install.");
        if (c.hasChanged()) c.save();
    }
}
