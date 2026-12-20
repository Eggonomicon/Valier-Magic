package com.valier.magic.fae.look;

import com.valier.magic.fae.FaeConfig;
import com.valier.magic.fae.genetics.FaeSpecies;

/**
 * How each species looks as a creature (the user's direction of 4 Dec 2026: chibi fae like the reference pictures, in
 * a light and a dark family, with a thinner, more realistic model to choose between). One row per species, by key:
 * its family, its headpiece and what it holds, how it stands, and whether its hair is long. The colours and patterns
 * are in the skins themselves ({@code textures/entity/fairy/...}, drawn per species: costume, wings, headpiece, prop).
 * <p>
 * Shared by the server (the self-tests check every skin exists) and the client (the models read the row). A species
 * with no row (later phases' resource and realm fae) wears Sylvan's look until it gets one.
 */
public final class FairyLook {

    /** Families: light fae are bright and colourful (the one place the dark-arcane colour rule does not apply). */
    public static final int LIGHT = 0, DARK = 1;
    public static final String[] FAMILIES = { "light", "dark" };

    /** Headpieces: each a fixed set of boxes in the gear sheet; the skin paints its material. */
    public static final int NO_HEADPIECE = 0, CROWN = 1, WITCH_HAT = 2, HOOD = 3, CAP = 4, CIRCLET = 5, ANTENNAE = 6,
        BLOOM = 7, HALO = 8;
    public static final String[] HEADPIECES = { "none", "crown", "witch_hat", "hood", "cap", "circlet", "antennae",
        "bloom", "halo" };

    /** What it holds in its right hand. */
    public static final int NO_PROP = 0, WAND = 1, LANTERN = 2, MUSHROOM = 3, FLOWER = 4, STAFF = 5, ORB = 6;
    public static final String[] PROPS = { "none", "wand", "lantern", "mushroom", "flower", "staff", "orb" };

    /** How it holds its arms: at its sides, hands together in front, or holding its prop out. */
    public static final int SIDES = 0, TOGETHER = 1, HOLD = 2;
    public static final String[] POSES = { "sides", "together", "hold" };

    /** Models: the chibi (head about as big as the body) and the thinner, more realistic one. */
    public static final int CHIBI = 0, SLIM = 1;
    public static final String[] VARIANTS = { "chibi", "slim" };

    public final String key;
    public final int family, headpiece, prop, pose;
    public final boolean longHair;

    private FairyLook(String key, int family, int headpiece, int prop, int pose, boolean longHair) {
        this.key = key;
        this.family = family;
        this.headpiece = headpiece;
        this.prop = prop;
        this.pose = pose;
        this.longHair = longHair;
    }

    private static final FairyLook[] BY_INDEX = new FairyLook[64];

    private static void row(FaeSpecies s, int family, int headpiece, int prop, int pose, boolean longHair) {
        BY_INDEX[s.index] = new FairyLook(s.key, family, headpiece, prop, pose, longHair);
    }

    static {
        // light family: the reference pictures' bright colours (costume, wings, headpiece and prop: docs/art-specs)
        row(FaeSpecies.SYLVAN, LIGHT, HOOD, NO_PROP, SIDES, false); // leaf hood, leaf wings
        row(FaeSpecies.MEADOW, LIGHT, BLOOM, FLOWER, HOLD, true); // a daisy in the hair, sulphur wings
        row(FaeSpecies.RIME, LIGHT, CROWN, WAND, HOLD, true); // white hair, an ice crown, icy crystal wings
        row(FaeSpecies.BRINE, LIGHT, CIRCLET, NO_PROP, TOGETHER, false); // pearls, sea-glass wings
        row(FaeSpecies.PETAL, LIGHT, CIRCLET, NO_PROP, TOGETHER, true); // a flower crown, lavender petal wings
        row(FaeSpecies.KINDLE, LIGHT, NO_HEADPIECE, LANTERN, HOLD, false); // flame hair, monarch wings, a lantern
        row(FaeSpecies.ARGENT, LIGHT, CIRCLET, WAND, HOLD, true); // silver circlet, lavender eyed wings
        row(FaeSpecies.PRISM, LIGHT, CROWN, ORB, HOLD, false); // crystal crown, prismatic wings
        row(FaeSpecies.CAIRN, LIGHT, CAP, STAFF, HOLD, false); // acorn cap, tan moth wings
        row(FaeSpecies.EMBER, LIGHT, CROWN, NO_PROP, TOGETHER, true); // the second picture: spiked gold crown, monarch
        row(FaeSpecies.VERDANT, LIGHT, CIRCLET, STAFF, HOLD, true); // a wreath of vines, a sprouting staff
        row(FaeSpecies.VITAL, LIGHT, BLOOM, FLOWER, HOLD, true); // a rose, rose wings
        row(FaeSpecies.LEY, LIGHT, CIRCLET, STAFF, HOLD, false); // a blue gem circlet, morpho-blue wings
        row(FaeSpecies.ELDER, LIGHT, CROWN, STAFF, HOLD, true); // a crown of golden leaves
        row(FaeSpecies.RUNE, LIGHT, HALO, ORB, HOLD, false); // a floating rune ring, a rune stone
        // dark family: night, twilight, the fen, the eclipse (deep, moody colours)
        row(FaeSpecies.GLOAMING, DARK, ANTENNAE, MUSHROOM, HOLD, false); // moth antennae, a glowing mushroom
        row(FaeSpecies.NOCTURNE, DARK, HOOD, WAND, HOLD, false); // an indigo hood, a moon-and-star wand
        row(FaeSpecies.MIRE, DARK, CAP, LANTERN, HOLD, false); // a brown mushroom cap, a will-o'-wisp lantern
        row(FaeSpecies.GLINT, DARK, BLOOM, ORB, HOLD, true); // a night bloom, a captured glow
        row(FaeSpecies.STAR, DARK, CIRCLET, STAFF, HOLD, true); // a star circlet, a star staff
        row(FaeSpecies.HEDGE, DARK, WITCH_HAT, WAND, HOLD, true); // a purple witch hat with a pale flower
        row(FaeSpecies.ECLIPSE, DARK, HALO, NO_PROP, TOGETHER, true); // a dark corona ring
    }

    public static FairyLook of(FaeSpecies s) {
        FairyLook l = s == null || s.index >= BY_INDEX.length ? null : BY_INDEX[s.index];
        return l != null ? l : BY_INDEX[FaeSpecies.SYLVAN.index];
    }

    public static FairyLook of(int speciesIndex) {
        return of(FaeSpecies.byIndex(speciesIndex));
    }

    /** Whether the species has its own row (the self-tests: all 22 must). */
    public static boolean has(FaeSpecies s) {
        return s != null && s.index < BY_INDEX.length && BY_INDEX[s.index] != null;
    }

    public boolean dark() {
        return family == DARK;
    }

    // ---- the model switch (a client option, fairy.model) and the texture paths

    /** The model the client draws: {@link #CHIBI} or {@link #SLIM} ({@code fairy.model}). */
    public static int variant() {
        return "slim".equalsIgnoreCase(FaeConfig.model) ? SLIM : CHIBI;
    }

    /** Sets the model by name ("chibi" or "slim"); false for an unknown name. */
    public static boolean setVariant(String name) {
        for (String v : VARIANTS) if (v.equalsIgnoreCase(name)) {
            FaeConfig.model = v;
            return true;
        }
        return false;
    }

    /** The body skin's path under {@code assets/valiermagic/}: hair, face, costume, arms and legs. */
    public String skin(int variant) {
        return "textures/entity/fairy/" + VARIANTS[variant == SLIM ? SLIM : CHIBI] + "/" + key + ".png";
    }

    /** The gear sheet's path: wings, headpiece and prop, shared by both models. */
    public String gear() {
        return "textures/entity/fairy/gear/" + key + ".png";
    }
}
