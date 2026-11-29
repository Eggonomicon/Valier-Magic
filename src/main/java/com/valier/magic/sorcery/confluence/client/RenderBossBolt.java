package com.valier.magic.sorcery.confluence.client;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.valier.magic.sorcery.confluence.boss.ArtDamage;
import com.valier.magic.sorcery.confluence.boss.EntityBossBolt;

/** A boss's bolt: a glowing star of its art's colour, facing the camera (ember amber, starlight pale blue). */
public class RenderBossBolt extends Render {

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partial) {
        int art = e instanceof EntityBossBolt b ? b.art() : 0;
        float r = art == ArtDamage.EMBER ? 1f : 0.6f, g = art == ArtDamage.EMBER ? 0.6f : 0.85f,
            bl = art == ArtDamage.EMBER ? 0.15f : 1f;
        GL11.glPushMatrix();
        GL11.glTranslated(x, y, z);
        GL11.glRotatef(-renderManager.playerViewY, 0, 1, 0);
        GL11.glRotatef(renderManager.playerViewX, 1, 0, 0);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);
        Tessellator t = Tessellator.instance;
        for (int layer = 0; layer < 2; layer++) {
            float s = layer == 0 ? 0.45f : 0.22f, a = layer == 0 ? 0.45f : 0.95f;
            float spin = (e.ticksExisted + partial) * 0.3f + layer;
            t.startDrawing(GL11.GL_TRIANGLE_FAN);
            t.setColorRGBA_F(r, g, bl, a);
            t.addVertex(0, 0, 0);
            t.setColorRGBA_F(r, g, bl, 0f);
            for (int i = 0; i <= 8; i++) {
                double ang = spin + i * Math.PI / 4, rad = i % 2 == 0 ? s : s * 0.4;
                t.addVertex(Math.cos(ang) * rad, Math.sin(ang) * rad, 0);
            }
            t.draw();
        }
        GL11.glDepthMask(true);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return null;
    }
}
