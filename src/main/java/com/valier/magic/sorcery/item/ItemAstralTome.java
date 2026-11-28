package com.valier.magic.sorcery.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.valier.magic.sorcery.SorceryItems;

/**
 * The Astral Tome: Valier Sorcery's journal. Opening it the first time starts the Discovery chapter; later chapters
 * open as the player does things (the first Luminous Crafting Table craft opens Basic Craft).
 */
public class ItemAstralTome extends Item {

    public ItemAstralTome() {
        setMaxStackSize(1);
        setUnlocalizedName("valiersorcery.astral_tome");
        setTextureName("valiermagic:sorcery/astral_tome");
        setCreativeTab(SorceryItems.TAB);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) com.valier.magic.codex.Codex.unlock(player, "sorcery.discovery");
        else com.valier.magic.codex.client.CodexClient.open(com.valier.magic.sorcery.codex.SorceryResearch.SORCERY);
        // One book for both schools: once Valier Magic has the Confluence Codex, the Tome becomes it when used.
        Item codex = cpw.mods.fml.common.registry.GameRegistry.findItem("valiermagic", "confluence_codex");
        if (codex != null && !player.capabilities.isCreativeMode) return new ItemStack(codex);
        return stack;
    }
}
