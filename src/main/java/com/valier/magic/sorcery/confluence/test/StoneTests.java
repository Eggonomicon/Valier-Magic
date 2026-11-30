package com.valier.magic.sorcery.confluence.test;

import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.WorldInfo;

import com.valier.magic.confluence.ClaimCheck;
import com.valier.magic.confluence.ConfluenceConfig;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.ConfluenceRites;
import com.valier.magic.confluence.CrossMod;
import com.valier.magic.confluence.RingShape;
import com.valier.magic.confluence.Teams;
import com.valier.magic.confluence.item.ItemHeartstone;
import com.valier.magic.confluence.quintessence.Quintessence;
import com.valier.magic.confluence.tile.TileConfluenceStone;
import com.valier.magic.confluence.tile.TilePlinth;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.sorcery.confluence.ConfluenceRecipes;
import com.valier.magic.sorcery.confluence.ItemRiteFocus;
import com.valier.magic.sorcery.confluence.SorceryConfluence;
import com.valier.magic.sorcery.confluence.boss.ConfluenceBosses;
import com.valier.magic.sorcery.confluence.boss.EntityConfluenceBoss;
import com.valier.magic.sorcery.confluence.rites.SorceryRites;
import com.valier.magic.sorcery.confluence.sky.SkyRites;
import com.valier.magic.sorcery.confluence.sky.SkyZones;
import com.valier.magic.sorcery.sky.Gathering;
import com.valier.magic.sorcery.sky.SkyEvents;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.TestArea;

import cpw.mods.fml.common.Loader;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;

/**
 * {@code sorcery.c11.stone}: Sorcery's rites on Embers' real Confluence Stone (the other c11 steps use a stub). The
 * ring's star inlays and intake, a Ward Focus beside every kind of rite (never taken), the Vigils keeping their centre
 * and gems, Weathercall and Dawncall as timed Workings (the centre stays until they finish), the dimension cooldown,
 * two Callings (the centre and the Calling's foci used up), the stone's claim check, and the focus recipes' deep ties.
 * The stone's chunk is unloaded and loaded again in the middle of Dawncall: the new tile finishes it once and the old
 * copy never runs again. The circle's chunks are held loaded every tick, and the step follows the live tile.
 */
final class StoneTests extends SelfTestStep {

    static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-00000050c11e");
    static final String TEAM = "team:sorcery-stone-test";

    WorldServer w;
    final int x = ConfluenceSorceryTests.AX + 640, y = ConfluenceSorceryTests.AY, z = ConfluenceSorceryTests.AZ;
    TileConfluenceStone s, stale;
    long time0, day, timeAtStart;
    boolean rain0, thunder0;
    int rainTime0, thunderTime0, workTicks0, phase, mark, steps0;
    boolean reloaded, staleWoken;

    static ItemStack f(String n) {
        return new ItemStack(SorceryConfluence.focus, 1, ItemRiteFocus.meta(n));
    }

    static ItemStack ward() {
        return new ItemStack(ConfluenceContent.wardFocus);
    }

    @Override
    public int timeoutTicks() {
        return 1600;
    }

    @Override
    public void begin() {
        w = TestArea.overworld();
        WorldInfo i = w.getWorldInfo();
        time0 = i.getWorldTime();
        day = time0 - Math.floorMod(time0, 24000L);
        rain0 = i.isRaining();
        thunder0 = i.isThundering();
        rainTime0 = i.getRainTime();
        thunderTime0 = i.getThunderTime();
        workTicks0 = ConfluenceConfig.workTicks;
        ConfluenceSorceryTests.platform(w, x, y, z, 44);
        ConfluenceSorceryTests.hold(w, x, z, 44);
        TestArea.fill(w, x - 12, y + 25, z - 12, x + 12, y + 64, z + 12, Blocks.air, 0); // open sky over the circle
        ConfluenceSorceryTests.clearEntities(w, x, y, z, 48);
        Teams.TEST_TEAMS.put(OWNER, TEAM);
        SkyRites.clearCooldowns();

        // ---- ring I: four star inlays, the intake
        ring(1);
        w.setBlock(x, y, z, ConfluenceContent.stone, 0, 3);
        s = (TileConfluenceStone) w.getTileEntity(x, y, z);
        s.owner = OWNER;
        s.ownerName = "SorceryStoneTest";
        s.setHeart(((ItemHeartstone) ConfluenceContent.heartstone).ofTier(2));
        s.checkRing();
        check(s.ring() == 1, "the real stone sees ring I (" + s.ring() + ")");
        check(
            s.starInlays() == 4 && s.openStarInlays() == 4,
            "ring I has 4 star inlays, all under the sky (" + s.openStarInlays() + "/" + s.starInlays() + ")");
        i.setWorldTime(day + 18000);
        double per = ConfluenceRites.starIntake()
            .perSecond(s);
        double table = Math.max(0, Gathering.rate(w, SkyEvents.seed(w), x, y, z, 20)) * 20;
        check(
            per > 0 && Math.abs(per - 2 * table) < 1e-6,
            String.format(
                "at midnight ring I gathers %.2f starlight a second, twice a gatherer at the stone (%.2f)",
                per,
                table));
        s.starlightStore()
            .setStarlight(0);
        s.wake();
        phase = 1;
    }

    @Override
    public void tick(int t) throws Exception {
        ConfluenceSorceryTests.hold(w, x, z, 44); // every tick: a chunk dropped between holds reloads the stone
        follow(t);
        switch (phase) {
            case 1: {
                double got = s.starlightStore()
                    .getStarlight();
                if (got > 0 || t - mark > 160) {
                    check(got > 0, String.format("the real stone took in %.0f starlight by night", got));
                    bigRing();
                    vigils();
                    weathercall();
                    mark = t;
                    phase = 3;
                }
                break;
            }
            case 3:
                if (s.active() == null || t - mark > 240) {
                    weathercallDone();
                    dawncall();
                    mark = t;
                    phase = 4;
                }
                break;
            case 4:
                if (!reloaded && t - mark == 10) reloadMidWorking();
                else if (reloaded && !staleWoken && t - mark == 15) wakeStale();
                else if (s.active() == null || t - mark > 240) {
                    dawncallDone();
                    constellationVigil();
                    mark = t;
                    phase = 5;
                }
                break;
            case 5:
                if (s.steps >= steps0 + 2 || t - mark > 160) {
                    constellationVigilDone();
                    cinderCalling();
                    mark = t;
                    phase = 6;
                }
                break;
            case 6:
                if (t - mark >= 40) {
                    twinCalling();
                    claims();
                    recipes();
                    done();
                }
                break;
            default:
        }
    }

    // ------------------------------------------------------------------ the phases

    void bigRing() {
        ring(4);
        s.setHeart(((ItemHeartstone) ConfluenceContent.heartstone).ofTier(8));
        s.checkRing();
        int stars = 0;
        for (RingShape.Cell c : RingShape.upTo(4)) if (c.kind == RingShape.Kind.STAR) stars++;
        check(
            s.ring() == 4 && s.heartTier() == 8,
            "ring IV with a UV heartstone (" + s.ring() + ", " + s.heartTier() + ")");
        check(
            s.starInlays() == stars && s.openStarInlays() == stars,
            "ring IV counts all " + stars + " star inlays (" + s.openStarInlays() + ")");
        fill();
    }

    void vigils() {
        // Clearsky beside a Ward Focus
        s.setCentre(f("clearsky_focus"));
        foci(ward());
        start("Clearsky beside a Ward Focus");
        check("sorcery.clearsky".equals(s.active()), "Clearsky runs (" + s.active() + ")");
        check(SkyZones.CLEARSKY.at(w, x + 0.5, y + 1, z + 0.5, null) != null, "...and holds its zone over the stone");
        s.stopRite();
        check(SkyZones.CLEARSKY.at(w, x + 0.5, y + 1, z + 0.5, null) == null, "stopped, the zone is gone");
        check(
            f("clearsky_focus").isItemEqual(s.getCentre()) && isWard(plinth(0)),
            "the Vigil kept its centre and the Ward Focus");
        // anything else on a plinth selects nothing
        foci(ward(), new ItemStack(Items.stick));
        String why = s.tryStart(null);
        check(
            "valiermagic.confluence.why.norite".equals(why),
            "with a stick on a plinth no rite matches (" + why + ")");
        foci(ward(), null);
        // Skyward
        s.setCentre(f("skyward_focus"));
        start("Skyward");
        SkyZones.Zone zn = SkyZones.SKYWARD.at(w, x + 0.5, y + 1, z + 0.5, TEAM);
        check(zn != null && TEAM.equals(zn.team), "Skyward's zone is the owner's team's (" + s.ownerTeam() + ")");
        s.stopRite();
        check(SkyZones.SKYWARD.at(w, x + 0.5, y + 1, z + 0.5, TEAM) == null, "stopped, Skyward's zone is gone");
        s.setCentre(null);
        fill();
    }

    void weathercall() {
        ConfluenceConfig.workTicks = 40;
        WorldInfo i = w.getWorldInfo();
        i.setRaining(false);
        i.setThundering(false);
        SkyRites.clearCooldowns();
        s.setCentre(f("weather_rain_focus"));
        foci(ward());
        start("Weathercall: Rain beside a Ward Focus");
        check(
            "sorcery.weathercall.rain".equals(s.active()) && f("weather_rain_focus").isItemEqual(s.getCentre()),
            "a timed Working: the rain focus stays on the stone while it runs");
    }

    void weathercallDone() {
        check(s.active() == null, "Weathercall finished in " + ConfluenceConfig.workTicks + " ticks");
        check(
            w.getWorldInfo()
                .isRaining(),
            "the dimension rains");
        check(s.getCentre() == null, "the rain focus was used up when it finished");
        check(isWard(plinth(0)), "the Ward Focus stayed on its plinth");
        s.setCentre(f("weather_rain_focus"));
        String why = s.tryStart(null);
        check(why != null && s.active() == null, "a second Weathercall waits for the dimension's cooldown: " + why);
        s.setCentre(null);
        fill();
    }

    void dawncall() {
        w.getWorldInfo()
            .setWorldTime(day + 14000);
        timeAtStart = w.getWorldTime();
        s.setCentre(f("dawn_focus"));
        start("Dawncall");
        check(f("dawn_focus").isItemEqual(s.getCentre()), "the dawn focus stays on the stone while Dawncall runs");
    }

    /** Unloads the stone's chunk in the middle of Dawncall and loads it again at once. */
    void reloadMidWorking() {
        reloaded = true;
        TileConfluenceStone old = s;
        check("sorcery.dawncall".equals(old.active()), "Dawncall is still running before the reload");
        check(TestArea.unloadChunk(w, x >> 4, z >> 4), "the stone's chunk unloads in the middle of Dawncall");
        ConfluenceSorceryTests.hold(w, x, z, 44);
        TileEntity te = w.getTileEntity(x, y, z);
        check(te instanceof TileConfluenceStone && te != old, "the chunk loads again with a new stone tile");
        if (te instanceof TileConfluenceStone n) s = n;
        check(
            "sorcery.dawncall".equals(s.active()) && f("dawn_focus").isItemEqual(s.getCentre()),
            "the reloaded stone carries on with Dawncall, its focus still on it (" + s.active() + ")");
        stale = old;
    }

    /**
     * A few ticks after the reload (the world calls the old tile's onChunkUnload at its next tile update), a stale
     * reference wakes the old copy: it must not run the rite a second time.
     */
    void wakeStale() {
        staleWoken = true;
        check(
            !MagicScheduler.INSTANCE.isScheduled(w, stale),
            "after the world's next tile update the unloaded copy is off the scheduler");
        stale.wake();
    }

    void dawncallDone() {
        long now = w.getWorldTime();
        check(s.active() == null && s.getCentre() == null, "Dawncall finished and used its focus");
        check(
            now > timeAtStart && now - timeAtStart < 24000 && Math.floorMod(now, 24000L) < 400,
            "time moved on once, to the next dawn (" + timeAtStart + " -> " + now + ")");
        check(
            stale != null && "sorcery.dawncall".equals(stale.active())
                && !MagicScheduler.INSTANCE.isScheduled(w, stale),
            "the old copy, woken by a stale reference, never ran again (" + (stale == null ? null : stale.active())
                + ")");
        stale = null;
        SkyRites.clearCooldowns();
        fill();
    }

    void constellationVigil() {
        SorceryRites.allConstellationsUpForTests(true);
        SorceryRites.vigilWindowForTests(new int[] { x + 20, z });
        s.setCentre(f("vigil_focus"));
        foci(ward(), RiteTests.gem("aevitas"));
        steps0 = s.steps;
        start("the Constellation Vigil with a gem and a Ward Focus");
    }

    void constellationVigilDone() {
        check(
            "sorcery.constellation_vigil".equals(s.active()) && s.steps >= steps0 + 2,
            "the Constellation Vigil steps on the real stone (" + (s.steps - steps0) + " steps)");
        s.stopRite();
        ItemStack g = plinth(1);
        check(
            g != null && g.isItemEqual(RiteTests.gem("aevitas"))
                && isWard(plinth(0))
                && f("vigil_focus").isItemEqual(s.getCentre()),
            "stopped, the gem, the Ward Focus and the centre are all still there");
        SorceryRites.allConstellationsUpForTests(false);
        SorceryRites.vigilWindowForTests(null);
        s.setCentre(null);
        foci(ward(), null);
        fill();
    }

    void cinderCalling() {
        long now = w.getWorldTime(); // Dawncall made it day; the Cinder Warden comes only at night
        w.getWorldInfo()
            .setWorldTime(now - Math.floorMod(now, 24000L) + 18000);
        s.setCentre(new ItemStack(com.valier.magic.embers.Content.ancientMotiveCore));
        start("the Cinder Warden's Calling beside a Ward Focus");
        check(s.getCentre() == null, "the Ancient Motive Core was used up");
        check(isWard(plinth(0)), "the Ward Focus was not taken");
        check(ConfluenceBosses.aliveAt(w, x, y, z) != null, "the Cinder Warden came");
        s.setCentre(new ItemStack(com.valier.magic.embers.Content.ancientMotiveCore));
        String why = s.tryStart(null);
        check(why != null && s.active() == null, "no second Calling while it lives: " + why);
        s.setCentre(null);
        ConfluenceSorceryTests.clearEntities(w, x, y, z, 48);
        fill();
    }

    void twinCalling() {
        check(ConfluenceBosses.aliveAt(w, x, y, z) == null, "gone, the circle may call again");
        s.setCentre(f("ember_focus"));
        foci(ward(), f("star_focus"));
        start("the Twin Lights' Calling");
        check(
            s.getCentre() == null && plinth(1) == null && isWard(plinth(0)),
            "the ember focus and the star focus were used up, the Ward Focus kept");
        @SuppressWarnings("unchecked")
        List<EntityConfluenceBoss> l = w.getEntitiesWithinAABB(
            EntityConfluenceBoss.class,
            AxisAlignedBB.getBoundingBox(x - 24, y - 4, z - 24, x + 24, y + 24, z + 24));
        check(l.size() == 2, "two Twin Lights came (" + l.size() + ")");
        ConfluenceSorceryTests.clearEntities(w, x, y, z, 48);
    }

    void claims() {
        String key = w.provider.dimensionId + ":" + ((x + 24) >> 4) + ":" + (z >> 4);
        ClaimCheck.TEST_CLAIMS.put(key, "team:someoneelse");
        try {
            check(
                !s.canChange(x + 24, y, z) && s.canChange(x + 2, y, z),
                "the stone may not change blocks in another team's claim, but may in open land (the Vigil's rule)");
        } finally {
            ClaimCheck.TEST_CLAIMS.remove(key);
        }
    }

    void recipes() {
        if (!Loader.isModLoaded("gregtech")) return;
        boolean[] seen = new boolean[ItemRiteFocus.NAMES.length];
        Object gaia = CrossMod.resolve(ConfluenceRecipes.GAIA_SPIRIT),
            pearl = CrossMod.resolve(ConfluenceRecipes.PRIMORDIAL_PEARL);
        boolean deep = ConfluenceConfig.deep();
        for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
            if (r.mOutputs == null || r.mOutputs.length == 0
                || r.mOutputs[0] == null
                || r.mOutputs[0].getItem() != SorceryConfluence.focus) continue;
            int m = r.mOutputs[0].getItemDamage();
            if (m < 0 || m >= seen.length) continue;
            seen[m] = true;
            String n = ItemRiteFocus.NAMES[m];
            if (n.equals("broken_automaton_core")) check(
                has(r, deep && gaia instanceof ItemStack g ? g : ConfluenceBosses.trophy("twin_lights")),
                "the LuV core takes "
                    + (deep && gaia != null ? "Botania's Gaia Spirit (deep)" : "a Twin Heart (light)"));
            if (n.equals("starmetal_lens_focus")) check(
                has(r, deep && pearl instanceof ItemStack p ? p : ConfluenceBosses.trophy("dissonant")),
                "the UV lens focus takes "
                    + (deep && pearl != null ? "Thaumcraft's Primordial Pearl (deep)" : "a Dissonant Shard (light)"));
        }
        int n = 0;
        for (boolean b : seen) if (b) n++;
        check(n == seen.length, "every rite focus has an assembler recipe (" + n + "/" + seen.length + ")");
    }

    // ------------------------------------------------------------------ helpers

    /** Follows the live stone at (x, y, z): if its chunk was ever reloaded, the old tile is a stale copy. */
    void follow(int t) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (te != s && te instanceof TileConfluenceStone n) {
            log("tick " + t + ": the stone's chunk was reloaded outside the test; following the new tile");
            s = n;
        }
    }

    static boolean has(GTRecipe r, ItemStack want) {
        if (want == null || r.mInputs == null) return false;
        for (ItemStack in : r.mInputs)
            if (in != null && in.getItem() == want.getItem() && in.getItemDamage() == want.getItemDamage()) return true;
        return false;
    }

    void start(String what) {
        String why = s.tryStart(null);
        check(why == null, what + " starts on the real stone" + (why == null ? "" : " (refused: " + why + ")"));
    }

    void ring(int n) {
        Block star = ConfluenceContent.starInlay();
        for (RingShape.Cell c : RingShape.upTo(n)) {
            int bx = x + c.dx, bz = z + c.dz;
            switch (c.kind) {
                case EMBER:
                    w.setBlock(bx, y, bz, ConfluenceContent.emberInlay, c.grade() - 1, 3);
                    break;
                case STAR:
                    w.setBlock(bx, y, bz, star, c.grade() - 1, 3);
                    break;
                case PLINTH:
                    if (w.getBlock(bx, y, bz) != ConfluenceContent.plinth)
                        w.setBlock(bx, y, bz, ConfluenceContent.plinth, 0, 3);
                    break;
                default:
                    w.setBlock(bx, y, bz, ConfluenceContent.joint, c.jointMeta(), 3);
            }
        }
    }

    void fill() {
        s.addEmber(s.getEmberCapacity(), false);
        s.starlightStore()
            .setStarlight(
                s.starlightStore()
                    .getMaxStarlight());
        s.quintTank()
            .fill(
                Quintessence.stack(
                    s.quintTank()
                        .getCapacity()),
                true);
    }

    /** Puts these items on the plinths in ring order (null empties one); the rest are left alone. */
    void foci(ItemStack... items) {
        List<ChunkCoordinates> p = s.plinths();
        for (int k = 0; k < items.length; k++) tile(p.get(k)).setItem(items[k]);
    }

    ItemStack plinth(int k) {
        return tile(
            s.plinths()
                .get(k)).item();
    }

    TilePlinth tile(ChunkCoordinates p) {
        return (TilePlinth) w.getTileEntity(p.posX, p.posY, p.posZ);
    }

    static boolean isWard(ItemStack st) {
        return st != null && st.getItem() == ConfluenceContent.wardFocus;
    }

    @Override
    public void cleanup() {
        ConfluenceConfig.workTicks = workTicks0;
        SorceryRites.allConstellationsUpForTests(false);
        SorceryRites.vigilWindowForTests(null);
        Teams.TEST_TEAMS.remove(OWNER);
        if (w == null) return;
        if (s != null && !s.isInvalid()) s.stopRite();
        ConfluenceSorceryTests.clearEntities(w, x, y, z, 48);
        TestArea.clear(w, x - 44, y, z - 44, x + 44, y + 24, z + 44);
        WorldInfo i = w.getWorldInfo();
        i.setWorldTime(time0);
        i.setRaining(rain0);
        i.setThundering(thunder0);
        i.setRainTime(rainTime0);
        i.setThunderTime(thunderTime0);
        SkyRites.clearCooldowns();
    }
}
