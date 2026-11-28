package com.valier.magic.sorcery.sky;

/**
 * One constellation: its stars on a 31 x 31 grid (0..30 both ways, y down), the lines between them, its colour and how
 * often it shows. The star patterns are Valier's own drawings.
 */
public final class Constellation {

    public enum Kind {
        /** Always in the night sky. */
        MAJOR,
        /** In the sky on some nights, chosen by the world. */
        WEAK,
        /** Only in the sky on its moon phases. */
        MINOR
    }

    public final int index;
    public final String name;
    public final Kind kind;
    public final int colour;
    /** Star positions, x0, y0, x1, y1, ... */
    public final int[] stars;
    /** Lines as pairs of star numbers. */
    public final int[] lines;
    /** For MINOR: the moon phases (0 = full moon .. 7) it shows on, as bits. */
    public final int moonPhases;
    /** Where it sits in the sky: degrees along the stars' circle, and degrees off it. */
    public final float skyAngle, skyTilt;

    Constellation(int index, String name, Kind kind, int colour, int moonPhases, float skyAngle, float skyTilt,
        int[] stars, int[] lines) {
        this.index = index;
        this.name = name;
        this.kind = kind;
        this.colour = colour;
        this.moonPhases = moonPhases;
        this.skyAngle = skyAngle;
        this.skyTilt = skyTilt;
        this.stars = stars;
        this.lines = lines;
        if (stars.length % 2 != 0 || lines.length % 2 != 0) throw new IllegalArgumentException(name + ": odd array");
        for (int s : lines)
            if (s < 0 || s >= stars.length / 2) throw new IllegalArgumentException(name + ": line to star " + s);
        for (int v : stars) if (v < 0 || v > 30) throw new IllegalArgumentException(name + ": star off the grid");
    }

    public int starCount() {
        return stars.length / 2;
    }

    /** The lang key of its name. */
    public String unlocalizedName() {
        return "valiersorcery.constellation." + name;
    }
}
