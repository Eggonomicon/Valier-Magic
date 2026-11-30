package com.valier.magic.confluence.alchemy;

/**
 * The 21 aspects of Confluence Alchemy (1.2): five ember aspects, calcined from items and Embers' Aspect Ash, and
 * sixteen star aspects, one per constellation (in Sorcery's order), distilled from crystals while that constellation is
 * up. The ordinal is the {@code valiermagic:aspect_salt} metadata, so the order never changes. {@link #age} is the GT
 * age
 * it opens at (star aspects as the sky rules: the major five at LV, the weak seven at MV, the minor four at HV).
 * {@link #thaumcraft} is the Thaumcraft aspect it shows as when Thaumcraft is loaded.
 */
public enum Aspect {

    // ember aspects (Embers)
    IRON("iron", Art.EMBER, 1, 0xB4B4B4, "metallum"),
    COPPER("copper", Art.EMBER, 1, 0xD87A3A, "permutatio"),
    LEAD("lead", Art.EMBER, 1, 0x5A5A78, "vinculum"),
    SILVER("silver", Art.EMBER, 1, 0xDCE6F0, "praecantatio"),
    DAWNSTONE("dawnstone", Art.EMBER, 1, 0xE0A040, "ignis"),
    // star aspects (Sorcery: one per constellation, in the order of Constellations.ALL)
    AEVITAS("aevitas", Art.STAR, 1, 0x60E070, "victus"),
    ARMARA("armara", Art.STAR, 1, 0xC0C8D8, "tutamen"),
    DISCIDIA("discidia", Art.STAR, 1, 0xE04040, "telum"),
    EVORSIO("evorsio", Art.STAR, 1, 0xC08040, "perfodio"),
    VICIO("vicio", Art.STAR, 1, 0x60D0E0, "motus"),
    LUCERNA("lucerna", Art.STAR, 2, 0xFFF0A0, "lux"),
    MINERALIS("mineralis", Art.STAR, 2, 0xA08060, "terra"),
    HOROLOGIUM("horologium", Art.STAR, 2, 0xD0B0FF, "potentia"),
    OCTANS("octans", Art.STAR, 2, 0x4080E0, "aqua"),
    BOOTES("bootes", Art.STAR, 2, 0x90C060, "bestia"),
    FORNAX("fornax", Art.STAR, 2, 0xFF7030, "ignis"),
    PELOTRUM("pelotrum", Art.STAR, 2, 0xE0C080, "fames"),
    GELU("gelu", Art.STAR, 3, 0xB0E0FF, "gelum"),
    ULTERIA("ulteria", Art.STAR, 3, 0x9070E0, "iter"),
    ALCARA("alcara", Art.STAR, 3, 0x404060, "tenebrae"),
    VORUX("vorux", Art.STAR, 3, 0x80A0C0, "sensus");

    public enum Art {
        EMBER,
        STAR
    }

    public final String id;
    public final Art art;
    public final int age;
    /** The salt's and essence's colour (RGB). Sorcery may set the star ones from its constellations. */
    public int colour;
    public final String thaumcraft;

    Aspect(String id, Art art, int age, int colour, String thaumcraft) {
        this.id = id;
        this.art = art;
        this.age = age;
        this.colour = colour;
        this.thaumcraft = thaumcraft;
    }

    public static Aspect byId(String id) {
        for (Aspect a : values()) if (a.id.equals(id)) return a;
        return null;
    }

    public static Aspect byMeta(int meta) {
        Aspect[] v = values();
        return meta >= 0 && meta < v.length ? v[meta] : null;
    }
}
