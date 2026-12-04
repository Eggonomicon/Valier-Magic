package com.valier.magic.confluence.gear;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;

import com.valier.magic.confluence.alchemy.Aspect;

/**
 * Combined gear (1.3), a public API for both schools. Every Confluence piece carries:
 * <ul>
 * <li>an <b>ember core</b>: a Kindled Core set into it, NBT {@code ValierCore {Age, Aspect}}. The core's age is the
 * piece's tier; its ember aspect gives the ember trait;</li>
 * <li>a <b>starlight attunement</b>: from an Attunement Lattice at Sorcery's altars, NBT {@code ValierAttune {Aspect,
 * Level}}. Its star aspect gives the star trait, the armour set and, on weapons, the right-click ability.</li>
 * </ul>
 * Sorcery registers the sixteen set effects ({@link #registerSet}) and weapon abilities ({@link #registerAbility});
 * Embers' gear calls them.
 */
public final class ConfluenceGear {

    private ConfluenceGear() {}

    public static final String CORE = "ValierCore", ATTUNE = "ValierAttune", AGE = "Age", ASPECT = "Aspect",
        LEVEL = "Level";

    /**
     * What four armour pieces of one attunement do together. Keep both cheap. {@code level} = 1 + the lowest piece's
     * age / 3, one more when all four cores are of one age ({@link ConfluenceArmour#level}).
     */
    public interface SetEffect {

        /** Once a second while worn. */
        default void tick(EntityPlayer p, int level) {}

        /** Damage the wearer takes; returns the new damage. */
        default float hurt(EntityPlayer p, DamageSource source, float damage, int level) {
            return damage;
        }
    }

    /** A weapon's right-click ability, from its attunement. It takes its own costs (starlight). */
    public interface Ability {

        /**
         * Server side; {@code level} is the attunement's (the lattice's) level. Returns false if it did nothing (no
         * rest
         * starts, nothing taken). Bounded: one entity box query.
         */
        boolean use(EntityPlayer p, ItemStack weapon, int level);

        /** Ticks it rests after a use. */
        int cooldown();
    }

    private static final Map<Aspect, SetEffect> SETS = new EnumMap<>(Aspect.class);
    private static final Map<Aspect, Ability> ABILITIES = new EnumMap<>(Aspect.class);

    public static synchronized void registerSet(Aspect star, SetEffect e) {
        if (star.art != Aspect.Art.STAR) throw new IllegalArgumentException("a set is a star aspect's: " + star);
        if (SETS.put(star, e) != null) throw new IllegalArgumentException("set " + star + " registered twice");
    }

    public static synchronized void registerAbility(Aspect star, Ability a) {
        if (star.art != Aspect.Art.STAR) throw new IllegalArgumentException("an ability is a star aspect's: " + star);
        if (ABILITIES.put(star, a) != null) throw new IllegalArgumentException("ability " + star + " registered twice");
    }

    public static SetEffect set(Aspect star) {
        return star == null ? null : SETS.get(star);
    }

    public static Ability ability(Aspect star) {
        return star == null ? null : ABILITIES.get(star);
    }

    // ---- which items are Confluence pieces; Reinforced and Eternal

    public static final String REINFORCED = "ValierReinforced", ETERNAL = "ValierEternal";
    public static final int MAX_REINFORCED = com.valier.magic.embers.forged.ForgedTools.MAX_REINFORCED;

    /** True for every piece that takes a core and an attunement: {@link IConfluenceGear} items and forged tools. */
    public static boolean isGear(ItemStack s) {
        return s != null && s.getItem() != null
            && (s.getItem() instanceof IConfluenceGear || com.valier.magic.embers.forged.ForgedTools.isTool(s));
    }

    static boolean forged(ItemStack s) {
        return com.valier.magic.embers.forged.ForgedTools.isTool(s);
    }

    /** Reinforced level, 0 to 3 (forged tools keep theirs in their own tag). */
    public static int reinforcement(ItemStack s) {
        if (forged(s)) return com.valier.magic.embers.forged.ForgedTools.reinforcement(s);
        if (com.valier.magic.forgecraft.ForgedGear.isPiece(s))
            return com.valier.magic.forgecraft.ForgedGear.reinforcement(s); // 1.7: Forgecraft's pieces
        return s != null && s.hasTagCompound() ? Math.max(
            0,
            Math.min(
                MAX_REINFORCED,
                s.getTagCompound()
                    .getInteger(REINFORCED)))
            : 0;
    }

    /**
     * A one-item copy one Reinforced level up, at {@code level}; null unless it is a piece and that is its next level.
     */
    public static ItemStack withReinforcement(ItemStack s, int level) {
        if (forged(s)) return com.valier.magic.embers.forged.ForgedTools.withReinforcement(s, level);
        if (com.valier.magic.forgecraft.ForgedGear.isPiece(s))
            return com.valier.magic.forgecraft.ForgedGear.withReinforcement(s, level);
        if (!isGear(s) || level < 1 || level > MAX_REINFORCED || level != reinforcement(s) + 1) return null;
        ItemStack out = s.copy();
        out.stackSize = 1;
        root(out).setInteger(REINFORCED, level);
        return out;
    }

    public static boolean isEternal(ItemStack s) {
        if (forged(s)) return com.valier.magic.embers.forged.ForgedTools.isUnbreakable(s);
        if (com.valier.magic.forgecraft.ForgedGear.isPiece(s))
            return com.valier.magic.forgecraft.ForgedGear.isEternal(s);
        return s != null && s.hasTagCompound()
            && s.getTagCompound()
                .getBoolean(ETERNAL);
    }

    /**
     * A one-item copy made Eternal (it never wears again), wear wiped; null unless it is a piece at Reinforced III and
     * not Eternal already. Sorcery's Celestial Altar calls it for every piece.
     */
    public static ItemStack withEternal(ItemStack s) {
        if (forged(s)) return com.valier.magic.embers.forged.ForgedTools.withEternal(s);
        // 1.7: Forgecraft's armour, shields, bows and crossbows become Eternal at the Celestial Altar too
        if (com.valier.magic.forgecraft.ForgedGear.isPiece(s))
            return com.valier.magic.forgecraft.ForgedGear.withEternal(s);
        if (!isGear(s) || reinforcement(s) != MAX_REINFORCED || isEternal(s)) return null;
        ItemStack out = s.copy();
        out.stackSize = 1;
        root(out).setBoolean(ETERNAL, true);
        if (out.isItemStackDamageable()) out.setItemDamage(0);
        return out;
    }

    /** The share of wear a piece takes: 1, 0.75, 0.5, 0.25 by Reinforced level, 0 if Eternal. */
    public static double wearFactor(ItemStack s) {
        if (isEternal(s)) return 0;
        return com.valier.magic.embers.forged.ForgedTools.wearFactor(reinforcement(s));
    }

    // ---- the core

    /** The core's age (LV = 1), or 0 without a core. */
    public static int coreAge(ItemStack s) {
        NBTTagCompound c = tag(s, CORE);
        return c == null ? 0 : c.getInteger(AGE);
    }

    public static Aspect coreAspect(ItemStack s) {
        NBTTagCompound c = tag(s, CORE);
        return c == null ? null : Aspect.byId(c.getString(ASPECT));
    }

    /** Sets (or replaces) the core in place. */
    public static void setCore(ItemStack s, int age, Aspect ember) {
        if (ember == null || ember.art != Aspect.Art.EMBER)
            throw new IllegalArgumentException("a core holds an ember aspect");
        NBTTagCompound c = new NBTTagCompound();
        c.setInteger(AGE, Math.max(1, Math.min(13, age)));
        c.setString(ASPECT, ember.id);
        root(s).setTag(CORE, c);
    }

    // ---- the attunement

    public static Aspect attunement(ItemStack s) {
        NBTTagCompound c = tag(s, ATTUNE);
        return c == null ? null : Aspect.byId(c.getString(ASPECT));
    }

    public static int attunementLevel(ItemStack s) {
        NBTTagCompound c = tag(s, ATTUNE);
        return c == null ? 0 : c.getInteger(LEVEL);
    }

    /** Sets (or replaces) the attunement in place. */
    public static void setAttunement(ItemStack s, Aspect star, int level) {
        if (star == null || star.art != Aspect.Art.STAR)
            throw new IllegalArgumentException("an attunement is a star aspect");
        NBTTagCompound c = new NBTTagCompound();
        c.setString(ASPECT, star.id);
        c.setInteger(LEVEL, Math.max(1, level));
        root(s).setTag(ATTUNE, c);
    }

    static NBTTagCompound tag(ItemStack s, String key) {
        return s != null && s.hasTagCompound()
            && s.getTagCompound()
                .hasKey(key) ? s.getTagCompound()
                    .getCompoundTag(key) : null;
    }

    static NBTTagCompound root(ItemStack s) {
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        return s.getTagCompound();
    }
}
