package com.valier.magic.sorcery.confluence;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.valier.magic.confluence.CrossMod;
import com.valier.magic.material.MagicMaterial;
import com.valier.magic.material.MagicMaterials;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.ValierSorcery;
import com.valier.magic.sorcery.confluence.boss.ConfluenceBosses;
import com.valier.magic.sorcery.item.ItemComponent;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Recipes for Sorcery's 1.1 pieces, GT parts in every one: star inlays at a crafting table (glass, crystal or
 * Starmetal, GT plates); the Calling foci in a GT assembler at their age's voltage, with that age's Valier alloy plates
 * and circuits.
 */
public final class ConfluenceRecipes {

    private ConfluenceRecipes() {}

    static void crafting() {
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(SorceryConfluence.starInlay, 6, 0),
                "GCG",
                "PPP",
                'G',
                "paneGlass",
                'C',
                "crystalRock",
                'P',
                "plateSteel"));
        GameRegistry.addRecipe(
            new ShapedOreRecipe(
                new ItemStack(SorceryConfluence.starInlay, 6, 1),
                "GSG",
                "PPP",
                'G',
                "paneGlass",
                'S',
                "plateStarmetal",
                'P',
                "plateStainlessSteel"));
    }

    /** One Calling focus: GT age (LV = 1), output meta, and its inputs (ore names or stacks). */
    private static final class Focus {

        final int tier;
        final String name;
        final Object[] inputs;

        Focus(int tier, String name, Object... inputs) {
            this.tier = tier;
            this.name = name;
            this.inputs = inputs;
        }
    }

    static void machines() {
        if (!Loader.isModLoaded("gregtech")) return;
        ItemStack lens = ItemComponent.make(ItemComponent.STARMETAL_LENS, 1);
        ItemStack motive = new ItemStack(com.valier.magic.embers.Content.ancientMotiveCore);
        ItemStack ember = new ItemStack(com.valier.magic.embers.Content.crystalEmber);
        ItemStack emberFocus = new ItemStack(SorceryConfluence.focus, 1, ItemRiteFocus.meta("ember_focus"));
        ItemStack starFocus = new ItemStack(SorceryConfluence.focus, 1, ItemRiteFocus.meta("star_focus"));
        List<Focus> all = new ArrayList<>();
        all.add(
            new Focus(
                4,
                "celestial_focus",
                plate(MagicMaterial.SUNSTEEL, 4),
                circuits(4, 2),
                n(new ItemStack(SorceryItems.rockCrystal), 4),
                lens));
        all.add(new Focus(5, "ember_focus", plate(MagicMaterial.ASTRALITE, 4), circuits(5, 2), n(ember, 4)));
        all.add(
            new Focus(
                5,
                "star_focus",
                plate(MagicMaterial.ASTRALITE, 4),
                circuits(5, 2),
                first("gemConstellation", 1),
                n(lens, 2)));
        all.add(
            new Focus(
                6,
                "broken_automaton_core",
                plate(MagicMaterial.DAWNFORGED_STEEL, 4),
                circuits(6, 2),
                motive,
                first("gearGtHSSG", 2),
                tie(GAIA_SPIRIT, ConfluenceBosses.trophy("twin_lights"))));
        all.add(
            new Focus(
                7,
                "unbalanced_focus",
                emberFocus,
                starFocus,
                plate(MagicMaterial.NOVA_ALLOY, 2),
                circuits(7, 1)));
        all.add(
            new Focus(
                8,
                "starmetal_lens_focus",
                plate(MagicMaterial.EVENTIDE, 4),
                circuits(8, 2),
                n(lens, 4),
                tie(PRIMORDIAL_PEARL, ConfluenceBosses.trophy("dissonant"))));
        all.add(
            new Focus(
                9,
                "aurora_focus",
                plate(MagicMaterial.COSMIC_SUNSTEEL, 4),
                circuits(9, 2),
                first("gemConstellation", 4)));
        // the sky rites' centres: that age's alloy plates and circuits, a Starmetal lens, and something of the sky
        ItemStack aqua = ItemComponent.make(ItemComponent.AQUAMARINE, 1);
        ItemStack clock = new ItemStack(net.minecraft.init.Items.clock),
            feather = new ItemStack(net.minecraft.init.Items.feather);
        all.add(new Focus(3, "clearsky_focus", first("plateStainlessSteel", 2), circuits(3, 1), lens, n(aqua, 2)));
        all.add(
            new Focus(
                4,
                "weather_clear_focus",
                plate(MagicMaterial.SUNSTEEL, 2),
                circuits(4, 1),
                lens,
                first("dustGlowstone", 4)));
        all.add(new Focus(4, "weather_rain_focus", plate(MagicMaterial.SUNSTEEL, 2), circuits(4, 1), lens, n(aqua, 4)));
        all.add(
            new Focus(
                4,
                "weather_storm_focus",
                plate(MagicMaterial.SUNSTEEL, 2),
                circuits(4, 1),
                lens,
                n(aqua, 2),
                first("dustRedstone", 4)));
        all.add(new Focus(4, "skyward_focus", plate(MagicMaterial.SUNSTEEL, 4), circuits(4, 2), lens, n(feather, 8)));
        all.add(
            new Focus(
                5,
                "dawn_focus",
                plate(MagicMaterial.ASTRALITE, 2),
                circuits(5, 1),
                lens,
                clock,
                first("dustGlowstone", 4)));
        all.add(
            new Focus(
                5,
                "dusk_focus",
                plate(MagicMaterial.ASTRALITE, 2),
                circuits(5, 1),
                lens,
                clock,
                first("dustObsidian", 4)));
        all.add(
            new Focus(
                7,
                "vigil_focus",
                plate(MagicMaterial.NOVA_ALLOY, 4),
                circuits(7, 2),
                first("gemConstellation", 4),
                n(lens, 2)));
        all.add(
            new Focus(
                11,
                "timeless_focus",
                plate(MagicMaterial.TRANSCENDENT_SUNSTEEL, 4),
                circuits(11, 2),
                n(clock, 4),
                n(lens, 4)));
        for (Focus f : all) {
            List<ItemStack> in = new ArrayList<>();
            boolean ok = true;
            for (Object o : f.inputs) {
                if (o instanceof ItemStack s) in.add(s);
                else ok = false;
            }
            if (!ok) {
                ValierSorcery.LOG.warn("Calling focus {}: a part is missing from the pack; no recipe", f.name);
                continue;
            }
            gregtech.api.enums.GTValues.RA.stdBuilder()
                .itemInputs(in.toArray(new ItemStack[0]))
                .itemOutputs(new ItemStack(SorceryConfluence.focus, 1, ItemRiteFocus.meta(f.name)))
                .duration(30 * 20)
                .eut((int) Math.min(Integer.MAX_VALUE, gregtech.api.enums.GTValues.VP[f.tier]))
                .addTo(gregtech.api.recipe.RecipeMaps.assemblerRecipes);
        }
        // 1.5: the Celestial Regulator (UMV), more night for an Engine's world
        Object[] reg = { plate(MagicMaterial.SPACETIME_ASTRALITE, 4), circuits(12, 2), n(clock, 4), n(lens, 2) };
        List<ItemStack> regIn = new ArrayList<>();
        for (Object o : reg) if (o instanceof ItemStack s) regIn.add(s);
        if (regIn.size() == reg.length && com.valier.magic.sorcery.realm.EngineStar.regulator != null)
            gregtech.api.enums.GTValues.RA.stdBuilder()
                .itemInputs(regIn.toArray(new ItemStack[0]))
                .itemOutputs(new ItemStack(com.valier.magic.sorcery.realm.EngineStar.regulator))
                .duration(60 * 20)
                .eut((int) Math.min(Integer.MAX_VALUE, gregtech.api.enums.GTValues.VP[12]))
                .addTo(gregtech.api.recipe.RecipeMaps.assemblerRecipes);
        else ValierSorcery.LOG.warn("Celestial Regulator: a part is missing from the pack; no recipe");
    }

    /**
     * The deep ties (confluence.crossMod = deep): Botania's Gaia Spirit at LuV, Thaumcraft's Primordial Pearl at UV.
     */
    public static final String GAIA_SPIRIT = "Botania:manaResource:5",
        PRIMORDIAL_PEARL = "Thaumcraft:ItemEldritchObject:3";

    /**
     * The deep tie's item (Embers' {@link CrossMod}: the other magic mod's material), or on the light path (or when
     * that
     * mod left the pack) the Valier route: the previous age's boss trophy.
     */
    static Object tie(String id, ItemStack light) {
        Object o = CrossMod.tie(id);
        if (o instanceof ItemStack s) return n(s, 1);
        if (o instanceof String ore) return first(ore, 1);
        return light;
    }

    private static Object plate(MagicMaterial m, int n) {
        return first(MagicMaterials.ore(m, gregtech.api.enums.OrePrefixes.plate), n);
    }

    private static Object circuits(int tier, int n) {
        return first(com.valier.magic.codex.Unlock.CIRCUITS[tier], n);
    }

    private static ItemStack n(ItemStack s, int n) {
        ItemStack c = s.copy();
        c.stackSize = n;
        return c;
    }

    /** The first item under an ore name, n of it; a String (the missing name) if there is none. */
    private static Object first(String ore, int n) {
        List<ItemStack> l = OreDictionary.getOres(ore);
        if (l == null || l.isEmpty()) return ore;
        ItemStack s = l.get(0)
            .copy();
        s.stackSize = n;
        return s;
    }
}
