package com.valier.magic.confluence.client.art;

import com.valier.magic.client.art.ArtModel;
import com.valier.magic.confluence.ArtHooks;
import com.valier.magic.confluence.alchemy.AlchemyTiles;
import com.valier.magic.confluence.athanor.TileAthanor;
import com.valier.magic.confluence.automata.AutomatonBlocks;
import com.valier.magic.confluence.automata.TileAutomatonDock;
import com.valier.magic.confluence.engine.TileConfluenceEngine;
import com.valier.magic.forgecraft.TileGrandForge;
import com.valier.magic.sorcery.athanor.TileLensHatch;
import com.valier.magic.sorcery.athanor.TileStarRetort;
import com.valier.magic.sorcery.realm.EngineStar;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.client.registry.RenderingRegistry;

/** Sets the art of the Starlight and Confluence blocks up (client proxies' preInit; only the first call counts). */
public final class StationArtClient {

    private StationArtClient() {}

    public static synchronized void init() {
        if (ArtHooks.renderId >= 0) return;
        ArtModel.load();
        ArtHooks.renderId = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(new StationArtRenderer(ArtHooks.renderId));
        ArtHooks.formed = Formed::refresh;
        ArtHooks.gone = Formed::drop;
        StationArtTESR tesr = new StationArtTESR();
        for (Class<? extends net.minecraft.tileentity.TileEntity> c : java.util.Arrays.asList(
            TileStarRetort.class,
            TileLensHatch.class,
            EngineStar.TileRegulator.class,
            AlchemyTiles.Vessel.class,
            AlchemyTiles.Censer.class,
            AutomatonBlocks.TileBench.class,
            TileAutomatonDock.class,
            TileAthanor.class,
            TileGrandForge.class,
            TileConfluenceEngine.class)) ClientRegistry.bindTileEntitySpecialRenderer(c, tesr);
        if (Boolean.getBoolean("valiermagic.devclient")) try { // not in a release jar
            Class.forName("com.valier.magic.confluence.client.art.StationArtDevShots")
                .getMethod("add")
                .invoke(null);
        } catch (ReflectiveOperationException e) {
            cpw.mods.fml.common.FMLLog.warning("no station art shots: %s", e);
        }
    }
}
