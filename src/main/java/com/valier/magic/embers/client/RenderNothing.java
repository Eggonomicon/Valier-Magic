package com.valier.magic.embers.client;

import net.minecraft.client.renderer.entity.Render;
import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

/** For entities drawn only by their particles (ember bursts and bolts). */
public class RenderNothing extends Render {

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float pt) {}

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return null;
    }
}
