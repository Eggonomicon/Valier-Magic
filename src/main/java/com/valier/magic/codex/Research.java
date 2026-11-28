package com.valier.magic.codex;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;

/**
 * One research on the map: where it sits on its tab (column, row), its icon and title, the research it needs (any tab
 * or school; drawn as lines), how it is unlocked once those are done (any one {@link Unlock}), and its pages.
 */
public final class Research {

    public final String id;
    public final ResearchTab tab;
    public final int col, row;
    public final ItemStack icon;
    public final String titleKey;
    final List<String> requires = new ArrayList<>();
    final List<Unlock> unlocks = new ArrayList<>();
    final List<Page> pages = new ArrayList<>();
    /** Round frame: a key research. */
    public boolean round;
    /** Shown as "?" until its requirements are done. */
    public boolean hidden;
    /** Heading in the list view and search; null for none. */
    public String category;

    Research(String id, ResearchTab tab, int col, int row, ItemStack icon, String titleKey) {
        this.id = id;
        this.tab = tab;
        this.col = col;
        this.row = row;
        this.icon = icon;
        this.titleKey = titleKey;
    }

    /** Needs these research done first (ids from any tab or school). */
    public Research requires(String... ids) {
        Collections.addAll(requires, ids);
        return this;
    }

    /** Any one of these unlocks it once its requirements are done. */
    public Research unlock(Unlock... u) {
        Collections.addAll(unlocks, u);
        return this;
    }

    public Research pages(Page... p) {
        Collections.addAll(pages, p);
        return this;
    }

    public Research round() {
        round = true;
        return this;
    }

    public Research hidden() {
        hidden = true;
        return this;
    }

    public Research category(String id) {
        category = id;
        return this;
    }

    public List<String> requires() {
        return Collections.unmodifiableList(requires);
    }

    public List<Unlock> unlocks() {
        return Collections.unmodifiableList(unlocks);
    }

    public List<Page> pages() {
        return Collections.unmodifiableList(pages);
    }

    @Override
    public String toString() {
        return id;
    }
}
