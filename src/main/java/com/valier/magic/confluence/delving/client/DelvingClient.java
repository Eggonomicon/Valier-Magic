package com.valier.magic.confluence.delving.client;

import java.util.Collections;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.renderer.OpenGlHelper;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.StatCollector;
import net.minecraftforge.client.event.MouseEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.event.RenderWorldLastEvent;

import org.lwjgl.opengl.GL11;

import com.valier.magic.confluence.delving.DelvingConfig;
import com.valier.magic.confluence.delving.DelvingJobs;
import com.valier.magic.confluence.delving.DelvingNet;
import com.valier.magic.confluence.delving.DelvingShape;
import com.valier.magic.confluence.delving.ItemDelvingWand;
import com.valier.magic.confluence.delving.ShapeSearch;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Delving Wand on the player's computer (1.6): sneak + mouse wheel changes the shape (the hotbar does not scroll
 * meanwhile); every block the use will take is outlined, faintly through walls and brightly where seen; a label by the
 * hotbar shows the shape, how many blocks go and the charge.
 * <p>
 * The outline is searched again only when the target, face, facing, shape or tier changes (at most every 2 ticks) and
 * once a second otherwise, and only while a wand is held and a block is looked at. It is drawn in one batch of lines
 * after the world.
 */
@SideOnly(Side.CLIENT)
public final class DelvingClient {

    public static final DelvingClient INSTANCE = new DelvingClient();

    private DelvingClient() {}

    private List<int[]> cache = Collections.emptyList();
    private long key = Long.MIN_VALUE, computedAt = -1000; // (not MIN_VALUE: now - computedAt must not overflow)
    private long flashUntil;
    /** Dev client: outline searches run and the blocks in the last one. */
    public static int searches, lastCount;

    @SubscribeEvent
    public void mouse(MouseEvent e) {
        if (e.dwheel == 0) return;
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer p = mc.thePlayer;
        if (p == null || mc.currentScreen != null || !p.isSneaking()) return;
        ItemStack held = p.getHeldItem();
        if (!ItemDelvingWand.is(held)) return;
        e.setCanceled(true);
        step(held, e.dwheel > 0 ? -1 : 1);
    }

    /** Changes the held wand's shape here at once and tells the server. */
    public void step(ItemStack held, int by) {
        DelvingShape next = DelvingShape.byIndex(
            ItemDelvingWand.shape(held)
                .ordinal() + by);
        ItemDelvingWand.setShape(held, next);
        DelvingNet.sendShape(next);
        flashUntil = System.currentTimeMillis() + 1500;
        key = Long.MIN_VALUE;
    }

    /**
     * After the world is drawn (always fired; the block highlight event may be cancelled or replaced by other mods):
     * the outline of what the held wand would take from the block looked at.
     */
    @SubscribeEvent
    public void worldLast(RenderWorldLastEvent e) {
        Minecraft mc = Minecraft.getMinecraft();
        EntityPlayer p = mc.thePlayer;
        MovingObjectPosition t = mc.objectMouseOver;
        if (p == null || t == null || t.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
        ItemStack held = p.getHeldItem();
        if (!ItemDelvingWand.is(held) || !DelvingConfig.enabled) return;
        List<int[]> blocks = outline(p, held, t);
        if (blocks.size() <= 1) return; // the game's own box is enough for one block
        draw(blocks, p, e.partialTicks);
    }

    /** The blocks the use would take now (cached). */
    public List<int[]> outline(EntityPlayer p, ItemStack held, MovingObjectPosition t) {
        int facing = DelvingJobs.facing(p), feet = DelvingJobs.feetY(p), age = ItemDelvingWand.age(held);
        DelvingShape shape = ItemDelvingWand.shape(held);
        long k = ((long) t.blockX * 31 + t.blockY) * 31 + t.blockZ;
        k = (((k * 7 + t.sideHit) * 5 + facing) * 31 + feet) * 17 + shape.ordinal();
        k = k * 16 + age;
        long now = p.worldObj.getTotalWorldTime();
        boolean changed = k != key;
        if (changed && now - computedAt < 2 && now >= computedAt
            || !changed && now - computedAt < 20 && now >= computedAt) return cache; // a moment old at most
        key = k;
        computedAt = now;
        cache = ShapeSearch.find(
            p.worldObj,
            t.blockX,
            t.blockY,
            t.blockZ,
            t.sideHit,
            facing,
            feet,
            shape,
            DelvingConfig.cap(age),
            ItemDelvingWand.harvestLevel(age));
        searches++;
        lastCount = cache.size();
        return cache;
    }

    private static void draw(List<int[]> blocks, EntityPlayer p, float pt) {
        double px = p.lastTickPosX + (p.posX - p.lastTickPosX) * pt,
            py = p.lastTickPosY + (p.posY - p.lastTickPosY) * pt, pz = p.lastTickPosZ + (p.posZ - p.lastTickPosZ) * pt;
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_LINE_BIT | GL11.GL_DEPTH_BUFFER_BIT | GL11.GL_CURRENT_BIT);
        GL11.glEnable(GL11.GL_BLEND);
        OpenGlHelper.glBlendFunc(770, 771, 1, 0);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glDepthMask(false);
        GL11.glLineWidth(2.0F);
        // through walls, faint; then where it can be seen, bright (ember orange)
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glColor4f(1.0F, 0.55F, 0.15F, 0.22F);
        lines(blocks, px, py, pz);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glColor4f(1.0F, 0.72F, 0.25F, 0.85F);
        lines(blocks, px, py, pz);
        GL11.glDepthMask(true);
        GL11.glEnable(GL11.GL_TEXTURE_2D);
        GL11.glPopAttrib();
    }

    private static void lines(List<int[]> blocks, double px, double py, double pz) {
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_LINES);
        double g = 0.003;
        for (int[] b : blocks) {
            double x0 = b[0] - g - px, y0 = b[1] - g - py, z0 = b[2] - g - pz;
            double x1 = b[0] + 1 + g - px, y1 = b[1] + 1 + g - py, z1 = b[2] + 1 + g - pz;
            // bottom square, top square, uprights
            edge(t, x0, y0, z0, x1, y0, z0);
            edge(t, x1, y0, z0, x1, y0, z1);
            edge(t, x1, y0, z1, x0, y0, z1);
            edge(t, x0, y0, z1, x0, y0, z0);
            edge(t, x0, y1, z0, x1, y1, z0);
            edge(t, x1, y1, z0, x1, y1, z1);
            edge(t, x1, y1, z1, x0, y1, z1);
            edge(t, x0, y1, z1, x0, y1, z0);
            edge(t, x0, y0, z0, x0, y1, z0);
            edge(t, x1, y0, z0, x1, y1, z0);
            edge(t, x1, y0, z1, x1, y1, z1);
            edge(t, x0, y0, z1, x0, y1, z1);
        }
        t.draw();
    }

    private static void edge(Tessellator t, double ax, double ay, double az, double bx, double by, double bz) {
        t.addVertex(ax, ay, az);
        t.addVertex(bx, by, bz);
    }

    // ---- the label

    @SubscribeEvent
    public void overlay(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.gameSettings.hideGUI) return;
        ItemStack held = mc.thePlayer.getHeldItem();
        if (!ItemDelvingWand.is(held)) return;
        ScaledResolution res = e.resolution;
        FontRenderer f = mc.fontRenderer;
        int w = res.getScaledWidth(), h = res.getScaledHeight();
        DelvingShape shape = ItemDelvingWand.shape(held);
        int age = ItemDelvingWand.age(held), cap = DelvingConfig.cap(age);
        MovingObjectPosition mop = mc.objectMouseOver;
        boolean onBlock = mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK;
        String count = shape == DelvingShape.SINGLE ? "1"
            : onBlock ? StatCollector.translateToLocalFormatted("valiermagic.delving.hud.count", cache.size(), cap)
                : StatCollector.translateToLocalFormatted("valiermagic.delving.hud.max", cap);
        boolean low = ItemDelvingWand.charge(held) < DelvingConfig.emberPerBlock;
        String line1 = "§6" + shape.displayName();
        String line2 = "§f" + count
            + "§7 · "
            + (low ? "§c" : "§6")
            + StatCollector
                .translateToLocalFormatted("valiermagic.delving.hud.charge", Math.round(ItemDelvingWand.charge(held)));
        // right of the hotbar; moved left if the screen is too narrow for it (large GUI scales)
        int width = Math.max(f.getStringWidth(line1), f.getStringWidth(line2));
        int x = Math.min(w / 2 + 96, w - width - 2), y = h - 21;
        f.drawStringWithShadow(line1, x, y, 0xFFFFFF);
        f.drawStringWithShadow(line2, x, y + 10, 0xFFFFFF);
        if (System.currentTimeMillis() < flashUntil) {
            String s = "§6« " + shape.displayName() + " »";
            f.drawStringWithShadow(s, w / 2 - f.getStringWidth(s) / 2, h / 2 + 12, 0xFFFFFF);
        }
        GL11.glColor4f(1, 1, 1, 1);
    }
}
