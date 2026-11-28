package com.valier.magic.codex;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/**
 * One way to unlock a research: crafting, picking up or holding an item (by stack or ore dictionary name), reaching a
 * GregTech voltage tier (holding or crafting a circuit of that tier or higher), a named event any part of Valier
 * Magic fires ({@link Codex#event}), or nothing at all (done as soon as its requirements are). Any one unlock of a
 * research is enough.
 */
public final class Unlock {

    public enum Kind {
        CRAFTED,
        PICKED_UP,
        SEEN,
        GT_TIER,
        EVENT,
        AUTO
    }

    /** GregTech circuit ore names by voltage tier (0 ULV ... 14 MAX), as GTNH names them. */
    public static final String[] CIRCUITS = { "circuitPrimitive", "circuitBasic", "circuitGood", "circuitAdvanced",
        "circuitData", "circuitElite", "circuitMaster", "circuitUltimate", "circuitSuperconductor", "circuitInfinite",
        "circuitBio", "circuitOptical", "circuitExotic", "circuitCosmic", "circuitTranscendent" };
    /** Short names of the tiers, for hints. */
    public static final String[] TIERS = { "ULV", "LV", "MV", "HV", "EV", "IV", "LuV", "ZPM", "UV", "UHV", "UEV", "UIV",
        "UMV", "UXV", "MAX" };

    public final Kind kind;
    /** The item for CRAFTED/PICKED_UP/SEEN (damage WILDCARD_VALUE: any); null when {@link #ore} is used. */
    public final ItemStack stack;
    /** Ore dictionary name for CRAFTED/PICKED_UP/SEEN. */
    public final String ore;
    /** The event name for EVENT. */
    public final String key;
    public final int tier;
    /** Lang key of the hint shown on the research while it is available; null for the default per kind. */
    public String hintKey;

    private Unlock(Kind kind, ItemStack stack, String ore, String key, int tier) {
        this.kind = kind;
        this.stack = stack;
        this.ore = ore;
        this.key = key;
        this.tier = tier;
    }

    public static Unlock crafted(ItemStack s) {
        return new Unlock(Kind.CRAFTED, s.copy(), null, null, 0);
    }

    public static Unlock crafted(String ore) {
        return new Unlock(Kind.CRAFTED, null, ore, null, 0);
    }

    public static Unlock pickedUp(ItemStack s) {
        return new Unlock(Kind.PICKED_UP, s.copy(), null, null, 0);
    }

    public static Unlock pickedUp(String ore) {
        return new Unlock(Kind.PICKED_UP, null, ore, null, 0);
    }

    /** Having the item in the inventory (checked every few seconds). Picking it up or crafting it counts too. */
    public static Unlock seen(ItemStack s) {
        return new Unlock(Kind.SEEN, s.copy(), null, null, 0);
    }

    public static Unlock seen(String ore) {
        return new Unlock(Kind.SEEN, null, ore, null, 0);
    }

    /** Reaching GregTech voltage tier {@code tier} (1 = LV): a circuit of that tier or higher held or crafted. */
    public static Unlock gtTier(int tier) {
        return new Unlock(Kind.GT_TIER, null, null, null, tier);
    }

    /** A named event, fired with {@link Codex#event} (e.g. "sorcery.constellation.lucerna", "embers.ruins.found"). */
    public static Unlock event(String key) {
        return new Unlock(Kind.EVENT, null, null, key, 0);
    }

    /**
     * Completing Valier Magic's BetterQuesting quest {@code key} (the codex event {@code quest.<key>}, from
     * {@link QuestBridge}).
     */
    public static Unlock quest(String key) {
        return event("quest." + key);
    }

    /** Completing GTNH's own numbered quest {@code id} (e.g. 160, "Tier 3 (HV)"). */
    public static Unlock gtnhQuest(int id) {
        return event("quest.gtnh." + id);
    }

    /** Done the moment its requirements are. */
    public static Unlock auto() {
        return new Unlock(Kind.AUTO, null, null, null, 0);
    }

    /** Shows {@code key} as the hint instead of the default. */
    public Unlock hint(String key) {
        hintKey = key;
        return this;
    }

    /** True if this is an item unlock (crafted, picked up, seen or a GT tier). */
    public boolean byItem() {
        return kind == Kind.CRAFTED || kind == Kind.PICKED_UP || kind == Kind.SEEN || kind == Kind.GT_TIER;
    }

    /** True if {@code s} satisfies this item unlock (GT_TIER by circuit). */
    public boolean matches(ItemStack s) {
        if (s == null || s.getItem() == null) return false;
        switch (kind) {
            case CRAFTED:
            case PICKED_UP:
            case SEEN:
                if (stack != null)
                    return stack.getItem() == s.getItem() && (stack.getItemDamage() == OreDictionary.WILDCARD_VALUE
                        || stack.getItemDamage() == s.getItemDamage());
                return hasOre(s, ore);
            case GT_TIER:
                return circuitTier(s) >= tier;
            default:
                return false;
        }
    }

    static boolean hasOre(ItemStack s, String name) {
        if (name == null) return false;
        int want = OreDictionary.getOreID(name);
        for (int id : OreDictionary.getOreIDs(s)) if (id == want) return true;
        return false;
    }

    /** The voltage tier of a GregTech circuit, or -1 if {@code s} isn't one. */
    public static int circuitTier(ItemStack s) {
        if (s == null || s.getItem() == null) return -1;
        int best = -1;
        for (int id : OreDictionary.getOreIDs(s)) {
            String n = OreDictionary.getOreName(id);
            if (!n.startsWith("circuit")) continue;
            for (int t = CIRCUITS.length - 1; t > best; t--) if (CIRCUITS[t].equals(n)) best = t;
        }
        return best;
    }
}
