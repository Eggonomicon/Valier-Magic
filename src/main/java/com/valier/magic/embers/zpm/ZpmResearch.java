package com.valier.magic.embers.zpm;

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
 * The ZPM entries on the Ember tab (columns 48 to 52): text {@code valiermagic.embers.codex.page.<page>.desc}, a Valier
 * note {@code valiermagic.embers.codex.note.<page>}, and the recipe of the entry's icon. Each needs the EV entry it
 * grows from and opens at ZPM (a ZPM circuit held or crafted) or on seeing its item.
 */
final class ZpmResearch {

    private ZpmResearch() {}

    static void register() {
        r("embers.infusion_matrix", 48, -2, new ItemStack(ZpmContent.infusionMatrix), "infusion_matrix", true).round()
            .requires("embers.exchange_tablet", "confluence.material_traits")
            .unlock(
                Unlock.gtTier(7),
                Unlock.seen(new ItemStack(ZpmContent.infusionMatrix)),
                Unlock.event("embers.zpm.infused")
                    .hint("valiermagic.codex.hint.embers.zpm.infused"));
        r("embers.starlit_parts", 48, 0, new ItemStack(ZpmContent.starlitPart, 1, 0), "starlit_parts", true)
            .requires("confluence.astral_forge")
            .unlock(Unlock.gtTier(7), Unlock.seen(new ItemStack(ZpmContent.starlitPart)));
        r("embers.zpm_frame", 50, -4, new ItemStack(Content.socketFrame, 1, 7), "zpm_frame", true)
            .requires("embers.celestial_frame")
            .unlock(Unlock.gtTier(7), Unlock.seen(new ItemStack(Content.socketFrame, 1, 7)));
        r("embers.naquadah_runes", 50, 2, new ItemStack(ZpmContent.runeStorm, 1, 7), "naquadah_runes", false)
            .requires("embers.titanium_runes")
            .unlock(
                Unlock.gtTier(7),
                Unlock.seen(new ItemStack(ZpmContent.runeStorm, 1, 7)),
                Unlock.seen(new ItemStack(ZpmContent.runeStillwater, 1, 7)));
        String core = ZpmContent.coreMaterial();
        ItemStack coreIcon = core == null ? new ItemStack(ZpmContent.emberCore) : ToolParts.make(ToolParts.CORE, core);
        r("embers.ember_core", 50, 0, coreIcon, "ember_core", true)
            .requires("embers.infusion_matrix", "confluence.forged_tools")
            .unlock(Unlock.gtTier(7), Unlock.seen(new ItemStack(ZpmContent.emberCore)));
        ItemStack novaHead = ToolParts.make(ToolParts.HEAD_PICKAXE, ZpmContent.NOVA);
        r(
            "embers.nova_tools",
            52,
            0,
            com.valier.magic.embers.forged.ForgedMaterials.known(ZpmContent.NOVA) ? novaHead
                : new ItemStack(ZpmContent.emberCore),
            "nova_tools",
            false).requires("embers.ember_core")
                .unlock(Unlock.gtTier(7), Unlock.seen("plate" + ZpmContent.NOVA));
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
