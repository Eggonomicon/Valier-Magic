package com.valier.magic.sorcery.confluence.rites;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.ICircle;
import com.valier.magic.confluence.IRite;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.sorcery.confluence.ItemRiteFocus;
import com.valier.magic.sorcery.confluence.SorceryConfluence;

/** What Sorcery's rites share: id, kind, tier and ring, the cost scale, and matching foci. */
abstract class SorceryRite implements IRite {

    final String id;
    final RiteKind kind;
    final int tier, ring;

    SorceryRite(String id, RiteKind kind, int tier, int ring) {
        this.id = id;
        this.kind = kind;
        this.tier = tier;
        this.ring = ring;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public RiteKind kind() {
        return kind;
    }

    @Override
    public int tier() {
        return tier;
    }

    @Override
    public int minRing() {
        return ring;
    }

    // ------------------------------------------------------------------ costs: the Confluence scale (as Embers' rites)
    // Ember and starlight x4 per GT age, Quintessence x2; starlight a sixteenth of the ember (equal value: 4 EU an
    // ember, 64 EU a starlight). Read from Embers' ConfluenceConfig (workEmber 1,600, workTicks 400, vigilEmber 8,
    // quintBase 100 by default), so one config sets both schools' prices.

    /** A Working's ember at GT age t (LV = 1): workEmber x 4^(t - 1); an HV Working is 25,600 by default. */
    static double workingEmber(int t) {
        return com.valier.magic.confluence.ConfluenceConfig.workEmber * Math.pow(4, Math.max(0, t - 1));
    }

    /** Quintessence for a Working or Calling at age t: quintBase mB x 2^(t - 1) (100 mB at LV by default). */
    static int workingQuint(int t) {
        return (int) Math.min(
            Integer.MAX_VALUE,
            (long) com.valier.magic.confluence.ConfluenceConfig.quintBase << Math.max(0, t - 1));
    }

    /** Ticks a Working takes (Embers' workTicks, 400 by default). */
    static int workTicks() {
        return com.valier.magic.confluence.ConfluenceConfig.workTicks;
    }

    /**
     * A Calling's ember: 2.5 x workEmber at HV (4,000 by default), x4 each age (cheaper than a Working: the fight is
     * part of the price).
     */
    static double callingEmber(int t) {
        return 2.5 * com.valier.magic.confluence.ConfluenceConfig.workEmber * Math.pow(4, Math.max(0, t - 3));
    }

    /** A Vigil's ember per second at age t: vigilEmber x 4^(t - 1) (128 at HV by default). */
    static double vigilEmber(int t) {
        return com.valier.magic.confluence.ConfluenceConfig.vigilEmber * Math.pow(4, Math.max(0, t - 1));
    }

    /** A Vigil's Quintessence per second: from EV up, a Working's worth every ten minutes; none below. */
    static int vigilQuint(int t) {
        return t < 4 ? 0 : Math.max(1, workingQuint(t) / 600);
    }

    // ------------------------------------------------------------------ matching

    static ItemStack focus(String name) {
        return new ItemStack(SorceryConfluence.focus, 1, ItemRiteFocus.meta(name));
    }

    static boolean same(ItemStack a, ItemStack b) {
        return a != null && b != null && a.getItem() == b.getItem() && a.getItemDamage() == b.getItemDamage();
    }

    /**
     * True for the Ward Focus: it may sit on any plinth beside any rite (it takes a fizzle's harm and is never used
     * up).
     */
    static boolean ward(ItemStack s) {
        return s != null && ConfluenceContent.wardFocus != null && s.getItem() == ConfluenceContent.wardFocus;
    }

    /** True if the plinths hold nothing but a Ward Focus. */
    static boolean plinthsEmpty(List<ItemStack> foci) {
        for (ItemStack s : foci) if (s != null && !ward(s)) return false;
        return true;
    }

    /** True if the plinths hold exactly these items (any order, one each) and nothing else but a Ward Focus. */
    static boolean plinthsHoldExactly(List<ItemStack> foci, List<ItemStack> want) {
        List<ItemStack> left = new ArrayList<>(want);
        for (ItemStack s : foci) {
            if (s == null || ward(s)) continue;
            boolean found = false;
            for (int i = 0; i < left.size(); i++) if (same(s, left.get(i))) {
                left.remove(i);
                found = true;
                break;
            }
            if (!found) return false;
        }
        return left.isEmpty();
    }

    /** The owner's name for logs ("[circle]" when unknown). */
    static String who(ICircle c) {
        String n = c.ownerName();
        return n == null || n.isEmpty() ? "[circle]" : n;
    }
}
