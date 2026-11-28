package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.altar.AltarRecipe;
import com.valier.magic.sorcery.altar.AltarRecipes;
import com.valier.magic.sorcery.altar.TileLuminousTable;
import com.valier.magic.sorcery.item.ItemComponent;
import com.valier.magic.sorcery.item.ItemRockCrystal;
import com.valier.magic.sorcery.machine.TileStarlightGenerator;
import com.valier.magic.sorcery.socket.SorcerySockets;

import cpw.mods.fml.common.Loader;

/**
 * {@code vmagic selftest sorcery.hv}: Valier Sorcery's HV step. The Starlight Generator Mk III sends 512 V with its own
 * bank; GregTech makes it (assembler, HV) and the Starmetal Lens (laser engraver, HV, under a diamond lens that isn't
 * used up); the Starlight Crafting Altar raises a tier-2 Starlit Crystal to tier 3 (Resonant) under a Starmetal lens,
 * keeping its size, purity and cut, and a table refuses it.
 */
final class HvTest {

    private HvTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 78, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
        int x = (cx << 4) + 8, y = 200, z = (cz << 4) + 8;
        for (int yy = y; yy < 256; yy++) w.setBlockToAir(x, yy, z);
        long time = w.getWorldTime();
        try {
            w.setBlock(x, y, z, SorceryBlocks.starlightGenerator, 2, 3);
            TileStarlightGenerator g = (TileStarlightGenerator) w.getTileEntity(x, y, z);
            check(g != null && g.tier() == 2 && g.volts() == 512, "the Starlight Generator Mk III is HV: 512 V");
            check(
                g != null && Math.abs(g.capacity() - 16 * SorceryConfig.generatorBuffer) < 1e-6,
                "its bank holds 16x the Mk I's (" + (g == null ? 0 : (long) g.capacity()) + " starlight)");
            w.setBlockToAir(x, y, z);

            if (Loader.isModLoaded("gregtech")) {
                check(
                    Gt.makes(
                        gregtech.api.recipe.RecipeMaps.assemblerRecipes,
                        new ItemStack(SorceryBlocks.starlightGenerator, 1, 2),
                        480),
                    "an HV assembler makes the Mk III from a Mk II");
                check(
                    Gt.makes(
                        gregtech.api.recipe.RecipeMaps.laserEngraverRecipes,
                        ItemComponent.make(ItemComponent.STARMETAL_LENS, 1),
                        480),
                    "an HV laser engraver makes the Starmetal Lens");
            }

            AltarRecipe r = AltarRecipes.byId("resonant_crystal");
            check(
                r != null && r.tier == 2 && r.keepsCrystal,
                "the Resonant crystal step is an altar-only recipe that keeps the crystal");
            if (r == null) return;
            ItemStack[] grid = AltarTwoTest.lay(r);
            check(
                grid != null,
                "its pattern can be laid out from real items (stainless steel, Duskmetal, HV circuits)");
            if (grid == null) return;
            ItemRockCrystal.withProps(grid[4], new ItemRockCrystal.Props(300, 80, 15));
            check(
                AltarRecipes.find(grid, 1) == null && AltarRecipes.find(grid, 2) == r,
                "a table refuses it, the altar takes it");
            w.setBlock(x, y, z, SorceryBlocks.starlightAltar);
            TileLuminousTable t = (TileLuminousTable) w.getTileEntity(x, y, z);
            for (int i = 0; i < 9; i++) t.setInventorySlotContents(i, grid[i]);
            t.starlight = t.maxStarlight();
            w.setWorldTime(6000);
            for (int i = 0; i < r.ticks + 2; i++) {
                t.starlight = t.maxStarlight();
                t.updateEntity();
            }
            ItemStack out = t.getStackInSlot(TileLuminousTable.OUTPUT);
            ItemRockCrystal.Props p = ItemRockCrystal.get(out);
            check(
                out != null && out.getItem() == SorceryItems.starlitCrystal && out.getItemDamage() == 3,
                "the altar makes a tier-3 (HV) Starlit Crystal");
            check(
                p != null && p.size == 300 && p.purity == 80 && p.cut == 15,
                "and it keeps the crystal's size 300, purity 80, cut 15 ("
                    + (p == null ? "none" : p.size + "/" + p.purity + "/" + p.cut)
                    + ")");
            check(
                SorcerySockets.crystal(3)
                    .getItem() instanceof com.valier.magic.socket.ISocketable,
                "the tier-3 crystal is a socketable");
            for (int i = 0; i < t.getSizeInventory(); i++) t.setInventorySlotContents(i, null);
        } finally {
            w.setBlockToAir(x, y, z);
            w.setWorldTime(time);
        }
    }

    static final class Gt {

        static boolean makes(gregtech.api.recipe.RecipeMap<?> map, ItemStack want, int eut) {
            Item item = want.getItem();
            for (gregtech.api.util.GTRecipe r : map.getAllRecipes()) {
                if (r.mOutputs == null || r.mEUt != eut) continue;
                for (ItemStack o : r.mOutputs)
                    if (o != null && o.getItem() == item && o.getItemDamage() == want.getItemDamage()) return true;
            }
            return false;
        }
    }
}
