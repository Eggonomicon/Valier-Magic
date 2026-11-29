package com.valier.magic.embers.zpm;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.confluence.TileAstralForge;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.TraitEffects;
import com.valier.magic.embers.recipe.EmbersRecipes;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;

/**
 * ZPM recipes (postInit, once GregTech and BartWorks have their ore names): everything needs ZPM parts (a ZPM hull, ZPM
 * circuits, naquadah) and Nova alloy where it fits ({@code plateNovaAlloy}, falling back to naquadah alloy, then
 * naquadah, while Nova alloy isn't in the build). The starlit parts are forged in the Astral Forge; the Ember Infusion
 * Matrix's infusions are registered here too.
 */
public final class ZpmRecipes {

    private ZpmRecipes() {}

    /** ZPM recipe voltage (GregTech's: 122880 EU/t). */
    static final int ZPM = (int) GTValues.VP[7];
    /** Counts for the self-test. */
    static int augmentRaises, starlitRecipes, infusions;
    /** Whether the starlit parts take liquid starlight (Valier Sorcery's bucket is there). */
    static boolean liquidStarlight;

    static String zpmCircuit() {
        return OrePrefixes.circuit.get(Materials.ZPM)
            .toString();
    }

    /** Nova alloy's part of a prefix, else naquadah alloy's, else naquadah's. */
    static String nova(String prefix) {
        return EmbersRecipes
            .ore(prefix + ZpmContent.NOVA, EmbersRecipes.ore(prefix + "NaquadahAlloy", prefix + "Naquadah"));
    }

    public static void register() {
        String zpm = zpmCircuit();
        String naq = "plateNaquadah";
        String nova = nova("plate");
        ItemStack hull = ItemList.Hull_ZPM.get(1);

        // Socket Frame tier 7 (socket tier VIII at the Celestial Socketing Altar)
        EmbersRecipes.assemblerAt(new ItemStack(Content.socketFrame, 1, 7), 20, ZPM, naq, 4, nova, 2, zpm, 1);

        // every augment raised from LuV (6) to ZPM (7), whichever ages made them
        augmentRaises = 0;
        for (Object o : Item.itemRegistry) {
            if (!(o instanceof ItemAugment a) || a.firstTier > 6) continue;
            EmbersRecipes.assemblerAt(new ItemStack(a, 1, 7), 30, ZPM, new ItemStack(a, 1, 6), naq, 2, nova, 1, zpm, 1);
            augmentRaises++;
        }

        // naquadah rune stencils: Storm (a blaze rod), Stillwater (a fish)
        Object[][] stencils = { { ZpmContent.stencilStorm, new ItemStack(Items.blaze_rod) },
            { ZpmContent.stencilStillwater, new ItemStack(Items.fish) } };
        for (Object[] st : stencils) EmbersRecipes.shaped(
            new ItemStack(Content.runeStencil, 1, (Integer) st[0]),
            "APA",
            "SKS",
            "APA",
            'A',
            naq,
            'P',
            new ItemStack(Items.paper),
            'S',
            Content.shardEmber,
            'K',
            st[1]);

        starlitParts(zpm);

        // the Ember Infusion Matrix: a ZPM hull, starlit parts, an Exchange Tablet, Nova alloy
        EmbersRecipes.assemblerAt(
            new ItemStack(ZpmContent.infusionMatrix),
            60,
            ZPM,
            hull.copy(),
            new ItemStack(ZpmContent.starlitPart, 2, ItemStarlitPart.CAPACITOR),
            new ItemStack(ZpmContent.starlitPart, 1, ItemStarlitPart.LATTICE),
            new ItemStack(EvContent.exchangeTablet),
            new ItemStack(EvContent.wildfireCore),
            nova,
            4,
            zpm,
            2);

        // the ember core: plates of its material, a Starlit Resonator, a Wildfire Core, a ZPM circuit
        String coreMat = ZpmContent.coreMaterial();
        ItemStack core = coreMat == null ? null : ToolParts.make(ToolParts.CORE, coreMat);
        if (core != null) EmbersRecipes.assemblerAt(
            core,
            40,
            ZPM,
            EmbersRecipes.ore("plate" + coreMat, nova),
            4,
            new ItemStack(ZpmContent.starlitPart, 1, ItemStarlitPart.RESONATOR),
            new ItemStack(EvContent.wildfireCore),
            zpm,
            1);
        else EmbersModule.LOG.warn("ZPM: no ember core material with tool stats, the ember core has no recipe");

        infusions();
    }

    /**
     * Starlit parts in the Astral Forge: a ZPM circuit, Nova alloy and a bucket of liquid starlight (Valier Sorcery's)
     * make two; without the bucket in the build, twice the starlight instead. The bucket is used up with the starlight.
     */
    static void starlitParts(String zpm) {
        Item bucket = GameRegistry.findItem(EmbersModule.DOMAIN, "starlight_bucket");
        liquidStarlight = bucket != null;
        double light = ZpmConfig.starlitStarlight * (liquidStarlight ? 1 : 2);
        Object[][] parts = { { ItemStarlitPart.CAPACITOR, nova("plate"), 2 },
            { ItemStarlitPart.LATTICE, nova("stick"), 4 }, { ItemStarlitPart.RESONATOR, nova("ring"), 2 } };
        starlitRecipes = 0;
        for (Object[] p : parts) {
            ItemStack out = new ItemStack(ZpmContent.starlitPart, 2, (Integer) p[0]);
            String metal = (String) p[1];
            int n = (Integer) p[2];
            TileAstralForge.Recipe r = liquidStarlight
                ? new TileAstralForge.Recipe(
                    out,
                    ZpmConfig.starlitEmber,
                    light,
                    ZpmConfig.starlitTicks,
                    zpm,
                    1,
                    metal,
                    n,
                    bucket,
                    1)
                : new TileAstralForge.Recipe(
                    out,
                    ZpmConfig.starlitEmber,
                    light,
                    ZpmConfig.starlitTicks,
                    zpm,
                    1,
                    metal,
                    n);
            TileAstralForge.RECIPES.add(r);
            starlitRecipes++;
        }
    }

    /**
     * The Matrix's infusions. Ash per item: iron, copper, lead, silver, Dawnstone. Runes give their own trait at tier +
     * 1; the material plates give their material's trait two levels above what its own parts carry (capped).
     */
    static void infusions() {
        infusions = 0;
        InfusionRecipes.addRunes(0, 0, 2, 2, 0);
        infusions++;
        Object[][] mats = { { "plateDawnstone", TraitEffects.KINDLING, 3, new int[] { 0, 2, 0, 0, 2 } },
            { "plateStarmetal", TraitEffects.STARLIT, 4, new int[] { 2, 0, 0, 2, 0 } },
            { "plateSunsteel", TraitEffects.RADIANT, 7, new int[] { 0, 0, 0, 2, 4 } },
            { "plate" + ZpmContent.NOVA, ZpmContent.NOVA_TRAIT, 8, new int[] { 2, 0, 2, 2, 2 } } };
        for (Object[] m : mats) {
            String ore = (String) m[0];
            if (OreDictionary.getOres(ore)
                .isEmpty()) {
                EmbersModule.LOG.info("ZPM: no {} in this pack, its Matrix infusion is left out", ore);
                continue;
            }
            InfusionRecipes.add(ore, (String) m[1], (Integer) m[2], (int[]) m[3]);
            infusions++;
        }
    }
}
