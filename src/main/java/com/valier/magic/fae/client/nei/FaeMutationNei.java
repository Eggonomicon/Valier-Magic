package com.valier.magic.fae.client.nei;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.renderer.Tessellator;
import net.minecraft.item.ItemStack;

import org.lwjgl.opengl.GL11;

import com.valier.magic.client.UiTheme;
import com.valier.magic.fae.FaeNei;
import com.valier.magic.fae.genetics.FaeMutations;
import com.valier.magic.fae.genetics.FaeSpecies;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.recipe.TemplateRecipeHandler;

/**
 * Fairy Mutations ({@code valiermagic.fae_mutation}; 65 high, two a page): the Heir of one parent and the Sprite of
 * the other, a pair of wings drawn in the result's glow, the result's Heir; under them the chance for each parent's
 * copy (times {@code fae.mutationFactor}) and the condition the Bower must meet when the young are left. Every row
 * shows from the start. R on a fairy: the rows making its species; U on a fairy: the rows it parents (its hidden copy
 * too, once read); U on the Fairy Bower: all.
 */
public class FaeMutationNei extends FaeNeiPage {

    static final Kept KEPT = new Kept();

    static final class MutationRow extends Row {

        FaeMutations.Mutation m;
        com.valier.magic.fae.genetics.Catalyst catalyst;
        int glow;
    }

    @Override
    public TemplateRecipeHandler newInstance() {
        return new FaeMutationNei();
    }

    @Override
    String id() {
        return FaeNei.MUTATION;
    }

    @Override
    String titleKey() {
        return "valiermagic.nei.fae_mutation";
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
        return new Rectangle(76, 12, 24, 20);
    }

    @Override
    List<Row> rows() {
        return KEPT.get(FaeMutationNei::build);
    }

    static List<Row> build() {
        List<Row> out = new ArrayList<>();
        if (!FaeNei.loaded()) return out;
        for (FaeMutations.Mutation m : FaeMutations.all()) {
            MutationRow r = new MutationRow();
            r.m = m;
            r.glow = m.result.glowColor;
            ItemStack result = FaeNei.heir(m.result);
            r.slot(FaeNei.heir(m.a), 18, 14, IN, WELL)
                .slot(FaeNei.sprite(m.b, 1), 52, 14, IN, WELL)
                .slot(result, 116, 14, OUT, BIG);
            r.age = result;
            // 1.9: no dice, as CropsNH: the whole brood, when the condition holds in a plain Bower, or with the block
            // (shown as a stack, so U on it finds these rows) under a powered one.
            com.valier.magic.fae.genetics.Catalyst c = com.valier.magic.fae.genetics.Catalyst.forCondition(m.condition);
            r.catalyst = c;
            if (c != null) r.slot(c.stack(), 146, 16, OTHER, WELL);
            FaeText t = new FaeText(2, 38, 162, 9, 3, 0, true)
                .para(tr("valiermagic.nei.fae.mutation.plain"), capital(m.condition.describe()), FaeText.VALUE);
            if (c != null) t.para(tr("valiermagic.nei.fae.mutation.powered"), c.displayName(), FaeText.VALUE);
            t.para("", tr("valiermagic.nei.fae.mutation.target"), FaeText.DIM);
            r.text = t.done();
            out.add(r);
        }
        return out;
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {
        FaeSpecies s = FaeNei.fairySpecies(result);
        if (s == null) return;
        for (Row r : rows()) if (((MutationRow) r).m.result == s) add(r);
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        if (FaeNei.isBower(ingredient)) {
            addAll();
            return;
        }
        boolean block = false;
        for (Row r : rows()) {
            MutationRow mr = (MutationRow) r;
            if (mr.catalyst != null && mr.catalyst.matches(ingredient)) {
                add(r);
                block = true;
            }
        }
        if (block) return;
        List<FaeSpecies> parents = FaeNei.parentSpecies(ingredient);
        if (parents.isEmpty()) return;
        for (Row r : rows()) {
            FaeMutations.Mutation m = ((MutationRow) r).m;
            if (parents.contains(m.a) || parents.contains(m.b)) add(r);
        }
    }

    @Override
    void background(Row r) {
        int alpha = 170 + (int) Math.round(45 * Math.sin(cycleticks / 7.0));
        wings(88, 22, ((MutationRow) r).glow, alpha);
    }

    @Override
    void extras(Row r) {
        GuiDraw.drawStringC("+", 44, 18, UiTheme.dim, false);
        if (((MutationRow) r).catalyst != null)
            GuiDraw.drawStringC(tr("valiermagic.nei.fae.under"), 155, 6, UiTheme.dim, false);
    }

    // ---- the wing mark: four lobes in the result's glow, edged, round a thin body (code-drawn, no sheet)
    static final int SEGMENTS = 18;

    static void wings(int cx, int cy, int rgb, int alpha) {
        int edge = UiTheme.dark() ? FaeSpecies.lighten(rgb, 1.3) : UiTheme.ink(rgb);
        GL11.glPushAttrib(GL11.GL_ENABLE_BIT | GL11.GL_COLOR_BUFFER_BIT | GL11.GL_CURRENT_BIT | GL11.GL_LINE_BIT);
        GL11.glDisable(GL11.GL_TEXTURE_2D);
        GL11.glDisable(GL11.GL_CULL_FACE);
        GL11.glDisable(GL11.GL_LIGHTING);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
        for (int side = -1; side <= 1; side += 2) {
            lobe(cx + side * 6.5, cy - 3, 7.5, 4, -side * 0.5, rgb, alpha, edge); // the forewing, raised
            lobe(cx + side * 5.0, cy + 4, 5, 3, side * 0.55, rgb, alpha, edge); // the hindwing, lowered
        }
        Tessellator t = Tessellator.instance;
        t.startDrawingQuads();
        t.setColorRGBA_I(edge, 255);
        t.addVertex(cx - 1, cy + 7, 0);
        t.addVertex(cx + 1, cy + 7, 0);
        t.addVertex(cx + 1, cy - 6, 0);
        t.addVertex(cx - 1, cy - 6, 0);
        t.draw();
        GL11.glPopAttrib();
        GL11.glColor4f(1f, 1f, 1f, 1f);
    }

    /** One wing lobe: an ellipse at (x, y), radii rx, ry, turned by {@code turn} radians, filled and edged. */
    static void lobe(double x, double y, double rx, double ry, double turn, int fill, int alpha, int edge) {
        double c = Math.cos(turn), s = Math.sin(turn);
        Tessellator t = Tessellator.instance;
        t.startDrawing(GL11.GL_TRIANGLE_FAN);
        t.setColorRGBA_I(fill, Math.max(0, Math.min(255, alpha)));
        t.addVertex(x, y, 0);
        for (int i = 0; i <= SEGMENTS; i++) {
            double a = i * 2 * Math.PI / SEGMENTS, px = Math.cos(a) * rx, py = Math.sin(a) * ry;
            t.addVertex(x + px * c - py * s, y + px * s + py * c, 0);
        }
        t.draw();
        t.startDrawing(GL11.GL_LINE_LOOP);
        t.setColorRGBA_I(edge, 255);
        for (int i = 0; i < SEGMENTS; i++) {
            double a = i * 2 * Math.PI / SEGMENTS, px = Math.cos(a) * rx, py = Math.sin(a) * ry;
            t.addVertex(x + px * c - py * s, y + px * s + py * c, 0);
        }
        t.draw();
    }
}
