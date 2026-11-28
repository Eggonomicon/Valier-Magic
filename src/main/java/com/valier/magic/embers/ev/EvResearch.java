package com.valier.magic.embers.ev;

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
 * The EV entries on the Ember tab (columns 24 to 28): text {@code valiermagic.embers.codex.page.<page>.desc}, a Valier
 * note {@code valiermagic.embers.codex.note.<page>}, and the recipe of the entry's icon.
 */
final class EvResearch {

    private EvResearch() {}

    static void register() {
        r("embers.celestial_frame", 24, -4, new ItemStack(Content.socketFrame, 1, 4), "celestial_frame", true)
            .requires("embers.inferno_forge", "basics.ev")
            .unlock(Unlock.seen(new ItemStack(Content.socketFrame, 1, 4)));
        r("embers.exchange_tablet", 24, -2, new ItemStack(EvContent.exchangeTablet), "exchange_tablet", true).round()
            .requires("embers.inferno_forge", "basics.ev")
            .unlock(
                Unlock.seen(new ItemStack(EvContent.exchangeTablet)),
                Unlock.seen(new ItemStack(EvContent.aspectAsh)));
        r("embers.ember_injector", 26, -3, new ItemStack(EvContent.emberInjector), "ember_injector", true)
            .requires("embers.exchange_tablet")
            .unlock(Unlock.seen(new ItemStack(EvContent.emberInjector)));
        r("embers.crystal_cell", 28, -3, new ItemStack(EvContent.crystalCell), "crystal_cell", true)
            .requires("embers.ember_injector", "embers.copper_cell")
            .unlock(Unlock.seen(new ItemStack(EvContent.crystalCell)));
        r("embers.wildfire_core", 26, -1, new ItemStack(EvContent.wildfireCore), "wildfire_core", false)
            .requires("embers.exchange_tablet")
            .unlock(Unlock.seen(new ItemStack(EvContent.wildfireCore)));
        r("embers.accelerators", 28, -1, new ItemStack(EvContent.combustionChamber), "accelerators", true)
            .requires("embers.wildfire_core", "embers.heat_coil")
            .unlock(
                Unlock.seen(new ItemStack(EvContent.combustionChamber)),
                Unlock.seen(new ItemStack(EvContent.catalyticPlug)));
        r("embers.ev_augments", 24, 0, new ItemStack(EvContent.eldritchInsignia, 1, 4), "ev_augments", false)
            .requires("embers.hv_augments", "basics.ev")
            .unlock(
                Unlock.seen(new ItemStack(EvContent.eldritchInsignia, 1, 4)),
                Unlock.seen(new ItemStack(EvContent.intelligentApparatus, 1, 4)),
                Unlock.seen(new ItemStack(EvContent.focalLens, 1, 4)),
                Unlock.seen(new ItemStack(EvContent.shiftingScales, 1, 4)));
        r("embers.titanium_runes", 24, 2, new ItemStack(EvContent.runeFlightStep, 1, 4), "titanium_runes", false)
            .requires("confluence.stainless_runes", "basics.ev")
            .unlock(
                Unlock.seen(new ItemStack(EvContent.runeFlightStep, 1, 4)),
                Unlock.seen(new ItemStack(EvContent.runeStillness, 1, 4)));
        r("embers.ashen_armour", 26, 2, new ItemStack(EvContent.ashenCloak), "ashen_armour", true)
            .requires("embers.exchange_tablet")
            .unlock(Unlock.seen(new ItemStack(EvContent.ashenCloth)), Unlock.seen(new ItemStack(EvContent.ashenCloak)));
        r("embers.ember_weapons", 26, 4, new ItemStack(EvContent.blazingRay), "ember_weapons", true)
            .requires("embers.caster_orb", "embers.wildfire_core")
            .unlock(
                Unlock.seen(new ItemStack(EvContent.blazingRay)),
                Unlock.seen(new ItemStack(EvContent.cinderStaff)));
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
