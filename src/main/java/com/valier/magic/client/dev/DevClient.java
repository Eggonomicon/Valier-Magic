package com.valier.magic.client.dev;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraft.world.WorldType;

import com.valier.magic.ValierMagic;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * {@code gradlew runClient -PvalierDevClient} ({@code -Dvaliermagic.devclient=true}): a scripted real client, with
 * GregTech, that opens a fresh flat creative world, lets each school's {@link Shot}s build a scene and set the camera
 * or open a screen, saves a screenshot per shot (into the dev client's {@code screenshots} folder) and quits. Each step
 * logs a {@code [DevClient]} line. Schools add their shots in their client proxy ({@link #add}).
 */
public final class DevClient {

    public static final boolean ENABLED = Boolean.getBoolean("valiermagic.devclient");
    static final String WORLD = "valiermagic-devclient";

    /** One screenshot. Scenes are built 48 blocks apart along x, on the flat world's ground (y 4). */
    public interface Shot {

        String file();

        /** Server thread, once: build the scene around (x, y, z), set the time of day. */
        default void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {}

        /**
         * Client, every tick from when the scene is built (t = 0, 1, ...): place the camera, open a screen. True when
         * the frame is ready to be saved.
         */
        boolean client(Minecraft mc, int t, int x, int y, int z);

        /** False for shots that only open a screen: no scene is built, no teleport wait. */
        default boolean needsScene() {
            return true;
        }

        /** True for shots that save their own pictures (several from one screen): DevClient saves nothing. */
        default boolean savesItself() {
            return false;
        }

        /** Hide the HUD and hand for this shot. */
        default boolean hideGui() {
            return true;
        }

        /** Client, after the shot: close screens. */
        default void after(Minecraft mc) {
            mc.displayGuiScreen(null);
        }
    }

    private static final List<Shot> SHOTS = new ArrayList<>();

    /** {@code -Dvaliermagic.devclient.only=embers-16,embers-17}: only shots whose file starts with one of these. */
    private static final String ONLY = System.getProperty("valiermagic.devclient.only", "");

    public static void add(Shot s) {
        if (!ONLY.isEmpty() && !s.file()
            .isEmpty()) { // a shot that saves no file (the wiki dump) always runs
            boolean wanted = false;
            for (String p : ONLY.split(",")) wanted |= !p.trim()
                .isEmpty() && s.file()
                    .startsWith(p.trim());
            if (!wanted) return;
        }
        SHOTS.add(s);
    }

    public static void register() {
        if (DevShots.WIKI) DevStubs.register(); // stand-ins for the quest rewards' GTNH items
        DevClient d = new DevClient();
        FMLCommonHandler.instance()
            .bus()
            .register(d);
    }

    private boolean launched, quitting, closing, wikiAdded;
    /** Frames drawn so far: a screen opened in a tick shows only once a frame has been drawn after it. */
    public static volatile int frames;

    @SubscribeEvent
    public void renderTick(TickEvent.RenderTickEvent e) {
        if (e.phase == TickEvent.Phase.END) frames++;
    }

    private int index, ticks, shotTicks = -1, saved;
    /** The last tick a shot finished or a screenshot was saved: the run stops only when nothing moves for a while. */
    private int progressTick, indexAt = -1, savedAt = -1;
    /** Set by the server thread when shot {@link #index}'s scene is built. */
    private volatile int built = -1;
    private volatile int buildWanted = -1;
    private int teleportedFor = -1, teleportTick;

    static boolean titleScreen(Minecraft mc) {
        return mc.currentScreen instanceof GuiMainMenu || mc.theWorld == null && mc.currentScreen != null
            && mc.currentScreen.getClass()
                .getName()
                .toLowerCase()
                .contains("mainmenu");
    }

    /** {@code -Dvaliermagic.devclient.offset=N}: every scene N blocks further east (to test far-out scenes). */
    private static final int OFFSET = Integer.getInteger("valiermagic.devclient.offset", 0);

    public static int sceneX(int index) {
        return OFFSET + 64 + index * 48;
    }

    public static final int SCENE_Y = 4, SCENE_Z = 0;

    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        int want = buildWanted;
        if (want < 0 || want == built || want >= SHOTS.size()) return;
        MinecraftServer srv = MinecraftServer.getServer();
        if (srv == null) return;
        WorldServer w = srv.worldServerForDimension(0);
        @SuppressWarnings("unchecked")
        List<EntityPlayerMP> players = srv.getConfigurationManager().playerEntityList;
        if (w == null || players.isEmpty()) return;
        // first move the player there and let the client get those chunks, then build: the blocks then reach the client
        // as block updates (blocks placed before the player watches a chunk can be missing from the client's copy)
        if (teleportedFor != want) {
            teleportedFor = want;
            teleportTick = 0;
            players.get(0).playerNetServerHandler
                .setPlayerLocation(sceneX(want) + 0.5, SCENE_Y + 2, SCENE_Z - 6, 0F, 20F);
            return;
        }
        if (++teleportTick < 60) return;
        try {
            SHOTS.get(want)
                .build(w, players.get(0), sceneX(want), SCENE_Y, SCENE_Z);
        } catch (Throwable t) {
            log(
                "FAIL building " + SHOTS.get(want)
                    .file() + ": " + t);
            ValierMagic.LOG.error("[DevClient]", t);
        }
        built = want;
    }

    @SubscribeEvent
    public void clientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (quitting) {
            if (!closing && mc.theWorld == null && !mc.isIntegratedServerRunning()) {
                closing = true;
                log("done, " + saved + " screenshots");
                mc.shutdown();
            }
            return;
        }
        if (!launched) {
            if (titleScreen(mc)) {
                if (DevShots.WIKI && !wikiAdded) {
                    wikiAdded = true;
                    DevShots.registerWiki(); // everything is registered and the Codex indexed by now
                }
                launched = true;
                mc.gameSettings.pauseOnLostFocus = false;
                mc.gameSettings.showInventoryAchievementHint = false;
                mc.getSaveLoader()
                    .deleteWorldDirectory(WORLD);
                WorldSettings s = new WorldSettings(0L, WorldSettings.GameType.CREATIVE, false, false, WorldType.FLAT);
                s.enableCommands();
                mc.launchIntegratedServer(WORLD, WORLD, s);
                log("world launched, " + SHOTS.size() + " shots");
            }
            return;
        }
        ++ticks;
        if (index != indexAt || saved != savedAt) {
            indexAt = index;
            savedAt = saved;
            progressTick = ticks;
        }
        // stuck, not slow: 6 minutes for the world and the first shot, then 3 without a shot finishing
        if (ticks - progressTick > 20 * 60 * (index == 0 ? 6 : 3)) {
            log("timed out at shot " + index + " of " + SHOTS.size() + ", after " + saved + " screenshots");
            mc.shutdown();
            return;
        }
        if (mc.thePlayer == null || mc.theWorld == null) return;
        if (index >= SHOTS.size()) {
            mc.displayGuiScreen(null);
            mc.theWorld.sendQuittingDisconnectingPacket();
            mc.loadWorld((WorldClient) null);
            mc.displayGuiScreen(new GuiMainMenu());
            quitting = true;
            return;
        }
        Shot s = SHOTS.get(index);
        if (!s.needsScene()) built = index;
        if (built != index) {
            buildWanted = index;
            return;
        }
        shotTicks++;
        if (shotTicks == 0 && (mc.currentScreen instanceof GuiIngameMenu || mc.currentScreen instanceof GuiChat))
            mc.displayGuiScreen(null);
        if (shotTicks == 0) mc.ingameGUI.getChatGUI()
            .clearChatMessages(); // no chat lines over a shot
        mc.gameSettings.hideGUI = s.hideGui();
        mc.thePlayer.capabilities.isFlying = true;
        boolean ready;
        try {
            ready = s.client(mc, shotTicks, sceneX(index), SCENE_Y, SCENE_Z);
        } catch (Throwable t) {
            log("FAIL " + s.file() + ": " + t);
            ValierMagic.LOG.error("[DevClient]", t);
            ready = false;
            shotTicks = 10000;
        }
        if (ready && !s.savesItself()
            && !s.file()
                .isEmpty()) {
            ScreenShotHelper
                .saveScreenshot(mc.mcDataDir, s.file(), mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
            log("shot " + s.file());
            saved++;
        }
        if (ready || shotTicks > 400) {
            if (!ready) log("FAIL " + s.file() + " never got ready");
            s.after(mc);
            mc.gameSettings.hideGUI = false;
            index++;
            shotTicks = -1;
        }
    }

    /** Puts the player's eyes at (x, eyeY, z), looking along yaw/pitch. */
    public static void camera(Minecraft mc, double x, double eyeY, double z, float yaw, float pitch) {
        mc.thePlayer
            .setPositionAndRotation(x, eyeY - mc.thePlayer.getEyeHeight() + mc.thePlayer.yOffset, z, yaw, pitch);
        mc.thePlayer.prevRotationYaw = yaw;
        mc.thePlayer.prevRotationPitch = pitch;
        mc.thePlayer.motionX = mc.thePlayer.motionY = mc.thePlayer.motionZ = 0;
    }

    /** Moves the mouse out of the way (no tooltip in the shot), in display pixels from the top left. */
    public static void mouse(Minecraft mc, int x, int y) {
        org.lwjgl.input.Mouse.setCursorPosition(x, mc.displayHeight - 1 - y);
    }

    /** Opens the creative inventory on a tab. */
    public static void creativeTab(Minecraft mc, CreativeTabs tab) {
        net.minecraft.client.gui.inventory.GuiContainerCreative g = new net.minecraft.client.gui.inventory.GuiContainerCreative(
            mc.thePlayer);
        mc.displayGuiScreen(g);
        for (String name : new String[] { "func_147050_b", "setCurrentCreativeTab" }) {
            try {
                java.lang.reflect.Method m = net.minecraft.client.gui.inventory.GuiContainerCreative.class
                    .getDeclaredMethod(name, CreativeTabs.class);
                m.setAccessible(true);
                m.invoke(g, tab);
                return;
            } catch (Throwable ignored) {}
        }
        log("couldn't switch the creative tab");
    }

    public static void log(String s) {
        ValierMagic.LOG.info("[DevClient] " + s);
    }
}
