package com.valier.magic.codex;

import java.util.Map;

import net.minecraft.item.ItemStack;

/**
 * One page of a research: text (wrapped and split over as many pages as it needs), a gold Valier note, an item with
 * its text, a recipe (drawn through NEI's handler for the item when NEI is there, else as a crafting grid), a
 * multiblock shown layer by layer, or an image.
 */
public final class Page {

    public enum Kind {
        TEXT,
        NOTE,
        ITEM,
        RECIPE,
        MULTIBLOCK,
        IMAGE
    }

    public final Kind kind;
    /** Lang key of the text (TEXT, NOTE, ITEM) or caption (MULTIBLOCK, IMAGE; may be null). */
    public final String key;
    public final ItemStack stack;
    /** MULTIBLOCK: layers bottom first, rows north to south, one character a block; ' ' is air. */
    public final String[][] layers;
    public final Map<Character, ItemStack> legend;
    /** IMAGE: texture "domain:path" and its size on the page. */
    public final String texture;
    public final int width, height;

    private Page(Kind kind, String key, ItemStack stack, String[][] layers, Map<Character, ItemStack> legend,
        String texture, int width, int height) {
        this.kind = kind;
        this.key = key;
        this.stack = stack;
        this.layers = layers;
        this.legend = legend;
        this.texture = texture;
        this.width = width;
        this.height = height;
    }

    public static Page text(String key) {
        return new Page(Kind.TEXT, key, null, null, null, null, 0, 0);
    }

    /** Drawn as "Valier: ..." in gold. */
    public static Page note(String key) {
        return new Page(Kind.NOTE, key, null, null, null, null, 0, 0);
    }

    public static Page item(ItemStack stack, String key) {
        return new Page(Kind.ITEM, key, stack, null, null, null, 0, 0);
    }

    /** The first recipe NEI knows for {@code stack} (any kind: crafting, Luminous Table, GT machines). */
    public static Page recipe(ItemStack stack) {
        return new Page(Kind.RECIPE, null, stack, null, null, null, 0, 0);
    }

    /** A multiblock, layer by layer; {@code key} is a caption under it (may be null). */
    public static Page multiblock(String key, String[][] layers, Map<Character, ItemStack> legend) {
        return new Page(Kind.MULTIBLOCK, key, null, layers, legend, null, 0, 0);
    }

    public static Page image(String texture, int width, int height, String key) {
        return new Page(Kind.IMAGE, key, null, null, null, texture, width, height);
    }
}
