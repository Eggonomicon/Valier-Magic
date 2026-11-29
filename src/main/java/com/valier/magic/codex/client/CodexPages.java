package com.valier.magic.codex.client;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.valier.magic.codex.Page;

/**
 * Client registry of the codex's custom page renderers ({@link Page#custom}): a school registers one per page type in
 * its client init. Recipes NEI knows need none: {@link Page#recipe(net.minecraft.item.ItemStack, String)} draws any
 * of them in the book's style, and {@code Codex.recipeNote} adds a line of costs.
 */
public final class CodexPages {

    private CodexPages() {}

    /** Draws one custom page inside the parchment page area, with the {@link PageKit} for the book's look. */
    public interface PageRenderer {

        void draw(PageKit kit, Page page, int x, int y, int width, int height);
    }

    private static final Map<String, PageRenderer> RENDERERS = new ConcurrentHashMap<>();

    public static void register(String type, PageRenderer renderer) {
        RENDERERS.put(type, renderer);
    }

    static PageRenderer get(String type) {
        return type == null ? null : RENDERERS.get(type);
    }
}
