package com.valier.magic.embers.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.EntityFX;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;

/**
 * Embers' glowing ember particle: {@code textures/entity/particle_glow.png}, drawn additively, fullbright, shrinking
 * and
 * fading over its life.
 */
public class GlowFX extends EntityFX {

    private static final ResourceLocation TEX = new ResourceLocation(
        "valiermagic",
        "textures/entity/embers/particle_glow.png");
    private static final ResourceLocation VANILLA = new ResourceLocation("textures/particle/particles.png");
    private final float startScale;

    public GlowFX(World w, double x, double y, double z, double vx, double vy, double vz, float r, float g, float b,
        float scale, int life) {
        super(w, x, y, z, 0, 0, 0);
        motionX = vx;
        motionY = vy;
        motionZ = vz;
        particleRed = r;
        particleGreen = g;
        particleBlue = b;
        startScale = scale;
        particleScale = scale;
        particleMaxAge = life;
        particleGravity = 0;
        noClip = true;
    }

    @Override
    public void onUpdate() {
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        if (particleAge++ >= particleMaxAge) setDead();
        moveEntity(motionX, motionY, motionZ);
        float f = 1f - particleAge / (float) particleMaxAge;
        particleScale = startScale * f;
        particleAlpha = f;
    }

    @Override
    public int getBrightnessForRender(float pt) {
        return 0xF000F0;
    }

    @Override
    public void renderParticle(Tessellator t, float pt, float rx, float rxz, float rz, float ryz, float rxy) {
        t.draw();
        Minecraft.getMinecraft().renderEngine.bindTexture(TEX);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        t.startDrawingQuads();
        t.setBrightness(0xF000F0);
        float s = 0.1f * particleScale;
        float x = (float) (prevPosX + (posX - prevPosX) * pt - interpPosX);
        float y = (float) (prevPosY + (posY - prevPosY) * pt - interpPosY);
        float z = (float) (prevPosZ + (posZ - prevPosZ) * pt - interpPosZ);
        t.setColorRGBA_F(particleRed, particleGreen, particleBlue, particleAlpha);
        t.addVertexWithUV(x - rx * s - ryz * s, y - rxz * s, z - rz * s - rxy * s, 1, 1);
        t.addVertexWithUV(x - rx * s + ryz * s, y + rxz * s, z - rz * s + rxy * s, 1, 0);
        t.addVertexWithUV(x + rx * s + ryz * s, y + rxz * s, z + rz * s + rxy * s, 0, 0);
        t.addVertexWithUV(x + rx * s - ryz * s, y - rxz * s, z + rz * s - rxy * s, 0, 1);
        t.draw();
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDepthMask(true);
        Minecraft.getMinecraft().renderEngine.bindTexture(VANILLA);
        t.startDrawingQuads();
    }
}
