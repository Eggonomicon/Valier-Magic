package com.valier.magic.embers.codex;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Page;
import com.valier.magic.codex.Research;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * The Ember side's pages in the Confluence Codex's book look, added after every age has registered its research:
 * <ul>
 * <li>each Ember multiblock laid out (the centre, the edges it builds, what it stands on);</li>
 * <li>recipe pages of the Ember machines through their NEI types (the Stamper, the Rune Scribe);</li>
 * <li>the forged tools' own pages ({@code embers.forged}, drawn on the client by {@code ForgedPage}): assembly,
 * folding, and reinforcing up to Eternal.</li>
 * </ul>
 * Captions and texts: {@code src/main/lang/embers_codex.lang}.
 */
public final class EmbersCodexPages {

    private EmbersCodexPages() {}

    /** The custom page type of the forged tools' pages; its data's {@code Mode}: assemble, fold or reinforce. */
    public static final String FORGED = "embers.forged";

    /** Research id, centre block, edge block, the block under it (or null), as registry names. */
    static final String[][] MULTIBLOCKS = { { "embers.bore", "ember_bore", "mech_edge", null },
        { "embers.inferno_forge", "inferno_forge", "inferno_edge", null },
        { "confluence.astral_forge", "astral_forge", "astral_edge", null },
        { "embers.ember_turbine", "ember_turbine", "turbine_edge", null },
        { "embers.dawn_reactor", "dawn_reactor", "dawn_edge", null },
        { "embers.infusion_matrix", "ember_infusion_matrix", "ember_infusion_matrix_edge", null },
        { "embers.starfire_reactor", "starfire_reactor", "starfire_edge", null },
        { "embers.ember_singularity", "ember_singularity", "singularity_edge", null },
        { "embers.dawn_reactor_mk2", "dawn_reactor_mk2", "dawn_reactor_edge", null },
        { "embers.heart_of_the_forge", "heart_of_the_forge", "heart_edge", "starforged_frame" },
        { "embers.chrono_forge", "chrono_forge", "chrono_edge", null },
        { "embers.rift_bore", "rift_bore", "rift_edge", null },
        { "embers.eternal_forge", "eternal_forge", "eternal_edge", null },
        { "embers.stellar_hearth", "stellar_hearth", "hearth_edge", null } };

    public static void register() {
        int added = 0;
        for (String[] m : MULTIBLOCKS) added += multiblock(m[0], m[1], m[2], m[3]) ? 1 : 0;
        // the machines' own recipe pages, through their NEI types
        ItemStack plate = first("plateCopper");
        if (plate != null) added += add("embers.stamper", Page.recipe(plate, "Stamper")) ? 1 : 0;
        ItemStack rune = item("rune_haste", 1); // a steel (LV) rune
        if (rune != null) added += add("confluence.rune_scribe", Page.recipe(rune, "Rune Scribe")) ? 1 : 0;
        // the forged tools' pages
        added += add("confluence.forged_tools", forged("assemble")) ? 1 : 0;
        added += add("confluence.part_folding", forged("fold")) ? 1 : 0;
        added += add("confluence.part_reinforcing", forged("reinforce")) ? 1 : 0;
        com.valier.magic.embers.EmbersModule.LOG
            .info("Embers codex: {} pages added (multiblocks, recipes, forged)", added);
    }

    static Page forged(String mode) {
        NBTTagCompound t = new NBTTagCompound();
        t.setString("Mode", mode);
        return Page.custom(FORGED, t);
    }

    /** The centre with its eight edges around it (and, under it, a 3 x 3 of {@code under} if given). */
    static boolean multiblock(String research, String centre, String edge, String under) {
        Block c = GameRegistry.findBlock("valiermagic", centre), e = GameRegistry.findBlock("valiermagic", edge);
        if (c == null || e == null) return false; // that age isn't in this build
        Map<Character, ItemStack> legend = new HashMap<>();
        legend.put('C', new ItemStack(c));
        legend.put('E', new ItemStack(e));
        String[] top = { "EEE", "ECE", "EEE" };
        String[][] layers;
        Block u = under == null ? null : GameRegistry.findBlock("valiermagic", under);
        if (u != null) {
            legend.put('F', new ItemStack(u));
            layers = new String[][] { { "FFF", "FFF", "FFF" }, top };
        } else layers = new String[][] { top };
        String caption = "valiermagic.embers.codex.multiblock." + (u != null ? "cradle" : "edges");
        return add(research, Page.multiblock(caption, layers, legend));
    }

    static boolean add(String research, Page page) {
        Research r = Codex.get(research);
        if (r == null || page == null) return false;
        List<Page> have = r.pages();
        for (Page p : have) if (p.kind == page.kind && page.kind == Page.Kind.MULTIBLOCK) return false; // once
        r.pages(page);
        return true;
    }

    static ItemStack first(String ore) {
        List<ItemStack> l = OreDictionary.getOres(ore);
        return l.isEmpty() ? null : l.get(0);
    }

    static ItemStack item(String name, int damage) {
        net.minecraft.item.Item it = GameRegistry.findItem("valiermagic", name);
        return it == null ? null : new ItemStack(it, 1, damage);
    }
}
