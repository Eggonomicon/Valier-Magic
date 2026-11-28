package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.sorcery.altar.AltarRecipe;
import com.valier.magic.sorcery.altar.AltarRecipes;
import com.valier.magic.sorcery.altar.TileLuminousTable;
import com.valier.magic.sorcery.altar.TileStarlightAltar;

/**
 * {@code vmagic selftest sorcery.altar2}: the Starlight Crafting Altar holds {@link SorceryConfig#altarBuffer}
 * starlight, gathers twice what a table does at the same spot, crafts the Ember-charged lens (tier 2) from real items
 * (Duskmetal plates, Valier Embers' Ember Crystals, good circuits, a Dawnstone lens) that a table refuses, and still
 * crafts the table's recipes.
 */
final class AltarTwoTest {

    private AltarTwoTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 66, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
        int x = (cx << 4) + 8, y = 200, z = (cz << 4) + 8;
        for (int yy = y; yy < 256; yy++) w.setBlockToAir(x, yy, z);
        long time = w.getWorldTime();
        try {
            SkyTest.clearWeather(w);
            w.setWorldTime(18000);
            w.setBlock(x, y, z, SorceryBlocks.luminousTable);
            TileLuminousTable table = (TileLuminousTable) w.getTileEntity(x, y, z);
            table.gather(4);
            int tableGather = table.lastGather;
            w.setBlockToAir(x, y, z);
            w.setBlock(x, y, z, SorceryBlocks.starlightAltar);
            TileLuminousTable t = (TileLuminousTable) w.getTileEntity(x, y, z);
            check(
                t instanceof TileStarlightAltar && t.tier() == 2 && t.maxStarlight() == SorceryConfig.altarBuffer,
                "the altar is a tier-2 gatherer holding " + SorceryConfig.altarBuffer + " starlight");
            if (!(t instanceof TileStarlightAltar)) return;
            t.gather(4);
            check(
                tableGather > 0
                    && Math.abs(t.lastGather - tableGather * SorceryConfig.altarRate / SorceryConfig.tableRate) <= 1,
                "it gathers " + SorceryConfig.altarRate
                    + "x the table at the same spot ("
                    + tableGather
                    + " -> "
                    + t.lastGather
                    + " per 1000)");

            AltarRecipe lens = AltarRecipes.byId("ember_lens");
            check(lens != null && lens.tier == 2, "the Ember-charged lens is an altar-only (tier 2) recipe");
            if (lens == null) return;
            ItemStack[] grid = lay(lens);
            check(
                grid != null,
                "its pattern can be laid out from real items (Duskmetal, Ember Crystals, circuits, a Dawnstone lens)");
            if (grid == null) return;
            check(
                AltarRecipes.find(grid, 1) == null && AltarRecipes.find(grid, 2) == lens,
                "a table refuses it, the altar takes it");
            for (int i = 0; i < 9; i++) t.setInventorySlotContents(i, grid[i]);
            t.starlight = SorceryConfig.altarBuffer;
            w.setWorldTime(6000);
            for (int i = 0; i < lens.ticks; i++) t.updateEntity();
            ItemStack out = t.getStackInSlot(TileLuminousTable.OUTPUT);
            check(
                out != null && out.getItem() == Item.getItemFromBlock(SorceryBlocks.lens) && out.getItemDamage() == 1,
                "the altar crafts an Ember-charged lens");
            t.setInventorySlotContents(TileLuminousTable.OUTPUT, null);

            AltarRecipe parchment = AltarRecipes.byId("parchment");
            ItemStack[] g2 = lay(parchment);
            for (int i = 0; i < 9; i++) t.setInventorySlotContents(i, g2[i]);
            t.starlight = SorceryConfig.altarBuffer;
            for (int i = 0; i < parchment.ticks; i++) t.updateEntity();
            check(
                t.getStackInSlot(TileLuminousTable.OUTPUT) != null,
                "it still crafts the table's recipes (parchment)");
        } finally {
            TileLuminousTable t = (TileLuminousTable) w.getTileEntity(x, y, z);
            if (t != null) for (int i = 0; i < t.getSizeInventory(); i++) t.setInventorySlotContents(i, null);
            w.setBlockToAir(x, y, z);
            w.setWorldTime(time);
        }
    }

    /** The recipe's grid from real items (first ore dictionary entry for names); null if one is missing. */
    static ItemStack[] lay(AltarRecipe r) {
        ItemStack[] grid = new ItemStack[9];
        for (int i = 0; i < 9; i++) {
            Object c = r.cell(i);
            if (c instanceof ItemStack) grid[i] = ((ItemStack) c).copy();
            else if (c instanceof String) {
                List<ItemStack> ores = OreDictionary.getOres((String) c);
                if (ores.isEmpty()) return null;
                grid[i] = ores.get(0)
                    .copy();
            }
            if (grid[i] != null && grid[i].getItemDamage() == OreDictionary.WILDCARD_VALUE) grid[i].setItemDamage(0);
        }
        return grid;
    }
}
