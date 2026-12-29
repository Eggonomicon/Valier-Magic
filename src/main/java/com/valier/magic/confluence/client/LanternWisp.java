package com.valier.magic.confluence.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.valier.magic.confluence.automata.TileSpiritLantern;

/**
 * A bound Spirit Lantern's wisp: a soft glow hovering over the lantern in its spirit's colours (its star and ember
 * aspects mixed), bobbing and pulsing. Client only, two quads a lantern; nothing for an empty lantern.
 */
public final class LanternWisp extends TileEntitySpecialRenderer {

    static final ResourceLocation GLOW = new ResourceLocation(
        "valiermagic",
        "textures/entity/embers/particle_glow.png");

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
        com.valier.magic.confluence.client.art.StationArtTESR.live(te, x, y, z, partial);
        if (!(te instanceof TileSpiritLantern l) || !l.hasSpirit()) return;
        long time = Minecraft.getMinecraft().theWorld.getTotalWorldTime();
        double t = time + partial + (te.xCoord * 7 + te.zCoord * 13);
        int c = l.wispColour();
        float r = (c >> 16 & 255) / 255f, g = (c >> 8 & 255) / 255f, b = (c & 255) / 255f;
        bindTexture(GLOW);
        GL11.glPushMatrix();
        GL11.glTranslated(
            x + 0.5 + 0.08 * Math.sin(t / 17.0),
            y + 1.25 + 0.1 * Math.sin(t / 11.0),
            z + 0.5 + 0.08 * Math.cos(t / 19.0));
        GL11.glRotatef(-RenderManager.instance.playerViewY, 0, 1, 0);
        GL11.glRotatef(RenderManager.instance.playerViewX, 1, 0, 0);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240f, 240f);
        Tessellator tes = Tessellator.instance;
        float pulse = (float) (0.85 + 0.15 * Math.sin(t / 6.0));
        for (int k = 0; k < 2; k++) {
            float s = (k == 0 ? 0.32f : 0.14f) * pulse;
            tes.startDrawingQuads();
            tes.setColorRGBA_F(k == 0 ? r : 1, k == 0 ? g : 1, k == 0 ? b : 1, k == 0 ? 0.75f : 0.9f);
            tes.addVertexWithUV(-s, -s, 0, 0, 1);
            tes.addVertexWithUV(s, -s, 0, 1, 1);
            tes.addVertexWithUV(s, s, 0, 1, 0);
            tes.addVertexWithUV(-s, s, 0, 0, 0);
            tes.draw();
        }
        GL11.glDepthMask(true);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glPopMatrix();
    }
}
