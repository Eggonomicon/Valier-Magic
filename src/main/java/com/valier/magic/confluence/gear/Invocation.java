package com.valier.magic.confluence.gear;

import java.util.LinkedHashMap;
import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;

/**
 * The Confluence Gauntlet's casting (1.3), a public API for both schools. A plate pairs a star <b>Form</b> (how a cast
 * reaches: bolt, touch, beam, ward, burst, mark, wave, skyfall, chain, snare, orbit, nova; Sorcery's) with an ember
 * <b>Force</b> (what it does where it lands: flame, mending, concussion, light, heat, pull, binding, lift, shatter,
 * recall, quench, siphon, phase, gravity; Embers'). The Form finds what the cast hits and calls the Force for each hit.
 * 12 Forms x 14 Forces = 168 plates.
 * <p>
 * Rules every Form and Force keeps: bounded work (one entity box query, at most 64 block changes a cast); a block
 * changes only where the caster may break it (claims); another player is touched only where PvP allows; helpful
 * Forces (mending, light...) reach only the caster's team.
 */
public final class Invocation {

    private Invocation() {}

    /** A star Form: the shape and reach of a cast. */
    public interface Form {

        /** School-prefixed id: "sorcery.bolt". */
        String id();

        /**
         * Casts: finds the hits and calls {@code force} for each. {@code power} is the plate's power (age,
         * Compositions);
         * returns the number of hits (0: nothing happened, no cost taken).
         */
        int cast(EntityPlayer caster, Force force, double power);

        /** The cost multiplier of this shape (a nova costs more than a touch). */
        default double costMult() {
            return 1;
        }
    }

    /** An ember Force: what a cast does where it lands. */
    public interface Force {

        /** School-prefixed id: "confluence.flame". */
        String id();

        /** A hit on an entity (the Force checks team, PvP and claims itself). */
        void apply(EntityPlayer caster, Entity target, double power);

        /**
         * A cast that lands on a place: (x, y, z) is the solid block it reached (a beam's end, a burst's or skyfall's
         * centre). May do nothing. The Force checks claims itself.
         */
        default void applyBlock(EntityPlayer caster, net.minecraft.world.World world, int x, int y, int z,
            double power) {}

        /** True for Forces that only ever help (mending, light): they reach the caster's team only. */
        default boolean helpful() {
            return false;
        }

        /** Ember a cast costs at power 1. */
        double ember();
    }

    private static final Map<String, Form> FORMS = new LinkedHashMap<>();
    private static final Map<String, Force> FORCES = new LinkedHashMap<>();

    public static synchronized void registerForm(Form f) {
        if (FORMS.put(f.id(), f) != null) throw new IllegalArgumentException("form " + f.id() + " registered twice");
    }

    public static synchronized void registerForce(Force f) {
        if (FORCES.put(f.id(), f) != null) throw new IllegalArgumentException("force " + f.id() + " registered twice");
    }

    public static Form form(String id) {
        return FORMS.get(id);
    }

    public static Force force(String id) {
        return FORCES.get(id);
    }

    public static Map<String, Form> forms() {
        return java.util.Collections.unmodifiableMap(FORMS);
    }

    public static Map<String, Force> forces() {
        return java.util.Collections.unmodifiableMap(FORCES);
    }
}
