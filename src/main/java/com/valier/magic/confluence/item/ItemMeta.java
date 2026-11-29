package com.valier.magic.confluence.item;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * An item with one name and texture per metadata ({@code null} names are unused metas): unlocalised name
 * {@code item.valiermagic.<base>.<name>}, texture {@code valiermagic:confluence/<texDir><name>}.
 */
public class ItemMeta extends Item {

    protected final String base, texDir;
    protected final String[] names;
    @SideOnly(Side.CLIENT)
    protected IIcon[] icons;

    public ItemMeta(String base, String texDir, String... names) {
        this.base = base;
        this.texDir = texDir;
        this.names = names;
        setHasSubtypes(true);
        setMaxDamage(0);
        setUnlocalizedName("valiermagic." + base);
    }

    public boolean valid(int meta) {
        return meta >= 0 && meta < names.length && names[meta] != null;
    }

    public String name(int meta) {
        return valid(meta) ? names[meta] : names[0];
    }

    public ItemStack stack(int meta, int n) {
        return new ItemStack(this, n, meta);
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return "item.valiermagic." + base + "." + name(s.getItemDamage());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs tab, List<ItemStack> list) {
        for (int i = 0; i < names.length; i++) if (names[i] != null) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        icons = new IIcon[names.length];
        for (int i = 0; i < names.length; i++)
            if (names[i] != null) icons[i] = reg.registerIcon("valiermagic:confluence/" + texDir + names[i]);
        itemIcon = icons[0] != null ? icons[0] : reg.registerIcon("valiermagic:confluence/" + texDir + name(0));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int meta) {
        return valid(meta) && icons[meta] != null ? icons[meta] : itemIcon;
    }
}
