package com.valier.magic.sorcery.confluence.client;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.entity.EntityLiving;

import org.lwjgl.opengl.GL11;

import com.valier.magic.sorcery.confluence.boss.EntityAuroraSerpent;

/**
 * The Aurora Serpent: a long-jawed head, and a body of glowing segments drawn along where the head has been (the
 * entity keeps that trail on the client), shrinking toward the tail.
 */
public class RenderSerpent extends RenderBoss {

    private final ModelRenderer segment;

    public RenderSerpent() {
        super(new Head(), "aurora_serpent", 2.0f);
        ModelBase m = new ModelBase() {};
        m.textureWidth = 64;
        m.textureHeight = 32;
        segment = new ModelRenderer(m, 0, 16);
        segment.addBox(-4, -4, -4, 8, 8, 8);
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        super.doRender(e, x, y, z, yaw, partial);
        if (!(e instanceof EntityAuroraSerpent s) || s.trailFilled < 4) return;
        bindTexture(tex);
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        double bx = RenderManager.renderPosX, by = RenderManager.renderPosY, bz = RenderManager.renderPosZ;
        int n = s.trailFilled;
        for (int i = 3; i < n; i += 3) {
            double[] p = s.trail[i];
            float k = 1f - (float) i / n * 0.75f;
            GL11.glPushMatrix();
            GL11.glTranslated(p[0] - bx, p[1] - by, p[2] - bz);
            GL11.glScalef(1.6f * k, 1.6f * k, 1.6f * k);
            float hue = (float) i / n;
            GL11.glColor4f(0.45f + 0.4f * hue, 1f - 0.5f * hue, 0.75f + 0.25f * hue, 0.85f);
            segment.render(0.0625f);
            GL11.glPopMatrix();
        }
        GL11.glColor4f(1f, 1f, 1f, 1f);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glPopMatrix();
    }

    /** The head: skull, jaw and two swept horns. Original; texture 64 x 32. */
    static class Head extends ModelBase {

        final ModelRenderer skull, jaw, hornL, hornR;

        Head() {
            textureWidth = 64;
            textureHeight = 32;
            skull = new ModelRenderer(this, 0, 0);
            skull.addBox(-4, -4, -8, 8, 6, 12);
            skull.setRotationPoint(0, 16, 0);
            jaw = new ModelRenderer(this, 32, 0);
            jaw.addBox(-3, 0, -9, 6, 2, 10);
            jaw.setRotationPoint(0, 18, 0);
            hornL = new ModelRenderer(this, 40, 16);
            hornL.addBox(-1, -1, 0, 2, 2, 8);
            hornL.setRotationPoint(3, 13, 2);
            hornL.rotateAngleX = 0.5f;
            hornR = new ModelRenderer(this, 40, 16);
            hornR.addBox(-1, -1, 0, 2, 2, 8);
            hornR.setRotationPoint(-3, 13, 2);
            hornR.rotateAngleX = 0.5f;
        }

        @Override
        public void render(net.minecraft.entity.Entity e, float swing, float amount, float age, float yaw, float pitch,
            float scale) {
            jaw.rotateAngleX = 0.15f + (float) Math.sin(age * 0.2f) * 0.15f;
            skull.render(scale);
            jaw.render(scale);
            hornL.render(scale);
            hornR.render(scale);
        }
    }
}
