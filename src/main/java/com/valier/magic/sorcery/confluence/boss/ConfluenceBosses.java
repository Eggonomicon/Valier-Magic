package com.valier.magic.sorcery.confluence.boss;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.valier.magic.ValierMagic;
import com.valier.magic.sorcery.confluence.ConfluenceConfig;
import com.valier.magic.sorcery.confluence.ItemBossTrophy;
import com.valier.magic.sorcery.confluence.SorceryConfluence;
import com.valier.magic.worldgen.Claims;
import com.valier.magic.worldgen.WorldUtil;

/**
 * The bosses called at Confluence Circles, HV to UEV (the proposal's "Bosses"). A Calling asks {@link #blocked} first
 * and then {@link #summon}s. Every rule that keeps a shared server safe lives here: only where the summoner may build,
 * never in a Personal Space, on open ground, at most {@code maxAlive} on the server and one per circle.
 */
public final class ConfluenceBosses {

    private ConfluenceBosses() {}

    private static final Map<String, BossDef> DEFS = new LinkedHashMap<>();

    /** Bosses seen ticking in the last two seconds (loaded from disk too), for the server cap. */
    private static final Map<EntityConfluenceBoss, Long> LIVE = new WeakHashMap<>();

    static {
        def(
            "cinder_warden",
            3,
            "HV",
            300,
            8,
            0.0f,
            0,
            BossDef.Sky.NIGHT,
            "ancient_motive_core",
            w -> one(new EntityCinderWarden(w)));
        def(
            "starfallen_knight",
            4,
            "EV",
            500,
            10,
            0.10f,
            1,
            BossDef.Sky.FULL_MOON,
            "celestial_focus",
            w -> one(new EntityStarfallenKnight(w)));
        def("twin_lights", 5, "IV", 450, 12, 0.20f, 2, BossDef.Sky.ANY, "ember_focus,star_focus", w -> {
            EntityTwinLight a = new EntityTwinLight(w), b = new EntityTwinLight(w);
            a.setArt(ArtDamage.EMBER);
            b.setArt(ArtDamage.STAR);
            return new EntityConfluenceBoss[] { a, b };
        });
        def(
            "hollow_colossus",
            6,
            "LuV",
            1200,
            16,
            0.30f,
            3,
            BossDef.Sky.ANY,
            "broken_automaton_core",
            w -> one(new EntityHollowColossus(w)));
        def(
            "dissonant",
            7,
            "ZPM",
            1600,
            18,
            0.35f,
            4,
            BossDef.Sky.ANY,
            "unbalanced_focus,unbalanced_focus",
            w -> one(new EntityDissonant(w)));
        def(
            "starless",
            8,
            "UV",
            2200,
            22,
            0.40f,
            5,
            BossDef.Sky.NEW_MOON,
            "starmetal_lens_focus",
            w -> one(new EntityStarless(w)));
        def(
            "aurora_serpent",
            9,
            "UHV",
            3000,
            26,
            0.45f,
            6,
            BossDef.Sky.OPEN_SKY,
            "aurora_focus",
            w -> one(new EntityAuroraSerpent(w)));
        def(
            "forge_father",
            10,
            "UEV",
            4000,
            30,
            0.50f,
            7,
            BossDef.Sky.ANY,
            "reawakened_core",
            w -> one(new EntityForgeFather(w)));
        // the realm's (1.5): no Calling; the realm spawns them in their arenas (summon(...) with the realm's team).
        // The Warden of the Dim Isle drops Embers' Warden Key of the Dim Isle (valiermagic:warden_key, meta 2).
        register(
            "dim_warden",
            11,
            "UIV",
            5000,
            34,
            0.55f,
            -1,
            BossDef.Sky.ANY,
            "",
            w -> one(new EntityDimWarden(w)),
            () -> {
                net.minecraft.item.Item k = cpw.mods.fml.common.registry.GameRegistry
                    .findItem("valiermagic", "warden_key");
                return k == null ? null : new ItemStack(k, 1, 2);
            });
        register("last_light", 13, "UXV", 8000, 40, 0.60f, 8, BossDef.Sky.ANY, "", w -> one(new EntityLastLight(w)));
    }

    /**
     * Adds a boss to the framework (1.5, public for Embers' realm bosses): art wards, the leash to its home, hit rules,
     * the server cap, its Codex event and its drop. {@code foci} are the Calling's foci (ItemRiteFocus names, comma
     * separated); empty for a realm boss, which has no Calling (spawn it with {@link #summon}, home = where it stands
     * guard). {@code trophyMeta} is its Valier trophy, or -1 for none (drop your own in {@code onDeath}, or use the
     * overload with a drop). Register in preInit or init, before Sorcery's rites are registered.
     */
    public static void register(String id, int age, String ageName, float hp, float dmg, float armour, int trophyMeta,
        BossDef.Sky sky, String foci, java.util.function.Function<World, EntityConfluenceBoss[]> factory) {
        register(id, age, ageName, hp, dmg, armour, trophyMeta, sky, foci, factory, null);
    }

    /** As above, with its drop given by {@code drop} (null from it: nothing) instead of a Valier trophy. */
    public static synchronized void register(String id, int age, String ageName, float hp, float dmg, float armour,
        int trophyMeta, BossDef.Sky sky, String foci,
        java.util.function.Function<World, EntityConfluenceBoss[]> factory,
        java.util.function.Supplier<ItemStack> drop) {
        if (DEFS.containsKey(id)) throw new IllegalArgumentException("boss " + id + " registered twice");
        boolean realm = foci == null || foci.trim()
            .isEmpty();
        String[] f = realm ? new String[0] : foci.split(",");
        DEFS.put(id, new BossDef(id, age, ageName, hp, dmg, armour, trophyMeta, sky, f, factory, realm, drop));
    }

    private static void def(String id, int age, String ageName, float hp, float dmg, float armour, int trophy,
        BossDef.Sky sky, String foci, java.util.function.Function<World, EntityConfluenceBoss[]> f) {
        DEFS.put(id, new BossDef(id, age, ageName, hp, dmg, armour, trophy, sky, foci.split(","), f));
    }

    private static EntityConfluenceBoss[] one(EntityConfluenceBoss b) {
        return new EntityConfluenceBoss[] { b };
    }

    public static BossDef def(String id) {
        return DEFS.get(id);
    }

    public static List<BossDef> all() {
        return Collections.unmodifiableList(new ArrayList<>(DEFS.values()));
    }

    /** The boss's drop: a plain, tradeable item ({@code valiermagic:boss_trophy}, oredict {@code trophy<Name>}). */
    /** What the boss drops: its Valier trophy, its own drop, or null for nothing. */
    public static ItemStack trophy(String id) {
        BossDef d = DEFS.get(id);
        if (d == null) return null;
        if (d.drop != null) {
            ItemStack s = d.drop.get();
            return s == null ? null : s.copy();
        }
        return d.trophyMeta < 0 || SorceryConfluence.trophy == null ? null
            : new ItemStack(SorceryConfluence.trophy, 1, d.trophyMeta);
    }

    // ------------------------------------------------------------------ live bosses

    static void seen(EntityConfluenceBoss b) {
        LIVE.put(b, b.worldObj.getTotalWorldTime());
    }

    static void gone(EntityConfluenceBoss b) {
        LIVE.remove(b);
    }

    /** Bosses alive on the server (seen ticking in the last 2 seconds; a twin pair counts once). */
    public static int alive() {
        Set<String> seenPairs = new java.util.HashSet<>();
        int n = 0;
        for (Map.Entry<EntityConfluenceBoss, Long> e : LIVE.entrySet()) {
            EntityConfluenceBoss b = e.getKey();
            if (b == null || b.isDead || b.worldObj.getTotalWorldTime() - e.getValue() > 40) continue;
            String pair = b.pairKey();
            if (pair != null && !seenPairs.add(pair)) continue;
            n++;
        }
        return n;
    }

    /** The live boss with this UUID (a circle remembers the one it called), or null. */
    public static EntityConfluenceBoss find(UUID id) {
        if (id == null) return null;
        for (EntityConfluenceBoss b : LIVE.keySet()) if (b != null && !b.isDead && id.equals(b.getUniqueID())) return b;
        return null;
    }

    /** A live boss called at the stone (x, y, z) of this world (one per circle), or null. */
    public static EntityConfluenceBoss aliveAt(World w, int x, int y, int z) {
        for (Map.Entry<EntityConfluenceBoss, Long> e : LIVE.entrySet()) {
            EntityConfluenceBoss b = e.getKey();
            if (b == null || b.isDead || b.worldObj != w || w.getTotalWorldTime() - e.getValue() > 40) continue;
            if (b.homeX() == x && b.homeY() == y && b.homeZ() == z) return b;
        }
        return null;
    }

    /** True if every entity of boss {@code id} has a free spot in the arena (nothing is spawned). */
    public static boolean canPlace(World w, int x, int y, int z, String id) {
        BossDef d = DEFS.get(id);
        if (d == null) return false;
        EntityConfluenceBoss[] bs = d.factory.apply(w);
        for (int i = 0; i < bs.length; i++) if (spot(w, bs[i], x, y, z, i * Math.PI) == null) return false;
        return true;
    }

    // ------------------------------------------------------------------ calling

    /**
     * Null when boss {@code id} may be called at the stone (x, y, z) by {@code team}, else why not (for the player and
     * WAILA). Checks the config switch, the server cap, the sky, a Personal Space, claims over the whole arena and open
     * ground. A circle's own one-boss rule is the caller's ({@link #find} its last boss).
     */
    public static String blocked(World w, int x, int y, int z, String id, String team) {
        BossDef d = DEFS.get(id);
        if (d == null) return "no such boss: " + id;
        if (!ConfluenceConfig.bosses) return "boss Callings are off on this server";
        if (alive() >= ConfluenceConfig.maxAlive)
            return "the server already has " + alive() + " called bosses (at most " + ConfluenceConfig.maxAlive + ")";
        if (WorldUtil.isPersonalSpace(w)) return "no boss can be called in a Personal Space";
        String sky = skyBlocked(w, x, y, z, d.sky);
        if (sky != null) return sky;
        int r = ConfluenceConfig.arenaRadius;
        if (!Claims.allowedFor(w, (x - r) >> 4, (z - r) >> 4, (x + r) >> 4, (z + r) >> 4, team))
            return "the arena (" + r + " blocks around the stone) reaches into land claimed by another team";
        if (!openGround(w, x, y, z)) return "the arena needs open ground around the stone";
        return null;
    }

    /** Night by the sun's angle (the world's own day flag lags a tick behind a time change). */
    public static boolean night(World w) {
        float a = w.getCelestialAngle(1f);
        return a > 0.27f && a < 0.73f;
    }

    static String skyBlocked(World w, int x, int y, int z, BossDef.Sky sky) {
        if (sky == BossDef.Sky.ANY) return null;
        if (w.provider.hasNoSky) return "this Calling needs a sky";
        switch (sky) {
            case NIGHT:
                return night(w) ? null : "this Calling needs night";
            case FULL_MOON:
                if (!night(w)) return "this Calling needs night under a full moon";
                return w.provider.getMoonPhase(w.getWorldTime()) == 0 ? null : "this Calling needs a full moon";
            case NEW_MOON:
                if (!night(w)) return "this Calling needs a moonless night";
                return w.provider.getMoonPhase(w.getWorldTime()) == 4 ? null
                    : "this Calling needs a moonless night (new moon)";
            case OPEN_SKY:
                return w.canBlockSeeTheSky(x, y + 1, z) ? null : "this Calling needs open sky above the stone";
            default:
                return null;
        }
    }

    /** Mostly air in a 9 x 9 x 4 box above the stone's level: a boss has room and players can see it. */
    static boolean openGround(World w, int x, int y, int z) {
        int solid = 0, all = 0;
        for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) for (int dy = 1; dy <= 4; dy++) {
            all++;
            if (w.getBlock(x + dx, y + dy, z + dz)
                .getMaterial()
                .blocksMovement()) solid++;
        }
        return solid * 5 <= all; // at most 20% solid
    }

    /**
     * Calls boss {@code id} at the stone (x, y, z) for {@code team} (call {@link #blocked} first). Returns the bosses
     * spawned (two for the Twin Lights), or an empty list if no spot in the arena fits them.
     */
    public static List<EntityConfluenceBoss> summon(World w, int x, int y, int z, String id, String team, UUID summoner,
        String summonerName) {
        BossDef d = DEFS.get(id);
        List<EntityConfluenceBoss> out = new ArrayList<>();
        if (d == null || w.isRemote) return out;
        EntityConfluenceBoss[] bs = d.factory.apply(w);
        String pair = bs.length > 1 ? UUID.randomUUID()
            .toString() : null;
        for (int i = 0; i < bs.length; i++) {
            EntityConfluenceBoss b = bs[i];
            b.setHome(x, y, z, team, summoner, summonerName, pair);
            double[] spot = spot(w, b, x, y, z, i * Math.PI);
            if (spot == null) {
                for (EntityConfluenceBoss o : out) o.setDead();
                out.clear();
                return out;
            }
            b.setLocationAndAngles(spot[0], spot[1], spot[2], w.rand.nextFloat() * 360f, 0f);
            b.onSummoned();
            // A Forge listener can veto this spawn even after the arena passes the geometry checks.
            if (!w.spawnEntityInWorld(b) || b.isDead) {
                b.setDead();
                for (EntityConfluenceBoss o : out) o.setDead();
                out.clear();
                return out;
            }
            seen(b); // counts at once (for the cap and one boss per circle), not only after its first second
            out.add(b);
        }
        for (EntityConfluenceBoss b : out) b.linkPair(out);
        ValierMagic.LOG.info(
            "Valier Magic: {} called in dim {} at {} {} {} by {} ({})",
            id,
            w.provider.dimensionId,
            x,
            y,
            z,
            summonerName,
            team);
        return out;
    }

    /** A free spot 5 to 8 blocks from the stone, on solid ground with room for the boss; null if none. */
    static double[] spot(World w, EntityConfluenceBoss b, int x, int y, int z, double angle0) {
        for (int tries = 0; tries < 24; tries++) {
            double a = angle0 + tries * 0.9, dist = 5 + (tries % 4);
            int bx = x + MathHelper.floor_double(Math.cos(a) * dist),
                bz = z + MathHelper.floor_double(Math.sin(a) * dist);
            for (int by = y + 3; by >= y - 3; by--) {
                if (!w.getBlock(bx, by - 1, bz)
                    .getMaterial()
                    .blocksMovement() && !b.flies()) continue;
                double px = bx + 0.5, py = by + (b.flies() ? 2 : 0), pz = bz + 0.5;
                AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
                    px - b.width / 2,
                    py,
                    pz - b.width / 2,
                    px + b.width / 2,
                    py + b.height,
                    pz + b.width / 2);
                if (w.getCollidingBoundingBoxes(b, box)
                    .isEmpty() && !w.isAnyLiquid(box)) return new double[] { px, py, pz };
            }
        }
        return null;
    }

    /** Players within {@code r} blocks of a point (bosses act only on players). */
    @SuppressWarnings("unchecked")
    static List<EntityPlayer> playersNear(World w, double x, double y, double z, double r) {
        return w.getEntitiesWithinAABB(
            EntityPlayer.class,
            AxisAlignedBB.getBoundingBox(x - r, y - r, z - r, x + r, y + r, z + r));
    }

    /** Lang key for a trophy, for code that only has the id. */
    public static String trophyName(String id) {
        BossDef d = DEFS.get(id);
        return d == null || d.trophyMeta < 0 || d.trophyMeta >= ItemBossTrophy.NAMES.length ? id
            : ItemBossTrophy.NAMES[d.trophyMeta];
    }
}
