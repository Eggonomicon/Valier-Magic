package com.valier.magic.forgecraft;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.item.ItemStack;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Page;
import com.valier.magic.codex.Research;
import com.valier.magic.codex.School;
import com.valier.magic.codex.Unlock;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;

/**
 * Forgecraft's tab in the Codex (1.7): columns by GT age (Steam on the left), entries opened by progress, as the
 * Confluence's are. Texts {@code valiermagic.research.forge.<id>.<n>}.
 */
final class ForgeResearch {

    private ForgeResearch() {}

    static final String TAB = "forgecraft", P = "forge.";

    static int col(int age) {
        return 2 * age;
    }

    static Research entry(String id, int col, int row, ItemStack icon) {
        return Codex.research(P + id, TAB, col, row, icon, "valiermagic.research." + P + id);
    }

    static Page text(String id, int n) {
        return Page.text("valiermagic.research." + P + id + "." + n);
    }

    static ItemStack piece(int p, String metal) {
        ItemStack s = ForgedGear.sample(p, metal, metal);
        return s != null ? s : new ItemStack(ForgedGear.ITEMS[p]);
    }

    static ItemStack tool(int kind, String metal) {
        ItemStack s = ForgedTools.make(ForgedTools.headKind(kind), metal, metal, metal);
        return s != null ? s : new ItemStack(ForgedTools.TOOLS[kind]);
    }

    static void register() {
        Codex.tab(TAB, piece(ForgedGear.CHEST, "Steel"), "valiermagic.codex.tab.forgecraft", School.SHARED, 35);
        int steam = col(0), lv = col(1), mv = col(2), hv = col(3), iv = col(5);
        entry("forgecraft", steam, 0, piece(ForgedGear.CHEST, "Bronze")).round()
            .requires("confluence.forged_tools")
            .unlock(Unlock.event("embers.tool.made"))
            .pages(text("forgecraft", 1), text("forgecraft", 2));
        entry("forged_armour", steam, 2, piece(ForgedGear.HELMET, "Bronze")).requires(P + "forgecraft")
            .unlock(Unlock.event("embers.tool.made"))
            .pages(
                text("forged_armour", 1),
                text("forged_armour", 2),
                text("forged_armour", 3),
                Page.recipe(ItemLining.of(ItemLining.WOOL)),
                Page.recipe(
                    new ItemStack(com.valier.magic.embers.forged.ForgedTier.partStampRaw, 1, ToolParts.PLATING_CHEST)),
                text("forged_armour", 4));
        entry("forged_shield", steam + 1, 2, piece(ForgedGear.SHIELD, "Bronze")).requires(P + "forged_armour")
            .unlock(Unlock.event("embers.tool.made"))
            .pages(text("forged_shield", 1), text("forged_shield", 2));
        entry("metal_traits", steam, 4, ToolParts.make(ToolParts.HEAD_PICKAXE, "Lead")).requires(P + "forgecraft")
            .unlock(Unlock.event("embers.tool.made"))
            .pages(text("metal_traits", 1), text("metal_traits", 2), text("metal_traits", 3));
        entry("mastery", steam + 1, 4, new ItemStack(com.valier.magic.embers.Content.tinkerHammer))
            .requires(P + "forgecraft")
            .unlock(Unlock.event("embers.tool.made"), Unlock.event("forge.mastery"))
            .pages(text("mastery", 1), text("mastery", 2), text("mastery", 3));
        entry("forged_bow", lv, 3, piece(ForgedGear.BOW, "Steel")).requires(P + "forged_shield")
            .unlock(Unlock.gtTier(1))
            .pages(
                text("forged_bow", 1),
                text("forged_bow", 2),
                Page.recipe(ItemForgedAmmo.of(ItemForgedAmmo.ARROW, "Steel", 4)));
        entry("felling_axe", lv, 5, tool(6, "Steel")).requires(P + "forgecraft")
            .unlock(Unlock.gtTier(1))
            .pages(text("felling_axe", 1), text("felling_axe", 2));
        entry("scythe", lv + 1, 5, tool(7, "Steel")).requires(P + "forgecraft")
            .unlock(Unlock.gtTier(1))
            .pages(text("scythe", 1));
        entry("sealed_linings", mv, 2, ItemLining.of(ItemLining.BIO)).requires(P + "forged_armour")
            .unlock(Unlock.gtTier(2))
            .pages(text("sealed_linings", 1), text("sealed_linings", 2), Page.recipe(ItemLining.of(ItemLining.BIO)));
        entry("braces", hv, 2, ItemBrace.of(ForgeAges.BRACE_HV)).requires(P + "forged_armour")
            .unlock(Unlock.gtTier(3))
            .pages(
                text("braces", 1),
                text("braces", 2),
                text("braces", 3),
                Page.recipe(ItemBrace.of(ForgeAges.BRACE_HV)));
        entry("forged_crossbow", hv, 3, piece(ForgedGear.CROSSBOW, "StainlessSteel")).requires(P + "forged_bow")
            .unlock(Unlock.gtTier(3))
            .pages(
                text("forged_crossbow", 1),
                Page.recipe(ItemForgedAmmo.of(ItemForgedAmmo.BOLT, "StainlessSteel", 2)));
        entry("grand_forge", hv, 7, new ItemStack(ForgeContent.forgeController)).requires(P + "mastery")
            .unlock(Unlock.gtTier(3))
            .pages(
                text("grand_forge", 1),
                text("grand_forge", 2),
                structure(),
                Page.recipe(new ItemStack(ForgeContent.forgeController)),
                Page.recipe(new ItemStack(ForgeContent.forgeCore)),
                Page.recipe(ItemForgePattern.of(ItemForgePattern.ASSEMBLE)));
        entry("masterwork", iv, 4, piece(ForgedGear.CHEST, "TungstenSteel")).requires(P + "mastery")
            .unlock(Unlock.gtTier(5))
            .pages(text("masterwork", 1));
        entry(
            "confluence_plate_curve",
            hv + 1,
            2,
            new ItemStack(com.valier.magic.confluence.gear.GearContent.chestplate))
                .requires(P + "braces", "confluence.confluence_plate")
                .unlock(Unlock.gtTier(3))
                .pages(text("confluence_plate_curve", 1));
        // 1.7.1
        entry("armour_cuts", steam, 3, ItemArmourCut.of(ForgedGear.CUT_ROBED)).requires(P + "forged_armour")
            .unlock(Unlock.event("embers.tool.made"))
            .pages(
                text("armour_cuts", 1),
                text("armour_cuts", 2),
                text("armour_cuts", 3),
                Page.recipe(ItemArmourCut.of(ForgedGear.CUT_ROBED)),
                Page.recipe(ItemArmourCut.of(ForgedGear.CUT_KNIGHT)),
                Page.recipe(ItemArmourCut.of(ForgedGear.CUT_MAGE)),
                Page.recipe(ItemArmourCut.of(ForgedGear.CUT_ASTERWING)));
        entry("layering", mv, 4, ToolParts.make(ToolParts.PLATING_CHEST, "Aluminium")).requires(P + "metal_traits")
            .unlock(Unlock.gtTier(2))
            .pages(text("layering", 1), text("layering", 2));
        entry("armour_cores", col(7), 2, piece(ForgedGear.CHEST, "NovaAlloy")).requires(P + "braces")
            .unlock(Unlock.gtTier(7))
            .pages(text("armour_cores", 1), text("armour_cores", 2));
        entry("late_plates", col(11), 2, piece(ForgedGear.CHEST, "TranscendentSunsteel")).requires(P + "armour_cores")
            .unlock(Unlock.gtTier(11))
            .pages(text("late_plates", 1));
    }

    /** The 3x3x3 Grand Forge, bottom layer first: K casing or hatch, A the controller (facing you), C the core. */
    static Page structure() {
        String[][] layers = { { "KKK", "KKK", "KAK" }, { "KKK", "KCK", "KKK" }, { "KKK", "KKK", "KKK" } };
        Map<Character, ItemStack> legend = new HashMap<>();
        legend.put('K', new ItemStack(ForgeContent.forgeCasing));
        legend.put('C', new ItemStack(ForgeContent.forgeCore));
        legend.put('A', new ItemStack(ForgeContent.forgeController));
        return Page.multiblock("valiermagic.research.forge.grand_forge.layers", layers, legend);
    }

    static ItemStack hatch() {
        return new ItemStack(AthanorContent.hatch);
    }
}
