package com.valier.magic.embers.recipe;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.EmbersConfig;

import gregtech.api.enums.Materials;

/**
 * What the Melter melts, by ore dictionary name, into GregTech's molten fluids: ore 288 mB (2 ingots, the Steam
 * Macerator's yield; config {@code melter.oreMb}), ingot, dust, plate and crushed ore 144, nugget 16, block 1296. Only
 * metals GT smelts without a blast furnace (copper, tin, lead, silver, nickel, iron, gold) plus the alloys bronze,
 * electrum and Dawnstone (when its fluid exists). Aluminium is refused: in GTNH it needs the Electric Blast Furnace.
 */
public final class MeltingRecipes {

    private MeltingRecipes() {}

    /** Material name (ore dictionary spelling) -> molten fluid. Filled in postInit. */
    static final Map<String, Fluid> METALS = new LinkedHashMap<>();
    static final String[] ORE_METALS = { "Copper", "Tin", "Lead", "Silver", "Nickel", "Iron", "Gold" };
    static final String[] ALLOYS = { "Bronze", "Electrum" };
    private static final Map<Long, FluidStack> CACHE = new HashMap<>();

    public static void init() {
        METALS.clear();
        CACHE.clear();
        for (String n : ORE_METALS) add(n);
        for (String n : ALLOYS) add(n);
        // Dawnstone: the core's GT material (a BartWorks Werkstoff, its fluid made in BartWorks' postInit)
        FluidStack dawnstone = com.valier.magic.material.MagicMaterials
            .molten(com.valier.magic.material.MagicMaterial.DAWNSTONE, 1);
        Fluid dawn = dawnstone != null ? dawnstone.getFluid() : FluidRegistry.getFluid("molten.dawnstone");
        if (dawn != null) METALS.put("Dawnstone", dawn);
    }

    private static void add(String name) {
        Materials m = Materials.get(name);
        if (m == null || m == Materials._NULL) return;
        FluidStack f = m.getMolten(1);
        if (f != null && f.getFluid() != null) METALS.put(name, f.getFluid());
    }

    /** The material name of a molten fluid (for the Stamper), or null. */
    public static String metalOf(Fluid f) {
        for (Map.Entry<String, Fluid> e : METALS.entrySet()) if (e.getValue() == f) return e.getKey();
        return null;
    }

    public static Fluid fluidOf(String metal) {
        return METALS.get(metal);
    }

    /** Molten metal for one of this item, or null if the Melter doesn't take it. */
    public static FluidStack get(ItemStack s) {
        if (s == null || s.getItem() == null) return null;
        long key = (long) Item.getIdFromItem(s.getItem()) << 32 | s.getItemDamage() & 0xffffffffL;
        if (CACHE.containsKey(key)) {
            FluidStack f = CACHE.get(key);
            return f == null ? null : f.copy();
        }
        FluidStack f = compute(s);
        CACHE.put(key, f);
        return f == null ? null : f.copy();
    }

    private static FluidStack compute(ItemStack s) {
        int[] ids;
        try {
            ids = OreDictionary.getOreIDs(s);
        } catch (RuntimeException e) {
            return null;
        }
        for (int id : ids) {
            String n = OreDictionary.getOreName(id);
            FluidStack f = byName(n);
            if (f != null) return f;
        }
        return null;
    }

    static FluidStack byName(String n) {
        String[][] prefixes = { { "ore", "ore" }, { "ingot", "144" }, { "dust", "144" }, { "plate", "144" },
            { "crushed", "144" }, { "nugget", "16" }, { "block", "1296" } };
        for (String[] p : prefixes) {
            if (!n.startsWith(p[0]) || n.length() <= p[0].length()) continue;
            String metal = n.substring(p[0].length());
            Fluid fl = METALS.get(metal);
            if (fl == null) continue;
            int amount;
            if ("ore".equals(p[1])) {
                if (!isOreMetal(metal)) return null;
                amount = EmbersConfig.oreMb;
            } else amount = Integer.parseInt(p[1]);
            return amount > 0 ? new FluidStack(fl, amount) : null;
        }
        return null;
    }

    /** NEI: every melt, as {ore dictionary name, molten metal for one}. */
    public static java.util.List<Object[]> listing() {
        java.util.List<Object[]> l = new java.util.ArrayList<>();
        String[] prefixes = { "ore", "ingot", "dust", "plate", "crushed", "nugget", "block" };
        for (String metal : METALS.keySet()) for (String p : prefixes) {
            String name = p + metal;
            FluidStack f = byName(name);
            if (f != null && !OreDictionary.getOres(name)
                .isEmpty()) l.add(new Object[] { name, f });
        }
        return l;
    }

    private static boolean isOreMetal(String metal) {
        for (String m : ORE_METALS) if (m.equals(metal)) return true;
        return false;
    }
}
