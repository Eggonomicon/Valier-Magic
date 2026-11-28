package com.valier.magic.embers.confluence;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.embers.Content;

/**
 * The Confluence Codex: the one book of Valier Magic. It opens the research map (on the last tab read). The Ancient
 * Codex and the Astral Tome turn into it when used, and their recipes make it.
 */
public class ItemConfluenceCodex extends Item {

    public ItemConfluenceCodex() {
        setUnlocalizedName("valiermagic.confluence_codex");
        setTextureName("valiermagic:confluence_codex");
        setMaxStackSize(1);
        setCreativeTab(Content.TAB);
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World w, EntityPlayer p) {
        if (w.isRemote) com.valier.magic.codex.client.CodexClient.open(null);
        return stack;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        lines.add(StatCollector.translateToLocal("item.valiermagic.confluence_codex.tip"));
    }
}
