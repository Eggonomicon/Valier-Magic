package com.valier.magic.embers.hybrid;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.Content;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Rune Stencil: tells the Rune Scribe which rune to cut (kept, not used up). Damage value = rune: 0 Mending, 1 Haste, 2
 * Warding (LV stencils), 3 Vigor, 4 Sundering (MV stencils, with aluminium). Drawn as paper in the rune's colour.
 */
public class ItemRuneStencil extends Item {

    /**
     * The stencils, by damage value: a rune name, its colour and its rune item. Later ages add theirs with
     * {@link #add}.
     */
    private static final java.util.List<String> NAMES = new java.util.ArrayList<>();
    private static final java.util.List<Integer> COLOURS = new java.util.ArrayList<>();
    private static final java.util.List<java.util.function.Supplier<Item>> ITEMS = new java.util.ArrayList<>();

    static {
        add("mending", 0x60D070, () -> Content.runeMending);
        add("haste", 0xF0D040, () -> Content.runeHaste);
        add("warding", 0x6090F0, () -> Content.runeWarding);
        add("vigor", 0xE05050, () -> Content.runeVigor);
        add("sundering", 0xC0C0C0, () -> Content.runeSundering);
        add("lumen", 0xFFF0A0, () -> Content.runeLumen);
        add("tracking", 0xB070E0, () -> Content.runeTracking);
    }

    /** Adds a stencil for a rune (lang item.valiermagic.rune_<name>.name); returns its damage value. */
    public static int add(String name, int colour, java.util.function.Supplier<Item> rune) {
        NAMES.add(name);
        COLOURS.add(colour);
        ITEMS.add(rune);
        return NAMES.size() - 1;
    }

    public static int count() {
        return NAMES.size();
    }

    public static String name(int i) {
        return NAMES.get(Math.max(0, Math.min(NAMES.size() - 1, i)));
    }

    public static int colour(int i) {
        return COLOURS.get(Math.max(0, Math.min(COLOURS.size() - 1, i)));
    }

    public ItemRuneStencil() {
        setUnlocalizedName("valiermagic.rune_stencil");
        setTextureName("minecraft:paper");
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(1);
    }

    /** The rune this stencil cuts at {@code tier}, or null. */
    public static ItemStack runeOf(ItemStack stencil, int tier) {
        if (stencil == null || tier < 0) return null;
        int d = stencil.getItemDamage();
        Item rune = d >= 0 && d < ITEMS.size() ? ITEMS.get(d)
            .get() : null;
        return rune == null ? null : new ItemStack(rune, 1, tier);
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        return StatCollector.translateToLocalFormatted(
            "item.valiermagic.rune_stencil.name",
            StatCollector.translateToLocal("item.valiermagic.rune_" + name(s.getItemDamage()) + ".name"));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < count(); i++) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        return colour(s.getItemDamage());
    }
}
