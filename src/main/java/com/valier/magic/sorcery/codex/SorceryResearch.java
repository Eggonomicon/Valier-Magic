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
        recipeNotes();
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
        String[] ages = { null, "lv", "mv", "hv", "ev", "iv", "luv", "zpm", "uv", "uhv", "uev", "uiv", "umv", "uxv",
            "max" };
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

        // ---- Sorcery: the constellations, a wheel around the Looking Glass (MV)
        r("sorcery.looking_glass", SORCERY, WHEEL_COL, WHEEL_ROW, new ItemStack(SorceryItems.lookingGlass)).round()
            .requires("sorcery.observation", "basics.mv")
            .unlock(Unlock.seen(new ItemStack(SorceryItems.lookingGlass)))
            .pages(
                Page.text(t("sorcery.looking_glass.1")),
                Page.text("valiersorcery.tome.discovery.2"),
                Page.recipe(new ItemStack(SorceryItems.lookingGlass)));
        int n = com.valier.magic.sorcery.sky.Constellations.ALL.size();
        for (com.valier.magic.sorcery.sky.Constellation c : com.valier.magic.sorcery.sky.Constellations.ALL) {
            int[] cell = wheel(c.index, n);
            String id = com.valier.magic.sorcery.sky.Discovery.id(c);
            Research rc = Codex
                .research(
                    id,
                    SORCERY,
                    cell[0],
                    cell[1],
                    com.valier.magic.sorcery.item.ItemConstellationPaper.of(c),
                    "valiersorcery.constellation." + c.name)
                .requires("sorcery.looking_glass")
                .unlock(
                    Unlock.event(id)
                        .hint(
                            "valiermagic.codex.hint.constellation." + c.kind.name()
                                .toLowerCase()))
                .pages(
                    Page.text("valiermagic.research." + id + ".1"),
                    Page.note(
                        "valiermagic.codex.constellation." + c.kind.name()
                            .toLowerCase()))
                .hidden();
            if (c.kind == com.valier.magic.sorcery.sky.Constellation.Kind.MAJOR) rc.round();
        }

        // ---- Sorcery: HV
        r("sorcery.starmetal_lens", SORCERY, 14, -2, ItemComponent.make(ItemComponent.STARMETAL_LENS, 1))
            .requires("sorcery.starmetal", "basics.hv")
            .unlock(Unlock.seen(ItemComponent.make(ItemComponent.STARMETAL_LENS, 1)))
            .pages(
                Page.text(t("sorcery.starmetal_lens.1")),
                Page.recipe(ItemComponent.make(ItemComponent.STARMETAL_LENS, 1)));
        r("sorcery.resonant_crystal", SORCERY, 16, 0, new ItemStack(SorceryItems.starlitCrystal, 1, 3))
            .requires("sorcery.altar", "sorcery.starmetal_lens", "sorcery.starlit_crystal")
            .unlock(Unlock.seen(new ItemStack(SorceryItems.starlitCrystal, 1, 3)))
            .pages(
                Page.text(t("sorcery.resonant_crystal.1")),
                Page.recipe(new ItemStack(SorceryItems.starlitCrystal, 1, 3)));
        r("sorcery.generator3", SORCERY, 14, 2, new ItemStack(SorceryBlocks.starlightGenerator, 1, 2))
            .requires("sorcery.generator2", "sorcery.starmetal_lens")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.starlightGenerator, 1, 2)))
            .pages(
                Page.text(t("sorcery.generator3.1")),
                Page.recipe(new ItemStack(SorceryBlocks.starlightGenerator, 1, 2)));

        r("sorcery.attunement", SORCERY, 18, 0, new ItemStack(SorceryBlocks.attunementAltar)).round()
            .requires("sorcery.resonant_crystal", "sorcery.looking_glass")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.attunementAltar)))
            .pages(
                Page.text(t("sorcery.attunement.1")),
                Page.text(t("sorcery.attunement.2")),
                Page.note(t("sorcery.attunement.note")),
                Page.recipe(new ItemStack(SorceryBlocks.attunementAltar)));
        r("sorcery.constellation_gems", SORCERY, 20, 0, new ItemStack(SorceryItems.gems[0], 1, 3))
            .requires("sorcery.attunement")
            .unlock(
                Unlock.event("sorcery.attuned")
                    .hint("valiermagic.codex.hint.sorcery.attuned"))
            .pages(
                Page.text(t("sorcery.constellation_gems.1")),
                Page.text(t("sorcery.constellation_gems.2")),
                Page.recipe(new ItemStack(SorceryItems.gems[10], 1, 3)));

        r(
            "sorcery.part_attunement",
            SORCERY,
            20,
            -2,
            com.valier.magic.embers.forged.ToolParts
                .make(com.valier.magic.embers.forged.ToolParts.HEAD_PICKAXE, "Starmetal"))
                    .requires("sorcery.constellation_gems", "confluence.material_traits")
                    .pages(
                        Page.text(t("sorcery.part_attunement.1")),
                        Page.text(t("sorcery.part_attunement.2")),
                        Page.note(t("sorcery.part_attunement.note")));

        r("sorcery.rituals", SORCERY, 20, 2, new ItemStack(SorceryBlocks.ritualPedestal)).round()
            .requires("sorcery.constellation_gems")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.ritualPedestal)))
            .pages(
                Page.text(t("sorcery.rituals.1")),
                Page.text(t("sorcery.rituals.2")),
                Page.note(t("sorcery.rituals.note")),
                Page.recipe(new ItemStack(SorceryBlocks.ritualPedestal)));

        // ---- Sorcery: EV
        java.util.Map<Character, ItemStack> legend = new java.util.HashMap<>();
        legend.put('A', new ItemStack(SorceryBlocks.celestialAltar));
        legend.put('P', new ItemStack(SorceryBlocks.marble, 1, SorceryBlocks.marble.meta("pillar")));
        ItemStack starBlock = com.valier.magic.material.MagicMaterials
            .get(com.valier.magic.material.MagicMaterial.STARMETAL, gregtech.api.enums.OrePrefixes.block, 1);
        if (starBlock != null) legend.put('S', starBlock);
        String[][] layers = { { "P   P", "     ", "  A  ", "     ", "P   P" },
            { "P   P", "     ", "     ", "     ", "P   P" }, { "S   S", "     ", "     ", "     ", "S   S" } };
        r("sorcery.celestial_altar", SORCERY, 22, 0, new ItemStack(SorceryBlocks.celestialAltar)).round()
            .requires("sorcery.altar", "basics.ev")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.celestialAltar)))
            .pages(
                Page.text(t("sorcery.celestial_altar.1")),
                Page.multiblock(t("sorcery.celestial_altar.layers"), layers, legend),
                Page.text(t("sorcery.celestial_altar.2")),
                Page.recipe(new ItemStack(SorceryBlocks.celestialAltar)));
        r("sorcery.celestial_crystal", SORCERY, 24, -1, new ItemStack(SorceryItems.starlitCrystal, 1, 4))
            .requires("sorcery.celestial_altar", "sorcery.resonant_crystal")
            .unlock(Unlock.seen(new ItemStack(SorceryItems.starlitCrystal, 1, 4)))
            .pages(
                Page.text(t("sorcery.celestial_crystal.1")),
                Page.recipe(new ItemStack(SorceryItems.starlitCrystal, 1, 4)),
                Page.recipe(new ItemStack(SorceryItems.gems[3], 1, 4)));
        r("sorcery.generator4", SORCERY, 16, 2, new ItemStack(SorceryBlocks.starlightGenerator, 1, 3))
            .requires("sorcery.generator3", "basics.ev")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.starlightGenerator, 1, 3)))
            .pages(
                Page.text(t("sorcery.generator4.1")),
                Page.recipe(new ItemStack(SorceryBlocks.starlightGenerator, 1, 3)));

        r("sorcery.ev_rituals", SORCERY, 24, 2, new ItemStack(SorceryItems.gems[8], 1, 4))
            .requires("sorcery.rituals", "sorcery.celestial_crystal")
            .pages(Page.text(t("sorcery.ev_rituals.1")), Page.note(t("sorcery.ev_rituals.note")));

        // ---- Sorcery: IV
        r("sorcery.network", SORCERY, 26, 0, new ItemStack(SorceryBlocks.starlightNode, 1, 0)).round()
            .requires("sorcery.celestial_altar", "basics.iv")
            .unlock(
                Unlock.seen(new ItemStack(SorceryBlocks.starlightNode, 1, 0)),
                Unlock.seen(new ItemStack(SorceryBlocks.starlightNode, 1, 1)))
            .pages(
                Page.text(t("sorcery.network.1")),
                Page.text(t("sorcery.network.2")),
                Page.note(t("sorcery.network.note")),
                Page.recipe(new ItemStack(SorceryBlocks.starlightNode, 1, 0)),
                Page.recipe(new ItemStack(SorceryBlocks.starlightNode, 1, 1)));
        r("sorcery.generator5", SORCERY, 18, 2, new ItemStack(SorceryBlocks.starlightGenerator, 1, 4))
            .requires("sorcery.generator4", "basics.iv")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.starlightGenerator, 1, 4)))
            .pages(
                Page.text(t("sorcery.generators.1")),
                Page.recipe(new ItemStack(SorceryBlocks.starlightGenerator, 1, 4)));

        // ---- Sorcery: LuV
        r("sorcery.crystal_pool", SORCERY, 28, -1, new ItemStack(SorceryBlocks.luvMachine, 1, 0)).round()
            .requires("sorcery.network", "basics.luv")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.luvMachine, 1, 0)))
            .pages(
                Page.text(t("sorcery.crystal_pool.1")),
                Page.note(t("sorcery.crystal_pool.note")),
                Page.recipe(new ItemStack(SorceryBlocks.luvMachine, 1, 0)));
        eternal();
        r(
            "sorcery.starlit_infusion",
            SORCERY,
            30,
            -2,
            com.valier.magic.embers.forged.ToolParts
                .make(com.valier.magic.embers.forged.ToolParts.HEAD_SWORD, "Titanium"))
                    .requires("sorcery.crystal_pool", "sorcery.part_attunement")
                    .pages(Page.text(t("sorcery.starlit_infusion.1")), Page.note(t("sorcery.starlit_infusion.note")));
        r("sorcery.observatory", SORCERY, 28, 1, new ItemStack(SorceryBlocks.luvMachine, 1, 1)).round()
            .requires("sorcery.network", "sorcery.looking_glass", "basics.luv")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.luvMachine, 1, 1)))
            .pages(
                Page.text(t("sorcery.observatory.1")),
                Page.text(t("sorcery.observatory.2")),
                Page.recipe(new ItemStack(SorceryBlocks.luvMachine, 1, 1)));
        r("sorcery.generator6", SORCERY, 20, 4, new ItemStack(SorceryBlocks.starlightGenerator, 1, 5))
            .requires("sorcery.generator5", "basics.luv")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.starlightGenerator, 1, 5)))
            .pages(
                Page.text(t("sorcery.generators.1")),
                Page.recipe(new ItemStack(SorceryBlocks.starlightGenerator, 1, 5)));

        // ---- Sorcery: ZPM
        r("sorcery.player_attunement", SORCERY, 30, 0, new ItemStack(SorceryItems.astralSigil)).round()
            .requires("sorcery.observatory", "basics.zpm")
            .unlock(Unlock.seen(new ItemStack(SorceryItems.astralSigil)))
            .pages(
                Page.text(t("sorcery.player_attunement.1")),
                Page.text(t("sorcery.player_attunement.2")),
                Page.note(t("sorcery.player_attunement.note")),
                Page.recipe(new ItemStack(SorceryItems.astralSigil)));
        r("sorcery.generator7", SORCERY, 22, 4, new ItemStack(SorceryBlocks.starlightGenerator, 1, 6))
            .requires("sorcery.generator6", "basics.zpm")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.starlightGenerator, 1, 6)))
            .pages(
                Page.text(t("sorcery.generators.1")),
                Page.recipe(new ItemStack(SorceryBlocks.starlightGenerator, 1, 6)));

        // ---- Sorcery: UV
        r("sorcery.gateway", SORCERY, 32, 0, new ItemStack(SorceryBlocks.astralGateway)).round()
            .requires("sorcery.player_attunement", "basics.uv")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.astralGateway)))
            .pages(
                Page.text(t("sorcery.gateway.1")),
                Page.text(t("sorcery.gateway.2")),
                Page.recipe(new ItemStack(SorceryBlocks.astralGateway)));
        r("sorcery.generator8", SORCERY, 24, 4, new ItemStack(SorceryBlocks.starlightGenerator, 1, 7))
            .requires("sorcery.generator7", "basics.uv")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.starlightGenerator, 1, 7)))
            .pages(
                Page.text(t("sorcery.generators.1")),
                Page.recipe(new ItemStack(SorceryBlocks.starlightGenerator, 1, 7)));

        // ---- Sorcery: UHV
        r("sorcery.celestial_array", SORCERY, 34, -1, new ItemStack(SorceryBlocks.starlightNode, 1, 2)).round()
            .requires("sorcery.network", "basics.uhv")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.starlightNode, 1, 2)))
            .pages(
                Page.text(t("sorcery.celestial_array.1")),
                Page.recipe(new ItemStack(SorceryBlocks.starlightNode, 1, 2)));
        r("sorcery.starfall", SORCERY, 34, 1, new ItemStack(SorceryItems.gems[6], 1, 9))
            .requires("sorcery.ev_rituals", "basics.uhv")
            .pages(Page.text(t("sorcery.starfall.1")), Page.note(t("sorcery.starfall.note")));
        r("sorcery.generator9", SORCERY, 26, 4, new ItemStack(SorceryBlocks.starlightGenerator, 1, 8))
            .requires("sorcery.generator8", "basics.uhv")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.starlightGenerator, 1, 8)))
            .pages(
                Page.text(t("sorcery.generators.1")),
                Page.recipe(new ItemStack(SorceryBlocks.starlightGenerator, 1, 8)));

        // ---- Sorcery: UEV
        r("sorcery.world_gate", SORCERY, 36, 0, new ItemStack(SorceryBlocks.astralGateway, 1, 1)).round()
            .requires("sorcery.gateway", "sorcery.celestial_array", "basics.uev")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.astralGateway, 1, 1)))
            .pages(Page.text(t("sorcery.world_gate.1")), Page.recipe(new ItemStack(SorceryBlocks.astralGateway, 1, 1)));
        r("sorcery.generator10", SORCERY, 28, 4, new ItemStack(SorceryBlocks.starlightGenerator, 1, 9))
            .requires("sorcery.generator9", "basics.uev")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.starlightGenerator, 1, 9)))
            .pages(
                Page.text(t("sorcery.generators.1")),
                Page.recipe(new ItemStack(SorceryBlocks.starlightGenerator, 1, 9)));

        // ---- Sorcery: UIV to UXV (the last tier)
        r("sorcery.astral_nexus", SORCERY, 38, -1, new ItemStack(SorceryBlocks.attunementAltar, 1, 1)).round()
            .requires("sorcery.world_gate", "sorcery.attunement", "basics.uiv")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.attunementAltar, 1, 1)))
            .pages(
                Page.text(t("sorcery.astral_nexus.1")),
                Page.recipe(new ItemStack(SorceryBlocks.attunementAltar, 1, 1)));
        r("sorcery.celestial_engine", SORCERY, 38, 1, new ItemStack(SorceryBlocks.endgame, 1, 0)).round()
            .requires("sorcery.world_gate", "sorcery.crystal_pool", "basics.umv")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.endgame, 1, 0)))
            .pages(Page.text(t("sorcery.celestial_engine.1")), Page.recipe(new ItemStack(SorceryBlocks.endgame, 1, 0)));
        r("sorcery.firmament_ward", SORCERY, 40, 0, new ItemStack(SorceryBlocks.endgame, 1, 1)).round()
            .requires("sorcery.astral_nexus", "sorcery.celestial_engine", "basics.umv")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.endgame, 1, 1)))
            .pages(Page.text(t("sorcery.firmament_ward.1")), Page.recipe(new ItemStack(SorceryBlocks.endgame, 1, 1)));
        r("sorcery.throne_of_stars", SORCERY, 42, 0, new ItemStack(SorceryBlocks.endgame, 1, 2)).round()
            .requires("sorcery.firmament_ward", "basics.uxv")
            .unlock(Unlock.seen(new ItemStack(SorceryBlocks.endgame, 1, 2)))
            .pages(
                Page.text(t("sorcery.throne_of_stars.1")),
                Page.note(t("sorcery.throne_of_stars.note")),
                Page.recipe(new ItemStack(SorceryBlocks.endgame, 1, 2)));
        String[] mk = { "generator11", "generator12", "generator13" };
        for (int i = 0; i < mk.length; i++)
            r("sorcery." + mk[i], SORCERY, 30 + 2 * i, 4, new ItemStack(SorceryBlocks.starlightGenerator, 1, 10 + i))
                .requires(
                    i == 0 ? "sorcery.generator10" : "sorcery." + mk[i - 1],
                    new String[] { "basics.uiv", "basics.umv", "basics.uxv" }[i])
                .unlock(Unlock.seen(new ItemStack(SorceryBlocks.starlightGenerator, 1, 10 + i)))
                .pages(
                    Page.text(t("sorcery.generators.1")),
                    Page.recipe(new ItemStack(SorceryBlocks.starlightGenerator, 1, 10 + i)));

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

    /** The Looking Glass in the middle of the constellation wheel, above the rest of the Sorcery tab. */
    static final int WHEEL_COL = 6, WHEEL_ROW = -10;

    /** Constellation {@code i} of {@code n} on a circle of radius 4.5 cells around the Looking Glass. */
    static int[] wheel(int i, int n) {
        double a = 2 * Math.PI * i / n - Math.PI / 2;
        return new int[] { WHEEL_COL + (int) Math.round(4.5 * Math.cos(a)),
            WHEEL_ROW + (int) Math.round(4.5 * Math.sin(a)) };
    }

    /** Eternal Tools (UV): the Celestial altar's Eternal step, after the Ember art's reinforcement. */
    static void eternal() {
        ItemStack tool = com.valier.magic.embers.forged.ForgedTools.make(0, "Titanium", "Titanium", "Titanium");
        for (int lvl = 1; tool != null && lvl <= com.valier.magic.embers.forged.ForgedTools.MAX_REINFORCED; lvl++)
            tool = com.valier.magic.embers.forged.ForgedTools.withReinforcement(tool, lvl);
        ItemStack done = tool == null ? null : com.valier.magic.embers.forged.ForgedTools.withEternal(tool);
        ItemStack[] grid = com.valier.magic.sorcery.altar.EternalCraft.lay(tool);
        Research res = r(
            "sorcery.eternal_tools",
            SORCERY,
            32,
            -2,
            done != null ? done : new ItemStack(SorceryBlocks.celestialAltar))
                .requires("sorcery.celestial_altar", "confluence.part_reinforcing", "basics.uv");
        java.util.List<Page> pages = new java.util.ArrayList<>();
        pages.add(Page.text(t("sorcery.eternal_tools.1")));
        if (grid != null) {
            java.util.Map<Character, ItemStack> legend = new java.util.HashMap<>();
            legend.put('C', grid[0]);
            legend.put('F', grid[1]);
            legend.put('P', grid[3]);
            if (grid[4] != null) legend.put('T', grid[4]);
            pages.add(
                Page.multiblock(t("sorcery.eternal_tools.grid"), new String[][] { { "CFC", "PTP", "CFC" } }, legend));
        }
        pages.add(Page.text(t("sorcery.eternal_tools.2")));
        pages.add(Page.note(t("sorcery.eternal_tools.note")));
        res.pages(pages.toArray(new Page[0]));
    }

    /** The codex's recipe pages: an altar recipe's starlight and time, and the Eternal step's costs. */
    static void recipeNotes() {
        Codex.recipeNote(result -> {
            for (com.valier.magic.sorcery.altar.AltarRecipe r : com.valier.magic.sorcery.altar.AltarRecipes.all()) {
                ItemStack o = r.output();
                if (o == null || result == null
                    || o.getItem() != result.getItem()
                    || o.getItemDamage() != result.getItemDamage()) continue;
                return net.minecraft.util.StatCollector.translateToLocalFormatted(
                    "valiermagic.codex.note.altar",
                    String.format("%,d", r.starlight),
                    r.ticks / 20);
            }
            return null;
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
