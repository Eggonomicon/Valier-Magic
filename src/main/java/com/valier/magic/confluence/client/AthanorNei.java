package com.valier.magic.confluence.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidStack;

import org.lwjgl.opengl.GL11;

import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.athanor.AthanorMode;
import com.valier.magic.confluence.athanor.AthanorRecipe;
import com.valier.magic.confluence.athanor.AthanorRecipes;
import com.valier.magic.confluence.item.ItemHeartstone;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.NEIServerUtils;
import codechicken.nei.PositionedStack;
import codechicken.nei.api.API;
import codechicken.nei.recipe.TemplateRecipeHandler;
import gregtech.api.util.GTUtility;

/**
 * NEI: one tab per Athanor mode (Fusion, Calcination, Distillation, Conjunction), every recipe of both schools from
 * {@link AthanorRecipes}: item and fluid inputs on the left, results on the right, then the coil it needs, its time,
 * its
 * ember, starlight and Quintessence for one parallel, and the programmed circuit that picks the mode. Catalysts: the
 * controller and the coils.
 */
public final class AthanorNei extends TemplateRecipeHandler {

    final AthanorMode mode;

    AthanorNei(AthanorMode mode) {
        this.mode = mode;
        loadTransferRects(); // NEI's constructor asked before the mode was set
    }

    /** NEI copies a handler for every lookup; the default copy needs a no-argument constructor. */
    @Override
    public TemplateRecipeHandler newInstance() {
        return new AthanorNei(mode);
    }

    /** One id per mode: NEI keeps only the first handler of each id, and the default id is the class name. */
    @Override
    public String getHandlerId() {
        return id();
    }

    public static void register() {
        for (AthanorMode m : AthanorMode.values()) {
            AthanorNei h = new AthanorNei(m);
            API.registerRecipeHandler(h);
            API.registerUsageHandler(h);
            API.addRecipeCatalyst(new ItemStack(AthanorContent.controller), h);
        }
    }

    String id() {
        return "valiermagic.athanor." + mode.name()
            .toLowerCase();
    }

    final class Cached extends CachedRecipe {

        final AthanorRecipe r;
        final List<PositionedStack> in = new ArrayList<>(), out = new ArrayList<>();

        Cached(AthanorRecipe r) {
            this.r = r;
            int i = 0;
            for (AthanorRecipe.Ingredient g : r.inputs) {
                List<ItemStack> l = ConfluenceNei.stacks(g.item);
                List<ItemStack> sized = new ArrayList<>();
                for (ItemStack s : l) {
                    ItemStack c = s.copy();
                    c.stackSize = g.count;
                    sized.add(c);
                }
                in.add(new PositionedStack(sized, 5 + (i % 3) * 18, 6 + (i / 3) * 18));
                i++;
            }
            for (FluidStack f : r.fluidInputs) {
                in.add(
                    new PositionedStack(GTUtility.getFluidDisplayStack(f, true), 5 + (i % 3) * 18, 6 + (i / 3) * 18));
                i++;
            }
            in.add(new PositionedStack(GTUtility.getIntegratedCircuit(r.mode.circuit()), 5, 6 + 2 * 18));
            int o = 0;
            for (ItemStack s : r.outputs) {
                out.add(new PositionedStack(s, 111 + (o % 3) * 18, 6 + (o / 3) * 18));
                o++;
            }
            for (FluidStack f : r.fluidOutputs) {
                out.add(
                    new PositionedStack(GTUtility.getFluidDisplayStack(f, true), 111 + (o % 3) * 18, 6 + (o / 3) * 18));
                o++;
            }
        }

        @Override
        public List<PositionedStack> getIngredients() {
            return getCycledIngredients(cycleticks / 20, in);
        }

        @Override
        public PositionedStack getResult() {
            return out.isEmpty() ? null : out.get(0);
        }

        @Override
        public List<PositionedStack> getOtherStacks() {
            return out.size() > 1 ? out.subList(1, out.size()) : Collections.emptyList();
        }
    }

    List<Cached> all() {
        List<Cached> l = new ArrayList<>();
        for (AthanorRecipe r : AthanorRecipes.of(mode)) l.add(new Cached(r));
        return l;
    }

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal(
            "valiermagic.athanor.nei." + mode.name()
                .toLowerCase());
    }

    @Override
    public String getOverlayIdentifier() {
        return id();
    }

    @Override
    public String getGuiTexture() {
        return ConfluenceNei.SLOT_TEX;
    }

    @Override
    public int recipiesPerPage() {
        return 1;
    }

    @Override
    public void loadTransferRects() {
        if (mode == null) return; // called from NEI's constructor, before the mode is set
        transferRects.add(new RecipeTransferRect(new java.awt.Rectangle(70, 24, 30, 18), id()));
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if (id().equals(outputId)) arecipes.addAll(all());
        else super.loadCraftingRecipes(outputId, results);
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {
        FluidStack fr = ConfluenceNei.fluidOf(result);
        for (Cached c : all()) for (PositionedStack ps : c.out) {
            FluidStack fo = ConfluenceNei.fluidOf(ps.item);
            if (fr != null && fo != null && fr.getFluid() == fo.getFluid()
                || fr == null && fo == null && NEIServerUtils.areStacksSameTypeCrafting(ps.item, result)) {
                arecipes.add(c);
                break;
            }
        }
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        FluidStack fi = ConfluenceNei.fluidOf(ingredient);
        for (Cached c : all()) for (PositionedStack ps : c.in) {
            boolean hit = false;
            for (ItemStack s : ps.items) {
                FluidStack fs = ConfluenceNei.fluidOf(s);
                if (fi != null && fs != null ? fi.getFluid() == fs.getFluid()
                    : NEIServerUtils.areStacksSameTypeCrafting(s, ingredient)) {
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

    @Override
    public void drawBackground(int recipe) {
        GL11.glColor4f(1, 1, 1, 1);
        Cached c = (Cached) arecipes.get(recipe);
        GuiDraw.changeTexture(ConfluenceNei.SLOT_TEX);
        for (PositionedStack ps : c.in) GuiDraw.drawTexturedModalRect(ps.relx - 1, ps.rely - 1, 7, 17, 18, 18);
        for (PositionedStack ps : c.out) GuiDraw.drawTexturedModalRect(ps.relx - 1, ps.rely - 1, 7, 17, 18, 18);
        GuiDraw.drawStringC("→", 85, 26, 0x404040, false);
    }

    @Override
    public void drawExtras(int recipe) {
        AthanorRecipe r = ((Cached) arecipes.get(recipe)).r;
        int y = 66;
        GuiDraw.drawString(
            StatCollector.translateToLocalFormatted(
                "valiermagic.athanor.nei.coil",
                ItemHeartstone.AGES[Math.max(0, Math.min(12, r.minCoil - 1))].toUpperCase(),
                r.ticks / 20.0),
            4,
            y,
            0x404040,
            false);
        y += 11;
        GuiDraw.drawString(
            StatCollector.translateToLocalFormatted(
                "valiermagic.athanor.nei.cost",
                fmt(r.ember),
                fmt(r.starlight),
                r.quintessence),
            4,
            y,
            0x404040,
            false);
        y += 11;
        if (r.mode == AthanorMode.FUSION) {
            GuiDraw.drawString(
                StatCollector.translateToLocal("valiermagic.athanor.nei.fusion_note"),
                4,
                y,
                0x606060,
                false);
            y += 11;
        }
        if (r.condition != null) GuiDraw
            .drawString(StatCollector.translateToLocal("valiermagic.athanor.nei.condition"), 4, y, 0x606060, false);
    }

    static String fmt(double v) {
        if (v >= 1e6) return String.format("%.1fM", v / 1e6);
        if (v >= 1e4) return String.format("%.0fk", v / 1e3);
        return String.format("%.0f", v);
    }
}
