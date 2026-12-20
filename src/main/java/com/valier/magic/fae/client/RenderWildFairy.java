package com.valier.magic.fae.client;

import net.minecraft.entity.Entity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.valier.magic.fae.item.ItemFae;
import com.valier.magic.fae.look.FairyLook;
import com.valier.magic.fae.wild.EntityWildFairy;

/**
 * A wild fairy: its species' look in the model the player chose ({@code fairy.model}), bobbing gently, its head turned
 * toward where it looks, a round shadow under it. Heirs are drawn a little larger than Sprites.
 */
public class RenderWildFairy extends net.minecraft.client.renderer.entity.Render {

    public RenderWildFairy() {
        shadowSize = 0.3f;
        shadowOpaque = 0.7f;
    }

    @Override
    public void doRender(Entity e, double x, double y, double z, float yaw, float partial) {
        if (!(e instanceof EntityWildFairy f)) return;
        FairyLook look = FairyLook.of(f.species);
        float time = f.ticksExisted + partial + f.seed;
        float bob = f.still ? 0f : 0.07f * (float) Math.sin(time * 0.11f);
        double mx = f.posX - f.prevPosX, mz = f.posZ - f.prevPosZ;
        float beat = (float) Math.min(1.0, Math.sqrt(mx * mx + mz * mz) * 8.0);
        float bodyYaw = f.prevRotationYaw + (f.rotationYaw - f.prevRotationYaw) * partial;
        float size = f.caste == ItemFae.HEIR ? 1.0f : 0.88f;
        GL11.glPushMatrix();
        GL11.glTranslated(x, y + bob, z);
        GL11.glRotatef(180f - bodyYaw, 0f, 1f, 0f);
        GL11.glScalef(size, size, size);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        FairyDraw.draw(
            look,
            f.modelOverride >= 0 ? f.modelOverride : FairyLook.variant(),
            time,
            0.25f * (float) Math.sin(time * 0.023f),
            beat);
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
        GL11.glPopMatrix();
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity e) {
        return e instanceof EntityWildFairy f ? FairyDraw.tex(
            FairyLook.of(f.species)
                .skin(FairyLook.variant()))
            : null;
    }
}
