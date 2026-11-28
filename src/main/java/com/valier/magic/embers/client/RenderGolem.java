package com.valier.magic.embers.client;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

/** The Ancient Golem: Embers' ModelGolem (MIT) and golem.png. */
public class RenderGolem extends RenderLiving {

    private static final ResourceLocation TEX = new ResourceLocation("valiermagic", "textures/entity/embers/golem.png");

    public RenderGolem() {
        super(new Model(), 0.5f);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return TEX;
    }

    /** Embers' ModelGolem, ported to 1.7.10's ModelBase. */
    public static class Model extends ModelBase {

        final ModelRenderer legL, legR, body1, body2, armR, fistR, armL, fistL, head;

        public Model() {
            textureWidth = 64;
            textureHeight = 64;
            legL = part(0, 0, -2, 0, -2, 4, 10, 4, 2, 14, 0, 0, true);
            legR = part(0, 0, -2, 0, -2, 4, 10, 4, -2, 14, 0, 0, true);
            body1 = part(16, 16, -4, 0, -2, 8, 4, 4, 0, 10, 0, 0, true);
            body2 = part(16, 0, -4.5f, 0, -3, 9, 8, 6, 0, 2, 0, 0, true);
            armR = part(48, 0, -2, 0, -2, 4, 12, 4, -4.5f, 2.013333f, 0, 0.3926991f, true);
            fistR = part(0, 32, -2, 12, -2.5f, 5, 5, 5, -4.5f, 2.013333f, 0, 0.3926991f, true);
            armL = part(48, 0, -2, 0, -2, 4, 12, 4, 4.5f, 2.013333f, 0, -0.3926991f, true);
            fistL = part(0, 32, -3, 12, -2.5f, 5, 5, 5, 4.5f, 2.013333f, 0, -0.3926991f, false);
            head = part(32, 32, -4, -8, -4, 8, 8, 8, 0, 2, 0, 0, true);
        }

        private ModelRenderer part(int u, int v, float x, float y, float z, int w, int h, int d, float px, float py,
            float pz, float rz, boolean mirror) {
            ModelRenderer m = new ModelRenderer(this, u, v);
            m.mirror = mirror;
            m.addBox(x, y, z, w, h, d);
            m.setRotationPoint(px, py, pz);
            m.setTextureSize(64, 64);
            m.rotateAngleZ = rz;
            return m;
        }

        @Override
        public void render(Entity e, float swing, float swingAmount, float age, float yaw, float pitch, float scale) {
            setRotationAngles(swing, swingAmount, age, yaw, pitch, scale, e);
            legL.render(scale);
            legR.render(scale);
            body1.render(scale);
            body2.render(scale);
            armR.render(scale);
            fistR.render(scale);
            armL.render(scale);
            fistL.render(scale);
            head.render(scale);
        }

        @Override
        public void setRotationAngles(float swing, float swingAmount, float age, float yaw, float pitch, float scale,
            Entity e) {
            float a = (float) Math.toRadians(180f * (float) Math.sin(swing * 0.5) * swingAmount * 0.5);
            legR.rotateAngleX = a;
            legL.rotateAngleX = -a;
            armL.rotateAngleX = a;
            armR.rotateAngleX = -a;
            fistL.rotateAngleX = a;
            fistR.rotateAngleX = -a;
            head.rotateAngleY = yaw / (180f / (float) Math.PI);
            head.rotateAngleX = pitch / (180f / (float) Math.PI);
        }
    }
}
