package com.valier.magic.sorcery.nei;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.oredict.OreDictionary;

import org.lwjgl.opengl.GL11;

import com.valier.magic.sorcery.altar.AltarRecipe;
import com.valier.magic.sorcery.altar.AltarRecipes;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.NEIServerUtils;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;

/**
 * NEI's page for the Luminous Crafting Table: each recipe's exact 3 x 3 pattern, its result, the starlight it uses and
 * how long it takes. Click the arrow (or press R/U on the table) for every table recipe.
 */
public class LuminousTableNei extends TemplateRecipeHandler {

    public static final String ID = "valiersorcery.luminous_table";

    final class Cached extends CachedRecipe {

        final AltarRecipe recipe;
        final List<PositionedStack> ins = new ArrayList<>();
        final PositionedStack out;

        Cached(AltarRecipe r) {
            recipe = r;
            for (int i = 0; i < 9; i++) {
                Object c = r.cell(i);
                if (c == null) continue;
                Object shown = c instanceof String ? OreDictionary.getOres((String) c) : c;
                if (shown instanceof List && ((List<?>) shown).isEmpty()) continue;
                PositionedStack p = new PositionedStack(shown, 6 + (i % 3) * 18, 6 + (i / 3) * 18);
                p.setMaxSize(1);
                ins.add(p);
            }
            out = new PositionedStack(r.output(), 100, 24);
        }

        @Override
        public List<PositionedStack> getIngredients() {
            return getCycledIngredients(cycleticks / 20, ins);
        }

        @Override
        public PositionedStack getResult() {
            return out;
        }
    }

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal("tile.valiersorcery.luminous_table.name");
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
    public void loadTransferRects() {
        transferRects.add(new RecipeTransferRect(new Rectangle(68, 24, 22, 15), ID));
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if (ID.equals(outputId)) {
            for (AltarRecipe r : AltarRecipes.all()) arecipes.add(new Cached(r));
        } else {
            super.loadCraftingRecipes(outputId, results);
        }
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {
        for (AltarRecipe r : AltarRecipes.all()) {
            if (NEIServerUtils.areStacksSameTypeCrafting(r.output(), result)) arecipes.add(new Cached(r));
        }
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        for (AltarRecipe r : AltarRecipes.all()) {
            Cached c = new Cached(r);
            if (c.contains(c.ins, ingredient)) arecipes.add(c);
        }
    }

    @Override
    public void drawBackground(int recipe) {
        GL11.glColor4f(1, 1, 1, 1);
        GuiDraw.changeTexture(getGuiTexture());
        // The table menu's grid, arrow and output slot (menu x 24..150, y 11..73).
        GuiDraw.drawTexturedModalRect(0, 0, 24, 11, 126, 62);
    }

    @Override
    public void drawExtras(int recipe) {
        Cached c = (Cached) arecipes.get(recipe);
        GuiDraw.drawString(
            StatCollector.translateToLocalFormatted("valiersorcery.nei.starlight", c.recipe.starlight),
            66,
            46,
            0x404060,
            false);
        GuiDraw.drawString(
            StatCollector.translateToLocalFormatted("valiersorcery.nei.time", c.recipe.ticks / 20.0),
            66,
            56,
            0x404060,
            false);
    }
}
