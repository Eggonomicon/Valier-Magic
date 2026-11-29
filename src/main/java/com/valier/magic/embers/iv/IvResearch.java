package com.valier.magic.embers.iv;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Page;
import com.valier.magic.codex.Research;
import com.valier.magic.codex.Unlock;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.codex.EmbersResearch;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.forged.ToolParts;

/**
 * The IV entries on the Ember tab (columns 32 to 36): text {@code valiermagic.embers.codex.page.<page>.desc}, a Valier
 * note {@code valiermagic.embers.codex.note.<page>}, and the recipe of the entry's icon.
 */
final class IvResearch {

    private IvResearch() {}

    static void register() {
        r("embers.astral_frame", 32, -4, new ItemStack(Content.socketFrame, 1, 5), "astral_frame", true)
            .requires("embers.celestial_frame", "basics.iv")
            .unlock(Unlock.seen(new ItemStack(Content.socketFrame, 1, 5)));
        r("embers.ember_turbine", 32, -2, new ItemStack(IvContent.emberTurbine), "ember_turbine", true).round()
            .requires("embers.dynamo", "basics.iv")
            .unlock(
                Unlock.seen(new ItemStack(IvContent.emberTurbine)),
                Unlock.seen(new ItemStack(IvContent.astraliteRotor)));
        r("embers.archaic_geysers", 34, -1, new ItemStack(IvContent.geyserTap), "archaic_geysers", true)
            .requires("embers.ember_turbine", "embers.siphon")
            .unlock(
                Unlock.seen(new ItemStack(IvContent.geyserTap)),
                Unlock.seen(new ItemStack(IvContent.archaicGeyser)));
        r("embers.beam_cannon", 34, -3, new ItemStack(IvContent.beamCannon), "beam_cannon", true)
            .requires("embers.ev_augments", "basics.iv")
            .unlock(Unlock.seen(new ItemStack(IvContent.beamCannon)));
        r("embers.iv_augments", 32, 0, new ItemStack(EvContent.focalLens, 1, 5), "iv_augments", true)
            .requires("embers.ev_augments", "basics.iv")
            .unlock(
                Unlock.seen(new ItemStack(Content.superheater, 1, 5)),
                Unlock.seen(new ItemStack(EvContent.focalLens, 1, 5)),
                Unlock.seen(new ItemStack(EvContent.shiftingScales, 1, 5)));
        r("embers.tungstensteel_runes", 32, 2, new ItemStack(IvContent.runeSight, 1, 5), "tungstensteel_runes", false)
            .requires("embers.titanium_runes", "basics.iv")
            .unlock(
                Unlock.seen(new ItemStack(IvContent.runeSight, 1, 5)),
                Unlock.seen(new ItemStack(IvContent.runeAnchoring, 1, 5)));
        r("embers.iv_weapons", 34, 3, new ItemStack(IvContent.grandhammer), "iv_weapons", true)
            .requires("embers.ember_weapons", "basics.iv")
            .unlock(Unlock.seen(new ItemStack(IvContent.grandhammer)), Unlock.seen(new ItemStack(IvContent.tyrfing)));
        ItemStack head = ToolParts.item == null ? new ItemStack(IvContent.astraliteRotor)
            : ToolParts.make(ToolParts.HEAD_PICKAXE, IvContent.ASTRALITE);
        r("embers.astral_parts", 36, 1, head, "astral_parts", false).requires("confluence.material_traits", "basics.iv")
            .unlock(Unlock.seen("plateAstralite"), Unlock.seen(head));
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
