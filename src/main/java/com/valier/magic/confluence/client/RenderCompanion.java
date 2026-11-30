package com.valier.magic.confluence.client;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.valier.magic.confluence.automata.Companions;

/**
 * The Lantern Companion: a glowing billboard of its form (textures/entity/confluence/companion_<form>.png), bobbing,
 * turned towards the way it drifts across the screen. One quad a companion, fullbright, no lighting.
 */
public final class RenderCompanion extends Render {

    private final Map<String, ResourceLocation> textures = new HashMap<>();

    public RenderCompanion() {
        shadowSize = 0;
    }

    ResourceLocation texture(String form) {
        String f = form == null || form.isEmpty() ? "iron" : form;
        return textures.computeIfAbsent(
            f,
            k -> new ResourceLocation("valiermagic", "textures/entity/confluence/companion_" + k + ".png"));
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partial) {
        if (!(e instanceof Companions.EntityCompanion c)) return;
        bindTexture(texture(c.form()));
        // drifting left on screen flips the sprite (the forms face right)
        double rad = Math.toRadians(renderManager.playerViewY);
        double dx = e.posX - e.prevPosX, dz = e.posZ - e.prevPosZ;
        boolean flip = dx * -Math.cos(rad) + dz * -Math.sin(rad) < -0.002;
        float u0 = flip ? 1 : 0, u1 = flip ? 0 : 1;
        GL11.glPushMatrix();
        GL11.glTranslated(x, y + 0.25 + 0.06 * Math.sin((e.ticksExisted + partial) / 8.0), z);
        GL11.glRotatef(-renderManager.playerViewY, 0, 1, 0);
        GL11.glRotatef(renderManager.playerViewX, 1, 0, 0);
        GL11.glScalef(0.75f, 0.75f, 0.75f);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.003f);
        GL11.glDepthMask(false);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240f, 240f);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(1, 1, 1, 1);
        t.addVertexWithUV(-0.5, -0.5, 0, u0, 1);
        t.addVertexWithUV(0.5, -0.5, 0, u1, 1);
        t.addVertexWithUV(0.5, 0.5, 0, u1, 0);
        t.addVertexWithUV(-0.5, 0.5, 0, u0, 0);
        t.draw();
        GL11.glDepthMask(true);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1f);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return texture(e instanceof Companions.EntityCompanion c ? c.form() : null);
    }
}
