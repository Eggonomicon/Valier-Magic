package com.valier.magic.embers.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.valier.magic.embers.EmbersModule;

/** Ancient Codex: opens the Embers book (client screen). */
public class ItemCodex extends ItemSimple {

    public ItemCodex() {
        super("codex");
        setMaxStackSize(1);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World w, EntityPlayer p) {
        if (w.isRemote) EmbersModule.proxy.openCodex(p);
        return stack;
    }
}
