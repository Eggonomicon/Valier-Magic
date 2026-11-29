package com.valier.magic.material;

/**
 * Valier Magic's own GregTech materials. Each becomes a BartWorks Werkstoff with GT parts (dusts, ingot, nugget, block,
 * plate, rod, bolt, screw, gears, ring, fine wire, foil...) and a molten fluid, all processable in GT machines.
 * <p>
 * Werkstoff ids: Valier Magic reserves 31740..31765 (Sorcery 31740..31752, Embers 31753..31765). BartWorks gives GT's
 * own materials ids from 31766 up (31766 + GT material id), so the range stops below that. The self-test checks nothing
 * else in the pack uses it.
 * <p>
 * From EV on, one hybrid alloy per age (the roadmap's power table), each a step up in tool quality, durability and
 * speed. Their parts are "Name:amount", a Valier Magic material or a GregTech one by name; each age's alloy is mixed
 * from dusts at that age's voltage and smelted in an electric blast furnace at its heat, and from UIV on also made in
 * GregTech's Plasma Forge from the parts' molten metals.
 */
public enum MagicMaterial {

    /**
     * Valier Embers' alloy: copper and gold, 1 : 1 (Embers' mixer: 4 mB + 4 mB -> 8 mB; GT: LV mixer, 1 copper dust + 1
     * gold dust -> 2 dawnstone dust). Melts at 1350 K, so no blast furnace: Steam/LV.
     */
    DAWNSTONE("Dawnstone", 31753, new short[] { 166, 120, 60, 0 }, 1350, false, 0),
    /**
     * Valier Sorcery's star-touched iron: iron ore in liquid starlight becomes starmetal ore. Melts at 1800 K and needs
     * an MV electric blast furnace for its ingots: LV to MV.
     */
    STARMETAL("Starmetal", 31740, new short[] { 64, 72, 190, 0 }, 1800, true, 120),
    /**
     * Valier Embers' MV hybrid alloy: Dawnstone and Starmetal, 1 : 1 (GT mixer). Melts at 2100 K: an MV electric blast
     * furnace. Registered after both of its parts.
     */
    DUSKMETAL("Duskmetal", 31754, new short[] { 96, 72, 120, 0 }, 2100, true, 120),

    // ---- one hybrid alloy per age, EV to UXV (the last tier)
    SUNSTEEL("Sunsteel", 31741, new short[] { 255, 196, 92, 0 }, 4, 4500, "Dawnstone:1", "Starmetal:1", "Titanium:1"),
    ASTRALITE("Astralite", 31742, new short[] { 120, 150, 255, 0 }, 5, 5400, "Starmetal:1", "TungstenSteel:1"),
    DAWNFORGED_STEEL("Dawnforged Steel", 31743, new short[] { 210, 150, 96, 0 }, 6, 6600, "Dawnstone:1", "HSSG:1"),
    NOVA_ALLOY("Nova Alloy", 31744, new short[] { 255, 120, 180, 0 }, 7, 7800, "Naquadah:1", "Sunsteel:1"),
    EVENTIDE("Eventide", 31745, new short[] { 60, 40, 120, 0 }, 8, 9000, "Neutronium:1", "Astralite:1"),
    COSMIC_SUNSTEEL("Cosmic Sunsteel", 31746, new short[] { 250, 220, 160, 0 }, 9, 10800, "Sunsteel:1",
        "CosmicNeutronium:1"),
    STARFORGED_INFINITY("Starforged Infinity", 31747, new short[] { 200, 240, 255, 0 }, 10, 11700, "Infinity:1",
        "Eventide:1"),
    TRANSCENDENT_SUNSTEEL("Transcendent Sunsteel", 31748, new short[] { 255, 255, 220, 0 }, 11, 12600, "Sunsteel:1",
        "TranscendentMetal:1"),
    SPACETIME_ASTRALITE("SpaceTime Astralite", 31749, new short[] { 40, 60, 140, 0 }, 12, 12600, "Astralite:1",
        "SpaceTime:1"),
    STARMATTER_EVENTIDE("Starmatter Eventide", 31750, new short[] { 255, 160, 60, 0 }, 13, 12600, "Eventide:1",
        "RawStarMatter:1"),
    CONFLUENT_MAGMATTER("Confluent Magmatter", 31751, new short[] { 180, 120, 255, 0 }, 13, 12600, "MagMatter:1",
        "Sunsteel:1", "Astralite:1", "Eventide:1");

    /** The name GT shows; its ore dictionary suffix is the same without spaces ("ingotDawnstone"). */
    public final String displayName;
    public final short id;
    final short[] rgba;
    public final int meltingPoint;
    public final boolean blastFurnace;
    /** EU/t a blast furnace needs (0 = none). */
    public final int blastVoltage;
    /** The GT age it belongs to (4 = EV ... 13 = UXV); 0 for the early materials. */
    public final int tier;
    /** For the age alloys: what it is made of, "Name:amount" (a Valier Magic material's name, or a GT material's). */
    public final String[] parts;

    MagicMaterial(String displayName, int id, short[] rgba, int meltingPoint, boolean blastFurnace, int blastVoltage) {
        this.displayName = displayName;
        this.id = (short) id;
        this.rgba = rgba;
        this.meltingPoint = meltingPoint;
        this.blastFurnace = blastFurnace;
        this.blastVoltage = blastVoltage;
        this.tier = 0;
        this.parts = new String[0];
    }

    /** An age alloy: blast furnace at {@code heat} K and that age's voltage. */
    MagicMaterial(String displayName, int id, short[] rgba, int tier, int heat, String... parts) {
        this.displayName = displayName;
        this.id = (short) id;
        this.rgba = rgba;
        this.meltingPoint = heat;
        this.blastFurnace = true;
        this.blastVoltage = (int) (30L << (2 * (tier - 1))); // 30, 120, 480, 1920, ... (GT's recipe voltages)
        this.tier = tier;
        this.parts = parts;
    }

    /** The ore dictionary suffix: the display name without spaces. */
    public String oreName() {
        return displayName.replace(" ", "");
    }

    public int colour() {
        return (rgba[0] & 255) << 16 | (rgba[1] & 255) << 8 | (rgba[2] & 255);
    }

    /** Whether this is one of the per-age alloys (EV to UXV). */
    public boolean ageAlloy() {
        return tier >= 4;
    }

    /** Tool quality (GT harvest level) of an age alloy: 4 at EV, one more each age. */
    public byte toolQuality() {
        return (byte) Math.max(1, tier);
    }

    /** Tool durability of an age alloy: 5,120 at EV, doubled each age. */
    public int toolDurability() {
        return 5120 << Math.max(0, tier - 4);
    }

    /** Tool speed of an age alloy: 12 at EV, 4 more each age. */
    public float toolSpeed() {
        return 12F + 4F * (tier - 4);
    }

    /** A Valier Magic material by name (for parts), or null. */
    public static MagicMaterial byName(String name) {
        for (MagicMaterial m : values()) if (m.displayName.equals(name) || m.oreName()
            .equals(name)) return m;
        return null;
    }
}
