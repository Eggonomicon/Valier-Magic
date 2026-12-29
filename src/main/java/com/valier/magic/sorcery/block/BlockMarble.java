package com.valier.magic.sorcery.block;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;

import com.valier.magic.sorcery.SorceryItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Cut marble in its shapes. Valier Sorcery has no raw marble of its own: GregTech's Marble is the stone they are cut
 * from. Sooty marble (marble with coal worked in) has a raw form too.
 */
public class BlockMarble extends Block {

    @Override
    public int getRenderType() {
        return com.valier.magic.confluence.ArtHooks.renderType();
    }

    public static final String[] MARBLE = { "bricks", "pillar", "arch", "chiseled", "engraved", "runed" };
    public static final String[] SOOTY = { "raw", "bricks", "pillar", "arch", "chiseled", "engraved", "runed" };

    public final String prefix;
    public final String[] variants;
    @SideOnly(Side.CLIENT)
    private IIcon[] side, top;

    public BlockMarble(String prefix, String[] variants) {
        super(Material.rock);
        this.prefix = prefix;
        this.variants = variants;
        setHardness(1.5F);
        setResistance(10F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 0);
        setBlockName("valiersorcery." + prefix);
        setCreativeTab(SorceryItems.TAB);
    }

    public int meta(String variant) {
        for (int i = 0; i < variants.length; i++) if (variants[i].equals(variant)) return i;
        throw new IllegalArgumentException(variant);
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void getSubBlocks(Item item, CreativeTabs tab, List<ItemStack> list) {
        for (int i = 0; i < variants.length; i++) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        side = new IIcon[variants.length];
        top = new IIcon[variants.length];
        for (int i = 0; i < variants.length; i++) {
            side[i] = reg.registerIcon("valiermagic:sorcery/" + prefix + "_" + variants[i]);
            // Pillars show their capital on top and bottom; the rest look the same on every side.
            top[i] = "pillar".equals(variants[i]) ? reg.registerIcon("valiermagic:sorcery/" + prefix + "_pillar_top")
                : side[i];
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int face, int meta) {
        if (meta < 0 || meta >= variants.length) meta = 0;
        return face < 2 ? top[meta] : side[meta];
    }
}
