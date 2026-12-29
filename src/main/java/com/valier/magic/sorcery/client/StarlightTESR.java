package com.valier.magic.sorcery.client;

import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.valier.magic.sorcery.altar.TileCelestialAltar;
import com.valier.magic.sorcery.altar.TileLuminousTable;
import com.valier.magic.sorcery.altar.TileStarlightAltar;
import com.valier.magic.sorcery.machine.StarModel;
import com.valier.magic.sorcery.machine.TileCelestialArray;
import com.valier.magic.sorcery.machine.TileStarlightCollector;
import com.valier.magic.sorcery.machine.TileStarlightNode;
import com.valier.magic.sorcery.machine.TileStarlightRelay;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Constellations;

/**
 * The live content of the Starlight machines over their art, client side only: the items and liquid in them, a soft
 * glow while they hold starlight, a starlight beam to the sky while a collector gathers, and
 * over a working Celestial altar a constellation drawn in the air. Driven by the tile's render state
 * ({@link StarModel}: holding starlight, working, sending), which the server sends only when it changes. Nothing here
 * ticks; Minecraft culls it by distance (64 blocks) and by the tile's render box.
 */
public class StarlightTESR extends TileEntitySpecialRenderer {

    static final ResourceLocation GLOW = new ResourceLocation("valiermagic", "textures/models/sorcery/glow.png");

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
        if (te.getWorldObj() == null) return;
        float time = te.getWorldObj()
            .getTotalWorldTime() + partial
            + ((te.xCoord * 31 + te.zCoord * 17) & 255);
        com.valier.magic.confluence.client.art.StationArtTESR.live(te, x, y, z, partial);
        GL11.glPushMatrix();
        GL11.glTranslated(x + 0.5, y, z + 0.5);
        if (te instanceof TileLuminousTable) altar((TileLuminousTable) te, time);
        else if (te instanceof TileStarlightNode) node((TileStarlightNode) te, time);
        else if (te instanceof com.valier.magic.sorcery.machine.TileAttunementAltar)
            attunement((com.valier.magic.sorcery.machine.TileAttunementAltar) te, time);
        else if (te instanceof com.valier.magic.sorcery.machine.TileRitualPedestal)
            pedestal((com.valier.magic.sorcery.machine.TileRitualPedestal) te, time);
        else if (te instanceof com.valier.magic.sorcery.machine.TileLightwell) {
            com.valier.magic.sorcery.machine.TileLightwell w = (com.valier.magic.sorcery.machine.TileLightwell) te;
            basin(w.clientState, w.clientItem, time, 4.6F / 16, 0.72F);
        } else if (te instanceof com.valier.magic.sorcery.machine.TileCrystalPool) {
            com.valier.magic.sorcery.machine.TileCrystalPool p = (com.valier.magic.sorcery.machine.TileCrystalPool) te;
            basin(p.clientState, p.clientItem, time, 6.2F / 16, 0.98F);
        } else if (te instanceof com.valier.magic.sorcery.machine.TileStarlightGenerator) {
            generator((com.valier.magic.sorcery.machine.TileStarlightGenerator) te, time);
        } else if (te instanceof com.valier.magic.sorcery.machine.TileAstralGateway) {
            gateway((com.valier.magic.sorcery.machine.TileAstralGateway) te, time);
        } else if (te instanceof com.valier.magic.sorcery.machine.TileCelestialEngine) {
            engine((com.valier.magic.sorcery.machine.TileCelestialEngine) te, time);
        } else if (te instanceof com.valier.magic.sorcery.machine.TileSkyField) {
            com.valier.magic.sorcery.machine.TileSkyField f = (com.valier.magic.sorcery.machine.TileSkyField) te;
            if (te.getBlockMetadata() == 2) throne(f.clientState, time);
            else ward(f.clientState, time);
        } else if (te instanceof com.valier.magic.sorcery.machine.TileObservatory) {
            int st = ((com.valier.magic.sorcery.machine.TileObservatory) te).clientState;
            if ((st & StarModel.WORKING) != 0) glow(0, 0.66F, 0.47F, 0.7F, 0.7F, 0.85F, 1F, 0.5F);
            else if ((st & StarModel.LIT) != 0) glow(0, 0.66F, 0.47F, 0.35F, 0.6F, 0.75F, 1F, 0.3F);
        }
        GL11.glPopMatrix();
    }

    // ---- the altars

    void altar(TileLuminousTable t, float time) {
        int s = t.clientState;
        boolean lit = (s & StarModel.LIT) != 0, working = (s & StarModel.WORKING) != 0;
        int tier = t instanceof TileCelestialAltar ? 3 : t instanceof TileStarlightAltar ? 2 : 1;
        float cy = 0.47F; // the art's own crystal, under the worktop
        if (lit) glow(
            0,
            cy,
            0,
            working ? 0.9F : 0.55F,
            tier == 3 ? 0.8F : 0.55F,
            tier == 3 ? 0.6F : 0.75F,
            1F,
            working ? 0.55F : 0.3F);
        if (tier == 3 && working) {
            constellation(time, 1.9F, ((t.xCoord * 7 + t.zCoord * 13) & 0x7FFFFFFF) % Constellations.ALL.size());
            if ((s & StarModel.SPECIAL) != 0) beam(cy, 3.0F, 1F, 0.75F, 0.45F, 0.35F); // the Eternal step: ember-gold
        }
    }

    // ---- the network

    void node(TileStarlightNode n, float time) {
        int s = n.clientState;
        boolean lit = (s & StarModel.LIT) != 0, gathering = (s & StarModel.WORKING) != 0;
        if (n instanceof TileCelestialArray) {
            if (lit) glow(0, 0.82F, 0, 1.2F, 0.75F, 0.6F, 1F, 0.45F);
            if (gathering) beam(0.9F, 6F, 0.7F, 0.65F, 1F, 0.5F);
        } else if (n instanceof TileStarlightCollector) {
            if (lit) glow(0, 0.85F, 0, 0.85F, 0.55F, 0.75F, 1F, 0.4F);
            if (gathering) beam(0.9F, 5F, 0.6F, 0.8F, 1F, 0.45F);
        } else if (n instanceof TileStarlightRelay) {
            if (lit) glow(0, 0.7F, 0, 0.5F, 0.55F, 0.75F, 1F, (s & StarModel.SENDING) != 0 ? 0.45F : 0.25F);
        }
    }

    // ---- batch (b): attunement, rituals, the basins

    void attunement(com.valier.magic.sorcery.machine.TileAttunementAltar a, float time) {
        int s = a.clientState;
        boolean lit = (s & StarModel.LIT) != 0, working = (s & StarModel.WORKING) != 0;
        boolean nexus = a instanceof com.valier.magic.sorcery.machine.TileAstralNexus;
        float bob = (float) Math.sin(time / 16.0) * 0.03F;
        if (a.clientItem != null) {
            item(a.clientItem, 0, 1.2F + bob, 0, time * (working ? 5F : 1.5F), 0.85F);
            if (lit) glow(0, 1.25F + bob, 0, working ? 0.9F : 0.5F, 1F, 0.75F, 0.5F, working ? 0.5F : 0.25F);
        }
        int c = StarModel.constellation(s);
        if (working && c >= 0) constellation(time, 1.7F, c);
        if (nexus && lit) { // all sixteen constellations, a ring of small stars
            for (int i = 0; i < 16; i++) {
                double ang = Math.toRadians(time * 0.8 + i * 22.5);
                Constellation k = Constellations.ALL.get(i);
                glow(
                    (float) Math.cos(ang) * 0.62F,
                    1.45F,
                    (float) Math.sin(ang) * 0.62F,
                    0.16F,
                    ((k.colour >> 16) & 255) / 255F,
                    ((k.colour >> 8) & 255) / 255F,
                    (k.colour & 255) / 255F,
                    0.7F);
            }
        }
    }

    void pedestal(com.valier.magic.sorcery.machine.TileRitualPedestal p, float time) {
        int s = p.clientState;
        boolean lit = (s & StarModel.LIT) != 0, working = (s & StarModel.WORKING) != 0;
        if (p.clientItem == null) return;
        float bob = (float) Math.sin(time / 15.0) * 0.04F;
        item(p.clientItem, 0, 1.25F + bob, 0, time * (working ? 3F : 1F), 1.0F);
        int c = StarModel.constellation(s);
        if (lit) glow(0, 1.3F + bob, 0, working ? 0.8F : 0.45F, 0.7F, 0.8F, 1F, working ? 0.45F : 0.22F);
        if (working && c >= 0) {
            GL11.glPushMatrix();
            GL11.glScalef(0.75F, 0.75F, 0.75F);
            constellation(time, 2.4F, c);
            GL11.glPopMatrix();
        }
    }

    /**
     * Liquid starlight in the art's round basin (surface 8.3/16 high, {@code radius} wide): a glowing square that
     * grows with the fill; the catalyst or crystal floats over it ({@code itemY} high).
     */
    void basin(int s, net.minecraft.item.ItemStack held, float time, float radius, float itemY) {
        int level = StarModel.level(s);
        boolean working = (s & StarModel.WORKING) != 0;
        if (level > 0 && com.valier.magic.sorcery.fluid.SorceryFluids.liquidStarlight != null) {
            net.minecraft.util.IIcon icon = com.valier.magic.sorcery.fluid.SorceryFluids.liquidStarlight.getStillIcon();
            if (icon != null) {
                bindTexture(net.minecraft.client.renderer.texture.TextureMap.locationBlocksTexture);
                float h = 8.35F / 16, b = radius * 0.707F * (float) Math.sqrt(level / 15F), a = -b;
                GL11.glDisable(GL11.GL_LIGHTING);
                GL11.glEnable(GL11.GL_BLEND);
                GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
                float lx = OpenGlHelper.lastBrightnessX, ly = OpenGlHelper.lastBrightnessY;
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
                Tessellator t = Tessellator.instance;
                t.startDrawingQuads();
                t.setColorRGBA_F(1F, 1F, 1F, 0.9F);
                t.addVertexWithUV(a, h, b, icon.getMinU(), icon.getMaxV());
                t.addVertexWithUV(b, h, b, icon.getMaxU(), icon.getMaxV());
                t.addVertexWithUV(b, h, a, icon.getMaxU(), icon.getMinV());
                t.addVertexWithUV(a, h, a, icon.getMinU(), icon.getMinV());
                t.draw();
                OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lx, ly);
                GL11.glEnable(GL11.GL_LIGHTING);
                if (working) glow(0, h + 0.05F, 0, 0.9F, 0.55F, 0.7F, 1F, 0.3F);
            }
        }
        if (held != null) item(held, 0, itemY + (float) Math.sin(time / 20.0) * 0.02F, 0, time * 0.8F, 0.6F);
    }

    /** An item floating at (x, y, z), turned {@code angle} degrees, {@code scale} times its dropped size. */
    void item(net.minecraft.item.ItemStack stack, float x, float y, float z, float angle, float scale) {
        if (stack == null || stack.getItem() == null) return;
        net.minecraft.entity.item.EntityItem e = new net.minecraft.entity.item.EntityItem(
            net.minecraft.client.Minecraft.getMinecraft().theWorld,
            0,
            0,
            0,
            stack);
        e.hoverStart = 0;
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y - 0.15F * scale, z);
        GL11.glRotatef(angle, 0, 1, 0);
        GL11.glScalef(scale * 1.4F, scale * 1.4F, scale * 1.4F);
        net.minecraft.client.renderer.entity.RenderItem.renderInFrame = true;
        RenderManager.instance.renderEntityWithPosYaw(e, 0, 0, 0, 0F, 0F);
        net.minecraft.client.renderer.entity.RenderItem.renderInFrame = false;
        GL11.glPopMatrix();
    }

    // ---- batch (c): the generator line, gateways, the endgame

    /** A glow at the generator's crystal, with a small star circling it for each grade. */
    void generator(com.valier.magic.sorcery.machine.TileStarlightGenerator g, float time) {
        int s = g.clientState, tier = Math.max(0, Math.min(12, g.getBlockMetadata()));
        boolean lit = (s & StarModel.LIT) != 0, sending = (s & StarModel.WORKING) != 0;
        float cy = 0.88F;
        if (lit) glow(0, cy, 0, 0.4F + tier * 0.04F, 0.6F, 0.75F, 1F, sending ? 0.5F : 0.25F);
        int stars = 1 + tier / 3;
        if (lit) for (int i = 0; i < stars; i++) {
            double a = Math.toRadians(time * 2.5 + i * 360.0 / stars);
            glow((float) Math.cos(a) * 0.38F, cy, (float) Math.sin(a) * 0.38F, 0.1F, 0.8F, 0.85F, 1F, 0.8F);
        }
    }

    /** A tuned gateway: a ring of light turning over it, in its constellation's colour; brighter when charged. */
    void gateway(com.valier.magic.sorcery.machine.TileAstralGateway g, float time) {
        int s = g.clientState, c = StarModel.constellation(s);
        if ((s & StarModel.WORKING) == 0 || c < 0) return;
        boolean lit = (s & StarModel.LIT) != 0, worlds = g instanceof com.valier.magic.sorcery.machine.TileWorldGate;
        Constellation k = Constellations.ALL.get(c);
        float r = ((k.colour >> 16) & 255) / 255F, gr = ((k.colour >> 8) & 255) / 255F, b = (k.colour & 255) / 255F;
        int n = worlds ? 16 : 10;
        float radius = 0.34F;
        for (int ring = 0; ring < (worlds ? 2 : 1); ring++) for (int i = 0; i < n; i++) {
            double a = Math.toRadians((ring == 0 ? time : -time) * 1.6 + i * 360.0 / n);
            glow(
                (float) Math.cos(a) * radius,
                0.63F + (float) Math.sin(a) * radius,
                ring == 0 ? -0.14F : 0.14F,
                0.12F,
                r,
                gr,
                b,
                lit ? 0.8F : 0.3F);
        }
        if (lit && worlds) beam(1.0F, 2.5F, r, gr, b, 0.35F);
    }

    /** Liquid starlight turning in the engine's glass, and a glow while it sends power. */
    void engine(com.valier.magic.sorcery.machine.TileCelestialEngine e, float time) {
        int s = e.clientState, level = StarModel.level(s);
        if (level <= 0 || com.valier.magic.sorcery.fluid.SorceryFluids.liquidStarlight == null) return;
        net.minecraft.util.IIcon icon = com.valier.magic.sorcery.fluid.SorceryFluids.liquidStarlight.getStillIcon();
        if (icon == null) return;
        bindTexture(net.minecraft.client.renderer.texture.TextureMap.locationBlocksTexture);
        float y0 = 5F / 16, top = y0 + 7.5F / 16 * level / 15F;
        GL11.glDisable(GL11.GL_LIGHTING);
        float lx = OpenGlHelper.lastBrightnessX, ly = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(1F, 1F, 1F, 1F);
        float u0 = icon.getMinU(), u1 = icon.getInterpolatedU(2), v0 = icon.getMinV(), v1 = icon.getMaxV();
        for (int tank = -1; tank <= 1; tank += 2) for (int face = -1; face <= 1; face += 2) {
            float cx = tank * 4.87F / 16, z = face * 1.75F / 16, w = 0.6F / 16;
            t.addVertexWithUV(cx - w * face, y0, z, u0, v1);
            t.addVertexWithUV(cx + w * face, y0, z, u1, v1);
            t.addVertexWithUV(cx + w * face, top, z, u1, v0);
            t.addVertexWithUV(cx - w * face, top, z, u0, v0);
        }
        t.draw();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lx, ly);
        GL11.glEnable(GL11.GL_LIGHTING);
        if ((s & StarModel.WORKING) != 0) glow(0, 0.55F, 0, 1.3F, 0.7F, 0.6F, 1F, 0.45F);
    }

    /** A ring of stars turning round the Ward's dome while it is warm. */
    void ward(int s, float time) {
        boolean warm = (s & StarModel.WORKING) != 0;
        if ((s & StarModel.LIT) == 0 && !warm) return;
        for (int i = 0; i < 12; i++) {
            double a = Math.toRadians(i * 30.0 + time);
            glow(
                (float) Math.cos(a) * 0.46F,
                0.66F,
                (float) Math.sin(a) * 0.46F,
                0.1F,
                0.7F,
                0.8F,
                1F,
                warm ? 0.85F : 0.3F);
        }
        if (warm) glow(0, 0.66F, 0, 0.7F, 0.55F, 0.65F, 1F, 0.35F);
    }

    /** A crown of the five great constellations' stars over the Throne's back while it is lit. */
    void throne(int s, float time) {
        boolean lit = (s & StarModel.WORKING) != 0;
        if (!lit && (s & StarModel.LIT) == 0) return;
        for (int i = 0; i < 5; i++) {
            Constellation k = Constellations.ALL.get(i);
            double a = Math.toRadians(time * 1.2 + i * 72);
            glow(
                (float) Math.cos(a) * 0.3F,
                1.35F + (float) Math.sin(time / 12.0 + i) * 0.03F,
                0.32F + (float) Math.sin(a) * 0.12F,
                0.2F,
                ((k.colour >> 16) & 255) / 255F,
                ((k.colour >> 8) & 255) / 255F,
                (k.colour & 255) / 255F,
                lit ? 0.9F : 0.35F);
        }
        if (lit) glow(0, 1.3F, 0.32F, 1.1F, 1F, 0.9F, 0.7F, 0.35F);
    }

    // ---- drawing helpers

    /** A soft glow facing the camera, added on top: size in blocks, colour and strength. */
    void glow(float x, float y, float z, float size, float cr, float cg, float cb, float a) {
        bindTexture(GLOW);
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, z);
        GL11.glRotatef(-RenderManager.instance.playerViewY, 0, 1, 0);
        GL11.glRotatef(RenderManager.instance.playerViewX, 1, 0, 0);
        additive(true);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(cr, cg, cb, a);
        float s = size / 2;
        t.addVertexWithUV(-s, -s, 0, 0, 1);
        t.addVertexWithUV(s, -s, 0, 1, 1);
        t.addVertexWithUV(s, s, 0, 1, 0);
        t.addVertexWithUV(-s, s, 0, 0, 0);
        t.draw();
        additive(false);
        GL11.glPopMatrix();
    }

    /** A beam of light straight up from y0, {@code height} blocks, fading out at the top. */
    void beam(float y0, float height, float cr, float cg, float cb, float a) {
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        additive(true);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glShadeModel(GL11.GL_SMOOTH); // (the fade needs per-vertex colour)
        Tessellator t = Tessellator.instance;
        float w = 0.11F;
        t.startDrawingQuads();
        for (int k = 0; k < 2; k++) {
            float dx = k == 0 ? w : 0, dz = k == 0 ? 0 : w;
            t.setColorRGBA_F(cr, cg, cb, a);
            t.addVertex(-dx, y0, -dz);
            t.addVertex(dx, y0, dz);
            t.setColorRGBA_F(cr, cg, cb, 0F);
            t.addVertex(dx, y0 + height, dz);
            t.addVertex(-dx, y0 + height, -dz);
        }
        t.draw();
        GL11.glShadeModel(GL11.GL_FLAT);
        GL11.glEnable(GL11.GL_CULL_FACE);
        additive(false);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
    }

    /** A constellation drawn level in the air at height {@code y}, slowly turning: its stars and its lines. */
    void constellation(float time, float y, int index) {
        Constellation c = Constellations.ALL.get(index);
        float scale = 1.3F / 30F;
        GL11.glPushMatrix();
        GL11.glTranslatef(0, y, 0);
        GL11.glRotatef(time * 0.4F, 0, 1, 0);
        float r = ((c.colour >> 16) & 255) / 255F, g = ((c.colour >> 8) & 255) / 255F, b = (c.colour & 255) / 255F;
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        additive(true);
        GL11.glLineWidth(2F);
        GL11.glBegin(GL11.GL_LINES);
        GL11.glColor4f(r, g, b, 0.55F);
        for (int i = 0; i + 1 < c.lines.length; i += 2) {
            int a0 = c.lines[i], a1 = c.lines[i + 1];
            GL11.glVertex3f((c.stars[2 * a0] - 15) * scale, 0, (c.stars[2 * a0 + 1] - 15) * scale);
            GL11.glVertex3f((c.stars[2 * a1] - 15) * scale, 0, (c.stars[2 * a1 + 1] - 15) * scale);
        }
        GL11.glEnd();
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glColor4f(1, 1, 1, 1);
        for (int i = 0; i + 1 < c.stars.length; i += 2) {
            float tw = 0.75F + 0.25F * (float) Math.sin(time / 9.0 + i);
            glow((c.stars[i] - 15) * scale, 0, (c.stars[i + 1] - 15) * scale, 0.22F, r, g, b, 0.8F * tw);
        }
        additive(false);
        GL11.glPopMatrix();
    }

    static void additive(boolean on) {
        if (on) {
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE);
            GL11.glDepthMask(false);
            GL11.glDisable(GL11.GL_LIGHTING);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
        } else {
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glDepthMask(true);
            GL11.glEnable(GL11.GL_LIGHTING);
        }
    }
}
