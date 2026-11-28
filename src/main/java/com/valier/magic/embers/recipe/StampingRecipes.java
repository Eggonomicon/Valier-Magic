package com.valier.magic.embers.recipe;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;

import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;

/**
 * Stamper recipes: Bar Stamp, {@code stamper.barMb} of molten metal -> one ingot; Plate Stamp, {@code stamper.plateMb}
 * (216, GT's Steam Age 3 ingots to 2 plates) -> one plate; Flat Stamp, an Ember Crystal -> 6 Ember Shards. Outputs are
 * GregTech's own (unified) ingots and plates. Other packages add stamps through {@link #EXTRAS} (forged tools: the part
 * stamps).
 */
public final class StampingRecipes {

    private StampingRecipes() {}

    public static final class Recipe {

        public final ItemStack output;
        public final int fluidAmount;
        public final boolean consumesItem;
        /** A research event ({@code Codex.event}) for the Stamper's owner each time this recipe stamps, or null. */
        public final String event;

        public Recipe(ItemStack output, int fluidAmount, boolean consumesItem) {
            this(output, fluidAmount, consumesItem, null);
        }

        public Recipe(ItemStack output, int fluidAmount, boolean consumesItem, String event) {
            this.output = output;
            this.fluidAmount = fluidAmount;
            this.consumesItem = consumesItem;
            this.event = event;
        }
    }

    /** Stamps another package adds (forged tools: head, binding and handle stamps). */
    public interface Extra {

        boolean isStamp(ItemStack s);

        /** The recipe for one of its stamps, the base's item and molten metal, or null. */
        Recipe find(ItemStack stamp, ItemStack input, FluidStack fluid);
    }

    public static final List<Extra> EXTRAS = new java.util.ArrayList<>();

    public static boolean isStamp(ItemStack s) {
        if (s == null) return false;
        if (s.getItem() == Content.stampBar || s.getItem() == Content.stampPlate || s.getItem() == Content.stampFlat)
            return true;
        for (Extra x : EXTRAS) if (x.isStamp(s)) return true;
        return false;
    }

    public static Recipe find(ItemStack stamp, ItemStack input, FluidStack fluid) {
        if (stamp == null) return null;
        for (Extra x : EXTRAS) if (x.isStamp(stamp)) return x.find(stamp, input, fluid);
        if (stamp.getItem() == Content.stampFlat) {
            if (input != null && input.getItem() == Content.crystalEmber)
                return new Recipe(new ItemStack(Content.shardEmber, 6), 0, true);
            return null;
        }
        if (input != null || fluid == null) return null;
        boolean bar = stamp.getItem() == Content.stampBar;
        if (!bar && stamp.getItem() != Content.stampPlate) return null;
        int need = bar ? EmbersConfig.barMb : EmbersConfig.plateMb;
        if (fluid.amount < need) return null;
        String metal = MeltingRecipes.metalOf(fluid.getFluid());
        if (metal == null) return null;
        ItemStack out = output(bar ? "ingot" : "plate", metal);
        return out == null ? null : new Recipe(out, need, false);
    }

    /** NEI: every stamping, as {stamp, molten metal or null, item input or null, output}. */
    public static List<Object[]> listing() {
        List<Object[]> l = new java.util.ArrayList<>();
        for (String metal : MeltingRecipes.METALS.keySet()) {
            FluidStack f = new FluidStack(MeltingRecipes.METALS.get(metal), 1000);
            for (net.minecraft.item.Item stamp : new net.minecraft.item.Item[] { Content.stampBar,
                Content.stampPlate }) {
                Recipe r = find(new ItemStack(stamp), null, f);
                if (r != null) l.add(
                    new Object[] { new ItemStack(stamp), new FluidStack(f.getFluid(), r.fluidAmount), null, r.output });
            }
        }
        l.add(
            new Object[] { new ItemStack(Content.stampFlat), null, new ItemStack(Content.crystalEmber),
                new ItemStack(Content.shardEmber, 6) });
        return l;
    }

    /** GregTech's item for prefix + metal, or the first ore dictionary entry (for Dawnstone). */
    static ItemStack output(String prefix, String metal) {
        Materials m = Materials.get(metal);
        if (m != null && m != Materials._NULL) {
            ItemStack s = GTOreDictUnificator.get("ingot".equals(prefix) ? OrePrefixes.ingot : OrePrefixes.plate, m, 1);
            if (s != null) return s;
        }
        List<ItemStack> ores = OreDictionary.getOres(prefix + metal);
        if (ores.isEmpty()) return null;
        ItemStack s = ores.get(0)
            .copy();
        s.stackSize = 1;
        return s;
    }
}
