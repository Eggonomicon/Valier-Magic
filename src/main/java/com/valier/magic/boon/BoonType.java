package com.valier.magic.boon;

/**
 * A kind of Valier boon: a timed personal effect, not a vanilla potion (so no new potion ids in GTNH). The school that
 * registers it applies it from the events it changes, asking {@link Boons#level}. Shown on the HUD with its icon
 * ({@code assets/valiermagic/textures/boons/<icon>.png}, 16 x 16) and colour.
 */
public final class BoonType {

    public final String id;
    /** The icon's file name under textures/boons, without .png. */
    public final String icon;
    public final int colour;
    public final int maxLevel;

    /**
     * @param id       unique, with the school's prefix ({@code sorcery.ore_sense}, {@code embers.ember_blood})
     * @param icon     texture name under {@code textures/boons}
     * @param colour   RGB, for the HUD's level text and tooltips
     * @param maxLevel the highest level it reaches (elixirs and infusions are capped to this)
     */
    public BoonType(String id, String icon, int colour, int maxLevel) {
        this.id = id;
        this.icon = icon;
        this.colour = colour;
        this.maxLevel = Math.max(1, maxLevel);
    }

    /** The lang key of its name: {@code valiermagic.boon.<id>}. */
    public String nameKey() {
        return "valiermagic.boon." + id;
    }
}
