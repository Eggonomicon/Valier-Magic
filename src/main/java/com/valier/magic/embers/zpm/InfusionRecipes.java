package com.valier.magic.embers.zpm;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.ev.ItemAspectAsh;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketPower;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

/**
 * The Ember Infusion Matrix's infusions: a catalyst chooses a forged-tool trait and its level, and the Matrix writes it
 * onto parts (or a cored tool's ember core) for Aspect Ash and ember. Never a GregTech material: the output is always
 * the host, with a trait.
 * <ul>
 * <li><b>Runes</b> (any RUNE socketable): the rune's own trait at its tier + 1, as etching gives, but one rune does a
 * whole batch.</li>
 * <li><b>Material plates</b>: a material's trait as an added trait (Dawnstone kindling, Starmetal starlit, Sunsteel
 * radiant, Nova alloy's nova), each two levels above what the material gives its own parts.</li>
 * </ul>
 * Every level is capped at {@code matrixMaxLevel}.
 */
public final class InfusionRecipes {

    private InfusionRecipes() {}

    /** One infusion. */
    public static final class Infusion {

        /** Ore name of the catalyst, or null for any rune. */
        public final String catalyst;
        /** The trait (null: the rune's own) and its level before the cap (0: the rune's tier + 1). */
        public final String trait;
        public final int level;
        /** Aspect Ash per item infused: iron, copper, lead, silver, Dawnstone. */
        public final int[] ash;

        Infusion(String catalyst, String trait, int level, int[] ash) {
            this.catalyst = catalyst;
            this.trait = trait;
            this.level = level;
            this.ash = ash;
        }

        public boolean isRune() {
            return catalyst == null;
        }

        public boolean matches(ItemStack cat) {
            if (cat == null || cat.getItem() == null) return false;
            if (isRune()) {
                SocketType t = SocketTypes.of(cat);
                return t != null && t.kind == SocketKind.RUNE;
            }
            int id = OreDictionary.getOreID(catalyst);
            for (int i : OreDictionary.getOreIDs(cat)) if (i == id) return true;
            return false;
        }

        /** The trait this catalyst gives. */
        public String traitFor(ItemStack cat) {
            if (!isRune()) return trait;
            SocketType t = SocketTypes.of(cat);
            return t == null ? null : t.id;
        }

        /** The level this catalyst gives, capped at {@code matrixMaxLevel}. */
        public int levelFor(ItemStack cat) {
            int l = isRune() ? SocketHosts.tierOf(cat) + 1 : level;
            return Math.max(1, Math.min(ZpmConfig.matrixMaxLevel, l));
        }

        public int totalAsh() {
            int n = 0;
            for (int a : ash) n += a;
            return n;
        }
    }

    private static final List<Infusion> ALL = new ArrayList<>();

    /** Runes: their own trait, for this ash per item. */
    public static Infusion addRunes(int... ash) {
        return add(new Infusion(null, null, 0, check(ash)));
    }

    /** A plate (or any ore name) as the catalyst of {@code trait} at {@code level}, for this ash per item. */
    public static Infusion add(String catalyst, String trait, int level, int... ash) {
        return add(new Infusion(catalyst, trait, level, check(ash)));
    }

    private static Infusion add(Infusion i) {
        ALL.add(i);
        return i;
    }

    private static int[] check(int[] ash) {
        if (ash.length != ItemAspectAsh.ASPECTS.length)
            throw new IllegalArgumentException("an infusion names all five aspects");
        return ash.clone();
    }

    public static List<Infusion> all() {
        return Collections.unmodifiableList(ALL);
    }

    /** The infusion this catalyst starts, or null. */
    public static Infusion find(ItemStack catalyst) {
        for (Infusion i : ALL) if (i.matches(catalyst)) return i;
        return null;
    }

    /** Ember to infuse one item with a trait of {@code level}: {@code matrixEmber} x 1.6^(level - 1). */
    public static double ember(int level) {
        return ZpmConfig.matrixEmber * SocketPower.tierBase(Math.max(0, level - 1));
    }
}
