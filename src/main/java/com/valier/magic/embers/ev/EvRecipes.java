package com.valier.magic.embers.ev;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.recipe.EmbersRecipes;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTModHandler;

/**
 * EV recipes (postInit, once GregTech and BartWorks have their ore names): everything needs EV parts (an EV hull, EV
 * circuits, titanium) and Sunsteel where it fits ({@code plateSunsteel}, falling back to Duskmetal, then titanium,
 * while Sunsteel isn't in the build).
 */
public final class EvRecipes {

    private EvRecipes() {}

    static final int EV = 1920;
    private static final long BITS = GTModHandler.RecipeBits.NOT_REMOVABLE | GTModHandler.RecipeBits.BUFFERED;

    public static void register() {
        String ev = OrePrefixes.circuit.get(Materials.EV)
            .toString();
        String ti = "plateTitanium";
        String sun = EmbersRecipes.ore("plateSunsteel", EmbersRecipes.ore("plateDuskmetal", ti));
        String sunRod = EmbersRecipes.ore("stickSunsteel", EmbersRecipes.ore("stickTitanium", "stickSteel"));
        String dawn = EmbersRecipes.ore("plateDawnstone", "plateGold");
        ItemStack hull = ItemList.Hull_EV.get(1);

        // Celestial Socket Frame (tier 4): socket tier V at the Socketing Table
        EmbersRecipes.assemblerAt(new ItemStack(Content.socketFrame, 1, 4), 10, EV, ti, 2, sun, 1, ev, 1);

        // the augments raised to EV, and the four EV augments
        Item[] up = { Content.superheater, Content.blastingCore, Content.casterOrb, Content.resonatingBell,
            Content.windingGears, Content.rocketBooster };
        for (Item a : up)
            EmbersRecipes.assemblerAt(new ItemStack(a, 1, 4), 20, EV, new ItemStack(a, 1, 3), ti, 2, sun, 1, ev, 1);
        EmbersRecipes.assemblerAt(
            new ItemStack(EvContent.eldritchInsignia, 1, 4),
            20,
            EV,
            ti,
            4,
            ev,
            1,
            new ItemStack(Items.ender_eye),
            new ItemStack(Content.crystalEmber));
        EmbersRecipes.assemblerAt(
            new ItemStack(EvContent.intelligentApparatus, 1, 4),
            20,
            EV,
            ti,
            2,
            "plateLapis",
            4,
            ev,
            2,
            new ItemStack(Content.ancientMotiveCore));
        EmbersRecipes.assemblerAt(
            new ItemStack(EvContent.focalLens, 1, 4),
            20,
            EV,
            ti,
            2,
            EmbersRecipes.ore("lensDiamond", "gemDiamond"),
            1,
            ev,
            1,
            new ItemStack(Content.casterOrb, 1, 3));
        EmbersRecipes.assemblerAt(
            new ItemStack(EvContent.shiftingScales, 1, 4),
            20,
            EV,
            ti,
            4,
            sun,
            2,
            ev,
            1,
            new ItemStack(EvContent.ashenCloth, 2));

        // titanium rune stencils: Flight Step (a feather), Stillness (obsidian)
        Object[][] stencils = { { EvContent.stencilFlightStep, new ItemStack(Items.feather) },
            { EvContent.stencilStillness, new ItemStack(Blocks.obsidian) } };
        for (Object[] st : stencils) EmbersRecipes.shaped(
            new ItemStack(Content.runeStencil, 1, (Integer) st[0]),
            "APA",
            "SKS",
            "APA",
            'A',
            ti,
            'P',
            new ItemStack(Items.paper),
            'S',
            Content.shardEmber,
            'K',
            st[1]);

        // alchemy: the Exchange Tablet, its pedestals, and Aspect Ash (two ash, a metal dust, an Ember Shard: 4)
        EmbersRecipes.shaped(
            new ItemStack(EvContent.exchangeTablet),
            "SCS",
            "THT",
            "BRB",
            'S',
            sun,
            'C',
            ev,
            'T',
            ti,
            'H',
            hull,
            'B',
            Content.caminiteBricks,
            'R',
            Content.receiver);
        EmbersRecipes.assemblerAt(
            new ItemStack(EvContent.exchangeTablet),
            30,
            EV,
            hull.copy(),
            sun,
            2,
            ti,
            2,
            ev,
            2,
            new ItemStack(Content.receiver));
        EmbersRecipes.shaped(
            new ItemStack(EvContent.alchemyPedestal, 2),
            " D ",
            "TBT",
            "BBB",
            'D',
            dawn,
            'T',
            ti,
            'B',
            Content.caminiteBricks);
        String[] metals = { "dustIron", "dustCopper", "dustLead", "dustSilver",
            EmbersRecipes.ore("dustDawnstone", "dustGold") };
        for (int a = 0; a < metals.length; a++) if (!GTModHandler.addShapelessCraftingRecipe(
            new ItemStack(EvContent.aspectAsh, 4, a),
            BITS,
            new Object[] { "dustAsh", "dustAsh", metals[a], new ItemStack(Content.shardEmber) }))
            EmbersModule.LOG.warn("Aspect Ash recipe {} was refused", ItemAspectAsh.ASPECTS[a]);

        // Crystal Cell and Ember Injector
        EmbersRecipes.shaped(
            new ItemStack(EvContent.crystalCell),
            "SCS",
            "XHX",
            "SCS",
            'S',
            sun,
            'C',
            ev,
            'X',
            Content.copperCell,
            'H',
            hull);
        EmbersRecipes.shaped(
            new ItemStack(EvContent.emberInjector),
            "TCT",
            "EWE",
            "BHB",
            'T',
            ti,
            'C',
            ev,
            'E',
            Content.emitter,
            'W',
            EvContent.wildfireCore,
            'B',
            Content.caminiteBricks,
            'H',
            hull);

        // accelerators
        EmbersRecipes.shaped(
            new ItemStack(EvContent.combustionChamber),
            "TWT",
            "FCF",
            "BBB",
            'T',
            ti,
            'W',
            EvContent.wildfireCore,
            'F',
            new ItemStack(Blocks.furnace),
            'C',
            ev,
            'B',
            Content.caminiteBricks);
        EmbersRecipes.shaped(
            new ItemStack(EvContent.catalyticPlug),
            " G ",
            "TWT",
            "DCD",
            'G',
            "blockGlass",
            'T',
            ti,
            'W',
            EvContent.wildfireCore,
            'D',
            dawn,
            'C',
            ev);

        // Ashen armour: Ashen Cloth (from the Exchange Tablet) on Sunsteel
        EmbersRecipes
            .shaped(new ItemStack(EvContent.ashenCloak), "C C", "CSC", "CSC", 'C', EvContent.ashenCloth, 'S', sun);
        EmbersRecipes
            .shaped(new ItemStack(EvContent.ashenLeggings), "SCS", "C C", "C C", 'C', EvContent.ashenCloth, 'S', sun);
        EmbersRecipes.shaped(new ItemStack(EvContent.ashenBoots), "C C", "S S", 'C', EvContent.ashenCloth, 'S', sun);

        // weapons
        EmbersRecipes.shaped(
            new ItemStack(EvContent.blazingRay),
            "SSE",
            "CW ",
            "R  ",
            'S',
            sun,
            'E',
            Content.crystalEmber,
            'C',
            ev,
            'W',
            EvContent.wildfireCore,
            'R',
            sunRod);
        EmbersRecipes.shaped(
            new ItemStack(EvContent.cinderStaff),
            "  W",
            " C ",
            "R  ",
            'W',
            EvContent.wildfireCore,
            'C',
            ev,
            'R',
            sunRod);
    }
}
