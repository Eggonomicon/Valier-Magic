package com.valier.magic.sorcery.confluence.client;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.valier.magic.sorcery.confluence.boss.EntityConfluenceBoss;

/**
 * A summoned boss on the client: its model and texture at a scale, the boss bar at the top of the screen, and a faint
 * tint for the art it is warded against (ember warm, star cold), so players can tell which art to switch to.
 */
public class RenderBoss extends RenderLiving {

    protected final ResourceLocation tex;
    protected final float sx, sy, sz;
    protected final boolean translucent;

    public RenderBoss(ModelBase model, String texture, float scale) {
        this(model, texture, scale, scale, scale, false);
    }

    public RenderBoss(ModelBase model, String texture, float sx, float sy, float sz, boolean translucent) {
        super(model, 0.5f * Math.max(sx, sz));
        this.tex = new ResourceLocation("valiermagic", "textures/entity/sorcery/" + texture + ".png");
        this.sx = sx;
        this.sy = sy;
        this.sz = sz;
        this.translucent = translucent;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return tex;
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        if (e instanceof EntityConfluenceBoss b) BossStatus.setBossStatus(b, true);
        super.doRender(e, x, y, z, yaw, partial);
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(sx, sy, sz);
        float r = 1f, g = 1f, b = 1f, a = translucent ? 0.8f : 1f;
        if (e instanceof EntityConfluenceBoss boss) {
            int w = boss.ward();
            if (w == 1) { // warded against ember: a warm cast
                g = 0.88f;
                b = 0.78f;
            } else if (w == 2) { // against star: a cold cast
                r = 0.8f;
                g = 0.9f;
            }
        }
        if (translucent) {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        }
        GL11.glColor4f(r, g, b, a);
    }
}
