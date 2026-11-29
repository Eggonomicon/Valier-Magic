package com.valier.magic.embers.nei;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.confluence.ConfluenceTier;
import com.valier.magic.embers.confluence.TileAstralForge;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.zpm.InfusionRecipes;
import com.valier.magic.embers.zpm.TileInfusionMatrix;
import com.valier.magic.embers.zpm.ZpmConfig;
import com.valier.magic.embers.zpm.ZpmContent;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

import codechicken.nei.PositionedStack;
import codechicken.nei.api.API;

/**
 * The ZPM pages in NEI: the Ember Infusion Matrix's infusions (a page per rune and per material catalyst, shown on a
 * steel pickaxe head) and every Astral Forge recipe (the starlit parts with the Confluence ones). Registered by the
 * ZPM age.
 */
public final class ZpmNeiHandlers {

    private ZpmNeiHandlers() {}

    public static void register() {
        add(new Matrix(), new ItemStack(ZpmContent.infusionMatrix));
        if (ConfluenceTier.astralForge != null) add(new AstralForge(), new ItemStack(ConfluenceTier.astralForge));
    }

    private static void add(EmbersNeiHandler h, ItemStack machine) {
        API.registerRecipeHandler(h);
        API.registerUsageHandler(h);
        API.addRecipeCatalyst(machine, h);
    }

    /** A host, a catalyst and Aspect Ash to the host with the catalyst's trait. */
    public static final class Matrix extends EmbersNeiHandler {

        public Matrix() {}

        @Override
        String id() {
            return "valiermagic.ember_infusion_matrix";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.ember_infusion_matrix.name";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            ItemStack head = ToolParts.make(ToolParts.HEAD_PICKAXE, "Steel");
            if (head == null) return l;
            for (InfusionRecipes.Infusion inf : InfusionRecipes.all()) {
                if (inf.isRune()) {
                    for (SocketType t : SocketTypes.all()) {
                        if (t.kind != SocketKind.RUNE) continue;
                        ItemStack rune = new ItemStack(t.item, 1, 7);
                        add(l, inf, head, rune, rune);
                    }
                } else {
                    List<ItemStack> ores = OreDictionary.getOres(inf.catalyst);
                    if (ores.isEmpty()) continue;
                    List<ItemStack> cats = new ArrayList<>();
                    for (ItemStack o : ores) {
                        ItemStack c = o.copy();
                        c.stackSize = 1;
                        if (c.getItemDamage() == OreDictionary.WILDCARD_VALUE) c.setItemDamage(0);
                        cats.add(c);
                    }
                    add(l, inf, head, cats, cats.get(0));
                }
            }
            return l;
        }

        private void add(List<Cached> l, InfusionRecipes.Infusion inf, ItemStack head, Object cats, ItemStack sample) {
            String trait = inf.traitFor(sample);
            int level = inf.levelFor(sample);
            ItemStack out = TileInfusionMatrix.infused(head, trait, level);
            if (out == null) return;
            List<PositionedStack> in = new ArrayList<>();
            in.add(new PositionedStack(head.copy(), 51, 6));
            in.add(new PositionedStack(cats, 51, 42));
            int[][] at = { { 3, 6 }, { 21, 6 }, { 3, 24 }, { 21, 24 }, { 3, 42 } };
            int slot = 0;
            for (int a = 0; a < inf.ash.length; a++) {
                if (inf.ash[a] <= 0) continue;
                in.add(
                    new PositionedStack(new ItemStack(EvContent.aspectAsh, inf.ash[a], a), at[slot][0], at[slot][1]));
                slot++;
            }
            l.add(
                new Cached(
                    in,
                    new PositionedStack(out, 111, 24),
                    StatCollector.translateToLocalFormatted(
                        "valiermagic.embers.zpm.nei.matrix",
                        level,
                        (int) Math.round(InfusionRecipes.ember(level)),
                        ZpmConfig.matrixParallel)));
        }
    }

    /** Up to three inputs, ember and starlight to a celestial or starlit part. */
    public static final class AstralForge extends EmbersNeiHandler {

        public AstralForge() {}

        @Override
        String id() {
            return "valiermagic.astral_forge";
        }

        @Override
        String nameKey() {
            return "tile.valiermagic.astral_forge.name";
        }

        @Override
        List<Cached> all() {
            List<Cached> l = new ArrayList<>();
            for (TileAstralForge.Recipe r : TileAstralForge.RECIPES) {
                List<PositionedStack> in = new ArrayList<>();
                boolean ok = true;
                for (int i = 0; i < r.ores.length && i < 3; i++) {
                    List<ItemStack> opts = new ArrayList<>();
                    if (r.ores[i] instanceof Item it) opts.add(new ItemStack(it, r.counts[i]));
                    else for (ItemStack o : OreDictionary.getOres(String.valueOf(r.ores[i]))) {
                        ItemStack c = o.copy();
                        c.stackSize = r.counts[i];
                        if (c.getItemDamage() == OreDictionary.WILDCARD_VALUE) c.setItemDamage(0);
                        opts.add(c);
                    }
                    if (opts.isEmpty()) {
                        ok = false;
                        break;
                    }
                    in.add(new PositionedStack(opts, 21, 6 + 18 * i));
                }
                if (!ok) continue;
                l.add(
                    new Cached(
                        in,
                        new PositionedStack(r.output.copy(), 111, 24),
                        StatCollector.translateToLocalFormatted(
                            "valiermagic.embers.zpm.nei.astral",
                            (int) Math.round(r.ember),
                            (int) Math.round(r.starlight),
                            r.ticks / 20)));
            }
            return l;
        }
    }
}
