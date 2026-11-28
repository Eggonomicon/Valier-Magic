package com.valier.magic.material;

/**
 * Valier Magic's own GregTech materials. Each becomes a BartWorks Werkstoff with GT parts (dusts, ingot, nugget, block,
 * plate, rod, bolt, screw, gears, ring, fine wire, foil...) and a molten fluid, all processable in GT machines.
 * <p>
 * Werkstoff ids: Valier Magic reserves 31740..31765 (Sorcery 31740..31752, Embers 31753..31765). BartWorks gives GT's
 * own
 * materials ids from 31766 up (31766 + GT material id), so the range stops below that. The self-test checks nothing
 * else in the pack uses it.
 */
public enum MagicMaterial {

    /**
     * Valier Embers' alloy: copper and gold, 1 : 1 (Embers' mixer: 4 mB + 4 mB -> 8 mB; GT: LV mixer, 1 copper dust + 1
     * gold dust -> 2 dawnstone dust). Melts at 1350 K, so no blast furnace: Steam/LV.
     */
    DAWNSTONE("Dawnstone", 31753, new short[] { 166, 120, 60, 0 }, 1350, false, 0),
    /**
     * Valier Sorcery's star-touched iron: iron ore in liquid starlight becomes starmetal ore. Melts at 1800 K and needs
     * an
     * MV electric blast furnace for its ingots: LV to MV.
     */
    STARMETAL("Starmetal", 31740, new short[] { 64, 72, 190, 0 }, 1800, true, 120),
    /**
     * Valier Embers' MV hybrid alloy: Dawnstone and Starmetal, 1 : 1 (GT mixer). Melts at 2100 K: an MV electric blast
     * furnace. Registered after both of its parts.
     */
    DUSKMETAL("Duskmetal", 31754, new short[] { 96, 72, 120, 0 }, 2100, true, 120);

    /** The name GT shows; its ore dictionary suffix is the same without spaces ("ingotDawnstone"). */
    public final String displayName;
    public final short id;
    final short[] rgba;
    public final int meltingPoint;
    public final boolean blastFurnace;
    /** EU/t a blast furnace needs (0 = none). */
    public final int blastVoltage;

    MagicMaterial(String displayName, int id, short[] rgba, int meltingPoint, boolean blastFurnace, int blastVoltage) {
        this.displayName = displayName;
        this.id = (short) id;
        this.rgba = rgba;
        this.meltingPoint = meltingPoint;
        this.blastFurnace = blastFurnace;
        this.blastVoltage = blastVoltage;
    }

    /** The ore dictionary suffix: the display name without spaces. */
    public String oreName() {
        return displayName.replace(" ", "");
    }

    public int colour() {
        return (rgba[0] & 255) << 16 | (rgba[1] & 255) << 8 | (rgba[2] & 255);
    }
}
