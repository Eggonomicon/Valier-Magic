package com.valier.magic.fae.world;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlockWithMetadata;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

/** The Fairy Hollow as an item (creative and NEI only: breaking one frees its fae): "Sylvan Fairy Hollow". */
public class ItemFaeHollow extends ItemBlockWithMetadata {

    public ItemFaeHollow(Block b) {
        super(b, b);
    }

    @Override
    public String getItemStackDisplayName(ItemStack st) {
        return StatCollector.translateToLocalFormatted(
            "tile.valiermagic.fairy_hollow.of",
            BlockFaeHollow.species(st.getItemDamage())
                .localName());
    }
}
