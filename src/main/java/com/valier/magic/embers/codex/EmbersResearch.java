package com.valier.magic.embers.codex;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Page;
import com.valier.magic.codex.Research;
import com.valier.magic.codex.School;
import com.valier.magic.codex.Unlock;
import com.valier.magic.embers.Content;

/**
 * The Ember tab and the Confluence tab of the shared research map (core codex, Sorcery's framework). Every page the
 * Ancient Codex had is here, with the HV pages; the Ember entries unlock from Embers' own mechanics where they fit
 * ({@code Codex.event} keys {@code embers.*}: the first ember dug, the first Activator burning, a linked emitter, the
 * first golem, a ruin found, ember made, the gauge read) and otherwise from holding the item. Text is the Codex's
 * (lang {@code valiermagic.embers.codex.page.<page>.desc}, notes {@code valiermagic.embers.codex.note.<page>}).
 */
public final class EmbersResearch {

    public static final String EMBERS = "embers", CONFLUENCE = "confluence";

    private EmbersResearch() {}

    public static void register() {
        Codex.tab(EMBERS, new ItemStack(Content.codex), "valiermagic.codex.tab.embers", School.EMBERS, 10);
        Codex.tab(
            CONFLUENCE,
            new ItemStack(Content.socketingTable),
            "valiermagic.codex.tab.confluence",
            School.SHARED,
            30);

        // ---- the world and the first ember (Steam)
        r("embers.codex", 0, 0, item(Content.codex), "credits").round()
            .requires("basics.codex");
        r("embers.ores", 2, -2, item(Content.shardEmber), "ores").requires("embers.codex")
            .unlock(
                Unlock.pickedUp(item(Content.dustEmber)),
                Unlock.pickedUp(item(Content.shardEmber)),
                ev("first.bore"));
        r("embers.ancient_golem", 2, 2, item(Content.ancientMotiveCore), "ancient_golem").hidden()
            .requires("embers.codex")
            .unlock(ev("golem.met"), ev("ruins.found"), Unlock.pickedUp(item(Content.ancientMotiveCore)));
        r("embers.archaic_brick", 4, 3, item(Content.brickArchaic), "archaic_brick").requires("embers.ancient_golem")
            .unlock(Unlock.pickedUp(item(Content.brickArchaic)));
        r("embers.caminite", 2, 0, item(Content.brickCaminite), "caminite").requires("embers.codex")
            .unlock(Unlock.crafted(item(Content.brickCaminite)), Unlock.pickedUp(item(Content.brickCaminite)));
        r("embers.hammer", 4, -3, item(Content.tinkerHammer), "hammer").requires("embers.ores")
            .unlock(Unlock.seen(item(Content.tinkerHammer)));
        r("embers.bore", 4, -1, block(Content.emberBore), "bore").round()
            .requires("embers.ores", "embers.caminite")
            .unlock(ev("first.bore"), Unlock.seen(block(Content.emberBore)));
        r("embers.activator", 6, -1, block(Content.activator), "activator").round()
            .requires("embers.bore")
            .unlock(ev("first.activator"), Unlock.seen(block(Content.activator)));
        r("embers.copper_cell", 6, 1, block(Content.copperCell), "copper_cell").requires("embers.activator")
            .unlock(Unlock.seen(block(Content.copperCell)));
        r("embers.emitters", 8, -2, block(Content.emitter), "emitters").requires("embers.activator", "embers.hammer")
            .unlock(ev("first.emitter_network"), Unlock.seen(block(Content.emitter)));
        r("embers.receivers", 8, 0, block(Content.receiver), "receivers").requires("embers.emitters")
            .unlock(ev("first.emitter_network"), Unlock.seen(block(Content.receiver)));
        r("embers.dials", 8, 2, block(Content.emberDial), "dials").requires("embers.copper_cell")
            .unlock(ev("gauge.used"), Unlock.seen(block(Content.emberDial)), Unlock.seen(item(Content.emberDetector)));
        r("embers.hoard", 10, 3, item(Content.crystalEmber), null).hidden()
            .requires("embers.copper_cell")
            .unlock(ev("ember.10000"));
        r("embers.mechanical_core", 10, 1, block(Content.mechCore), "mechanical_core").requires("embers.receivers")
            .unlock(Unlock.seen(block(Content.mechCore)));

        // ---- metallurgy (Steam)
        r("embers.melter", 10, -2, block(Content.melter), "melter").round()
            .requires("embers.receivers")
            .unlock(Unlock.seen(block(Content.melter)));
        r("embers.stamper", 12, -3, block(Content.stamper), "stamper").requires("embers.melter")
            .unlock(Unlock.seen(block(Content.stamper)));
        r("embers.bin", 12, -1, block(Content.bin), "bin").requires("embers.stamper")
            .unlock(Unlock.seen(block(Content.bin)));
        r("embers.mixer", 14, -2, block(Content.mixer), "mixer").requires("embers.melter")
            .unlock(Unlock.seen(block(Content.mixer)), Unlock.pickedUp("ingotDawnstone"));

        // ---- heat and augments (Steam)
        r("embers.dawnstone_anvil", 16, -2, block(Content.dawnstoneAnvil), "dawnstone_anvil").round()
            .requires("embers.mixer", "embers.archaic_brick")
            .unlock(Unlock.seen(block(Content.dawnstoneAnvil)));
        r("embers.heat", 16, 0, item(Content.ancientMotiveCore), "heat").requires("embers.dawnstone_anvil");
        r("embers.modifiers", 18, -1, item(Content.superheater), "modifiers").requires("embers.heat");
        r("embers.superheater", 20, -2, item(Content.superheater), "superheater").requires("embers.modifiers")
            .unlock(Unlock.seen(item(Content.superheater)));
        r("embers.blasting_core", 20, 0, item(Content.blastingCore), "blasting_core").requires("embers.modifiers")
            .unlock(Unlock.seen(item(Content.blastingCore)));

        // ---- GregTech power (LV)
        r("embers.dynamo", 10, 5, block(Content.emberDynamo), "dynamo").requires("embers.copper_cell", "basics.lv")
            .unlock(Unlock.seen(block(Content.emberDynamo)));
        r("embers.kindler", 12, 5, block(Content.emberKindler), "kindler").requires("embers.dynamo")
            .unlock(Unlock.seen(block(Content.emberKindler)));

        // ---- MV: jars and the Caster Orb
        r("embers.jars", 18, 3, item(Content.emberJar), "jars").requires("embers.copper_cell", "basics.mv")
            .unlock(Unlock.seen(item(Content.emberJar)));
        r("embers.caster_orb", 20, 3, item(Content.casterOrb), "caster_orb").requires("embers.jars", "embers.modifiers")
            .unlock(Unlock.seen(item(Content.casterOrb)));

        // ---- HV
        r("embers.inferno_forge", 22, -2, block(Content.infernoForge), "inferno_forge").round()
            .requires("confluence.starforge", "basics.hv")
            .unlock(Unlock.seen(block(Content.infernoForge)));
        r("embers.relays", 12, 7, block(Content.emberRelay), "relays").requires("embers.receivers", "basics.hv")
            .unlock(Unlock.seen(block(Content.emberRelay)), Unlock.seen(block(Content.beamSplitter)));
        r("embers.heat_coil", 14, 0, block(Content.heatCoil), "heat_coil").requires("embers.melter", "basics.hv")
            .unlock(Unlock.seen(block(Content.heatCoil)));
        r("embers.geo_separator", 14, -4, block(Content.geoSeparator), "geo_separator")
            .requires("embers.melter", "basics.hv")
            .unlock(Unlock.seen(block(Content.geoSeparator)));
        r("embers.siphon", 20, 5, block(Content.emberSiphon), "siphon").requires("embers.jars", "basics.hv")
            .unlock(Unlock.seen(block(Content.emberSiphon)));
        r("embers.hv_augments", 22, 0, new ItemStack(Content.rocketBooster, 1, 3), "hv_augments")
            .requires("embers.modifiers", "basics.hv")
            .unlock(
                Unlock.seen(new ItemStack(Content.resonatingBell, 1, 3)),
                Unlock.seen(new ItemStack(Content.windingGears, 1, 3)),
                Unlock.seen(new ItemStack(Content.rocketBooster, 1, 3)));

        // ---- Confluence: both arts (LV on)
        c("confluence.starfire_hearth", 0, -1, block(Content.starfireHearth), "starfire_hearth").round()
            .requires("embers.activator", "basics.lv")
            .unlock(Unlock.seen(block(Content.starfireHearth)));
        c("confluence.ember_prism", 0, 1, block(Content.emberPrism), "ember_prism").round()
            .requires("embers.activator", "basics.lv")
            .unlock(Unlock.seen(block(Content.emberPrism)));
        c("confluence.socketing_table", 2, 0, block(Content.socketingTable), "socketing_table").round()
            .requires("confluence.starfire_hearth", "embers.modifiers")
            .unlock(Unlock.seen(block(Content.socketingTable)));
        c("confluence.kindled_crystal", 2, -2, item(Content.kindledCrystal), "kindled_crystal")
            .requires("confluence.starfire_hearth")
            .unlock(Unlock.seen(item(Content.kindledCrystal)));
        c("confluence.rune_scribe", 4, 1, block(Content.runeScribe), "rune_scribe")
            .requires("confluence.socketing_table")
            .unlock(Unlock.seen(block(Content.runeScribe)));
        c("confluence.starforge", 4, -1, block(Content.starforge), "starforge").round()
            .requires("confluence.socketing_table", "basics.mv")
            .unlock(Unlock.seen(block(Content.starforge)));
        c("confluence.resonant_frame", 6, -1, new ItemStack(Content.socketFrame, 1, 3), "resonant_frame")
            .requires("confluence.starforge", "basics.hv")
            .unlock(Unlock.seen(new ItemStack(Content.socketFrame, 1, 3)));
        c("confluence.stainless_runes", 6, 1, new ItemStack(Content.runeLumen, 1, 3), "stainless_runes")
            .requires("confluence.rune_scribe", "basics.hv")
            .unlock(
                Unlock.seen(new ItemStack(Content.runeLumen, 1, 3)),
                Unlock.seen(new ItemStack(Content.runeTracking, 1, 3)));
        c("confluence.hybrid_sets", 8, 0, block(Content.socketingTable), "hybrid_sets").round()
            .requires("confluence.resonant_frame", "confluence.stainless_runes");
    }

    static Unlock ev(String key) {
        return Unlock.event("embers." + key)
            .hint("valiermagic.codex.hint.embers." + key);
    }

    static ItemStack item(Item i) {
        return new ItemStack(i);
    }

    static ItemStack block(Block b) {
        return new ItemStack(b);
    }

    /** An Ember-tab research showing the Codex page {@code page} (null: the research's own text). */
    static Research r(String id, int col, int row, ItemStack icon, String page) {
        return entry(id, EMBERS, col, row, icon, page);
    }

    static Research c(String id, int col, int row, ItemStack icon, String page) {
        return entry(id, CONFLUENCE, col, row, icon, page);
    }

    /** Pages with a Valier note (lang valiermagic.embers.codex.note.<page>). */
    static final java.util.Set<String> NOTES = new java.util.HashSet<>(
        java.util.Arrays.asList(
            "ores",
            "bore",
            "activator",
            "emitters",
            "caminite",
            "melter",
            "stamper",
            "mixer",
            "ancient_golem",
            "heat",
            "modifiers",
            "superheater",
            "blasting_core",
            "starfire_hearth",
            "dawnstone_anvil",
            "socketing_table",
            "kindled_crystal",
            "starforge",
            "jars",
            "caster_orb",
            "inferno_forge",
            "hybrid_sets"));
    /** Pages about things with no recipe of their own. */
    static final java.util.Set<String> NO_RECIPE = new java.util.HashSet<>(
        java.util.Arrays
            .asList("credits", "ores", "ancient_golem", "archaic_brick", "heat", "modifiers", "hybrid_sets"));

    private static Research entry(String id, String tab, int col, int row, ItemStack icon, String page) {
        String base = page == null ? "valiermagic.research." + id : "valiermagic.embers.codex.page." + page;
        Research r = Codex.research(id, tab, col, row, icon, base);
        java.util.List<Page> pages = new java.util.ArrayList<>();
        pages.add(Page.text(page == null ? base + ".1" : base + ".desc"));
        if (page != null && NOTES.contains(page)) pages.add(Page.note("valiermagic.embers.codex.note." + page));
        if (page != null && !NO_RECIPE.contains(page)) pages.add(Page.recipe(icon));
        r.pages(pages.toArray(new Page[0]));
        return r;
    }
}
