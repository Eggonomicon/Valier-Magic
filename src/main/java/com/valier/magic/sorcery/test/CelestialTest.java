package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import com.valier.magic.material.MagicMaterial;
import com.valier.magic.material.MagicMaterials;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.altar.AltarRecipe;
import com.valier.magic.sorcery.altar.AltarRecipes;
import com.valier.magic.sorcery.altar.TileCelestialAltar;
import com.valier.magic.sorcery.altar.TileLuminousTable;
import com.valier.magic.sorcery.compat.SorceryWaila;
import com.valier.magic.sorcery.item.ItemRockCrystal;
import com.valier.magic.sorcery.machine.TileStarlightGenerator;
import com.valier.magic.sorcery.sky.Constellations;

import cpw.mods.fml.common.Loader;

/**
 * {@code vmagic selftest sorcery.celestial}: Valier Sorcery's EV step. The Celestial Crafting Altar gathers and crafts
 * nothing without its four pillars (WAILA says so); with them it gathers four times a table, raises a Resonant crystal
 * to tier 4 and a constellation gem to EV keeping their crystals, still makes lower recipes, and its recipes are
 * refused by the lower altars. The Starlight Generator Mk IV sends 2,048 V, made in an EV assembler.
 */
final class CelestialTest {

    private CelestialTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 98, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
        int x = (cx << 4) + 8, y = 200, z = (cz << 4) + 8;
        long time = w.getWorldTime(), base = (time / 24000L) * 24000L;
        List<int[]> placed = new ArrayList<>();
        try {
            for (int dx = -2; dx <= 2; dx++)
                for (int dz = -2; dz <= 2; dz++) for (int yy = y; yy < 256; yy++) w.setBlockToAir(x + dx, yy, z + dz);
            SkyTest.clearWeather(w);
            w.setWorldTime(base + 18000);
            w.setBlock(x, y, z, SorceryBlocks.celestialAltar);
            placed.add(new int[] { x, y, z });
            TileCelestialAltar a = (TileCelestialAltar) w.getTileEntity(x, y, z);
            check(
                a.tier() == 3 && a.maxStarlight() == TileCelestialAltar.BUFFER,
                "the Celestial altar is tier 3, holding 16,000 starlight");
            check(!a.checkPillars(), "without its pillars it isn't complete");
            a.gather(4);
            check(a.starlight == 0, "and gathers nothing");
            check(
                lines(a).contains("valiersorcery.waila.pillars") || joined(a).contains("pillars"),
                "WAILA says the pillars are missing");

            ItemStack star = MagicMaterials.get(MagicMaterial.STARMETAL, gregtech.api.enums.OrePrefixes.block, 1);
            check(star != null, "there is a block of Starmetal");
            if (star == null) return;
            Block starBlock = Block.getBlockFromItem(star.getItem());
            int pillar = SorceryBlocks.marble.meta("pillar");
            for (int dx = -2; dx <= 2; dx += 4) for (int dz = -2; dz <= 2; dz += 4) {
                w.setBlock(x + dx, y, z + dz, SorceryBlocks.marble, pillar, 3);
                w.setBlock(x + dx, y + 1, z + dz, SorceryBlocks.marble, pillar, 3);
                w.setBlock(x + dx, y + 2, z + dz, starBlock, star.getItemDamage(), 3);
                for (int dy = 0; dy < 3; dy++) placed.add(new int[] { x + dx, y + dy, z + dz });
            }
            check(a.checkPillars(), "with two Marble Pillars and a Starmetal block at each corner it is complete");
            a.gather(4);
            int celestial = a.lastGather;
            w.setBlock(x, y + 6, z, SorceryBlocks.luminousTable);
            placed.add(new int[] { x, y + 6, z });
            TileLuminousTable table = (TileLuminousTable) w.getTileEntity(x, y + 6, z);
            table.gather(4);
            check(
                table.lastGather > 0
                    && Math.abs(celestial - table.lastGather * TileCelestialAltar.RATE / SorceryConfig.tableRate) <= 2,
                "it gathers four times a table (" + table.lastGather + " -> " + celestial + " per 1000)");

            AltarRecipe r = AltarRecipes.byId("celestial_crystal");
            ItemStack[] grid = AltarTwoTest.lay(r);
            check(
                r != null && r.tier == 3 && grid != null,
                "the Celestial crystal step is a tier-3 recipe made of real items (titanium, data circuits)");
            if (grid == null) return;
            ItemRockCrystal.withProps(grid[4], new ItemRockCrystal.Props(350, 85, 20));
            check(
                AltarRecipes.find(grid, 2) == null && AltarRecipes.find(grid, 3) == r,
                "the Starlight altar refuses it; the Celestial takes it");
            ItemStack out = craft(w, a, grid, r);
            ItemRockCrystal.Props p = ItemRockCrystal.get(out);
            check(
                out != null && out.getItem() == SorceryItems.starlitCrystal
                    && out.getItemDamage() == 4
                    && p != null
                    && p.size == 350
                    && p.purity == 85,
                "it makes a tier-4 (EV) Starlit Crystal keeping the crystal");

            AltarRecipe g = AltarRecipes.byId("celestial_gem_fornax");
            ItemStack[] gg = AltarTwoTest.lay(g);
            ItemRockCrystal.withProps(gg[4], new ItemRockCrystal.Props(250, 60, 10));
            ItemStack gem = craft(w, a, gg, g);
            check(
                gem != null && gem.getItem() == SorceryItems.gems[Constellations.byName("fornax").index]
                    && gem.getItemDamage() == 4
                    && ItemRockCrystal.get(gem) != null,
                "a Fornax gem raised to EV under its star chart, keeping its crystal");
            ItemStack[] parchment = AltarTwoTest.lay(AltarRecipes.byId("parchment"));
            check(craft(w, a, parchment, AltarRecipes.byId("parchment")) != null, "it still makes the table's recipes");

            w.setBlock(x, y + 9, z, SorceryBlocks.starlightGenerator, 3, 3);
            placed.add(new int[] { x, y + 9, z });
            TileStarlightGenerator mk4 = (TileStarlightGenerator) w.getTileEntity(x, y + 9, z);
            check(
                mk4.volts() == 2048 && Math.abs(mk4.capacity() - 64 * SorceryConfig.generatorBuffer) < 1e-6,
                "the Mk IV sends 2,048 V (EV) with 64x the Mk I's bank");
            if (Loader.isModLoaded("gregtech")) check(
                HvTest.Gt.makes(
                    gregtech.api.recipe.RecipeMaps.assemblerRecipes,
                    new ItemStack(SorceryBlocks.starlightGenerator, 1, 3),
                    1920),
                "an EV assembler makes the Mk IV");
        } finally {
            TileLuminousTable a = w.getTileEntity(x, y, z) instanceof TileLuminousTable
                ? (TileLuminousTable) w.getTileEntity(x, y, z)
                : null;
            if (a != null) for (int i = 0; i < a.getSizeInventory(); i++) a.setInventorySlotContents(i, null);
            for (int i = placed.size() - 1; i >= 0; i--)
                w.setBlockToAir(placed.get(i)[0], placed.get(i)[1], placed.get(i)[2]);
            w.setWorldTime(time);
        }
    }

    static ItemStack craft(WorldServer w, TileLuminousTable t, ItemStack[] grid, AltarRecipe r) {
        t.setInventorySlotContents(TileLuminousTable.OUTPUT, null);
        for (int i = 0; i < 9; i++) t.setInventorySlotContents(i, grid[i]);
        for (int i = 0; i < r.ticks + 2 && t.getStackInSlot(TileLuminousTable.OUTPUT) == null; i++) {
            t.starlight = t.maxStarlight();
            t.updateEntity();
        }
        ItemStack out = t.getStackInSlot(TileLuminousTable.OUTPUT);
        for (int i = 0; i < t.getSizeInventory(); i++) t.setInventorySlotContents(i, null);
        return out;
    }

    static String joined(TileLuminousTable t) {
        return String.join("|", lines(t));
    }

    static List<String> lines(TileLuminousTable t) {
        List<String> out = new ArrayList<>();
        SorceryWaila.lines(SorceryBlocks.celestialAltar, 0, SorceryWaila.data(t), out, false);
        List<String> plain = new ArrayList<>();
        for (String l : out) plain.add(l.replaceAll("§.", ""));
        return plain;
    }
}
