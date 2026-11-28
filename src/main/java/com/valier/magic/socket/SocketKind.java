package com.valier.magic.socket;

/**
 * What a socketable is. Any host socket takes any kind; the kind is for the codex, tooltips and later station rules
 * (augments are hammered on at the Dawnstone Anvil, gems attuned at an altar, runes cut at either).
 */
public enum SocketKind {
    /** Embers: mechanical augments. */
    AUGMENT,
    /** Sorcery: crystals and perk gems. */
    GEM,
    /** Both schools: runes cut from GregTech materials. */
    RUNE
}
