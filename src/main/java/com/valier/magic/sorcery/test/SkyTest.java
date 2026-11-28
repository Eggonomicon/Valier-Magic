package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;
import static com.valier.magic.sorcery.test.SelfTest.log;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.init.Blocks;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Constellations;
import com.valier.magic.sorcery.sky.SkyDims;
import com.valier.magic.sorcery.sky.SkyEvents;
import com.valier.magic.sorcery.sky.SkyNoise;
import com.valier.magic.sorcery.sky.Starlight;

/**
 * {@code vsorcery selftest sky}: the constellations and which show each night, the starlight curve and its parts, the
 * sky spread, which dimensions have starlight, and starlight at a real place by night, by day and under a roof.
 */
final class SkyTest {

    private SkyTest() {}

    static void run() {
        int major = 0, weak = 0, minor = 0;
        for (Constellation c : Constellations.ALL) {
            if (c.kind == Constellation.Kind.MAJOR) major++;
            else if (c.kind == Constellation.Kind.WEAK) weak++;
            else minor++;
        }
        check(
            major == 5 && weak == 7 && minor == 4,
            "16 constellations: 5 major, 7 weak, 4 minor (" + major + "/" + weak + "/" + minor + ")");

        long seed = 0x1234ABCDL;
        boolean same = true, majorsAlways = true, twoWeak = true, minorRight = true;
        Set<String> nights = new HashSet<>();
        for (long day = 0; day < 200; day++) {
            int phase = (int) (day % 8);
            List<Constellation> a = Constellations.visible(seed, day, phase),
                b = Constellations.visible(seed, day, phase);
            same &= a.equals(b);
            int w = 0;
            StringBuilder key = new StringBuilder();
            for (Constellation c : Constellations.ALL) {
                boolean v = a.contains(c);
                if (c.kind == Constellation.Kind.MAJOR) majorsAlways &= v;
                if (c.kind == Constellation.Kind.WEAK && v) {
                    w++;
                    key.append(c.name)
                        .append(',');
                }
                if (c.kind == Constellation.Kind.MINOR) minorRight &= v == ((c.moonPhases >> phase & 1) != 0);
            }
            twoWeak &= w >= 2;
            nights.add(key.toString());
        }
        check(same, "the same sky seed and night always give the same constellations");
        check(majorsAlways, "major constellations show every night");
        check(twoWeak, "at least two weak constellations every night (200 nights)");
        check(
            nights.size() >= 20,
            "weak constellations change from night to night (" + nights.size() + " different skies in 200 nights)");
        check(minorRight, "minor constellations show exactly on their moon phases");
        check(
            !Constellations.visible(seed, 5, 0)
                .equals(Constellations.visible(seed ^ 1, 5, 0))
                || !Constellations.visible(seed, 6, 0)
                    .equals(Constellations.visible(seed ^ 1, 6, 0)),
            "another world (sky seed) has other nights");

        check(Starlight.night(0F) == 0, "no starlight at noon (celestial angle 0)");
        check(Math.abs(Starlight.night(0.5F) - 1) < 1e-6, "full starlight at midnight");
        double dusk = Starlight.night(0.25F);
        check(dusk > 0.4 && dusk < 0.6, "half at sunset (" + fmt(dusk) + ")");
        check(
            Starlight.moon(0) == 1.0 && Math.abs(Starlight.moon(4) - 0.65) < 1e-9
                && Starlight.moon(2) < 1
                && Starlight.moon(2) > 0.65,
            "full moon 1.0, new moon 0.65, half moon between");
        check(
            Starlight.weather(0, 0) == 1.0 && Math.abs(Starlight.weather(1, 0) - 0.4) < 1e-9
                && Math.abs(Starlight.weather(1, 1) - 0.2) < 1e-9,
            "rain takes 60% off, thunder another 20%");
        check(
            Starlight.height(10) == 0.3 && Starlight.height(168) == 1.0 && Starlight.height(100) > Starlight.height(64),
            "higher is better: 0.3 low down, 1.0 from y 168");

        double min = 1, max = 0, jump = 0;
        long sky = 987654321L;
        for (int i = 0; i < 4000; i++) {
            int x = i * 37 - 70000, z = i * 53 + 11000;
            double v = SkyNoise.spread(sky, x, z);
            min = Math.min(min, v);
            max = Math.max(max, v);
            jump = Math.max(jump, Math.abs(v - SkyNoise.spread(sky, x + 1, z)));
        }
        check(
            min >= 0 && max <= 1 && min < 0.15 && max > 0.85,
            "sky spread covers 0..1 (" + fmt(min) + ".." + fmt(max) + ")");
        check(jump < 0.06, "sky spread is smooth: neighbours differ by at most " + fmt(jump));

        // Dimensions.
        check(SkyDims.isStarlit(DimensionManager.getProvider(0)), "the Overworld has starlight");
        check(!SkyDims.isStarlit(WorldProvider.getProviderForDimension(-1)), "the Nether has none");
        check(!SkyDims.isStarlit(WorldProvider.getProviderForDimension(1)), "the End has none (not in the config)");
        int space = 0, personal = 0;
        boolean spaceOk = true, personalOk = true;
        for (Integer id : DimensionManager.getStaticDimensionIDs()) {
            WorldProvider p;
            try {
                p = DimensionManager.createProviderFor(id);
            } catch (Throwable t) {
                continue;
            }
            if (SkyDims.isSpace(p)) {
                space++;
                spaceOk &= SkyDims.isStarlit(p) && SkyDims.factor(p) > 1.0;
            }
            if (SkyDims.isPersonalSpace(p)) {
                personal++;
                personalOk &= SkyDims.isStarlit(p);
            }
        }
        log("space dimensions found: " + space + ", personal dimensions found: " + personal);
        check(
            space > 0 && spaceOk,
            "Galacticraft/GalaxySpace dimensions have starlight, stronger than the Overworld's (" + space + " found)");
        if (personal > 0) check(personalOk, "Personal Space dimensions have starlight (" + personal + " found)");
        else check(
            SkyDims.isPersonalSpaceClass("me.eigenraven.personalspace.world.PersonalWorldProvider"),
            "Personal Space's world provider counts as starlit (no personal dimension exists here, checked by class)");

        WorldServer w = DimensionManager.getWorld(0);
        check(
            SkyEvents.seed(w) == SkyDims.skySeed(w) && SkyEvents.seed(w) != w.getSeed(),
            "a world's sky seed is fixed and isn't its seed");
        check(
            SkyDims.skySeed(w.getSeed(), 0) != SkyDims.skySeed(w.getSeed(), 7),
            "each dimension has its own sky seed");

        // A real place: open sky at y 200.
        int bx = (SelfTest.CX << 4) + 8, bz = (SelfTest.CZ << 4) + 8, by = 200;
        SelfTest.load(w, SelfTest.CX - 1, SelfTest.CZ - 1, SelfTest.CX + 1, SelfTest.CZ + 1);
        long time = w.getWorldTime();
        boolean raining = w.getWorldInfo()
            .isRaining(),
            thundering = w.getWorldInfo()
                .isThundering();
        try {
            clearWeather(w);
            for (int y = by + 1; y < 256; y++) w.setBlockToAir(bx, y, bz);
            w.setWorldTime(18000); // midnight
            double night = Starlight.at(w, SkyEvents.seed(w), bx, by, bz);
            w.setWorldTime(6000); // noon
            double noon = Starlight.at(w, SkyEvents.seed(w), bx, by, bz);
            w.setWorldTime(18000);
            w.setBlock(bx, by + 6, bz, Blocks.stone);
            double roofed = Starlight.at(w, SkyEvents.seed(w), bx, by, bz);
            w.setBlockToAir(bx, by + 6, bz);
            check(night > 0.1, "starlight at midnight under open sky (" + fmt(night) + ")");
            check(noon == 0, "no starlight at noon");
            check(roofed == 0, "no starlight under a roof");
        } finally {
            w.setWorldTime(time);
            w.getWorldInfo()
                .setRaining(raining);
            w.getWorldInfo()
                .setThundering(thundering);
        }
    }

    static void clearWeather(WorldServer w) {
        w.getWorldInfo()
            .setRaining(false);
        w.getWorldInfo()
            .setThundering(false);
        w.rainingStrength = 0F;
        w.prevRainingStrength = 0F;
        w.thunderingStrength = 0F;
        w.prevThunderingStrength = 0F;
    }

    static String fmt(double v) {
        return String.format("%.3f", v);
    }
}
