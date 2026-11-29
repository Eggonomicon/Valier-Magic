package com.valier.magic.embers.uxv;

import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.confluence.ConfluenceTier;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.recipe.EmbersRecipes;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTUtility;

/**
 * UXV recipes (postInit, once GregTech and BartWorks have their ore names), all in a UXV assembler: everything needs
 * UXV parts (the UXV hull, {@code Hull_UXV}; UXV circuits, {@code circuitCosmic}; GregTech's star matter,
 * {@code plateMagnetohydrodynamicallyConstrainedStarMatter}, and magmatter, {@code plateMagmatter}) and the age's
 * hybrid alloys where they fit ({@code plateStarmatterEventide}, {@code plateConfluentMagmatter}, falling back to star
 * matter and magmatter, then spacetime, infinity and neutronium, while the Werkstoffs aren't in the pack).
 */
public final class UxvRecipes {

    private UxvRecipes() {}

    /** GregTech's practical UXV voltage (about 503 million EU/t). */
    static final int UXV = (int) GTValues.VP[UxvContent.TIER];
    /** Self-tests: recipes added. */
    static int added;
    /** The augments raised to UXV (their items). */
    static final Set<Item> RAISED = new LinkedHashSet<>();

    static String circuit() {
        return EmbersRecipes.ore(
            "circuitCosmic",
            OrePrefixes.circuit.get(Materials.UXV)
                .toString());
    }

    static String starMatter() {
        return EmbersRecipes.ore(
            UxvContent.PLATE_STAR_MATTER,
            EmbersRecipes.ore("plateSpaceTime", EmbersRecipes.ore("plateInfinity", "plateNeutronium")));
    }

    static String magmatter() {
        return EmbersRecipes.ore(
            UxvContent.PLATE_MAGMATTER,
            EmbersRecipes.ore("plateSpaceTime", EmbersRecipes.ore("plateInfinity", "plateNeutronium")));
    }

    static String starmatterEventide() {
        return EmbersRecipes.ore("plate" + UxvForged.STARMATTER, starMatter());
    }

    static String confluent() {
        return EmbersRecipes.ore("plate" + UxvForged.CONFLUENT, magmatter());
    }

    private static void assembler(ItemStack out, int seconds, Object... in) {
        if (out == null) return;
        EmbersRecipes.assemblerAt(out, seconds, UXV, in);
        added++;
    }

    public static void register() {
        String uxv = circuit(), sm = starMatter(), mm = magmatter(), se = starmatterEventide(), cm = confluent();
        ItemStack hull = ItemList.Hull_UXV.get(1);

        // socket tier XIV: the tier-13 Socket Frame
        assembler(new ItemStack(Content.socketFrame, 1, UxvContent.TIER), 30, se, 2, cm, 1, uxv, 1);

        // every augment there is raised to UXV (12 to 13), the earlier ages' as well
        for (SocketType t : SocketTypes.all()) {
            if (!(t.item instanceof ItemAugment a) || a.firstTier >= UxvContent.TIER || !RAISED.add(t.item)) continue;
            assembler(
                new ItemStack(t.item, 1, UxvContent.TIER),
                40,
                new ItemStack(t.item, 1, UxvContent.TIER - 1),
                se,
                2,
                cm,
                1,
                uxv,
                1);
        }

        // rune stencils: Nova (a nether star), Hearth (a golden apple), Eternity (a bottle o' enchanting), on star
        // matter
        Object[][] stencils = { { UxvContent.stencilNova, new ItemStack(Items.nether_star) },
            { UxvContent.stencilHearth, new ItemStack(Items.golden_apple) },
            { UxvContent.stencilEternity, new ItemStack(Items.experience_bottle) } };
        for (Object[] st : stencils) EmbersRecipes.shaped(
            new ItemStack(Content.runeStencil, 1, (Integer) st[0]),
            "APA",
            "SKS",
            "APA",
            'A',
            sm,
            'P',
            new ItemStack(Items.paper),
            'S',
            Content.shardEmber,
            'K',
            st[1]);

        // the parts: the Eternal Spark (magmatter round Wildfire Cores), the Stellar Heart (star matter round
        // Celestial Cores)
        assembler(new ItemStack(UxvContent.eternalSpark), 60, new ItemStack(EvContent.wildfireCore, 4), cm, 2, uxv, 1);
        assembler(
            new ItemStack(UxvContent.stellarHeart),
            60,
            new ItemStack(ConfluenceTier.celestialCore, 4),
            se,
            2,
            uxv,
            1);

        // the Eternal Forge: Ember Singularities round a UXV hull, its one-time magmatter cost
        assembler(
            new ItemStack(UxvContent.forge),
            240,
            hull.copy(),
            new ItemStack(com.valier.magic.embers.uhv.UhvContent.singularity, UxvConfig.forgeSingularities),
            new ItemStack(UxvContent.eternalSpark, 4),
            cm,
            UxvConfig.forgePlates,
            mm,
            8,
            uxv,
            4);

        // the Stellar Hearth: two Starfire Reactors round a UXV hull
        assembler(
            new ItemStack(UxvContent.hearth),
            240,
            hull.copy(),
            new ItemStack(com.valier.magic.embers.uv.UvContent.starfireReactor, 2),
            new ItemStack(UxvContent.stellarHeart, 4),
            se,
            16,
            sm,
            8,
            uxv,
            4);

        // the Confluence Ascendant: each piece with its sockets open
        Item[] pieces = { UxvContent.helm, UxvContent.chest, UxvContent.legs, UxvContent.boots };
        int[] plates = { 5, 8, 7, 4 };
        // told apart by a programmed circuit (1 crown ... 4 treads), as their ingredients differ only in count
        for (int i = 0; i < 4; i++) assembler(
            ItemConfluenceArmor.fresh(pieces[i]),
            120,
            cm,
            plates[i],
            new ItemStack(UxvContent.eternalSpark),
            new ItemStack(UxvContent.stellarHeart),
            uxv,
            2,
            GTUtility.getIntegratedCircuit(i + 1));

        // the confluence core and the Last Hammer, of Confluent Magmatter (or the best metal with tool stats)
        String metal = UxvForged.metal();
        if (metal != null) {
            String plate = EmbersRecipes.ore("plate" + metal, cm), rod = "stick" + metal, ring = "ring" + metal;
            // the core and the hammer share ingredients: each has its own programmed circuit (14, 13)
            assembler(
                UxvForged.core(metal),
                60,
                plate,
                4,
                new ItemStack(UxvContent.eternalSpark),
                new ItemStack(UxvContent.stellarHeart),
                uxv,
                1,
                GTUtility.getIntegratedCircuit(14));
            ItemStack hammer = UxvForged.lastHammer(metal);
            if (hammer != null) {
                // plates for the head, rods for the handle and a ring for the binding (plates where they are missing)
                boolean rods = !OreDictionary.getOres(rod)
                    .isEmpty(),
                    rings = !OreDictionary.getOres(ring)
                        .isEmpty();
                java.util.List<Object> in = new java.util.ArrayList<>();
                in.add(plate);
                in.add(10 + (rods ? 0 : 3) + (rings ? 0 : 1));
                if (rods) {
                    in.add(rod);
                    in.add(3);
                }
                if (rings) {
                    in.add(ring);
                    in.add(1);
                }
                in.add(new ItemStack(UxvContent.eternalSpark, 2));
                in.add(new ItemStack(UxvContent.stellarHeart, 2));
                in.add(uxv);
                in.add(4);
                in.add(GTUtility.getIntegratedCircuit(13));
                assembler(hammer, 300, in.toArray());
            } else EmbersModule.LOG
                .info("UXV: no forged hammer in this build (LuV); the Last Hammer's recipe is left out");
        } else EmbersModule.LOG.info("UXV: no metal with tool stats for the confluence core; its recipes are left out");

        // hammer and excavator heads of the age's alloys, told apart by a programmed circuit (as LuV's)
        int heads = 0;
        for (String m : new String[] { UxvForged.STARMATTER, UxvForged.CONFLUENT }) {
            String plate = "plate" + m, rod = EmbersRecipes.ore("stick" + m, plate);
            if (OreDictionary.getOres(plate)
                .isEmpty() || !ForgedMaterials.known(m)) {
                EmbersModule.LOG
                    .info("UXV: no {} (or no tool stats); its hammer and excavator heads are left out", plate);
                continue;
            }
            ToolParts.EXTRA_HEAD_SAMPLES.add(m);
            GTValues.RA.stdBuilder()
                .itemInputs(new Object[] { plate, 6 }, new Object[] { rod, 2 }, GTUtility.getIntegratedCircuit(6))
                .itemOutputs(ToolParts.make(ToolParts.HEAD_HAMMER, m))
                .duration(30 * 20)
                .eut(UXV)
                .addTo(RecipeMaps.assemblerRecipes);
            GTValues.RA.stdBuilder()
                .itemInputs(new Object[] { plate, 4 }, new Object[] { rod, 2 }, GTUtility.getIntegratedCircuit(7))
                .itemOutputs(ToolParts.make(ToolParts.HEAD_EXCAVATOR, m))
                .duration(25 * 20)
                .eut(UXV)
                .addTo(RecipeMaps.assemblerRecipes);
            heads += 2;
        }
        EmbersModule.LOG
            .info("UXV: {} assembler recipes, {} augments raised, {} forged heads", added, RAISED.size(), heads);
    }
}
