package com.valier.magic.confluence.client.art;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;

import org.lwjgl.opengl.GL11;

import com.valier.magic.client.art.ArtModel;
import com.valier.magic.forgecraft.TileGrandForge;
import com.valier.magic.confluence.athanor.TileAthanor;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;

/** Draws the blocks of {@link StationArt} in the chunk mesh and in inventories; other metadata stays a cube. */
public class StationArtRenderer implements ISimpleBlockRenderingHandler {

    private final int id;

    public StationArtRenderer(int id) {
        this.id = id;
    }

    @Override
    public int getRenderId() {
        return id;
    }

    @Override
    public boolean shouldRender3DInInventory(int modelId) {
        return true;
    }

    @Override
    public void renderInventoryBlock(Block b, int meta, int modelId, RenderBlocks rb) {
        ArtModel m = StationArt.model(b, meta);
        GL11.glPushMatrix();
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
        if (m != null) m.item(m.id);
        else {
            Tessellator t = Tessellator.instance;
            b.setBlockBoundsForItemRender();
            rb.setRenderBoundsFromBlock(b);
            t.startDrawingQuads();
            t.setNormal(0, -1, 0);
            rb.renderFaceYNeg(b, 0, 0, 0, b.getIcon(0, meta));
            t.setNormal(0, 1, 0);
            rb.renderFaceYPos(b, 0, 0, 0, b.getIcon(1, meta));
            t.setNormal(0, 0, -1);
            rb.renderFaceZNeg(b, 0, 0, 0, b.getIcon(2, meta));
            t.setNormal(0, 0, 1);
            rb.renderFaceZPos(b, 0, 0, 0, b.getIcon(3, meta));
            t.setNormal(-1, 0, 0);
            rb.renderFaceXNeg(b, 0, 0, 0, b.getIcon(4, meta));
            t.setNormal(1, 0, 0);
            rb.renderFaceXPos(b, 0, 0, 0, b.getIcon(5, meta));
            t.draw();
        }
        GL11.glPopMatrix();
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess w, int x, int y, int z, Block b, int modelId, RenderBlocks rb) {
        if (rb.hasOverrideBlockTexture()) return rb.renderStandardBlock(b, x, y, z); // breaking cracks
        int meta = w.getBlockMetadata(x, y, z);
        TileEntity owner = Formed.at(x, y, z);
        boolean ported = StationArt.ported(b);
        if (owner != null && !ported) return true; // the finished model stands here, or nothing does
        ArtModel m = StationArt.model(b, meta);
        if (m == null) return rb.renderStandardBlock(b, x, y, z);
        ArtModel.Pose pose = ArtModel.pose(0, 0);
        if (ported) pose = ArtModel.facing(owner != null ? outward(owner, x, z) : StationArt.openSide(null, w, x, y, z));
        else if (meta >= 2 && meta <= 5 && StationArt.id(b, meta)
            .endsWith("_controller")) pose = ArtModel.facing(meta);
        int light = b.isOpaqueCube() ? around(w, x, y, z, b) : b.getMixedBrightnessForBlock(w, x, y, z);
        m.inChunk(pose, x, y, z, light);
        if (!StationArtTESR.drawsLive(b, meta)) m.resting(pose, x, y, z, light);
        return true;
    }

    /** An opaque block's own place is dark: the brightest of the six around it. */
    private static int around(IBlockAccess w, int x, int y, int z, Block b) {
        int sky = 0, block = 0;
        for (net.minecraftforge.common.util.ForgeDirection d : net.minecraftforge.common.util.ForgeDirection.VALID_DIRECTIONS) {
            int l = b.getMixedBrightnessForBlock(w, x + d.offsetX, y + d.offsetY, z + d.offsetZ);
            sky = Math.max(sky, l >> 16);
            block = Math.max(block, l & 0xFFFF);
        }
        return sky << 16 | block;
    }

    /** The side of a hatch in a finished structure that faces away from its middle. */
    private static int outward(TileEntity owner, int x, int z) {
        double cx = owner.xCoord, cz = owner.zCoord;
        int facing = 2, half = 0;
        if (owner instanceof TileAthanor a) {
            facing = a.facing();
            half = a.grand() ? 2 : 1;
        } else if (owner instanceof TileGrandForge g) {
            facing = g.facing();
            half = 1;
        }
        cx += facing == 4 ? half : facing == 5 ? -half : 0;
        cz += facing == 2 ? half : facing == 3 ? -half : 0;
        double dx = x - cx, dz = z - cz;
        if (dx == 0 && dz == 0) return facing;
        if (Math.abs(dx) > Math.abs(dz)) return dx > 0 ? 5 : 4;
        return dz > 0 ? 3 : 2;
    }
}
