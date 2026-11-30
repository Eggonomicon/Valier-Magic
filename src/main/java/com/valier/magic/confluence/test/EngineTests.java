package com.valier.magic.confluence.test;

import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;

import com.valier.magic.confluence.ClaimCheck;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.IConfluencePool;
import com.valier.magic.confluence.Teams;
import com.valier.magic.confluence.engine.Engine;
import com.valier.magic.confluence.engine.EngineRegistry;
import com.valier.magic.confluence.engine.TileConfluenceEngine;
import com.valier.magic.confluence.item.ItemConfluenceFocus;
import com.valier.magic.confluence.realm.RealmBlocks;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;

/**
 * The Confluence Engine's self-test (1.5): {@code confluence.engine}. It needs its casing and the Gyre Heart; then it
 * makes Quintessence, is its team's pool in that world, refuses a second Engine for the team, holds the weather, paints
 * the biome of the team's own claim, and frees its place when broken.
 */
public final class EngineTests {

    private EngineTests() {}

    public static void register() {
        SelfTests.register("confluence.engine", Main::new);
    }

    static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-0000000a7701");

    static TileConfluenceEngine build(WorldServer w, int x, int y, int z) {
        for (int dx = -1; dx <= 1; dx++)
            for (int dy = -2; dy <= 0; dy++) for (int dz = -1; dz <= 1; dz++) if (!(dx == 0 && dz == 0 && dy >= -1))
                w.setBlock(x + dx, y + dy, z + dz, RealmBlocks.stone, RealmBlocks.CASING, 3);
        w.setBlock(x, y, z, Engine.controller, 0, 3);
        TileConfluenceEngine e = (TileConfluenceEngine) w.getTileEntity(x, y, z);
        e.owner = OWNER;
        return e;
    }

    static final class Main extends SelfTestStep {

        WorldServer w;
        int x0, z0, y = 10;
        TileConfluenceEngine e, second;
        String team, claimKey;
        long made0, painted0, weather0;
        boolean wasRaining;

        @Override
        public void begin() {
            w = TestArea.overworld();
            x0 = (1740 << 4) + 8;
            z0 = (1300 << 4) + 8;
            TestArea.keepLoaded(w, 1738, 1298, 1743, 1302);
            TestArea.clear(w, x0 - 4, 2, z0 - 4, x0 + 40, 16, z0 + 4);
            team = Teams.of(OWNER);
            e = build(w, x0, y, z0);
            check(e.checkStructure(), "the casing and the controller make an Engine");
            e.addEmber(100_000_000, false);
            e.starlight.setStarlight(10_000_000);
            e.wake();
            made0 = TileConfluenceEngine.made;
            painted0 = TileConfluenceEngine.painted;
            weather0 = TileConfluenceEngine.weatherChanges;
            claimKey = w.provider.dimensionId + ":" + (x0 >> 4) + ":" + (z0 >> 4);
            ClaimCheck.TEST_CLAIMS.put(claimKey, team);
            // the test chunk may still be desert from an earlier run: plains first, so the painting shows
            net.minecraft.world.chunk.Chunk ch = w.getChunkFromChunkCoords(x0 >> 4, z0 >> 4);
            for (int i = 0; i < 256; i++) com.valier.magic.confluence.rite.WorldRites.BiomeShaping.setBiome(ch, i, 1);
            wasRaining = w.getWorldInfo()
                .isRaining();
        }

        @Override
        public void tick(int t) {
            TestArea.keepLoaded(w, 1738, 1298, 1743, 1302);
            if (t == 30) {
                check(!e.running() && TileConfluenceEngine.made == made0, "without the Gyre Heart it stands still");
                setHeart(e);
                ItemStack focus = new ItemStack(ConfluenceContent.focus, 1, ItemConfluenceFocus.BIOME);
                NBTTagCompound tag = new NBTTagCompound();
                tag.setInteger("Biome", 2); // desert
                focus.setTagCompound(tag);
                setFocus(e, focus);
                w.getWorldInfo()
                    .setRaining(true);
                setWeather(e, 1);
                e.wake();
            }
            if (t == 90) {
                check(e.running(), "with the Gyre Heart it runs");
                check(TileConfluenceEngine.made > made0 && e.quint.getFluidAmount() > 0, "it makes Quintessence");
                IConfluencePool pool = EngineRegistry.poolFor(w, team);
                check(pool == e && pool.takePool(1000, 10, 10, true), "it is its team's pool in this world");
                check(
                    TileConfluenceEngine.painted > painted0 && w.getBiomeGenForCoords(x0, z0).biomeID == 2,
                    "it paints its team's own claim (" + w.getBiomeGenForCoords(x0, z0).biomeID + ")");
                check(
                    TileConfluenceEngine.weatherChanges == weather0 + 1 && !w.getWorldInfo()
                        .isRaining(),
                    "it clears the weather");
                second = build(w, x0 + 30, y, z0);
                setHeart(second);
                second.wake();
            }
            if (t == 150) {
                check(!second.running(), "a team's second Engine stands still");
                w.setBlockToAir(x0, y, z0);
                check(EngineRegistry.poolFor(w, team) == null, "broken, it is nobody's pool");
                done();
            }
        }

        @Override
        public void cleanup() {
            if (w == null) return;
            ClaimCheck.TEST_CLAIMS.remove(claimKey);
            w.getWorldInfo()
                .setRaining(wasRaining);
            TestArea.clear(w, x0 - 4, 2, z0 - 4, x0 + 40, 16, z0 + 4);
            TestArea.killEntities(w, x0 - 4, 2, z0 - 4, x0 + 40, 16, z0 + 4);
        }

        @Override
        public int timeoutTicks() {
            return 300;
        }
    }

    // the Engine's fields are the controller's; the test sets them as a player would
    static void setHeart(TileConfluenceEngine e) {
        com.valier.magic.confluence.engine.EngineTestAccess.heart(e);
    }

    static void setFocus(TileConfluenceEngine e, ItemStack f) {
        com.valier.magic.confluence.engine.EngineTestAccess.focus(e, f);
    }

    static void setWeather(TileConfluenceEngine e, int mode) {
        com.valier.magic.confluence.engine.EngineTestAccess.weather(e, mode);
    }
}
