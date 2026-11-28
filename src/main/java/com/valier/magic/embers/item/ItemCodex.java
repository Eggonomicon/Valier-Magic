package com.valier.magic.embers.item;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.valier.magic.embers.EmbersModule;

/** Ancient Codex: becomes the Confluence Codex when used (the one book of Valier Magic). */
public class ItemCodex extends ItemSimple {

    public ItemCodex() {
        super("codex");
        setMaxStackSize(1);
    }

    /**
     * The Ancient Codex turns into the Confluence Codex when used (opening the research map), once that item exists.
     */
    @Override
    public ItemStack onItemRightClick(ItemStack stack, World w, EntityPlayer p) {
        net.minecraft.item.Item confluence = cpw.mods.fml.common.registry.GameRegistry
            .findItem("valiermagic", "confluence_codex");
        if (confluence == null) {
            if (w.isRemote) EmbersModule.proxy.openCodex(p);
            return stack;
        }
        if (w.isRemote) com.valier.magic.codex.client.CodexClient.open(null);
        return p.capabilities.isCreativeMode ? stack : new ItemStack(confluence);
    }
}
