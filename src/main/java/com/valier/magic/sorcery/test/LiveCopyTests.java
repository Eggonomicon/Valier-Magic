package com.valier.magic.sorcery.test;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.codex.Codex;
import com.valier.magic.codex.ResearchData;
import com.valier.magic.compat.quests.QuestInstaller;
import com.valier.magic.config.MagicConfig;
import com.valier.magic.perf.Cost;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.sorcery.codex.Knowledge;
import com.valier.magic.sorcery.machine.BlockEndgameMachine;
import com.valier.magic.sorcery.machine.BlockEndgameMachine.ThroneRegistry;
import com.valier.magic.sorcery.perk.PlayerAttunement;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.worldgen.ChunkMarkers;
import com.valier.magic.worldgen.Feature;
import com.valier.magic.worldgen.Features;
import com.valier.magic.worldgen.RetroGen;
import com.valier.magic.worldgen.StructureRecords;
import com.valier.magic.worldgen.WorldUtil;

/**
 * Checks on a copy of Valier's real world, never part of {@code all}: they are only registered when the test server
 * also runs with {@code -Dvaliermagic.livecopy=true}, and each refuses to run unless the world folder is named
 * {@code ValierCopy*}. They use the copy's real ServerUtilities claims and teams, its chunks' InhabitedTime, its
 * BetterQuesting database and its players' saved data.
 * <ul>
 * <li>{@code live.census}: teams, claims, dimensions, the quest installer's boot run, retro-gen and features.</li>
 * <li>{@code live.players}: every saved player's data through Valier Magic's own readers, with their real
 * inventories.</li>
 * <li>{@code live.thrones}: one Throne of Stars per real team, and a player with no team is a team of their own.</li>
 * <li>{@code live.sweep}: loads the land round spawn, round every claim and a stretch of wild land, area by area, lets
 * retro-gen work, then checks every chunk for Valier Magic's ores (none may be in a claimed or lived-in chunk), every
 * structure decided against the claims, retro-gen's time per tick and the server's tick times.</li>
 * <li>{@code live.recheck} (a later boot): reloads what the sweep did and checks nothing is queued or placed
 * again, and that the quest installer changed nothing on this boot.</li>
 * </ul>
 */
public final class LiveCopyTests {

    public static final boolean ENABLED = Boolean.getBoolean("valiermagic.livecopy");
    static final String SWEPT = "valiermagic-livecopy-swept.txt";

    private LiveCopyTests() {}

    public static void register() {
        if (!ENABLED) return;
        SelfTests.register("live.census", () -> new SelfTest.Step(LiveCopyTests::census));
        SelfTests.register("live.players", () -> new SelfTest.Step(LiveCopyTests::players));
        SelfTests.register("live.thrones", () -> new SelfTest.Step(LiveCopyTests::thrones));
        SelfTests.register("live.sweep", () -> new Sweep(false));
        SelfTests.register("live.recheck", () -> new Sweep(true));
        SelfTests.register("live.retrosweep", () -> new SweepCommand(false));
        SelfTests.register("live.retrosweep2", () -> new SweepCommand(true));
    }

    static void check(boolean ok, String what) {
        SelfTests.check(ok, what);
    }

    static void log(String text) {
        SelfTests.log(text);
    }

    static File root() {
        return DimensionManager.getCurrentSaveRootDirectory();
    }

    /** Only ever on a copy. */
    static boolean onCopy() {
        File r = root();
        boolean ok = r != null && r.getName()
            .startsWith("ValierCopy");
        if (!ok)
            check(false, "refused: the world folder is " + (r == null ? "none" : r.getName()) + ", not ValierCopy*");
        return ok;
    }

    // ---------------------------------------------------------------- dimensions and region files

    static final class Dim {

        final int id;
        final String kind; // overworld, personal, space, listed, other
        final boolean retro;
        final Regions regions;
        final String provider;

        Dim(int id, String kind, boolean retro, Regions regions, String provider) {
            this.id = id;
            this.kind = kind;
            this.retro = retro;
            this.regions = regions;
            this.provider = provider;
        }
    }

    /** Every registered dimension with region files in the copy. */
    static List<Dim> dims() {
        List<Dim> out = new ArrayList<>();
        Integer[] ids = DimensionManager.getStaticDimensionIDs();
        Arrays.sort(ids);
        for (Integer id : ids) {
            try {
                WorldProvider p = DimensionManager.createProviderFor(id);
                String folder = p.getSaveFolder();
                File region = folder == null ? new File(root(), "region")
                    : new File(new File(root(), folder), "region");
                String[] files = region.list((d, n) -> n.endsWith(".mca"));
                if (files == null || files.length == 0) continue;
                String cls = p.getClass()
                    .getName();
                String lc = cls.toLowerCase(java.util.Locale.ROOT);
                String kind;
                boolean space = lc.contains("galacticraft") || lc.contains("galaxyspace") || lc.contains("micdoodle");
                if (lc.contains("personalspace")) kind = "personal";
                else if (id == 0) kind = "overworld";
                else if (space) kind = "space";
                else kind = "other";
                boolean retro = false;
                if (!"personal".equals(kind)) for (String s : MagicConfig.retrogenDimensions) {
                    String t = s.trim();
                    if ("space".equalsIgnoreCase(t) ? space : t.equals(String.valueOf(id))) retro = true;
                }
                out.add(new Dim(id, kind, retro, new Regions(region), cls));
            } catch (Throwable t) {
                log("dimension " + id + ": no provider (" + t + ")");
            }
        }
        return out;
    }

    /** Which chunks a dimension's region files hold, read from the files' headers (never through the world). */
    static final class Regions {

        final File dir;
        private final Map<Long, int[]> headers = new HashMap<>();

        Regions(File dir) {
            this.dir = dir;
        }

        boolean exists(int cx, int cz) {
            int rx = cx >> 5, rz = cz >> 5;
            long k = WorldUtil.key(rx, rz);
            int[] h = headers.get(k);
            if (h == null) {
                h = read(new File(dir, "r." + rx + "." + rz + ".mca"));
                headers.put(k, h);
            }
            return h.length > 0 && h[(cx & 31) + (cz & 31) * 32] != 0;
        }

        static int[] read(File f) {
            if (!f.isFile() || f.length() < 4096) return new int[0];
            try (RandomAccessFile r = new RandomAccessFile(f, "r")) {
                byte[] b = new byte[4096];
                r.readFully(b);
                int[] h = new int[1024];
                for (int i = 0; i < 1024; i++) h[i] = (b[i * 4] & 255) << 24 | (b[i * 4 + 1] & 255) << 16
                    | (b[i * 4 + 2] & 255) << 8
                    | b[i * 4 + 3] & 255;
                return h;
            } catch (IOException e) {
                return new int[0];
            }
        }

        /** Every chunk in the files, nearest (cx, cz) first, at most {@code cap}. */
        List<Long> nearest(int cx, int cz, int cap) {
            List<long[]> found = new ArrayList<>();
            String[] files = dir.list((d, n) -> n.matches("r\\.-?\\d+\\.-?\\d+\\.mca"));
            if (files != null) for (String n : files) {
                String[] parts = n.split("\\.");
                int rx = Integer.parseInt(parts[1]), rz = Integer.parseInt(parts[2]);
                for (int i = 0; i < 1024; i++) {
                    int x = (rx << 5) + (i & 31), z = (rz << 5) + (i >> 5);
                    if (exists(x, z)) found.add(
                        new long[] { (long) (x - cx) * (x - cx) + (long) (z - cz) * (z - cz), WorldUtil.key(x, z) });
                }
            }
            found.sort((a, b) -> Long.compare(a[0], b[0]));
            List<Long> out = new ArrayList<>();
            for (int i = 0; i < found.size() && i < cap; i++) out.add(found.get(i)[1]);
            return out;
        }
    }

    // ---------------------------------------------------------------- live.census

    static void census() {
        if (!onCopy()) return;
        log("world folder " + root().getAbsolutePath());
        Su.census();
        for (String l : com.valier.magic.compat.quests.QuestCommand.run("status")) log("quests: " + l);
        QuestInstaller.Result q = QuestInstaller.last;
        check(
            q != null && q.error == null,
            "the quest installer ran by itself at boot, without an error (" + (q == null ? "no run" : q.summary())
                + ")");
        for (String l : RetroGen.INSTANCE.status()) log(l);
        for (String l : Features.describe()) log(l);
        for (String l : StructureRecords.describeAll()) log(l);
        int retroDims = 0;
        for (Dim d : dims()) {
            int files = d.regions.dir.list((x, n) -> n.endsWith(".mca")).length;
            log(
                String.format(
                    "dim %d: %s, %d region files, retro-gen %s, provider %s",
                    d.id,
                    d.kind,
                    files,
                    d.retro ? "on" : "off",
                    d.provider));
            if (d.retro) retroDims++;
        }
        check(retroDims >= 3, "retro-gen is on for the Overworld, the Nether, the End and the space dimensions here");
        WorldServer w = DimensionManager.getWorld(0);
        log(
            "Thrones of Stars registered: " + ThroneRegistry.of(w)
                .size());
    }

    // ---------------------------------------------------------------- live.players

    static void players() {
        if (!onCopy()) return;
        File dir = new File(root(), "playerdata");
        File[] files = dir.listFiles((d, n) -> n.endsWith(".dat"));
        check(
            files != null && files.length > 0,
            "the copy has saved players (" + (files == null ? 0 : files.length) + ")");
        if (files == null) return;
        WorldServer w = DimensionManager.getWorld(0);
        int read = 0, ours = 0, failures = 0, unlocked = 0, items = 0, teams = 0;
        for (File f : files) {
            String base = f.getName()
                .substring(
                    0,
                    f.getName()
                        .length() - 4);
            UUID id;
            try {
                id = UUID.fromString(base);
            } catch (IllegalArgumentException e) {
                continue;
            }
            try {
                NBTTagCompound tag;
                try (InputStream in = new FileInputStream(f)) {
                    tag = CompressedStreamTools.readCompressed(in);
                }
                read++;
                String name = Su.name(id);
                FakePlayer p = FakePlayerFactory
                    .get(w, new GameProfile(id, name == null ? "copy-" + base.substring(0, 8) : name));
                NBTTagCompound persisted = tag.getCompoundTag("ForgeData")
                    .getCompoundTag(EntityPlayerKeys.PERSISTED);
                p.getEntityData()
                    .setTag(EntityPlayerKeys.PERSISTED, persisted.copy());
                p.inventory.clearInventory(null, -1);
                p.inventory.readFromNBT(tag.getTagList("Inventory", 10));
                for (ItemStack s : p.inventory.mainInventory) if (s != null) items++;
                if (persisted.hasKey(ResearchData.KEY) || persisted.hasKey("ValierSorcery")
                    || persisted.hasKey("ValierMagic")) ours++;
                int before = ResearchData.of(p).done.size();
                Codex.login(p); // migrations, what needs nothing lit
                java.lang.reflect.Method scan = Codex.class
                    .getDeclaredMethod("scan", net.minecraft.entity.player.EntityPlayer.class);
                scan.setAccessible(true);
                scan.invoke(null, p); // their real inventory against every research's unlocks
                int after = ResearchData.of(p).done.size();
                unlocked += after - before;
                int tier = Knowledge.tier(p);
                Object att = PlayerAttunement.of(p);
                int points = PlayerAttunement.points(p), level = PlayerAttunement.level(p);
                String team = BlockEndgameMachine.teamOf(p);
                if (team != null && team.startsWith("team:")) teams++;
                log(
                    String.format(
                        "player %s (%s): %d items, research %d -> %d after login and an inventory scan, Starlight tier %d, attunement %s (%d points, level %d), Throne key %s",
                        p.getCommandSenderName(),
                        base.substring(0, 8),
                        countItems(p),
                        before,
                        after,
                        tier,
                        att,
                        points,
                        level,
                        team));
                p.inventory.clearInventory(null, -1);
                p.getEntityData()
                    .removeTag(EntityPlayerKeys.PERSISTED);
            } catch (Throwable t) {
                failures++;
                com.valier.magic.ValierMagic.LOG.error("live.players: " + f.getName(), t);
                log("player file " + f.getName() + " failed: " + t);
            }
        }
        check(
            failures == 0 && read > 0,
            read + " saved players read through Valier Magic's own readers, " + failures + " failures");
        log(
            ours + " of them had Valier Magic data already (the mod has never been on Valier), "
                + teams
                + " are in a ServerUtilities team, "
                + items
                + " stacks in their inventories, "
                + unlocked
                + " research lit by what they carry");
        check(ours == 0, "no player carries Valier Magic data yet, so nothing old has to be converted");
    }

    static int countItems(FakePlayer p) {
        int n = 0;
        for (ItemStack s : p.inventory.mainInventory) if (s != null) n++;
        return n;
    }

    /** EntityPlayer's persisted-data key, kept here so the file reads plainly. */
    static final class EntityPlayerKeys {

        static final String PERSISTED = net.minecraft.entity.player.EntityPlayer.PERSISTED_NBT_TAG;
    }

    // ---------------------------------------------------------------- live.thrones

    static void thrones() {
        if (!onCopy()) return;
        WorldServer w = DimensionManager.getWorld(0);
        ChunkCoordinates spawn = w.getSpawnPoint();
        int y = 250, x0 = spawn.posX, z0 = spawn.posZ;
        ThroneRegistry reg = ThroneRegistry.of(w);
        int before = reg.size();
        List<GameProfile> team = Su.biggestTeam();
        check(team.size() >= 2, "the copy has a ServerUtilities team with two or more players (" + team.size() + ")");
        if (team.size() < 2) return;
        GameProfile solo = Su.playerWithoutTeam(root());
        FakePlayer a = FakePlayerFactory.get(w, team.get(0)), b = FakePlayerFactory.get(w, team.get(1));
        String ka = BlockEndgameMachine.teamOf(a), kb = BlockEndgameMachine.teamOf(b);
        check(
            ka != null && ka.startsWith("team:") && ka.equals(kb),
            team.get(0)
                .getName() + " and "
                + team.get(1)
                    .getName()
                + " share one Throne key, their real team's ("
                + ka
                + ")");
        check(reg.get(ka) == null, "their team has no Throne yet");
        List<int[]> placed = new ArrayList<>();
        try {
            place(w, x0, y, z0, a);
            placed.add(new int[] { x0, y, z0 });
            int[] at = reg.get(ka);
            check(
                w.getBlock(x0, y, z0) == SorceryBlocks.endgame && at != null
                    && at[1] == x0
                    && at[2] == y
                    && at[3] == z0,
                "the first Throne for the team stands and is registered");
            place(w, x0 + 3, y, z0, b);
            placed.add(new int[] { x0 + 3, y, z0 });
            check(
                w.getBlock(x0 + 3, y, z0) != SorceryBlocks.endgame && Arrays.equals(reg.get(ka), at),
                "a teammate's second Throne drops back as an item; the first stays the team's");
            if (solo != null) {
                FakePlayer s = FakePlayerFactory.get(w, solo);
                String ks = BlockEndgameMachine.teamOf(s);
                place(w, x0 + 6, y, z0, s);
                placed.add(new int[] { x0 + 6, y, z0 });
                check(
                    ks != null && ks.startsWith("player:")
                        && w.getBlock(x0 + 6, y, z0) == SorceryBlocks.endgame
                        && reg.get(ks) != null,
                    "a player in no team (" + solo.getName() + ") is a team of their own and keeps a Throne");
            } else log("SKIP: every saved player is in a team");
        } finally {
            for (int[] p : placed)
                if (w.getBlock(p[0], p[1], p[2]) == SorceryBlocks.endgame) w.setBlockToAir(p[0], p[1], p[2]);
            @SuppressWarnings("unchecked")
            List<EntityItem> drops = w.getEntitiesWithinAABB(
                EntityItem.class,
                AxisAlignedBB.getBoundingBox(x0 - 2, y - 2, z0 - 2, x0 + 9, y + 3, z0 + 3));
            for (EntityItem e : drops) e.setDead();
            reg.forget(ka);
            if (solo != null) reg.forget("player:" + solo.getId());
        }
        check(reg.size() == before, "the Throne registry is back as it was (" + reg.size() + ")");
    }

    static void place(WorldServer w, int x, int y, int z, FakePlayer by) {
        w.setBlock(x, y, z, SorceryBlocks.endgame, BlockEndgameMachine.THRONE, 3);
        SorceryBlocks.endgame
            .onBlockPlacedBy(w, x, y, z, by, new ItemStack(SorceryBlocks.endgame, 1, BlockEndgameMachine.THRONE));
    }

    // ---------------------------------------------------------------- ServerUtilities

    static final class Su {

        static boolean loaded() {
            return cpw.mods.fml.common.Loader.isModLoaded("serverutilities") && serverutils.lib.data.Universe.loaded();
        }

        /** dim -> claimed chunk keys. */
        static Map<Integer, Set<Long>> claims() {
            Map<Integer, Set<Long>> out = new TreeMap<>();
            if (!loaded() || serverutils.data.ClaimedChunks.instance == null) return out;
            for (serverutils.data.ClaimedChunk c : serverutils.data.ClaimedChunks.instance.getAllChunks()) {
                serverutils.lib.math.ChunkDimPos p = c.getPos();
                out.computeIfAbsent(p.dim, k -> new HashSet<>())
                    .add(WorldUtil.key(p.posX, p.posZ));
            }
            return out;
        }

        static boolean claimed(int dim, int cx, int cz) {
            return loaded() && serverutils.data.ClaimedChunks.instance != null
                && serverutils.data.ClaimedChunks.instance
                    .getChunkTeam(new serverutils.lib.math.ChunkDimPos(cx, cz, dim)) != null;
        }

        static void census() {
            check(loaded(), "ServerUtilities loaded the copy's universe");
            if (!loaded()) return;
            serverutils.lib.data.Universe u = serverutils.lib.data.Universe.get();
            int players = 0;
            for (serverutils.lib.data.ForgePlayer p : u.getPlayers()) if (!p.isFake()) players++;
            log("ServerUtilities players: " + players);
            int teams = 0;
            for (serverutils.lib.data.ForgeTeam t : u.getTeams()) {
                if (!t.isValid() || t.getMembers()
                    .isEmpty()) continue;
                teams++;
                List<String> names = new ArrayList<>();
                for (serverutils.lib.data.ForgePlayer p : t.getMembers()) names.add(p.getName());
                log(
                    "team " + t.getId()
                        + " ("
                        + t.getUIDCode()
                        + ", "
                        + t.type
                        + "): "
                        + names
                        + ", "
                        + serverutils.data.ClaimedChunks.instance.getTeamChunks(t, java.util.OptionalInt.empty())
                            .size()
                        + " claimed chunks");
            }
            Map<Integer, Set<Long>> claims = claims();
            int total = 0;
            for (Map.Entry<Integer, Set<Long>> e : claims.entrySet()) {
                log(
                    "claims in dim " + e.getKey()
                        + ": "
                        + e.getValue()
                            .size());
                total += e.getValue()
                    .size();
            }
            check(
                total > 0 && teams > 0,
                "the copy's real claims are loaded: " + total + " chunks, " + teams + " teams");
        }

        static String name(UUID id) {
            if (!loaded()) return null;
            serverutils.lib.data.ForgePlayer p = serverutils.lib.data.Universe.get()
                .getPlayer(id);
            return p == null ? null : p.getName();
        }

        /** The members of the team with the most members (owner first). */
        static List<GameProfile> biggestTeam() {
            List<GameProfile> out = new ArrayList<>();
            if (!loaded()) return out;
            serverutils.lib.data.ForgeTeam best = null;
            for (serverutils.lib.data.ForgeTeam t : serverutils.lib.data.Universe.get()
                .getTeams())
                if (t.isValid() && (best == null || t.getMembers()
                    .size()
                    > best.getMembers()
                        .size()))
                    best = t;
            if (best == null) return out;
            serverutils.lib.data.ForgePlayer owner = best.getOwner();
            if (owner != null) out.add(new GameProfile(owner.getId(), owner.getName()));
            for (serverutils.lib.data.ForgePlayer p : best.getMembers()) if (owner == null || !p.getId()
                .equals(owner.getId())) out.add(new GameProfile(p.getId(), p.getName()));
            return out;
        }

        /** A saved player ServerUtilities knows in no team (or not at all). */
        static GameProfile playerWithoutTeam(File root) {
            File[] files = new File(root, "playerdata").listFiles((d, n) -> n.endsWith(".dat"));
            if (files == null) return null;
            Arrays.sort(files);
            for (File f : files) {
                try {
                    UUID id = UUID.fromString(
                        f.getName()
                            .substring(
                                0,
                                f.getName()
                                    .length() - 4));
                    serverutils.lib.data.ForgePlayer p = loaded() ? serverutils.lib.data.Universe.get()
                        .getPlayer(id) : null;
                    if (p == null || !p.hasTeam()) return new GameProfile(
                        id,
                        p == null ? "copy-" + id.toString()
                            .substring(0, 8) : p.getName());
                } catch (IllegalArgumentException ignored) {}
            }
            return null;
        }
    }

    // ---------------------------------------------------------------- live.sweep and live.recheck

    /** One area: the chunks to check, and those to load for it (them and their existing neighbours). */
    static final class Job {

        final Dim dim;
        final String label;
        final List<Long> inner = new ArrayList<>();
        final List<Long> load = new ArrayList<>();

        Job(Dim dim, String label) {
            this.dim = dim;
            this.label = label;
        }
    }

    /** Per dimension tallies. */
    static final class Tally {

        int targets, loaded, pendingAtLoad, workedOff, leftPending, claimedChunks, livedChunks, crystal, aquamarine,
            chunksWithCrystal, chunksWithAquamarine, oreInClaimed, oreInLived, notAllowedQueued, requeued, oreChanged,
            reloads, reloadedAtScan, edge;
        long maxInhabited;
    }

    /** Tick times, from the server's own record of each tick. */
    static final class Ticks {

        long n, sum, max, over50;
        final int[] hist = new int[401]; // 0.5 ms bins up to 200 ms

        void add(long nanos) {
            n++;
            sum += nanos;
            max = Math.max(max, nanos);
            if (nanos > 50_000_000L) over50++;
            hist[(int) Math.min(400, nanos / 500_000L)]++;
        }

        double p(double q) {
            long need = (long) Math.ceil(n * q), seen = 0;
            for (int i = 0; i < hist.length; i++) {
                seen += hist[i];
                if (seen >= need) return i * 0.5;
            }
            return 200;
        }

        String describe() {
            return n == 0 ? "no ticks"
                : String.format(
                    "%d ticks: mean %.1f ms, median %.1f ms, 95th %.1f ms, worst %.1f ms, %d over 50 ms",
                    n,
                    sum / 1e6 / n,
                    p(0.5),
                    p(0.95),
                    max / 1e6,
                    over50);
        }
    }

    static final class Sweep extends SelfTestStep {

        static final int LOAD_PER_TICK = 48, SCAN_PER_TICK = 32, TILE = 24, STALL_TICKS = 160, JOB_CAP = 2400;
        static final int LOAD = 0, WORK = 1, SCAN = 2;

        final boolean recheck;
        final List<Job> jobs = new ArrayList<>();
        final Map<Integer, Tally> tally = new TreeMap<>();
        final Map<Integer, Set<Long>> preloaded = new HashMap<>();
        final Map<Integer, Set<Long>> claims = new HashMap<>();
        final Ticks light = new Ticks(), heavy = new Ticks();
        final Map<String, long[]> before = new LinkedHashMap<>();
        /** recheck: what the sweep recorded, by "dim cx cz". */
        final Map<String, int[]> recorded = new HashMap<>();
        final List<String> lines = new ArrayList<>();
        final List<String> problems = new ArrayList<>();
        int jobAt = -1, phase, phaseTick, index, lastQueued, stall, lastKind = -1, structuresBefore, slow;
        Job job;
        WorldServer world;
        long startMillis;

        Sweep(boolean recheck) {
            this.recheck = recheck;
        }

        @Override
        public int timeoutTicks() {
            return 20 * 60 * 75;
        }

        @Override
        public void begin() throws Exception {
            if (!onCopy()) {
                done();
                return;
            }
            startMillis = System.currentTimeMillis();
            RetroGen.INSTANCE.resetTiming();
            for (Feature f : Features.all()) before.put(f.id, Features.counts(f.id, true));
            claims.putAll(Su.claims());
            List<Dim> dims = dims();
            if (recheck) planRecheck(dims);
            else planSweep(dims);
            Map<Integer, int[]> perDim = new TreeMap<>();
            for (Job j : jobs) {
                int[] c = perDim.computeIfAbsent(j.dim.id, k -> new int[3]);
                c[0]++;
                c[1] += j.inner.size();
                c[2] += j.load.size();
                tally.computeIfAbsent(j.dim.id, k -> new Tally()).targets += j.inner.size();
            }
            for (Map.Entry<Integer, int[]> e : perDim.entrySet()) log(
                String.format(
                    "plan dim %d: %d areas, %d chunks to check, %d loads with their neighbours",
                    e.getKey(),
                    e.getValue()[0],
                    e.getValue()[1],
                    e.getValue()[2]));
            for (String l : RetroGen.INSTANCE.status()) log("before: " + l);
            check(!jobs.isEmpty(), "there is land to " + (recheck ? "recheck" : "sweep"));
        }

        void planSweep(List<Dim> dims) {
            for (Dim d : dims) {
                Set<Long> targets = new HashSet<>();
                Set<Long> claimed = claims.getOrDefault(d.id, Collections.emptySet());
                if (d.id == 0) {
                    ChunkCoordinates s = DimensionManager.getWorld(0)
                        .getSpawnPoint();
                    int sx = s.posX >> 4, sz = s.posZ >> 4;
                    square(targets, sx, sz, 16);
                    square(targets, sx + 200, sz + 200, 20); // wild land, far from every claim
                } else if (d.id == -1) square(targets, 0, 0, 12);
                for (long k : claimed) square(targets, WorldUtil.keyX(k), WorldUtil.keyZ(k), 8);
                if (targets.isEmpty()) {
                    int cap = "personal".equals(d.kind) ? 400 : d.id == 1 ? 1600 : d.retro ? 100 : 49;
                    targets.addAll(d.regions.nearest(0, 0, cap));
                }
                targets.removeIf(k -> !d.regions.exists(WorldUtil.keyX(k), WorldUtil.keyZ(k)));
                tile(d, targets);
            }
        }

        void planRecheck(List<Dim> dims) throws IOException {
            File f = new File(root(), SWEPT);
            check(f.isFile(), "the sweep's record is there (" + f.getName() + ")");
            if (!f.isFile()) return;
            Map<Integer, Set<Long>> pick = new TreeMap<>();
            int n = 0;
            for (String line : Files.readAllLines(f.toPath(), StandardCharsets.UTF_8)) {
                if (line.startsWith("#")) {
                    if (line.startsWith("#structures ")) structuresBefore = Integer.parseInt(
                        line.substring(12)
                            .trim());
                    continue;
                }
                String[] p = line.trim()
                    .split(" ");
                if (p.length < 8) continue;
                int dim = Integer.parseInt(p[0]), cx = Integer.parseInt(p[1]), cz = Integer.parseInt(p[2]);
                int[] v = new int[5];
                for (int i = 0; i < 5; i++) v[i] = Integer.parseInt(p[3 + i]); // leftPending crystal aqua claimed lived
                recorded.put(dim + " " + cx + " " + cz, v);
                boolean near = v[3] == 1 || v[4] == 1;
                if (near || (n++ % 4) == 0) pick.computeIfAbsent(dim, k -> new HashSet<>())
                    .add(WorldUtil.key(cx, cz));
            }
            for (Dim d : dims) {
                Set<Long> s = pick.get(d.id);
                if (s != null) tile(d, s);
            }
        }

        static void square(Set<Long> out, int cx, int cz, int r) {
            for (int x = cx - r; x <= cx + r; x++) for (int z = cz - r; z <= cz + r; z++) out.add(WorldUtil.key(x, z));
        }

        void tile(Dim d, Set<Long> targets) {
            Map<Long, Job> byTile = new TreeMap<>();
            for (long k : targets) {
                int cx = WorldUtil.keyX(k), cz = WorldUtil.keyZ(k);
                long t = WorldUtil.key(Math.floorDiv(cx, TILE), Math.floorDiv(cz, TILE));
                byTile.computeIfAbsent(
                    t,
                    x -> new Job(
                        d,
                        "dim " + d.id + " area " + Math.floorDiv(cx, TILE) + "," + Math.floorDiv(cz, TILE))).inner
                            .add(k);
            }
            for (Job j : byTile.values()) {
                Set<Long> load = new HashSet<>();
                for (long k : j.inner) {
                    int cx = WorldUtil.keyX(k), cz = WorldUtil.keyZ(k);
                    for (int x = cx - 1; x <= cx + 1; x++) for (int z = cz - 1; z <= cz + 1; z++)
                        if (d.regions.exists(x, z)) load.add(WorldUtil.key(x, z));
                }
                j.load.addAll(load);
                Collections.sort(j.load);
                jobs.add(j);
            }
        }

        WorldServer worldFor(Dim d) {
            WorldServer w = DimensionManager.getWorld(d.id);
            if (w == null) {
                DimensionManager.initDimension(d.id);
                w = DimensionManager.getWorld(d.id);
                log("dim " + d.id + " loaded for the sweep");
            }
            if (w != null && !preloaded.containsKey(d.id)) {
                Set<Long> pre = new HashSet<>();
                for (Object o : w.theChunkProviderServer.loadedChunks) {
                    Chunk c = (Chunk) o;
                    pre.add(WorldUtil.key(c.xPosition, c.zPosition));
                }
                preloaded.put(d.id, pre);
            }
            return w;
        }

        @Override
        public void tick(int t) throws Exception {
            MinecraftServer server = MinecraftServer.getServer();
            if (t > 1 && lastKind >= 0) {
                long prev = server.tickTimeArray[(server.getTickCounter() + 99) % 100];
                if (lastKind == WORK) {
                    light.add(prev);
                    if (prev > 100_000_000L && slow++ < 25) log(
                        String.format(
                            "slow tick %.0f ms while %s sat loaded (tick %d of its wait)",
                            prev / 1e6,
                            job == null ? "the last area" : job.label,
                            phaseTick));
                } else heavy.add(prev);
            }
            if (job == null) {
                if (++jobAt >= jobs.size()) {
                    finish();
                    done();
                    return;
                }
                job = jobs.get(jobAt);
                world = worldFor(job.dim);
                phase = LOAD;
                phaseTick = index = stall = 0;
                lastQueued = Integer.MAX_VALUE;
                if (world == null) {
                    problems.add("dim " + job.dim.id + " would not load");
                    job = null;
                    return;
                }
            }
            phaseTick++;
            Tally ty = tally.get(job.dim.id);
            switch (phase) {
                case LOAD -> {
                    lastKind = LOAD;
                    Set<Long> inner = new HashSet<>(job.inner);
                    for (int n = 0; n < LOAD_PER_TICK && index < job.load.size(); n++, index++) {
                        long k = job.load.get(index);
                        int cx = WorldUtil.keyX(k), cz = WorldUtil.keyZ(k);
                        boolean was = world.theChunkProviderServer.chunkExists(cx, cz);
                        world.theChunkProviderServer.loadChunk(cx, cz);
                        if (!inner.contains(k)) continue;
                        if (!was) ty.loaded++;
                        int pending = Features.pending(world, cx, cz, ChunkMarkers.INSTANCE.get(world, cx, cz))
                            .size();
                        if (pending > 0) ty.pendingAtLoad++;
                        if (!job.dim.retro && RetroGen.INSTANCE.isQueued(world, cx, cz)) ty.notAllowedQueued++;
                        if (recheck) {
                            int[] v = recorded.get(job.dim.id + " " + cx + " " + cz);
                            if (v != null && v[0] == 0 && pending > 0) {
                                ty.requeued++;
                                if (problems.size() < 40)
                                    problems.add("dim " + job.dim.id + " chunk " + cx + "," + cz + " needs work again");
                            }
                        }
                    }
                    if (index >= job.load.size()) {
                        phase = WORK;
                        phaseTick = 0;
                    }
                }
                case WORK -> {
                    lastKind = WORK;
                    // autosaves queue unwatched chunks for unloading: keep this area loaded until it is done
                    for (long k : job.load) {
                        int cx = WorldUtil.keyX(k), cz = WorldUtil.keyZ(k);
                        if (!world.theChunkProviderServer.chunkExists(cx, cz)) ty.reloads++;
                        world.theChunkProviderServer.loadChunk(cx, cz);
                    }
                    int queued = 0;
                    for (long k : job.inner)
                        if (RetroGen.INSTANCE.isQueued(world, WorldUtil.keyX(k), WorldUtil.keyZ(k))) queued++;
                    if (queued < lastQueued) {
                        lastQueued = queued;
                        stall = 0;
                    } else stall++;
                    boolean settled = recheck ? phaseTick >= 40 : queued == 0 && phaseTick >= 3;
                    if (settled || stall > STALL_TICKS || phaseTick > JOB_CAP) {
                        if (!settled)
                            log(job.label + ": " + queued + " chunks still queued after " + phaseTick + " ticks");
                        phase = SCAN;
                        phaseTick = index = 0;
                    }
                }
                case SCAN -> {
                    lastKind = SCAN;
                    for (long k : job.load)
                        world.theChunkProviderServer.loadChunk(WorldUtil.keyX(k), WorldUtil.keyZ(k));
                    for (int n = 0; n < SCAN_PER_TICK && index < job.inner.size(); n++, index++)
                        scan(ty, job.inner.get(index));
                    if (index >= job.inner.size()) {
                        Set<Long> keep = preloaded.getOrDefault(job.dim.id, Collections.emptySet());
                        for (long k : job.load) if (!keep.contains(k)) world.theChunkProviderServer
                            .unloadChunksIfNotNearSpawn(WorldUtil.keyX(k), WorldUtil.keyZ(k));
                        if (jobAt % 10 == 0 || jobAt == jobs.size() - 1) log(
                            String.format(
                                "%s done (%d of %d); light ticks so far: %s",
                                job.label,
                                jobAt + 1,
                                jobs.size(),
                                light.describe()));
                        job = null;
                    }
                }
                default -> {}
            }
        }

        void scan(Tally ty, long k) {
            int cx = WorldUtil.keyX(k), cz = WorldUtil.keyZ(k);
            Chunk c = WorldUtil.chunkIfLoaded(world, cx, cz);
            if (c == null) { // an autosave queued it for unloading meanwhile: back it comes, as it was saved
                ty.reloadedAtScan++;
                c = world.theChunkProviderServer.loadChunk(cx, cz);
            }
            int left = Features.pending(world, cx, cz, ChunkMarkers.INSTANCE.get(world, cx, cz))
                .size();
            if (left > 0 && job.dim.retro) {
                // a chunk at the edge of the land ever generated: a feature that reads its neighbours waits for land
                // that isn't there yet (it runs once that land is generated)
                boolean edge = false;
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) if (!job.dim.regions.exists(cx + dx, cz + dz)) edge = true;
                if (edge) ty.edge++;
                else ty.leftPending++;
            }
            boolean claimed = Su.claimed(job.dim.id, cx, cz);
            boolean lived = c.inhabitedTime > SorceryConfig.maxInhabitedTicks;
            if (claimed) ty.claimedChunks++;
            if (lived) ty.livedChunks++;
            ty.maxInhabited = Math.max(ty.maxInhabited, c.inhabitedTime);
            int crystal = 0, aqua = 0;
            Block cb = SorceryBlocks.rockCrystalOre, ab = SorceryBlocks.aquamarineOre;
            for (ExtendedBlockStorage s : c.getBlockStorageArray()) {
                if (s == null || s.isEmpty()) continue;
                for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                    Block b = s.getBlockByExtId(x, y, z);
                    if (b == cb) crystal++;
                    else if (b == ab) aqua++;
                }
            }
            ty.crystal += crystal;
            ty.aquamarine += aqua;
            if (crystal > 0) ty.chunksWithCrystal++;
            if (aqua > 0) ty.chunksWithAquamarine++;
            if ((claimed || lived) && crystal + aqua > 0) {
                if (claimed) ty.oreInClaimed += crystal + aqua;
                if (lived) ty.oreInLived += crystal + aqua;
                if (problems.size() < 40) problems.add(
                    "dim " + job.dim.id
                        + " chunk "
                        + cx
                        + ","
                        + cz
                        + (claimed ? " (claimed)" : " (lived in)")
                        + ": "
                        + crystal
                        + " Rock Crystal, "
                        + aqua
                        + " Aquamarine");
            }
            if (recheck) {
                int[] v = recorded.get(job.dim.id + " " + cx + " " + cz);
                if (v != null && (v[1] != crystal || v[2] != aqua)) {
                    ty.oreChanged++;
                    if (problems.size() < 40)
                        problems.add("dim " + job.dim.id + " chunk " + cx + "," + cz + " ores changed on reload");
                }
            } else lines.add(
                job.dim.id + " "
                    + cx
                    + " "
                    + cz
                    + " "
                    + left
                    + " "
                    + crystal
                    + " "
                    + aqua
                    + " "
                    + (claimed ? 1 : 0)
                    + " "
                    + (lived ? 1 : 0));
        }

        void finish() throws IOException {
            for (String l : RetroGen.INSTANCE.status()) log("after: " + l);
            Tally all = new Tally();
            for (Map.Entry<Integer, Tally> e : tally.entrySet()) {
                Tally y = e.getValue();
                log(
                    String.format(
                        "dim %d: %d chunks checked (%d loaded now), %d needed retro-gen on load, %d still need it (and %d at the edge of generated land), %d claimed and %d lived-in chunks among them (most time spent in one: %d s); Rock Crystal %d in %d chunks, Aquamarine %d in %d chunks; ores in claimed chunks %d, in lived-in chunks %d%s",
                        e.getKey(),
                        y.targets,
                        y.loaded,
                        y.pendingAtLoad,
                        y.leftPending,
                        y.edge,
                        y.claimedChunks,
                        y.livedChunks,
                        y.maxInhabited / 20,
                        y.crystal,
                        y.chunksWithCrystal,
                        y.aquamarine,
                        y.chunksWithAquamarine,
                        y.oreInClaimed,
                        y.oreInLived,
                        y.reloads + y.reloadedAtScan > 0
                            ? ", " + (y.reloads + y.reloadedAtScan) + " chunks reloaded after autosaves"
                            : ""));
                all.targets += y.targets;
                all.pendingAtLoad += y.pendingAtLoad;
                all.leftPending += y.leftPending;
                all.claimedChunks += y.claimedChunks;
                all.livedChunks += y.livedChunks;
                all.oreInClaimed += y.oreInClaimed;
                all.oreInLived += y.oreInLived;
                all.notAllowedQueued += y.notAllowedQueued;
                all.requeued += y.requeued;
                all.oreChanged += y.oreChanged;
            }
            for (Feature f : Features.all()) {
                long[] b = before.get(f.id), a = Features.counts(f.id, true);
                if (b == null) continue;
                log(
                    String.format(
                        "feature %s: retro-gen this run %d placed, %d empty, %d rejected, %d waits",
                        f.id,
                        a[0] - b[0],
                        a[1] - b[1],
                        a[2] - b[2],
                        a[3] - b[3]));
            }
            int placed = 0, rejected = 0, nearClaim = 0, total = 0;
            Map<String, Integer> why = new TreeMap<>();
            for (WorldServer w : DimensionManager.getWorlds()) {
                StructureRecords r = StructureRecords.get(w);
                total += r.all()
                    .size();
                for (StructureRecords.Rec rec : r.all()) {
                    if (rec.time < startMillis) continue;
                    if (rec.state == StructureRecords.PLACED) {
                        placed++;
                        int d = nearestClaim(w.provider.dimensionId, rec.cx, rec.cz);
                        boolean bad = d <= MagicConfig.structureClaimRadius;
                        if (bad) nearClaim++;
                        log(
                            "structure " + rec.feature
                                + " placed in dim "
                                + w.provider.dimensionId
                                + " at "
                                + rec.x
                                + " "
                                + rec.y
                                + " "
                                + rec.z
                                + ", nearest claim "
                                + (d == Integer.MAX_VALUE ? "none in this dimension" : d + " chunks away")
                                + (bad ? " - TOO CLOSE" : ""));
                    } else {
                        rejected++;
                        String r0 = rec.reason == null ? "?" : rec.reason;
                        String reason = r0.startsWith("claimed") ? "claimed land nearby"
                            : r0.startsWith("players spent") ? "players spent time there"
                                : r0.startsWith("player block") ? "player blocks"
                                    : r0.startsWith("tile entity") ? "tile entities" : r0;
                        why.merge(reason, 1, Integer::sum);
                    }
                }
            }
            log(
                "structures decided this run: " + placed
                    + " placed, "
                    + rejected
                    + " rejected "
                    + why
                    + "; records in the world now "
                    + total);
            double[] tm = RetroGen.INSTANCE.timing();
            log(
                String.format(
                    "retro-gen: %.0f working ticks, %.3f ms per working tick on average, %.3f ms at most (budget %.2f ms, %d chunks a tick)",
                    tm[2],
                    tm[0],
                    tm[1],
                    MagicConfig.retrogenBudgetMs,
                    MagicConfig.retrogenMaxChunksPerTick));
            log("server ticks while areas sat loaded and retro-gen worked: " + light.describe());
            log(
                "server ticks while this test loaded or scanned areas (its own cost, not the server's): "
                    + heavy.describe());
            for (String l : Cost.describe()) log("cost: " + l);
            for (String p : problems) log("problem: " + p);

            if (!recheck) {
                check(all.pendingAtLoad > 0, "retro-gen had old chunks to work on: " + all.pendingAtLoad);
                check(
                    all.leftPending <= Math.max(5, all.pendingAtLoad / 100),
                    "retro-gen finished the land it was given: " + all.leftPending
                        + " of "
                        + all.pendingAtLoad
                        + " left");
                check(
                    tm[0] <= MagicConfig.retrogenBudgetMs + 0.5,
                    String.format("retro-gen kept to its budget: %.3f ms per working tick on average", tm[0]));
                check(
                    tm[1] <= MagicConfig.retrogenBudgetMs * 4 + 5,
                    String.format("retro-gen's worst tick: %.3f ms", tm[1]));
                check(
                    nearClaim == 0,
                    "no structure within " + MagicConfig.structureClaimRadius
                        + " chunks of a claim ("
                        + placed
                        + " placed)");
                writeSwept(total);
            } else {
                check(all.requeued == 0, "no chunk the sweep finished needed retro-gen again on this boot");
                check(all.oreChanged == 0, "no ore changed in reloaded chunks");
                check(
                    total >= structuresBefore,
                    "the structure records survived the restart (" + total + ", " + structuresBefore + " before)");
                QuestInstaller.Result q = QuestInstaller.last;
                // GTNH's core mod runs /bq_admin default load at every start while config/modpack-update exists
                if (new File("config", "modpack-update").exists()) check(
                    q != null && q.error == null && q.unchanged + q.added + q.updated > 0 && q.backup != null,
                    "GTNH reloaded its default quests on this boot (config/modpack-update is there); the installer put its line back after a backup ("
                        + (q == null ? "no run" : q.summary())
                        + ")");
                else check(
                    q != null && q.error == null && !q.changed() && q.backup == null,
                    "the quest installer changed nothing on this boot and wrote no backup ("
                        + (q == null ? "no run" : q.summary())
                        + ")");
            }
            check(
                all.oreInClaimed == 0,
                "no Valier Magic ore in a claimed chunk (" + all.claimedChunks + " claimed chunks checked)");
            check(all.oreInLived == 0, "no Valier Magic ore in a lived-in chunk (" + all.livedChunks + " checked)");
            check(
                all.notAllowedQueued == 0,
                "nothing queued in dimensions without retro-gen (Personal Spaces and others)");
            check(
                light.n > 0 && light.sum / 1e6 / light.n < 50,
                "the server held 20 ticks a second with the bases loaded: " + light.describe());
            double magic = 0;
            for (String part : new String[] { "Retro-gen" }) magic += Cost.stats(part)[1];
            log(String.format("Valier Magic's retro-gen took %.3f ms per tick over the last minute", magic));
        }

        int nearestClaim(int dim, int cx, int cz) {
            int best = Integer.MAX_VALUE;
            for (long k : claims.getOrDefault(dim, Collections.emptySet()))
                best = Math.min(best, Math.max(Math.abs(WorldUtil.keyX(k) - cx), Math.abs(WorldUtil.keyZ(k) - cz)));
            return best;
        }

        void writeSwept(int structures) throws IOException {
            File f = new File(root(), SWEPT);
            try (PrintWriter w = new PrintWriter(f, "UTF-8")) {
                w.println("# dim cx cz leftPending crystal aquamarine claimed lived");
                w.println("#structures " + structures);
                for (String l : lines) w.println(l);
            }
            log("sweep record: " + lines.size() + " chunks in " + f.getName());
        }
    }

    // ---------------------------------------------------------------- live.retrosweep and live.retrosweep2

    /**
     * {@code /vmagic retrogen sweep} on the copy. First boot ({@code live.retrosweep}): sweeps the Nether to the end
     * and the Overworld for {@code -Dvaliermagic.livecopy.sweepMinutes} (default 12) minutes, then leaves it running so
     * the restart has something to resume. Every finished tile's chunks are checked for Valier Magic ores before they
     * unload (none may be in a claimed or lived-in chunk). Tick times, heap and loaded chunks are sampled throughout.
     * Second boot ({@code live.retrosweep2}): the sweep picked up again by itself, from where it was, and moves on.
     */
    static final class SweepCommand extends SelfTestStep {

        final boolean resume;
        final Ticks ticks = new Ticks();
        long startMs, heapStart, heapMin = Long.MAX_VALUE, heapMax, overworldStart;
        int loadedStart, loadedMax, heldMax, oreInClaimed, oreInLived, chunksChecked, claimedChunks, livedChunks,
            crystal, aqua, reachZeroLeft, edgeWithOres;
        final List<String> problems = new ArrayList<>();
        final int minutes = Integer.getInteger("valiermagic.livecopy.sweepMinutes", 12);

        SweepCommand(boolean resume) {
            this.resume = resume;
        }

        @Override
        public int timeoutTicks() {
            return 20 * 60 * (minutes + 60);
        }

        /** Heap in use after the last garbage collection (not the garbage ZGC hasn't collected yet). */
        static long heap() {
            return com.valier.magic.worldgen.RetroSweep.liveHeapAfterGc();
        }

        static long gcCount() {
            long n = 0;
            for (java.lang.management.GarbageCollectorMXBean g : java.lang.management.ManagementFactory
                .getGarbageCollectorMXBeans()) n += Math.max(0, g.getCollectionCount());
            return n;
        }

        static int loadedChunks() {
            int n = 0;
            for (WorldServer w : DimensionManager.getWorlds()) n += w.theChunkProviderServer.getLoadedChunkCount();
            return n;
        }

        @Override
        public void begin() {
            if (!onCopy()) {
                done();
                return;
            }
            com.valier.magic.worldgen.RetroSweep sweep = com.valier.magic.worldgen.RetroSweep.INSTANCE;
            startMs = System.currentTimeMillis();
            heapStart = heap();
            loadedStart = loadedChunks();
            log(
                String.format(
                    "start: heap %,d MB used, %,d chunks loaded in %d dimensions",
                    heapStart >> 20,
                    loadedStart,
                    DimensionManager.getWorlds().length));
            for (String l : sweep.status()) log("status: " + l);
            if (resume) {
                com.valier.magic.worldgen.SweepData.Dim ow = sweep.dimState(0);
                overworldStart = ow == null ? 0 : ow.examined;
                check(sweep.running(), "the sweep picked up again by itself after the restart");
                check(
                    ow != null && ow.state == com.valier.magic.worldgen.SweepData.RUNNING
                        && ow.started
                        && ow.examined > 0,
                    "the Overworld carries on from region "
                        + (ow == null ? "?" : ow.rx + "," + ow.rz + " tile " + ow.tile)
                        + " with "
                        + (ow == null ? 0 : ow.examined)
                        + " chunks already looked at");
                com.valier.magic.worldgen.SweepData.Dim nether = sweep.dimState(-1);
                check(
                    nether != null && nether.state == com.valier.magic.worldgen.SweepData.DONE,
                    "the Nether stays done");
            } else {
                boolean auto = !"off".equalsIgnoreCase(MagicConfig.sweepAuto);
                if (auto) check(
                    sweep.running() && sweep.dimState(-1) != null
                        && sweep.dimState(-1).state != com.valier.magic.worldgen.SweepData.IDLE,
                    "the sweep started by itself at server start (auto = " + MagicConfig.sweepAuto + ")");
                if (!sweep.running()) for (String l : sweep.start(null)) log("start: " + l);
            }
            com.valier.magic.worldgen.RetroSweep.tileListener = this::checkTile;
        }

        /** Every 30 s: {seconds, heap after the last GC in MB}. */
        final List<long[]> heapSamples = new ArrayList<>();
        int pauseAt = -1, resumeAt = -1;
        long examinedAtPause, examinedAtResume;
        boolean pauseTested;

        static long examinedAll(com.valier.magic.worldgen.RetroSweep sweep) {
            long n = 0;
            for (int id : com.valier.magic.worldgen.RetroSweep.sweepableDims()) {
                com.valier.magic.worldgen.SweepData.Dim d = sweep.dimState(id);
                if (d != null) n += d.examined;
            }
            return n;
        }

        /**
         * Two minutes before the end: a player "joins" (the test stands in for the count). The sweep must let go of
         * its chunks and stop moving, then carry on once the server is empty again.
         */
        void playerCheck(com.valier.magic.worldgen.RetroSweep sweep, int t) {
            if (resume || pauseTested || "always".equalsIgnoreCase(MagicConfig.sweepAuto)) return;
            double elapsed = (System.currentTimeMillis() - startMs) / 60000.0;
            if (pauseAt < 0 && elapsed >= minutes - 2) {
                com.valier.magic.worldgen.RetroSweep.playersOverride = 1;
                pauseAt = t;
                examinedAtPause = examinedAll(sweep);
            } else if (pauseAt >= 0 && resumeAt < 0 && t == pauseAt + 200) {
                long now = examinedAll(sweep);
                check(
                    sweep.held() == 0 && now == examinedAtPause,
                    "a player joined: the sweep let go of its chunks at once and stopped (holds " + sweep.held()
                        + ", looked at "
                        + (now - examinedAtPause)
                        + " chunks in the 10 s)");
                com.valier.magic.worldgen.RetroSweep.playersOverride = null;
                resumeAt = t;
                examinedAtResume = now;
            } else if (resumeAt >= 0 && t == resumeAt + 600) {
                long now = examinedAll(sweep);
                check(
                    now > examinedAtResume,
                    "the server emptied: the sweep carried on by itself (" + (now - examinedAtResume)
                        + " chunks in 30 s)");
                pauseTested = true;
            }
        }

        /** A finished tile's chunks, still loaded: any Valier Magic ore must be outside claims and lived-in land. */
        void checkTile(WorldServer w, List<Long> keys) {
            Block cb = SorceryBlocks.rockCrystalOre, ab = SorceryBlocks.aquamarineOre;
            int lo = Math.max(0, Math.min(SorceryConfig.crystalMinY, SorceryConfig.aquamarineMinY) - 1) >> 4;
            int hi = Math.min(255, Math.max(SorceryConfig.crystalMaxY, SorceryConfig.aquamarineMaxY) + 1) >> 4;
            for (long k : keys) {
                int cx = WorldUtil.keyX(k), cz = WorldUtil.keyZ(k);
                Chunk c = WorldUtil.chunkIfLoaded(w, cx, cz);
                if (c == null) continue;
                chunksChecked++;
                // every feature that writes only into its own chunk (the ores) is done, at the edge of the land too
                boolean structureLeft = false, reachZero = false;
                for (com.valier.magic.worldgen.Feature f : com.valier.magic.worldgen.Features
                    .pending(w, cx, cz, com.valier.magic.worldgen.ChunkMarkers.INSTANCE.get(w, cx, cz))) {
                    if (f.reach() == 0) reachZero = true;
                    else structureLeft = true;
                }
                if (reachZero) {
                    reachZeroLeft++;
                    if (problems.size() < 20) problems.add(
                        "dim " + w.provider.dimensionId + " chunk " + cx + "," + cz + ": an ore feature still pending");
                } else if (structureLeft) edgeWithOres++;
                boolean claimed = Su.claimed(w.provider.dimensionId, cx, cz);
                boolean lived = c.inhabitedTime > SorceryConfig.maxInhabitedTicks;
                if (claimed) claimedChunks++;
                if (lived) livedChunks++;
                int n = 0;
                ExtendedBlockStorage[] st = c.getBlockStorageArray();
                for (int sy = lo; sy <= hi; sy++) {
                    ExtendedBlockStorage s = st[sy];
                    if (s == null || s.isEmpty()) continue;
                    for (int y = 0; y < 16; y++) for (int z = 0; z < 16; z++) for (int x = 0; x < 16; x++) {
                        Block b = s.getBlockByExtId(x, y, z);
                        if (b == cb) {
                            crystal++;
                            n++;
                        } else if (b == ab) {
                            aqua++;
                            n++;
                        }
                    }
                }
                if (n > 0 && (claimed || lived)) {
                    if (claimed) oreInClaimed += n;
                    if (lived) oreInLived += n;
                    if (problems.size() < 20) problems.add(
                        "dim " + w.provider.dimensionId
                            + " chunk "
                            + cx
                            + ","
                            + cz
                            + (claimed ? " (claimed)" : " (lived in)")
                            + ": "
                            + n
                            + " ores");
                }
            }
        }

        @Override
        public void tick(int t) {
            MinecraftServer server = MinecraftServer.getServer();
            if (t > 1) ticks.add(server.tickTimeArray[(server.getTickCounter() + 99) % 100]);
            com.valier.magic.worldgen.RetroSweep sweep = com.valier.magic.worldgen.RetroSweep.INSTANCE;
            heldMax = Math.max(heldMax, sweep.held());
            if (t % 600 == 0) { // every 30 s
                long h = heap();
                heapMin = Math.min(heapMin, h);
                heapMax = Math.max(heapMax, h);
                int loaded = loadedChunks();
                loadedMax = Math.max(loadedMax, loaded);
                heapSamples.add(new long[] { t / 20, h >> 20 });
                int markers = 0, queued = com.valier.magic.worldgen.RetroGen.INSTANCE.queuedTotal();
                for (WorldServer w : DimensionManager.getWorlds())
                    markers += com.valier.magic.worldgen.ChunkMarkers.INSTANCE.size(w);
                log(
                    String.format(
                        "t=%d s: heap after the last GC %,d MB (%d GCs so far), %,d chunks loaded, the sweep holds %d, chunk markers kept %d, retro-gen queue %d, %d worlds; %s",
                        t / 20,
                        h >> 20,
                        gcCount(),
                        loaded,
                        sweep.held(),
                        markers,
                        queued,
                        DimensionManager.getWorlds().length,
                        ticks.describe()));
            }
            playerCheck(sweep, t);
            if (t % 2400 == 0) for (String l : sweep.status()) log("status: " + l);
            com.valier.magic.worldgen.SweepData.Dim nether = sweep.dimState(-1), ow = sweep.dimState(0);
            boolean netherDone = nether != null && nether.state == com.valier.magic.worldgen.SweepData.DONE;
            int wantMinutes = resume ? Integer.getInteger("valiermagic.livecopy.resumeMinutes", 3) : minutes;
            boolean enough = (System.currentTimeMillis() - startMs) / 60000.0 >= wantMinutes;
            if ((netherDone || resume) && enough) {
                finish(sweep, nether, ow);
                done();
            }
        }

        void finish(com.valier.magic.worldgen.RetroSweep sweep, com.valier.magic.worldgen.SweepData.Dim nether,
            com.valier.magic.worldgen.SweepData.Dim ow) {
            com.valier.magic.worldgen.RetroSweep.tileListener = null;
            for (String l : sweep.status()) log("status: " + l);
            long heapEnd = heap();
            int loadedEnd = loadedChunks();
            log(
                String.format(
                    "memory (heap in use after the last garbage collection): %,d MB at the start, %,d MB at the end (%,d to %,d MB in the 30 s samples); chunks loaded %,d at the start, %,d at the end, %,d at most; the sweep held %d at most",
                    heapStart >> 20,
                    heapEnd >> 20,
                    heapMin == Long.MAX_VALUE ? 0 : heapMin >> 20,
                    heapMax >> 20,
                    loadedStart,
                    loadedEnd,
                    loadedMax,
                    heldMax));
            log("ticks while the sweep ran (everything the server did): " + ticks.describe());
            log(
                String.format(
                    "checked %,d finished chunks: %,d claimed, %,d lived-in; Rock Crystal %d, Aquamarine %d; ores in claimed chunks %d, in lived-in chunks %d",
                    chunksChecked,
                    claimedChunks,
                    livedChunks,
                    crystal,
                    aqua,
                    oreInClaimed,
                    oreInLived));
            for (String p : problems) log("problem: " + p);
            Map<Integer, Set<Long>> claims = Su.claims();
            int placed = 0, near = 0;
            for (WorldServer w : DimensionManager.getWorlds()) for (StructureRecords.Rec r : StructureRecords.get(w)
                .all()) {
                    if (r.time < startMs || r.state != StructureRecords.PLACED) continue;
                    placed++;
                    int best = Integer.MAX_VALUE;
                    for (long k : claims.getOrDefault(w.provider.dimensionId, Collections.emptySet())) best = Math
                        .min(best, Math.max(Math.abs(WorldUtil.keyX(k) - r.cx), Math.abs(WorldUtil.keyZ(k) - r.cz)));
                    log(
                        "structure " + r.feature
                            + " placed in dim "
                            + w.provider.dimensionId
                            + " at "
                            + r.x
                            + " "
                            + r.y
                            + " "
                            + r.z
                            + ", nearest claim "
                            + (best == Integer.MAX_VALUE ? "none" : best + " chunks"));
                    if (best <= MagicConfig.structureClaimRadius) near++;
                }
            if (!resume) {
                check(
                    nether != null && nether.state == com.valier.magic.worldgen.SweepData.DONE && nether.examined > 0,
                    "the Nether was swept to the end: " + (nether == null ? "?"
                        : nether.examined + " chunks, "
                            + nether.needed
                            + " needed a feature, "
                            + nether.worked
                            + " finished, "
                            + nether.waiting
                            + " waiting at the edge"));
                long[] hc = sweep.holdCounts();
                log(
                    "chunks the tiles needed that were loaded already: " + hc[0]
                        + "; loaded again after something else unloaded them: "
                        + hc[1]);
                check(
                    nether != null && nether.timedOut <= Math.max(1, nether.needed / 1000),
                    "retro-gen finished every Nether chunk it could: " + (nether == null ? "?"
                        : nether.timedOut + " timed out; "
                            + nether.waiting
                            + " wait for land next to them that was never generated (they get it when it is)"));
                check(
                    ow != null && ow.examined > 0 && ow.state == com.valier.magic.worldgen.SweepData.RUNNING,
                    "the Overworld is part-swept and still running for the restart: " + (ow == null ? 0 : ow.examined)
                        + " chunks");
            } else {
                check(
                    ow != null && ow.examined > overworldStart,
                    "after the restart the Overworld moved on: " + overworldStart
                        + " -> "
                        + (ow == null ? 0 : ow.examined)
                        + " chunks");
                for (String l : sweep.stop()) log("stop: " + l);
                check(!sweep.running(), "sweep stop stops it");
            }
            check(
                oreInClaimed == 0,
                "no Valier Magic ore in a claimed chunk among the " + chunksChecked
                    + " swept ("
                    + claimedChunks
                    + " claimed)");
            check(oreInLived == 0, "no Valier Magic ore in a lived-in chunk among them (" + livedChunks + " lived-in)");
            check(
                reachZeroLeft == 0,
                "every swept chunk has its ores done, edge chunks too (" + reachZeroLeft
                    + " left; "
                    + edgeWithOres
                    + " chunks wait only for a structure)");
            check(
                near == 0,
                "no structure within " + MagicConfig.structureClaimRadius
                    + " chunks of a claim ("
                    + placed
                    + " placed)");
            check(
                ticks.n > 0 && ticks.sum / 1e6 / ticks.n < 50,
                "the server held 20 ticks a second during the sweep: " + ticks.describe());
            int bound = 5 * (com.valier.magic.worldgen.RetroSweep.TILE + 2)
                * (com.valier.magic.worldgen.RetroSweep.TILE + 2);
            check(heldMax <= bound, "the sweep never held more than a few tiles' chunks (" + heldMax + ")");
            if (!resume) {
                check(pauseTested, "the player check ran (a join stops the sweep, an empty server starts it again)");
                heapVerdict();
            }
        }

        /**
         * The heap after garbage collection over the run (from 5 minutes in, once the server has settled): no steady
         * climb. A least-squares slope in MB per minute, and the last third's median against the first third's.
         */
        void heapVerdict() {
            List<long[]> s = new ArrayList<>();
            for (long[] x : heapSamples) if (x[0] >= 300 && x[1] > 0) s.add(x);
            if (s.size() < 30) { // under about 20 minutes of samples a trend is noise: the long run decides
                log(
                    "heap after GC: " + s.size()
                        + " samples from 5 minutes on, too few to judge a trend (the 45-minute run does)");
                return;
            }
            double mx = 0, my = 0;
            for (long[] x : s) {
                mx += x[0] / 60.0;
                my += x[1];
            }
            mx /= s.size();
            my /= s.size();
            double num = 0, den = 0;
            for (long[] x : s) {
                num += (x[0] / 60.0 - mx) * (x[1] - my);
                den += (x[0] / 60.0 - mx) * (x[0] / 60.0 - mx);
            }
            double slope = den == 0 ? 0 : num / den;
            int third = s.size() / 3;
            long first = median(s.subList(0, third)), last = median(s.subList(s.size() - third, s.size()));
            StringBuilder series = new StringBuilder();
            for (long[] x : heapSamples) series.append(x[1])
                .append(' ');
            log(
                "heap after GC, MB, every 30 s: " + series.toString()
                    .trim());
            log(
                String.format(
                    "heap after GC from 5 min on: first third median %,d MB, last third median %,d MB, trend %+.1f MB per minute over %.0f minutes",
                    first,
                    last,
                    slope,
                    (s.get(s.size() - 1)[0] - s.get(0)[0]) / 60.0));
            check(
                slope <= 10 && last <= first + 768,
                String.format(
                    "the heap that stays after garbage collection is flat over the sweep (%+.1f MB a minute; %,d -> %,d MB): the rise in plain heap use is garbage, not a leak",
                    slope,
                    first,
                    last));
        }

        static long median(List<long[]> l) {
            long[] v = new long[l.size()];
            for (int i = 0; i < v.length; i++) v[i] = l.get(i)[1];
            Arrays.sort(v);
            return v.length == 0 ? 0 : v[v.length / 2];
        }

        @Override
        public void cleanup() {
            com.valier.magic.worldgen.RetroSweep.tileListener = null;
            com.valier.magic.worldgen.RetroSweep.playersOverride = null;
        }
    }
}
