package com.valier.magic.embers.forged;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import org.lwjgl.opengl.GL11;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.NEIServerUtils;
import codechicken.nei.PositionedStack;
import codechicken.nei.api.API;
import codechicken.nei.recipe.TemplateRecipeHandler;
import gregtech.api.util.GTUtility;

/**
 * NEI pages for forged tools (only loaded when NEI is): assembling at the Dawnstone Anvil (head, binding, handle ->
 * tool) and the part stamps in the Stamper (stamp, molten metal -> part). The assembler's head recipes show on
 * GregTech's own assembler page. Drawn like the Embers machine pages.
 */
public final class ForgedNei {

    private ForgedNei() {}

    static void register() {
        add(new Assembly(), new ItemStack(Content.dawnstoneAnvil));
        add(new PartStamps(), new ItemStack(Content.stamper));
    }

    private static void add(Base h, ItemStack machine) {
        API.registerRecipeHandler(h);
        API.registerUsageHandler(h);
        API.addRecipeCatalyst(machine, h);
    }

    static final String SLOT_TEX = "textures/gui/container/generic_54.png",
        ARROW_TEX = "textures/gui/container/furnace.png";

    /** Shared look: slots, an arrow, a note under it. */
    public abstract static class Base extends TemplateRecipeHandler {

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

        abstract String id();

        abstract String nameKey();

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
            for (Cached c : all()) if (NEIServerUtils.areStacksSameTypeCrafting(c.out.item, result)) arecipes.add(c);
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
            if (c.note != null) GuiDraw.drawStringC(c.note, 85, 55, 0x404040, false);
        }

        static FluidStack fluidOf(ItemStack s) {
            if (s == null) return null;
            FluidStack f = GTUtility.getFluidFromDisplayStack(s);
            if (f == null) f = FluidContainerRegistry.getFluidForFilledItem(s);
            return f;
        }
    }

    /** Head + binding + handle -> tool, struck with the Tinker's Hammer, for each sample material. */
    public static final class Assembly extends Base {

        public Assembly() {}

        private List<Cached> cache;

        @Override
        String id() {
            return "valiermagic.forged_assembly";
        }

        @Override
        String nameKey() {
            return "valiermagic.embers.forged.nei.assembly";
        }

        @Override
        List<Cached> all() {
            if (cache != null) return cache;
            List<Cached> l = new ArrayList<>();
            String note = StatCollector.translateToLocal("valiermagic.embers.forged.nei.strike");
            for (int k = 0; k <= ToolParts.HEAD_SWORD; k++) for (String m : ForgedMaterials.SAMPLES) {
                if (!ForgedMaterials.known(m)) continue;
                ItemStack tool = ForgedTools.make(k, m, m, m);
                if (tool == null) continue;
                List<ItemStack> bindings = withGt(ToolParts.make(ToolParts.BINDING, m), "ring" + m);
                List<ItemStack> handles = withGt(ToolParts.make(ToolParts.HANDLE, m), "stick" + m);
                l.add(
                    new Cached(
                        Arrays.asList(
                            new PositionedStack(ToolParts.make(k, m), 15, 24),
                            new PositionedStack(bindings, 33, 24),
                            new PositionedStack(handles, 51, 24)),
                        new PositionedStack(tool, 111, 24),
                        note));
            }
            return cache = l;
        }

        /** Our part, then the GT item of the ore name (a ring or rod), if any. */
        private static List<ItemStack> withGt(ItemStack part, String ore) {
            List<ItemStack> l = new ArrayList<>();
            l.add(part);
            List<ItemStack> gt = OreDictionary.getOres(ore);
            if (!gt.isEmpty()) {
                ItemStack g = gt.get(0)
                    .copy();
                g.stackSize = 1;
                if (g.getItemDamage() == OreDictionary.WILDCARD_VALUE) g.setItemDamage(0);
                l.add(g);
            }
            return l;
        }
    }

    /** Part stamp + the Melter's molten metal -> a part of that metal, in the Stamper. */
    public static final class PartStamps extends Base {

        public PartStamps() {}

        private List<Cached> cache;

        @Override
        String id() {
            return "valiermagic.part_stamps";
        }

        @Override
        String nameKey() {
            return "valiermagic.embers.forged.nei.stamps";
        }

        @Override
        List<Cached> all() {
            if (cache != null) return cache;
            List<Cached> l = new ArrayList<>();
            String note = StatCollector
                .translateToLocalFormatted("valiermagic.embers.nei.ember", (int) Math.round(EmbersConfig.stamperEmber));
            for (Object[] r : ForgedStamping.listing()) {
                ItemStack fluid = GTUtility.getFluidDisplayStack((FluidStack) r[1], true);
                l.add(
                    new Cached(
                        Arrays.asList(new PositionedStack(r[0], 51, 6), new PositionedStack(fluid, 51, 34)),
                        new PositionedStack(r[2], 111, 24),
                        note));
            }
            return cache = l;
        }
    }
}
