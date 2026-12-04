package com.valier.magic.embers.forged;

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
 * Part stamps for the Stamper (damage value = the part kind it casts, see {@link ToolParts}): shaped from caminite
 * blend ({@code part_stamp_raw}) and fired in a furnace ({@code part_stamp}). In the Stamper over molten metal they
 * cast a part of that metal; in a GregTech assembler they are the mould (not used up) for heads made from plates.
 */
public class ItemPartStamp extends Item {

    public final boolean raw;
    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public ItemPartStamp(boolean raw) {
        this.raw = raw;
        setUnlocalizedName(raw ? "valiermagic.part_stamp_raw" : "valiermagic.part_stamp");
        setTextureName("valiermagic:embers/forged/stamp_head_pickaxe" + (raw ? "_raw" : ""));
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(raw ? 16 : 1);
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        int k = ToolParts.isStamped(s.getItemDamage()) ? s.getItemDamage() : 0;
        return StatCollector.translateToLocalFormatted(
            getUnlocalizedName() + ".name",
            StatCollector.translateToLocal("valiermagic.embers.forged.kind." + ToolParts.KIND_NAMES[k]));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        if (raw) {
            lines.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("valiermagic.embers.forged.stamp.raw"));
            return;
        }
        int k = ToolParts.isStamped(s.getItemDamage()) ? s.getItemDamage() : 0;
        lines.add(
            EnumChatFormatting.GRAY
                + StatCollector.translateToLocalFormatted("valiermagic.embers.forged.stamp.tip", ForgedStamping.mb(k)));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int k : ToolParts.STAMPED) list.add(new ItemStack(item, 1, k));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        icons = new IIcon[ToolParts.ALL_KINDS];
        for (int k : ToolParts.STAMPED) icons[k] = r
            .registerIcon("valiermagic:embers/forged/stamp_" + ToolParts.KIND_NAMES[k] + (raw ? "_raw" : ""));
        itemIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int damage) {
        return icons[ToolParts.isStamped(damage) ? damage : 0];
    }
}
