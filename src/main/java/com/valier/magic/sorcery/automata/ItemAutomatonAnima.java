package com.valier.magic.sorcery.automata;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;

import com.valier.magic.confluence.ConfluenceContent;

/**
 * The automaton anima (1.4, EV), {@code valiermagic:automaton_anima}: the purpose of a mobile automaton. Made blank;
 * the Attunement Altar sets its kind ({@code Kind}, a star aspect: the constellation it is attuned to), then Embers'
 * Ember Kindler wakes it with Anima ({@code Kindled: true}). Only a kindled anima goes into an automaton body.
 */
public class ItemAutomatonAnima extends Item {

    public static final String KIND = "Kind", KINDLED = "Kindled";
    /**
     * The star aspects a mobile automaton can take: workers (Vicio ferry, Armara guard, Aevitas fields, Evorsio dig)
     * and escorts (Armara guardian, Discidia striker, Ulteria archer, Aevitas mender).
     */
    public static final List<String> KINDS = java.util.Arrays
        .asList("vicio", "armara", "aevitas", "evorsio", "discidia", "ulteria");

    public ItemAutomatonAnima() {
        setUnlocalizedName("valiermagic.automaton_anima");
        setTextureName("valiermagic:sorcery/automaton_anima");
        setMaxStackSize(16);
        setCreativeTab(ConfluenceContent.TAB);
    }

    /** Its kind (a star aspect's id), or null while blank. */
    public static String kind(ItemStack s) {
        if (s == null || !(s.getItem() instanceof ItemAutomatonAnima) || !s.hasTagCompound()) return null;
        String k = s.getTagCompound()
            .getString(KIND);
        return k.isEmpty() ? null : k;
    }

    public static boolean isBlank(ItemStack s) {
        return s != null && s.getItem() instanceof ItemAutomatonAnima && kind(s) == null;
    }

    public static boolean isKindled(ItemStack s) {
        return kind(s) != null && s.getTagCompound()
            .getBoolean(KINDLED);
    }

    /** An anima of this kind, not yet kindled. */
    public static ItemStack withKind(ItemStack blank, String kind) {
        ItemStack out = blank.copy();
        out.stackSize = 1;
        if (!out.hasTagCompound()) out.setTagCompound(new NBTTagCompound());
        out.getTagCompound()
            .setString(KIND, kind);
        return out;
    }

    /** Marks it kindled (Embers' Ember Kindler, with Anima). */
    public static void setKindled(ItemStack s) {
        if (kind(s) == null) return;
        s.getTagCompound()
            .setBoolean(KINDLED, true);
    }

    @Override
    public boolean hasEffect(ItemStack s, int pass) {
        return isKindled(s);
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        String k = kind(s);
        if (k == null) {
            lines.add(StatCollector.translateToLocal("valiersorcery.automaton_anima.blank"));
            return;
        }
        lines.add(
            StatCollector.translateToLocalFormatted(
                "valiersorcery.automaton_anima.kind",
                StatCollector.translateToLocal("valiersorcery.constellation." + k)));
        lines.add(
            StatCollector.translateToLocal(
                isKindled(s) ? "valiersorcery.automaton_anima.kindled" : "valiersorcery.automaton_anima.unkindled"));
    }
}
