package com.valier.magic.bauble;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.Loader;

/**
 * Valier Magic's baubles (1.3, shared by both schools): where a bauble counts as worn. With Baubles (Expanded, in
 * GTNH) a bauble counts only in a bauble slot; without it, anywhere in the main inventory. Bauble items implement
 * {@code baubles.api.expanded.IBaubleExpanded} through {@code @Optional.Interface(modid = "Baubles")}, so they load
 * without Baubles too.
 */
public final class Trinkets {

    private Trinkets() {}

    public static final String BAUBLES = "Baubles";
    private static Boolean loaded;

    /** Whether Baubles is in the pack. */
    public static boolean baubles() {
        if (loaded == null) loaded = Loader.isModLoaded(BAUBLES);
        return loaded;
    }

    /** The first worn stack of {@code item} (see the class rule), or null. */
    public static ItemStack worn(EntityPlayer p, Item item) {
        for (ItemStack s : slots(p)) if (s != null && s.getItem() == item) return s;
        return null;
    }

    /** Every worn stack whose item is of {@code type}. */
    public static <T> List<ItemStack> worn(EntityPlayer p, Class<T> type) {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack s : slots(p)) if (s != null && type.isInstance(s.getItem())) out.add(s);
        return out;
    }

    /** The stacks that count as worn: the bauble slots with Baubles, else the main inventory. */
    public static List<ItemStack> slots(EntityPlayer p) {
        List<ItemStack> out = new ArrayList<>();
        if (p == null) return out;
        if (baubles()) {
            IInventory inv = BaublesBridge.inventory(p);
            if (inv != null) for (int i = 0; i < inv.getSizeInventory(); i++) out.add(inv.getStackInSlot(i));
            return out;
        }
        for (ItemStack s : p.inventory.mainInventory) out.add(s);
        return out;
    }

    /** Touches Baubles' API only when it is loaded. */
    static final class BaublesBridge {

        static IInventory inventory(EntityPlayer p) {
            try {
                return baubles.api.BaublesApi.getBaubles(p);
            } catch (RuntimeException | LinkageError e) {
                return null;
            }
        }
    }
}
