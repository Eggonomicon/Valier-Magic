package com.valier.magic.codex.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.valier.magic.codex.Research;
import com.valier.magic.codex.ResearchTab;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Client side of the codex: applies the server's research on the client thread, and draws the research toasts. */
public final class CodexClient {

    private static final RenderItem ITEMS = new RenderItem();
    private static boolean registered;

    public static void register() {
        if (registered) return;
        registered = true;
        CodexClient c = new CodexClient();
        FMLCommonHandler.instance()
            .bus()
            .register(c);
        MinecraftForge.EVENT_BUS.register(c);
    }

    /** Opens the research map, on {@code tabId} (null: the last tab open, or the first). */
    public static void open(String tabId) {
        Minecraft.getMinecraft()
            .displayGuiScreen(new GuiResearchMap(tabId));
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase == TickEvent.Phase.END) ClientResearch.drain();
    }

    static void playToastSound() {
        Minecraft.getMinecraft()
            .getSoundHandler()
            .playSound(PositionedSoundRecord.func_147674_a(new ResourceLocation("random.orb"), 0.6F));
    }

    @SubscribeEvent
    public void overlay(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL) return;
        Research r = ResearchToasts.now(Minecraft.getSystemTime());
        if (r == null) return;
        Minecraft mc = Minecraft.getMinecraft();
        float p = ResearchToasts.progress(Minecraft.getSystemTime());
        // Slides in for the first 10%, out for the last 10%.
        float slide = p < 0.1F ? 1 - p / 0.1F : p > 0.9F ? (p - 0.9F) / 0.1F : 0;
        int w = 160, h = 32, x = e.resolution.getScaledWidth() - w - 4, y = 4 - (int) (slide * (h + 6));
        drawPanel(x, y, w, h, r.tab);
        ResearchTab tab = r.tab;
        int accent = tab == null ? 0xE8C060 : MapStyle.accent(tab.school);
        mc.fontRenderer.drawString(StatCollector.translateToLocal("valiermagic.codex.toast"), x + 28, y + 6, accent);
        mc.fontRenderer.drawString(
            EnumChatFormatting.WHITE
                + mc.fontRenderer.trimStringToWidth(StatCollector.translateToLocal(r.titleKey), w - 32),
            x + 28,
            y + 18,
            0xFFFFFF);
        if (r.icon != null) {
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            RenderHelper.enableGUIStandardItemLighting();
            ITEMS.renderItemAndEffectIntoGUI(mc.fontRenderer, mc.getTextureManager(), r.icon, x + 8, y + 8);
            RenderHelper.disableStandardItemLighting();
            GL11.glDisable(GL11.GL_LIGHTING);
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    /** A dark panel with a thin border in the school's colour. */
    static void drawPanel(int x, int y, int w, int h, ResearchTab tab) {
        int accent = tab == null ? 0xE8C060 : MapStyle.accent(tab.school);
        Gui.drawRect(x, y, x + w, y + h, 0xE0101420);
        Gui.drawRect(x, y, x + w, y + 1, 0xFF000000 | accent);
        Gui.drawRect(x, y + h - 1, x + w, y + h, 0xFF000000 | accent);
        Gui.drawRect(x, y, x + 1, y + h, 0xFF000000 | accent);
        Gui.drawRect(x + w - 1, y, x + w, y + h, 0xFF000000 | accent);
    }
}
