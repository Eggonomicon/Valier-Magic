package com.valier.magic.sorcery.client;

import net.minecraft.block.Block;
import net.minecraft.client.renderer.RenderBlocks;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.world.IBlockAccess;

import org.lwjgl.opengl.GL11;

import com.valier.magic.client.model.JsonModel;
import com.valier.magic.client.model.JsonModels;
import com.valier.magic.sorcery.machine.StarModel;

import cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;

/** Draws the Starlight machines from their 3D models (models/block/sorcery), in the world and in inventories. */
public class StarModelRenderer implements ISimpleBlockRenderingHandler {

    private final int id;

    public StarModelRenderer(int id) {
        this.id = id;
    }

    static JsonModel model(Block b, int meta) {
        return JsonModels.get("valiermagic", "sorcery/" + ((StarModel.Block) b).starModel(meta));
    }

    @Override
    public void renderInventoryBlock(Block block, int meta, int modelId, RenderBlocks rb) {
        if (!(block instanceof StarModel.Block)) return;
        Tessellator t = Tessellator.instance;
        GL11.glPushMatrix();
        GL11.glTranslatef(-0.5F, -0.5F, -0.5F);
        t.startDrawingQuads();
        JsonModels.render(t, model(block, meta), 0, 0, 0, 0, 0, -1, 1, 1, 1, true);
        t.draw();
        GL11.glPopMatrix();
    }

    @Override
    public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId,
        RenderBlocks rb) {
        if (!(block instanceof StarModel.Block)) return false;
        if (rb.hasOverrideBlockTexture()) return rb.renderStandardBlock(block, x, y, z); // breaking cracks
        JsonModels.render(
            Tessellator.instance,
            model(block, world.getBlockMetadata(x, y, z)),
            x,
            y,
            z,
            0,
            0,
            block.getMixedBrightnessForBlock(world, x, y, z),
            1,
            1,
            1);
        return true;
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
