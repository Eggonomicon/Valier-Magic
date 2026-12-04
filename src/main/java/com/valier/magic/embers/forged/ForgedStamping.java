package com.valier.magic.embers.forged;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;

import com.valier.magic.embers.recipe.MeltingRecipes;
import com.valier.magic.embers.recipe.StampingRecipes;

/**
 * The part stamps in the Stamper (Steam): a fired part stamp over the Melter's molten metal casts a part of that metal,
 * for every metal the Melter melts that has GregTech tool stats (copper, bronze, iron, Dawnstone, ...). A head takes 2
 * ingots (288 mB), a binding half an ingot, a handle one ingot. Each cast fires {@code embers.tool.part.<kind>} for
 * the Stamper's owner.
 */
final class ForgedStamping implements StampingRecipes.Extra {

    /** The Melter's metals, in its order (the part metals among them are those with tool stats). */
    static final String[] METALS = { "Copper", "Tin", "Lead", "Silver", "Nickel", "Iron", "Gold", "Bronze", "Electrum",
        "Dawnstone" };

    static int mb(int kind) {
        if (kind >= ToolParts.PLATING_HELMET && kind <= ToolParts.SHIELD_PLATE)
            return 144 * ToolParts.PLATING_INGOTS[kind - ToolParts.PLATING_HELMET];
        return ToolParts.isHead(kind) ? ForgedConfig.headMb
            : kind == ToolParts.BINDING ? ForgedConfig.bindingMb : ForgedConfig.handleMb;
    }

    @Override
    public boolean isStamp(ItemStack s) {
        return s != null && s.getItem() == ForgedTier.partStamp;
    }

    @Override
    public StampingRecipes.Recipe find(ItemStack stamp, ItemStack input, FluidStack fluid) {
        if (!isStamp(stamp) || input != null || fluid == null) return null;
        int kind = stamp.getItemDamage();
        if (!ToolParts.isCast(kind)) return null;
        int need = mb(kind);
        if (fluid.amount < need) return null;
        String metal = MeltingRecipes.metalOf(fluid.getFluid());
        if (metal == null || !ForgedMaterials.known(metal)) return null;
        return new StampingRecipes.Recipe(
            ToolParts.make(kind, metal),
            need,
            false,
            "embers.tool.part." + ToolParts.kindName(kind));
    }

    /** NEI: every part cast, as {stamp, molten metal, part}. */
    static List<Object[]> listing() {
        List<Object[]> l = new ArrayList<>();
        for (int k : ToolParts.CAST) for (String metal : METALS) {
            Fluid f = MeltingRecipes.fluidOf(metal);
            if (f == null || !ForgedMaterials.known(metal)) continue;
            l.add(
                new Object[] { new ItemStack(ForgedTier.partStamp, 1, k), new FluidStack(f, mb(k)),
                    ToolParts.make(k, metal) });
        }
        return l;
    }
}
