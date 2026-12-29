package com.valier.magic.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.Display;

import com.valier.magic.forgecraft.RegaliaControls;

import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.InputEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Client-only. No polling of raw held keys, client-side gameplay or implicit bindings in a crowded modpack. */
public final class RegaliaKeys {

    private static final String CATEGORY = "key.categories.valiermagic.regalia";
    private static final String[] ACTIONS = { "cast", "speed", "flight", "inspect", "pair", "sword", "pickaxe", "axe" };
    private static boolean registered;
    private final KeyBinding[] bindings = new KeyBinding[ACTIONS.length];
    private boolean focusedAtStart;

    private RegaliaKeys() {
        for (int i = 0; i < bindings.length; i++) {
            bindings[i] = new KeyBinding("key.valiermagic.regalia." + ACTIONS[i], Keyboard.KEY_NONE, CATEGORY);
            ClientRegistry.registerKeyBinding(bindings[i]);
        }
    }

    /** Confluence client proxy init, after the common Forgecraft content. */
    public static void init() {
        if (registered) return;
        registered = true;
        FMLCommonHandler.instance().bus().register(new RegaliaKeys());
    }

    private static boolean canAct() {
        Minecraft mc = Minecraft.getMinecraft();
        return mc.currentScreen == null && mc.inGameHasFocus && Display.isActive() && !mc.isGamePaused()
            && mc.theWorld != null && mc.thePlayer != null && mc.thePlayer.isEntityAlive() && mc.getNetHandler() != null;
    }

    @SubscribeEvent
    public void tick(TickEvent.ClientTickEvent e) {
        // The mouse press that restores focus can already have set inGameHasFocus before MouseInputEvent.
        if (e.phase == TickEvent.Phase.START) focusedAtStart = canAct();
    }

    @SubscribeEvent
    public void keyboard(InputEvent.KeyInputEvent e) {
        if (Keyboard.getEventKeyState()) press(Keyboard.getEventKey(), Keyboard.isRepeatEvent());
    }

    @SubscribeEvent
    public void mouse(InputEvent.MouseInputEvent e) {
        int button = Mouse.getEventButton();
        if (button >= 0 && Mouse.getEventButtonState()) press(button - 100, false);
    }

    private void press(int code, boolean repeat) {
        if (code == Keyboard.KEY_NONE) return;
        for (int i = 0; i < bindings.length; i++) {
            KeyBinding key = bindings[i];
            if (key.getKeyCode() != code || !key.isPressed()) continue;
            // Consume the key counter even for blocked events. A GUI press must never be replayed in world.
            if (!repeat && focusedAtStart && canAct()) RegaliaControls.request(i);
            return;
        }
    }
}
