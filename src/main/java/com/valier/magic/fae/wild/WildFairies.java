package com.valier.magic.fae.wild;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IWorldAccess;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.event.world.WorldEvent;

import com.valier.magic.fae.FaeConfig;
import com.valier.magic.fae.genetics.FaeGenome;
import com.valier.magic.fae.genetics.FaeSpecies;
import com.valier.magic.fae.genetics.Hours;
import com.valier.magic.fae.genetics.Trait;
import com.valier.magic.fae.item.ItemFae;
import com.valier.magic.fae.world.FaeWorldGen;
import com.valier.magic.perf.Cost;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Wild fairies (the user, 4 Dec 2026: "real mobs: wild fairies", caught with a net; finding them by breaking Fairy
 * Hollows
 * stays): who spawns where, the caps, catching, and a list of the live ones per world.
 * <p>
 * <b>Spawning</b> is ours, not the vanilla mob spawner's: every {@code fae.wildInterval} ticks (5 s) a round makes one
 * try per player (at most {@code fae.wildPlayersPerRound}): a point 10 to 28 blocks off, in a chunk already loaded,
 * where the biome's own fae (the Fairy Hollows' table: the Faewood 0.6, a themed biome 0.15, an ordinary forest, plain,
 * cold land or shore 0.03, times {@code fae.wildChance}) may come out at this hour and in this weather. A small group
 * (1-2) of one species appears over the ground. <b>Caps:</b> {@code fae.wildPerChunk} in a chunk,
 * {@code fae.wildPerPlayer} round a player ({@code fae.wildRadius}), {@code fae.wildMax} in a world. With no player in
 * a
 * world a round costs one list check. The Overworld only (the Fae Wilds later).
 * <p>
 * <b>The live list</b> is kept from the world's own entity added/removed calls ({@link Access}, an
 * {@link IWorldAccess}), so it is exact (a chunk that unloads takes its fae off it) and counting is a walk over a few
 * dozen entries, never over the world's entities.
 * <p>
 * Light and dark fae: the family is the look ({@code FairyLook}); when a species comes out is its hours trait (day,
 * twilight, night), so the dark family's night and twilight kinds fill the Faewood after dark.
 */
public final class WildFairies {

    private WildFairies() {}

    /** The line in {@code /vmagic cost}: every wild fairy's tick and every spawn round. */
    public static final String COST = "Wild fairies";
    public static final Events EVENTS = new Events();
    private static final Map<World, List<EntityWildFairy>> LIVE = new WeakHashMap<>();
    private static final Random RAND = new Random();
    private static int cursor;
    /** For the self-tests: fae spawned, caught, vanished; spawn rounds run; tries; cap refusals. */
    public static long spawned, caught, vanished, rounds, tries, capped;

    /** The wild fairies alive in a world now (server); any that died this tick are dropped first. */
    public static List<EntityWildFairy> live(World w) {
        List<EntityWildFairy> l = LIVE.get(w);
        if (l == null) {
            l = new ArrayList<>();
            LIVE.put(w, l);
        }
        for (int i = l.size() - 1; i >= 0; i--) if (l.get(i).isDead) l.remove(i);
        return l;
    }

    // ---- self-test recording (fairy.perf.wild only): each server update's time, and whether the JVM loaded classes
    // during it, so a tick over budget can be told apart: our work, class loading, or the machine stalling
    public static boolean recording;
    public static long recSum, recMax, recUpdates, recAllUpdates, recAllNanos;
    public static boolean recClassLoad;
    private static java.lang.management.ClassLoadingMXBean classBean;

    static long classesLoaded() {
        if (classBean == null) classBean = java.lang.management.ManagementFactory.getClassLoadingMXBean();
        return classBean.getTotalLoadedClassCount();
    }

    /** Runs one piece of wild-fairy work, recorded when a self-test asks (otherwise only timed into the cost line). */
    static void recorded(Runnable work) {
        long c0 = classesLoaded(), t0 = System.nanoTime();
        work.run();
        long d = System.nanoTime() - t0;
        if (classesLoaded() != c0) recClassLoad = true;
        recSum += d;
        recMax = Math.max(recMax, d);
        recUpdates++;
        recAllUpdates++;
        recAllNanos += d;
    }

    /** The test takes a tick's numbers: {sum ns, max ns, updates, class loading 1/0}, and starts the next tick. */
    public static long[] takeTick() {
        long[] r = { recSum, recMax, recUpdates, recClassLoad ? 1 : 0 };
        recSum = recMax = recUpdates = 0;
        recClassLoad = false;
        return r;
    }

    // ---- spawning
    /** One round in a world: a try per player. Returns how many fae came out. */
    public static int round(World w) {
        if (w.isRemote || w.playerEntities.isEmpty()) return 0; // nobody here: nothing to look at, nothing to do
        long t0 = Cost.start();
        rounds++;
        List<EntityWildFairy> live = live(w);
        int n = w.playerEntities.size(), made = 0, tryN = Math.min(n, Math.max(1, FaeConfig.wildPlayersPerRound));
        for (int i = 0; i < tryN; i++) {
            if (live.size() >= FaeConfig.wildMax) {
                capped++;
                break;
            }
            Object o = w.playerEntities.get((cursor + i) % n);
            if (o instanceof EntityPlayer p) made += tryNear(w, p, live, RAND);
        }
        cursor += tryN;
        Cost.add(COST, t0);
        return made;
    }

    /** One try near a player: a point, its biome's fae (if any may come out now), a group of one or two. */
    static int tryNear(World w, EntityPlayer p, List<EntityWildFairy> live, Random r) {
        if (p.isDead || p.worldObj != w) return 0;
        tries++;
        int radius = FaeConfig.wildRadius, near = countNear(live, p.posX, p.posZ, radius);
        if (near >= FaeConfig.wildPerPlayer) {
            capped++;
            return 0;
        }
        double a = r.nextDouble() * Math.PI * 2, d = 10 + r.nextDouble() * Math.max(1, Math.min(28, radius - 4) - 10);
        int x = MathHelper.floor_double(p.posX + Math.cos(a) * d),
            z = MathHelper.floor_double(p.posZ + Math.sin(a) * d);
        if (!w.getChunkProvider()
            .chunkExists(x >> 4, z >> 4)) return 0; // never loads a chunk
        BiomeGenBase b = w.getBiomeGenForCoords(x, z);
        if (r.nextDouble() >= FaeWorldGen.perChunk(b) * FaeConfig.wildChance) return 0;
        FaeSpecies s = pick(w, b, r);
        if (s == null) return 0;
        int inChunk = countInChunk(live, x >> 4, z >> 4);
        int room = Math.min(
            FaeConfig.wildPerChunk - inChunk,
            Math.min(FaeConfig.wildPerPlayer - near, FaeConfig.wildMax - live.size()));
        if (room <= 0) {
            capped++;
            return 0;
        }
        int ground = w.getTopSolidOrLiquidBlock(x, z);
        if (ground <= 0 || ground > 250) return 0;
        Block below = w.getBlock(x, ground - 1, z);
        if (below.getMaterial()
            .isLiquid()) return 0; // they hover over land
        int group = Math.min(room, 1 + r.nextInt(2)), made = 0;
        for (int i = 0; i < group; i++) {
            double fx = x + 0.5 + (r.nextDouble() - 0.5) * 2, fz = z + 0.5 + (r.nextDouble() - 0.5) * 2,
                fy = ground + 0.6 + r.nextDouble() * 1.4;
            if (spawn(w, wildGenome(s, r), r.nextInt(5) == 0 ? ItemFae.HEIR : ItemFae.SPRITE, fx, fy, fz) != null)
                made++;
        }
        return made;
    }

    /** A species of this biome that may be out now: its hours hold, and fair-weather kinds stay in out of the rain. */
    public static FaeSpecies pick(World w, BiomeGenBase b, Random r) {
        long time = w.getWorldTime();
        boolean rain = w.isRaining();
        for (int i = 0; i < 3; i++) {
            FaeSpecies s = FaeWorldGen.pick(b, r);
            if (s == null) return null;
            if (!Hours.within(s.defaults[Trait.HOURS.ordinal()], time)) continue;
            if (rain && s.defaults[Trait.WEATHER.ordinal()] == Trait.FAIR) continue;
            return s;
        }
        return null;
    }

    /**
     * A wild fairy's genes: its species pure-bred (as a Fairy Hollow's), and one time in four a little wild blood: one
     * copy of its lifespan, glamour, brood or reach a step off (hidden or showing, as dominance falls).
     */
    public static FaeGenome wildGenome(FaeSpecies s, Random r) {
        FaeGenome g = s.template();
        if (r.nextInt(4) == 0) {
            Trait[] wild = { Trait.LIFESPAN, Trait.GLAMOUR, Trait.BROOD, Trait.REACH };
            Trait t = wild[r.nextInt(wild.length)];
            int i = t.ordinal(), v = g.b[i] + (r.nextBoolean() ? 1 : -1);
            if (v < 0 || v >= t.alleles()) v = g.b[i] + (v < 0 ? 1 : -1);
            g.b[i] = Math.max(0, Math.min(t.alleles() - 1, v));
        }
        return g;
    }

    /** Puts a wild fairy in the world (the caller has checked the caps); null if the world refused it. */
    public static EntityWildFairy spawn(World w, FaeGenome g, int caste, double x, double y, double z) {
        EntityWildFairy e = new EntityWildFairy(w, g, caste, x, y, z);
        int span = Math.max(200, FaeConfig.wildLifeSeconds * 20);
        e.lifeLeft = span / 2 + RAND.nextInt(span / 2 + 1);
        if (!w.spawnEntityInWorld(e)) return null;
        spawned++;
        return e;
    }

    static int countNear(List<EntityWildFairy> live, double x, double z, int radius) {
        int n = 0;
        for (int i = 0; i < live.size(); i++) {
            EntityWildFairy e = live.get(i);
            if (Math.abs(e.posX - x) <= radius && Math.abs(e.posZ - z) <= radius) n++;
        }
        return n;
    }

    static int countInChunk(List<EntityWildFairy> live, int cx, int cz) {
        int n = 0;
        for (int i = 0; i < live.size(); i++) {
            EntityWildFairy e = live.get(i);
            if ((MathHelper.floor_double(e.posX) >> 4) == cx && (MathHelper.floor_double(e.posZ) >> 4) == cz) n++;
        }
        return n;
    }

    /** For the self-tests and {@code /vmagic}: wild fairies in a chunk, and round a point. */
    public static int inChunk(World w, int cx, int cz) {
        return countInChunk(live(w), cx, cz);
    }

    public static int near(World w, double x, double z, int radius) {
        return countNear(live(w), x, z, radius);
    }

    // ---- a wild fairy's once-a-second questions
    /** Whether it stays: time left, a player within {@code fae.wildDespawn}, its hours. */
    static boolean stays(EntityWildFairy e) {
        if (e.lifeLeft <= 0) return false;
        World w = e.worldObj;
        EntityPlayer p = w.getClosestPlayerToEntity(e, FaeConfig.wildDespawn);
        if (p == null) return false; // nobody near (or nobody at all): it goes, and nothing of it ticks on
        FaeSpecies s = e.speciesRow();
        return Hours.within(s.defaults[Trait.HOURS.ordinal()], w.getWorldTime());
    }

    /** Now and then a fae takes an interest in a player close by and follows a while (dark fae from further off). */
    static void thinkAboutPlayers(EntityWildFairy e) {
        if (e.follow != null || e.random()
            .nextInt(4) != 0) return;
        EntityPlayer p = e.worldObj.getClosestPlayerToEntity(e, e.dark() ? 10 : 7);
        if (p != null) e.startFollowing(
            p,
            200 + e.random()
                .nextInt(400));
    }

    // ---- catching
    /** A Fairy Net used on a wild fairy: it becomes its item (caste and genes kept), the net wears a little. */
    public static boolean catchWith(EntityWildFairy e, EntityPlayer p, ItemStack net) {
        if (e.isDead || e.worldObj.isRemote) return false;
        ItemStack item = e.asItem();
        // 1.8: now and then the fairy is one of the bee mods' root species living here (fae.mirror)
        if (com.valier.magic.fae.mirror.Mirror.available() && e.random()
            .nextDouble() < com.valier.magic.fae.mirror.MirrorConfig.wildChance) {
            ItemStack m = com.valier.magic.fae.mirror.MirrorWild.at(
                e.worldObj,
                (int) Math.floor(e.posX),
                (int) Math.floor(e.posY),
                (int) Math.floor(e.posZ),
                item.getItemDamage() == com.valier.magic.fae.item.ItemFae.HEIR
                    ? com.valier.magic.fae.mirror.MirrorFairies.HEIR
                    : com.valier.magic.fae.mirror.MirrorFairies.SPRITE,
                e.random());
            if (m != null) item = m;
        }
        if (!p.inventory.addItemStackToInventory(item)) p.dropPlayerItemWithRandomChoice(item, false);
        net.damageItem(1, p);
        if (net.stackSize <= 0) p.destroyCurrentEquippedItem();
        e.worldObj.playSoundAtEntity(
            e,
            "random.orb",
            0.35f,
            1.6f + e.random()
                .nextFloat() * 0.3f);
        caught++;
        e.vanish(true);
        if (p.inventoryContainer != null) p.inventoryContainer.detectAndSendChanges();
        return true;
    }

    // ---- events: the round's clock, the live list
    public static final class Events {

        @SubscribeEvent
        public void tick(TickEvent.WorldTickEvent ev) {
            if (ev.phase != TickEvent.Phase.END || ev.world.isRemote || !FaeConfig.wildFae) return;
            if (ev.world.provider.dimensionId != 0) return;
            if (ev.world.getTotalWorldTime() % Math.max(1, FaeConfig.wildInterval) != 0) return;
            round(ev.world);
        }

        @SubscribeEvent
        public void load(WorldEvent.Load ev) {
            if (!ev.world.isRemote) ev.world.addWorldAccess(new Access(ev.world));
        }

        @SubscribeEvent
        public void unload(WorldEvent.Unload ev) {
            if (!ev.world.isRemote) LIVE.remove(ev.world);
        }
    }

    /** Keeps the live list from the world's own calls when an entity is added (spawned, loaded) or removed. */
    static final class Access implements IWorldAccess {

        final World w;

        Access(World w) {
            this.w = w;
        }

        @Override
        public void onEntityCreate(Entity e) {
            if (e instanceof EntityWildFairy f) {
                List<EntityWildFairy> l = live(w);
                if (!l.contains(f)) l.add(f);
            }
        }

        @Override
        public void onEntityDestroy(Entity e) {
            if (e instanceof EntityWildFairy f) live(w).remove(f);
        }

        @Override
        public void markBlockForUpdate(int x, int y, int z) {}

        @Override
        public void markBlockForRenderUpdate(int x, int y, int z) {}

        @Override
        public void markBlockRangeForRenderUpdate(int x0, int y0, int z0, int x1, int y1, int z1) {}

        @Override
        public void playSound(String s, double x, double y, double z, float v, float p) {}

        @Override
        public void playSoundToNearExcept(EntityPlayer ex, String s, double x, double y, double z, float v, float p) {}

        @Override
        public void spawnParticle(String s, double x, double y, double z, double a, double b, double c) {}

        @Override
        public void playRecord(String s, int x, int y, int z) {}

        @Override
        public void broadcastSound(int id, int x, int y, int z, int data) {}

        @Override
        public void playAuxSFX(EntityPlayer p, int id, int x, int y, int z, int data) {}

        @Override
        public void destroyBlockPartially(int id, int x, int y, int z, int progress) {}

        @Override
        public void onStaticEntitiesChanged() {}
    }
}
