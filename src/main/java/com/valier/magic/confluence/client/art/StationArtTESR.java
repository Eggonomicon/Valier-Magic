package com.valier.magic.confluence.client.art;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.client.art.ArtModel;
import com.valier.magic.confluence.alchemy.AlchemyContent;
import com.valier.magic.confluence.alchemy.AlchemyTiles;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.athanor.TileAthanor;
import com.valier.magic.confluence.automata.AutomataContent;
import com.valier.magic.confluence.automata.AutomatonBlocks;
import com.valier.magic.confluence.automata.TileAutomatonDock;
import com.valier.magic.confluence.automata.TileSpiritLantern;
import com.valier.magic.confluence.engine.Engine;
import com.valier.magic.confluence.engine.TileConfluenceEngine;
import com.valier.magic.confluence.tile.TileConfluenceStone;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.forgecraft.ForgeContent;
import com.valier.magic.forgecraft.TileGrandForge;
import com.valier.magic.sorcery.altar.TileCelestialAltar;
import com.valier.magic.sorcery.altar.TileLuminousTable;
import com.valier.magic.sorcery.athanor.SorceryAthanor;
import com.valier.magic.sorcery.athanor.TileLensHatch;
import com.valier.magic.sorcery.athanor.TileStarRetort;
import com.valier.magic.sorcery.machine.StarModel;
import com.valier.magic.sorcery.machine.TileAstralGateway;
import com.valier.magic.sorcery.machine.TileAttunementAltar;
import com.valier.magic.sorcery.machine.TileCelestialEngine;
import com.valier.magic.sorcery.machine.TileCrystalPool;
import com.valier.magic.sorcery.machine.TileLightwell;
import com.valier.magic.sorcery.machine.TileObservatory;
import com.valier.magic.sorcery.machine.TileRitualPedestal;
import com.valier.magic.sorcery.machine.TileSkyField;
import com.valier.magic.sorcery.machine.TileStarlightGenerator;
import com.valier.magic.sorcery.machine.TileStarlightNode;
import com.valier.magic.sorcery.realm.EngineStar;

/**
 * The moving, working and boosted parts of a machine's art, and a finished multiblock's whole model. What works is
 * read from what the client already has; nothing is invented. Other tile renderers call {@link #live} too.
 */
public class StationArtTESR extends TileEntitySpecialRenderer {

    /** Blocks with a tile whose renderer calls {@link #live}: the rest draw their moving parts in the chunk. */
    /** Dev-client shots only: every machine shows this state (1 working, 2 boosted); -1: its own. */
    static int forced = -1;

    static boolean drawsLive(Block b, int meta) {
        return b instanceof StarModel.Block && b.hasTileEntity(meta)
            && !(b instanceof com.valier.magic.sorcery.machine.BlockStarlightLens) || b == SorceryAthanor.retort
                || b == SorceryAthanor.lensHatch
                || b == EngineStar.regulator
                || b == AlchemyContent.vessel
                || b == AlchemyContent.censer
                || b == AutomatonBlocks.bench
                || b == AutomatonBlocks.dock
                || b == AutomataContent.lantern
                || b == AthanorContent.controller
                || b == ForgeContent.forgeController
                || b == ConfluenceContent.stone
                || b == Engine.controller;
    }

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
        live(te, x, y, z, partial);
    }

    public static void live(TileEntity te, double x, double y, double z, float partial) {
        if (te.getWorldObj() == null) return;
        String formed = Formed.formed(te) ? Formed.model(te) : null;
        String id = formed != null ? formed : StationArt.id(te.getBlockType(), te.getBlockMetadata());
        ArtModel m = id == null ? null : ArtModel.of(id);
        if (m == null) return;
        int meta = te.getBlockMetadata();
        ArtModel.Pose pose = meta >= 2 && meta <= 5 && (te instanceof TileAthanor || te instanceof TileGrandForge)
            ? ArtModel.facing(meta)
            : ArtModel.pose(0, 0);
        int state = state(te);
        boolean on = (state & 1) != 0, boost = (state & 2) != 0;
        m.live(
            te.getWorldObj(),
            te.xCoord,
            te.yCoord,
            te.zCoord,
            x,
            y,
            z,
            partial,
            pose,
            formed != null,
            on,
            on && boost ? 1 : 0);
    }

    private static int star(int s, int bits) {
        return ((s & bits) != 0 ? 1 : 0) | ((s & StarModel.BOOSTED) != 0 ? 2 : 0);
    }

    /** 1: at work now; 2: boosted (Kindling or a Star Astrolabe). */
    private static int state(TileEntity te) {
        if (forced >= 0) return forced;
        if (te instanceof TileLuminousTable t) return star(t.clientState, StarModel.WORKING);
        if (te instanceof TileStarlightNode n) return star(n.clientState, StarModel.WORKING | StarModel.SENDING);
        if (te instanceof TileAttunementAltar a) return star(a.clientState, StarModel.WORKING);
        if (te instanceof TileRitualPedestal p) return star(p.clientState, StarModel.WORKING);
        if (te instanceof TileLightwell l) return star(l.clientState, StarModel.WORKING);
        if (te instanceof TileCrystalPool p) return star(p.clientState, StarModel.WORKING);
        if (te instanceof TileObservatory o) return star(o.clientState, StarModel.WORKING);
        if (te instanceof TileStarlightGenerator g) return star(g.clientState, StarModel.WORKING);
        if (te instanceof TileAstralGateway g)
            return (g.clientState & (StarModel.WORKING | StarModel.LIT)) == (StarModel.WORKING | StarModel.LIT) ? 1 : 0;
        if (te instanceof TileCelestialEngine e) return star(e.clientState, StarModel.WORKING);
        if (te instanceof TileSkyField f) return star(f.clientState, StarModel.WORKING);
        if (te instanceof TileStarRetort r) return star(r.clientState, StarModel.WORKING);
        if (te instanceof TileLensHatch h) return star(h.clientState, StarModel.WORKING);
        if (te instanceof EngineStar.TileRegulator r) return star(r.clientState, StarModel.WORKING);
        if (te instanceof AlchemyTiles.Vessel v) return v.shownWorking() ? 1 : 0;
        if (te instanceof AlchemyTiles.Censer c) return c.shownWorking() ? 1 : 0;
        if (te instanceof TileAutomatonDock d) return d.shownWorking() ? 1 : 0;
        if (te instanceof TileSpiritLantern l) return l.hasSpirit() ? 1 : 0;
        if (te instanceof TileAthanor a) return a.shownWorking() ? 1 : 0;
        if (te instanceof TileGrandForge g) return g.shownWorking() ? 1 : 0;
        if (te instanceof TileConfluenceStone s) return s.active() != null ? 1 : 0;
        if (te instanceof TileConfluenceEngine e) return e.shownWorking() ? 1 : 0;
        return 0;
    }
}
