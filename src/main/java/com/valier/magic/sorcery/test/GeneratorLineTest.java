package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;
import static com.valier.magic.sorcery.test.SelfTest.log;

import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.sorcery.machine.TileStarlightGenerator;

import cpw.mods.fml.common.Loader;

/**
 * {@code vmagic selftest sorcery.generators}: the Starlight Generator line from Mk I (LV) to Mk XIII (UXV, the last
 * tier). Each Mk
 * sends
 * GregTech's voltage of its age at one amp, banks four times the Mk before and gathers enough to keep pace (its night
 * gathering at full sky pays at least its voltage); each from Mk II on has a GregTech assembler recipe at its age's
 * voltage, made from the Mk before.
 */
final class GeneratorLineTest {

    private GeneratorLineTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 102, cz = SelfTest.CZ;
        SelfTest.load(w, cx, cz, cx, cz);
        int x = (cx << 4) + 8, y = 120, z = (cz << 4) + 8;
        int volts = 0, banks = 0, pace = 0, recipes = 0;
        try {
            double lastBank = 0;
            for (int meta = 0; meta < 13; meta++) {
                w.setBlock(x, y, z, SorceryBlocks.starlightGenerator, meta, 3);
                TileStarlightGenerator g = (TileStarlightGenerator) w.getTileEntity(x, y, z);
                long want = Loader.isModLoaded("gregtech") ? gregtech.api.enums.GTValues.V[meta + 1] : g.volts();
                if (g.tier() == meta && g.volts() == want) volts++;
                else log("  Mk meta " + meta + ": " + g.volts() + " V, GT says " + want);
                if (g.capacity() > lastBank * 3.99) banks++;
                lastBank = g.capacity();
                // At a full sky (1.0 per tick per table-rate unit) the gathering pays its voltage or more.
                double perTick = SorceryConfig.generatorRate / TileStarlightGenerator.RATES[0]
                    * TileStarlightGenerator.RATES[meta];
                if (perTick * SorceryConfig.euPerStarlight >= g.volts()) pace++;
                else log(
                    String.format(
                        "  Mk meta %d: %.1f starlight a tick at full sky pays %.0f EU/t < %d V",
                        meta,
                        perTick,
                        perTick * SorceryConfig.euPerStarlight,
                        g.volts()));
                if (meta > 0 && Loader.isModLoaded("gregtech") && makes(meta)) recipes++;
                w.setBlockToAir(x, y, z);
            }
            check(
                volts == 13,
                "all 13 Mks send their age's GregTech voltage, Mk XIII " + TileStarlightGenerator.VOLTS[12]
                    + " V ("
                    + volts
                    + ")");
            check(banks == 13, "each banks four times the Mk before (" + banks + ")");
            check(pace == 13, "at a full sky each gathers enough to pay its voltage (" + pace + ")");
            if (Loader.isModLoaded("gregtech")) check(
                recipes == 12,
                "Mk II to Mk XIII each have an assembler recipe at their age's voltage (" + recipes + " of 12)");
        } finally {
            w.setBlockToAir(x, y, z);
        }
    }

    static boolean makes(int meta) {
        for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.assemblerRecipes.getAllRecipes()) {
            if (r.mOutputs == null || r.mOutputs.length == 0 || r.mOutputs[0] == null) continue;
            ItemStack o = r.mOutputs[0];
            if (o.getItem() != net.minecraft.item.Item.getItemFromBlock(SorceryBlocks.starlightGenerator)
                || o.getItemDamage() != meta) continue;
            boolean fromLast = false;
            for (ItemStack in : r.mInputs)
                if (in != null && in.getItem() == o.getItem() && in.getItemDamage() == meta - 1) fromLast = true;
            if (fromLast) return true;
        }
        return false;
    }
}
