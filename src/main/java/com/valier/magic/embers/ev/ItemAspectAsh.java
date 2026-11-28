package com.valier.magic.embers.ev;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Aspect Ash (EV alchemy): ash bound to one of five aspects, by damage value: 0 iron, 1 copper, 2 lead, 3 silver, 4
 * Dawnstone. Set on Alchemy Pedestals around an Exchange Tablet; made from ash and that metal's dust.
 */
public class ItemAspectAsh extends Item {

    public static final String[] ASPECTS = { "iron", "copper", "lead", "silver", "dawnstone" };
    public static final int IRON = 0, COPPER = 1, LEAD = 2, SILVER = 3, DAWNSTONE = 4;
    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public ItemAspectAsh() {
        setUnlocalizedName("valiermagic.aspect_ash");
        setTextureName("valiermagic:embers/aspectus_iron");
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    public static int aspect(ItemStack s) {
        return Math.max(0, Math.min(ASPECTS.length - 1, s.getItemDamage()));
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return "item.valiermagic.aspect_ash." + ASPECTS[aspect(s)];
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < ASPECTS.length; i++) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        icons = new IIcon[ASPECTS.length];
        for (int i = 0; i < ASPECTS.length; i++)
            icons[i] = reg.registerIcon("valiermagic:embers/aspectus_" + ASPECTS[i]);
        itemIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int meta) {
        return icons[Math.max(0, Math.min(icons.length - 1, meta))];
    }
}
