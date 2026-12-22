package com.valier.magic.fae.mirror.client;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import org.lwjgl.opengl.GL11;

import com.valier.magic.fae.mirror.MirrorFairies;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.PositionedStack;
import codechicken.nei.recipe.TemplateRecipeHandler;
import forestry.api.apiculture.BeeManager;
import forestry.api.apiculture.IAlleleBeeSpecies;
import forestry.api.genetics.IAllele;
import forestry.api.genetics.IMutation;

/**
 * Fairy Bower, breeding: every bee mutation as fairies. Two parents (Heirs shown) may leave an Heir of the third kind,
 * at the bee mod's own base chance (before the Bower's mutation factor), with the mutation's own conditions listed.
 * Secret mutations are left out, as in Forestry's own books. R on a fairy: how to breed it; U: what it breeds into.
 */
public class MirrorBreedNei extends TemplateRecipeHandler {

    static final String ID = "valiermagic.mirror.breed";

    final class Cached extends CachedRecipe {

        final IAlleleBeeSpecies a, b, child;
        final PositionedStack pa, pb, out;
        final String chance, powered;
        com.valier.magic.fae.genetics.Catalyst catalyst;
        PositionedStack under;
        final List<String> needs = new ArrayList<>();

        Cached(IMutation m, IAlleleBeeSpecies a, IAlleleBeeSpecies b, IAlleleBeeSpecies child) {
            this.a = a;
            this.b = b;
            this.child = child;
            pa = new PositionedStack(MirrorNeiUtil.heir(a), 6, 6);
            pb = new PositionedStack(MirrorNeiUtil.heir(b), 40, 6);
            out = new PositionedStack(MirrorNeiUtil.heir(child), 110, 6);
            // 1.9: no dice; the arrow shows none. The powered Bowers' block under, when the mutation has one.
            chance = "";
            com.valier.magic.fae.genetics.Catalyst cat = m instanceof forestry.api.apiculture.IBeeMutation bm
                ? com.valier.magic.fae.mirror.MirrorBreed.catalyst(bm)
                : null;
            powered = cat == null ? null
                : StatCollector.translateToLocalFormatted("valiermagic.nei.mirror.powered", cat.displayName());
            catalyst = cat;
            ItemStack cs = cat == null ? null : cat.stack();
            under = cs == null ? null : new PositionedStack(cs, 146, 6);
            Collection<String> sc = m.getSpecialConditions();
            int max = powered == null ? 3 : 2;
            if (sc != null) for (String s : sc) if (s != null && needs.size() < max) needs.add(s);
        }

        @Override
        public List<PositionedStack> getIngredients() {
            List<PositionedStack> l = new ArrayList<>();
            l.add(pa);
            l.add(pb);
            return l;
        }

        @Override
        public PositionedStack getResult() {
            return out;
        }

        @Override
        public List<PositionedStack> getOtherStacks() {
            List<PositionedStack> l = new ArrayList<>();
            if (under != null) l.add(under);
            return l;
        }
    }

    private static IAlleleBeeSpecies bee(IAllele a) {
        return a instanceof IAlleleBeeSpecies ? (IAlleleBeeSpecies) a : null;
    }

    List<Cached> all() {
        List<Cached> l = new ArrayList<>();
        for (IMutation m : BeeManager.beeRoot.getMutations(true)) {
            IAllele[] t = m.getTemplate();
            IAlleleBeeSpecies a = bee(m.getAllele0()), b = bee(m.getAllele1()),
                c = t == null || t.length == 0 ? null : bee(t[0]);
            if (a == null || b == null || c == null) continue;
            if (MirrorFairies.indexOf(a) < 0 || MirrorFairies.indexOf(b) < 0 || MirrorFairies.indexOf(c) < 0) continue;
            if (MirrorNeiUtil.heir(a) == null || MirrorNeiUtil.heir(b) == null || MirrorNeiUtil.heir(c) == null)
                continue;
            l.add(new Cached(m, a, b, c));
        }
        return l;
    }

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal("valiermagic.nei.mirror.breed");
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
        IAlleleBeeSpecies sp = MirrorNeiUtil.species(result);
        if (sp == null) return;
        for (Cached c : all()) if (c.child == sp) arecipes.add(c);
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        IAlleleBeeSpecies sp = MirrorNeiUtil.species(ingredient);
        if (sp == null) {
            // U on a block: the bee fairy mutations it unlocks under a powered Bower
            for (Cached c : all()) if (c.catalyst != null && c.catalyst.matches(ingredient)) arecipes.add(c);
            return;
        }
        for (Cached c : all()) if (c.a == sp || c.b == sp) arecipes.add(c);
    }

    @Override
    public void drawBackground(int recipe) {
        GL11.glColor4f(1, 1, 1, 1);
        Cached c = (Cached) arecipes.get(recipe);
        GuiDraw.changeTexture(MirrorNeiUtil.SLOT_TEX);
        for (PositionedStack ps : new PositionedStack[] { c.pa, c.pb, c.out, c.under })
            if (ps != null) GuiDraw.drawTexturedModalRect(ps.relx - 1, ps.rely - 1, 7, 17, 18, 18);
    }

    @Override
    public void drawExtras(int recipe) {
        Cached c = (Cached) arecipes.get(recipe);
        GuiDraw.drawString("+", 29, 10, 0x404040, false);
        GuiDraw.drawStringC("→", 86, 10, 0x404040, false);
        int y = 28;
        GuiDraw.drawString(StatCollector.translateToLocal("valiermagic.nei.mirror.always"), 6, y, 0x306030, false);
        y += 9;
        if (c.powered != null) {
            GuiDraw.drawString(c.powered, 6, y, 0x305080, false);
            y += 9;
        }
        for (String n : c.needs) {
            GuiDraw.drawString(
                StatCollector.translateToLocalFormatted("valiermagic.nei.mirror.special", n),
                6,
                y,
                0x803030,
                false);
            y += 9;
        }
    }
}
