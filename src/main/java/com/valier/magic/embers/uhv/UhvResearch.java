package com.valier.magic.embers.uhv;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Page;
import com.valier.magic.codex.Research;
import com.valier.magic.codex.Unlock;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.codex.EmbersResearch;

/**
 * The UHV entries on the Ember tab (columns 64 to 68): text {@code valiermagic.embers.codex.page.<page>.desc}, a Valier
 * note {@code valiermagic.embers.codex.note.<page>}, and the recipe of the entry's icon. Each also opens on reaching
 * UHV (a UHV circuit held or crafted).
 */
final class UhvResearch {

    private UhvResearch() {}

    static void register() {
        int t = UhvContent.TIER;
        r("embers.ember_singularity", 64, -3, new ItemStack(UhvContent.singularity), "ember_singularity", true)
            .requires("embers.crystal_cell")
            .unlock(Unlock.seen(new ItemStack(UhvContent.singularity)), Unlock.gtTier(t));
        r("embers.dawn_reactor_mk2", 66, -3, new ItemStack(UhvContent.reactor), "dawn_reactor_mk2", true)
            .requires("embers.wildfire_core", "confluence.astral_forge")
            .unlock(Unlock.seen(new ItemStack(UhvContent.reactor)), Unlock.gtTier(t));
        r("embers.cosmic_frame", 64, -1, new ItemStack(Content.socketFrame, 1, t), "cosmic_frame", true)
            .requires("embers.celestial_frame")
            .unlock(Unlock.seen(new ItemStack(Content.socketFrame, 1, t)), Unlock.gtTier(t));
        r("embers.cosmic_runes", 66, -1, new ItemStack(UhvContent.runeAeon, 1, t), "cosmic_runes", true)
            .requires("embers.titanium_runes")
            .unlock(
                Unlock.seen(new ItemStack(UhvContent.runeAeon, 1, t)),
                Unlock.seen(new ItemStack(UhvContent.runeHollow, 1, t)),
                Unlock.gtTier(t));
        r("embers.constellation_sets", 68, -1, new ItemStack(UhvContent.runeHollow, 1, t), "constellation_sets", true)
            .requires("embers.cosmic_runes", "confluence.hybrid_sets")
            .unlock(Unlock.gtTier(t));
        String m = UhvForged.coreMaterial();
        ItemStack core = m == null
            ? new ItemStack(com.valier.magic.embers.forged.ToolParts.item, 1, UhvForged.CORE_STARLIGHT)
            : UhvForged.core(m, 0);
        r("embers.starlight_core", 68, -3, core, "starlight_core", true)
            .requires("confluence.forged_tools", "confluence.astral_forge")
            .unlock(Unlock.seen(core), Unlock.gtTier(t));
        r("embers.uhv_augments", 64, 1, new ItemStack(Content.superheater, 1, t), "uhv_augments", false)
            .requires("embers.ev_augments")
            .unlock(Unlock.seen(new ItemStack(Content.superheater, 1, t)), Unlock.gtTier(t));
    }

    /** An Ember-tab entry with the page's text, its note if it has one, and its icon's recipe. */
    private static Research r(String id, int col, int row, ItemStack icon, String page, boolean note) {
        String base = "valiermagic.embers.codex.page." + page;
        Research res = Codex.research(id, EmbersResearch.EMBERS, col, row, icon, base);
        List<Page> pages = new ArrayList<>();
        pages.add(Page.text(base + ".desc"));
        if (note) pages.add(Page.note("valiermagic.embers.codex.note." + page));
        pages.add(Page.recipe(icon));
        res.pages(pages.toArray(new Page[0]));
        return res;
    }
}
