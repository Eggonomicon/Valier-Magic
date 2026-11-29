package com.valier.magic.embers.uv;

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
 * The UV entries on the Ember tab (columns 56 to 60): text {@code valiermagic.embers.codex.page.<page>.desc}, a Valier
 * note {@code valiermagic.embers.codex.note.<page>}, and the recipe of the entry's icon. Each also opens on reaching
 * UV.
 */
final class UvResearch {

    private UvResearch() {}

    static void register() {
        r("embers.starfire_reactor", 56, -2, new ItemStack(UvContent.starfireReactor), "starfire_reactor", true).round()
            .requires("embers.dynamo", "confluence.astral_forge")
            .unlock(
                Unlock.seen(new ItemStack(UvContent.starfireReactor)),
                Unlock.seen(new ItemStack(UvContent.starfireCore)));
        r("embers.eventide_frame", 56, -4, new ItemStack(Content.socketFrame, 1, UvContent.UV), "eventide_frame", true)
            .requires("embers.celestial_frame")
            .unlock(Unlock.seen(new ItemStack(Content.socketFrame, 1, UvContent.UV)));
        r("embers.cosmic_sets", 58, -3, new ItemStack(UvContent.runeEclipse, 1, UvContent.UV), "cosmic_sets", true)
            .requires("embers.eventide_frame", "confluence.hybrid_sets")
            .unlock(Unlock.seen(new ItemStack(Content.socketFrame, 1, UvContent.UV)));
        r(
            "embers.neutronium_runes",
            58,
            1,
            new ItemStack(UvContent.runeNadir, 1, UvContent.UV),
            "neutronium_runes",
            false).requires("embers.titanium_runes")
                .unlock(
                    Unlock.seen(new ItemStack(UvContent.runeEclipse, 1, UvContent.UV)),
                    Unlock.seen(new ItemStack(UvContent.runeNadir, 1, UvContent.UV)));
        r("embers.ember_charger_mk2", 58, -1, new ItemStack(UvContent.emberChargerMk2), "ember_charger_mk2", true)
            .requires("embers.jars", "embers.crystal_cell")
            .unlock(
                Unlock.seen(new ItemStack(UvContent.emberChargerMk2)),
                Unlock.seen(new ItemStack(UvContent.grandCartridge)));
        r("embers.eventide_tools", 60, 0, ToolParts.make(ToolParts.HEAD_SWORD, "Eventide"), "eventide_tools", true)
            .requires("confluence.material_traits")
            .unlock(Unlock.seen(ToolParts.make(ToolParts.HEAD_SWORD, "Eventide")));
    }

    /** An Ember-tab entry with the page's text, its note if it has one, and its icon's recipe; also opens at UV. */
    private static Research r(String id, int col, int row, ItemStack icon, String page, boolean note) {
        String base = "valiermagic.embers.codex.page." + page;
        Research res = Codex.research(id, EmbersResearch.EMBERS, col, row, icon, base);
        List<Page> pages = new ArrayList<>();
        pages.add(Page.text(base + ".desc"));
        if (note) pages.add(Page.note("valiermagic.embers.codex.note." + page));
        pages.add(Page.recipe(icon));
        res.pages(pages.toArray(new Page[0]));
        res.unlock(Unlock.gtTier(UvContent.UV));
        return res;
    }
}
