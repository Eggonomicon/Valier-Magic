package com.valier.magic.sorcery.altar;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Eternal: the Starlight art's UV step for the Ember art's forged tools (the user's decision), and from 1.3 for every
 * piece of Confluence gear (plate armour, weapons, the gauntlet). On the Celestial Crafting Altar, a forged tool or a
 * Confluence piece at Reinforced III in the middle of the grid, ringed by
 *
 * <pre>
 *   C F C      C  a UV circuit (circuitSuperconductor)
 *   P T P      F  a UV Field Generator
 *   C F C      P  an Eventide plate (the UV age alloy; Neutronium if Eventide isn't in the pack)
 * </pre>
 *
 * becomes Eternal ({@link com.valier.magic.confluence.gear.ConfluenceGear#withEternal}): unbreakable from then on,
 * through any part swap. It draws
 * {@value #STARLIGHT} starlight and {@value #EMBER} ember over {@value #TICKS} ticks, a little each tick, so the
 * altar (16,000 starlight) needs feeding while it works: a Starlight Collector or Celestial Array, and ember
 * emitters. Short of either it pauses and keeps its progress.
 */
public final class EternalCraft {

    private EternalCraft() {}

    public static final int STARLIGHT = 32000, EMBER = 16000, TICKS = 1200;
    public static final String CIRCUIT = "circuitSuperconductor";
    /**
     * The grid cells: corners circuits, top and bottom Field Generators, left and right plates, the tool in the middle.
     */
    public static final int[] CIRCUITS = { 0, 2, 6, 8 }, FIELDS = { 1, 7 }, PLATES = { 3, 5 };
    public static final int TOOL = 4;

    /** The plate's ore name: Eventide's, or Neutronium's if the pack has no Eventide plate. */
    public static String plate() {
        return OreDictionary.getOres("plateEventide")
            .isEmpty() ? "plateNeutronium" : "plateEventide";
    }

    /** A UV Field Generator (null if GregTech hasn't set it). */
    public static ItemStack fieldGenerator() {
        try {
            return gregtech.api.enums.ItemList.Field_Generator_UV.get(1);
        } catch (Throwable t) {
            return null;
        }
    }

    /** Whether the grid (cells 0-8) is the Eternal pattern around a tool that can become Eternal. */
    public static boolean matches(ItemStack[] grid) {
        if (grid == null || grid.length < 9
            || com.valier.magic.confluence.gear.ConfluenceGear.withEternal(grid[TOOL]) == null) return false; // 1.3:
                                                                                                              // any
                                                                                                              // Confluence
                                                                                                              // piece
        for (int i : CIRCUITS) if (!isOre(grid[i], CIRCUIT)) return false;
        String plate = plate();
        for (int i : PLATES) if (!isOre(grid[i], plate)) return false;
        ItemStack field = fieldGenerator();
        for (int i : FIELDS) if (field == null || grid[i] == null
            || grid[i].getItem() != field.getItem()
            || grid[i].getItemDamage() != field.getItemDamage()) return false;
        return true;
    }

    /**
     * The grid laid out from real items around {@code tool}, for the codex page and the self-test; null if one is
     * missing.
     */
    public static ItemStack[] lay(ItemStack tool) {
        ItemStack[] g = new ItemStack[9];
        ItemStack circuit = first(CIRCUIT), plate = first(plate()), field = fieldGenerator();
        if (circuit == null || plate == null || field == null) return null;
        for (int i : CIRCUITS) g[i] = circuit.copy();
        for (int i : PLATES) g[i] = plate.copy();
        for (int i : FIELDS) g[i] = field.copy();
        g[TOOL] = tool == null ? null : tool.copy();
        return g;
    }

    static ItemStack first(String ore) {
        List<ItemStack> l = OreDictionary.getOres(ore);
        if (l.isEmpty()) return null;
        ItemStack s = l.get(0)
            .copy();
        if (s.getItemDamage() == OreDictionary.WILDCARD_VALUE) s.setItemDamage(0);
        s.stackSize = 1;
        return s;
    }

    static boolean isOre(ItemStack s, String ore) {
        if (s == null || s.getItem() == null) return false;
        int want = OreDictionary.getOreID(ore);
        for (int id : OreDictionary.getOreIDs(s)) if (id == want) return true;
        return false;
    }
}
