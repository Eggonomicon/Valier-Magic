package com.valier.magic.socket;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

/**
 * Socket effects that strengthen their host's other effects (Embers' Rune of Kindling, UIV): an effect that is an
 * {@link Amplifier} says, from its own power and the host's state (cheap: called on every hook), by what factor the
 * power of the host's other socketed types and sets is raised. The factors of all amplifiers on a host multiply and
 * are capped at {@link #maxFactor}; an amplifier's own power is never raised. Only hosts that hold an amplifier pay
 * anything for this (one list per hook while the factor is above 1); every other host gets its cached effects as
 * before.
 */
public final class SocketBoosts {

    private SocketBoosts() {}

    /** A socket effect that raises the power of its host's other effects. */
    public interface Amplifier {

        /** The factor (1 or more) on the power of the host's other effects now; 1 when it does nothing. */
        double powerFactor(ItemStack host, double power);
    }

    /** The most the power of a host's effects is raised, however many amplifiers (set from the Embers UIV config). */
    public static double maxFactor = 1.4;

    /** The factor on the host's other effects now (1 with no amplifier, or none at work). */
    public static double factor(ItemStack host, List<SocketHosts.Active> actives) {
        double f = 1;
        for (SocketHosts.Active a : actives)
            if (a.effect instanceof Amplifier amp) f *= Math.max(1, amp.powerFactor(host, a.power));
        return Math.max(1, Math.min(maxFactor, f));
    }

    /** The host's effects with the amplifiers' factor applied (the same list when it is 1). */
    static List<SocketHosts.Active> apply(ItemStack host, List<SocketHosts.Active> actives) {
        double f = factor(host, actives);
        if (f <= 1 + 1e-9) return actives;
        List<SocketHosts.Active> out = new ArrayList<>(actives.size());
        for (SocketHosts.Active a : actives)
            out.add(a.effect instanceof Amplifier ? a : new SocketHosts.Active(a.effect, a.power * f, a.type, a.set));
        return out;
    }
}
