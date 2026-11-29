package com.valier.magic.embers.uxv;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ItemToolPart;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolTraits;

/**
 * Forged tools at UXV, through the forged API: Starmatter Eventide and Confluent Magmatter as part materials (their
 * stats are GregTech's, from the Werkstoffs; their traits {@code embers.starmatter} and {@code embers.confluent}), the
 * confluence core ({@link ToolParts#addCore}, kind {@link #CORE_CONFLUENCE}), whose trait {@code embers.confluence}
 * carries every other registered forged trait, capped, and the Last Hammer: a forged hammer (head kind 8) of Confluent
 * Magmatter with the confluence core fitted, made whole in a UXV assembler. The core also fits any other forged tool at
 * the Dawnstone Anvil, as a part the tool lacks.
 */
public final class UxvForged {

    private UxvForged() {}

    /** The confluence core's part kind (UXV's number). */
    public static final int CORE_CONFLUENCE = 13;
    public static final String STARMATTER = "StarmatterEventide", CONFLUENT = "ConfluentMagmatter",
        TRAIT_STARMATTER = "embers.starmatter", TRAIT_CONFLUENT = "embers.confluent", TRAIT_CORE = "embers.confluence",
        /** NBT flag on the Last Hammer (its name comes from the lang). */
        LAST_HAMMER = "ValierMagic.LastHammer";
    public static final UxvEffects.Starmatter STARMATTER_TRAIT = new UxvEffects.Starmatter();
    public static final UxvEffects.Confluent CONFLUENT_TRAIT = new UxvEffects.Confluent();
    public static final UxvEffects.Confluence CORE = new UxvEffects.Confluence();

    static void register() {
        ToolParts.addCore(CORE_CONFLUENCE, "core_confluence", TRAIT_CORE, UxvConfig.coreLevel);
        ToolTraits.register(TRAIT_CORE, CORE);
        ToolTraits.register(TRAIT_STARMATTER, STARMATTER_TRAIT);
        ToolTraits.register(TRAIT_CONFLUENT, CONFLUENT_TRAIT);
        ForgedMaterials.addTrait(STARMATTER, TRAIT_STARMATTER, UxvConfig.traitLevel, 1.0);
        ForgedMaterials.addTrait(CONFLUENT, TRAIT_CONFLUENT, UxvConfig.traitLevel, 1.0);
        // their v1 heads in a UXV assembler over the part stamps, once the Werkstoffs' plates exist
        ForgedMaterials.addAssembled(STARMATTER, UxvContent.TIER);
        ForgedMaterials.addAssembled(CONFLUENT, UxvContent.TIER);
        ForgedMaterials.addSample(STARMATTER);
        ForgedMaterials.addSample(CONFLUENT);
        ItemToolPart.CORE_SAMPLES.add(() -> {
            String m = metal();
            return m == null ? null : ToolParts.make(CORE_CONFLUENCE, m);
        });
    }

    /**
     * What the Last Hammer and the confluence core are made of: Confluent Magmatter; while that Werkstoff isn't in the
     * pack, GregTech's magmatter, spacetime, infinity, cosmic neutronium or neutronium (the first with tool stats), or
     * null.
     */
    public static String metal() {
        for (String m : new String[] { CONFLUENT, "Magmatter", "SpaceTime", "Infinity", "CosmicNeutronium",
            "Neutronium" }) if (ForgedMaterials.known(m)) return m;
        return null;
    }

    /** A confluence core of {@code material}. */
    public static ItemStack core(String material) {
        return ToolParts.make(CORE_CONFLUENCE, material);
    }

    /**
     * The Last Hammer of {@code material}: a forged hammer (head, binding and handle of it) with the confluence core
     * fitted; null while the hammer's age (LuV) or the material is missing.
     */
    public static ItemStack lastHammer(String material) {
        if (material == null) return null;
        ItemStack t = ForgedTools.make(ToolParts.HEAD_HAMMER, material, material, material);
        if (t == null) return null;
        ForgedTools.swap(t, core(material)); // adds it: the tool had no core
        if (ForgedTools.part(t, CORE_CONFLUENCE) == null) return null;
        t.getTagCompound()
            .setBoolean(LAST_HAMMER, true);
        String key = "item.valiermagic.last_hammer.name";
        t.setStackDisplayName(
            StatCollector.canTranslate(key) ? StatCollector.translateToLocal(key) : "The Last Hammer");
        return t;
    }

    /** Is this the Last Hammer (or any forged tool with a confluence core)? */
    public static boolean hasCore(ItemStack tool) {
        return ForgedTools.part(tool, CORE_CONFLUENCE) != null;
    }
}
