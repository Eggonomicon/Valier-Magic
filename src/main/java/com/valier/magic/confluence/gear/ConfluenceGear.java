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
