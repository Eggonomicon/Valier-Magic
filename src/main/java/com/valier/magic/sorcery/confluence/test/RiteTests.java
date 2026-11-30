package com.valier.magic.sorcery.confluence.test;

import java.util.Arrays;
import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.WorldInfo;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.valier.magic.confluence.ConfluenceRites;
import com.valier.magic.confluence.IRite;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.confluence.ItemRiteFocus;
import com.valier.magic.sorcery.confluence.SorceryConfluence;
import com.valier.magic.sorcery.confluence.boss.ConfluenceBosses;
import com.valier.magic.sorcery.confluence.boss.EntityConfluenceBoss;
import com.valier.magic.sorcery.confluence.rites.SorceryRites;
import com.valier.magic.sorcery.confluence.sky.SkyRiteEvents;
import com.valier.magic.sorcery.confluence.sky.SkyRites;
import com.valier.magic.sorcery.confluence.sky.SkyZones;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Constellations;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.TestArea;

import cpw.mods.fml.common.Loader;

/**
 * {@code sorcery.c11.rites}: Sorcery's Confluence rites through a stub circle (the real stone is Embers'): the
 * registry and matching, the ring's starlight intake, Weathercall, Dawncall, Clearsky, Skyward, the Constellation
 * Vigil's claim check and a Calling.
 */
final class RiteTests extends SelfTestStep {

    static final String[] IDS = { "sorcery.clearsky", "sorcery.weathercall.clear", "sorcery.weathercall.rain",
        "sorcery.weathercall.storm", "sorcery.skyward", "sorcery.dawncall", "sorcery.duskcall",
        "sorcery.constellation_vigil", "sorcery.calling.cinder_warden", "sorcery.calling.starfallen_knight",
        "sorcery.calling.twin_lights", "sorcery.calling.hollow_colossus", "sorcery.calling.dissonant",
        "sorcery.calling.starless", "sorcery.calling.aurora_serpent", "sorcery.calling.forge_father",
        "sorcery.timeless_vigil" };

    WorldServer w;
    final int x = ConfluenceSorceryTests.AX + 320, y = ConfluenceSorceryTests.AY, z = ConfluenceSorceryTests.AZ;
    long time0;
    boolean rain0, thunder0;
    int rainTime0, thunderTime0;

    static ItemStack f(String n) {
        return new ItemStack(SorceryConfluence.focus, 1, ItemRiteFocus.meta(n));
    }

    @Override
    public int timeoutTicks() {
        return 1200;
    }

    @Override
    public void begin() {
        w = TestArea.overworld();
        WorldInfo i = w.getWorldInfo();
        time0 = i.getWorldTime();
        rain0 = i.isRaining();
        thunder0 = i.isThundering();
        rainTime0 = i.getRainTime();
        thunderTime0 = i.getThunderTime();
        ConfluenceSorceryTests.platform(w, x, y, z, 12);
        SkyRites.clearCooldowns();

        // ---- the registry and matching
        int found = 0;
        for (String id : IDS) if (ConfluenceRites.get(id) != null) found++;
        check(found == IDS.length, "all " + IDS.length + " of Sorcery's rites are registered (" + found + ")");
        check(
            ConfluenceRites.get("sorcery.calling.dim_warden") == null
                && ConfluenceRites.get("sorcery.calling.last_light") == null,
            "the realm's bosses have no Calling");
        List<ItemStack> none = Arrays.asList(null, null, null, null);
        check(
            id(f("weather_rain_focus"), none).equals("sorcery.weathercall.rain"),
            "a rain focus selects Weathercall: Rain");
        check(id(f("clearsky_focus"), none).equals("sorcery.clearsky"), "a Clearsky focus selects Clearsky");
        check(
            id(new ItemStack(com.valier.magic.embers.Content.ancientMotiveCore), none)
                .equals("sorcery.calling.cinder_warden"),
            "an Ancient Motive Core selects the Cinder Warden's Calling");
        check(
            id(f("ember_focus"), Arrays.asList(null, f("star_focus"), null, null))
                .equals("sorcery.calling.twin_lights"),
            "an Ember Focus with a Star Focus on a plinth selects the Twin Lights");
        check(
            ConfluenceRites
                .match(f("ember_focus"), Arrays.asList(f("star_focus"), new ItemStack(Blocks.dirt), null, null))
                == null,
            "...but not with something else on the plinths too");
        check(
            id(f("unbalanced_focus"), Arrays.asList(f("unbalanced_focus"), null, null, null))
                .equals("sorcery.calling.dissonant"),
            "two Unbalanced Foci select the Dissonant");
        ItemStack pelotrum = gem("pelotrum"), aevitas = gem("aevitas");
        check(
            id(f("vigil_focus"), Arrays.asList(pelotrum, null, aevitas, null)).equals("sorcery.constellation_vigil"),
            "a Vigil focus with constellation gems selects the Constellation Vigil");
        check(ConfluenceRites.match(f("vigil_focus"), none) == null, "...and with no gem nothing");

        // ---- the ring's starlight
        StubCircle c = new StubCircle(w, x, y, z);
        i.setWorldTime(18000);
        double night = ConfluenceRites.starIntake()
            .perSecond(c);
        c.openStarInlays = 0;
        double closed = ConfluenceRites.starIntake()
            .perSecond(c);
        c.openStarInlays = 8;
        i.setWorldTime(6000);
        double day = ConfluenceRites.starIntake()
            .perSecond(c);
        check(
            night > 0 && closed == 0,
            String.format("at night 8 open star inlays gather %.2f starlight a second, none when covered", night));
        check(day < night, String.format("by day less (%.2f)", day));

        // ---- Weathercall
        IRite rain = ConfluenceRites.get("sorcery.weathercall.rain");
        check(
            rain.kind() == RiteKind.WORKING && rain.tier() == 4 && rain.minRing() == 2,
            "Weathercall: an EV Working on ring II");
        check(rain.blocked(c, null) == null, "Weathercall may run (open sky, no cooldown)");
        rain.begin(c);
        rain.finish(c);
        check(i.isRaining() && !i.isThundering(), "Weathercall: Rain made it rain");
        String cd = rain.blocked(c, null);
        check(cd != null && cd.contains("again in"), "...and the dimension's cooldown holds: " + cd);
        SkyRites.clearCooldowns();
        IRite storm = ConfluenceRites.get("sorcery.weathercall.storm");
        storm.begin(c);
        storm.finish(c);
        check(i.isThundering(), "Weathercall: Storm made a thunderstorm");
        SkyRites.clearCooldowns();

        // ---- Dawncall
        IRite dawn = ConfluenceRites.get("sorcery.dawncall");
        check(dawn.minRing() == 3 && dawn.tier() == 5, "Dawncall: IV on ring III");
        i.setWorldTime(30000);
        dawn.begin(c);
        dawn.finish(c);
        check(i.getWorldTime() == 48000, "Dawncall moved the time on to the next dawn (" + i.getWorldTime() + ")");
        check(dawn.blocked(c, null) != null, "...and its cooldown holds");
        SkyRites.clearCooldowns();

        // ---- Clearsky
        IRite clear = ConfluenceRites.get("sorcery.clearsky");
        clear.begin(c);
        check(SkyZones.CLEARSKY.at(w, x + 5, y, z, null) != null, "Clearsky holds a dry zone around the stone");
        check(clear.step(c, 0) == 20, "...refreshed once a second");
        clear.end(c);
        check(SkyZones.CLEARSKY.at(w, x + 5, y, z, null) == null, "...and it is gone when the Vigil ends");

        // ---- Skyward (a fake player of the owner's "team")
        FakePlayer fp = FakePlayerFactory.getMinecraft(w);
        boolean fly0 = fp.capabilities.allowFlying;
        fp.capabilities.allowFlying = false;
        fp.getEntityData()
            .removeTag("ValierSkyward");
        c.team = SkyRiteEvents.teamOf(fp);
        IRite sky = ConfluenceRites.get("sorcery.skyward");
        sky.begin(c);
        fp.setPosition(x + 3, y + 1, z);
        SkyRiteEvents.update(fp);
        check(fp.capabilities.allowFlying, "Skyward: the owner's team may fly near the stone");
        fp.setPosition(x + 200, y + 1, z);
        SkyRiteEvents.update(fp);
        check(!fp.capabilities.allowFlying, "...and not far from it (the flight Skyward gave is taken back)");
        c.team = "team:someoneelse";
        sky.begin(c);
        fp.setPosition(x + 3, y + 1, z);
        SkyRiteEvents.update(fp);
        check(!fp.capabilities.allowFlying, "...nor anyone outside the owner's team");
        sky.end(c);
        fp.capabilities.allowFlying = fly0;
        c.team = "team:none";

        // ---- the Constellation Vigil: harvest in a window, never in another team's claim
        SorceryRites.allConstellationsUpForTests(true);
        try {
            IRite vigil = ConfluenceRites.get("sorcery.constellation_vigil");
            c.foci.clear();
            c.foci.addAll(Arrays.asList(pelotrum, null, null, null));
            int wx = x + 6, wz = z;
            ripeWheat(wx, wz);
            SorceryRites.vigilWindowForTests(new int[] { wx, wz });
            vigil.step(c, 0);
            check(
                w.getBlockMetadata(wx, y, wz) == 0,
                "the Vigil's Pelotrum reaped the ripe wheat in its window (and replanted)");
            check(!c.outputs.isEmpty(), "...the harvest went to the circle's output (" + c.outputs.size() + " stacks)");
            if (Loader.isModLoaded("serverutilities")) claimed(c, vigil, x + 40, z);
            else log("ServerUtilities isn't loaded; the Vigil's claim check is skipped");
        } finally {
            SorceryRites.allConstellationsUpForTests(false);
            SorceryRites.vigilWindowForTests(null);
            c.foci.clear();
        }

        // ---- a Calling
        i.setWorldTime(18000);
        IRite call = ConfluenceRites.get("sorcery.calling.cinder_warden");
        check(
            call.kind() == RiteKind.CALLING && call.minRing() == 2 && call.tier() == 3,
            "the Cinder Warden's Calling: HV on ring II");
        check(
            call.quintessence(c) == 400 && call.ember(c) == 4000,
            "it costs 4,000 ember, 250 starlight and 400 mB at HV");
        String why = call.blocked(c, null);
        check(why == null, "at night on open ground it may be called: " + why);
        call.begin(c);
        EntityConfluenceBoss b = ConfluenceBosses.aliveAt(w, x, y, z);
        check(b != null, "the Calling summoned the Cinder Warden at the stone");
        String again = call.blocked(c, null);
        check(again != null && again.contains("still about"), "one boss per circle: " + again);
        if (b != null) {
            b.attackEntityFrom(DamageSource.outOfWorld, 1e7f);
            b.setDead();
        }
        done();
    }

    /** Wheat ripe for Pelotrum on farmland at (x, y, z). */
    void ripeWheat(int bx, int bz) {
        w.setBlock(bx, y - 1, bz, Blocks.farmland, 7, 2);
        w.setBlock(bx, y, bz, Blocks.wheat, 7, 2);
    }

    /** A chunk claimed by another team (vmagictest): the Vigil leaves its wheat alone. */
    void claimed(StubCircle c, IRite vigil, int bx, int bz) {
        serverutils.lib.data.ForgeTeam t = serverutils.lib.data.Universe.get()
            .getTeam("vmagictest");
        if (t == null || !t.isValid() || !serverutils.data.ClaimedChunks.isActive()) {
            check(false, "team vmagictest exists and claiming is on");
            return;
        }
        TestArea.keepLoaded(w, (bx >> 4) - 1, (bz >> 4) - 1, (bx >> 4) + 1, (bz >> 4) + 1);
        serverutils.lib.math.ChunkDimPos pos = new serverutils.lib.math.ChunkDimPos(bx >> 4, bz >> 4, 0);
        serverutils.data.ClaimedChunks.instance
            .addChunk(new serverutils.data.ClaimedChunk(pos, serverutils.data.ServerUtilitiesTeamData.get(t)));
        serverutils.data.ClaimedChunks.instance.processQueue();
        try {
            ripeWheat(bx, bz);
            c.team = "team:someoneelse";
            SorceryRites.vigilWindowForTests(new int[] { bx, bz });
            vigil.step(c, 0);
            check(
                w.getBlockMetadata(bx, y, bz) == 7,
                "the Vigil changes nothing in another team's claim (the wheat is still ripe)");
            c.team = "team:" + t.getUIDCode();
            vigil.step(c, 0);
            check(w.getBlockMetadata(bx, y, bz) == 0, "...but the claiming team's own circle may");
        } finally {
            serverutils.data.ClaimedChunks.instance.removeChunk(pos);
            serverutils.data.ClaimedChunks.instance.processQueue();
            c.team = "team:none";
            TestArea.clear(w, bx - 1, y - 1, bz - 1, bx + 1, y + 2, bz + 1);
        }
    }

    static String id(ItemStack centre, List<ItemStack> foci) {
        IRite r = ConfluenceRites.match(centre, foci);
        return r == null ? "none" : r.id();
    }

    static ItemStack gem(String name) {
        for (Constellation k : Constellations.ALL)
            if (k.name.equals(name)) return new ItemStack(SorceryItems.gems[k.index], 1, 7);
        return null;
    }

    @Override
    public void cleanup() {
        if (w == null) return;
        WorldInfo i = w.getWorldInfo();
        i.setWorldTime(time0);
        i.setRaining(rain0);
        i.setThundering(thunder0);
        i.setRainTime(rainTime0);
        i.setThunderTime(thunderTime0);
        SkyRites.clearCooldowns();
        ConfluenceSorceryTests.clearEntities(w, x, y, z, 60);
        TestArea.clear(w, x - 12, y - 1, z - 12, x + 12, y + 24, z + 12);
    }
}
