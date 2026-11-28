package com.valier.sorcery.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.valier.sorcery.SorceryGui;
import com.valier.sorcery.SorceryItems;
import com.valier.sorcery.ValierSorcery;
import com.valier.sorcery.codex.Knowledge;

/**
 * The Astral Tome: Valier Sorcery's journal. Opening it the first time starts the Discovery chapter; later chapters
 * open as the player does things (the first Luminous Crafting Table craft opens Basic Craft).
 */
public class ItemAstralTome extends Item {

    public ItemAstralTome() {
        setMaxStackSize(1);
        setUnlocalizedName("valiersorcery.astral_tome");
        setTextureName("valiersorcery:astral_tome");
        setCreativeTab(SorceryItems.TAB);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) Knowledge.grant(player, Knowledge.Tier.DISCOVERY);
        else player.openGui(ValierSorcery.instance, SorceryGui.TOME, world, 0, 0, 0);
        return stack;
    }
}
