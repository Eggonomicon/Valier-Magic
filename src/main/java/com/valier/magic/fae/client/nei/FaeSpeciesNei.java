package com.valier.magic.fae.client.nei;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import com.valier.magic.client.UiTheme;
import com.valier.magic.fae.FaeContent;
import com.valier.magic.fae.FaeNei;
import com.valier.magic.fae.genetics.FaeGenome;
import com.valier.magic.fae.genetics.FaeMutations;
import com.valier.magic.fae.genetics.FaeSpecies;
import com.valier.magic.fae.genetics.Haunt;
import com.valier.magic.fae.genetics.Trait;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.recipe.TemplateRecipeHandler;

/**
 * Fairy Species ({@code valiermagic.fae_species}; 130 high, one a page): one page per species. Its name and tier, its
 * Heir, Sprite, dust and Fairy Hollow, its dust's craft (dust in, the product out); where it is found (the Hollows'
 * and wild fairies' table, the ordinary biomes' fallback, or the mutations that breed it); its default traits by the
 * genome's own names (hours, weather, lifespan, glamour, brood, reach, boon, fancy, and the haunt with its biomes) and
 * its dust chance. R or U on a fairy, its dust or its Hollow: its page; U on the Lens or the Net: all.
 */
public class FaeSpeciesNei extends FaeNeiPage {

    static final Kept KEPT = new Kept();

    static final class SpeciesRow extends Row {

        FaeSpecies s;
        String name, tier;
        /** Whether its dust has a craft (the arrow between the dust and the product). */
        boolean craft;
    }

    /**
     * The traits shown as cells, in this order, the dust chance third (first-fit pairs a later short one up; this order
     * packs the 22 species into the fewest lines).
     */
    static final Trait[] CELLS = { Trait.HOURS, Trait.LIFESPAN, null, Trait.GLAMOUR, Trait.WEATHER, Trait.BROOD,
        Trait.REACH, Trait.FANCY, Trait.BOON };

    @Override
    public TemplateRecipeHandler newInstance() {
        return new FaeSpeciesNei();
    }

    @Override
    String id() {
        return FaeNei.SPECIES;
    }

    @Override
    String titleKey() {
        return "valiermagic.nei.fae_species";
    }

    static final int HEIGHT = 130, TEXT_Y = 31, LINE = 9;

    @Override
    int defaultHeight() {
        return HEIGHT;
    }

    @Override
    int perPage() {
        return 1;
    }

    @Override
    Rectangle transferRect() {
        return new Rectangle(120, 12, 24, 17);
    }

    @Override
    List<Row> rows() {
        return KEPT.get(FaeSpeciesNei::build);
    }

    /** One row per species, at its index. */
    static List<Row> build() {
        List<Row> out = new ArrayList<>();
        if (!FaeNei.loaded()) return out;
        for (FaeSpecies s : FaeSpecies.all()) {
            SpeciesRow r = new SpeciesRow();
            r.s = s;
            r.name = s.localName();
            r.tier = " · " + tr("valiermagic.nei.fae.tier." + s.tierKey());
            ItemStack heir = FaeNei.heir(s);
            r.slot(heir, 4, 12, OUT, WELL)
                .slot(FaeNei.sprite(s, 1), 24, 12, IN, WELL)
                .slot(FaeNei.dust(s, 1), 44, 12, IN, WELL)
                .slot(FaeNei.hollow(s), 64, 12, IN, WELL);
            ItemStack product = FaeNei.product(s);
            if (product != null) {
                r.craft = true;
                r.slot(FaeNei.dust(s, s.productDust), 100, 12, OTHER, WELL)
                    .slot(product, 147, 12, OTHER, WELL);
            }
            r.age = heir;
            r.text = text(s);
            out.add(r);
        }
        return out;
    }

    static FaeText text(FaeSpecies s) {
        FaeGenome g = s.template();
        // as many lines as the catalog's height gives (11 at 130 high)
        int lines = Math.max(1, (catalogHeight(FaeNei.SPECIES, HEIGHT) - 8 - TEXT_Y) / LINE + 1);
        FaeText t = new FaeText(2, TEXT_Y, 162, LINE, lines, 8, false);
        t.para(tr("valiermagic.nei.fae.found"), found(s, g), FaeText.TEXT);
        List<String[]> cells = new ArrayList<>();
        for (Trait trait : CELLS) cells.add(
            trait == null
                ? new String[] { tr("valiermagic.nei.fae.dust"),
                    trf("valiermagic.nei.fae.dust.chance", FaeNei.percent(s.dustChance)) }
                : new String[] { trait.localName() + ":", trait.alleleName(g.shown(trait)) });
        t.cells(cells);
        t.para(Trait.HAUNT.localName() + ":", haunt(g), FaeText.TEXT);
        return t.done();
    }

    /** "Fairy Hollows and wild in Faewood, Enchanted Grove; rarely in other Wildwood lands", or its parents. */
    static String found(FaeSpecies s, FaeGenome g) {
        List<String> parts = new ArrayList<>();
        List<String> hollows = FaeNei.hollowBiomes(s);
        if (!hollows.isEmpty()) parts.add(trf("valiermagic.nei.fae.found.hollows", join(hollows, ", ")));
        if (FaeNei.ordinary(s)) parts.add(trf("valiermagic.nei.fae.found.ordinary", Trait.HAUNT.alleleName(g.haunt())));
        if (!parts.isEmpty()) return join(parts, "; ");
        List<String> from = new ArrayList<>();
        for (FaeMutations.Mutation m : FaeMutations.into(s))
            from.add(trf("valiermagic.nei.fae.found.parents", m.a.localName(), m.b.localName()));
        return from.isEmpty() ? tr("valiermagic.nei.fae.found.bred_only")
            : trf("valiermagic.nei.fae.found.bred", join(from, " " + tr("valiermagic.nei.fae.found.or") + " "));
    }

    /** "Wildwood (Faewood, Enchanted Grove, Glimmerwood, Mistwood; forest, jungle, coniferous)". */
    static String haunt(FaeGenome g) {
        int h = g.haunt();
        String name = Trait.HAUNT.alleleName(h);
        Haunt ha = Haunt.ALL[Trait.HAUNT.clamp(h)];
        List<String> parts = new ArrayList<>();
        if (ha == Haunt.ARCANE) parts.add(tr("valiermagic.nei.fae.haunt.arcane"));
        else if (!ha.biomeNames()
            .isEmpty()) parts.add(join(FaeNei.hauntBiomes(ha), ", "));
        List<String> types = FaeNei.hauntTypes(ha);
        if (!types.isEmpty()) parts.add(join(types, ", "));
        return parts.isEmpty() ? name : trf("valiermagic.nei.fae.haunt.in", name, join(parts, "; "));
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {
        FaeSpecies s = FaeNei.speciesOf(result);
        if (s != null) add(row(s.index));
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        if (ingredient != null && ingredient.getItem() != null
            && (ingredient.getItem() == FaeContent.lens || ingredient.getItem() == FaeContent.net)) {
            addAll();
            return;
        }
        FaeSpecies s = FaeNei.speciesOf(ingredient);
        if (s != null) add(row(s.index));
    }

    @Override
    void background(Row r) {
        if (((SpeciesRow) r).craft) UiTheme.neiArrow(120, 12, (cycleticks % 40) * 24 / 40);
    }

    @Override
    void extras(Row r) {
        SpeciesRow sr = (SpeciesRow) r;
        GuiDraw.drawString(sr.name, 2, 1, UiTheme.ink(sr.s.glowColor), false);
        GuiDraw.drawString(sr.tier, 2 + GuiDraw.getStringWidth(sr.name), 1, UiTheme.dim, false);
    }
}
