package com.valier.magic.confluence;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.ValierMagic;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * {@code confluence.crossMod}: the deep path ties each age from EV up to another magic mod's material, as GTNH ties
 * Blood Magic to Thaumcraft; the light path replaces every tie with a Valier route. A deep tie whose item is missing
 * (the mod left the pack) falls back to its light route by itself and logs it once, so a pack change never strands a
 * recipe. Changing the key changes recipes only.
 */
public final class CrossMod {

    private CrossMod() {}

    private static final Set<String> WARNED = new HashSet<>();
    /** The deep ties that fell back to light at load (self-tests and the log). */
    public static final List<String> FELL_BACK = new ArrayList<>();

    /** The deep tie's ingredient (an ore name with items, or "modid:name[:meta]"), or null to use the light route. */
    public static Object tie(String id) {
        if (!ConfluenceConfig.deep()) return null;
        Object o = resolve(id);
        if (o == null && WARNED.add(id)) {
            FELL_BACK.add(id);
            ValierMagic.LOG.warn("Confluence: deep tie {} is not in the pack; that recipe uses its light route", id);
        }
        return o;
    }

    /** True when the deep path is on and every given tie resolves. */
    public static boolean deep(String... ids) {
        if (!ConfluenceConfig.deep()) return false;
        for (String id : ids) if (tie(id) == null) return false;
        return true;
    }

    /** An ore name with items, an ItemStack for "modid:name[:meta]", or null. */
    public static Object resolve(String id) {
        if (id.indexOf(':') < 0) return OreDictionary.getOres(id)
            .isEmpty() ? null : id;
        String[] p = id.split(":");
        Item i = GameRegistry.findItem(p[0], p[1]);
        if (i == null) return null;
        return new ItemStack(i, 1, p.length > 2 ? Integer.parseInt(p[2]) : 0);
    }
}
