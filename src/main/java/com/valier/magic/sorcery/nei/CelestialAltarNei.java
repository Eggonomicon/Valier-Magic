package com.valier.magic.sorcery.nei;

/**
 * NEI's page for the Celestial Crafting Altar's own (tier 3) recipes. Its own class because NEI makes fresh handler
 * instances through the no-argument constructor.
 */
public class CelestialAltarNei extends LuminousTableNei {

    public static final String CELESTIAL_ID = "valiersorcery.celestial_altar";

    public CelestialAltarNei() {
        super(3);
    }
}
