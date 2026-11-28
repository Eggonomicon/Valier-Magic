package com.valier.magic.sorcery.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

import com.valier.magic.sorcery.SorceryGui;
import com.valier.magic.sorcery.ValierSorcery;
import com.valier.magic.sorcery.codex.Knowledge;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code gradlew runClient -PvalierDevClient} ({@code -Dvaliersorcery.devclient=true}): a scripted real client that
 * opens a fresh flat creative world, lets {@link DevScene} build a small Sorcery scene at midnight, takes screenshots
 * (into the client's {@code screenshots} folder) and quits:
 * <ol>
 * <li>{@code sorcery-1-night-sky.png}: looking up into tonight's sky with its constellations;</li>
 * <li>{@code sorcery-2-blocks.png}: the Luminous Crafting Table, marble shapes and both ores;</li>
 * <li>{@code sorcery-3-table-menu.png}: the table's menu with the parchment pattern and its starlight gauge;</li>
 * <li>{@code sorcery-4-tome.png}: the Astral Tome open on Discovery;</li>
 * <li>{@code sorcery-5-creative-tab.png}: every Valier Sorcery block and item.</li>
 * </ol>
 * Each step logs a {@code [DevClient]} line. The same pattern as Valier Tweaks' dev client.
 */
public final class DevClient {

    public static final boolean ENABLED = Boolean.getBoolean("valiersorcery.devclient");
    static final String WORLD = "valiersorcery-devclient";

    private boolean launched, quitting, closing;
    private int shots, ticks;

    public static void register() {
        FMLCommonHandler.instance()
            .bus()
            .register(new DevClient());
        FMLCommonHandler.instance()
            .bus()
            .register(new DevScene());
    }

    static boolean titleScreen(Minecraft mc) {
        return mc.currentScreen instanceof GuiMainMenu || mc.theWorld == null && mc.currentScreen != null
            && mc.currentScreen.getClass()
                .getName()
                .toLowerCase()
                .contains("mainmenu");
    }

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (quitting) {
            if (!closing && mc.theWorld == null && !mc.isIntegratedServerRunning()) {
                closing = true;
                log("done, " + shots + " screenshots");
                mc.shutdown();
            }
            return;
        }
        if (!launched) {
            if (titleScreen(mc)) {
                launched = true;
                mc.gameSettings.pauseOnLostFocus = false;
                mc.gameSettings.showInventoryAchievementHint = false; // no tutorial toast in the shots
                mc.getSaveLoader()
                    .deleteWorldDirectory(WORLD);
                WorldSettings s = new WorldSettings(0L, WorldSettings.GameType.CREATIVE, false, false, WorldType.FLAT);
                s.enableCommands();
                mc.launchIntegratedServer(WORLD, WORLD, s);
                log("world launched");
            }
            return;
        }
        if (++ticks > 20 * 60 * 3) {
            log("timed out after " + shots + " screenshots");
            mc.shutdown();
            return;
        }
        if (mc.thePlayer == null || mc.theWorld == null || !DevScene.built) return;
        int t = DevScene.tick;
        boolean scenery = t < 140;
        if (scenery && (mc.currentScreen instanceof GuiIngameMenu || mc.currentScreen instanceof GuiChat))
            mc.displayGuiScreen(null);
        mc.gameSettings.hideGUI = scenery;
        mc.thePlayer.capabilities.isFlying = true;
        double x = DevScene.x, y = DevScene.y, z = DevScene.z;
        if (t < 80) camera(mc, x + 0.5, y + 2.6, z - 6, 0F, -62F); // up into the night sky, facing south
        else if (t < 140) camera(mc, x + 0.5, y + 2.4, z - 4.5, 0F, 28F); // the scene
        else camera(mc, x + 0.5, y + 1.6, z - 2.0, 0F, 35F); // at the table
        if (shots == 0 && t >= 70) {
            log(
                "sky: starlit " + ClientProxy.starlit
                    + ", sky dim "
                    + ClientProxy.skyDim
                    + ", renderer "
                    + mc.theWorld.provider.getSkyRenderer()
                    + ", constellations drawn last frame "
                    + SorcerySkyRenderer.lastDrawn);
            shot(mc, "sorcery-1-night-sky.png");
        }
        if (shots == 1 && t >= 130) shot(mc, "sorcery-2-blocks.png");
        if (shots == 2 && t >= 150 && t < 152 && !(mc.currentScreen instanceof GuiLuminousTable)) {
            org.lwjgl.input.Mouse.setCursorPosition(mc.displayWidth - 20, 20); // no tooltip in the shot
            DevScene.openTable = true; // the server opens it, as a right-click would
        }
        if (shots == 2 && t >= 175) {
            if (mc.currentScreen instanceof GuiLuminousTable) shot(mc, "sorcery-3-table-menu.png");
            else {
                log("FAIL the table menu didn't open (" + mc.currentScreen + ")");
                shots++;
            }
        }
        if (shots == 3 && t >= 180 && t < 182) {
            mc.displayGuiScreen(null);
        }
        if (shots == 3 && t >= 186 && !(mc.currentScreen instanceof GuiAstralTome)) {
            mc.thePlayer.openGui(com.valier.magic.ValierMagic.instance, SorceryGui.TOME, mc.theWorld, 0, 0, 0);
        }
        if (shots == 3 && t >= 205) {
            log("Tome tier on the client: " + Knowledge.clientTier);
            if (mc.currentScreen instanceof GuiAstralTome) shot(mc, "sorcery-4-tome.png");
            else {
                log("FAIL the Tome didn't open");
                shots++;
            }
        }
        if (shots == 4 && t >= 210 && t < 212) {
            mc.displayGuiScreen(null);
        }
        if (shots == 4 && t >= 216
            && !(mc.currentScreen instanceof net.minecraft.client.gui.inventory.GuiContainerCreative)) {
            creativeTab(mc);
        }
        if (shots == 4 && t >= 236) org.lwjgl.input.Mouse.setCursorPosition(mc.displayWidth - 4, mc.displayHeight - 4); // no
                                                                                                                        // tooltip
        if (shots == 4 && t >= 240) shot(mc, "sorcery-5-creative-tab.png");
        if (shots == 5) {
            mc.displayGuiScreen(null);
            mc.theWorld.sendQuittingDisconnectingPacket();
            mc.loadWorld((WorldClient) null);
            mc.displayGuiScreen(new GuiMainMenu());
            quitting = true;
        }
    }

    static void camera(Minecraft mc, double x, double eyeY, double z, float yaw, float pitch) {
        mc.thePlayer
            .setPositionAndRotation(x, eyeY - mc.thePlayer.getEyeHeight() + mc.thePlayer.yOffset, z, yaw, pitch);
        mc.thePlayer.prevRotationYaw = yaw;
        mc.thePlayer.prevRotationPitch = pitch;
        mc.thePlayer.motionX = mc.thePlayer.motionY = mc.thePlayer.motionZ = 0;
    }

    private void shot(Minecraft mc, String name) {
        ScreenShotHelper.saveScreenshot(mc.mcDataDir, name, mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
        log("shot " + name);
        shots++;
    }

    /** Opens the creative inventory on Valier Sorcery's tab. */
    static void creativeTab(Minecraft mc) {
        net.minecraft.client.gui.inventory.GuiContainerCreative g = new net.minecraft.client.gui.inventory.GuiContainerCreative(
            mc.thePlayer);
        mc.displayGuiScreen(g);
        try {
            java.lang.reflect.Method m = net.minecraft.client.gui.inventory.GuiContainerCreative.class
                .getDeclaredMethod("func_147050_b", net.minecraft.creativetab.CreativeTabs.class); // setCurrentCreativeTab
            m.setAccessible(true);
            m.invoke(g, com.valier.magic.sorcery.SorceryItems.TAB);
        } catch (Throwable t) {
            try {
                java.lang.reflect.Method m = net.minecraft.client.gui.inventory.GuiContainerCreative.class
                    .getDeclaredMethod("setCurrentCreativeTab", net.minecraft.creativetab.CreativeTabs.class);
                m.setAccessible(true);
                m.invoke(g, com.valier.magic.sorcery.SorceryItems.TAB);
            } catch (Throwable t2) {
                log("couldn't switch the creative tab: " + t2);
            }
        }
    }

    static void log(String s) {
        ValierSorcery.LOG.info("[DevClient] " + s);
    }
}
