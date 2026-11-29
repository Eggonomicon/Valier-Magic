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
        return of(stack, null);
    }

    /** The first recipe for {@code stack} whose type name contains {@code type} (any type if null or none matches). */
    static NeiRecipeView of(ItemStack stack, String type) {
        try { // each registered handler asked directly (NEI's classic way), the serial ones too
            List<ICraftingHandler> all = new ArrayList<>(GuiCraftingRecipe.craftinghandlers);
            all.addAll(GuiCraftingRecipe.serialCraftingHandlers);
            ICraftingHandler any = null;
            String want = type == null ? null : type.toLowerCase(java.util.Locale.ROOT);
            for (ICraftingHandler base : all) {
                ICraftingHandler h = base.getRecipeHandler("item", stack);
                if (h == null || h.numRecipes() <= 0) continue;
                if (want == null) return new NeiRecipeView(h);
                String name = h.getRecipeName();
                if (name != null && name.toLowerCase(java.util.Locale.ROOT)
                    .contains(want)) return new NeiRecipeView(h);
                if (any == null) any = h;
            }
            if (any != null) return new NeiRecipeView(any);
            ValierMagic.LOG.info("[Codex] NEI knows no recipe for {}", stack);
        } catch (Throwable t) {
            ValierMagic.LOG.warn("[Codex] NEI has no recipe view for {}: {}", stack, t.toString());
        }
        return null;
    }

    static void open(ItemStack stack) {
        GuiCraftingRecipe.openRecipeGui("item", stack);
    }

    /** A recipe item and its place in the handler's own layout (x, y of its 16 x 16 icon). */
    static final class Slot {

        final ItemStack item;
        final int x, y;

        Slot(ItemStack item, int x, int y) {
            this.item = item;
            this.x = x;
            this.y = y;
        }
    }

    /** The recipe type's name as NEI shows it ("Shaped Crafting", "Luminous Crafting Table", "Assembler"...). */
    String name() {
        try {
            return handler.getRecipeName();
        } catch (Throwable t) {
            return null;
        }
    }

    /** Recipe 0's ingredients and other stacks (not the result), as they are now (ore names cycle). */
    List<Slot> inputs() {
        List<Slot> out = new ArrayList<>();
        if (broken) return out;
        try {
            List<PositionedStack> stacks = new ArrayList<>(handler.getIngredientStacks(0));
            List<PositionedStack> other = handler.getOtherStacks(0);
            if (other != null) stacks.addAll(other);
            for (PositionedStack ps : stacks)
                if (ps != null && ps.item != null) out.add(new Slot(ps.item, ps.relx, ps.rely));
        } catch (Throwable t) {
            broken = true;
        }
        return out;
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
