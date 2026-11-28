package com.valier.magic.embers.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.client.event.RenderGameOverlayEvent;

import org.lwjgl.opengl.GL11;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.block.BlockEmberDial;
import com.valier.magic.embers.world.EmberDensity;
import com.valier.magic.energy.ember.IEmberStorage;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * On-screen helpers: the Atmospheric Gauge's needle (165 + 210 x density degrees, as in Embers) while it is held, and
 * an
 * Ember Dial's reading when you look at one.
 */
public class EmbersHud extends Gui {

    private static final ResourceLocation OVERLAY = new ResourceLocation(
        "valiermagic",
        "textures/gui/embers/ember_meter_overlay.png");
    private static final ResourceLocation POINTER = new ResourceLocation(
        "valiermagic",
        "textures/gui/embers/ember_meter_pointer.png");

    @SubscribeEvent
    public void onOverlay(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.thePlayer == null || mc.theWorld == null) return;
        ScaledResolution res = e.resolution;
        int cx = res.getScaledWidth() / 2, cy = res.getScaledHeight() / 2;
        ItemStack held = mc.thePlayer.getHeldItem();
        if (held != null && held.getItem() == Content.emberDetector) {
            float d = EmberDensity
                .get(mc.theWorld, (int) Math.floor(mc.thePlayer.posX), (int) Math.floor(mc.thePlayer.posZ));
            int x = cx - 16, y = cy + 16;
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glColor4f(1, 1, 1, 1);
            mc.renderEngine.bindTexture(OVERLAY);
            func_146110_a(x, y, 0, 0, 32, 32, 32, 32);
            mc.renderEngine.bindTexture(POINTER);
            GL11.glPushMatrix();
            GL11.glTranslatef(x + 16, y + 16, 0);
            GL11.glRotatef(165f + 210f * d, 0, 0, 1);
            func_146110_a(-2, -2, 0, 0, 16, 16, 16, 16);
            GL11.glPopMatrix();
        }
        MovingObjectPosition mop = mc.objectMouseOver;
        if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
            && mc.theWorld.getBlock(mop.blockX, mop.blockY, mop.blockZ) == Content.emberDial) {
            IEmberStorage s = BlockEmberDial.target(mc.theWorld, mop.blockX, mop.blockY, mop.blockZ);
            String text = s == null ? StatCollector.translateToLocal("valiermagic.embers.dial.none")
                : StatCollector.translateToLocalFormatted(
                    "valiermagic.embers.dial.ember",
                    String.format("%.0f", s.getEmber()),
                    String.format("%.0f", s.getEmberCapacity()));
            mc.fontRenderer.drawStringWithShadow(text, cx - mc.fontRenderer.getStringWidth(text) / 2, cy + 8, 0xFFAA40);
        }
    }
}
