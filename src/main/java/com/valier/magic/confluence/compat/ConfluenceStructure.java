package com.valier.magic.confluence.compat;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.gtnewhorizon.structurelib.alignment.constructable.IMultiblockInfoContainer;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.RingShape;
import com.valier.magic.confluence.tile.TileConfluenceStone;

/**
 * Confluence Circles on StructureLib: one structure piece per ring (I to Grand), drawn from {@link RingShape}, so GT's
 * hologram projector shows and survival-builds a ring round a stone (the trigger's stack size picks the ring) and
 * blockrenderer6343 previews it in NEI. The stone checks its own ring (cheaper, and it counts the open star inlays);
 * this is only for building and showing. Only loaded with StructureLib.
 */
public final class ConfluenceStructure {

    private ConfluenceStructure() {}

    /** The facing that lays {@link RingShape}'s rows (north row first) the way the stone checks them. */
    public static ExtendedFacing facing = ExtendedFacing.SOUTH_NORMAL_HORIZONTAL; // checked by confluence.circle
    public static IStructureDefinition<TileConfluenceStone> definition;
    /** Self-tests: StructureLib registration done. */
    public static boolean registered;

    public static String piece(int ring) {
        return "ring" + ring;
    }

    public static void register() {
        Block star = ConfluenceContent.starInlay();
        if (star == null) return; // no star inlays in this build: nothing to build rings with
        StructureDefinition.Builder<TileConfluenceStone> b = StructureDefinition.builder();
        for (int r = 1; r <= RingShape.MAX_RING; r++) b.addShape(piece(r), shape(r));
        Block ember = ConfluenceContent.emberInlay;
        b.addElement('E', ofChain(ofBlock(ember, 0), ofBlock(ember, 1)));
        b.addElement('F', ofBlock(ember, 1));
        b.addElement('S', ofChain(ofBlock(star, 0), ofBlock(star, 1)));
        b.addElement('T', ofBlock(star, 1));
        b.addElement('P', ofBlock(ConfluenceContent.plinth, 0));
        for (int m = 0; m < 4; m++) b.addElement((char) ('a' + m), ofBlock(ConfluenceContent.joint, m));
        definition = b.build();
        IMultiblockInfoContainer.registerTileClass(TileConfluenceStone.class, new Info());
        registered = true;
    }

    /** StructureLib shape: [z][y] rows of x characters; the stone's cell is left free. */
    static String[][] shape(int ring) {
        String[] rows = RingShape.rows(ring);
        String[][] s = new String[rows.length][1];
        for (int z = 0; z < rows.length; z++) s[z][0] = rows[z].replace('O', ' ');
        return s;
    }

    static int ringOf(ItemStack trigger) {
        return trigger == null ? 1 : Math.max(1, Math.min(RingShape.MAX_RING, trigger.stackSize));
    }

    /** Builds (creative) or shows hints for the ring the trigger's stack size picks. */
    public static boolean build(TileConfluenceStone s, ItemStack trigger, boolean hintsOnly, ExtendedFacing f) {
        if (definition == null) return false;
        int ring = ringOf(trigger), r = RingShape.RADIUS[ring];
        return definition.buildOrHints(
            s,
            trigger,
            piece(ring),
            s.getWorldObj(),
            f,
            s.xCoord,
            s.yCoord,
            s.zCoord,
            r,
            0,
            r,
            hintsOnly);
    }

    static int survival(TileConfluenceStone s, ItemStack trigger, int budget, ISurvivalBuildEnvironment env,
        ExtendedFacing f) {
        if (definition == null) return -1;
        int ring = ringOf(trigger), r = RingShape.RADIUS[ring];
        return definition.survivalBuild(
            s,
            trigger,
            piece(ring),
            s.getWorldObj(),
            f,
            s.xCoord,
            s.yCoord,
            s.zCoord,
            r,
            0,
            r,
            budget,
            env,
            false);
    }

    static final class Info implements IMultiblockInfoContainer<TileConfluenceStone> {

        @Override
        public void construct(ItemStack trigger, boolean hintsOnly, TileConfluenceStone s, ExtendedFacing f) {
            build(s, trigger, hintsOnly, facing);
        }

        @Override
        public int survivalConstruct(ItemStack trigger, int budget, ISurvivalBuildEnvironment env,
            TileConfluenceStone s, ExtendedFacing f) {
            return survival(s, trigger, budget, env, facing);
        }

        @Override
        public String[] getDescription(ItemStack trigger) {
            int ring = ringOf(trigger);
            int[] c = RingShape.counts(ring);
            return new String[] { StatCollector.translateToLocalFormatted(
                "valiermagic.confluence.structure",
                StatCollector.translateToLocal("valiermagic.confluence.ring." + ring),
                c[0],
                c[1],
                c[2],
                c[3]) };
        }
    }
}
