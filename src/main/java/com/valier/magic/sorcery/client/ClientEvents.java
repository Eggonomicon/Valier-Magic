package com.valier.magic.sorcery.client;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.world.World;
import net.minecraftforge.client.IRenderHandler;
import net.minecraftforge.client.event.RenderWorldLastEvent;
import net.minecraftforge.event.world.WorldEvent;

import org.lwjgl.opengl.GL11;

import com.valier.magic.sorcery.sky.SkyDims;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Client events: puts the constellation drawing into the sky of the Overworld and personal dimensions (wrapping
 * whatever sky they had), and draws the Rock Crystal ores a held Resonating Wand found, through walls, for 3 seconds.
 */
public final class ClientEvents {

    private static final List<long[]> FOUND = new ArrayList<>(); // x, y, z, expiry tick
    private static long clientTicks;

    static void highlight(int[] xyz) {
        for (int i = 0; i + 2 < xyz.length; i += 3) {
            boolean known = false;
            for (long[] f : FOUND) {
                if (f[0] == xyz[i] && f[1] == xyz[i + 1] && f[2] == xyz[i + 2]) {
                    f[3] = clientTicks + 60;
                    known = true;
                }
            }
            if (!known) FOUND.add(new long[] { xyz[i], xyz[i + 1], xyz[i + 2], clientTicks + 60 });
        }
    }

    @SubscribeEvent
    public void onWorldLoad(WorldEvent.Load event) {
        World w = event.world;
        if (!w.isRemote) return;
        if (w.provider.dimensionId != 0 && !SkyDims.isPersonalSpace(w.provider) && !SkyDims.isRealm(w.provider)) return; // space
                                                                                                                         // skies
                                                                                                                         // come
                                                                                                                         // later
        IRenderHandler old = w.provider.getSkyRenderer();
        if (old instanceof SorcerySkyRenderer) return;
        w.provider.setSkyRenderer(new SorcerySkyRenderer(old));
        FOUND.clear();
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        clientTicks++;
        for (Iterator<long[]> it = FOUND.iterator(); it.hasNext();) if (it.next()[3] < clientTicks) it.remove();
    }

    @SubscribeEvent
    public void onRenderLast(RenderWorldLastEvent event) {
        if (FOUND.isEmpty()) return;
        EntityLivingBase view = Minecraft.getMinecraft().renderViewEntity;
        if (view == null) return;
        double px = view.lastTickPosX + (view.posX - view.lastTickPosX) * event.partialTicks;
        double py = view.lastTickPosY + (view.posY - view.lastTickPosY) * event.partialTicks;
        double pz = view.lastTickPosZ + (view.posZ - view.lastTickPosZ) * event.partialTicks;
        float pulse = 0.55F + 0.45F * (float) Math.sin((clientTicks + event.partialTicks) * 0.25);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LINE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(false);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
        GL11.glLineWidth(2F);
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_LINES);
        t.setColorRGBA_F(0.45F, 0.8F, 1F, pulse);
        for (long[] f : FOUND) {
            double x = f[0] - px, y = f[1] - py, z = f[2] - pz;
            box(t, x + 0.2, y + 0.2, z + 0.2, x + 0.8, y + 0.8, z + 0.8);
        }
        t.draw();
        GL11.glPopAttrib();
    }

    private static void box(Tessellator t, double x0, double y0, double z0, double x1, double y1, double z1) {
        double[][] c = { { x0, y0, z0 }, { x1, y0, z0 }, { x1, y0, z1 }, { x0, y0, z1 }, { x0, y1, z0 }, { x1, y1, z0 },
            { x1, y1, z1 }, { x0, y1, z1 } };
        int[] e = { 0, 1, 1, 2, 2, 3, 3, 0, 4, 5, 5, 6, 6, 7, 7, 4, 0, 4, 1, 5, 2, 6, 3, 7 };
        for (int i : e) t.addVertex(c[i][0], c[i][1], c[i][2]);
    }
}
