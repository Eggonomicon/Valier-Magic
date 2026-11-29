package com.valier.magic.socket;

import net.minecraft.item.ItemStack;

/**
 * Cooldowns of socket effects and socket hosts, shortened by socketables that slow time on their host (Embers' Rune of
 * Aeon, UHV). An effect or host item with a cooldown asks {@link #scaled} for it with the host it runs on, instead of
 * using its fixed number; with nothing that shortens it on the host the number comes back unchanged. The shortening is
 * capped: never below {@link #minFactor} of the cooldown, however many shorteners a host holds.
 */
public final class SocketCooldowns {

    private SocketCooldowns() {}

    /** A socket effect that shortens the cooldowns of its host's other effects. */
    public interface Shortener {

        /** The factor (0 to 1) this effect's {@code power} leaves of a cooldown. */
        double cooldownFactor(double power);
    }

    /** The least share of a cooldown that is left (set from the Embers UHV config). */
    public static double minFactor = 0.5;

    /** The share of a cooldown left on this host (1 with nothing that shortens it). */
    public static double factor(ItemStack host) {
        if (host == null) return 1;
        double f = 1;
        for (SocketHosts.Active a : SocketHosts.effects(host))
            if (a.effect instanceof Shortener s) f *= Math.max(0, Math.min(1, s.cooldownFactor(a.power)));
        return Math.max(minFactor, Math.min(1, f));
    }

    /** {@code ticks} as shortened on this host (at least 1). */
    public static int scaled(ItemStack host, int ticks) {
        if (ticks <= 1 || host == null) return ticks;
        double f = factor(host);
        return f >= 1 ? ticks : Math.max(1, (int) Math.round(ticks * f));
    }
}
