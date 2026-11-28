package com.valier.magic.embers.test;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.bridge.TileEmberPrism;
import com.valier.magic.embers.bridge.TileStarfireHearth;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightApi;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.test.SelfTests;

import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;

/**
 * {@code embers.bridge}: ember to starlight and back, through the core's starlight API. An Ember Prism fed 3200 ember
 * makes 100 starlight; a Starfire Hearth beside it pulls that and makes 800 ember (a loop loses three quarters).
 * Neither
 * runs backwards, a lone Hearth sleeps, and both have recipes that need Dawnstone and Starmetal. Chunk 738, 600.
 */
final class EmbersBridgeTests {

    private EmbersBridgeTests() {}

    static void register() {
        SelfTests.register("embers.bridge", Bridge::new);
    }

    static final class Bridge extends EmbersStep {

        TileEmberPrism prism;
        TileStarfireHearth hearth, lone;

        Bridge() {
            super(738, 600);
        }

        @Override
        void setUp() {
            put(x0, 5, z0, Content.emberPrism, 0);
            put(x0 + 1, 5, z0, Content.starfireHearth, 0);
            put(x0 + 5, 5, z0 + 5, Content.starfireHearth, 0);
            prism = tile(x0, 5, z0, TileEmberPrism.class);
            hearth = tile(x0 + 1, 5, z0, TileStarfireHearth.class);
            lone = tile(x0 + 5, 5, z0 + 5, TileStarfireHearth.class);
            check(prism != null && hearth != null && lone != null, "bridge blocks have their tile entities");
            if (prism == null) {
                done();
                return;
            }
            double in = prism.addEmber(3200, false);
            check(in == 3200, "the Ember Prism takes ember (" + in + ")");

            boolean craft = false, craft2 = false;
            for (Object o : CraftingManager.getInstance()
                .getRecipeList()) {
                ItemStack out = ((IRecipe) o).getRecipeOutput();
                if (out == null) continue;
                if (out.getItem() == ItemStack_.of(Content.starfireHearth)) craft = true;
                if (out.getItem() == ItemStack_.of(Content.emberPrism)) craft2 = true;
            }
            boolean asm = false;
            for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes())
                if (r.mOutputs.length > 0 && r.mOutputs[0] != null
                    && r.mOutputs[0].getItem() == ItemStack_.of(Content.emberPrism)) asm = true;
            check(craft && craft2 && asm, "both have crafting recipes and the Prism an LV assembler one");
        }

        @Override
        void step(int t) {
            if (t != 100) return;
            check(
                prism.emberIn == 3200 && prism.starlightOut == 100,
                "the Prism made " + prism.starlightOut + " starlight from " + prism.emberIn + " ember (32 each)");
            check(
                Math.abs(hearth.starlightIn - 100) < 1e-6
                    && Math.abs(hearth.getEmber() - 100 * EmbersConfig.emberPerStarlight) < 1e-6,
                "the Hearth pulled " + hearth.starlightIn
                    + " starlight from it and made "
                    + hearth.getEmber()
                    + " ember");
            check(hearth.removeEmber(100, true) == 100, "an emitter can pull the Hearth's ember");
            IStarlightStorage fromHearth = StarlightApi.storage(w, x0, 5, z0, ForgeDirection.EAST);
            check(
                fromHearth != null && fromHearth.removeStarlight(1, true) == 0,
                "no starlight comes back out of the Hearth");
            IStarlightStorage intoPrism = StarlightApi.storage(w, x0 + 1, 5, z0, ForgeDirection.WEST);
            check(intoPrism != null && intoPrism.addStarlight(5, true) == 0, "and none goes into the Prism");
            check(!prism.givesEmberTo(0), "the Prism gives no ember to emitters");
            check(!MagicScheduler.INSTANCE.isScheduled(w, lone), "a Hearth with no starlight neighbour sleeps");
            check(!MagicScheduler.INSTANCE.isScheduled(w, prism), "an idle Prism sleeps");
            done();
        }
    }

    /** Item of a block. */
    static final class ItemStack_ {

        static net.minecraft.item.Item of(net.minecraft.block.Block b) {
            return net.minecraft.item.Item.getItemFromBlock(b);
        }
    }
}
