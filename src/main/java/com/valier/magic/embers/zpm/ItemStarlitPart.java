package com.valier.magic.embers.zpm;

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
 * Starlit circuit parts (ZPM; by damage value 0 Starlit Capacitor, 1 Starlit Lattice, 2 Starlit Resonator): forged in
 * the Astral Forge from ZPM circuits, Nova alloy and liquid starlight. Used only in Valier Magic's own machine recipes
 * of ZPM and later, beside the GregTech circuits those need, never in place of one. Drawn in a cold starlit tint.
 */
public class ItemStarlitPart extends Item {

    public static final String[] KINDS = { "capacitor", "lattice", "resonator" };
    public static final int CAPACITOR = 0, LATTICE = 1, RESONATOR = 2;
    /** Upstream Embers item textures each kind is drawn from, tinted. */
    private static final String[] TEXTURES = { "spark_plug", "crystal_lenses", "glimmer_shard" };
    private static final int[] TINT = { 0xB8D4FF, 0xD0E4FF, 0xA8C8FF };
    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public ItemStarlitPart() {
        setUnlocalizedName("valiermagic.starlit_part");
        setTextureName("valiermagic:embers/" + TEXTURES[0]);
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    static int kind(ItemStack s) {
        return Math.max(0, Math.min(KINDS.length - 1, s.getItemDamage()));
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return "item.valiermagic.starlit_" + KINDS[kind(s)];
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        lines.add(EnumChatFormatting.AQUA + StatCollector.translateToLocal("valiermagic.embers.zpm.starlit.tip"));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < KINDS.length; i++) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        icons = new IIcon[KINDS.length];
        for (int i = 0; i < KINDS.length; i++) icons[i] = reg.registerIcon("valiermagic:embers/" + TEXTURES[i]);
        itemIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int meta) {
        return icons[Math.max(0, Math.min(icons.length - 1, meta))];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        return TINT[kind(s)];
    }
}
