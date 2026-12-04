package com.valier.magic.forgecraft;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.forged.ForgedMaterials;

/** Names shared by the pieces: "Forged Shield (Steel)", Eternal, Masterwork and broken. */
final class Pieces {

    private Pieces() {}

    static String name(ItemStack s, String unlocalised) {
        PieceStats st = ForgedGear.stats(s);
        if (st == null) return StatCollector.translateToLocal(unlocalised + ".name");
        String name = StatCollector
            .translateToLocalFormatted(unlocalised + ".of", ForgedMaterials.displayName(st.face));
        if (ForgedGear.isEternal(s))
            name = StatCollector.translateToLocalFormatted("valiermagic.embers.forged.unbreakable_name", name);
        if (Mastery.isMasterwork(s))
            name = StatCollector.translateToLocalFormatted("valiermagic.forge.masterwork_name", name);
        return ForgedGear.isBroken(s)
            ? StatCollector.translateToLocalFormatted("valiermagic.embers.forged.broken_name", name)
            : name;
    }
}
