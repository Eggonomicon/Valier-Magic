package com.valier.magic.embers.block;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.item.Item;
import net.minecraft.world.World;

/**
 * A two-block machine (activator, melter, mixer): metadata 0 is the bottom, 1 the top. {@link ItemBlockTwoPart} places
 * both; breaking either removes the other and drops one item.
 */
public abstract class BlockTwoPart extends BlockModelBase {

    private final String bottom, top;

    protected BlockTwoPart(Material m, String name, String bottom, String top, String particle) {
        super(m, name, bottom, particle);
        this.bottom = bottom;
        this.top = top;
    }

    @Override
    public String model(int meta) {
        return meta == 1 ? top : bottom;
    }

    @Override
    public String[] models() {
        return new String[] { bottom, top };
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block block, int meta) {
        super.breakBlock(w, x, y, z, block, meta);
        int oy = meta == 1 ? y - 1 : y + 1;
        if (w.getBlock(x, oy, z) == this && w.getBlockMetadata(x, oy, z) != meta) w.setBlockToAir(x, oy, z);
    }

    @Override
    public Item getItemDropped(int meta, Random r, int fortune) {
        return Item.getItemFromBlock(this);
    }

    @Override
    public int damageDropped(int meta) {
        return 0;
    }

    @Override
    public int quantityDropped(int meta, int fortune, Random random) {
        return meta == 0 ? 1 : 0;
    }
}
