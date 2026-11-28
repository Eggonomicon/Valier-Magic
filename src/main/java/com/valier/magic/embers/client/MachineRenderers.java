package com.valier.magic.embers.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.renderer.entity.RenderManager;
import net.minecraft.client.renderer.texture.TextureMap;
import net.minecraft.client.renderer.tileentity.TileEntitySpecialRenderer;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;

import org.lwjgl.opengl.GL11;

import com.valier.magic.embers.block.BlockModelBase;
import com.valier.magic.embers.tile.TileBin;
import com.valier.magic.embers.tile.TileBore;
import com.valier.magic.embers.tile.TileMelterTop;
import com.valier.magic.embers.tile.TileStampBase;
import com.valier.magic.embers.tile.TileStamper;

/** The moving and changing parts: Bore blades, the Stamper's arm, and the items and molten metal in machines. */
public final class MachineRenderers {

    private MachineRenderers() {}

    /** A box with per-face UVs (u0, v0, u1, v1 in 0..1; faces down, up, north, south, west, east). */
    static void box(Tessellator t, double x0, double y0, double z0, double x1, double y1, double z1, float[][] uv) {
        float[] f;
        f = uv[0];
        t.setNormal(0, -1, 0);
        t.addVertexWithUV(x0, y0, z1, f[0], f[3]);
        t.addVertexWithUV(x0, y0, z0, f[0], f[1]);
        t.addVertexWithUV(x1, y0, z0, f[2], f[1]);
        t.addVertexWithUV(x1, y0, z1, f[2], f[3]);
        f = uv[1];
        t.setNormal(0, 1, 0);
        t.addVertexWithUV(x0, y1, z0, f[0], f[1]);
        t.addVertexWithUV(x0, y1, z1, f[0], f[3]);
        t.addVertexWithUV(x1, y1, z1, f[2], f[3]);
        t.addVertexWithUV(x1, y1, z0, f[2], f[1]);
        f = uv[2];
        t.setNormal(0, 0, -1);
        t.addVertexWithUV(x1, y1, z0, f[0], f[1]);
        t.addVertexWithUV(x1, y0, z0, f[0], f[3]);
        t.addVertexWithUV(x0, y0, z0, f[2], f[3]);
        t.addVertexWithUV(x0, y1, z0, f[2], f[1]);
        f = uv[3];
        t.setNormal(0, 0, 1);
        t.addVertexWithUV(x0, y1, z1, f[0], f[1]);
        t.addVertexWithUV(x0, y0, z1, f[0], f[3]);
        t.addVertexWithUV(x1, y0, z1, f[2], f[3]);
        t.addVertexWithUV(x1, y1, z1, f[2], f[1]);
        f = uv[4];
        t.setNormal(-1, 0, 0);
        t.addVertexWithUV(x0, y1, z0, f[0], f[1]);
        t.addVertexWithUV(x0, y0, z0, f[0], f[3]);
        t.addVertexWithUV(x0, y0, z1, f[2], f[3]);
        t.addVertexWithUV(x0, y1, z1, f[2], f[1]);
        f = uv[5];
        t.setNormal(1, 0, 0);
        t.addVertexWithUV(x1, y1, z1, f[0], f[1]);
        t.addVertexWithUV(x1, y0, z1, f[0], f[3]);
        t.addVertexWithUV(x1, y0, z0, f[2], f[3]);
        t.addVertexWithUV(x1, y1, z0, f[2], f[1]);
    }

    static float[] px(float u0, float v0, float u1, float v1, float size) {
        return new float[] { u0 / size, v0 / size, u1 / size, v1 / size };
    }

    /** Ember Bore: five spinning blades below the machine, on poles (Embers' TileEntityEmberBoreRenderer). */
    public static final class Bore extends TileEntitySpecialRenderer {

        private static final ResourceLocation TEX = new ResourceLocation(
            "valiermagic",
            "textures/blocks/embers/bore_blade.png");
        private static final float[][] BLADE = { px(0, 32, 32, 36, 64), px(0, 32, 32, 36, 64), px(32, 0, 36, 32, 64),
            px(32, 0, 36, 32, 64), px(0, 0, 32, 32, 64), px(0, 0, 32, 32, 64) };
        private static final float[][] POLE = { px(32, 32, 36, 36, 64), px(32, 32, 36, 36, 64), px(36, 0, 40, 16, 64),
            px(36, 0, 40, 16, 64), px(36, 0, 40, 16, 64), px(36, 0, 40, 16, 64) };

        @Override
        public void renderTileEntityAt(TileEntity te, double x, double y, double z, float pt) {
            if (!(te instanceof TileBore bore)) return;
            bindTexture(TEX);
            Tessellator t = Tessellator.instance;
            float angle = bore.lastAngle + (bore.angle - bore.lastAngle) * pt;
            GL11.glDisable(GL11.GL_CULL_FACE);
            for (int i = 0; i < 5; i++) {
                GL11.glPushMatrix();
                GL11.glTranslated(x - 0.5 + 0.5 * i, y - 0.5, z + 0.5);
                GL11.glRotatef(angle + 72f * i, 1, 0, 0);
                t.startDrawingQuads();
                box(t, -0.125, -1, -1, 0.125, 1, 1, BLADE);
                t.draw();
                GL11.glPopMatrix();
            }
            for (int i = 0; i < 6; i++) {
                GL11.glPushMatrix();
                GL11.glTranslated(x - 0.75 + 0.5 * i, y - 0.625, z + 0.5);
                t.startDrawingQuads();
                box(t, -0.125, 0, -0.125, 0.125, 1, 0.125, POLE);
                t.draw();
                GL11.glPopMatrix();
            }
            GL11.glEnable(GL11.GL_CULL_FACE);
        }
    }

    /** Stamper: the stamp head shoots one block out when it stamps, and slides back. */
    public static final class Stamper extends TileEntitySpecialRenderer {

        private static final ResourceLocation TEX = new ResourceLocation(
            "valiermagic",
            "textures/blocks/embers/stamp_top.png");
        private static final float[][] HEAD = { px(0, 0, 32, 32, 32), px(0, 0, 32, 32, 32), px(0, 0, 32, 8, 32),
            px(0, 0, 32, 8, 32), px(0, 0, 32, 8, 32), px(0, 0, 32, 8, 32) };

        @Override
        public void renderTileEntityAt(TileEntity te, double x, double y, double z, float pt) {
            if (!(te instanceof TileStamper s)) return;
            float mag = s.powered ? s.prevPowered ? 1 : pt : s.prevPowered ? 1 - pt : 0;
            int[] d = BlockModelBase.DIRS[te.getBlockMetadata() % 6];
            bindTexture(TEX);
            Tessellator t = Tessellator.instance;
            GL11.glPushMatrix();
            GL11.glTranslated(x + 0.5 + d[0] * (0.5 + mag), y + 0.5 + d[1] * (0.5 + mag), z + 0.5 + d[2] * (0.5 + mag));
            t.startDrawingQuads();
            double h = 0.125, w = 0.375;
            if (d[1] != 0) box(t, -w, -h, -w, w, h, w, HEAD);
            else if (d[0] != 0) box(t, -h, -w, -w, h, w, w, HEAD);
            else box(t, -w, -w, -h, w, w, h, HEAD);
            t.draw();
            GL11.glPopMatrix();
        }
    }

    /** The item and molten metal in a Melter top, Stamp Base or Bin. */
    public static final class Contents extends TileEntitySpecialRenderer {

        private EntityItem ghost;

        @Override
        public void renderTileEntityAt(TileEntity te, double x, double y, double z, float pt) {
            ItemStack item = null;
            FluidTank tank = null;
            double fy0 = 0.25, fy1 = 0.875, inset = 0.1875;
            if (te instanceof TileMelterTop m) {
                item = m.getStackInSlot(0);
                tank = m.tank;
            } else if (te instanceof TileStampBase b) {
                item = b.getStackInSlot(0);
                tank = b.tank;
                fy0 = 0.75;
                fy1 = 0.9375;
                inset = 0.125;
            } else if (te instanceof TileBin b) item = b.getStackInSlot(0);
            if (tank != null && tank.getFluid() != null && tank.getFluidAmount() > 0)
                renderFluid(tank, x, y, z, fy0, fy1, inset);
            if (item != null) renderItem(te, item, x, y, z);
        }

        private void renderFluid(FluidTank tank, double x, double y, double z, double y0, double y1, double inset) {
            FluidStack f = tank.getFluid();
            IIcon icon = f.getFluid()
                .getStillIcon();
            if (icon == null) icon = f.getFluid()
                .getIcon();
            if (icon == null) return;
            bindTexture(TextureMap.locationBlocksTexture);
            double h = y0 + (y1 - y0) * Math.min(1, tank.getFluidAmount() / (double) tank.getCapacity());
            int c = f.getFluid()
                .getColor(f);
            Tessellator t = Tessellator.instance;
            GL11.glPushMatrix();
            GL11.glTranslated(x, y, z);
            GL11.glDisable(GL11.GL_LIGHTING);
            t.startDrawingQuads();
            t.setBrightness(0xF000F0);
            t.setColorOpaque_I(c & 0xFFFFFF);
            double a = inset, b = 1 - inset;
            t.addVertexWithUV(a, h, a, icon.getMinU(), icon.getMinV());
            t.addVertexWithUV(a, h, b, icon.getMinU(), icon.getMaxV());
            t.addVertexWithUV(b, h, b, icon.getMaxU(), icon.getMaxV());
            t.addVertexWithUV(b, h, a, icon.getMaxU(), icon.getMinV());
            t.draw();
            GL11.glEnable(GL11.GL_LIGHTING);
            GL11.glPopMatrix();
        }

        private void renderItem(TileEntity te, ItemStack item, double x, double y, double z) {
            if (ghost == null || ghost.worldObj != te.getWorldObj()) ghost = new EntityItem(te.getWorldObj());
            ghost.setEntityItemStack(item.copy());
            ghost.getEntityItem().stackSize = 1;
            ghost.hoverStart = 0;
            GL11.glPushMatrix();
            GL11.glTranslated(x + 0.5, y + 0.5, z + 0.5);
            GL11.glRotatef((Minecraft.getMinecraft().theWorld.getTotalWorldTime() % 360) * 2f, 0, 1, 0);
            RenderItem.renderInFrame = true;
            RenderHelper.enableStandardItemLighting();
            RenderManager.instance.renderEntityWithPosYaw(ghost, 0, 0, 0, 0, 0);
            RenderItem.renderInFrame = false;
            GL11.glPopMatrix();
        }
    }
}
