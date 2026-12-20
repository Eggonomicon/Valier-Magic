package com.valier.magic.fae.mirror.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import org.lwjgl.opengl.GL11;

import com.valier.magic.fae.mirror.MirrorConfig;
import com.valier.magic.fae.mirror.MirrorFairies;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.NEIServerUtils;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;
import forestry.api.apiculture.IAlleleBeeSpecies;

/**
 * Fairy Bower, produce: one page per mirrored species. Its Heir goes in; out come its bee's products (and, when the
 * bee is content, its specialty), each with the bee mod's own chance a cycle before the Bower's production factor.
 * R on a comb: the fairies that make it. U on a fairy: its produce.
 */
public class MirrorProduceNei extends TemplateRecipeHandler {

    static final String ID = "valiermagic.mirror.produce";

    final class Cached extends CachedRecipe {

        final IAlleleBeeSpecies sp;
        final PositionedStack fairy;
        final List<PositionedStack> out = new ArrayList<>();
        final List<String> chances = new ArrayList<>();
        int specialtyFrom = Integer.MAX_VALUE;

        Cached(IAlleleBeeSpecies sp) {
            this.sp = sp;
            fairy = new PositionedStack(MirrorNeiUtil.heir(sp), 6, 6);
            add(sp.getProductChances());
            specialtyFrom = out.size();
            add(sp.getSpecialtyChances());
        }

        private void add(Map<ItemStack, Float> m) {
            if (m == null) return;
            for (Map.Entry<ItemStack, Float> e : m.entrySet()) {
                if (e.getKey() == null || out.size() >= 12) continue;
                int i = out.size();
                out.add(new PositionedStack(e.getKey(), 48 + (i % 6) * 20, 6 + (i / 6) * 28));
                chances.add(String.format("%.0f%%", e.getValue() * 100f));
            }
        }

        @Override
        public PositionedStack getIngredient() {
            return fairy;
        }

        @Override
        public PositionedStack getResult() {
            return out.isEmpty() ? null : out.get(0);
        }

        @Override
        public List<PositionedStack> getOtherStacks() {
            return out.size() <= 1 ? new ArrayList<>() : out.subList(1, out.size());
        }
    }

    List<Cached> all() {
        List<Cached> l = new ArrayList<>();
        for (IAlleleBeeSpecies sp : MirrorFairies.species()) if (MirrorNeiUtil.heir(sp) != null) l.add(new Cached(sp));
        return l;
    }

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal("valiermagic.nei.mirror.produce");
    }

    @Override
    public String getOverlayIdentifier() {
        return ID;
    }

    @Override
    public String getGuiTexture() {
        return MirrorNeiUtil.SLOT_TEX;
    }

    @Override
    public int recipiesPerPage() {
        return 2;
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if (ID.equals(outputId)) arecipes.addAll(all());
        else super.loadCraftingRecipes(outputId, results);
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {
        if (result == null) return;
        for (Cached c : all()) for (PositionedStack ps : c.out) {
            if (NEIServerUtils.areStacksSameTypeCrafting(ps.item, result)) {
                arecipes.add(c);
                break;
            }
        }
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        IAlleleBeeSpecies sp = MirrorNeiUtil.species(ingredient);
        if (sp == null) return;
        for (Cached c : all()) if (c.sp == sp) arecipes.add(c);
    }

    @Override
    public void drawBackground(int recipe) {
        GL11.glColor4f(1, 1, 1, 1);
        Cached c = (Cached) arecipes.get(recipe);
        GuiDraw.changeTexture(MirrorNeiUtil.SLOT_TEX);
        GuiDraw.drawTexturedModalRect(c.fairy.relx - 1, c.fairy.rely - 1, 7, 17, 18, 18);
        for (PositionedStack ps : c.out) GuiDraw.drawTexturedModalRect(ps.relx - 1, ps.rely - 1, 7, 17, 18, 18);
    }

    @Override
    public void drawExtras(int recipe) {
        Cached c = (Cached) arecipes.get(recipe);
        for (int i = 0; i < c.out.size(); i++) {
            PositionedStack ps = c.out.get(i);
            int col = i >= c.specialtyFrom ? 0xB07020 : 0x404040;
            GuiDraw.drawStringC(c.chances.get(i), ps.relx + 8, ps.rely + 18, col, false);
        }
        GuiDraw.drawString(String.format("x%.2f", MirrorConfig.production), 6, 30, 0x404040, false);
        if (c.specialtyFrom < c.out.size()) GuiDraw
            .drawString(StatCollector.translateToLocal("valiermagic.nei.mirror.specialty"), 6, 52, 0xB07020, false);
    }
}
