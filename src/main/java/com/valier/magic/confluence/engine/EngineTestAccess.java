package com.valier.magic.confluence.engine;

import net.minecraft.item.ItemStack;

/** Self-tests only: sets an Engine's heart, focus and weather as a player's clicks would. */
public final class EngineTestAccess {

    private EngineTestAccess() {}

    public static void heart(TileConfluenceEngine e) {
        e.heart = true;
    }

    public static void focus(TileConfluenceEngine e, ItemStack f) {
        e.biomeFocus = f;
    }

    public static void weather(TileConfluenceEngine e, int mode) {
        e.weather = mode;
        e.nextWeatherCheck = 0;
    }
}
