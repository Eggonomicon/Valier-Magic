package com.valier.magic.sorcery.recipe;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.ValierSorcery;
import com.valier.magic.sorcery.altar.AltarRecipe;
import com.valier.magic.sorcery.altar.AltarRecipes;
import com.valier.magic.sorcery.block.BlockMarble;
import com.valier.magic.sorcery.item.ItemComponent;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Valier Sorcery's recipes, tuned for GTNH: Sorcery opens at LV, so the Luminous Crafting Table needs steel plates and
 * an LV circuit. Marble is cut from GregTech's Marble. Ore processing is in GregTech's macerator.
 */
public final class SorceryRecipes {

    private SorceryRecipes() {}

    /** GregTech's Marble stone (gt.blockstones meta 0), or vanilla stone without GregTech (dev only). */
    public static ItemStack gtMarble() {
        Block b = Block.getBlockFromName("gregtech:gt.blockstones");
        return b != null && b != Blocks.air ? new ItemStack(b, 1, 0) : new ItemStack(Blocks.stone);
    }

    static ItemStack marble(String variant, int n) {
        return new ItemStack(SorceryBlocks.marble, n, SorceryBlocks.marble.meta(variant));
    }

    static ItemStack sooty(String variant, int n) {
        return new ItemStack(SorceryBlocks.sootyMarble, n, SorceryBlocks.sootyMarble.meta(variant));
    }

    public static void registerCrafting() {
        ItemStack gt = gtMarble();
        Object aqua = "gemAquamarine",
            crystal = new ItemStack(SorceryItems.rockCrystal, 1, OreDictionary.WILDCARD_VALUE);

        // Tools of the Discovery chapter.
        GameRegistry.addRecipe(new ShapelessOreRecipe(new ItemStack(SorceryItems.tome), Items.book, aqua));
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(SorceryItems.wand),
                " AE",
                " RA",
                "R  ",
                'A',
                aqua,
                'E',
                "enderpearl",
                'R',
                "stickSteel"));
        // The Luminous Crafting Table: the LV gate.
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(SorceryBlocks.luminousTable),
                "ACA",
                "PTP",
                "MLM",
                'A',
                aqua,
                'C',
                crystal,
                'P',
                "plateSteel",
                'T',
                Blocks.crafting_table,
                'M',
                "blockMarbleBricks",
                'L',
                "circuitBasic"));

        // Marble shapes from GregTech Marble.
        GameRegistry.addRecipe(new ShapedOreRecipe(marble("bricks", 4), "MM", "MM", 'M', gt));
        // The Looking Glass (MV): Starmetal rods and plates holding a glass lens and an aquamarine eyepiece.
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(SorceryItems.lookingGlass),
                " PG",
                " RP",
                "A  ",
                'G',
                ItemComponent.make(ItemComponent.GLASS_LENS, 1),
                'P',
                "plateStarmetal",
                'R',
                "stickStarmetal",
                'A',
                aqua));
        GameRegistry.addRecipe(new ShapedOreRecipe(marble("pillar", 2), "M", "M", 'M', gt));
        GameRegistry.addRecipe(new ShapedOreRecipe(marble("arch", 3), "MMM", 'M', gt));
        GameRegistry.addRecipe(new ShapedOreRecipe(marble("chiseled", 4), "BB", "BB", 'B', marble("bricks", 1)));
        GameRegistry.addRecipe(new ShapedOreRecipe(marble("engraved", 5), " M ", "MMM", " M ", 'M', gt));
        GameRegistry.addRecipe(
            new ShapedOreRecipe(marble("runed", 3), "BCB", 'B', marble("bricks", 1), 'C', marble("chiseled", 1)));
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(SorceryBlocks.marbleStairs, 4),
                "B  ",
                "BB ",
                "BBB",
                'B',
                marble("bricks", 1)));
        GameRegistry.addRecipe(
            new ShapedOreRecipe(new ItemStack(SorceryBlocks.marbleSlab, 6), "BBB", 'B', marble("bricks", 1)));
        // Sooty marble: marble with coal worked in, then the same shapes.
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                sooty("raw", 8),
                "MMM",
                "MCM",
                "MMM",
                'M',
                gt,
                'C',
                new ItemStack(Items.coal, 1, OreDictionary.WILDCARD_VALUE)));
        String[][] shapes = { { "bricks", "4" }, { "pillar", "2" }, { "arch", "3" }, { "engraved", "5" } };
        ItemStack raw = sooty("raw", 1);
        for (String[] s : shapes) {
            int n = Integer.parseInt(s[1]);
            if ("bricks".equals(s[0]))
                GameRegistry.addRecipe(new ShapedOreRecipe(sooty("bricks", n), "MM", "MM", 'M', raw));
            else if ("pillar".equals(s[0]))
                GameRegistry.addRecipe(new ShapedOreRecipe(sooty("pillar", n), "M", "M", 'M', raw));
            else if ("arch".equals(s[0]))
                GameRegistry.addRecipe(new ShapedOreRecipe(sooty("arch", n), "MMM", 'M', raw));
            else GameRegistry.addRecipe(new ShapedOreRecipe(sooty("engraved", n), " M ", "MMM", " M ", 'M', raw));
        }
        GameRegistry.addRecipe(new ShapedOreRecipe(sooty("chiseled", 4), "BB", "BB", 'B', sooty("bricks", 1)));
        GameRegistry.addRecipe(
            new ShapedOreRecipe(sooty("runed", 3), "BCB", 'B', sooty("bricks", 1), 'C', sooty("chiseled", 1)));

        // The Luminous Crafting Table's own recipes (exact grids; cells left to right, top to bottom).
        AltarRecipes.add(
            new AltarRecipe(
                "glass_lens",
                ItemComponent.make(ItemComponent.GLASS_LENS, 1),
                400,
                200,
                null,
                "paneGlassColorless",
                null,
                "paneGlassColorless",
                aqua,
                "paneGlassColorless",
                null,
                "paneGlassColorless",
                null));
        AltarRecipes.add(
            new AltarRecipe(
                "parchment",
                ItemComponent.make(ItemComponent.PARCHMENT, 4),
                200,
                100,
                null,
                new ItemStack(Items.paper),
                null,
                new ItemStack(Items.paper),
                aqua,
                new ItemStack(Items.paper),
                null,
                new ItemStack(Items.paper),
                null));
        AltarRecipes.add(
            new AltarRecipe(
                "runed_marble",
                marble("runed", 4),
                150,
                80,
                null,
                marble("bricks", 1),
                null,
                marble("bricks", 1),
                aqua,
                marble("bricks", 1),
                null,
                marble("bricks", 1),
                null));
        // The Dawnstone-framed lens (LV): a glass lens in a Dawnstone ring; set on a gatherer for x1.25 starlight.
        AltarRecipes.add(
            new AltarRecipe(
                "dawnstone_lens",
                new ItemStack(SorceryBlocks.lens, 1, 0),
                300,
                160,
                null,
                "plateDawnstone",
                null,
                "plateDawnstone",
                ItemComponent.make(ItemComponent.GLASS_LENS, 1),
                "plateDawnstone",
                null,
                "plateDawnstone",
                null));
        // The Lightwell (MV): marble and a glass lens around aquamarine, aluminium and a good circuit.
        AltarRecipes.add(
            new AltarRecipe(
                "lightwell",
                new ItemStack(SorceryBlocks.lightwell),
                600,
                300,
                marble("pillar", 1),
                ItemComponent.make(ItemComponent.GLASS_LENS, 1),
                marble("pillar", 1),
                "plateAluminium",
                aqua,
                "plateAluminium",
                marble("bricks", 1),
                "circuitGood",
                marble("bricks", 1)));
        // The Starlight Crafting Altar (MV): the table set in Duskmetal and aluminium, with a bucket of liquid
        // starlight.
        AltarRecipes.add(
            new AltarRecipe(
                "starlight_altar",
                new ItemStack(SorceryBlocks.starlightAltar),
                800,
                400,
                "plateDuskmetal",
                "circuitGood",
                "plateDuskmetal",
                marble("pillar", 1),
                new ItemStack(SorceryBlocks.luminousTable),
                marble("pillar", 1),
                "plateAluminium",
                new ItemStack(com.valier.magic.sorcery.fluid.SorceryFluids.bucket),
                "plateAluminium"));
        // The Ember-charged lens (MV, altar only): a Dawnstone lens with Valier Embers' Ember Crystals and Duskmetal.
        net.minecraft.item.Item emberCrystal = GameRegistry.findItem("valiermagic", "crystal_ember");
        if (emberCrystal != null) {
            AltarRecipes.add(
                new AltarRecipe(
                    "ember_lens",
                    new ItemStack(SorceryBlocks.lens, 1, 1),
                    1200,
                    400,
                    "plateDuskmetal",
                    new ItemStack(emberCrystal),
                    "plateDuskmetal",
                    "circuitGood",
                    new ItemStack(SorceryBlocks.lens, 1, 0),
                    "circuitGood",
                    "plateDuskmetal",
                    new ItemStack(emberCrystal),
                    "plateDuskmetal").tier(2));
        } else {
            ValierSorcery.LOG
                .warn("No Ember Crystal (valiermagic:crystal_ember): the Ember-charged lens has no recipe");
        }
        // The Resonant crystal step (HV, altar only): a tier-2 Starlit Crystal raised to tier 3 under a Starmetal lens,
        // keeping its size, purity and cut (GregTech machines would lose them).
        AltarRecipes.add(
            new AltarRecipe(
                "resonant_crystal",
                com.valier.magic.sorcery.socket.SorcerySockets.crystal(3),
                2000,
                600,
                "plateStainlessSteel",
                ItemComponent.make(ItemComponent.STARMETAL_LENS, 1),
                "plateStainlessSteel",
                "circuitAdvanced",
                com.valier.magic.sorcery.socket.SorcerySockets.crystal(2),
                "circuitAdvanced",
                "plateStainlessSteel",
                "plateDuskmetal",
                "plateStainlessSteel").tier(2)
                    .keepCrystal());
        // The Ritual Pedestal (HV, altar only): marble pillars round a Starmetal lens, Duskmetal and advanced circuits.
        AltarRecipes.add(
            new AltarRecipe(
                "ritual_pedestal",
                new ItemStack(SorceryBlocks.ritualPedestal),
                3000,
                600,
                marble("pillar", 1),
                ItemComponent.make(ItemComponent.STARMETAL_LENS, 1),
                marble("pillar", 1),
                "plateDuskmetal",
                "circuitAdvanced",
                "plateDuskmetal",
                marble("runed", 1),
                "plateStainlessSteel",
                marble("runed", 1)).tier(2));
        // The Starlit Crystal (LV socket gem): a rock crystal set in Dawnstone, Valier Embers' metal.
        AltarRecipes.add(
            new AltarRecipe(
                "starlit_crystal",
                com.valier.magic.sorcery.socket.SorcerySockets.crystal(1),
                500,
                240,
                null,
                "circuitBasic",
                null,
                "plateDawnstone",
                crystal,
                "plateDawnstone",
                null,
                ItemComponent.make(ItemComponent.GLASS_LENS, 1),
                null).keepCrystal());
        ValierSorcery.LOG.info(
            "Valier Sorcery: {} Luminous Crafting Table recipes",
            AltarRecipes.all()
                .size());
    }

    /** GregTech machine recipes: ores in the macerator. */
    public static void registerMachines() {
        if (!Loader.isModLoaded("gregtech")) return;
        try {
            Gt.register();
        } catch (Throwable t) {
            ValierSorcery.LOG.error("Valier Sorcery: couldn't add GregTech recipes", t);
        }
    }

    /** Only touched with GregTech loaded. */
    private static final class Gt {

        /** The first ore dictionary item for {@code name}, {@code n} of it; null if there is none. */
        static ItemStack first(String name, int n) {
            java.util.List<ItemStack> l = net.minecraftforge.oredict.OreDictionary.getOres(name);
            if (l.isEmpty()) return null;
            ItemStack s = l.get(0)
                .copy();
            if (s.getItemDamage() == net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE) s.setItemDamage(0);
            s.stackSize = n;
            return s;
        }

        static void register() {
            // Starmetal: iron dust bathed in liquid starlight (MV chemical bath); the EBF makes the ingots.
            ItemStack starmetal = com.valier.magic.material.MagicMaterials
                .get(com.valier.magic.material.MagicMaterial.STARMETAL, gregtech.api.enums.OrePrefixes.dust, 1);
            if (starmetal != null) {
                gregtech.api.enums.GTValues.RA.stdBuilder()
                    .itemInputs(
                        gregtech.api.util.GTOreDictUnificator
                            .get(gregtech.api.enums.OrePrefixes.dust, gregtech.api.enums.Materials.Iron, 1))
                    .fluidInputs(com.valier.magic.sorcery.fluid.SorceryFluids.stack(250))
                    .itemOutputs(starmetal)
                    .duration(15 * 20)
                    .eut(120)
                    .addTo(gregtech.api.recipe.RecipeMaps.chemicalBathRecipes);
            }
            // Starlight Generator Mk II (MV): Mk I with an MV hull, good circuits and Starmetal plates.
            ItemStack plateStarmetal = com.valier.magic.material.MagicMaterials
                .get(com.valier.magic.material.MagicMaterial.STARMETAL, gregtech.api.enums.OrePrefixes.plate, 4);
            ItemStack good = net.minecraftforge.oredict.OreDictionary.getOres("circuitGood")
                .isEmpty() ? null
                    : net.minecraftforge.oredict.OreDictionary.getOres("circuitGood")
                        .get(0)
                        .copy();
            if (plateStarmetal != null && good != null) {
                good.stackSize = 2;
                gregtech.api.enums.GTValues.RA.stdBuilder()
                    .itemInputs(
                        new ItemStack(SorceryBlocks.starlightGenerator, 1, 0),
                        gregtech.api.enums.ItemList.Hull_MV.get(1),
                        good,
                        plateStarmetal)
                    .itemOutputs(new ItemStack(SorceryBlocks.starlightGenerator, 1, 1))
                    .duration(20 * 20)
                    .eut(120)
                    .addTo(gregtech.api.recipe.RecipeMaps.assemblerRecipes);
            }
            // Starlight Generator Mk III (HV): Mk II with an HV hull, advanced circuits, Duskmetal plates and a
            // Starmetal
            // lens.
            ItemStack plateDusk = com.valier.magic.material.MagicMaterials
                .get(com.valier.magic.material.MagicMaterial.DUSKMETAL, gregtech.api.enums.OrePrefixes.plate, 4);
            ItemStack advanced = first("circuitAdvanced", 2);
            if (plateDusk != null && advanced != null) gregtech.api.enums.GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(SorceryBlocks.starlightGenerator, 1, 1),
                    gregtech.api.enums.ItemList.Hull_HV.get(1),
                    advanced,
                    plateDusk,
                    ItemComponent.make(ItemComponent.STARMETAL_LENS, 1))
                .itemOutputs(new ItemStack(SorceryBlocks.starlightGenerator, 1, 2))
                .duration(30 * 20)
                .eut(480)
                .addTo(gregtech.api.recipe.RecipeMaps.assemblerRecipes);
            // The Attunement Altar (HV): a Starlight Crafting Altar with an HV hull, advanced circuits, Duskmetal
            // plates
            // and Valier Embers' Ember Receptor (ember heats the altar so an attunement holds).
            net.minecraft.item.Item receptor = cpw.mods.fml.common.registry.GameRegistry
                .findItem("valiermagic", "ember_receiver");
            ItemStack dusk8 = com.valier.magic.material.MagicMaterials
                .get(com.valier.magic.material.MagicMaterial.DUSKMETAL, gregtech.api.enums.OrePrefixes.plate, 8);
            ItemStack advanced4 = first("circuitAdvanced", 4);
            if (receptor != null && dusk8 != null && advanced4 != null) gregtech.api.enums.GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(SorceryBlocks.starlightAltar),
                    gregtech.api.enums.ItemList.Hull_HV.get(1),
                    advanced4,
                    dusk8,
                    new ItemStack(receptor),
                    ItemComponent.make(ItemComponent.STARMETAL_LENS, 1))
                .itemOutputs(new ItemStack(SorceryBlocks.attunementAltar))
                .duration(40 * 20)
                .eut(480)
                .addTo(gregtech.api.recipe.RecipeMaps.assemblerRecipes);
            else ValierSorcery.LOG
                .warn("No Ember Receptor, Duskmetal plate or advanced circuit: the Attunement Altar has no recipe");
            // The Starmetal Lens (HV): a glass lens and Starmetal plates in the laser engraver, under a diamond lens
            // (not used up).
            ItemStack plateStar2 = com.valier.magic.material.MagicMaterials
                .get(com.valier.magic.material.MagicMaterial.STARMETAL, gregtech.api.enums.OrePrefixes.plate, 2);
            ItemStack diamondLens = gregtech.api.util.GTOreDictUnificator
                .get(gregtech.api.enums.OrePrefixes.lens, gregtech.api.enums.Materials.Diamond, 1);
            if (plateStar2 != null && diamondLens != null) gregtech.api.enums.GTValues.RA.stdBuilder()
                .itemInputs(
                    ItemComponent.make(ItemComponent.GLASS_LENS, 1),
                    plateStar2,
                    gregtech.api.util.GTUtility.copyAmount(0, diamondLens))
                .itemOutputs(ItemComponent.make(ItemComponent.STARMETAL_LENS, 1))
                .duration(20 * 20)
                .eut(480)
                .addTo(gregtech.api.recipe.RecipeMaps.laserEngraverRecipes);
            // The Starlight Generator Mk I: an LV hull with a glass lens to the sky, Dawnstone (Valier Embers' metal)
            // around a rock crystal, basic circuits. LV, like the rest of Sorcery's start.
            net.minecraft.item.crafting.CraftingManager.getInstance()
                .getRecipeList()
                .add(
                    new ShapedOreRecipe(
                        new ItemStack(SorceryBlocks.starlightGenerator),
                        " G ",
                        "CHC",
                        "DRD",
                        'G',
                        ItemComponent.make(ItemComponent.GLASS_LENS, 1),
                        'C',
                        "circuitBasic",
                        'H',
                        gregtech.api.enums.ItemList.Hull_LV.get(1),
                        'D',
                        "plateDawnstone",
                        'R',
                        new ItemStack(SorceryItems.rockCrystal, 1, OreDictionary.WILDCARD_VALUE)));
            gregtech.api.enums.GTValues.RA.stdBuilder()
                .itemInputs(new ItemStack(SorceryBlocks.rockCrystalOre))
                .itemOutputs(new ItemStack(SorceryItems.rockCrystal), new ItemStack(SorceryItems.rockCrystal))
                .outputChances(10000, 2500)
                .duration(400)
                .eut(2)
                .addTo(gregtech.api.recipe.RecipeMaps.maceratorRecipes);
            gregtech.api.enums.GTValues.RA.stdBuilder()
                .itemInputs(new ItemStack(SorceryBlocks.aquamarineOre))
                .itemOutputs(ItemComponent.make(ItemComponent.AQUAMARINE, 2), new ItemStack(Blocks.sand))
                .outputChances(10000, 5000)
                .duration(200)
                .eut(2)
                .addTo(gregtech.api.recipe.RecipeMaps.maceratorRecipes);
        }
    }

    /** The marble block's variant names, for the self-test. */
    public static String[] marbleShapes() {
        return BlockMarble.MARBLE.clone();
    }
}
