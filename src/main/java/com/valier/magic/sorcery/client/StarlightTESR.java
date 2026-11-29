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
 * The live parts of the Starlight machines, client side only: floating, turning crystals over the altars and the
 * network's cradles, a soft glow while they hold starlight, a starlight beam to the sky while a collector gathers, and
 * over a working Celestial altar a constellation drawn in the air. Driven by the tile's render state
 * ({@link StarModel}: holding starlight, working, sending), which the server sends only when it changes. Nothing here
 * ticks; Minecraft culls it by distance (64 blocks) and by the tile's render box.
 */
public class StarlightTESR extends TileEntitySpecialRenderer {

    static final ResourceLocation CRYSTAL = new ResourceLocation("valiermagic", "textures/models/sorcery/crystal.png"),
        CRYSTAL_CEL = new ResourceLocation("valiermagic", "textures/models/sorcery/crystal_celestial.png"),
        GLOW = new ResourceLocation("valiermagic", "textures/models/sorcery/glow.png");

    @Override
    public void renderTileEntityAt(TileEntity te, double x, double y, double z, float partial) {
        if (te.getWorldObj() == null) return;
        float time = te.getWorldObj()
            .getTotalWorldTime() + partial
            + ((te.xCoord * 31 + te.zCoord * 17) & 255);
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
            basin(w.clientState, w.clientItem, time, 2.5F / 16, 9F / 16, 2.5F / 16, 0.62F);
        } else if (te instanceof com.valier.magic.sorcery.machine.TileCrystalPool) {
            com.valier.magic.sorcery.machine.TileCrystalPool p = (com.valier.magic.sorcery.machine.TileCrystalPool) te;
            basin(p.clientState, p.clientItem, time, 2.5F / 16, 7F / 16, 1.5F / 16, 0.3F);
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
        float spin = time * (working ? 6F : 1.5F);
        float bob = (float) Math.sin(time / 18.0) * 0.03F;
        float size = tier == 3 ? 0.17F : tier == 2 ? 0.14F : 0.11F;
        float top = tier == 1 ? 0.875F : 0.875F;
        if (tier == 2) // a small crystal on each corner post
            for (int i = 0; i < 4; i++) {
                float cx = (i & 1) == 0 ? -0.4375F : 0.4375F, cz = (i & 2) == 0 ? -0.4375F : 0.4375F;
                crystal(CRYSTAL, cx, 1.1F, cz, 0.05F, spin * 0.5F + i * 30, 0.75F, 0.85F, 1F, lit);
                if (lit) glow(cx, 1.12F, cz, 0.16F, 0.6F, 0.8F, 1F, 0.35F);
            }
        float cy = top + 0.35F + bob;
        crystal(tier == 3 ? CRYSTAL_CEL : CRYSTAL, 0, cy, 0, size, spin, 1F, 1F, 1F, lit);
        if (lit) glow(
            0,
            cy,
            0,
            working ? 0.9F : 0.55F,
            tier == 3 ? 0.8F : 0.55F,
            tier == 3 ? 0.6F : 0.75F,
            1F,
            working ? 0.55F : 0.3F);
        if (tier == 3 && lit) { // three small crystals circling the focus
            for (int i = 0; i < 3; i++) {
                double a = Math.toRadians(time * 2.0 + i * 120);
                float ox = (float) (Math.cos(a) * 0.42), oz = (float) (Math.sin(a) * 0.42);
                crystal(CRYSTAL, ox, cy - 0.05F, oz, 0.05F, spin, 0.9F, 0.9F, 1F, true);
            }
        }
        if (tier == 3 && working) {
            constellation(time, 1.9F, ((t.xCoord * 7 + t.zCoord * 13) & 0x7FFFFFFF) % Constellations.ALL.size());
            if ((s & StarModel.SPECIAL) != 0) beam(cy, 3.0F, 1F, 0.75F, 0.45F, 0.35F); // the Eternal step: ember-gold
        }
    }

    // ---- the network

    void node(TileStarlightNode n, float time) {
        int s = n.clientState;
        boolean lit = (s & StarModel.LIT) != 0, gathering = (s & StarModel.WORKING) != 0;
        float spin = time * (gathering ? 3F : 1.2F);
        float bob = (float) Math.sin(time / 20.0) * 0.04F;
        if (n instanceof TileCelestialArray) {
            float cy = 0.95F + bob;
            crystal(CRYSTAL_CEL, 0, cy, 0, 0.22F, spin, 1F, 1F, 1F, lit);
            for (int i = 0; i < 2; i++) { // the two collectors' crystals, circling it
                double a = Math.toRadians(time * 1.5 + i * 180);
                crystal(
                    CRYSTAL,
                    (float) Math.cos(a) * 0.55F,
                    cy - 0.1F,
                    (float) Math.sin(a) * 0.55F,
                    0.1F,
                    -spin,
                    1F,
                    1F,
                    1F,
                    lit);
            }
            if (lit) glow(0, cy, 0, 1.2F, 0.75F, 0.6F, 1F, 0.45F);
            if (gathering) beam(cy, 6F, 0.7F, 0.65F, 1F, 0.5F);
        } else if (n instanceof TileStarlightCollector) {
            float cy = 0.9F + bob;
            crystal(CRYSTAL, 0, cy, 0, 0.16F, spin, 1F, 1F, 1F, lit);
            if (lit) glow(0, cy, 0, 0.85F, 0.55F, 0.75F, 1F, 0.4F);
            if (gathering) beam(cy, 5F, 0.6F, 0.8F, 1F, 0.45F);
        } else if (n instanceof TileStarlightRelay) {
            float cy = 0.72F + bob * 0.6F;
            crystal(CRYSTAL, 0, cy, 0, 0.09F, spin, 0.9F, 0.95F, 1F, lit);
            if (lit) glow(0, cy, 0, 0.5F, 0.55F, 0.75F, 1F, (s & StarModel.SENDING) != 0 ? 0.45F : 0.25F);
        }
    }

    // ---- batch (b): attunement, rituals, the basins

    void attunement(com.valier.magic.sorcery.machine.TileAttunementAltar a, float time) {
        int s = a.clientState;
        boolean lit = (s & StarModel.LIT) != 0, working = (s & StarModel.WORKING) != 0;
        boolean nexus = a instanceof com.valier.magic.sorcery.machine.TileAstralNexus;
        float bob = (float) Math.sin(time / 16.0) * 0.03F;
        if (a.clientItem != null) {
            item(a.clientItem, 0, 0.95F + bob, 0, time * (working ? 5F : 1.5F), 0.85F);
            if (lit) glow(0, 1.0F + bob, 0, working ? 0.9F : 0.5F, 1F, 0.75F, 0.5F, working ? 0.5F : 0.25F);
        }
        int c = StarModel.constellation(s);
        if (working && c >= 0) constellation(time, 1.7F, c);
        if (nexus && lit) { // all sixteen constellations, a ring of small stars
            for (int i = 0; i < 16; i++) {
                double ang = Math.toRadians(time * 0.8 + i * 22.5);
                Constellation k = Constellations.ALL.get(i);
                glow(
                    (float) Math.cos(ang) * 0.62F,
                    1.25F,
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
        item(p.clientItem, 0, 1.0F + bob, 0, time * (working ? 3F : 1F), 1.0F);
        int c = StarModel.constellation(s);
        if (lit) glow(0, 1.05F + bob, 0, working ? 0.8F : 0.45F, 0.7F, 0.8F, 1F, working ? 0.45F : 0.22F);
        if (working && c >= 0) {
            GL11.glPushMatrix();
            GL11.glScalef(0.75F, 0.75F, 0.75F);
            constellation(time, 2.1F, c);
            GL11.glPopMatrix();
        }
    }

    /**
     * A basin of liquid starlight: the surface at its fill level between y0 and y1, {@code inset} from the sides,
     * glowing; the catalyst or crystal floats in it ({@code itemY} high).
     */
    void basin(int s, net.minecraft.item.ItemStack held, float time, float y0, float y1, float inset, float itemY) {
        int level = StarModel.level(s);
        boolean working = (s & StarModel.WORKING) != 0;
        if (level > 0 && com.valier.magic.sorcery.fluid.SorceryFluids.liquidStarlight != null) {
            net.minecraft.util.IIcon icon = com.valier.magic.sorcery.fluid.SorceryFluids.liquidStarlight.getStillIcon();
            if (icon != null) {
                bindTexture(net.minecraft.client.renderer.texture.TextureMap.locationBlocksTexture);
                float h = y0 + (y1 - y0) * level / 15F, a = -0.5F + inset, b = 0.5F - inset;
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

    /** A crystal over the generator, bigger each age, with a small star circling it for each grade. */
    void generator(com.valier.magic.sorcery.machine.TileStarlightGenerator g, float time) {
        int s = g.clientState, tier = Math.max(0, Math.min(12, g.getBlockMetadata()));
        boolean lit = (s & StarModel.LIT) != 0, sending = (s & StarModel.WORKING) != 0;
        float bob = (float) Math.sin(time / 17.0) * 0.025F;
        float cy = 0.98F + tier * 0.012F + bob, size = 0.06F + tier * 0.009F;
        crystal(tier >= 9 ? CRYSTAL_CEL : CRYSTAL, 0, cy, 0, size, time * (sending ? 5F : 1.2F), 1F, 1F, 1F, lit);
        if (lit) glow(0, cy, 0, 0.4F + tier * 0.05F, 0.6F, 0.75F, 1F, sending ? 0.5F : 0.25F);
        int stars = 1 + tier / 3;
        if (lit) for (int i = 0; i < stars; i++) {
            double a = Math.toRadians(time * 2.5 + i * 360.0 / stars);
            glow((float) Math.cos(a) * 0.3F, cy - 0.05F, (float) Math.sin(a) * 0.3F, 0.12F, 0.8F, 0.85F, 1F, 0.8F);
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
        float radius = worlds ? 0.55F : 0.42F;
        for (int ring = 0; ring < (worlds ? 2 : 1); ring++) for (int i = 0; i < n; i++) {
            double a = Math.toRadians((ring == 0 ? time : -time) * 1.6 + i * 360.0 / n);
            glow(
                (float) Math.cos(a) * radius,
                1.08F + ring * 0.25F,
                (float) Math.sin(a) * radius,
                0.14F,
                r,
                gr,
                b,
                lit ? 0.8F : 0.3F);
        }
        if (lit && worlds) beam(1.05F, 2.5F, r, gr, b, 0.35F);
    }

    /** Liquid starlight turning in the engine's glass, and a glow while it sends power. */
    void engine(com.valier.magic.sorcery.machine.TileCelestialEngine e, float time) {
        int s = e.clientState, level = StarModel.level(s);
        if (level <= 0 || com.valier.magic.sorcery.fluid.SorceryFluids.liquidStarlight == null) return;
        net.minecraft.util.IIcon icon = com.valier.magic.sorcery.fluid.SorceryFluids.liquidStarlight.getStillIcon();
        if (icon == null) return;
        bindTexture(net.minecraft.client.renderer.texture.TextureMap.locationBlocksTexture);
        float top = 3.2F / 16 + (9.6F / 16) * level / 15F, a = -0.3F, b = 0.3F;
        GL11.glPushMatrix();
        GL11.glRotatef(time * 1.5F, 0, 1, 0);
        GL11.glDisable(GL11.GL_LIGHTING);
        float lx = OpenGlHelper.lastBrightnessX, ly = OpenGlHelper.lastBrightnessY;
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_F(1F, 1F, 1F, 1F);
        float u0 = icon.getMinU(), u1 = icon.getMaxU(), v0 = icon.getMinV(), v1 = icon.getMaxV();
        float y0 = 3.2F / 16;
        t.addVertexWithUV(a, top, b, u0, v1);
        t.addVertexWithUV(b, top, b, u1, v1);
        t.addVertexWithUV(b, top, a, u1, v0);
        t.addVertexWithUV(a, top, a, u0, v0);
        for (int k = 0; k < 4; k++) { // the column's sides, seen through the glass
            float[][] q = { { a, a, b, a }, { b, a, b, b }, { b, b, a, b }, { a, b, a, a } };
            float[] c = q[k];
            t.addVertexWithUV(c[0], y0, c[1], u0, v1);
            t.addVertexWithUV(c[2], y0, c[3], u1, v1);
            t.addVertexWithUV(c[2], top, c[3], u1, v0);
            t.addVertexWithUV(c[0], top, c[1], u0, v0);
        }
        t.draw();
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lx, ly);
        GL11.glEnable(GL11.GL_LIGHTING);
        GL11.glPopMatrix();
        if ((s & StarModel.WORKING) != 0) glow(0, 0.55F, 0, 1.3F, 0.7F, 0.6F, 1F, 0.45F);
    }

    /** An armillary of three rings of stars turning over the Ward while it is warm. */
    void ward(int s, float time) {
        boolean warm = (s & StarModel.WORKING) != 0;
        if ((s & StarModel.LIT) == 0 && !warm) return;
        GL11.glPushMatrix();
        GL11.glTranslatef(0, 1.05F, 0);
        for (int ring = 0; ring < 3; ring++) {
            GL11.glPushMatrix();
            GL11.glRotatef(time * (0.6F + ring * 0.4F), 0, 1, 0);
            GL11.glRotatef(ring * 60F, 1, 0, 0);
            for (int i = 0; i < 12; i++) {
                double a = Math.toRadians(i * 30.0 + time * (ring + 1));
                glow(
                    (float) Math.cos(a) * 0.4F,
                    0,
                    (float) Math.sin(a) * 0.4F,
                    0.1F,
                    0.7F,
                    0.8F,
                    1F,
                    warm ? 0.85F : 0.3F);
            }
            GL11.glPopMatrix();
        }
        GL11.glPopMatrix();
        if (warm) glow(0, 1.05F, 0, 0.7F, 0.55F, 0.65F, 1F, 0.35F);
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

    /**
     * A six-sided bipyramid crystal of half-width {@code r} centred at (x, y, z), turned {@code angle} degrees, tinted;
     * full bright while {@code lit}, else lit by the world and greyed.
     */
    void crystal(ResourceLocation tex, float x, float y, float z, float r, float angle, float cr, float cg, float cb,
        boolean lit) {
        bindTexture(tex);
        GL11.glPushMatrix();
        GL11.glTranslatef(x, y, z);
        GL11.glRotatef(angle, 0, 1, 0);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glDisable(GL11.GL_CULL_FACE);
        float lx = OpenGlHelper.lastBrightnessX, ly = OpenGlHelper.lastBrightnessY;
        if (lit) {
            GL11.glDisable(GL11.GL_LIGHTING);
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 240F, 240F);
        }
        float k = lit ? 1F : 0.55F;
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_TRIANGLES);
        t.setColorRGBA_F(cr * k, cg * k, cb * k, lit ? 0.92F : 0.85F);
        float h = r * 2.2F, d = r * 1.2F;
        for (int i = 0; i < 6; i++) {
            double a0 = Math.PI / 3 * i, a1 = Math.PI / 3 * (i + 1);
            double x0 = Math.cos(a0) * r, z0 = Math.sin(a0) * r, x1 = Math.cos(a1) * r, z1 = Math.sin(a1) * r;
            float u0 = i / 6F, u1 = (i + 1) / 6F;
            t.addVertexWithUV(0, h, 0, (u0 + u1) / 2, 0);
            t.addVertexWithUV(x1, 0, z1, u1, 0.6);
            t.addVertexWithUV(x0, 0, z0, u0, 0.6);
            t.addVertexWithUV(0, -d, 0, (u0 + u1) / 2, 1);
            t.addVertexWithUV(x0, 0, z0, u0, 0.6);
            t.addVertexWithUV(x1, 0, z1, u1, 0.6);
        }
        t.draw();
        if (lit) {
            OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, lx, ly);
            GL11.glEnable(GL11.GL_LIGHTING);
        }
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPopMatrix();
    }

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
