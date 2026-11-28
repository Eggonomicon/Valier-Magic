package com.valier.magic.embers.confluence;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;

import com.mojang.authlib.GameProfile;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.hybrid.TileSocketingTable;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.TestArea;

/**
 * {@code embers.confluence}: the Ancient Codex becomes the Confluence Codex; a tier-5 socket frame is refused by the
 * Socketing Table (WAILA says a higher station is needed) and worked by the Celestial Socketing Altar; the Astral Forge
 * builds its edges and forges a Celestial Core from its inputs for ember and starlight; WAILA lines. Chunk 748, 600.
 */
final class ConfluenceTests {

    private ConfluenceTests() {}

    static final class Step extends SelfTestStep {

        WorldServer w;
        int x0, z0;
        final List<int[]> placed = new ArrayList<>();
        TileSocketingTable table;
        TileCelestialSocketingAltar altar;
        TileAstralForge forge;

        @Override
        public int timeoutTicks() {
            return 500;
        }

        void put(int x, int y, int z, net.minecraft.block.Block b, int meta) {
            w.setBlock(x, y, z, b, meta, 3);
            placed.add(new int[] { x, y, z });
        }

        @SuppressWarnings("unchecked")
        <T extends TileEntity> T tile(int x, int y, int z, Class<T> c) {
            TileEntity te = w.getTileEntity(x, y, z);
            return c.isInstance(te) ? (T) te : null;
        }

        static ItemStack host() {
            ItemStack s = new ItemStack(Items.diamond_pickaxe);
            SocketHosts.enableHeat(s);
            for (int lv = 0; lv < 2; lv++) {
                SocketHosts.addHeat(s, SocketHosts.heatToTemper(lv));
                SocketHosts.temper(s);
            }
            return s;
        }

        @Override
        public void begin() throws Exception {
            w = TestArea.overworld();
            TestArea.keepLoaded(w, 746, 598, 750, 602);
            x0 = (748 << 4) + 8;
            z0 = (600 << 4) + 8;
            TestArea.clear(w, x0 - 8, 4, z0 - 8, x0 + 7, 30, z0 + 7);
            FakePlayer p = FakePlayerFactory
                .get(w, new GameProfile(UUID.fromString("00000000-0000-4000-8000-0000000c0de0"), "[VMagicConf]"));

            // the Ancient Codex becomes the Confluence Codex
            ItemStack after = Content.codex.onItemRightClick(new ItemStack(Content.codex), w, p);
            check(
                after != null && after.getItem() == ConfluenceTier.confluenceCodex,
                "the Ancient Codex becomes the Confluence Codex when used");

            // a tier-5 socket frame: the table refuses, the Celestial Socketing Altar works it
            put(x0 - 4, 5, z0 - 4, Content.socketingTable, 0);
            table = tile(x0 - 4, 5, z0 - 4, TileSocketingTable.class);
            table.setInventorySlotContents(TileSocketingTable.HOST, host());
            table.setInventorySlotContents(TileSocketingTable.PART, new ItemStack(Content.socketFrame, 1, 5));
            table.addEmber(8000, false);
            table.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(400, false);
            check(
                table.job() == null && table.needsHigherStation(),
                "the Socketing Table refuses a tier-5 (IV) frame and says a higher station is needed");
            put(x0, 5, z0 - 4, ConfluenceTier.celestialAltar, 0);
            altar = tile(x0, 5, z0 - 4, TileCelestialSocketingAltar.class);
            altar.setInventorySlotContents(TileSocketingTable.HOST, host());
            altar.setInventorySlotContents(TileSocketingTable.PART, new ItemStack(Content.socketFrame, 1, 5));
            altar.addEmber(64000, false);
            altar.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(3200, false);
            check(altar.job() != null && altar.maxTier() == 13, "the Celestial Socketing Altar takes it (up to UXV)");
            altar.wake();

            // the Astral Forge: edges, then a Celestial Core
            put(x0 + 3, 5, z0 + 3, ConfluenceTier.astralForge, 0);
            BlockAstralForge.placeEdges(w, x0 + 3, 5, z0 + 3);
            int edges = 0;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                placed.add(new int[] { x0 + 3 + dx, 5, z0 + 3 + dz });
                if (w.getBlock(x0 + 3 + dx, 5, z0 + 3 + dz) == ConfluenceTier.astralEdge) edges++;
            }
            check(edges == 8, "the Astral Forge builds its 8 edge blocks");
            forge = tile(x0 + 3, 5, z0 + 3, TileAstralForge.class);
            String sun = ConfluenceTier.plate("Sunsteel", "plateTitanium");
            List<ItemStack> plates = net.minecraftforge.oredict.OreDictionary.getOres(sun);
            List<ItemStack> aqua = net.minecraftforge.oredict.OreDictionary.getOres("gemAquamarine");
            if (plates.isEmpty() || aqua.isEmpty()) {
                log("NOTE no " + sun + " or Aquamarine in this pack: the forge recipe is not tested");
                return;
            }
            ItemStack pl = plates.get(0)
                .copy();
            pl.stackSize = 2;
            ItemStack aq = aqua.get(0)
                .copy();
            aq.stackSize = 1;
            forge.setInventorySlotContents(TileAstralForge.IN0, pl);
            forge.setInventorySlotContents(TileAstralForge.IN1, aq);
            forge.setInventorySlotContents(TileAstralForge.IN2, new ItemStack(Content.crystalEmber));
            check(forge.recipe() != null, "the Astral Forge knows the Celestial Core recipe");
            forge.addEmber(32000, false);
            forge.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(1600, false);
            forge.wake();
        }

        @Override
        public void tick(int t) {
            TestArea.keepLoaded(w, 746, 598, 750, 602);
            if (t != 340) return;
            ItemStack out = altar.getStackInSlot(TileSocketingTable.OUT);
            check(
                altar.raised == 1 && out != null && SocketHosts.highestSocketTier(out) == 5,
                "the altar raised a socket to tier 5");
            if (forge.recipe() != null || forge.made > 0) {
                ItemStack core = forge.getStackInSlot(TileAstralForge.OUT);
                check(
                    forge.made == 1 && core != null && core.getItem() == ConfluenceTier.celestialCore,
                    "the Astral Forge forged a Celestial Core");
                check(
                    Math.abs(32000 - forge.getEmber() - 8000) < 1e-6
                        && Math.abs(1600 - forge.getStarlight() - 400) < 1e-6,
                    "for 8000 ember and 400 starlight");
            }
            boolean lines = true;
            for (TileEntity te : new TileEntity[] { altar, forge, table }) {
                List<String> l = new ArrayList<>();
                EmbersWaila.lines(te, EmbersWaila.data(te), l, true);
                lines &= !l.isEmpty();
            }
            check(lines, "WAILA has lines for the altar, the forge and the table");
            done();
        }

        @Override
        public void cleanup() {
            if (w == null) return;
            for (int[] b : placed) {
                TileEntity te = w.getTileEntity(b[0], b[1], b[2]);
                if (te instanceof net.minecraft.inventory.IInventory inv)
                    for (int i = 0; i < inv.getSizeInventory(); i++) inv.setInventorySlotContents(i, null);
            }
            TestArea.fill(w, x0 - 8, 4, z0 - 8, x0 + 7, 30, z0 + 7, net.minecraft.init.Blocks.air, 0);
        }
    }
}
