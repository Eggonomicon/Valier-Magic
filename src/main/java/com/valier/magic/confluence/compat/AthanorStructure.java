package com.valier.magic.confluence.compat;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofChain;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.constructable.IMultiblockInfoContainer;
import com.gtnewhorizon.structurelib.alignment.enumerable.ExtendedFacing;
import com.gtnewhorizon.structurelib.alignment.enumerable.Flip;
import com.gtnewhorizon.structurelib.alignment.enumerable.Rotation;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.athanor.TileAthanor;

/**
 * The Athanor on StructureLib, for GT's hologram projector (creative build, survival build, hints) and
 * blockrenderer6343
 * previews in NEI. The trigger's stack size picks what to build: 1 to 13, an Athanor with coils of that age; 14 to 21,
 * a Grand Athanor with coils of age (size - 8), LuV to UXV. Casing places may hold hatches. The controller checks its
 * own structure; this only builds and shows it. Only loaded with StructureLib.
 */
public final class AthanorStructure {

    private AthanorStructure() {}

    /** Self-tests: StructureLib registration done. */
    public static boolean registered;
    private static final List<IStructureDefinition<TileAthanor>> NORMAL = new ArrayList<>(), GRAND = new ArrayList<>();

    public static void register() {
        for (int t = 1; t <= 13; t++) {
            NORMAL.add(definition(t, false));
            GRAND.add(t >= 6 ? definition(t, true) : null);
        }
        IMultiblockInfoContainer.registerTileClass(TileAthanor.class, new Info());
        registered = true;
    }

    static IStructureDefinition<TileAthanor> definition(int tier, boolean grand) {
        StructureDefinition.Builder<TileAthanor> b = StructureDefinition.builder();
        b.addShape("main", shape(grand));
        List<IStructureElement<TileAthanor>> casing = new ArrayList<>();
        casing.add(ofBlock(AthanorContent.casing, 0));
        for (int m = 0; m < AthanorContent.HATCHES.length; m++) casing.add(ofBlock(AthanorContent.hatch, m));
        @SuppressWarnings("unchecked")
        IStructureElement<TileAthanor>[] arr = casing.toArray(new IStructureElement[0]);
        b.addElement('H', ofChain(arr));
        b.addElement('C', ofBlock(AthanorContent.coil, tier - 1));
        return b.build();
    }

    /**
     * StructureLib's shape: [depth from the front][height from the top] rows, left to right. H casing or hatch, C coil,
     * space the empty middle (and the controller's own place).
     */
    static String[][] shape(boolean grand) {
        int w = grand ? 5 : 3, h = grand ? 5 : 3, half = w / 2;
        String[][] s = new String[w][h];
        for (int d = 0; d < w; d++) for (int y = 0; y < h; y++) {
            StringBuilder row = new StringBuilder();
            for (int x = 0; x < w; x++) {
                boolean top = y == 0, bottom = y == h - 1;
                boolean edge = x == 0 || x == w - 1 || d == 0 || d == w - 1;
                char c;
                if (bottom && d == 0 && x == half) c = ' '; // the controller
                else if (top || bottom) c = 'H';
                else c = edge ? 'C' : ' ';
                row.append(c);
            }
            s[d][y] = row.toString();
        }
        return s;
    }

    /** {grand ? 1 : 0, coil age} from the trigger. */
    static int[] pick(ItemStack trigger) {
        int n = trigger == null ? 1 : Math.max(1, Math.min(21, trigger.stackSize));
        return n <= 13 ? new int[] { 0, n } : new int[] { 1, n - 8 };
    }

    static ExtendedFacing facing(TileAthanor t) {
        int m = t.getWorldObj()
            .getBlockMetadata(t.xCoord, t.yCoord, t.zCoord);
        return ExtendedFacing.of(ForgeDirection.getOrientation(m >= 2 && m <= 5 ? m : 2), Rotation.NORMAL, Flip.NONE);
    }

    static IStructureDefinition<TileAthanor> def(int[] p) {
        return p[0] == 1 ? GRAND.get(p[1] - 1) : NORMAL.get(p[1] - 1);
    }

    /** Builds (creative) or shows hints for what the trigger picks. */
    public static boolean build(TileAthanor t, ItemStack trigger, boolean hintsOnly) {
        int[] p = pick(trigger);
        IStructureDefinition<TileAthanor> d = def(p);
        if (d == null) return false;
        int half = p[0] == 1 ? 2 : 1, h = p[0] == 1 ? 5 : 3;
        return d.buildOrHints(
            t,
            trigger,
            "main",
            t.getWorldObj(),
            facing(t),
            t.xCoord,
            t.yCoord,
            t.zCoord,
            half,
            h - 1,
            0,
            hintsOnly);
    }

    static int survival(TileAthanor t, ItemStack trigger, int budget, ISurvivalBuildEnvironment env) {
        int[] p = pick(trigger);
        IStructureDefinition<TileAthanor> d = def(p);
        if (d == null) return -1;
        int half = p[0] == 1 ? 2 : 1, h = p[0] == 1 ? 5 : 3;
        return d.survivalBuild(
            t,
            trigger,
            "main",
            t.getWorldObj(),
            facing(t),
            t.xCoord,
            t.yCoord,
            t.zCoord,
            half,
            h - 1,
            0,
            budget,
            env,
            false);
    }

    static final class Info implements IMultiblockInfoContainer<TileAthanor> {

        @Override
        public void construct(ItemStack trigger, boolean hintsOnly, TileAthanor t, ExtendedFacing f) {
            build(t, trigger, hintsOnly);
            t.structureChanged();
        }

        @Override
        public int survivalConstruct(ItemStack trigger, int budget, ISurvivalBuildEnvironment env, TileAthanor t,
            ExtendedFacing f) {
            int r = survival(t, trigger, budget, env);
            t.structureChanged();
            return r;
        }

        @Override
        public String[] getDescription(ItemStack trigger) {
            int[] p = pick(trigger);
            return new String[] { StatCollector.translateToLocalFormatted(
                p[0] == 1 ? "valiermagic.athanor.structure.grand" : "valiermagic.athanor.structure",
                StatCollector.translateToLocal("tile.valiermagic.athanor_coil." + (Math.max(1, p[1]) - 1) + ".name")) };
        }
    }
}
