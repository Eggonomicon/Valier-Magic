package com.valier.magic.embers.nei;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.opengl.GL11;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.NEIServerUtils;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;
import gregtech.api.util.GTUtility;

/**
 * Shared look for the Embers machine pages in NEI: slots drawn from the vanilla container art, an arrow, a line of text
 * (ember cost) under it, and molten metal shown as GregTech's fluid display items (so NEI can look the fluid up in
 * GregTech's own recipes too).
 */
public abstract class EmbersNeiHandler extends TemplateRecipeHandler {

    static final String SLOT_TEX = "textures/gui/container/generic_54.png",
        ARROW_TEX = "textures/gui/container/furnace.png";

    /** One recipe: inputs, output, a note under the arrow. */
    final class Cached extends CachedRecipe {

        final List<PositionedStack> in = new ArrayList<>();
        final PositionedStack out;
        final String note;

        Cached(List<PositionedStack> in, PositionedStack out, String note) {
            this.in.addAll(in);
            this.out = out;
            this.note = note;
        }

        @Override
        public List<PositionedStack> getIngredients() {
            return getCycledIngredients(cycleticks / 20, in);
        }

        @Override
        public PositionedStack getResult() {
            return out;
        }
    }

    /** The NEI id ("valiermagic.melter"), also used to open all of its recipes. */
    abstract String id();

    abstract String nameKey();

    /** All of this machine's recipes. */
    abstract List<Cached> all();

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal(nameKey());
    }

    @Override
    public String getOverlayIdentifier() {
        return id();
    }

    @Override
    public String getGuiTexture() {
        return SLOT_TEX;
    }

    @Override
    public void loadTransferRects() {
        transferRects.add(new RecipeTransferRect(new java.awt.Rectangle(73, 23, 24, 18), id()));
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if (id().equals(outputId)) arecipes.addAll(all());
        else super.loadCraftingRecipes(outputId, results);
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {
        FluidStack fr = fluidOf(result);
        for (Cached c : all()) {
            ItemStack o = c.out.item;
            FluidStack fo = fluidOf(o);
            if (fr != null && fo != null && fr.getFluid() == fo.getFluid()
                || fr == null && fo == null && NEIServerUtils.areStacksSameTypeCrafting(o, result)) arecipes.add(c);
        }
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        FluidStack fi = fluidOf(ingredient);
        for (Cached c : all()) {
            for (PositionedStack ps : c.in) {
                boolean hit = false;
                for (ItemStack s : ps.items) {
                    FluidStack fs = fluidOf(s);
                    if (fi != null && fs != null && fi.getFluid() == fs.getFluid()
                        || fi == null && fs == null && NEIServerUtils.areStacksSameTypeCrafting(s, ingredient)) {
                        hit = true;
                        break;
                    }
                }
                if (hit) {
                    c.setIngredientPermutation(Collections.singletonList(ps), ingredient);
                    arecipes.add(c);
                    break;
                }
            }
        }
    }

    @Override
    public void drawBackground(int recipe) {
        GL11.glColor4f(1, 1, 1, 1);
        Cached c = (Cached) arecipes.get(recipe);
        GuiDraw.changeTexture(SLOT_TEX);
        for (PositionedStack ps : c.in) GuiDraw.drawTexturedModalRect(ps.relx - 1, ps.rely - 1, 7, 17, 18, 18);
        GuiDraw.drawTexturedModalRect(c.out.relx - 1, c.out.rely - 1, 7, 17, 18, 18);
        GuiDraw.changeTexture(ARROW_TEX);
        GuiDraw.drawTexturedModalRect(74, 23, 79, 34, 24, 17);
    }

    @Override
    public void drawExtras(int recipe) {
        Cached c = (Cached) arecipes.get(recipe);
        GuiDraw.changeTexture(ARROW_TEX);
        int w = (cycleticks % 40) * 24 / 40;
        GuiDraw.drawTexturedModalRect(74, 23, 176, 14, w, 16);
        if (c.note != null) GuiDraw.drawStringC(c.note, 85, 48, 0x404040, false);
    }

    /** A molten metal amount as GregTech's fluid display item. */
    static ItemStack fluid(FluidStack f) {
        return GTUtility.getFluidDisplayStack(f, true);
    }

    /** The fluid of a fluid display item or a filled container, or null. */
    static FluidStack fluidOf(ItemStack s) {
        if (s == null) return null;
        FluidStack f = GTUtility.getFluidFromDisplayStack(s);
        if (f == null) f = FluidContainerRegistry.getFluidForFilledItem(s);
        return f;
    }
}
