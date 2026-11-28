package com.valier.magic.sorcery.codex;

import java.util.List;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Page;
import com.valier.magic.codex.Research;
import com.valier.magic.codex.School;
import com.valier.magic.codex.Unlock;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.item.ItemComponent;

/**
 * Valier Sorcery's research: the shared Basics tab (the codex and the GregTech ages, which both schools build on) and
 * the Sorcery tab, from the first look at the night sky to the Starlight Crafting Altar. Unlocks follow the sky's own
 * ways where they fit (observing the night sky, the first craft by starlight) and the items made on the way. The old
 * Astral Tome chapters (Knowledge tiers) are converted once.
 */
public final class SorceryResearch {

    public static final String BASICS = "basics", SORCERY = "sorcery";

    private SorceryResearch() {}

    public static void register() {
        Codex.tab(BASICS, new ItemStack(SorceryItems.tome), "valiermagic.codex.tab.basics", School.SHARED, 0);
        Codex.tab(
            SORCERY,
            new ItemStack(SorceryBlocks.luminousTable),
            "valiermagic.codex.tab.sorcery",
            School.SORCERY,
            20);

        // ---- Basics: the codex and the GregTech ages
        r("basics.codex", BASICS, 0, 0, new ItemStack(SorceryItems.tome)).round()
            .pages(Page.text(t("basics.codex.1")), Page.text(t("basics.codex.2")), Page.note(t("basics.codex.note")));
        String[] ages = { null, "lv", "mv", "hv", "ev", "iv" };
        String prev = "basics.codex";
        for (int tier = 1; tier < ages.length; tier++) {
            String id = "basics." + ages[tier];
            r(id, BASICS, 2 * tier, tier % 2 == 0 ? 1 : -1, circuit(tier)).requires(prev)
                .unlock(Unlock.gtTier(tier))
                .pages(Page.text(t(id + ".1")));
            prev = id;
        }

        // ---- Sorcery: discovery
        r("sorcery.discovery", SORCERY, 0, 0, new ItemStack(SorceryItems.tome)).round()
            .requires("basics.codex")
            .unlock(Unlock.seen(new ItemStack(SorceryItems.tome)))
            .pages(Page.text("valiersorcery.tome.discovery.1"), Page.text("valiersorcery.tome.discovery.2"));
        r("sorcery.credits", SORCERY, -2, 2, new ItemStack(Items.writable_book)).requires("sorcery.discovery")
            .pages(Page.text("valiersorcery.tome.credits.1"), Page.text("valiersorcery.tome.credits.2"));
        r("sorcery.resources", SORCERY, 2, -1, new ItemStack(SorceryItems.rockCrystal)).requires("sorcery.discovery")
            .unlock(
                Unlock.pickedUp(new ItemStack(SorceryItems.rockCrystal, 1, OreDictionary.WILDCARD_VALUE)),
                Unlock.pickedUp("gemAquamarine"))
            .pages(Page.text("valiersorcery.tome.discovery.3"));
        r("sorcery.marble", SORCERY, 0, 2, new ItemStack(SorceryBlocks.marble, 1, SorceryBlocks.marble.meta("bricks")))
            .requires("sorcery.discovery")
            .pages(Page.text("valiersorcery.tome.discovery.5"));
        r("sorcery.wand", SORCERY, 2, 1, new ItemStack(SorceryItems.wand)).requires("sorcery.discovery")
            .unlock(Unlock.seen(new ItemStack(SorceryItems.wand)))
            .pages(Page.text("valiersorcery.tome.discovery.4"), Page.recipe(new ItemStack(SorceryItems.wand)));
        r("sorcery.observation", SORCERY, 2, -3, new ItemStack(Items.ender_eye)).hidden()
            .requires("sorcery.wand")
            .unlock(
                Unlock.event("sorcery.observed")
                    .hint("valiermagic.codex.hint.sorcery.observed"))
            .pages(Page.text(t("sorcery.observation.1")), Page.text(t("sorcery.observation.2")));
        r("sorcery.luminous_table", SORCERY, 4, 0, new ItemStack(SorceryBlocks.luminousTable)).round()
            .requires("sorcery.resources", "basics.lv")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.luminousTable)))
            .pages(
                Page.text("valiersorcery.tome.discovery.6"),
                Page.recipe(new ItemStack(SorceryBlocks.luminousTable)));

        // ---- Sorcery: crafting by starlight (LV)
        r("sorcery.basic_craft", SORCERY, 6, 0, ItemComponent.make(ItemComponent.PARCHMENT, 1))
            .requires("sorcery.luminous_table")
            .unlock(
                Unlock.event("sorcery.table.crafted")
                    .hint("valiermagic.codex.hint.sorcery.table.crafted"))
            .pages(
                Page.text("valiersorcery.tome.basic_craft.1"),
                Page.text("valiersorcery.tome.basic_craft.2"),
                Page.text("valiersorcery.tome.basic_craft.3"),
                Page.recipe(ItemComponent.make(ItemComponent.PARCHMENT, 1)));
        r("sorcery.lens", SORCERY, 8, -2, new ItemStack(SorceryBlocks.lens, 1, 0)).requires("sorcery.basic_craft")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.lens, 1, 0)))
            .pages(Page.text("valiersorcery.tome.basic_craft.7"), Page.recipe(new ItemStack(SorceryBlocks.lens, 1, 0)));
        r("sorcery.generator", SORCERY, 8, 2, new ItemStack(SorceryBlocks.starlightGenerator, 1, 0))
            .requires("sorcery.basic_craft")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.starlightGenerator, 1, 0)))
            .pages(
                Page.text("valiersorcery.tome.basic_craft.4"),
                Page.recipe(new ItemStack(SorceryBlocks.starlightGenerator, 1, 0)));
        r("sorcery.starlit_crystal", SORCERY, 8, 0, new ItemStack(SorceryItems.starlitCrystal))
            .requires("sorcery.basic_craft")
            .unlock(Unlock.seen(new ItemStack(SorceryItems.starlitCrystal, 1, OreDictionary.WILDCARD_VALUE)))
            .pages(
                Page.text("valiersorcery.tome.basic_craft.6"),
                Page.recipe(new ItemStack(SorceryItems.starlitCrystal)));

        // ---- Sorcery: liquid starlight and Starmetal (MV)
        r("sorcery.lightwell", SORCERY, 10, 0, new ItemStack(SorceryBlocks.lightwell)).round()
            .requires("sorcery.basic_craft", "basics.mv")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.lightwell)))
            .pages(Page.text("valiersorcery.tome.basic_craft.8"), Page.recipe(new ItemStack(SorceryBlocks.lightwell)));
        r("sorcery.starmetal", SORCERY, 12, -1, ore("dustStarmetal", new ItemStack(Items.iron_ingot)))
            .requires("sorcery.lightwell")
            .unlock(Unlock.seen("dustStarmetal"), Unlock.seen("ingotStarmetal"))
            .pages(Page.text("valiersorcery.tome.basic_craft.9"), Page.recipe(ore("dustStarmetal", null)));
        r("sorcery.generator2", SORCERY, 12, 2, new ItemStack(SorceryBlocks.starlightGenerator, 1, 1))
            .requires("sorcery.generator", "sorcery.starmetal")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.starlightGenerator, 1, 1)))
            .pages(
                Page.text(t("sorcery.generator2.1")),
                Page.recipe(new ItemStack(SorceryBlocks.starlightGenerator, 1, 1)));
        r("sorcery.altar", SORCERY, 14, 0, new ItemStack(SorceryBlocks.starlightAltar)).round()
            .requires("sorcery.starmetal")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.starlightAltar)))
            .pages(
                Page.text("valiersorcery.tome.basic_craft.10"),
                Page.recipe(new ItemStack(SorceryBlocks.starlightAltar)));
        r("sorcery.ember_lens", SORCERY, 16, -2, new ItemStack(SorceryBlocks.lens, 1, 1))
            .requires("sorcery.altar", "sorcery.lens")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.lens, 1, 1)))
            .pages(
                Page.text(t("sorcery.ember_lens.1")),
                Page.note(t("sorcery.ember_lens.note")),
                Page.recipe(new ItemStack(SorceryBlocks.lens, 1, 1)));

        // The old Astral Tome chapters.
        Codex.migration("sorcery.knowledge", (player, data) -> {
            int tier = Knowledge.tier(player);
            if (tier >= Knowledge.Tier.DISCOVERY.ordinal()) {
                data.done.add("basics.codex");
                data.done.add("sorcery.discovery");
            }
            if (tier >= Knowledge.Tier.BASIC_CRAFT.ordinal()) {
                data.done.add("sorcery.resources");
                data.done.add("sorcery.luminous_table");
                data.done.add("sorcery.basic_craft");
            }
        });
    }

    static Research r(String id, String tab, int col, int row, ItemStack icon) {
        return Codex.research(id, tab, col, row, icon, "valiermagic.research." + id);
    }

    /** Lang key of a research text: valiermagic.research.<id>.<n>. */
    static String t(String rest) {
        return "valiermagic.research." + rest;
    }

    /** A GregTech circuit of {@code tier} for the age's icon (redstone if GregTech has none). */
    static ItemStack circuit(int tier) {
        ItemStack s = ore(Unlock.CIRCUITS[tier], null);
        return s != null ? s : new ItemStack(Items.redstone);
    }

    static ItemStack ore(String name, ItemStack fallback) {
        List<ItemStack> l = OreDictionary.getOres(name);
        if (l.isEmpty()) return fallback;
        ItemStack s = l.get(0)
            .copy();
        if (s.getItemDamage() == OreDictionary.WILDCARD_VALUE) s.setItemDamage(0);
        s.stackSize = 1;
        return s;
    }
}
