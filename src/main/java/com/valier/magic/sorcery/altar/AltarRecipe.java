package com.valier.magic.sorcery.altar;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/**
 * A Luminous Crafting Table recipe: an exact 3 x 3 pattern (no mirroring, no shifting), the starlight it uses up and
 * how long it takes. Each grid cell is null (empty), an ItemStack (meta {@link OreDictionary#WILDCARD_VALUE} = any) or
 * an ore dictionary name. NBT on inputs is ignored, so Rock Crystals of any quality fit.
 */
public final class AltarRecipe {

    public final String id;
    final Object[] grid;
    final ItemStack output;
    public final int starlight;
    public final int ticks;
    /** 1 = Luminous Crafting Table (and up); 2 = Starlight Crafting Altar only. */
    public int tier = 1;

    public AltarRecipe tier(int t) {
        tier = t;
        return this;
    }

    /** The result takes the Rock Crystal properties (size, purity, cut) of the crystal in the grid. */
    public boolean keepsCrystal;

    /** Marks the recipe as one whose result keeps the grid crystal's properties. */
    public AltarRecipe keepCrystal() {
        keepsCrystal = true;
        return this;
    }

    public AltarRecipe(String id, ItemStack output, int starlight, int ticks, Object... grid) {
        if (grid.length != 9) throw new IllegalArgumentException(id + ": grid needs 9 cells");
        this.id = id;
        this.output = output;
        this.starlight = starlight;
        this.ticks = ticks;
        this.grid = grid;
    }

    public ItemStack output() {
        return output.copy();
    }

    /** The cell's wanted thing, for NEI-like displays and the self-test. */
    public Object cell(int i) {
        return grid[i];
    }

    public boolean matches(ItemStack[] slots) {
        for (int i = 0; i < 9; i++) if (!fits(grid[i], slots[i])) return false;
        return true;
    }

    static boolean fits(Object want, ItemStack have) {
        if (want == null) return have == null;
        if (have == null) return false;
        if (want instanceof ItemStack) return same((ItemStack) want, have);
        List<ItemStack> ores = OreDictionary.getOres((String) want);
        for (ItemStack o : ores) if (same(o, have)) return true;
        return false;
    }

    static boolean same(ItemStack want, ItemStack have) {
        return want.getItem() == have.getItem()
            && (want.getItemDamage() == OreDictionary.WILDCARD_VALUE || want.getItemDamage() == have.getItemDamage());
    }
}
