package com.valier.magic.forgecraft;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * {@code valiermagic:armour_cut} (damage value = the cut: 0 Knight, 1 Robed, 2 Mage), 1.7.1: beside a forged armour
 * piece on
 * the
 * Dawnstone Anvil, a strike gives the piece that cut. It is not used up. Legacy looks keep their behaviour.
 * Regalia powers also require a valid unbroken piece of the appropriate tier.
 */
public class ItemArmourCut extends Item {

    public static Item item;
    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public ItemArmourCut() {
        setUnlocalizedName("valiermagic.armour_cut");
        setTextureName("valiermagic:forgecraft/armour_cut_knight");
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(1);
    }

    public static ItemStack of(int cut) {
        return new ItemStack(item, 1, cut);
    }

    /** The cut a stack sets, or -1. */
    public static int cut(ItemStack s) {
        if (s == null || item == null || s.getItem() != item) return -1;
        int d = s.getItemDamage();
        return d >= 0 && d < ForgedGear.CUTS ? d : -1;
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return "item.valiermagic.armour_cut."
            + ForgedGear.CUT_NAMES[Math.max(0, Math.min(ForgedGear.CUTS - 1, s.getItemDamage()))];
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        int c = cut(s);
        if (c >= Regalia.FIRST) {
            lines.add(EnumChatFormatting.GOLD + ForgeAges.NAMES[c - Regalia.FIRST]);
            for (int line = 0; line < 5; line++) {
                lines.add((line == 0 ? EnumChatFormatting.AQUA : EnumChatFormatting.GRAY)
                    + StatCollector.translateToLocal("valiermagic.regalia.card." + (c - Regalia.FIRST) + "." + line));
            }
            lines.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("valiermagic.forge.regalia.tip"));
            lines.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("valiermagic.forge.regalia.reset"));
        } else {
            lines.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("valiermagic.forge.cut.tip"));
            if (c == ForgedGear.CUT_KNIGHT)
                lines.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("valiermagic.forge.regalia.reset"));
        }
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item i, CreativeTabs tab, List list) {
        for (int c = 0; c < ForgedGear.CUTS; c++) list.add(of(c));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        icons = new IIcon[ForgedGear.CUTS];
        for (int c = 0; c < ForgedGear.CUTS; c++)
            icons[c] = r.registerIcon("valiermagic:forgecraft/armour_cut_" + ForgedGear.CUT_NAMES[c]);
        itemIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int d) {
        return icons[Math.max(0, Math.min(ForgedGear.CUTS - 1, d))];
    }
}
