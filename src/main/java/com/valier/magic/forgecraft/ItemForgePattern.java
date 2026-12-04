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
 * {@code valiermagic:forge_pattern} (damage value = mode): in a Grand Forge's input bus it sets what the forge does:
 * assemble, swap parts, repair, reinforce or fold. It is not used up.
 */
public class ItemForgePattern extends Item {

    public static final int ASSEMBLE = 0, SWAP = 1, REPAIR = 2, REINFORCE = 3, FOLD = 4, MODES = 5;
    public static final String[] NAMES = { "assemble", "swap", "repair", "reinforce", "fold" };
    public static Item item;
    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public ItemForgePattern() {
        setUnlocalizedName("valiermagic.forge_pattern");
        setTextureName("valiermagic:forgecraft/forge_pattern_assemble");
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(1);
    }

    public static ItemStack of(int mode) {
        return new ItemStack(item, 1, mode);
    }

    /** The mode of a pattern stack, or -1. */
    public static int mode(ItemStack s) {
        if (s == null || item == null || s.getItem() != item) return -1;
        int d = s.getItemDamage();
        return d >= 0 && d < MODES ? d : -1;
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return "item.valiermagic.forge_pattern." + NAMES[Math.max(0, Math.min(MODES - 1, s.getItemDamage()))];
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        int m = mode(s);
        if (m >= 0) lines
            .add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("valiermagic.forge.pattern.tip." + NAMES[m]));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item i, CreativeTabs tab, List list) {
        for (int m = 0; m < MODES; m++) list.add(of(m));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        icons = new IIcon[MODES];
        for (int m = 0; m < MODES; m++) icons[m] = r.registerIcon("valiermagic:forgecraft/forge_pattern_" + NAMES[m]);
        itemIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int d) {
        return icons[Math.max(0, Math.min(MODES - 1, d))];
    }
}
