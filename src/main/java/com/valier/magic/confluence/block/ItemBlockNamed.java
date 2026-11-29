package com.valier.magic.confluence.block;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlockWithMetadata;
import net.minecraft.item.ItemStack;

/** A block item with a name per metadata: {@code tile.valiermagic.<name>.<meta>.name}. */
public class ItemBlockNamed extends ItemBlockWithMetadata {

    public ItemBlockNamed(Block b) {
        super(b, b);
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return super.getUnlocalizedName() + "." + s.getItemDamage();
    }
}
