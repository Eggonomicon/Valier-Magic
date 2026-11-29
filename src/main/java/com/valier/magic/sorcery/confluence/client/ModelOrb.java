package com.valier.magic.sorcery.confluence.client;

import net.minecraft.client.model.ModelBase;
import net.minecraft.client.model.ModelRenderer;
import net.minecraft.entity.Entity;

/**
 * The floating bosses (the Twin Lights, the Dissonant): a faceted core with an inner shell, and six shards that circle
 * it on two tilted rings. Original; texture 64 x 32.
 */
public class ModelOrb extends ModelBase {

    private final ModelRenderer core, shell;
    private final ModelRenderer[] shards = new ModelRenderer[6];
    private final boolean split;

    /** {@code split}: the Dissonant's core is two halves that drift apart and back. */
    public ModelOrb(boolean split) {
        this.split = split;
        textureWidth = 64;
        textureHeight = 32;
        core = new ModelRenderer(this, 0, 0);
        core.addBox(-5, -5, -5, 10, 10, 10);
        core.setRotationPoint(0, 12, 0);
        shell = new ModelRenderer(this, 0, 20);
        shell.addBox(-3, -3, -3, 6, 6, 6);
        shell.setRotationPoint(0, 12, 0);
        for (int i = 0; i < shards.length; i++) {
            shards[i] = new ModelRenderer(this, 40, i % 2 * 8);
            shards[i].addBox(-1.5f, -3, -1.5f, 3, 6, 3);
        }
    }

    @Override
    public void render(Entity e, float swing, float swingAmount, float age, float yaw, float pitch, float scale) {
        float spin = age * 0.06f;
        core.rotateAngleY = spin;
        core.rotateAngleX = spin * 0.7f;
        shell.rotateAngleY = -spin * 1.6f;
        shell.rotateAngleZ = spin * 0.9f;
        if (split) {
            float gap = 1.5f + (float) Math.sin(age * 0.1f) * 1.5f;
            core.rotationPointX = -gap;
            core.render(scale);
            core.rotationPointX = gap;
            core.render(scale);
            core.rotationPointX = 0;
        } else core.render(scale);
        shell.render(scale);
        for (int i = 0; i < shards.length; i++) {
            float a = spin * 1.3f + i * (float) (Math.PI * 2 / 3);
            float r = 11, tilt = i < 3 ? 0.5f : -0.5f;
            shards[i].rotationPointX = (float) Math.cos(a) * r;
            shards[i].rotationPointZ = (float) Math.sin(a) * r;
            shards[i].rotationPointY = 12 + (float) Math.sin(a) * r * tilt;
            shards[i].rotateAngleY = -a;
            shards[i].render(scale);
        }
    }
}
