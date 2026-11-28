package com.valier.magic.codex.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;

import org.lwjgl.opengl.GL11;

import com.valier.magic.ValierMagic;

import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.GuiCraftingRecipe;
import codechicken.nei.recipe.ICraftingHandler;

/**
 * A recipe page drawn by NEI's own handler for the item (crafting, the Luminous Table, GT machines...): its
 * background and foreground, then its stacks. Only touched when NEI is loaded. If the handler can't draw outside NEI's
 * own screen, the page shows the item instead (and a click still opens NEI's recipe screen).
 */
final class NeiRecipeView {

    final ICraftingHandler handler;
    ItemStack hovered;
    boolean broken;

    private NeiRecipeView(ICraftingHandler handler) {
        this.handler = handler;
    }

    static NeiRecipeView of(ItemStack stack) {
        try { // each registered handler asked directly (NEI's classic way), the serial ones too
            List<ICraftingHandler> all = new ArrayList<>(GuiCraftingRecipe.craftinghandlers);
            all.addAll(GuiCraftingRecipe.serialCraftingHandlers);
            for (ICraftingHandler base : all) {
                ICraftingHandler h = base.getRecipeHandler("item", stack);
                if (h != null && h.numRecipes() > 0) return new NeiRecipeView(h);
            }
            ValierMagic.LOG.info("[Codex] NEI knows no recipe for {}", stack);
        } catch (Throwable t) {
            ValierMagic.LOG.warn("[Codex] NEI has no recipe view for {}: {}", stack, t.toString());
        }
        return null;
    }

    static void open(ItemStack stack) {
        GuiCraftingRecipe.openRecipeGui("item", stack);
    }

    void tick() {
        if (broken) return;
        try {
            handler.onUpdate();
        } catch (Throwable t) {
            broken = true;
        }
    }

    /** Draws recipe 0 with its top left at (x, y); false if it couldn't. */
    boolean draw(GuiResearchPage page, int x, int y, int mouseX, int mouseY) {
        hovered = null;
        if (broken) return false;
        GL11.glPushMatrix();
        try {
            GL11.glTranslatef(x, y, 0);
            GL11.glColor4f(1, 1, 1, 1);
            handler.drawBackground(0);
            List<PositionedStack> stacks = new ArrayList<>(handler.getIngredientStacks(0));
            List<PositionedStack> other = handler.getOtherStacks(0);
            if (other != null) stacks.addAll(other);
            PositionedStack result = handler.getResultStack(0); // (getResultStacks is newer than some NEI builds)
            if (result != null) stacks.add(result);
            for (PositionedStack ps : stacks) {
                if (ps == null || ps.item == null) continue;
                page.item(ps.item, ps.relx, ps.rely);
                if (GuiResearchPage.over(mouseX, mouseY, x + ps.relx, y + ps.rely, 16, 16)) hovered = ps.item;
            }
            GL11.glColor4f(1, 1, 1, 1);
            handler.drawForeground(0);
            return true;
        } catch (Throwable t) {
            ValierMagic.LOG.warn("[Codex] NEI recipe view failed: {}", t.toString());
            broken = true;
            return false;
        } finally {
            GL11.glPopMatrix();
            GL11.glColor4f(1, 1, 1, 1);
        }
    }
}
