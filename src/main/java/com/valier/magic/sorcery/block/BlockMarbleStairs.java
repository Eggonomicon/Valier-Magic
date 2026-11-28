package com.valier.magic.sorcery.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockStairs;

import com.valier.magic.sorcery.SorceryItems;

/** Marble brick stairs. */
public class BlockMarbleStairs extends BlockStairs {

    public BlockMarbleStairs(Block marble, int meta) {
        super(marble, meta);
        setBlockName("valiersorcery.marble_stairs");
        setHarvestLevel("pickaxe", 0);
        setLightOpacity(0);
        setCreativeTab(SorceryItems.TAB);
    }
}
