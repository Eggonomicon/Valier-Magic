package com.valier.magic.confluence.client.art;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.IntFunction;

import net.minecraft.block.Block;
import net.minecraft.world.World;

import com.valier.magic.client.art.ArtModel;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.alchemy.AlchemyContent;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.automata.AutomataContent;
import com.valier.magic.confluence.automata.AutomatonBlocks;
import com.valier.magic.confluence.engine.Engine;
import com.valier.magic.confluence.realm.RealmBlocks;
import com.valier.magic.forgecraft.ForgeBlocks;
import com.valier.magic.forgecraft.ForgeContent;
import com.valier.magic.sorcery.athanor.SorceryAthanor;
import com.valier.magic.sorcery.confluence.SorceryConfluence;
import com.valier.magic.sorcery.machine.StarModel;
import com.valier.magic.sorcery.realm.EngineStar;
import com.valier.magic.sorcery.realm.RealmSky;

/** The one table of which art model each Starlight, Confluence, Automata and Forgecraft block and metadata wears. */
public final class StationArt {

    private StationArt() {}

    private static final String[] LANTERNS = { "mv", "hv", "ev", "iv", "luv", "zpm", "uv", "uhv" };
    private static final String[] JOINTS = { "starmetal", "astralite", "nova", "cosmic_sunsteel" };
    private static final String[] MARKERS = { "8", "16", "32" };

    private static Map<Block, IntFunction<String>> table;

    private static void put(Block b, IntFunction<String> id) {
        if (b != null) table.put(b, id);
    }

    private static void one(Block b, String id) {
        put(b, m -> id);
    }

    private static void byMeta(Block b, String prefix, String[] names) {
        put(b, m -> prefix + names[Math.max(0, Math.min(names.length - 1, m))]);
    }

    private static synchronized Map<Block, IntFunction<String>> table() {
        if (table != null) return table;
        table = new IdentityHashMap<>();
        one(SorceryAthanor.retort, "star_retort");
        one(SorceryAthanor.lensHatch, "starlight_lens_hatch");
        one(EngineStar.regulator, "celestial_regulator");
        one(RealmSky.lens, "realm_lens");
        put(SorceryConfluence.starInlay, m -> m == 1 ? "star_inlay_starmetal" : "star_inlay_rock_crystal");
        one(AlchemyContent.vessel, "conjoining_vessel");
        one(AlchemyContent.censer, "vapour_censer");
        one(AutomatonBlocks.bench, "automaton_bench");
        one(AutomatonBlocks.dock, "automaton_dock");
        byMeta(AutomatonBlocks.marker, "workplace_marker_", MARKERS);
        byMeta(AutomataContent.lantern, "spirit_lantern_", LANTERNS);
        one(AthanorContent.controller, "athanor_controller");
        one(AthanorContent.casing, "athanor_casing");
        byMeta(AthanorContent.coil, "athanor_coil_", AthanorContent.COILS);
        byMeta(AthanorContent.hatch, "athanor_hatch_", AthanorContent.HATCHES);
        one(ForgeContent.forgeController, "grand_forge_controller");
        one(ForgeContent.forgeCasing, "forge_casing");
        byMeta(ForgeContent.forgeCore, "forge_core_", ForgeBlocks.Core.NAMES);
        one(ConfluenceContent.stone, "confluence_stone_controller");
        one(ConfluenceContent.hatch, "confluence_hatch");
        one(ConfluenceContent.plinth, "focus_plinth");
        put(ConfluenceContent.emberInlay, m -> m == 1 ? "ember_inlay_2" : "ember_inlay_1");
        byMeta(ConfluenceContent.joint, "ring_joint_", JOINTS);
        one(Engine.controller, "confluence_engine_controller");
        put(RealmBlocks.stone, m -> m == RealmBlocks.CASING ? "realm_stone_engine_casing" : null);
        return table;
    }

    private static final Map<String, ArtModel> CACHE = new HashMap<>();

    /** The model id of a block as it stands alone, or null if it has none. */
    public static String id(Block b, int meta) {
        if (b instanceof StarModel.Block s) return s.starModel(meta);
        IntFunction<String> f = table().get(b);
        return f == null ? null : f.apply(meta);
    }

    public static ArtModel model(Block b, int meta) {
        String id = id(b, meta);
        return id == null ? null : ArtModel.of(id);
    }

    /** A part with ports: its front shows outward, and it keeps drawing inside a formed multiblock. */
    public static boolean ported(Block b) {
        return b == AthanorContent.hatch || b == SorceryAthanor.lensHatch || b == ConfluenceContent.hatch;
    }

    /** The side an athanor's, forge's or confluence hatch shows its port on when it stands alone. */
    public static int openSide(World w, net.minecraft.world.IBlockAccess a, int x, int y, int z) {
        for (int side = 2; side <= 5; side++) {
            int nx = x + (side == 4 ? -1 : side == 5 ? 1 : 0), nz = z + (side == 2 ? -1 : side == 3 ? 1 : 0);
            if (!a.getBlock(nx, y, nz)
                .isOpaqueCube()
                && !ported(a.getBlock(nx, y, nz))
                && model(a.getBlock(nx, y, nz), a.getBlockMetadata(nx, y, nz)) == null) return side;
        }
        return 2;
    }
}
