package com.valier.magic.embers.uiv;

import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolTraits;

/**
 * Forged tools at UIV, through the forged API: Transcendent Sunsteel as a part material (its stats are GregTech's, from
 * Valier Sorcery's Werkstoff) with the {@code embers.timeless} trait: the tool's wear is cut
 * ({@link ForgedTools.WearSaver},
 * capped at {@code timelessCap}). Its heads are made in a UIV assembler ({@link UivRecipes}), guarded on the plates.
 * No new part kind is needed (core kind 11 stays free).
 */
public final class UivForged {

    private UivForged() {}

    public static final String TRANSCENDENT = "TranscendentSunsteel", TRAIT_TIMELESS = "embers.timeless";
    public static final UivEffects.Timeless TIMELESS = new UivEffects.Timeless();

    static void register() {
        ToolTraits.register(TRAIT_TIMELESS, TIMELESS);
        ForgedMaterials.addTrait(TRANSCENDENT, TRAIT_TIMELESS, UivConfig.timelessLevel, 1.0);
    }

    /** The best material with tool stats for UIV test hosts and the dev shot: Transcendent Sunsteel, else GT's. */
    public static String hostMaterial() {
        for (String m : new String[] { TRANSCENDENT, "TranscendentMetal", "CosmicNeutronium", "Infinity",
            "Neutronium" }) if (ForgedMaterials.known(m)) return m;
        return null;
    }
}
