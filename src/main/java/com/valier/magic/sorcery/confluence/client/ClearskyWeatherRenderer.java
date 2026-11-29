package com.valier.magic.sorcery.confluence.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.MathHelper;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.client.IRenderHandler;

import org.lwjgl.opengl.GL11;

/**
 * Rain and snow for a dimension with Clearsky zones: falling streaks in every column around the camera where it
 * rains or snows, except the columns inside a zone. Written for Valier Magic (a camera-facing streak per column, the
 * game's own rain and snow textures); used only while a zone exists in the dimension.
 */
final class ClearskyWeatherRenderer extends IRenderHandler {

    private static final ResourceLocation RAIN = new ResourceLocation("textures/environment/rain.png"),
        SNOW = new ResourceLocation("textures/environment/snow.png");

    @Override
    public void render(float partial, WorldClient world, Minecraft mc) {
        float strength = world.getRainStrength(partial);
        if (strength <= 0f) return;
        EntityLivingBase view = mc.renderViewEntity;
        if (view == null) return;
        double cx = view.lastTickPosX + (view.posX - view.lastTickPosX) * partial,
            cy = view.lastTickPosY + (view.posY - view.lastTickPosY) * partial,
            cz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * partial;
        int px = MathHelper.floor_double(cx), py = MathHelper.floor_double(cy), pz = MathHelper.floor_double(cz);
        int r = mc.gameSettings.fancyGraphics ? 10 : 5;
        float t = (world.getTotalWorldTime() % 100000L) + partial;

        mc.entityRenderer.enableLightmap(partial);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glNormal3f(0f, 1f, 0f);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(770, 771, 1, 0);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1f);
        GL11.glDepthMask(false);
        for (int pass = 0; pass < 2; pass++) { // rain, then snow (one texture bind each)
            boolean snowPass = pass == 1;
            mc.getTextureManager()
                .bindTexture(snowPass ? SNOW : RAIN);
            Tessellator tes = Tessellator.instance;
            tes.startDrawingQuads();
            tes.setTranslation(-cx, -cy, -cz);
            for (int z = pz - r; z <= pz + r; z++) for (int x = px - r; x <= px + r; x++) {
                if (ClientClearsky.covers(world, x, z)) continue;
                BiomeGenBase b = world.getBiomeGenForCoords(x, z);
                if (!b.canSpawnLightningBolt() && !b.getEnableSnow()) continue;
                int top = world.getPrecipitationHeight(x, z);
                int y0 = Math.max(py - r, top), y1 = Math.max(py + r, top);
                if (y0 >= y1) continue;
                boolean snow = world.getWorldChunkManager()
                    .getTemperatureAtHeight(b.getFloatTemperature(x, top, z), top) < 0.15f;
                if (snow != snowPass) continue;
                double dx = x + 0.5 - cx, dz = z + 0.5 - cz, d = Math.sqrt(dx * dx + dz * dz);
                if (d > r) continue;
                double ux = d < 0.01 ? 0.5 : -dz / d * 0.5, uz = d < 0.01 ? 0 : dx / d * 0.5; // across the view
                float alpha = (float) ((1 - d * d / (r * r)) * 0.5 + 0.5) * strength;
                double scroll = snowPass ? t * 0.01 : ((x * 3121 ^ z * 418711) % 32 + t) * 0.06;
                double v0 = y0 * 0.25 + scroll, v1 = y1 * 0.25 + scroll;
                int light = world.getLightBrightnessForSkyBlocks(x, top, z, 0);
                tes.setBrightness(light);
                tes.setColorRGBA_F(1f, 1f, 1f, alpha);
                double sx = x + 0.5, sz = z + 0.5;
                tes.addVertexWithUV(sx - ux, y0, sz - uz, 0, v0);
                tes.addVertexWithUV(sx + ux, y0, sz + uz, 1, v0);
                tes.addVertexWithUV(sx + ux, y1, sz + uz, 1, v1);
                tes.addVertexWithUV(sx - ux, y1, sz - uz, 0, v1);
            }
            tes.setTranslation(0, 0, 0);
            tes.draw();
        }
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glAlphaFunc(GL11.GL_GREATER, 0.1f);
        mc.entityRenderer.disableLightmap(partial);
    }
}
