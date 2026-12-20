package com.valier.magic.fae.mirror.client;

import net.minecraft.item.ItemStack;

import com.valier.magic.fae.mirror.MirrorFairies;

import forestry.api.apiculture.IAlleleBeeSpecies;
import forestry.api.apiculture.IBee;

final class MirrorNeiUtil {

    private MirrorNeiUtil() {}

    /** Vanilla's chest picture, for its slot square (as the Confluence pages draw theirs). */
    static final String SLOT_TEX = "textures/gui/container/generic_54.png";

    private static final java.util.Map<String, ItemStack> HEIRS = new java.util.HashMap<>();

    /** A pure-bred Heir of {@code sp}, made once (NEI asks for every species on each lookup). */
    static ItemStack heir(IAlleleBeeSpecies sp) {
        ItemStack s = HEIRS.get(sp.getUID());
        if (s == null && !HEIRS.containsKey(sp.getUID())) {
            s = MirrorFairies.pure(sp, MirrorFairies.HEIR);
            HEIRS.put(sp.getUID(), s);
        }
        return s;
    }

    /** The species of a mirrored fairy, or of a real bee (so U on a bee shows its fairy too), or null. */
    static IAlleleBeeSpecies species(ItemStack s) {
        if (s == null || !s.hasTagCompound()) return null;
        IBee b = MirrorFairies.isMirror(s) ? MirrorFairies.bee(s)
            : MirrorFairies.isBee(s) ? forestry.api.apiculture.BeeManager.beeRoot.getMember(s) : null;
        return b == null ? null
            : b.getGenome()
                .getPrimary();
    }
}
