package com.valier.magic.embers.block;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.util.IIcon;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** A plain cube; with a top texture it is a column (top and bottom from {@code top}). */
public class BlockSimple extends Block {

    private final String side, top;
    private IIcon topIcon;

    public BlockSimple(Material m, String name, String side, String top) {
        super(m);
        this.side = side;
        this.top = top;
        setBlockName("valiermagic." + name);
        setHardness(1.6f);
        setResistance(10f);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 0);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon("valiermagic:embers/" + side);
        topIcon = top == null ? blockIcon : reg.registerIcon("valiermagic:embers/" + top);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int s, int meta) {
        return s < 2 ? topIcon : blockIcon;
    }
}
