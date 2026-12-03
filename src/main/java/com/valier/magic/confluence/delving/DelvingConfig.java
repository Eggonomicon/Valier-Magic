package com.valier.magic.confluence.delving;

import net.minecraftforge.common.config.Configuration;

/** The Delving Wand's settings (1.6): config category {@code delving} of valiermagic.cfg. */
public final class DelvingConfig {

    private DelvingConfig() {}

    public static boolean enabled = true;
    /** Blocks one use may take, by tier: Steam, LV ... UXV. */
    public static int[] caps = { 16, 24, 40, 64, 80, 96, 128, 144, 160, 192, 208, 224, 240, 256 };
    public static double emberPerBlock = 4, chargeBase = 1000, chargePerAge = 500;
    /** A job's pace: blocks a tick per player, and the time all jobs together may take each tick. */
    public static int blocksPerTick = 16;
    public static double budgetMs = 1.0;
    /** Right-click actions (till, harvest and replant, strip, path). */
    public static boolean actions = true;

    public static int cap(int age) {
        return caps[Math.max(0, Math.min(caps.length - 1, age))];
    }

    public static double capacity(int age) {
        return chargeBase + chargePerAge * Math.max(0, age);
    }

    public static void load(Configuration c) {
        String k = "delving";
        c.setCategoryComment(
            k,
            "Valier Magic 1.6, the Delving Wand: a mining wand with shapes (vein, line, tunnels, stairs, flat layer), from Steam to UXV. Every block is broken as the player, so claims hold.");
        enabled = c.getBoolean("enabled", k, enabled, "Shapes on or off (off: the wand breaks one block at a time).");
        int[] def = caps.clone();
        int[] got = c.get(
            k,
            "caps",
            def,
            "Blocks one use may break, by tier: Steam, LV, MV, HV, EV, IV, LuV, ZPM, UV, UHV, UEV, UIV, UMV, UXV (1 to 1024).")
            .getIntList();
        if (got.length == def.length) {
            for (int i = 0; i < got.length; i++) caps[i] = Math.max(1, Math.min(1024, got[i]));
        }
        emberPerBlock = c
            .get(
                k,
                "emberPerBlock",
                emberPerBlock,
                "Ember each block of a shape costs, past the one you break (that one is free).")
            .getDouble();
        emberPerBlock = Math.max(0, emberPerBlock);
        chargeBase = Math.max(
            1,
            c.get(k, "chargeBase", chargeBase, "Ember a Steam wand holds.")
                .getDouble());
        chargePerAge = Math.max(
            0,
            c.get(k, "chargePerAge", chargePerAge, "Ember each GT age above Steam adds.")
                .getDouble());
        blocksPerTick = c.getInt("blocksPerTick", k, blocksPerTick, 1, 256, "Blocks a player's job breaks a tick.");
        budgetMs = c.get(k, "budgetMs", budgetMs, "Milliseconds all jobs together may take a server tick.")
            .getDouble();
        budgetMs = Math.max(0.05, Math.min(20, budgetMs));
        actions = c.getBoolean(
            "actions",
            k,
            actions,
            "Right-click actions: till dirt, harvest and replant crops, strip logs, make dirt paths (Et Futurum).");
    }
}
