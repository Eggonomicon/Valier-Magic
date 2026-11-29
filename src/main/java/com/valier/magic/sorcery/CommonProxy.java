package com.valier.magic.sorcery;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

import com.valier.magic.sorcery.codex.KnowledgeMessage;
import com.valier.magic.sorcery.net.SkyMessage;
import com.valier.magic.sorcery.net.WandMessage;

import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

/** The server side: everything client-only does nothing here. */
public class CommonProxy {

    public void preInit(FMLPreInitializationEvent event) {}

    public void init(FMLInitializationEvent event) {}

    public void onSky(SkyMessage message) {}

    public void onWand(WandMessage message) {}

    public void onKnowledge(KnowledgeMessage message) {}

    /** Client: the Clearsky zones of the player's dimension (x, z, radius triples). */
    public void onClearsky(int dim, int[] zones) {}

    /** Client-side screens (the Luminous Crafting Table's menu, the Astral Tome); null on the server. */
    public Object clientGui(int id, EntityPlayer player, World world, int x, int y, int z) {
        return null;
    }

    /** Client: show the starlight spread around the player (Resonating Wand in use). */
    public void wandSpread(EntityPlayer player) {}

    /** Render id of the Luminous Crafting Table (client sets it; 0 = normal block on the server). */
    public int tableRenderId() {
        return 0;
    }
}
