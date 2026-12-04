package com.valier.magic.embers.forged;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Page;
import com.valier.magic.codex.Research;
import com.valier.magic.codex.Unlock;
import com.valier.magic.embers.codex.EmbersResearch;

/**
 * Forged tools on the Confluence tab of the research map, below the hybrid machines (rows 3 to 5):
 * <ul>
 * <li>Forged Parts: the part stamps and the assembler route; unlocked by the first part of any kind made
 * ({@code embers.tool.part.<kind>}) or holding one.</li>
 * <li>Forged Tools: assembling at the Dawnstone Anvil; unlocked by the first tool assembled ({@code embers.tool.made})
 * or holding one.</li>
 * <li>Then, once their requirements are done: Swapping and Repair, Material Traits, Rune Etching (with the Rune
 * Scribe) and Folding (with the Starforge).</li>
 * </ul>
 * Lang: {@code valiermagic.research.<id>} (title), {@code .1}, {@code .2} (pages), hints
 * {@code valiermagic.codex.hint.embers.tool.*}.
 */
final class ForgedResearch {

    private ForgedResearch() {}

    static void register() {
        String tab = EmbersResearch.CONFLUENCE;
        List<Unlock> parts = new ArrayList<>();
        for (String k : ToolParts.KIND_NAMES)
            if (k != null) parts.add(event("embers.tool.part." + k, "embers.tool.part")); // 1.7: kinds 10-19 unused
        for (int k = 0; k < ToolParts.KINDS; k++) parts.add(Unlock.seen(new ItemStack(ToolParts.item, 1, k)));
        r(tab, "confluence.forged_parts", 0, 3, ToolParts.make(ToolParts.HEAD_PICKAXE, "Bronze"), true)
            .requires("embers.stamper", "embers.dawnstone_anvil")
            .unlock(parts.toArray(new Unlock[0]));
        List<Unlock> tools = new ArrayList<>();
        tools.add(event("embers.tool.made", "embers.tool.made"));
        for (int k = 0; k < 4; k++) tools.add(Unlock.seen(new ItemStack(ForgedTools.TOOLS[k])));
        ItemStack pick = ForgedTools.make(ToolParts.HEAD_PICKAXE, "Bronze", "Bronze", "Wood");
        r(tab, "confluence.forged_tools", 2, 3, pick == null ? new ItemStack(ForgedTools.TOOLS[0]) : pick, false)
            .round()
            .requires("confluence.forged_parts")
            .unlock(tools.toArray(new Unlock[0]));
        r(tab, "confluence.forged_repair", 2, 5, new ItemStack(com.valier.magic.embers.Content.tinkerHammer), false)
            .requires("confluence.forged_tools");
        r(tab, "confluence.material_traits", 4, 5, ToolParts.make(ToolParts.HEAD_PICKAXE, "Dawnstone"), false)
            .requires("confluence.forged_tools");
        r(tab, "confluence.rune_etching", 4, 3, ToolParts.make(ToolParts.BINDING, "Steel"), false)
            .requires("confluence.forged_parts", "confluence.rune_scribe");
        r(tab, "confluence.part_folding", 6, 3, ToolParts.make(ToolParts.HEAD_PICKAXE, "Steel"), false)
            .requires("confluence.forged_parts", "confluence.starforge");
        r(tab, "confluence.part_reinforcing", 6, 5, new ItemStack(ForgedTier.reinforcingMesh, 1, 1), false)
            .requires("confluence.forged_repair")
            .unlock(event("embers.tool.reinforced", "embers.tool.reinforced"));
    }

    private static Unlock event(String key, String hint) {
        return Unlock.event(key)
            .hint("valiermagic.codex.hint." + hint);
    }

    /** A research with two text pages and, if {@code recipe}, its icon's recipe page. */
    private static Research r(String tab, String id, int col, int row, ItemStack icon, boolean recipe) {
        String base = "valiermagic.research." + id;
        Research res = Codex.research(id, tab, col, row, icon, base);
        List<Page> pages = new ArrayList<>();
        pages.add(Page.text(base + ".1"));
        pages.add(Page.text(base + ".2"));
        if (recipe) pages.add(Page.recipe(icon));
        res.pages(pages.toArray(new Page[0]));
        return res;
    }
}
