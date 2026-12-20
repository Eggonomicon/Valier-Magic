package com.valier.magic.fae;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.fae.api.FaeApi;
import com.valier.magic.fae.genetics.FaeSpecies;

import gregtech.api.enums.GTValues;
import gregtech.api.recipe.RecipeMaps;

/**
 * GregTech's centrifuge takes each species' Fairy Dust apart into its separation table's rows (the 2.x Ley Engine's
 * Seal of Separation, in 1.8 with GregTech's own machine): one dust in, the table's items out, each at its chance, 5
 * EU/t. Rows whose ore name holds no item in this pack are left out; the Verdant Sap and Vitae fluids (Verdance's) are
 * dropped, as is any fluid the pack lacks. Called once from postInit, when GregTech is loaded.
 */
public final class FaeGregTech {

    private FaeGregTech() {}

    /** Dust-to-parts recipes added (for the self-tests). */
    public static int added;

    public static void register() {
        added = 0;
        for (Map.Entry<String, List<String>> e : FaeApi.separationTable()
            .entrySet()) {
            FaeSpecies s = FaeSpecies.byKey(e.getKey());
            if (s == null) continue;
            List<ItemStack> items = new ArrayList<>();
            List<Integer> chances = new ArrayList<>();
            List<FluidStack> fluids = new ArrayList<>();
            for (String row : e.getValue()) {
                String[] p = row.split(" ");
                if (p.length < 3) continue;
                int n = Math.max(1, Integer.parseInt(p[1]));
                int chance = (int) Math.round(Double.parseDouble(p[2].replace("%", "")) * 100);
                if (p[0].startsWith("fluid:")) {
                    net.minecraftforge.fluids.Fluid f = FluidRegistry.getFluid(p[0].substring(6));
                    if (f != null && !f.getName()
                        .equals("verdant_sap")
                        && !f.getName()
                            .equals("vitae")
                        && chance >= 10000) fluids.add(new FluidStack(f, n));
                    continue;
                }
                List<ItemStack> ores = OreDictionary.getOres(p[0]);
                if (ores.isEmpty()) continue;
                ItemStack out = ores.get(0)
                    .copy();
                if (out.getItemDamage() == OreDictionary.WILDCARD_VALUE) out.setItemDamage(0);
                out.stackSize = Math.min(n, out.getMaxStackSize());
                if (items.size() >= 6) continue; // the centrifuge has six item outputs
                items.add(out);
                chances.add(Math.min(10000, chance));
            }
            if (items.isEmpty() && fluids.isEmpty()) continue;
            int[] ch = new int[chances.size()];
            for (int i = 0; i < ch.length; i++) ch[i] = chances.get(i);
            var b = GTValues.RA.stdBuilder()
                .itemInputs(FaeContent.dust(s, 1));
            if (!items.isEmpty()) b = b.itemOutputs(items.toArray(new ItemStack[0]))
                .outputChances(ch);
            if (!fluids.isEmpty()) b = b.fluidOutputs(fluids.toArray(new FluidStack[0]));
            b.duration(5 * 20)
                .eut(5)
                .addTo(RecipeMaps.centrifugeRecipes);
            added++;
        }
        FaeModule.LOG.info("Fairy Dust centrifuge recipes: {}", added);
    }
}
