package com.valier.magic.embers.codex;

/**
 * The Ancient Codex's pages for this slice, in reading order, grouped as Embers' Codex groups them. Text is Embers
 * Rekindled's (lang keys {@code valiermagic.embers.codex.page.<id>.title/.desc}), with Valier notes where numbers
 * changed
 * ({@code valiermagic.embers.codex.note.<id>}). When the shared Valier Magic journal lands in the core, these move onto
 * it.
 */
public final class CodexPages {

    private CodexPages() {}

    public static final String[][] CATEGORIES = { { "world", "ores", "ancient_golem", "archaic_brick", "bore" },
        { "mechanisms", "caminite", "hammer", "activator", "emitters", "receivers", "copper_cell", "dials",
            "mechanical_core", "dynamo", "kindler" },
        { "metallurgy", "melter", "stamper", "bin", "mixer" },
        { "augments", "dawnstone_anvil", "heat", "modifiers", "superheater", "blasting_core", "jars", "caster_orb" },
        { "bridge", "starfire_hearth", "ember_prism", "socketing_table", "kindled_crystal", "rune_scribe",
            "starforge" },
        { "valier", "credits" } };
}
