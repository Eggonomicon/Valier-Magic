package com.valier.magic.sorcery.confluence.test;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.WorldInfo;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.valier.magic.perf.Cost;
import com.valier.magic.sorcery.confluence.BlockStarInlay;
import com.valier.magic.sorcery.confluence.ConfluenceConfig;
import com.valier.magic.sorcery.confluence.SorceryConfluence;
import com.valier.magic.sorcery.confluence.boss.ArtDamage;
import com.valier.magic.sorcery.confluence.boss.BossDef;
import com.valier.magic.sorcery.confluence.boss.ConfluenceBosses;
import com.valier.magic.sorcery.confluence.boss.EntityConfluenceBoss;
import com.valier.magic.sorcery.confluence.boss.EntityForgeFather;
import com.valier.magic.sorcery.confluence.sky.SkyRites;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.EntityRegistry;

/**
 * Self-tests for Sorcery's 1.1 pieces (Confluence Circles): {@code sorcery.c11.inlay}, {@code sorcery.c11.sky},
 * {@code sorcery.c11.callings}, {@code sorcery.c11.bosses}, {@code sorcery.c11.bossperf}. They work in their own area
 * of
 * the test world, far from the others (blocks around x -40000, z 40000, at y 100).
 */
public final class ConfluenceSorceryTests {

    private ConfluenceSorceryTests() {}

    static final int AX = -40000, AY = 100, AZ = 40000;

    public static void register() {
        EntityRegistry.registerModEntity(
            EntityBossDummy.class,
            "boss_test_dummy",
            39,
            com.valier.magic.ValierMagic.instance,
            64,
            3,
            true);
        SelfTests.register("sorcery.c11.inlay", Inlay::new);
        SelfTests.register("sorcery.c11.sky", Sky::new);
        SelfTests.register("sorcery.c11.callings", Callings::new);
        SelfTests.register("sorcery.c11.bosses", Bosses::new);
        SelfTests.register("sorcery.c11.bossperf", BossPerf::new);
        SelfTests.register("sorcery.c11.rites", RiteTests::new);
        SelfTests.register("sorcery.c11.stone", StoneTests::new);
    }

    // ------------------------------------------------------------------ the arena

    /** A stone platform (r blocks around x, z at y - 1) with air above: where the bosses fight. */
    static void platform(WorldServer w, int x, int y, int z, int r) {
        TestArea.keepLoaded(w, (x - r - 48) >> 4, (z - r - 48) >> 4, (x + r + 48) >> 4, (z + r + 48) >> 4);
        TestArea.fill(w, x - r, y - 1, z - r, x + r, y - 1, z + r, Blocks.stone, 0);
        TestArea.fill(w, x - r, y, z - r, x + r, y + 24, z + r, Blocks.air, 0);
        // ArchaicFix (GTNH) defers light updates to the next light query nearby: ask now, so the platform's lighting
        // runs here and not inside the first boss's first update (its brightness check paid 53 to 122 ms for it)
        w.getLightBrightness(x, y + 1, z);
    }

    static void hold(WorldServer w, int x, int z, int r) {
        // a thrown boss only moves while every chunk within 32 blocks of it is loaded
        TestArea.keepLoaded(w, (x - r - 96) >> 4, (z - r - 96) >> 4, (x + r + 96) >> 4, (z + r + 96) >> 4);
    }

    static void clearEntities(WorldServer w, int x, int y, int z, int r) {
        @SuppressWarnings("unchecked")
        List<Entity> l = w.getEntitiesWithinAABB(
            Entity.class,
            AxisAlignedBB.getBoundingBox(x - r, y - 16, z - r, x + r, y + 48, z + r));
        for (Entity e : l) if (!(e instanceof net.minecraft.entity.player.EntityPlayer)) e.setDead();
    }

    /** Dropped items near (x, y, z) matching a boss's drop (its trophy or its own item); none when it has none. */
    static List<EntityItem> drops(WorldServer w, int x, int y, int z, int r, net.minecraft.item.ItemStack want) {
        List<EntityItem> out = new ArrayList<>();
        if (want == null) return out;
        @SuppressWarnings("unchecked")
        List<EntityItem> l = w.getEntitiesWithinAABB(
            EntityItem.class,
            AxisAlignedBB.getBoundingBox(x - r, y - 8, z - r, x + r, y + 40, z + r));
        for (EntityItem e : l) if (!e.isDead && e.getEntityItem() != null
            && e.getEntityItem()
                .getItem() == want.getItem()
            && e.getEntityItem()
                .getItemDamage() == want.getItemDamage())
            out.add(e);
        return out;
    }

    static List<EntityItem> trophies(WorldServer w, int x, int y, int z, int r, int meta) {
        @SuppressWarnings("unchecked")
        List<EntityItem> l = w.getEntitiesWithinAABB(
            EntityItem.class,
            AxisAlignedBB.getBoundingBox(x - r, y - 8, z - r, x + r, y + 40, z + r));
        List<EntityItem> out = new ArrayList<>();
        for (EntityItem e : l) if (!e.isDead && e.getEntityItem() != null
            && e.getEntityItem()
                .getItem() == SorceryConfluence.trophy
            && e.getEntityItem()
                .getItemDamage() == meta)
            out.add(e);
        return out;
    }

    // ------------------------------------------------------------------ sorcery.c11.inlay

    static final class Inlay extends SelfTestStep {

        @Override
        public void begin() {
            WorldServer w = TestArea.overworld();
            int x = AX + 60, y = AY, z = AZ;
            platform(w, x, y, z, 3);
            BlockStarInlay b = SorceryConfluence.starInlay;
            check(b.canPlaceBlockAt(w, x, y, z), "a star inlay can go on stone");
            check(!b.canPlaceBlockAt(w, x, y + 5, z), "...but not on air");
            w.setBlock(x, y, z, b, 1, 3);
            check(b.art(w, x, y, z) == BlockStarInlay.ART_STAR, "it is the star art");
            check(b.grade(w, x, y, z) == 2, "meta 1 is grade 2 (Starmetal)");
            w.setBlock(x + 1, y, z, b, 0, 3);
            check(b.grade(w, x + 1, y, z) == 1, "meta 0 is grade 1 (Rock Crystal)");
            check(b.getCollisionBoundingBoxFromPool(w, x, y, z) == null, "players walk over it (no collision box)");
            w.setBlockToAir(x, y - 1, z); // its support goes
            check(w.getBlock(x, y, z) != b, "without the block under it, it drops");
            TestArea.clear(w, x - 3, y - 1, z - 3, x + 3, y + 3, z + 3);
            clearEntities(w, x, y, z, 4);
            done();
        }
    }

    // ------------------------------------------------------------------ sorcery.c11.sky

    static final class Sky extends SelfTestStep {

        long time0;
        boolean rain0, thunder0;
        int rainTime0, thunderTime0;

        @Override
        public void begin() {
            WorldServer w = TestArea.overworld();
            WorldInfo i = w.getWorldInfo();
            time0 = i.getWorldTime();
            rain0 = i.isRaining();
            thunder0 = i.isThundering();
            rainTime0 = i.getRainTime();
            thunderTime0 = i.getThunderTime();
            SkyRites.clearCooldowns();
            SkyRites.command(new String[] { "weather", "default" });
            SkyRites.command(new String[] { "time", "default" });
            check(SkyRites.weatherBlocked(w) == null, "Weathercall may run in the Overworld");
            SkyRites.callWeather(w, SkyRites.THUNDER, 12000, "self-test");
            check(
                i.isRaining() && i.isThundering() && i.getRainTime() == 12000,
                "Weathercall set thunder for 10 minutes");
            String cd = SkyRites.weatherBlocked(w);
            check(cd != null && cd.contains("again in 20 min"), "the dimension's weather cooldown started: " + cd);
            SkyRites.callWeather(w, SkyRites.CLEAR, 6000, "self-test"); // (the test may; a rite would be blocked)
            check(!i.isRaining() && !i.isThundering() && i.getRainTime() == 6000, "clear: no rain for 5 minutes");
            SkyRites.clearCooldowns();
            SkyRites.command(new String[] { "weather", "off" });
            String off = SkyRites.weatherBlocked(w);
            check(off != null && off.contains("off"), "an op turned weather rites off: " + off);
            SkyRites.command(new String[] { "weather", "default" });
            check(SkyRites.weatherBlocked(w) == null, "...and back to the config");
            check(
                SkyRites.next(100, true) == 24000 && SkyRites.next(100, false) == 12000,
                "next dawn and dusk after 100");
            check(SkyRites.next(13000, false) == 36000 && SkyRites.next(24000, true) == 48000, "never back, never now");
            check(SkyRites.timeBlocked(w) == null, "Dawncall may run");
            long to = SkyRites.callTime(w, true, "self-test");
            check(
                to > time0 && to % 24000 == 0 && i.getWorldTime() == to,
                "Dawncall moved time forward to dawn: " + to);
            String tcd = SkyRites.timeBlocked(w);
            check(tcd != null && tcd.contains("again in 30 min"), "the time cooldown started: " + tcd);
            SkyRites.command(new String[] { "time", "off" });
            check(
                SkyRites.timeBlocked(w)
                    .contains("off"),
                "an op turned time rites off");
            SkyRites.command(new String[] { "time", "default" });
            WorldServer nether = DimensionManager.getWorld(-1);
            if (nether != null) {
                String n = SkyRites.weatherBlocked(nether);
                check(n != null && n.contains("no sky"), "no weather rite in the Nether: " + n);
                check(SkyRites.timeBlocked(nether) != null, "...nor a time rite");
            } else log("the Nether isn't loaded; its no-sky check is skipped");
            SkyRites.clearCooldowns();
            done();
        }

        @Override
        public void cleanup() {
            WorldInfo i = TestArea.overworld()
                .getWorldInfo();
            i.setWorldTime(time0);
            i.setRaining(rain0);
            i.setThundering(thunder0);
            i.setRainTime(rainTime0);
            i.setThunderTime(thunderTime0);
            SkyRites.clearCooldowns();
        }
    }

    // ------------------------------------------------------------------ sorcery.c11.callings

    static final class Callings extends SelfTestStep {

        long time0;

        @Override
        public void begin() {
            WorldServer w = TestArea.overworld();
            time0 = w.getWorldInfo()
                .getWorldTime();
            int x = AX + 120, y = AY, z = AZ;
            platform(w, x, y, z, 10);
            String team = "team:none";
            // sky conditions
            w.getWorldInfo()
                .setWorldTime(6000); // noon, day 0 (full moon)
            check(
                ConfluenceBosses.blocked(w, x, y, z, "cinder_warden", team)
                    .contains("night"),
                "the Cinder Warden is called only at night");
            w.getWorldInfo()
                .setWorldTime(18000); // midnight, day 0: full moon
            check(ConfluenceBosses.blocked(w, x, y, z, "cinder_warden", team) == null, "...and at night it may be");
            check(ConfluenceBosses.blocked(w, x, y, z, "starfallen_knight", team) == null, "full moon: the Knight may");
            check(ConfluenceBosses.blocked(w, x, y, z, "starless", team) != null, "...but not the Starless");
            w.getWorldInfo()
                .setWorldTime(4 * 24000 + 18000); // day 4: new moon
            check(
                ConfluenceBosses.blocked(w, x, y, z, "starless", team) == null,
                "new moon: the Starless may be called");
            check(ConfluenceBosses.blocked(w, x, y, z, "starfallen_knight", team) != null, "...and the Knight not");
            check(ConfluenceBosses.blocked(w, x, y, z, "aurora_serpent", team) == null, "open sky: the Serpent may");
            w.setBlock(x, y + 6, z, Blocks.stone); // (glass lets the sky through, as in vanilla)
            String roof = ConfluenceBosses.blocked(w, x, y, z, "aurora_serpent", team);
            check(roof != null && roof.contains("open sky"), "a stone roof over the stone stops the Serpent: " + roof);
            w.setBlockToAir(x, y + 6, z);
            // open ground
            TestArea.fill(w, x - 4, y + 1, z - 4, x + 4, y + 2, z + 4, Blocks.stone, 0);
            check(
                ConfluenceBosses.blocked(w, x, y, z, "twin_lights", team)
                    .contains("open ground"),
                "a buried stone can't call a boss");
            TestArea.fill(w, x - 4, y + 1, z - 4, x + 4, y + 2, z + 4, Blocks.air, 0);
            check(ConfluenceBosses.blocked(w, x, y, z, "twin_lights", team) == null, "cleared: it can");
            // the server cap
            int max = ConfluenceConfig.maxAlive;
            ConfluenceConfig.maxAlive = 0;
            check(
                ConfluenceBosses.blocked(w, x, y, z, "twin_lights", team)
                    .contains("already has"),
                "the server cap holds");
            ConfluenceConfig.maxAlive = max;
            boolean on = ConfluenceConfig.bosses;
            ConfluenceConfig.bosses = false;
            check(
                ConfluenceBosses.blocked(w, x, y, z, "twin_lights", team)
                    .contains("off"),
                "the config switch turns Callings off");
            ConfluenceConfig.bosses = on;
            // claims: a chunk inside the arena claimed by team vmagictest
            if (Loader.isModLoaded("serverutilities")) Su.claims(this, w, x, y, z);
            else log("ServerUtilities isn't loaded; the claim checks are skipped");
            done();
        }

        void ok(boolean b, String what) {
            check(b, what);
        }

        @Override
        public void cleanup() {
            TestArea.overworld()
                .getWorldInfo()
                .setWorldTime(time0);
        }

        static final class Su {

            static void claims(Callings s, WorldServer w, int x, int y, int z) {
                serverutils.lib.data.ForgeTeam t = serverutils.lib.data.Universe.get()
                    .getTeam("vmagictest");
                if (t == null || !t.isValid() || !serverutils.data.ClaimedChunks.isActive()) {
                    s.ok(false, "team vmagictest exists and claiming is on");
                    return;
                }
                String mine = "team:" + t.getUIDCode();
                serverutils.lib.math.ChunkDimPos pos = new serverutils.lib.math.ChunkDimPos((x + 16) >> 4, z >> 4, 0);
                serverutils.data.ClaimedChunks.instance
                    .addChunk(new serverutils.data.ClaimedChunk(pos, serverutils.data.ServerUtilitiesTeamData.get(t)));
                serverutils.data.ClaimedChunks.instance.processQueue();
                try {
                    s.ok(
                        mine.equals(com.valier.magic.worldgen.Claims.teamAt(w, (x + 16) >> 4, z >> 4)),
                        "Claims.teamAt names the claiming team");
                    String other = ConfluenceBosses.blocked(w, x, y, z, "twin_lights", "team:someoneelse");
                    s.ok(
                        other != null && other.contains("claimed"),
                        "another team can't call a boss over it: " + other);
                    s.ok(
                        ConfluenceBosses.blocked(w, x, y, z, "twin_lights", mine) == null,
                        "the claiming team may (its own claim)");
                    s.ok(
                        ConfluenceBosses.blocked(w, x, y, z, "twin_lights", "player:abc") != null,
                        "a player without a team may not either");
                } finally {
                    serverutils.data.ClaimedChunks.instance.removeChunk(pos);
                    serverutils.data.ClaimedChunks.instance.processQueue();
                }
                s.ok(
                    ConfluenceBosses.blocked(w, x, y, z, "twin_lights", "team:someoneelse") == null,
                    "unclaimed again: anyone may");
            }
        }
    }

    // ------------------------------------------------------------------ sorcery.c11.bosses

    /** Every boss in turn: spawn, wards, a fight against a dummy (no block changes), the leash, the drop. */
    static final class Bosses extends SelfTestStep {

        final List<BossDef> defs = ConfluenceBosses.all();
        WorldServer w;
        int x = AX, y = AY, z = AZ, idx = -1, phase, until;
        List<EntityConfluenceBoss> cur = new ArrayList<>();
        EntityBossDummy dummy;
        int[] snap;
        final int R = 16;
        FakePlayer fp;

        @Override
        public int timeoutTicks() {
            return 20 * 60 * 6;
        }

        @Override
        public void begin() {
            w = TestArea.overworld();
            platform(w, x, y, z, R);
            fp = FakePlayerFactory.getMinecraft(w);
            EntityConfluenceBoss.countFakePlayersForTests = true;
            next();
        }

        void next() {
            clearEntities(w, x, y, z, R + 40);
            idx++;
            if (idx >= defs.size()) {
                finish();
                return;
            }
            BossDef d = defs.get(idx);
            cur = ConfluenceBosses.summon(w, x, y, z, d.id, "team:none", null, "self-test");
            check(cur.size() == (d.id.equals("twin_lights") ? 2 : 1), d.id + ": called (" + cur.size() + " entity)");
            if (cur.isEmpty()) {
                next();
                return;
            }
            EntityConfluenceBoss b = cur.get(0);
            check(
                Math.abs(b.getMaxHealth() - d.health * ConfluenceConfig.healthScale) < 0.5
                    && b.getHealth() == b.getMaxHealth(),
                d.id + ": " + b.getMaxHealth() + " health (" + d.ageName + ")");
            check(b.ward() == ArtDamage.EMBER || b.ward() == ArtDamage.STAR, d.id + ": warded against one art");
            check(b.homeX() == x && b.homeZ() == z, d.id + ": its home is the stone");
            String infernal = infernal(b);
            if (infernal != null) check(infernal.isEmpty(), d.id + ": Infernal Mobs leaves it alone" + infernal);
            dummy = new EntityBossDummy(w);
            dummy.setLocationAndAngles(x + 4.5, y, z + 0.5, 0, 0);
            w.spawnEntityInWorld(dummy);
            for (EntityConfluenceBoss e : cur) e.setAttackTarget(dummy);
            snap = snapshot();
            phase = 1;
            until = 260;
        }

        int[] snapshot() {
            int n = 0;
            int[] s = new int[(2 * R + 1) * (2 * R + 1) * 14];
            for (int dx = -R; dx <= R; dx++) for (int dz = -R; dz <= R; dz++) for (int dy = -1; dy < 13; dy++) {
                Block b = w.getBlock(x + dx, y + dy, z + dz);
                s[n++] = Block.getIdFromBlock(b) << 4 | w.getBlockMetadata(x + dx, y + dy, z + dz);
            }
            return s;
        }

        @Override
        public void tick(int t) {
            hold(w, x, z, R);
            if (waitLonely) {
                lonelyTick();
                return;
            }
            if (idx >= defs.size()) return;
            BossDef d = defs.get(idx);
            EntityConfluenceBoss b = cur.get(0);
            switch (phase) {
                case 1 -> { // the fight
                    for (EntityConfluenceBoss e : cur) if (e.getAttackTarget() == null) e.setAttackTarget(dummy);
                    if (--until > 0) return;
                    check(
                        dummy.hits > 0,
                        d.id + ": it fought (" + dummy.hits + " blows, " + Math.round(dummy.damageTaken) + " damage)");
                    int[] now = snapshot(), diff = { 0 };
                    for (int i = 0; i < now.length; i++) if (now[i] != snap[i]) diff[0]++;
                    check(diff[0] == 0, d.id + ": no block in the arena changed (" + diff[0] + ")");
                    if (b instanceof EntityForgeFather) {
                        int minions = 0;
                        for (Object o : w.loadedEntityList)
                            if (EntityConfluenceBoss.isMinion((Entity) o) && !((Entity) o).isDead) minions++;
                        check(
                            minions >= 1 && minions <= 2,
                            "forge_father: it woke golems to fight for it (" + minions + ")");
                    }
                    wardCheck(d, b);
                    // the leash: thrown 50 blocks away (past 32 + 12), it is back within a few seconds
                    hold(w, x, z, R);
                    b.setPositionAndUpdate(x + 50.5, y + 2, z + 0.5);
                    phase = 2;
                    until = 45;
                }
                case 2 -> {
                    if (--until > 0) return;
                    double dx = b.posX - x, dz = b.posZ - z;
                    check(
                        dx * dx + dz * dz < 44 * 44,
                        d.id + ": put back in its arena ("
                            + Math.round(Math.sqrt(dx * dx + dz * dz))
                            + " blocks from the stone)");
                    kill(d);
                    phase = 3;
                    until = 5;
                }
                case 3 -> {
                    if (--until > 0) return;
                    check(
                        ConfluenceBosses.trophy(d.id) == null
                            || drops(w, x, y, z, R + 50, ConfluenceBosses.trophy(d.id)).size() == 1,
                        d.id + ": dropped its trophy (" + ConfluenceBosses.trophyName(d.id) + ")");
                    if (b instanceof EntityForgeFather) {
                        int minions = 0;
                        for (Object o : w.loadedEntityList)
                            if (EntityConfluenceBoss.isMinion((Entity) o) && !((Entity) o).isDead) minions++;
                        check(minions == 0, "forge_father: its golems fell with it");
                    }
                    next();
                }
                default -> {}
            }
        }

        /**
         * Whether Infernal Mobs (in GTNH) would make the boss an elite: null without Infernal Mobs, "" when it may not
         * and
         * isn't one, else why (Infernal's random modifiers, Bulwark for one, would break the boss's rules).
         */
        String infernal(EntityConfluenceBoss b) {
            if (!cpw.mods.fml.common.Loader.isModLoaded("InfernalMobs")) return null;
            try {
                Class<?> c = Class.forName("atomicstryker.infernalmobs.common.InfernalMobsCore");
                Object core = c.getMethod("instance")
                    .invoke(null);
                boolean allowed = (Boolean) c.getMethod("isClassAllowed", net.minecraft.entity.EntityLivingBase.class)
                    .invoke(core, b);
                boolean rare = (Boolean) c.getMethod("getIsRareEntity", net.minecraft.entity.EntityLivingBase.class)
                    .invoke(null, b);
                return allowed || rare ? " (allowed " + allowed + ", elite " + rare + ")" : "";
            } catch (ReflectiveOperationException | RuntimeException e) {
                return " (" + e + ")";
            }
        }

        /** The warded art does less than the other; for the Dissonant its own art does nothing. */
        void wardCheck(BossDef d, EntityConfluenceBoss b) {
            int ward = b.ward(), other = ward == ArtDamage.EMBER ? ArtDamage.STAR : ArtDamage.EMBER;
            float warded = hit(b, ward, 20f), unwarded = hit(b, other, 20f);
            check(
                warded < unwarded,
                String.format(
                    "%s: %s hits do less while warded against them (%.1f vs %.1f of 20)",
                    d.id,
                    ArtDamage.name(ward),
                    warded,
                    unwarded));
            if (d.id.equals("cinder_warden")) check(
                Math.abs(warded - 20 * ConfluenceConfig.wardedArt) < 0.01
                    && Math.abs(unwarded - 20 * ConfluenceConfig.otherArt) < 0.01,
                "cinder_warden: exactly 20% and 125% (no armour at HV)");
            if (d.id.equals("dissonant")) check(warded == 0f, "dissonant: its own art does nothing");
        }

        float hit(EntityConfluenceBoss b, int art, float amount) {
            float h = b.getHealth();
            b.hurtResistantTime = 0;
            DamageSource s = art == ArtDamage.EMBER ? ArtDamage.ember(fp, fp) : ArtDamage.star(fp, fp);
            b.attackEntityFrom(s, amount);
            b.hurtResistantTime = 0;
            float lost = h - b.getHealth();
            b.heal(lost);
            return lost;
        }

        void kill(BossDef d) {
            if (d.id.equals("twin_lights")) { // the first twin drops nothing while the second lives
                EntityConfluenceBoss a = cur.get(0), b = cur.get(1);
                a.hurtResistantTime = 0;
                a.attackEntityFrom(DamageSource.causePlayerDamage(fp), 1e7f);
                check(a.isDead || a.getHealth() <= 0, "twin_lights: the first twin falls");
                check(
                    drops(w, x, y, z, R + 50, ConfluenceBosses.trophy(d.id)).isEmpty(),
                    "twin_lights: no trophy while its twin lives");
                b.hurtResistantTime = 0;
                b.attackEntityFrom(DamageSource.causePlayerDamage(fp), 1e7f);
                return;
            }
            EntityConfluenceBoss b = cur.get(0);
            b.hurtResistantTime = 0;
            b.attackEntityFrom(DamageSource.causePlayerDamage(fp), 1e7f);
            check(b.getHealth() <= 0, d.id + ": a player's blow brings it down");
        }

        void finish() {
            // leaving when nobody is near (no real player is online here)
            List<EntityConfluenceBoss> l = ConfluenceBosses
                .summon(w, x, y, z, "cinder_warden", "team:none", null, "self-test");
            if (!l.isEmpty()) {
                l.get(0)
                    .setLonelyTicksForTests(ConfluenceConfig.despawnMinutes * 1200 - 20);
                phase = 9;
                cur = l;
                until = 45;
                idx = defs.size();
                waitLonely = true;
            } else done();
        }

        boolean waitLonely;

        @Override
        public void cleanup() {
            EntityConfluenceBoss.countFakePlayersForTests = false;
            if (w != null) {
                clearEntities(w, x, y, z, R + 60);
                TestArea.clear(w, x - R, y - 1, z - R, x + R, y + 24, z + R);
            }
        }

        /** Once every boss is done: the lonely boss must leave (checked once a second by the boss). */
        void lonelyTick() {
            if (--until > 0) return;
            EntityConfluenceBoss b = cur.get(0);
            check(
                b.isDead,
                "a boss with no player near leaves after " + ConfluenceConfig.despawnMinutes + " min (no drop)");
            check(trophies(w, x, y, z, R + 50, 0).isEmpty(), "...without a trophy");
            done();
        }
    }

    // ------------------------------------------------------------------ sorcery.c11.bossperf

    /** Four bosses fighting at once cost under 1 ms a tick together (the server cap is 4). */
    static final class BossPerf extends SelfTestStep {

        WorldServer w;
        final List<EntityConfluenceBoss> bosses = new ArrayList<>();
        final String[] ids = { "cinder_warden", "starfallen_knight", "hollow_colossus", "starless" };
        final int x0 = AX + 200, y = AY, z0 = AZ;
        int t0 = -1, slow0, slowGc0;

        @Override
        public int timeoutTicks() {
            return 1800;
        }

        @Override
        public void begin() {
            w = TestArea.overworld();
            slow0 = EntityConfluenceBoss.slowUpdates; // from before the bosses come: their first updates count too
            slowGc0 = EntityConfluenceBoss.slowUpdatesGc;
            for (int i = 0; i < ids.length; i++) {
                int x = x0 + i * 40;
                platform(w, x, y, z0, 12);
                List<EntityConfluenceBoss> l = ConfluenceBosses
                    .summon(w, x, y, z0, ids[i], "team:none", null, "self-test");
                EntityBossDummy d = new EntityBossDummy(w);
                d.setLocationAndAngles(x + 4.5, y, z0 + 0.5, 0, 0);
                w.spawnEntityInWorld(d);
                for (EntityConfluenceBoss b : l) {
                    b.setAttackTarget(d);
                    bosses.add(b);
                }
            }
            check(bosses.size() == 4, "four bosses called (" + bosses.size() + ")");
        }

        @Override
        public void tick(int t) {
            for (int i = 0; i < ids.length; i++) hold(w, x0 + i * 40, z0, 12);
            if (t < 1220) return; // a full minute, so the worst tick is only this step's bosses
            double[] st = Cost.stats("Bosses");
            int slow = EntityConfluenceBoss.slowUpdates - slow0, gcSlow = EntityConfluenceBoss.slowUpdatesGc - slowGc0;
            log(
                String.format(
                    "bosses: %.3f ms a tick over the last seconds, %.3f ms over the minute, worst tick %.2f ms",
                    st[0],
                    st[1],
                    st[2]));
            check(st[0] < 1.0, String.format("four bosses fighting cost under 1 ms a tick together (%.3f ms)", st[0]));
            // (the lone slow first update seen in 1.1.1 was the platform's deferred lighting; platform() runs it now)
            check(
                slow == gcSlow,
                String.format(
                    "no boss update took 10 ms or more, GC pauses aside (worst tick %.2f ms; %d slow, %d of them GC)",
                    st[2],
                    slow,
                    gcSlow));
            done();
        }

        @Override
        public void cleanup() {
            if (w == null) return;
            for (int i = 0; i < ids.length; i++) {
                int x = x0 + i * 40;
                clearEntities(w, x, y, z0, 60);
                TestArea.clear(w, x - 12, y - 1, z0 - 12, x + 12, y + 24, z0 + 12);
            }
        }
    }
}
