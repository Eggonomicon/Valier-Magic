package com.valier.magic.sorcery.test;

import net.minecraft.world.WorldServer;

import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;

/**
 * Valier Sorcery's self-test steps, run by the Valier Magic core on a test server started with
 * {@code -Dvaliermagic.selftest=true}: {@code vmagic selftest sorcery.*} (or one step, e.g. {@code sorcery.altar}).
 * Each step runs at once (no waiting for ticks); the core logs its PASS/FAIL lines and a SUMMARY per step. Never run
 * them on Valier: they build in the world and change its time and weather.
 */
public final class SelfTest {

    /**
     * Valier Sorcery's build area in the test world (chunk coordinates; the core gives it chunks x 800..860, z
     * 600..660).
     */
    public static final int CX = 800, CZ = 600;

    private SelfTest() {}

    public static void register() {
        SelfTests.register("sorcery.sky", () -> new Step(SkyTest::run));
        SelfTests.register("sorcery.items", () -> new Step(ItemTest::run));
        SelfTests.register("sorcery.ores", () -> new Step(OreTest::run));
        SelfTests.register("sorcery.retrogen", () -> new Step(RetroTest::run));
        SelfTests.register("sorcery.altar", () -> new Step(AltarTest::run));
        SelfTests.register("sorcery.tome", () -> new Step(TomeTest::run));
        SelfTests.register("sorcery.recipes", () -> new Step(RecipeTest::run));
        SelfTests.register("sorcery.perf", () -> new Step(PerfTest::run));
        SelfTests.register("sorcery.generator", GeneratorTest::new);
        SelfTests.register("sorcery.sockets", () -> new Step(SocketTest::run));
        SelfTests.register("sorcery.lens", () -> new Step(LensTest::run));
        SelfTests.register("sorcery.lightwell", LightwellTest::new);
        SelfTests.register("sorcery.altar2", () -> new Step(AltarTwoTest::run));
        SelfTests.register("sorcery.valier", ValierPipesTest::new);
        SelfTests.register("sorcery.waila", () -> new Step(WailaTest::run));
        SelfTests.register("sorcery.hv", () -> new Step(HvTest::run));
        SelfTests.register("sorcery.constellations", () -> new Step(ConstellationTest::run));
        SelfTests.register("sorcery.attunement", () -> new Step(AttunementTest::run));
        SelfTests.register("sorcery.gems", () -> new Step(GemEffectTest::run));
        SelfTests.register("sorcery.rituals", () -> new Step(RitualTest::run));
        SelfTests.register("sorcery.celestial", () -> new Step(CelestialTest::run));
        SelfTests.register("sorcery.generators", () -> new Step(GeneratorLineTest::run));
        SelfTests.register("sorcery.network", () -> new Step(NetworkTest::run));
        SelfTests.register("sorcery.luv", () -> new Step(LuvTest::run));
        SelfTests.register("sorcery.zpm", () -> new Step(ZpmTest::run));
        SelfTests.register("sorcery.uv", () -> new Step(GatewayTest::run));
        SelfTests.register("sorcery.endgame", () -> new Step(EndgameTest::run));
        SelfTests.register("sorcery.infusion", () -> new Step(InfusionTest::run));
        SelfTests.register("sorcery.quests", () -> new Step(QuestTest::run));
        SelfTests.register("sorcery.eternal", () -> new Step(EternalTest::run));
        SelfTests.register("sorcery.tiles", () -> new Step(TileMappingTest::run));
        SelfTests.register("sorcery.kindling", () -> new Step(KindlingTest::run)); // 1.1.1: Confluence Kindling
        SelfTests.register("sorcery.crops", () -> new Step(CropTest::run)); // 1.2: CropsNH crops
        SelfTests.register("sorcery.elixirs", () -> new Step(ElixirTest::run)); // 1.2: star elixir effects
        SelfTests.register("sorcery.fractions", () -> new Step(FractionTest::run)); // 1.2: GT starlight distillation
        SelfTests.register("sorcery.athanor", AthanorDistillTest::new); // 1.2: lens hatch, Distillation, Retort
        SelfTests.register("sorcery.infusions", () -> new Step(StarInfusionTest::run)); // 1.2: star-picked
        SelfTests.register("sorcery.gear", () -> new Step(GearTest::run)); // 1.3: sets, abilities, Forms
        SelfTests.register("sorcery.spirits", () -> new Step(SpiritsTest::run)); // 1.4: star-led spirit jobs
        SelfTests.register("sorcery.automata", () -> new Step(AutomataTest::run)); // 1.4: star-led kinds, boons
        SelfTests.register("sorcery.fallen", () -> new Step(FallenTest::run)); // 1.5: Fallen Stars, Timeless Vigil
        SelfTests.register("sorcery.realm", () -> new Step(RealmTest::run)); // 1.5: the realm sky, crystals, lens
        com.valier.magic.sorcery.confluence.test.ConfluenceSorceryTests.register(); // sorcery.c11.*: 1.1 circles
        LiveCopyTests.register(); // live.*: only with -Dvaliermagic.livecopy=true, on a copy of Valier's world
    }

    /** A step that does all its checks in {@link #begin()}. */
    static final class Step extends SelfTestStep {

        private final Runnable body;

        Step(Runnable body) {
            this.body = body;
        }

        @Override
        public void begin() {
            try {
                body.run();
            } finally {
                done();
            }
        }
    }

    public static void check(boolean ok, String what) {
        SelfTests.check(ok, what);
    }

    public static void log(String text) {
        SelfTests.log(text);
    }

    /** Loads (generating if needed) every chunk in the box, so a test's rig and its neighbours are all there. */
    public static void load(WorldServer w, int cx0, int cz0, int cx1, int cz1) {
        for (int cx = cx0; cx <= cx1; cx++)
            for (int cz = cz0; cz <= cz1; cz++) w.theChunkProviderServer.loadChunk(cx, cz);
    }

    public static int loadedChunks(WorldServer w) {
        return w.theChunkProviderServer.loadedChunks.size();
    }
}
