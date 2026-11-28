package com.valier.magic.codex;

import net.minecraft.item.ItemStack;

/** A tab of the research map: its own map of research, with an icon on the left edge of the screen. */
public final class ResearchTab {

    public final String id, titleKey;
    public final ItemStack icon;
    public final School school;
    public final int order;
    /** Background texture ("domain:textures/....png"), tiled; null for the school's default. */
    public String background;

    ResearchTab(String id, ItemStack icon, String titleKey, School school, int order) {
        this.id = id;
        this.icon = icon;
        this.titleKey = titleKey;
        this.school = school;
        this.order = order;
    }

    /** Uses its own tiled background instead of the school's. */
    public ResearchTab background(String texture) {
        background = texture;
        return this;
    }
}
