package com.valier.magic.embers.luv;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.forged.ForgedTier;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.hybrid.ItemSocketFrame;
import com.valier.magic.embers.recipe.EmbersRecipes;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipeBuilder;
import gregtech.api.util.GTRecipeConstants;
import gregtech.api.util.GTUtility;
import gregtech.api.util.recipe.Scanning;

/**
 * LuV recipes (postInit, once GregTech and BartWorks have their ore names). Everything needs LuV parts: LuV circuits,
 * HSS-G plates and Dawnforged steel ({@code plateDawnforgedSteel}, falling back to HSS-G while Valier Sorcery's
 * material isn't in the build). Where the roadmap says "assembly line" (socket tier VII, the Dawn Reactor, the LuV
 * augments) the recipe is GregTech's assembly line, researched in the scanner from the EV piece before it; the Ember
 * Charger and Cartridge, the augments raised to LuV and the forged heads are LuV assembler recipes.
 */
public final class LuvRecipes {

    private LuvRecipes() {}

    static final int LUV = (int) TierEU.RECIPE_LuV;
    /** Recipes added, for the self-tests. */
    static int assemblyLine, raised, heads;

    static String circuit() {
        return OrePrefixes.circuit.get(Materials.LuV)
            .toString();
    }

    static String dawnPlate() {
        return EmbersRecipes.ore("plateDawnforgedSteel", EmbersRecipes.ore("plateSunsteel", "plateHSSG"));
    }

    public static void register() {
        String luv = circuit(), hssg = "plateHSSG", dawn = dawnPlate();

        // socket tier VII: the tier-6 Socket Frame, for the Celestial Socketing Altar
        ItemStack frameBefore = new ItemStack(Content.socketFrame, 1, ItemSocketFrame.CRAFTED.contains(5) ? 5 : 4);
        assemblyLine(
            frameBefore,
            new ItemStack(Content.socketFrame, 1, 6),
            30,
            solder(2),
            luv,
            1,
            hssg,
            4,
            dawn,
            2,
            new ItemStack(Content.crystalEmber, 2));

        // the Dawn Reactor
        ItemStack cell = EvContent.crystalCell != null ? new ItemStack(EvContent.crystalCell)
            : new ItemStack(Content.copperCell);
        Item core = EvContent.wildfireCore != null ? EvContent.wildfireCore : Content.crystalEmber;
        assemblyLine(
            cell,
            new ItemStack(LuvContent.dawnReactor),
            60,
            solder(8),
            ItemList.Hull_LuV.get(1),
            luv,
            4,
            dawn,
            8,
            hssg,
            8,
            new ItemStack(Content.activator, 2),
            new ItemStack(core, 4),
            new ItemStack(Content.starfireHearth, 1));

        // the LuV augments
        assemblyLine(
            new ItemStack(Content.rocketBooster, 1, 4),
            new ItemStack(LuvContent.cinderJet, 1, 6),
            40,
            solder(4),
            luv,
            2,
            hssg,
            4,
            dawn,
            2,
            new ItemStack(Content.rocketBooster, 1, 4),
            new ItemStack(core, 2));
        ItemStack scales = EvContent.shiftingScales != null ? new ItemStack(EvContent.shiftingScales, 1, 4)
            : new ItemStack(Content.casterOrb, 1, 4);
        assemblyLine(
            scales,
            new ItemStack(LuvContent.inflictorGem, 1, 6),
            40,
            solder(4),
            luv,
            2,
            hssg,
            4,
            EmbersRecipes.ore("gemExquisiteRuby", "gemDiamond"),
            1,
            scales.copy());

        // every Embers augment raised from IV to LuV in the LuV assembler (the LuV ones start at LuV)
        for (SocketType t : SocketTypes.all()) {
            if (t.kind != SocketKind.AUGMENT || !(t.item instanceof ItemAugment a)
                || !"embers".equals(t.school())
                || a.firstTier > 5) continue;
            EmbersRecipes
                .assemblerAt(new ItemStack(a, 1, 6), 30, LUV, new ItemStack(a, 1, 5), hssg, 2, dawn, 1, luv, 1);
            raised++;
        }

        // the Ember Charger and the Ember Cartridge
        EmbersRecipes.assemblerAt(
            new ItemStack(LuvContent.emberCharger),
            30,
            LUV,
            ItemList.Hull_LuV.get(1),
            luv,
            2,
            hssg,
            4,
            dawn,
            2,
            new ItemStack(Content.emberSiphon));
        EmbersRecipes.assemblerAt(
            new ItemStack(LuvContent.emberCartridge),
            20,
            LUV,
            new ItemStack(Content.emberJar, 2),
            hssg,
            2,
            dawn,
            2,
            luv,
            1,
            new ItemStack(Blocks.glass, 2));

        // HSS-G rune stencils: Phasing (an ender pearl), Rebirth (a golden apple)
        Object[][] stencils = { { LuvContent.stencilPhasing, new ItemStack(Items.ender_pearl) },
            { LuvContent.stencilRebirth, new ItemStack(Items.golden_apple) } };
        for (Object[] st : stencils) EmbersRecipes.shaped(
            new ItemStack(Content.runeStencil, 1, (Integer) st[0]),
            "APA",
            "SKS",
            "APA",
            'A',
            hssg,
            'P',
            new ItemStack(Items.paper),
            'S',
            Content.shardEmber,
            'K',
            st[1]);

        forgedHeads();
        EmbersModule.LOG.info(
            "Embers LuV: {} assembly-line recipes, {} augments raised to LuV, {} forged heads",
            assemblyLine,
            raised,
            heads);
    }

    static FluidStack solder(int ingots) {
        return Materials.SolderingAlloy.getMolten(144L * ingots);
    }

    /**
     * Forged heads of the LuV material in the LuV assembler: the four v1 heads over their part stamps (not used up),
     * and the hammer (6 plates, 2 rods) and excavator heads (4 plates, 2 rods), told apart by a programmed circuit.
     */
    static void forgedHeads() {
        String metal = LuvContent.headMaterial();
        String plate = "plate" + metal, rod = "stick" + metal;
        if (OreDictionary.getOres(plate)
            .isEmpty() || !com.valier.magic.embers.forged.ForgedMaterials.known(metal)) {
            EmbersModule.LOG.warn("Embers LuV: no {} with tool stats, the LuV forged heads are left out", plate);
            return;
        }
        com.valier.magic.embers.forged.ForgedMaterials.addSample(metal);
        ToolParts.EXTRA_HEAD_SAMPLES.add(metal);
        int[] plates = { 3, 3, 1, 2 };
        for (int k = 0; k <= ToolParts.HEAD_SWORD; k++) {
            GTValues.RA.stdBuilder()
                .itemInputs(new Object[] { plate, plates[k] }, new ItemStack(ForgedTier.partStamp, 0, k))
                .itemOutputs(ToolParts.make(k, metal))
                .duration((5 + 3 * plates[k]) * 20)
                .eut(LUV)
                .addTo(RecipeMaps.assemblerRecipes);
            heads++;
        }
        GTValues.RA.stdBuilder()
            .itemInputs(new Object[] { plate, 6 }, new Object[] { rod, 2 }, GTUtility.getIntegratedCircuit(6))
            .itemOutputs(ToolParts.make(ToolParts.HEAD_HAMMER, metal))
            .duration(30 * 20)
            .eut(LUV)
            .addTo(RecipeMaps.assemblerRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(new Object[] { plate, 4 }, new Object[] { rod, 2 }, GTUtility.getIntegratedCircuit(7))
            .itemOutputs(ToolParts.make(ToolParts.HEAD_EXCAVATOR, metal))
            .duration(25 * 20)
            .eut(LUV)
            .addTo(RecipeMaps.assemblerRecipes);
        heads += 2;
    }

    /**
     * A GregTech assembly-line recipe at LuV, researched in the scanner from {@code research}. Ingredients: an
     * ItemStack, or an ore name followed by a count.
     */
    static void assemblyLine(ItemStack research, ItemStack out, int seconds, FluidStack fluid, Object... in) {
        List<Object> inputs = new ArrayList<>();
        for (int i = 0; i < in.length; i++) {
            if (in[i] instanceof String s) inputs.add(new Object[] { s, (Integer) in[++i] });
            else inputs.add(in[i]);
        }
        GTRecipeBuilder b = GTValues.RA.stdBuilder()
            .metadata(GTRecipeConstants.RESEARCH_ITEM, research)
            .metadata(GTRecipeConstants.SCANNING, new Scanning(60 * 20, TierEU.RECIPE_IV))
            .itemInputs(inputs.toArray())
            .itemOutputs(out)
            .duration(seconds * 20)
            .eut(LUV);
        if (fluid != null) b.fluidInputs(fluid);
        if (!b.addTo(GTRecipeConstants.AssemblyLine)
            .isEmpty()) assemblyLine++;
        else EmbersModule.LOG.warn("Embers LuV: the assembly-line recipe for {} was refused", out.getDisplayName());
    }
}
