package com.valier.magic.fae.client.nei;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.Gui;
import net.minecraft.item.ItemStack;

import com.valier.magic.client.UiTheme;
import com.valier.magic.fae.FaeConfig;
import com.valier.magic.fae.FaeNei;
import com.valier.magic.fae.genetics.FaeGenome;
import com.valier.magic.fae.genetics.FaeSpecies;
import com.valier.magic.fae.genetics.Trait;

import codechicken.nei.recipe.TemplateRecipeHandler;

/**
 * Fairy Bower ({@code valiermagic.fae_bower}; 65 high, two a page): one row per species. Its Heir and a Sprite of its
 * own kind go in and are crowned; each working cycle leaves its dust, about {@code dustChance x glamour x dustFactor}
 * at its own glamour (the Bower's {@code makeDust}; x1.5 in rain for a stormborn one); at its end it leaves an Heir and
 * its brood of Sprites (the Bower's {@code leaveYoung}). The cycle's length is {@code fae.cycleTicks}; it works in its
 * hours and, if fair, out of the rain. R on a species' dust: its row; U on a fairy: its row; U on the Bower: all.
 */
public class FaeBowerNei extends FaeNeiPage {

    static final Kept KEPT = new Kept();

    @Override
    public TemplateRecipeHandler newInstance() {
        return new FaeBowerNei();
    }

    @Override
    String id() {
        return FaeNei.BOWER;
    }

    @Override
    String titleKey() {
        return "valiermagic.nei.fae_bower";
    }

    @Override
    int defaultHeight() {
        return 65;
    }

    @Override
    int perPage() {
        return 2;
    }

    @Override
    Rectangle transferRect() {
        return new Rectangle(45, 11, 24, 17);
    }

    @Override
    List<Row> rows() {
        return KEPT.get(FaeBowerNei::build);
    }

    /** One row per species, at its index. */
    static List<Row> build() {
        List<Row> out = new ArrayList<>();
        if (!FaeNei.loaded()) return out;
        int ticks = Math.max(1, FaeConfig.cycleTicks);
        for (FaeSpecies s : FaeSpecies.all()) {
            FaeGenome g = s.template();
            int brood = g.brood();
            Row r = new Row();
            ItemStack dust = FaeNei.dust(s, 1);
            r.slot(FaeNei.heir(s), 4, 11, IN, WELL)
                .slot(FaeNei.sprite(s, 1), 24, 11, IN, WELL)
                .slot(dust, 73, 11, OUT, WELL)
                .slot(FaeNei.heir(s), 120, 11, OTHER, WELL)
                .slot(FaeNei.sprite(s, brood), 140, 11, OTHER, WELL);
            r.age = dust;
            String weather = tr("valiermagic.nei.fae.weather." + Trait.WEATHERS[Trait.WEATHER.clamp(g.weather())]);
            String hours = tr("valiermagic.fairy.cond.hours." + Trait.HOURS_KEYS[Trait.HOURS.clamp(g.hours())]);
            r.text = new FaeText(2, 30, 162, 9, 4, 0, false)
                .para("", trf("valiermagic.nei.fae.bower.rate", FaeNei.num(FaeNei.dustPerCycle(s))), FaeText.TEXT)
                .para(
                    "",
                    trf("valiermagic.nei.fae.bower.end", Trait.BROOD.alleleName(g.shown(Trait.BROOD))),
                    FaeText.TEXT)
                .para(
                    "",
                    trf("valiermagic.nei.fae.bower.cycle", FaeNei.num(ticks / 20.0), ticks, hours, weather),
                    FaeText.TEXT)
                .done();
            out.add(r);
        }
        return out;
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {
        FaeSpecies s = FaeNei.dustSpecies(result);
        if (s != null) add(row(s.index));
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        if (FaeNei.isBower(ingredient)) {
            addAll();
            return;
        }
        FaeSpecies s = FaeNei.fairySpecies(ingredient);
        if (s != null) add(row(s.index));
    }

    @Override
    void background(Row r) {
        UiTheme.neiArrow(45, 11, (cycleticks % 40) * 24 / 40);
        // between each cycle's dust and what is left at the end: a thin rule
        Gui.drawRect(105, 11, 106, 28, 0xFF000000 | UiTheme.dim);
    }
}
