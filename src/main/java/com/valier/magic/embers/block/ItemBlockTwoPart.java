package com.valier.magic.embers.block;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

/** Places a two-block machine: the bottom where clicked and the top above it (both must be free). */
public class ItemBlockTwoPart extends ItemBlock {

    public ItemBlockTwoPart(Block block) {
        super(block);
    }

    @Override
    public boolean placeBlockAt(ItemStack stack, EntityPlayer player, World w, int x, int y, int z, int side, float hx,
        float hy, float hz, int meta) {
        if (y >= 255 || !w.getBlock(x, y + 1, z)
            .isReplaceable(w, x, y + 1, z)) return false;
        if (!super.placeBlockAt(stack, player, w, x, y, z, side, hx, hy, hz, 0)) return false;
        w.setBlock(x, y + 1, z, field_150939_a, 1, 3);
        return true;
    }

    @Override
    public int getMetadata(int damage) {
        return 0;
    }
}
