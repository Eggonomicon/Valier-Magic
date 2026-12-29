package com.valier.magic.embers.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.world.IBlockAccess;

import org.lwjgl.opengl.GL11;

import com.valier.magic.client.model.JsonModel;
import com.valier.magic.client.model.JsonModels;
import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.block.BlockFacing;
import com.valier.magic.embers.block.BlockModelBase;
import com.valier.magic.embers.block.BlockTwoPart;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;

/** Draws every Valier Embers model block, in the world and in inventories: the machines from their art
 * ({@link EmberArt}), the few decorative ones from their Embers JSON model. */
public class RenderModelBlock implements ISimpleBlockRenderingHandler {

    private final int id;

    public RenderModelBlock(int id) {
        this.id = id;
    }

    @Override
    public void renderInventoryBlock(Block block, int meta, int modelId, RenderBlocks rb) {
        EmberArt.Bind k = EmberArt.of(block);
        if (k != null) {
            EmberArt.item(k);
            return;
        }
        if (!(block instanceof BlockModelBase b)) return;
        Tessellator t = Tessellator.instance;
        GL11.glPushMatrix();
        GL11.glTranslatef(-0.5f, -0.5f, -0.5f);
        if (b instanceof BlockTwoPart) {
            GL11.glTranslatef(0.25f, 0f, 0.25f);
            GL11.glScalef(0.5f, 0.5f, 0.5f);
            t.startDrawingQuads();
            JsonModels.render(t, model(b, 0), 0, 0, 0, 0, 0, -1, 1, 1, 1, true);
            JsonModels.render(t, model(b, 1), 0, 1, 0, 0, 0, -1, 1, 1, 1, true);
            t.draw();
        } else {
            int m = b instanceof BlockFacing ? 1 : 0;
            t.startDrawingQuads();
            JsonModels.render(t, model(b, m), 0, 0, 0, b.rotX(m), b.rotY(m), -1, 1, 1, 1, true);
            t.draw();
        }
        GL11.glPopMatrix();
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks rb) {
        if (rb.hasOverrideBlockTexture()) { // block-breaking cracks: just the bounding box
            return rb.renderStandardBlock(block, x, y, z);
        }
        EmberArt.Bind k = EmberArt.of(block);
        if (k != null) return EmberArt.world(k, world, x, y, z, block);
        if (!(block instanceof BlockModelBase b)) return false;
        int meta = world.getBlockMetadata(x, y, z);
        JsonModels.render(
            Tessellator.instance,
            model(b, meta),
            x,
            y,
            z,
            b.rotX(meta),
            b.rotY(meta),
            block.getMixedBrightnessForBlock(world, x, y, z),
            1,
            1,
            1);
        return true;
    }

    private static JsonModel model(BlockModelBase b, int meta) {
        return JsonModels.get(EmbersModule.DOMAIN, EmbersModule.MODELS + b.model(meta));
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
