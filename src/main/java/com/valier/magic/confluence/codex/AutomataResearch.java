package com.valier.magic.confluence.codex;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.valier.magic.codex.Page;
import com.valier.magic.codex.Unlock;
import com.valier.magic.confluence.automata.AutomataContent;
import com.valier.magic.confluence.automata.AutomatonBlocks;
import com.valier.magic.confluence.automata.AutomatonParts;
import com.valier.magic.confluence.automata.Companions;

/**
 * Automata's research (1.4) on the Confluence tab, row 16: the Spirit Lantern and Embers' spirits, the Lantern
 * Companion, the bench, workplaces and Embers' kinds, and the bodies that never break (Embers' texts); the star-led
 * spirits, the automaton anima and the star-led kinds (Sorcery's texts, its ids: star_spirits, automaton_anima,
 * star_automata).
 */
public final class AutomataResearch {

    private AutomataResearch() {}

    static final String P = ConfluenceResearch.P;

    static Page text(String id, int n) {
        return ConfluenceResearch.text(id, n);
    }

    public static void register() {
        int mv = ConfluenceResearch.col(2), hv = ConfluenceResearch.col(3), ev = ConfluenceResearch.col(4),
            iv = ConfluenceResearch.col(5), luv = ConfluenceResearch.col(6), uv = ConfluenceResearch.col(8);
        ItemStack lantern = new ItemStack(AutomataContent.lantern, 1, 0);
        ConfluenceResearch.entry("spirit_lantern", mv, 16, lantern)
            .requires(P + "anima")
            .unlock(Unlock.gtTier(2))
            .pages(
                text("spirit_lantern", 1),
                text("spirit_lantern", 2),
                Page.recipe(lantern),
                text("spirit_lantern", 3))
            .round();
        ConfluenceResearch.entry("ember_spirits", mv + 1, 16, new ItemStack(AutomataContent.lantern, 1, 2))
            .requires(P + "spirit_lantern")
            .unlock(Unlock.gtTier(2), Unlock.event("confluence.lantern.bound"))
            .pages(text("ember_spirits", 1), text("ember_spirits", 2), text("ember_spirits", 3));
        ConfluenceResearch.entry("star_spirits", hv, 16, new ItemStack(AutomataContent.lantern, 1, 1))
            .requires(P + "spirit_lantern")
            .unlock(Unlock.gtTier(3), Unlock.event("confluence.lantern.bound"))
            .pages(text("star_spirits", 1), text("star_spirits", 2));
        ConfluenceResearch.entry("lantern_companion", hv + 1, 16, new ItemStack(Companions.bell))
            .requires(P + "spirit_lantern", P + "circles")
            .unlock(Unlock.gtTier(2), Unlock.event("confluence.companion"))
            .pages(
                text("lantern_companion", 1),
                Page.recipe(new ItemStack(Companions.bell)),
                text("lantern_companion", 2),
                text("lantern_companion", 3));
        Item anima = cpw.mods.fml.common.registry.GameRegistry.findItem("valiermagic", "automaton_anima");
        ConfluenceResearch
            .entry("automaton_anima", ev, 16, anima != null ? new ItemStack(anima) : new ItemStack(AutomatonParts.body))
            .requires(P + "ember_spirits", P + "attunement_lattices")
            .unlock(Unlock.gtTier(4))
            .pages(text("automaton_anima", 1), text("automaton_anima", 2));
        ConfluenceResearch.entry("automaton_bench", ev + 1, 16, new ItemStack(AutomatonBlocks.bench))
            .requires(P + "automaton_anima")
            .unlock(Unlock.gtTier(4), Unlock.event("confluence.automaton.kindled"))
            .pages(
                text("automaton_bench", 1),
                Page.recipe(new ItemStack(AutomatonBlocks.bench)),
                text("automaton_bench", 2),
                Page.recipe(new ItemStack(AutomatonParts.body, 1, 0)),
                text("automaton_bench", 3));
        ConfluenceResearch.entry("workplaces", iv, 16, new ItemStack(AutomatonBlocks.marker, 1, 0))
            .requires(P + "automaton_bench")
            .unlock(Unlock.gtTier(4), Unlock.event("confluence.automaton.made"))
            .pages(
                text("workplaces", 1),
                Page.recipe(new ItemStack(AutomatonBlocks.marker, 1, 0)),
                text("workplaces", 2),
                Page.recipe(new ItemStack(AutomatonBlocks.dock)));
        ConfluenceResearch.entry("ember_automata", iv + 1, 16, AutomatonParts.fold(0, "evorsio", "iron"))
            .requires(P + "workplaces")
            .unlock(Unlock.gtTier(4), Unlock.event("confluence.automaton.out"))
            .pages(text("ember_automata", 1), text("ember_automata", 2));
        ConfluenceResearch.entry("star_automata", luv, 16, AutomatonParts.fold(2, "armara", "lead"))
            .requires(P + "workplaces")
            .unlock(Unlock.gtTier(5), Unlock.event("confluence.automaton.out"))
            .pages(text("star_automata", 1), text("star_automata", 2));
        ConfluenceResearch.entry("eternal_bodies", uv, 16, new ItemStack(AutomatonParts.body, 1, 4))
            .requires(P + "ember_automata")
            .unlock(Unlock.gtTier(8))
            .pages(text("eternal_bodies", 1), Page.recipe(new ItemStack(AutomatonParts.body, 1, 4)));
    }
}
