package com.valier.magic.fae.codex;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Page;
import com.valier.magic.codex.Research;
import com.valier.magic.codex.School;
import com.valier.magic.codex.Unlock;
import com.valier.magic.fae.FaeContent;
import com.valier.magic.fae.genetics.FaeSpecies;
import com.valier.magic.fae.item.ItemFae;

/**
 * The fae's tab in the Codex: finding fae and the species book on top, the Bower, its life cycle, traits and mutations
 * in the middle, the Lens and dust below; all Hearth age (Dawnstone), as the Bower and the Lens are. Texts
 * {@code valiermagic.research.fairy.<id>.<n>} ({@code fae.lang}); the species book keeps one page per species
 * ({@code valiermagic.research.fairy.species.<key>}).
 */
public final class FaeResearch {

    private FaeResearch() {}

    public static final String TAB = "fairy", P = "fairy.";

    static Research entry(String id, int col, int row, ItemStack icon) {
        return Codex.research(P + id, TAB, col, row, icon, "valiermagic.research." + P + id);
    }

    static Page text(String id, int n) {
        return Page.text("valiermagic.research." + P + id + "." + n);
    }

    static ItemStack heir(FaeSpecies s) {
        return ItemFae.make(ItemFae.HEIR, s.template(), true);
    }

    public static void register() {
        ItemStack anyFae = new ItemStack(FaeContent.fae, 1, OreDictionary.WILDCARD_VALUE);
        ItemStack anyDust = new ItemStack(FaeContent.dust, 1, OreDictionary.WILDCARD_VALUE);
        ItemStack bower = new ItemStack(FaeContent.bower), lens = new ItemStack(FaeContent.lens);
        Codex.tab(TAB, bower, "valiermagic.codex.tab.fairy", School.SHARED, 41);
        entry("fairies", 0, 0, heir(FaeSpecies.SYLVAN)).round()
            .unlock(Unlock.pickedUp(anyFae), Unlock.pickedUp("ingotDawnstone"))
            .pages(text("fairies", 1), text("fairies", 2), text("fairies", 3));
        entry("hollows", 2, 0, new ItemStack(FaeContent.hollow)).requires(P + "fairies")
            .unlock(Unlock.pickedUp(anyFae))
            .pages(text("hollows", 1), text("hollows", 2));
        entry("wild", 6, 0, new ItemStack(FaeContent.net)).requires(P + "hollows")
            .unlock(Unlock.pickedUp(anyFae))
            .pages(text("wild", 1), text("wild", 2), Page.recipe(new ItemStack(FaeContent.net)));
        List<Page> book = new ArrayList<>();
        book.add(text("species", 1));
        for (FaeSpecies s : FaeSpecies.all())
            book.add(Page.item(heir(s), "valiermagic.research.fairy.species." + s.key));
        entry("species", 4, 0, heir(FaeSpecies.GLINT)).requires(P + "hollows")
            .unlock(Unlock.pickedUp(anyFae))
            .pages(book.toArray(new Page[0]));
        entry("bower", 0, 2, bower).requires(P + "fairies")
            .unlock(Unlock.pickedUp("ingotDawnstone"), Unlock.pickedUp(anyFae))
            .pages(text("bower", 1), text("bower", 2), Page.recipe(bower));
        entry("life", 2, 2, ItemFae.make(ItemFae.SOVEREIGN, FaeSpecies.SYLVAN.template(), true)).requires(P + "bower")
            .unlock(Unlock.crafted(bower), Unlock.pickedUp(anyFae))
            .pages(text("life", 1), text("life", 2), text("life", 3));
        entry("traits", 4, 2, heir(FaeSpecies.PETAL)).requires(P + "life")
            .unlock(Unlock.crafted(bower))
            .pages(text("traits", 1), text("traits", 2), text("traits", 3), text("traits", 4));
        entry("mutations", 6, 2, heir(FaeSpecies.VERDANT)).requires(P + "traits", P + "species")
            .unlock(Unlock.crafted(bower))
            .pages(text("mutations", 1), text("mutations", 2), text("mutations", 3));
        entry("art_fae", 8, 2, heir(FaeSpecies.STAR)).requires(P + "mutations")
            .unlock(Unlock.crafted(bower))
            .pages(text("art_fae", 1), text("art_fae", 2));
        entry("lens", 0, 4, lens).requires(P + "bower")
            .unlock(Unlock.pickedUp("ingotDawnstone"))
            .pages(text("lens", 1), text("lens", 2), Page.recipe(lens));
        List<Page> dust = new ArrayList<>();
        dust.add(text("dust", 1));
        dust.add(text("dust", 2));
        for (FaeSpecies s : new FaeSpecies[] { FaeSpecies.SYLVAN, FaeSpecies.KINDLE, FaeSpecies.GLINT })
            if (s.product != null) dust.add(Page.recipe(s.product.get()));
        entry("dust", 2, 4, FaeContent.dust(FaeSpecies.KINDLE, 1)).requires(P + "life")
            .unlock(Unlock.pickedUp(anyDust))
            .pages(dust.toArray(new Page[0]));
        // 1.9: the powered Bowers (the user, 21 Dec: an essentia/shard one and an EU one; mutations need a block
        // under).
        if (FaeContent.bowerElectric != null) {
            List<Page> pw = new ArrayList<>();
            pw.add(text("powered", 1));
            pw.add(text("powered", 2));
            if (FaeContent.bowerArcane != null) pw.add(Page.recipe(new ItemStack(FaeContent.bowerArcane)));
            pw.add(Page.recipe(new ItemStack(FaeContent.bowerElectric)));
            pw.add(text("powered", 3));
            entry("powered", 6, 4, new ItemStack(FaeContent.bowerElectric)).requires(P + "mutations")
                .unlock(Unlock.crafted(bower))
                .pages(pw.toArray(new Page[0]));
        }
        // 1.8.1: the bee mirror's own entry (the user, 20 Dec: fairies should have a guide). Only with the mirror
        // (Forestry).
        if (com.valier.magic.fae.mirror.Mirror.available() && com.valier.magic.fae.mirror.MirrorFairies.item != null) {
            ItemStack anyMirror = new ItemStack(
                com.valier.magic.fae.mirror.MirrorFairies.item,
                1,
                OreDictionary.WILDCARD_VALUE);
            entry("bees", 4, 4, new ItemStack(com.valier.magic.fae.mirror.MirrorFairies.item, 1, 1))
                .requires(P + "bower", P + "dust")
                .unlock(Unlock.pickedUp(anyDust), Unlock.pickedUp(anyMirror))
                .pages(text("bees", 1), text("bees", 2), text("bees", 3), text("bees", 4));
        }
    }
}
