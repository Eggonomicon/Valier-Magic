package com.valier.magic.fae.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

import com.valier.magic.client.art.ArtModel;
import com.valier.magic.fae.bower.BlockFaeBower;
import com.valier.magic.fae.bower.TileFaeBower;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;

/**
 * The three Bowers' houses from their art ({@link ArtModel}), the door to the block's facing; a Bower with a Sovereign
 * at work also has its house's moving and lit parts, and the fae flying round it ({@link RenderFairyBower}).
 */
public class BowerArt extends RenderFairyBower implements ISimpleBlockRenderingHandler {

    private final int id;

    public BowerArt(int id) {
        this.id = id;
    }

    private static ArtModel model(Block b) {
        return ArtModel.of(
            b instanceof BlockFaeBower bower && bower.kind == TileFaeBower.ARCANE ? "fairy_bower_arcane"
                : b instanceof BlockFaeBower bower2 && bower2.kind == TileFaeBower.ELECTRIC ? "fairy_bower_electric"
                    : "fairy_bower");
    }

    private static ArtModel.Pose pose(int meta) {
        return ArtModel.facing(meta < 2 ? 3 : meta);
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess w, int x, int y, int z, Block block, int modelId, RenderBlocks rb) {
        if (rb.hasOverrideBlockTexture()) return rb.renderStandardBlock(block, x, y, z);
        // the house is not a full cube but the block stops light: take the brightest light around it
        int light = block.getMixedBrightnessForBlock(w, x, y, z), sky = light >> 16, lamp = light & 0xFFFF;
        for (int[] d : com.valier.magic.embers.block.BlockModelBase.DIRS) {
            int l = block.getMixedBrightnessForBlock(w, x + d[0], y + d[1], z + d[2]);
            sky = Math.max(sky, l >> 16);
            lamp = Math.max(lamp, l & 0xFFFF);
        }
        model(block).inChunk(pose(w.getBlockMetadata(x, y, z)), x, y, z, sky << 16 | lamp);
        return true;
    }

    @Override
    public void renderInventoryBlock(Block block, int meta, int modelId, RenderBlocks rb) {
        GL11.glPushMatrix();
        GL11.glTranslatef(-0.5f, -0.5f, -0.5f);
        model(block).item(model(block).id);
        GL11.glPopMatrix();
    }

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
        World w = te.getWorldObj();
        if (te instanceof TileFaeBower b && w != null) model(te.getBlockType()).live(
            w,
            te.xCoord,
            te.yCoord,
            te.zCoord,
            x,
            y,
            z,
            partial,
            pose(te.getBlockMetadata()),
            false,
            b.clientSpecies >= 0,
            0);
        super.renderTileEntityAt(te, x, y, z, partial);
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return true;
    }

    @Override
    public int getRenderId() {
        return id;
    }
}
