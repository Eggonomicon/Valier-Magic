package com.valier.magic.forgecraft;

import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.socket.SocketEffect;

/** Tooltip lines every Forgecraft piece shares: parts, wear, Reinforced and Eternal, host tier, traits. */
final class Tooltips {

    private Tooltips() {}

    static void parts(PieceStats st, List<String> lines) {
        lines.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                "valiermagic.forge.parts." + ForgedGear.NAMES[st.piece],
                ForgedMaterials.displayName(st.face) + (st.grade > 0 ? " +" + st.grade : ""),
                st.second == null ? "-" : ForgedMaterials.displayName(st.second),
                st.third == null ? "-" : ForgedMaterials.displayName(st.third)));
    }

    /** 1.7.1: a chestplate's cores. */
    static void cores(PieceStats st, List<String> lines) {
        if (st.cores.isEmpty()) return;
        StringBuilder b = new StringBuilder();
        for (String m : st.cores) b.append(b.length() == 0 ? "" : ", ")
            .append(ForgedMaterials.displayName(m));
        lines.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted("valiermagic.forge.armour.cores", b));
    }

    static void wear(ItemStack s, PieceStats st, List<String> lines) {
        int max = st.maxUses, left = ForgedGear.isBroken(s) ? 0 : max - ForgedGear.damage(s);
        int r = ForgedGear.reinforcement(s);
        if (ForgedGear.isEternal(s)) lines.add(
            EnumChatFormatting.GOLD + StatCollector.translateToLocal("valiermagic.embers.forged.tool.unbreakable"));
        else if (r > 0) lines.add(
            EnumChatFormatting.AQUA + StatCollector.translateToLocalFormatted(
                "valiermagic.embers.forged.tool.reinforced",
                StatCollector.translateToLocal("valiermagic.embers.forged.reinforced." + r),
                Math.round((1 - ForgedTools.wearFactor(r)) * 100)));
        lines.add(
            EnumChatFormatting.GRAY
                + StatCollector.translateToLocalFormatted("valiermagic.forge.uses", left, max, st.hostTier));
        if (ForgedGear.isBroken(s)) lines.add(
            EnumChatFormatting.RED + StatCollector
                .translateToLocalFormatted("valiermagic.forge.broken", ForgedMaterials.displayName(st.face)));
    }

    static void traits(PieceStats st, List<String> lines, ItemStack s) {
        for (Map.Entry<String, Double> e : st.traits.entrySet()) {
            lines.add(
                EnumChatFormatting.GOLD + StatCollector.translateToLocalFormatted(
                    "valiermagic.embers.forged.tool.trait",
                    ToolTraits.name(e.getKey()),
                    String.format("%.2f", e.getValue())));
            SocketEffect eff = ToolTraits.effect(e.getKey());
            if (eff != null) eff.tooltip(s, e.getValue(), lines);
        }
    }
}
