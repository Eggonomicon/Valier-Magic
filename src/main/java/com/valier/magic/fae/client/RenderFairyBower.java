package com.valier.magic.fae.client;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.valier.magic.fae.FaeConfig;
import com.valier.magic.fae.bower.TileFaeBower;
import com.valier.magic.fae.look.BowerFlight;
import com.valier.magic.fae.look.FairyLook;

/**
 * The fae of a working Bower, flying round it: drawn by this client only, from the Bower's one small update (its
 * working Sovereign's species), along {@link BowerFlight}'s paths. No entity, no packet a frame, nothing on the server.
 * {@code fae.bowerFae} of them (the first, the Sovereign, larger), within {@code fae.bowerFaeBlocks}.
 */
public class RenderFairyBower extends TileEntitySpecialRenderer {

    private final double[] at = new double[5];
    /**
     * The fae's own clock, in ticks: this client's frame time, not the world's. The world's total time is reset to the
     * server's about once a second (so a lagging server makes it jump back), and at a world's age (88M ticks on Valier,
     * 21 Dec) a float can only step 8 ticks; either made the flight hitch.
     */
    private static final long START = System.nanoTime();
    private static double lastFrame;

    static double clock() {
        double t = (System.nanoTime() - START) / 5.0e7; // 50 ms a tick
        return lastFrame = Math.max(lastFrame, t);
    }

    /** Dev numbers: fae drawn last frame. */
    public static int drawnLastFrame;

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
        if (!(te instanceof TileFaeBower b) || b.clientSpecies < 0 || FaeConfig.bowerFae <= 0) return;
        double lim = FaeConfig.bowerFaeBlocks,
            d2 = (x + 0.5) * (x + 0.5) + (y + 0.5) * (y + 0.5) + (z + 0.5) * (z + 0.5);
        if (d2 > lim * lim) return;
        World w = te.getWorldObj();
        FairyLook look = FairyLook.of(b.clientSpecies);
        int variant = FairyLook.variant(), n = FaeConfig.bowerFae;
        int salt = (te.xCoord * 73856093) ^ (te.yCoord * 19349663) ^ (te.zCoord * 83492791);
        double time = clock();
        int light = w.getLightBrightnessForSkyBlocks(te.xCoord, te.yCoord + 1, te.zCoord, 0);
        int block = Math.max(light % 65536, look.dark() ? 128 : 160);
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, block, light / 65536);
        GL11.glEnable(GL12.GL_RESCALE_NORMAL);
        for (int i = 0; i < n; i++) {
            BowerFlight.at(time, i, n, salt, at);
            float s = (float) at[4];
            GL11.glPushMatrix();
            GL11.glTranslated(x + 0.5 + at[0], y + at[1], z + 0.5 + at[2]);
            GL11.glRotatef(180f - (float) at[3], 0f, 1f, 0f);
            GL11.glScalef(s, s, s);
            FairyDraw.draw(look, variant, (float) ((time + i * 37 + (salt & 127)) % 1_000_000.0), 0f, 0.8f);
            GL11.glPopMatrix();
            drawnLastFrame++;
        }
        GL11.glDisable(GL12.GL_RESCALE_NORMAL);
    }
}
