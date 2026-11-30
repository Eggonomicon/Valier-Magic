package com.valier.magic.sorcery.item;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import com.valier.magic.sorcery.SorceryItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Crafting parts: Aquamarine, Glass Lens, Starlit Parchment, Starmetal Lens (HV, from the laser engraver). */
public class ItemComponent extends Item {

    public static final int AQUAMARINE = 0, GLASS_LENS = 1, PARCHMENT = 2, STARMETAL_LENS = 3,
        // 1.2, from CropsNH crops: a Starmetal Oreberry (smelts to a Starmetal nugget), an Aquamarine Sliver (nine make
        // an Aquamarine)
        STARMETAL_OREBERRY = 4, AQUAMARINE_SLIVER = 5,
        // 1.2, from GT's distillation of liquid starlight: Stardust (a Lightwell catalyst at a tenth of a crystal)
        STARDUST = 6;
    static final String[] NAMES = { "aquamarine", "glass_lens", "parchment", "starmetal_lens", "starmetal_oreberry",
        "aquamarine_sliver", "stardust" };
    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public ItemComponent() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setUnlocalizedName("valiersorcery.component");
        setCreativeTab(SorceryItems.TAB);
    }

    public static ItemStack make(int kind, int n) {
        return new ItemStack(SorceryItems.component, n, kind);
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        int m = stack.getItemDamage();
        return "item.valiersorcery." + NAMES[m >= 0 && m < NAMES.length ? m : 0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs tab, List<ItemStack> list) {
        for (int i = 0; i < NAMES.length; i++) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        icons = new IIcon[NAMES.length];
        for (int i = 0; i < NAMES.length; i++) icons[i] = reg.registerIcon("valiermagic:sorcery/" + NAMES[i]);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int meta) {
        return icons[meta >= 0 && meta < icons.length ? meta : 0];
    }
}
