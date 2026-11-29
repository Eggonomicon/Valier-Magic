package com.valier.magic.embers.umv;

import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ToolTraits;

/**
 * Forged tools at UMV, through the forged API, additive: SpaceTime Astralite as a part material (its stats are
 * GregTech's, from Valier Sorcery's Werkstoff; its trait is {@code embers.starborn}, level {@code starbornLevel}) and
 * its heads in a UMV assembler ({@link UmvRecipes}): the four v1 heads over the part stamps, the hammer and excavator
 * heads from plates and rods. No new part kind: a SpaceTime Astralite hammer is LuV's hammer head in this age's
 * material.
 */
public final class UmvForged {

    private UmvForged() {}

    public static final String MATERIAL = "SpaceTimeAstralite", TRAIT = "embers.starborn";
    public static final UmvEffects.Starborn STARBORN = new UmvEffects.Starborn();

    static void register() {
        ToolTraits.register(TRAIT, STARBORN);
        ForgedMaterials.addTrait(MATERIAL, TRAIT, UmvConfig.starbornLevel, 1.0);
        ForgedMaterials.addSample(MATERIAL); // listed once the Werkstoff has tool stats
    }

    /** Is SpaceTime Astralite in this pack, with tool stats? */
    public static boolean known() {
        return ForgedMaterials.known(MATERIAL);
    }
}
