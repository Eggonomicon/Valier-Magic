package com.valier.magic.sorcery.nei;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import org.lwjgl.opengl.GL11;

import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.item.ItemConstellationPaper;
import com.valier.magic.sorcery.machine.TileAttunementAltar;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Constellations;
import com.valier.magic.sorcery.socket.SorcerySockets;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.NEIServerUtils;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;

/**
 * NEI's page for the Attunement Altar: a Resonant crystal and a constellation (its star chart shown) make that
 * constellation's gem, with when the constellation is in the sky and what the attunement costs.
 */
public class AttunementNei extends TemplateRecipeHandler {

    public static final String ID = "valiersorcery.attunement";

    final class Cached extends CachedRecipe {

        final Constellation c;
        final PositionedStack crystal, chart, gem;

        Cached(Constellation c) {
            this.c = c;
            crystal = new PositionedStack(SorcerySockets.crystal(3), 20, 14);
            chart = new PositionedStack(ItemConstellationPaper.of(c), 44, 14);
            gem = new PositionedStack(SorceryItems.gems[c.index].make(3, null), 110, 14);
        }

        @Override
        public List<PositionedStack> getIngredients() {
            List<PositionedStack> l = new ArrayList<>();
            l.add(crystal);
            l.add(chart);
            return l;
        }

        @Override
        public PositionedStack getResult() {
            return gem;
        }
    }

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal("tile.valiersorcery.attunement_altar.name");
    }

    @Override
    public String getOverlayIdentifier() {
        return ID;
    }

    @Override
    public String getGuiTexture() {
        return "valiermagic:textures/gui/sorcery/luminous_table.png";
    }

    @Override
    public int recipiesPerPage() {
        return 2;
    }

    @Override
    public void loadTransferRects() {
        transferRects.add(new RecipeTransferRect(new Rectangle(70, 14, 22, 15), ID));
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if (ID.equals(outputId)) for (Constellation c : Constellations.ALL) arecipes.add(new Cached(c));
        else super.loadCraftingRecipes(outputId, results);
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {
        for (Constellation c : Constellations.ALL)
            if (result.getItem() == SorceryItems.gems[c.index]) arecipes.add(new Cached(c));
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        for (Constellation c : Constellations.ALL) {
            Cached r = new Cached(c);
            if (NEIServerUtils.areStacksSameTypeCrafting(ingredient, r.crystal.item)
                || NEIServerUtils.areStacksSameTypeCrafting(ingredient, r.chart.item)) arecipes.add(r);
        }
    }

    @Override
    public void drawBackground(int recipe) {
        GL11.glColor4f(1, 1, 1, 1);
        GuiDraw.changeTexture(getGuiTexture());
        GuiDraw.drawTexturedModalRect(19, 13, 29, 16, 18, 18); // slot frames from the table menu
        GuiDraw.drawTexturedModalRect(43, 13, 29, 16, 18, 18);
        GuiDraw.drawTexturedModalRect(70, 14, 92, 35, 22, 15); // the arrow
        GuiDraw.drawTexturedModalRect(105, 9, 120, 31, 26, 26); // the output slot
    }

    @Override
    public void drawExtras(int recipe) {
        Cached r = (Cached) arecipes.get(recipe);
        String kind = r.c.kind.name()
            .toLowerCase();
        GuiDraw.drawString(StatCollector.translateToLocal("valiersorcery.nei.kind." + kind), 2, 38, 0x404060, false);
        GuiDraw.drawString(
            StatCollector.translateToLocalFormatted(
                "valiersorcery.nei.attunement",
                (int) TileAttunementAltar.EMBER_COST,
                (int) TileAttunementAltar.STARLIGHT_COST),
            2,
            48,
            0x404060,
            false);
        GuiDraw.drawString(
            StatCollector
                .translateToLocalFormatted("valiersorcery.nei.attunement_time", TileAttunementAltar.TICKS / 20),
            2,
            58,
            0x404060,
            false);
    }
}
