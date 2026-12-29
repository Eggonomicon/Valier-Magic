package com.valier.magic.forgecraft;

import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.common.util.FakePlayer;

import com.valier.magic.ValierMagic;
import com.valier.magic.embers.net.RegaliaPulse;

/** Server thread, after a successful Regalia action. Visuals never decide costs or outcomes. */
public final class RegaliaSignals {
    private static final WeakHashMap<EntityPlayer, long[]> LAST = new WeakHashMap<>();

    private RegaliaSignals() {}

    /** Kind order: active, pair, full suit, sword, pickaxe, axe. Ages Steam (0) through UXV (13). */
    public static void cast(EntityPlayer player, int age, int kind) {
        if (player == null || player.worldObj == null || player.worldObj.isRemote || player.isDead
            || player instanceof FakePlayer || player.isInvisible() || age < 0 || age >= 14 || kind < 0
            || kind >= 6 || !ValierMagic.hasModule("embers")) return;
        long now = player.worldObj.getTotalWorldTime();
        long[] next = LAST.get(player);
        if (next == null) {
            next = new long[6];
            LAST.put(player, next);
        }
        // A multi-target or multi-block use should only appear once. Ignore stale clocks after time jumps.
        if (next[kind] > now && next[kind] - now <= 5) return;
        next[kind] = now + 5;
        RegaliaPulse.near(player, -(age * 6 + kind + 1));
    }
}
