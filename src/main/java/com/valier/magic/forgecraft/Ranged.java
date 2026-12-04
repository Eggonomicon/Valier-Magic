package com.valier.magic.forgecraft;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;

/** What the bow and crossbow share: their numbers, and finding and spending ammo. */
public final class Ranged {

    private Ranged() {}

    /** Ticks to a full draw: 22 at Steam, one less an age (8 at least), less with a fine-wire string and Swift Draw. */
    public static int drawTicks(ItemStack bow) {
        PieceStats st = ForgedGear.stats(bow);
        if (st == null) return 20;
        double t = 22 - st.age;
        String str = ForgedGear.string(bow);
        if (str != null && !str.isEmpty()) t -= 2;
        t *= 1 - Mastery.swift(Mastery.power(bow, Mastery.SWIFT));
        return (int) Math.max(8, Math.round(t));
    }

    /** A crossbow's loading ticks: 36 at Steam to 20, less with Swift Draw. */
    public static int loadTicks(ItemStack crossbow) {
        PieceStats st = ForgedGear.stats(crossbow);
        if (st == null) return 30;
        double t = 36 - 1.25 * st.age;
        t *= 1 - Mastery.swift(Mastery.power(crossbow, Mastery.SWIFT));
        return (int) Math.max(14, Math.round(t));
    }

    /** A full draw's speed multiplier over a vanilla bow's: the limbs' age and folds. */
    public static double power(ItemStack bow) {
        PieceStats st = ForgedGear.stats(bow);
        if (st == null) return 1;
        return 1.0 + 0.04 * st.age + 0.05 * Math.min(2, st.grade);
    }

    /** The most a shot's speed may be (fast arrows skip blocks). */
    public static final double MAX_SPEED = 3.9, BOLT_SPEED = 4.0, MAX_BOLT_SPEED = 4.5;

    /**
     * The inventory slot of the ammo a shot takes: forged ammo of {@code kind} first, then (arrows only) a plain arrow;
     * -1 with none.
     */
    public static int ammoSlot(EntityPlayer p, int kind) {
        ItemStack[] inv = p.inventory.mainInventory;
        for (int i = 0; i < inv.length; i++) if (ItemForgedAmmo.is(inv[i], kind)) return i;
        if (kind == ItemForgedAmmo.ARROW)
            for (int i = 0; i < inv.length; i++) if (inv[i] != null && inv[i].getItem() == Items.arrow) return i;
        return -1;
    }

    /** One of the ammo in that slot (not taken). */
    public static ItemStack peek(EntityPlayer p, int slot) {
        ItemStack s = p.inventory.mainInventory[slot].copy();
        s.stackSize = 1;
        return s;
    }

    public static void take(EntityPlayer p, int slot) {
        if (p.capabilities.isCreativeMode) return;
        p.inventory.decrStackSize(slot, 1);
    }

    /** A shot of this ammo stack: its base damage (a plain arrow's 2.0). */
    public static double damage(ItemStack ammo) {
        String m = ItemForgedAmmo.metal(ammo);
        if (m == null) return 2.0;
        return ItemForgedAmmo.damage(ammo.getItemDamage(), m);
    }
}
