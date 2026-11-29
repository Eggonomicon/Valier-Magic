package com.valier.magic.embers.luv;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Page;
import com.valier.magic.codex.Research;
import com.valier.magic.codex.Unlock;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.codex.EmbersResearch;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;

/**
 * The LuV entries on the Ember tab (columns 40 to 42): text {@code valiermagic.embers.codex.page.<page>.desc}, a Valier
 * note {@code valiermagic.embers.codex.note.<page>}, and the recipe of the entry's icon. They follow the IV basics
 * entry (the Basics tab's last age so far) and open when the item is seen or the player reaches LuV.
 */
final class LuvResearch {

    private LuvResearch() {}

    static void register() {
        r("embers.dawn_reactor", 40, -2, new ItemStack(LuvContent.dawnReactor), "dawn_reactor", true).round()
            .requires("embers.crystal_cell", "basics.iv")
            .unlock(Unlock.seen(new ItemStack(LuvContent.dawnReactor)), Unlock.gtTier(6));
        r("embers.socket_frame_vii", 40, -4, new ItemStack(Content.socketFrame, 1, 6), "socket_frame_vii", true)
            .requires("embers.celestial_frame", "basics.iv")
            .unlock(Unlock.seen(new ItemStack(Content.socketFrame, 1, 6)), Unlock.gtTier(6));
        r("embers.ember_charger", 42, -3, new ItemStack(LuvContent.emberCharger), "ember_charger", true)
            .requires("embers.dawn_reactor", "embers.siphon")
            .unlock(
                Unlock.seen(new ItemStack(LuvContent.emberCharger)),
                Unlock.seen(new ItemStack(LuvContent.emberCartridge)));
        r("embers.luv_augments", 40, 0, new ItemStack(LuvContent.cinderJet, 1, 6), "luv_augments", true)
            .requires("embers.ev_augments", "basics.iv")
            .unlock(
                Unlock.seen(new ItemStack(LuvContent.cinderJet, 1, 6)),
                Unlock.seen(new ItemStack(LuvContent.inflictorGem, 1, 6)),
                Unlock.gtTier(6));
        r("embers.hssg_runes", 40, 2, new ItemStack(LuvContent.runePhasing, 1, 6), "hssg_runes", false)
            .requires("embers.titanium_runes", "basics.iv")
            .unlock(
                Unlock.seen(new ItemStack(LuvContent.runePhasing, 1, 6)),
                Unlock.seen(new ItemStack(LuvContent.runeRebirth, 1, 6)),
                Unlock.gtTier(6));
        ItemStack hammer = ForgedTools.make(ToolParts.HEAD_HAMMER, LuvContent.headMaterial(), "Steel", "Steel");
        r(
            "embers.dawnforged_tools",
            42,
            2,
            hammer != null ? hammer : new ItemStack(LuvContent.forgedHammer),
            "dawnforged_tools",
            true).requires("confluence.forged_tools", "basics.iv")
                .unlock(
                    Unlock.seen(new ItemStack(LuvContent.forgedHammer)),
                    Unlock.seen(new ItemStack(LuvContent.forgedExcavator)),
                    Unlock.gtTier(6));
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
