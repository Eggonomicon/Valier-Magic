package com.valier.magic.embers.uiv;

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
 * The UIV entries on the Ember tab (columns 80 to 84): text {@code valiermagic.embers.codex.page.<page>.desc}, a Valier
 * note {@code valiermagic.embers.codex.note.<page>}, and the recipe of the entry's icon. Each also opens on reaching
 * UIV (a UIV circuit held or crafted).
 */
final class UivResearch {

    private UivResearch() {}

    static void register() {
        int t = UivContent.TIER;
        r("embers.ember_lattice", 80, -3, new ItemStack(UivContent.latticeNode), "ember_lattice", true)
            .requires("embers.ember_singularity")
            .unlock(
                Unlock.seen(new ItemStack(UivContent.latticeNode)),
                Unlock.seen(new ItemStack(UivContent.latticeTuner)),
                Unlock.gtTier(t));
        r("embers.chrono_forge", 82, -3, new ItemStack(UivContent.chronoForge), "chrono_forge", true)
            .requires("embers.inferno_forge", "embers.dawn_reactor_mk2")
            .unlock(
                Unlock.seen(new ItemStack(UivContent.chronoForge)),
                Unlock.seen(new ItemStack(UivContent.timeCrystal)),
                Unlock.gtTier(t));
        r("embers.transcendent_jar", 84, -3, new ItemStack(UivContent.transcendentJar), "transcendent_jar", true)
            .requires("embers.ember_lattice")
            .unlock(Unlock.seen(new ItemStack(UivContent.transcendentJar)), Unlock.gtTier(t));
        r("embers.transcendent_frame", 80, -1, new ItemStack(Content.socketFrame, 1, t), "transcendent_frame", true)
            .requires("embers.cosmic_frame")
            .unlock(Unlock.seen(new ItemStack(Content.socketFrame, 1, t)), Unlock.gtTier(t));
        r("embers.transcendent_runes", 82, -1, new ItemStack(UivContent.runeKindling, 1, t), "transcendent_runes", true)
            .requires("embers.cosmic_runes")
            .unlock(
                Unlock.seen(new ItemStack(UivContent.runeStillfall, 1, t)),
                Unlock.seen(new ItemStack(UivContent.runeKindling, 1, t)),
                Unlock.gtTier(t));
        r("embers.timeless_tools", 84, -1, new ItemStack(UivContent.timeCrystal), "timeless_tools", true)
            .requires("confluence.forged_tools", "embers.starlight_core")
            .unlock(Unlock.gtTier(t));
        r("embers.uiv_augments", 80, 1, new ItemStack(UivContent.latticeLink, 1, t), "uiv_augments", true)
            .requires("embers.uhv_augments")
            .unlock(
                Unlock.seen(new ItemStack(UivContent.latticeLink, 1, t)),
                Unlock.seen(new ItemStack(UivContent.chronoCharm, 1, t)),
                Unlock.gtTier(t));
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
