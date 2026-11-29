package com.valier.magic.embers.uev;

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
 * The UEV entries on the Ember tab (columns 72 to 76): text {@code valiermagic.embers.codex.page.<page>.desc}, a Valier
 * note {@code valiermagic.embers.codex.note.<page>}, and the recipe of the entry's icon. Each also opens on reaching
 * UEV (a UEV circuit held or crafted).
 */
final class UevResearch {

    private UevResearch() {}

    static void register() {
        int t = UevContent.TIER;
        r("embers.heart_of_the_forge", 72, -3, new ItemStack(UevContent.heart), "heart_of_the_forge", true).round()
            .requires("embers.dawn_reactor_mk2", "embers.ember_singularity")
            .unlock(
                Unlock.seen(new ItemStack(UevContent.heart)),
                Unlock.seen(new ItemStack(UevContent.catalyst)),
                Unlock.gtTier(t));
        r("embers.starforged_jar", 74, -3, new ItemStack(UevContent.jar), "starforged_jar", true)
            .requires("embers.heart_of_the_forge")
            .unlock(Unlock.seen(new ItemStack(UevContent.jar)), Unlock.gtTier(t));
        r("embers.infinity_frame", 72, -1, new ItemStack(Content.socketFrame, 1, t), "infinity_frame", true)
            .requires("embers.cosmic_frame")
            .unlock(Unlock.seen(new ItemStack(Content.socketFrame, 1, t)), Unlock.gtTier(t));
        r("embers.infinity_runes", 74, -1, new ItemStack(UevContent.runeGenesis, 1, t), "infinity_runes", true)
            .requires("embers.cosmic_runes")
            .unlock(
                Unlock.seen(new ItemStack(UevContent.runeGenesis, 1, t)),
                Unlock.seen(new ItemStack(UevContent.runeEnding, 1, t)),
                Unlock.gtTier(t));
        r("embers.confluence_crown", 76, -2, new ItemStack(UevContent.crown), "confluence_crown", true).round()
            .requires("embers.infinity_runes", "embers.constellation_sets")
            .unlock(Unlock.seen(new ItemStack(UevContent.crown)), Unlock.gtTier(t));
        ItemStack hammer = UevForged.grandhammer(UevForged.grandMaterial());
        r(
            "embers.grandhammer",
            76,
            0,
            hammer != null ? hammer : new ItemStack(UevContent.reawakenedCore),
            "grandhammer",
            true).requires("embers.dawnforged_tools", "embers.starlight_core")
                .unlock(Unlock.seen(new ItemStack(UevContent.reawakenedCore)), Unlock.gtTier(t));
        r("embers.uev_augments", 72, 1, new ItemStack(UevContent.flameShield, 1, t), "uev_augments", true)
            .requires("embers.uhv_augments")
            .unlock(
                Unlock.seen(new ItemStack(UevContent.flameShield, 1, t)),
                Unlock.seen(new ItemStack(UevContent.explosionCharm, 1, t)),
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
