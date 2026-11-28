package com.valier.magic.socket;

/**
 * Reserved for the shared socket/augment framework (see docs/VALIER-MAGIC-PROPOSAL.md): items that go into equipment
 * sockets (Embers augments, Astral crystals and perk gems, Valier runes), with a power factor from their GregTech
 * material tier. Equipment keeps its sockets under the item NBT key {@link #NBT_KEY}. Nothing uses this yet.
 */
public interface ISocketable {

    String NBT_KEY = "ValierMagic.Sockets";

    /** School-prefixed id, e.g. {@code embers.superheater}. */
    String socketId();

    /** GregTech tier this socketable is made at (0 = Steam/ULV, 1 = LV, ... 14 = MAX). */
    int gtTier();
}
