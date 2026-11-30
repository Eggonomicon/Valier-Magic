package com.valier.magic.boon.client;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.StatCollector;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.common.MinecraftForge;

import org.lwjgl.opengl.GL11;

import com.valier.magic.boon.BoonType;
import com.valier.magic.boon.Boons;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The client's copy of the player's boons, counted down each client tick between server updates, and drawn as a row of
 * small icons in the top right corner (level and time left under each). Hidden with the HUD (F1) and in the debug
 * screen.
 */
public final class BoonHud extends Gui {

    /** id -> {level, ticks} */
    private static final Map<String, int[]> BOONS = new LinkedHashMap<>();
    private static final Map<String, ResourceLocation> ICONS = new LinkedHashMap<>();
    /** Width of one boon on the HUD: room for "59:59" under its icon. */
    private static final int STEP = 30;

    private BoonHud() {}

    public static void register() {
        BoonHud h = new BoonHud();
        MinecraftForge.EVENT_BUS.register(h);
        FMLCommonHandler.instance()
            .bus()
            .register(h);
    }

    public static void receive(Map<String, int[]> boons) {
        Minecraft.getMinecraft()
            .func_152344_a(() -> { // on the client thread
                BOONS.clear();
                BOONS.putAll(boons);
            });
    }

    public static int level(String id) {
        int[] b = BOONS.get(id);
        return b == null ? 0 : b[0];
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END || BOONS.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.theWorld == null) {
            BOONS.clear();
            return;
        }
        if (mc.isGamePaused()) return;
        BOONS.values()
            .removeIf(b -> --b[1] <= 0);
    }

    @SubscribeEvent
    public void overlay(RenderGameOverlayEvent.Post e) {
        if (e.type != RenderGameOverlayEvent.ElementType.ALL || BOONS.isEmpty()) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.gameSettings.showDebugInfo || mc.gameSettings.hideGUI) return;
        FontRenderer f = mc.fontRenderer;
        int w = e.resolution.getScaledWidth(), x = w - 4 - STEP * BOONS.size(), y = 4;
        GL11.glEnable(GL11.GL_BLEND);
        for (Map.Entry<String, int[]> b : BOONS.entrySet()) {
            BoonType t = Boons.type(b.getKey());
            if (t != null) {
                GL11.glColor4f(1, 1, 1, 1);
                mc.renderEngine.bindTexture(
                    ICONS.computeIfAbsent(
                        t.icon,
                        n -> new ResourceLocation("valiermagic", "textures/boons/" + n + ".png")));
                func_146110_a(x + (STEP - 16) / 2, y, 0, 0, 16, 16, 16, 16);
                int lv = b.getValue()[0];
                if (lv > 1) f.drawStringWithShadow(
                    roman(lv),
                    x + (STEP + 16) / 2 + 1 - f.getStringWidth(roman(lv)),
                    y + 9,
                    t.colour);
                String time = time(b.getValue()[1]);
                f.drawStringWithShadow(time, x + STEP / 2 - f.getStringWidth(time) / 2, y + 18, 0xFFFFFF);
            }
            x += STEP;
        }
        GL11.glColor4f(1, 1, 1, 1);
    }

    static String time(int ticks) {
        int s = ticks / 20;
        return s >= 60 ? (s / 60) + ":" + String.format("%02d", s % 60) : s + "s";
    }

    static String roman(int n) {
        String[] r = { "", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X" };
        return n >= 0 && n < r.length ? r[n] : String.valueOf(n);
    }

    /** Its name for tooltips. */
    public static String name(BoonType t) {
        return StatCollector.translateToLocal(t.nameKey());
    }
}
