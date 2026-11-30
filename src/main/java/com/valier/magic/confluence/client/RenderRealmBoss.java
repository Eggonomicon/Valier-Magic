package com.valier.magic.confluence.client;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.renderer.entity.RenderLiving;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.BossStatus;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

/**
 * The realm's bosses (1.5): a model at a scale, its texture from textures/entity/confluence/, and the boss bar while
 * it is on screen.
 */
public final class RenderRealmBoss extends RenderLiving {

    private final ResourceLocation tex;
    private final float scale;

    public RenderRealmBoss(ModelBase model, String texture, float scale) {
        super(model, 0.5f * scale);
        this.tex = new ResourceLocation("valiermagic", "textures/entity/confluence/" + texture + ".png");
        this.scale = scale;
    }

    @Override
    public void doRender(EntityLiving e, double x, double y, double z, float yaw, float partial) {
        if (e instanceof IBossDisplayData b) BossStatus.setBossStatus(b, true);
        super.doRender(e, x, y, z, yaw, partial);
    }

    @Override
    protected void preRenderCallback(EntityLivingBase e, float partial) {
        GL11.glScalef(scale, scale, scale);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return tex;
    }
}
