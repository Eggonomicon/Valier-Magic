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
    // star aspects (Sorcery's table: one per constellation, in the order of Constellations.ALL; colour from
    // Constellation.colour)
    AEVITAS("aevitas", Art.STAR, 1, 0x3FD46A, "victus"),
    ARMARA("armara", Art.STAR, 1, 0x8FA6C9, "tutamen"),
    DISCIDIA("discidia", Art.STAR, 1, 0xE0453A, "telum"),
    EVORSIO("evorsio", Art.STAR, 1, 0xC9772E, "perfodio"),
    VICIO("vicio", Art.STAR, 1, 0x4FD8E8, "motus"),
    LUCERNA("lucerna", Art.STAR, 2, 0xF3E06B, "lux"),
    MINERALIS("mineralis", Art.STAR, 2, 0xB65FE0, "metallum"),
    HOROLOGIUM("horologium", Art.STAR, 2, 0xE8B83A, "ordo"),
    OCTANS("octans", Art.STAR, 2, 0x2F6FE0, "aqua"),
    BOOTES("bootes", Art.STAR, 2, 0xA9805A, "bestia"),
    FORNAX("fornax", Art.STAR, 2, 0xF07A2A, "ignis"),
    PELOTRUM("pelotrum", Art.STAR, 2, 0x9BDB3A, "fames"),
    GELU("gelu", Art.STAR, 3, 0xBFEFFF, "gelum"),
    ULTERIA("ulteria", Art.STAR, 3, 0xD8D8F0, "iter"),
    ALCARA("alcara", Art.STAR, 3, 0x8A3FD8, "tenebrae"),
    VORUX("vorux", Art.STAR, 3, 0xC0303A, "sensus");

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
