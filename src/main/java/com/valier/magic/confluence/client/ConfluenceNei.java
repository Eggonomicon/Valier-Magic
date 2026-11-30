package com.valier.magic.confluence.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import org.lwjgl.opengl.GL11;

import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.ConfluenceRites;
import com.valier.magic.confluence.IRite;
import com.valier.magic.confluence.RingShape;
import com.valier.magic.confluence.RiteInfo;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.confluence.item.ItemHeartstone;
import com.valier.magic.confluence.tile.TileConfluenceStone;

import codechicken.lib.gui.GuiDraw;
import codechicken.nei.NEIServerUtils;
import codechicken.nei.PositionedStack;
import codechicken.nei.api.API;
import codechicken.nei.recipe.TemplateRecipeHandler;
import gregtech.api.util.GTUtility;

/**
 * One NEI page per Confluence rite, Embers' and Sorcery's alike (read from {@link ConfluenceRites}): the item on the
 * stone in the middle, the plinths' foci round it, what it makes on the right, and its kind, age, ring and cost
 * underneath. Catalysts: the Confluence Stone and the Confluence Hatch.
 */
public final class ConfluenceNei extends TemplateRecipeHandler {

    static final String SLOT_TEX = "textures/gui/container/generic_54.png";
    public static final String ID = "valiermagic.confluence_rite";

    public static void register() {
        ConfluenceNei h = new ConfluenceNei();
        API.registerRecipeHandler(h);
        API.registerUsageHandler(h);
        API.addRecipeCatalyst(new ItemStack(ConfluenceContent.stone), h);
        API.addRecipeCatalyst(new ItemStack(ConfluenceContent.hatch), h);
    }

    final class Cached extends CachedRecipe {

        final IRite rite;
        final List<PositionedStack> in = new ArrayList<>();
        final PositionedStack out;

        Cached(IRite rite) {
            this.rite = rite;
            RiteInfo info = rite.info();
            if (info.centre != null) in.add(new PositionedStack(stacks(info.centre), 51, 24));
            // the foci on a ring round the centre
            int n = info.foci.size();
            for (int i = 0; i < n; i++) {
                double a = 2 * Math.PI * i / Math.max(1, n) - Math.PI / 2;
                in.add(
                    new PositionedStack(
                        stacks(info.foci.get(i)),
                        51 + (int) Math.round(Math.cos(a) * 24),
                        24 + (int) Math.round(Math.sin(a) * 22)));
            }
            ItemStack o = !info.outputs.isEmpty() ? info.outputs.get(0)
                : info.fluidOutput != null ? GTUtility.getFluidDisplayStack(info.fluidOutput, true) : null;
            out = o == null ? null : new PositionedStack(o, 121, 24);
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

    static List<ItemStack> stacks(Object o) {
        List<ItemStack> l = new ArrayList<>();
        if (o instanceof ItemStack s) l.add(s);
        else if (o instanceof String ore) for (ItemStack s : OreDictionary.getOres(ore)) {
            ItemStack c = s.copy();
            if (c.getItemDamage() == OreDictionary.WILDCARD_VALUE) c.setItemDamage(0);
            l.add(c);
        }
        if (l.isEmpty()) l.add(new ItemStack(net.minecraft.init.Blocks.stone)); // an ingredient missing from the pack
        return l;
    }

    List<Cached> all() {
        List<Cached> l = new ArrayList<>();
        for (IRite r : ConfluenceRites.all()) if (r.info() != null) l.add(new Cached(r));
        return l;
    }

    @Override
    public String getRecipeName() {
        return StatCollector.translateToLocal("valiermagic.confluence.nei");
    }

    @Override
    public String getOverlayIdentifier() {
        return ID;
    }

    @Override
    public String getGuiTexture() {
        return SLOT_TEX;
    }

    @Override
    public int recipiesPerPage() {
        return 1;
    }

    @Override
    public void loadTransferRects() {
        transferRects.add(new RecipeTransferRect(new java.awt.Rectangle(90, 24, 24, 18), ID));
    }

    @Override
    public void loadCraftingRecipes(String outputId, Object... results) {
        if (ID.equals(outputId)) arecipes.addAll(all());
        else super.loadCraftingRecipes(outputId, results);
    }

    @Override
    public void loadCraftingRecipes(ItemStack result) {
        FluidStack fr = fluidOf(result);
        for (Cached c : all()) {
            if (c.out == null) continue;
            FluidStack fo = fluidOf(c.out.item);
            if (fr != null && fo != null && fr.getFluid() == fo.getFluid()
                || fr == null && fo == null && NEIServerUtils.areStacksSameTypeCrafting(c.out.item, result))
                arecipes.add(c);
        }
    }

    @Override
    public void loadUsageRecipes(ItemStack ingredient) {
        for (Cached c : all()) {
            for (PositionedStack ps : c.in) {
                boolean hit = false;
                for (ItemStack s : ps.items) if (NEIServerUtils.areStacksSameTypeCrafting(s, ingredient)) {
                    hit = true;
                    break;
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
        if (c.out != null) GuiDraw.drawTexturedModalRect(c.out.relx - 1, c.out.rely - 1, 7, 17, 18, 18);
    }

    @Override
    public void drawExtras(int recipe) {
        Cached c = (Cached) arecipes.get(recipe);
        IRite r = c.rite;
        String name = StatCollector.translateToLocal(TileConfluenceStone.riteNameKey(r.id()));
        GuiDraw.drawStringC(name, 83, 60, 0x404040, false);
        String kind = StatCollector.translateToLocal(
            "valiermagic.confluence.kind." + r.kind()
                .name()
                .toLowerCase());
        GuiDraw.drawStringC(
            StatCollector.translateToLocalFormatted(
                "valiermagic.confluence.nei.line",
                kind,
                ItemHeartstone.AGES[Math.max(0, Math.min(12, r.tier() - 1))].toUpperCase(),
                StatCollector.translateToLocal(
                    "valiermagic.confluence.ring." + Math.max(1, Math.min(RingShape.MAX_RING, r.minRing())))),
            83,
            72,
            0x404040,
            false);
        RiteInfo info = r.info();
        int y = 84;
        if (info.conditions != null) for (Object line : GuiDraw.fontRenderer
            .listFormattedStringToWidth(StatCollector.translateToLocal(info.conditions), 160)) {
                GuiDraw.drawStringC((String) line, 83, y, 0x606060, false);
                y += 10;
            }
        if (r.kind() == RiteKind.VIGIL) GuiDraw.drawStringC(
            StatCollector.translateToLocal("valiermagic.confluence.nei.vigil"),
            83,
            y + 2,
            0x606060,
            false);
    }

    /** "confluence.hearthward" -> "hearthward"; "sorcery.calling.cinder_warden" -> "sorcery.calling.cinder_warden". */
    static String shortId(IRite r) {
        return r.id()
            .startsWith("confluence.")
                ? r.id()
                    .substring("confluence.".length())
                : r.id();
    }

    static FluidStack fluidOf(ItemStack s) {
        if (s == null) return null;
        FluidStack f = GTUtility.getFluidFromDisplayStack(s);
        if (f == null) f = FluidContainerRegistry.getFluidForFilledItem(s);
        return f;
    }
}
