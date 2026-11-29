package com.valier.magic.embers.uxv;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Page;
import com.valier.magic.codex.Research;
import com.valier.magic.codex.Unlock;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.codex.EmbersResearch;
import com.valier.magic.embers.forged.ToolParts;

/**
 * The UXV entries on the Ember tab (columns 96 to 104): text {@code valiermagic.embers.codex.page.<page>.desc}, a
 * Valier note {@code valiermagic.embers.codex.note.<page>}, and the recipe of the entry's icon. Each also opens on
 * reaching UXV (a UXV circuit held or crafted); Ascension, the capstone of the tab, opens once every UXV entry is done.
 */
final class UxvResearch {

    private UxvResearch() {}

    /** The UXV entries Ascension asks for. */
    static final String[] ENTRIES = { "embers.eternal_forge", "embers.stellar_hearth", "embers.confluence_ascendant",
        "embers.last_hammer", "embers.starmatter_frame", "embers.uxv_runes", "embers.uxv_forged",
        "embers.uxv_augments" };

    static void register() {
        int t = UxvContent.TIER;
        r("embers.eternal_forge", 96, -3, new ItemStack(UxvContent.forge), "eternal_forge", true)
            .requires("embers.ember_singularity", "embers.dawn_reactor_mk2")
            .unlock(Unlock.seen(new ItemStack(UxvContent.forge)), Unlock.gtTier(t));
        r("embers.stellar_hearth", 98, -3, new ItemStack(UxvContent.hearth), "stellar_hearth", true)
            .requires("embers.eternal_forge")
            .unlock(Unlock.seen(new ItemStack(UxvContent.hearth)), Unlock.gtTier(t));
        r(
            "embers.confluence_ascendant",
            100,
            -3,
            ItemConfluenceArmor.fresh(UxvContent.chest),
            "confluence_ascendant",
            true).requires("embers.constellation_sets", "embers.starmatter_frame")
                .unlock(Unlock.seen(new ItemStack(UxvContent.chest)), Unlock.gtTier(t));
        String m = UxvForged.metal();
        ItemStack hammer = UxvForged.lastHammer(m);
        ItemStack core = m == null ? new ItemStack(ToolParts.item, 1, UxvForged.CORE_CONFLUENCE) : UxvForged.core(m);
        r("embers.last_hammer", 102, -3, hammer != null ? hammer : core, "last_hammer", true)
            .requires("embers.starlight_core", "embers.uxv_forged")
            .unlock(Unlock.seen(core), Unlock.gtTier(t));
        r("embers.starmatter_frame", 96, -1, new ItemStack(Content.socketFrame, 1, t), "starmatter_frame", true)
            .requires("embers.cosmic_frame")
            .unlock(Unlock.seen(new ItemStack(Content.socketFrame, 1, t)), Unlock.gtTier(t));
        r("embers.uxv_runes", 98, -1, new ItemStack(UxvContent.runeNova, 1, t), "uxv_runes", true)
            .requires("embers.cosmic_runes")
            .unlock(
                Unlock.seen(new ItemStack(UxvContent.runeNova, 1, t)),
                Unlock.seen(new ItemStack(UxvContent.runeHearth, 1, t)),
                Unlock.seen(new ItemStack(UxvContent.runeEternity, 1, t)),
                Unlock.gtTier(t));
        r("embers.uxv_forged", 100, -1, core, "uxv_forged", true).requires("embers.starlight_core")
            .unlock(Unlock.seen(core), Unlock.gtTier(t));
        r("embers.uxv_augments", 96, 1, new ItemStack(Content.superheater, 1, t), "uxv_augments", false)
            .requires("embers.uhv_augments")
            .unlock(Unlock.seen(new ItemStack(Content.superheater, 1, t)), Unlock.gtTier(t));
        // the capstone of the Ember tab
        Research asc = Codex.research(
            "embers.ascension",
            EmbersResearch.EMBERS,
            104,
            -1,
            new ItemStack(UxvContent.eternalSpark),
            "valiermagic.embers.codex.page.ascension");
        asc.pages(
            Page.text("valiermagic.embers.codex.page.ascension.desc"),
            Page.note("valiermagic.embers.codex.note.ascension"));
        asc.requires(ENTRIES)
            .unlock(Unlock.auto())
            .round();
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
