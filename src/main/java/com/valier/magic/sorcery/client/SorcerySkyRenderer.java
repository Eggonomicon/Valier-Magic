package com.valier.magic.sorcery.client;

import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.IRenderHandler;

import org.lwjgl.opengl.GL11;

import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Constellations;
import com.valier.magic.sorcery.sky.Starlight;

/**
 * The night sky with tonight's constellations. Draws the dimension's normal sky first (the renderer it had, or
 * vanilla's
 * by briefly taking itself out of the provider), then the visible constellations on top: soft stars and faint lines in
 * each constellation's colour, turning with the stars and fading in at dusk. Rain dims them.
 */
public final class SorcerySkyRenderer extends IRenderHandler {

    private static final ResourceLocation STAR = new ResourceLocation(
        "valiermagic",
        "textures/environment/sorcery/star.png");
    private static final ResourceLocation LINE = new ResourceLocation(
        "valiermagic",
        "textures/environment/sorcery/line.png");
    /** Grid step in sky units: a constellation's 31 cells span about 40 units at distance 100 (about 22 degrees). */
    private static final float STEP = 1.3F, DIST = 100F;

    private final IRenderHandler previous;
    /** Logs the first frame's state once (dev checks). */
    private boolean reported;
    static volatile int lastDrawn = -1;

    public SorcerySkyRenderer(IRenderHandler previous) {
        this.previous = previous;
    }

    @Override
    public void render(float partialTicks, WorldClient world, Minecraft mc) {
        if (previous != null) previous.render(partialTicks, world, mc);
        else {
            world.provider.setSkyRenderer(null);
            try {
                mc.renderGlobal.renderSky(partialTicks);
            } finally {
                world.provider.setSkyRenderer(this);
            }
        }
        boolean draw = SorceryConfig.drawConstellations && ClientProxy.starlit
            && ClientProxy.skyDim == world.provider.dimensionId;
        if (!reported) {
            reported = true;
            com.valier.magic.sorcery.ValierSorcery.LOG.info(
                "[Sky] first frame in dim {}: draw={} (config {}, starlit {}, sky dim {})",
                world.provider.dimensionId,
                draw,
                SorceryConfig.drawConstellations,
                ClientProxy.starlit,
                ClientProxy.skyDim);
        }
        if (!draw) return;
        float angle = world.getCelestialAngle(partialTicks);
        float alpha = (float) (Starlight.night(angle) * (1.0 - world.getRainStrength(partialTicks)));
        if (alpha < 0.03F) return;
        long time = world.getWorldTime();
        List<Constellation> visible = Constellations
            .visible(ClientProxy.skySeed, time / 24000L, world.provider.getMoonPhase(time));
        lastDrawn = visible.size();
        if (visible.isEmpty()) return;

        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_FOG_BIT);
        GL11.glPushMatrix();
        GL11.glDisable(GL11.GL_FOG);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_CULL_FACE); // seen from below: draw both sides
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glDepthMask(false);
        // The same turn vanilla gives its stars.
        GL11.glRotatef(-90F, 0F, 1F, 0F);
        GL11.glRotatef(angle * 360F, 1F, 0F, 0F);
        Tessellator t = Tessellator.instance;
        for (Constellation c : visible) {
            GL11.glPushMatrix();
            GL11.glRotatef(c.skyAngle, 1F, 0F, 0F);
            GL11.glRotatef(c.skyTilt, 0F, 0F, 1F);
            float r = (c.colour >> 16 & 255) / 255F, g = (c.colour >> 8 & 255) / 255F, b = (c.colour & 255) / 255F;
            float a = alpha * (c.kind == Constellation.Kind.MAJOR ? 0.9F : 0.7F);
            mc.getTextureManager()
                .bindTexture(LINE);
            t.startDrawingQuads();
            t.setColorRGBA_F(r, g, b, a * 0.7F);
            for (int i = 0; i < c.lines.length; i += 2) line(t, c, c.lines[i], c.lines[i + 1]);
            t.draw();
            mc.getTextureManager()
                .bindTexture(STAR);
            t.startDrawingQuads();
            t.setColorRGBA_F(0.75F + 0.25F * r, 0.75F + 0.25F * g, 0.75F + 0.25F * b, a);
            for (int s = 0; s < c.starCount(); s++) star(t, x(c, s), z(c, s), 2.6F);
            t.draw();
            GL11.glPopMatrix();
        }
        GL11.glPopMatrix();
        GL11.glPopAttrib();
        GL11.glDepthMask(true);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glColor4f(1F, 1F, 1F, 1F);
    }

    private static float x(Constellation c, int s) {
        return (c.stars[s * 2] - 15) * STEP;
    }

    private static float z(Constellation c, int s) {
        return (c.stars[s * 2 + 1] - 15) * STEP;
    }

    /** A star: a square facing down at height DIST (the sky's "up" before the rotations). */
    private static void star(Tessellator t, float x, float z, float size) {
        float h = size / 2;
        t.addVertexWithUV(x - h, DIST, z - h, 0, 0);
        t.addVertexWithUV(x + h, DIST, z - h, 1, 0);
        t.addVertexWithUV(x + h, DIST, z + h, 1, 1);
        t.addVertexWithUV(x - h, DIST, z + h, 0, 1);
    }

    private static void line(Tessellator t, Constellation c, int s0, int s1) {
        float x0 = x(c, s0), z0 = z(c, s0), x1 = x(c, s1), z1 = z(c, s1);
        float dx = x1 - x0, dz = z1 - z0, len = (float) Math.sqrt(dx * dx + dz * dz);
        if (len < 1e-3F) return;
        float w = 0.45F, nx = -dz / len * w, nz = dx / len * w;
        float d = DIST + 0.05F; // just behind the stars
        t.addVertexWithUV(x0 - nx, d, z0 - nz, 0, 0);
        t.addVertexWithUV(x0 + nx, d, z0 + nz, 0, 1);
        t.addVertexWithUV(x1 + nx, d, z1 + nz, 1, 1);
        t.addVertexWithUV(x1 - nx, d, z1 - nz, 1, 0);
    }
}
