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

    public static final String[] RUNES = { "mending", "haste", "warding", "vigor", "sundering", "lumen", "tracking" };
    public static final int[] COLOURS = { 0x60D070, 0xF0D040, 0x6090F0, 0xE05050, 0xC0C0C0, 0xFFF0A0, 0xB070E0 };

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
        Item rune = switch (stencil.getItemDamage()) {
            case 0 -> Content.runeMending;
            case 1 -> Content.runeHaste;
            case 2 -> Content.runeWarding;
            case 3 -> Content.runeVigor;
            case 4 -> Content.runeSundering;
            case 5 -> Content.runeLumen;
            case 6 -> Content.runeTracking;
            default -> null;
        };
        return rune == null ? null : new ItemStack(rune, 1, tier);
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        int i = Math.max(0, Math.min(RUNES.length - 1, s.getItemDamage()));
        return StatCollector.translateToLocalFormatted(
            "item.valiermagic.rune_stencil.name",
            StatCollector.translateToLocal("item.valiermagic.rune_" + RUNES[i] + ".name"));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < RUNES.length; i++) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        return COLOURS[Math.max(0, Math.min(COLOURS.length - 1, s.getItemDamage()))];
    }
}
