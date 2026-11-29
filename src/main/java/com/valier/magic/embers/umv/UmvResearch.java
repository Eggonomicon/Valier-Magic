package com.valier.magic.embers.umv;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Page;
import com.valier.magic.codex.Research;
import com.valier.magic.codex.Unlock;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.codex.EmbersResearch;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ToolParts;

/**
 * The UMV entries on the Ember tab (columns 88 to 92): text {@code valiermagic.embers.codex.page.<page>.desc}, a Valier
 * note {@code valiermagic.embers.codex.note.<page>}, and the recipe of the entry's icon. Each also opens on reaching
 * UMV (a UMV circuit held or crafted).
 */
final class UmvResearch {

    private UmvResearch() {}

    static void register() {
        int t = UmvContent.TIER;
        r("embers.rift_bore", 88, -3, new ItemStack(UmvContent.riftBore), "rift_bore", true)
            .requires("embers.bore", "embers.ember_singularity")
            .unlock(Unlock.seen(new ItemStack(UmvContent.riftBore)), Unlock.gtTier(t));
        r("embers.spacetime_armour", 90, -3, new ItemStack(UmvContent.ARMOUR[1]), "spacetime_armour", true)
            .requires("embers.rift_bore", "embers.ashen_armour")
            .unlock(Unlock.seen(new ItemStack(UmvContent.ARMOUR[1])), Unlock.gtTier(t));
        ItemStack head = ForgedMaterials.known(UmvForged.MATERIAL)
            ? ToolParts.make(ToolParts.HEAD_PICKAXE, UmvForged.MATERIAL)
            : new ItemStack(Content.socketFrame, 1, t);
        r("embers.starborn", 92, -3, head, "starborn", true).requires("confluence.forged_tools")
            .unlock(Unlock.gtTier(t));
        r("embers.spacetime_frame", 88, -1, new ItemStack(Content.socketFrame, 1, t), "spacetime_frame", true)
            .requires("embers.cosmic_frame")
            .unlock(Unlock.seen(new ItemStack(Content.socketFrame, 1, t)), Unlock.gtTier(t));
        r("embers.spacetime_runes", 90, -1, new ItemStack(UmvContent.runeBefore, 1, t), "spacetime_runes", true)
            .requires("embers.cosmic_runes")
            .unlock(
                Unlock.seen(new ItemStack(UmvContent.runeBefore, 1, t)),
                Unlock.seen(new ItemStack(UmvContent.runeAfter, 1, t)),
                Unlock.gtTier(t));
        r("embers.set_of_sets", 92, -1, new ItemStack(UmvContent.ARMOUR[0]), "set_of_sets", true)
            .requires("embers.spacetime_runes", "embers.spacetime_armour", "embers.constellation_sets")
            .unlock(Unlock.gtTier(t));
        r("embers.umv_augments", 88, 1, new ItemStack(Content.superheater, 1, t), "umv_augments", false)
            .requires("embers.uhv_augments")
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
