package com.valier.magic.embers.client;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.IBlockAccess;

import org.lwjgl.opengl.GL11;

import com.valier.magic.client.art.ArtModel;
import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.block.BlockModelBase;
import com.valier.magic.embers.block.BlockStamper;
import com.valier.magic.embers.block.BlockTwoPart;
import com.valier.magic.embers.iv.TileArchaicGeyser;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.embers.tile.TileBore;
import com.valier.magic.embers.tile.TileCopperCell;
import com.valier.magic.embers.tile.TileStamper;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.registry.GameData;

/**
 * The machines' models ({@link ArtModel}): one table, block to model, used by the block renderer (what stands still),
 * the inventory, and one tile renderer (what moves, what is hot, what shows while accelerated).
 * <ul>
 * <li>A two-block machine is drawn once, from its lower block.</li>
 * <li>A 3x3 machine is drawn once, from its centre; an edge block draws nothing while its centre is there, else its own
 * edge model.</li>
 * <li>A model for a block that turns with the side it is on uses the block's own {@code rotX}/{@code rotY}.</li>
 * </ul>
 */
public final class EmberArt {

    private EmberArt() {}

    /** Edge block name, then its centre's (the art's edge-map.json). */
    private static final String[][] EDGES = { { "mech_edge", "ember_bore" }, { "inferno_edge", "inferno_forge" },
        { "astral_edge", "astral_forge" }, { "turbine_edge", "ember_turbine" }, { "dawn_edge", "dawn_reactor" },
        { "ember_infusion_matrix_edge", "ember_infusion_matrix" }, { "starfire_edge", "starfire_reactor" },
        { "singularity_edge", "ember_singularity" }, { "dawn_reactor_edge", "dawn_reactor_mk2" },
        { "heart_edge", "heart_of_the_forge" }, { "chrono_edge", "chrono_forge" }, { "rift_edge", "rift_bore" },
        { "eternal_edge", "eternal_forge" }, { "hearth_edge", "stellar_hearth" } };
    /** The edge map's turn for each edge metadata (ours turn the other way: 360 minus it). */
    private static final int[] EDGE_TURN = { 0, 0, 270, 270, 180, 180, 90, 90 };

    /** How a block is drawn. */
    static final class Bind {

        final ArtModel model;
        /** An edge's centre block, or null. */
        final Block core;

        Bind(ArtModel model, Block core) {
            this.model = model;
            this.core = core;
        }
    }

    private static final Map<Block, Bind> BINDS = new HashMap<>();

    /** Builds the table, once every block is registered. */
    static void bind() {
        Map<String, Block> byName = new HashMap<>();
        for (Object o : GameData.getBlockRegistry()) {
            Block b = (Block) o;
            String n = GameData.getBlockRegistry()
                .getNameForObject(b);
            if (n != null && n.startsWith("valiermagic:")) byName.put(n.substring("valiermagic:".length()), b);
        }
        Map<String, String> edges = new HashMap<>();
        for (String[] e : EDGES) edges.put(e[0], e[1]);
        for (Map.Entry<String, Block> e : byName.entrySet()) {
            ArtModel m = ArtModel.of(e.getKey());
            Block b = e.getValue();
            if (m == null || !(b instanceof BlockModelBase) && !e.getKey()
                .equals("starforged_frame")) continue;
            String core = edges.get(e.getKey());
            BINDS.put(b, new Bind(m, core == null ? null : byName.get(core)));
        }
    }

    /** The tile renderer for every machine that has a model. */
    static void renderers() {
        Tile renderer = new Tile();
        for (Map.Entry<Block, Bind> e : BINDS.entrySet()) {
            if (e.getValue().core != null) continue;
            for (int meta = 0; meta < 2; meta++) {
                if (!e.getKey()
                    .hasTileEntity(meta)) continue;
                TileEntity te = e.getKey()
                    .createTileEntity(null, meta);
                if (te instanceof TileBase) ClientRegistry.bindTileEntitySpecialRenderer(te.getClass(), renderer);
            }
        }
    }

    static Bind of(Block b) {
        return BINDS.get(b);
    }

    private static ArtModel.Pose pose(Block block, int meta) {
        if (block instanceof BlockModelBase b) return ArtModel.pose(b.rotX(meta), b.rotY(meta));
        return ArtModel.pose(0, 0);
    }

    // ---- what stands still

    static boolean world(Bind k, IBlockAccess world, int x, int y, int z, Block block) {
        int meta = world.getBlockMetadata(x, y, z);
        ArtModel.Pose pose;
        if (k.core != null) {
            int[] e = BlockEmberBore.EDGES[meta & 7];
            if (world.getBlock(x - e[0], y, z - e[1]) == k.core) return false; // the centre draws the whole
            pose = ArtModel.pose(0, EDGE_TURN[meta & 7]);
        } else {
            if (block instanceof BlockTwoPart && meta != 0) return false; // the lower block draws both
            pose = pose(block, meta);
        }
        int light = brightness(world, x, y, z, block);
        k.model.inChunk(pose, x, y, z, light);
        // no tile renderer: what would move stands at rest in the chunk
        if (!block.hasTileEntity(meta)) k.model.resting(pose, x, y, z, light);
        return true;
    }

    /** A block that stops light (the frame) takes the brightest light around it, else it would be black. */
    private static int brightness(IBlockAccess world, int x, int y, int z, Block block) {
        int own = block.getMixedBrightnessForBlock(world, x, y, z);
        if (block.getLightOpacity() < 255) return own;
        int sky = own >> 16, lamp = own & 0xFFFF;
        for (int[] d : BlockModelBase.DIRS) {
            int l = block.getMixedBrightnessForBlock(world, x + d[0], y + d[1], z + d[2]);
            sky = Math.max(sky, l >> 16);
            lamp = Math.max(lamp, l & 0xFFFF);
        }
        return sky << 16 | lamp;
    }

    // ---- the item

    static void item(Bind k) {
        ArtModel m = k.model;
        int wide = Math.max(m.size[0], m.size[1]);
        GL11.glPushMatrix();
        if (wide > 1) {
            float s = m.size[0] > 1 ? 0.38f : 0.58f;
            GL11.glScalef(s, s, s);
        }
        // the model's middle at the middle of the slot (its own block is at model.at)
        GL11.glTranslatef(-0.5f, -(m.size[1] / 2f - m.at[1]), -0.5f);
        m.item(m.id);
        GL11.glPopMatrix();
    }

    // ---- what moves

    /** One tile renderer for every Embers machine: the model's live parts, then the machine's own extras. */
    static final class Tile extends TileEntitySpecialRenderer {

        private final MachineRenderers.Bore blades = new MachineRenderers.Bore();
        private final MachineRenderers.Contents contents = new MachineRenderers.Contents();

        @Override
        public void func_147497_a(net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher d) {
            super.func_147497_a(d);
            blades.func_147497_a(d);
            contents.func_147497_a(d);
        }

        @Override
        public void renderTileEntityAt(TileEntity te, double x, double y, double z, float pt) {
            if (!(te instanceof TileBase t) || te.getWorldObj() == null) return;
            Block block = te.getBlockType();
            Bind k = BINDS.get(block);
            if (k != null && k.core == null) {
                int meta = te.getBlockMetadata();
                if (!(block instanceof BlockTwoPart && meta != 0)) {
                    ArtModel.Pose pose = pose(block, meta);
                    boolean on = working(t);
                    int boost = t.art == 2 ? 1 : 0;
                    if (t instanceof TileStamper s && block instanceof BlockStamper)
                        stamp(s, k.model, meta, x, y, z, pt, pose, on, boost);
                    else k.model.live(
                        te.getWorldObj(),
                        te.xCoord,
                        te.yCoord,
                        te.zCoord,
                        x,
                        y,
                        z,
                        pt,
                        pose,
                        false,
                        on,
                        boost);
                }
            }
            if (t instanceof TileBore) blades.renderTileEntityAt(te, x, y, z, pt);
            else contents.renderTileEntityAt(te, x, y, z, pt);
        }

        /** Real state: what this client already has, else what the server says ({@link TileBase#art}). */
        private static boolean working(TileBase t) {
            if (t instanceof TileBore b) return b.running;
            if (t instanceof TileCopperCell c) return c.getEmber() > 0;
            if (t instanceof com.valier.magic.embers.ev.TileCrystalCell c) return c.getEmber() > 0;
            if (t instanceof com.valier.magic.embers.ev.TileAlchemyPedestal p) return p.getStackInSlot(0) != null;
            if (t instanceof TileArchaicGeyser) return true; // it always smokes
            return t.art > 0;
        }

        /**
         * The Stamper: its head (the model's moving part) goes down across the gap to the Stamp Base and back, on a
         * rod that fills the space it leaves.
         */
        private void stamp(TileStamper s, ArtModel m, int meta, double x, double y, double z, float pt,
            ArtModel.Pose pose, boolean on, int boost) {
            float mag = s.powered ? s.prevPowered ? 1 : pt : s.prevPowered ? 1 - pt : 0;
            if (mag <= 0) {
                m.live(s.getWorldObj(), s.xCoord, s.yCoord, s.zCoord, x, y, z, pt, pose, false, on, boost);
                return;
            }
            // from the resting head (1.24 px up its cell) to the tray of the Stamp Base two blocks on (13 px up)
            double go = mag * (2 - (13 - 1.24) / 16);
            int[] d = BlockModelBase.DIRS[meta % 6];
            rod(s, d, x, y, z, go);
            GL11.glPushMatrix();
            GL11.glTranslated(d[0] * go, d[1] * go, d[2] * go);
            m.live(s.getWorldObj(), s.xCoord, s.yCoord, s.zCoord, x, y, z, pt, pose, false, false, 0);
            GL11.glPopMatrix();
        }

        private void rod(TileStamper s, int[] d, double x, double y, double z, double go) {
            IIcon icon = ArtModel.skin("steel");
            if (icon == null) return;
            bindTexture(net.minecraft.client.renderer.texture.TextureMap.locationBlocksTexture);
            Tessellator t = Tessellator.instance;
            double r = 2 / 16.0, from = 0.0, to = go + 0.1; // from the block's middle, out along its facing
            double cx = x + 0.5, cy = y + 0.5, cz = z + 0.5;
            double x0 = cx + Math.min(d[0] * from, d[0] * to) - (d[0] == 0 ? r : 0),
                x1 = cx + Math.max(d[0] * from, d[0] * to) + (d[0] == 0 ? r : 0),
                y0 = cy + Math.min(d[1] * from, d[1] * to) - (d[1] == 0 ? r : 0),
                y1 = cy + Math.max(d[1] * from, d[1] * to) + (d[1] == 0 ? r : 0),
                z0 = cz + Math.min(d[2] * from, d[2] * to) - (d[2] == 0 ? r : 0),
                z1 = cz + Math.max(d[2] * from, d[2] * to) + (d[2] == 0 ? r : 0);
            float[] uv = { icon.getMinU(), icon.getMinV(), icon.getInterpolatedU(4), icon.getMaxV() };
            float[][] all = { uv, uv, uv, uv, uv, uv };
            int l = s.getWorldObj()
                .getLightBrightnessForSkyBlocks(s.xCoord + d[0], s.yCoord + d[1], s.zCoord + d[2], 0);
            net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(
                net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit,
                l & 0xFFFF,
                l >> 16);
            GL11.glDisable(GL11.GL_LIGHTING);
            t.startDrawingQuads();
            t.setColorOpaque_F(0.75f, 0.75f, 0.75f);
            MachineRenderers.box(t, x0, y0, z0, x1, y1, z1, all);
            t.draw();
            GL11.glEnable(GL11.GL_LIGHTING);
        }
    }
}
