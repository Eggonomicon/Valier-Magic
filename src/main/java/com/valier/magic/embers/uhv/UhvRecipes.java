package com.valier.magic.embers.uhv;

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
import com.valier.magic.embers.forged.ForgedTier;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.recipe.EmbersRecipes;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;

/**
 * UHV recipes (postInit, once GregTech and BartWorks have their ore names), all in a UHV assembler: everything needs
 * UHV parts (the UHV hull, which GregTech calls {@code Hull_MAX}; UHV circuits, {@code circuitInfinite}; cosmic
 * neutronium) and Cosmic Sunsteel where it fits ({@code plateCosmicSunsteel}, falling back to cosmic neutronium, then
 * neutronium, while the Werkstoff isn't in the pack).
 */
public final class UhvRecipes {

    private UhvRecipes() {}

    /** GregTech's practical UHV voltage (about 1.97 million EU/t). */
    static final int UHV = (int) GTValues.VP[UhvContent.TIER];
    /** Plates a head takes: pickaxe 3, axe 3, shovel 1, sword 2 (as the forged tools' assembler heads). */
    static final int[] HEAD_PLATES = { 3, 3, 1, 2 };
    /** Self-tests: recipes added. */
    static int added;
    /** The augments raised to UHV (their items). */
    static final Set<Item> RAISED = new LinkedHashSet<>();

    static String circuit() {
        return EmbersRecipes.ore(
            "circuitInfinite",
            OrePrefixes.circuit.get(Materials.UHV)
                .toString());
    }

    static String cosmicNeutronium() {
        return EmbersRecipes.ore("plateCosmicNeutronium", "plateNeutronium");
    }

    static String cosmicSunsteel() {
        return EmbersRecipes.ore("plateCosmicSunsteel", cosmicNeutronium());
    }

    private static void assembler(ItemStack out, int seconds, Object... in) {
        EmbersRecipes.assemblerAt(out, seconds, UHV, in);
        added++;
    }

    public static void register() {
        String uhv = circuit(), cn = cosmicNeutronium(), cs = cosmicSunsteel();
        ItemStack hull = ItemList.Hull_MAX.get(1);

        // socket tier X: the tier-9 Socket Frame
        assembler(new ItemStack(Content.socketFrame, 1, UhvContent.TIER), 30, cn, 2, cs, 1, uhv, 1);

        // every augment there is raised to UHV (8 to 9), the later ages' as well as the earlier
        for (SocketType t : SocketTypes.all()) {
            if (!(t.item instanceof ItemAugment a) || a.firstTier >= UhvContent.TIER || !RAISED.add(t.item)) continue;
            assembler(
                new ItemStack(t.item, 1, UhvContent.TIER),
                40,
                new ItemStack(t.item, 1, UhvContent.TIER - 1),
                cn,
                2,
                cs,
                1,
                uhv,
                1);
        }

        // cosmic rune stencils: Aeon (a clock), Hollow (an ender pearl), on cosmic neutronium
        Object[][] stencils = { { UhvContent.stencilAeon, new ItemStack(Items.clock) },
            { UhvContent.stencilHollow, new ItemStack(Items.ender_pearl) } };
        for (Object[] st : stencils) EmbersRecipes.shaped(
            new ItemStack(Content.runeStencil, 1, (Integer) st[0]),
            "APA",
            "SKS",
            "APA",
            'A',
            cn,
            'P',
            new ItemStack(Items.paper),
            'S',
            Content.shardEmber,
            'K',
            st[1]);

        // Ember Singularity: a Crystal Cell network compressed into one store
        assembler(
            new ItemStack(UhvContent.singularity),
            120,
            hull.copy(),
            new ItemStack(EvContent.crystalCell, UhvConfig.singularityCells),
            cs,
            8,
            cn,
            8,
            uhv,
            4);

        // Dawn Reactor Mk II: Wildfire Cores round a UHV hull
        assembler(
            new ItemStack(UhvContent.reactor),
            120,
            hull.copy(),
            new ItemStack(EvContent.wildfireCore, 8),
            new ItemStack(ConfluenceTier.celestialCore, 4),
            cs,
            8,
            cn,
            4,
            uhv,
            4);

        // the starlight core: Cosmic Sunsteel round Celestial Cores and a UHV circuit
        String core = UhvForged.coreMaterial();
        if (core != null)
            assembler(UhvForged.core(core, 0), 30, cs, 4, new ItemStack(ConfluenceTier.celestialCore, 2), uhv, 1);
        else EmbersModule.LOG.info("UHV: no material with tool stats for the starlight core; its recipe is left out");

        // Cosmic Sunsteel heads over the part stamps (kept), as the forged tools' assembler heads
        if (!OreDictionary.getOres("plateCosmicSunsteel")
            .isEmpty() && ForgedMaterials.known(UhvForged.COSMIC)) {
            for (int k = 0; k <= ToolParts.HEAD_SWORD; k++) assembler(
                ToolParts.make(k, UhvForged.COSMIC),
                5 + 3 * HEAD_PLATES[k],
                "plateCosmicSunsteel",
                HEAD_PLATES[k],
                new ItemStack(ForgedTier.partStamp, 0, k));
        } else EmbersModule.LOG.info("UHV: no Cosmic Sunsteel plates (or tool stats); its forged heads are left out");
        EmbersModule.LOG.info("UHV: {} assembler recipes, {} augments raised", added, RAISED.size());
    }
}
