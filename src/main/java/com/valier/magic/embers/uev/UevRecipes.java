package com.valier.magic.embers.uev;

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
import com.valier.magic.embers.uhv.UhvContent;
import com.valier.magic.embers.uv.UvContent;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTUtility;

/**
 * UEV recipes (postInit, once GregTech and BartWorks have their ore names), all in a UEV assembler: everything needs
 * UEV parts (the UEV hull {@code Hull_UEV}; UEV circuits, {@code circuitBio}; infinity plates) and Starforged Infinity
 * where it fits ({@code plateStarforgedInfinity}, falling back to infinity, then cosmic neutronium, then neutronium,
 * while Valier Sorcery's Werkstoff isn't in the pack).
 */
public final class UevRecipes {

    private UevRecipes() {}

    /** GregTech's practical UEV voltage (about 7.9 million EU/t). */
    static final int UEV = (int) GTValues.VP[UevContent.TIER];
    /** Plates a head takes: pickaxe 3, axe 3, shovel 1, sword 2 (as the forged tools' assembler heads). */
    static final int[] HEAD_PLATES = { 3, 3, 1, 2 };
    /** Self-tests: recipes added. */
    static int added;
    /** The augments raised to UEV (their items). */
    static final Set<Item> RAISED = new LinkedHashSet<>();

    static String circuit() {
        return EmbersRecipes.ore(
            "circuitBio",
            OrePrefixes.circuit.get(Materials.UEV)
                .toString());
    }

    /** {@code <prefix>Infinity}, falling back to cosmic neutronium, then neutronium. */
    static String infinity(String prefix) {
        return EmbersRecipes
            .ore(prefix + "Infinity", EmbersRecipes.ore(prefix + "CosmicNeutronium", prefix + "Neutronium"));
    }

    /** {@code <prefix>StarforgedInfinity}, falling back to {@link #infinity}. */
    static String starforged(String prefix) {
        return EmbersRecipes.ore(prefix + UevForged.STARFORGED, infinity(prefix));
    }

    static String catalystDust() {
        return EmbersRecipes.ore("dustInfinityCatalyst", infinity("dust"));
    }

    private static void assembler(ItemStack out, int seconds, Object... in) {
        EmbersRecipes.assemblerAt(out, seconds, UEV, in);
        added++;
    }

    public static void register() {
        String uev = circuit(), inf = infinity("plate"), sf = starforged("plate");
        ItemStack hull = ItemList.Hull_UEV.get(1);

        // socket tier XI: the tier-10 Socket Frame
        assembler(new ItemStack(Content.socketFrame, 1, UevContent.TIER), 30, inf, 2, sf, 1, uev, 1);

        // every augment there is raised to UEV (9 to 10), the earlier ages' as well
        for (SocketType t : SocketTypes.all()) {
            if (!(t.item instanceof ItemAugment a) || a.firstTier >= UevContent.TIER || !RAISED.add(t.item)) continue;
            assembler(
                new ItemStack(t.item, 1, UevContent.TIER),
                40,
                new ItemStack(t.item, 1, UevContent.TIER - 1),
                inf,
                2,
                sf,
                1,
                uev,
                1);
        }

        // the UEV augments: Flame Shield (a Wildfire Core in a shield), Explosion Charm (TNT behind infinity)
        assembler(
            new ItemStack(UevContent.flameShield, 1, UevContent.TIER),
            40,
            new ItemStack(EvContent.wildfireCore, 2),
            new ItemStack(Content.emberJar),
            sf,
            4,
            uev,
            1);
        assembler(
            new ItemStack(UevContent.explosionCharm, 1, UevContent.TIER),
            40,
            new ItemStack(net.minecraft.init.Blocks.tnt, 4),
            new ItemStack(Content.blastingCore, 1, UevContent.TIER - 1),
            sf,
            2,
            uev,
            1);

        // infinity rune stencils: Genesis (a sapling), Ending (a wither skull), on infinity
        Object[][] stencils = { { UevContent.stencilGenesis, new ItemStack(net.minecraft.init.Blocks.sapling) },
            { UevContent.stencilEnding, new ItemStack(Items.skull, 1, 1) } };
        for (Object[] st : stencils) EmbersRecipes.shaped(
            new ItemStack(Content.runeStencil, 1, (Integer) st[0]),
            "APA",
            "SKS",
            "APA",
            'A',
            inf,
            'P',
            new ItemStack(Items.paper),
            'S',
            Content.shardEmber,
            'K',
            st[1]);

        // the Reawakened Motive Core: an Ancient Motive Core woken in Starforged Infinity round a UEV circuit
        assembler(
            new ItemStack(UevContent.reawakenedCore),
            60,
            new ItemStack(Content.ancientMotiveCore, 4),
            new ItemStack(ConfluenceTier.celestialCore, 2),
            sf,
            4,
            uev,
            2);

        // the Heart of the Forge: the core in a UEV hull, round a Dawn Reactor Mk II
        assembler(
            new ItemStack(UevContent.heart),
            160,
            hull.copy(),
            new ItemStack(UevContent.reawakenedCore),
            new ItemStack(UhvContent.reactor),
            sf,
            8,
            inf,
            8,
            uev,
            4);

        // its cradle: Starforged Frames (a GT frame box plated over)
        assembler(
            new ItemStack(UevContent.frame),
            10,
            starforged("frameGt"),
            1,
            sf,
            4,
            new ItemStack(Content.crystalEmber));

        // its running cost: the Heartfire Catalyst (Infinity Catalyst and Wildfire Cores)
        assembler(
            new ItemStack(UevContent.catalyst),
            20,
            catalystDust(),
            1,
            new ItemStack(EvContent.wildfireCore, 2),
            new ItemStack(Content.crystalEmber, 4));

        // the Starforged Jar: a Grand Cartridge sealed in Starforged Infinity
        assembler(new ItemStack(UevContent.jar), 30, new ItemStack(UvContent.grandCartridge), sf, 4, uev, 1);

        // the Confluence Crown: the core crowned in Starforged Infinity
        assembler(
            new ItemStack(UevContent.crown),
            120,
            new ItemStack(UevContent.reawakenedCore),
            new ItemStack(ConfluenceTier.celestialCore, 4),
            sf,
            5,
            inf,
            4,
            uev,
            2);

        forged();
        EmbersModule.LOG.info("UEV: {} assembler recipes, {} augments raised", added, RAISED.size());
    }

    /** Starforged Infinity heads over the part stamps and the hammer and excavator heads; the Grandhammer's head. */
    static void forged() {
        String sf = starforged("plate"), rod = starforged("stick"), uev = circuit();
        if (!OreDictionary.getOres("plate" + UevForged.STARFORGED)
            .isEmpty() && ForgedMaterials.known(UevForged.STARFORGED)) {
            String m = UevForged.STARFORGED;
            for (int k = 0; k <= ToolParts.HEAD_SWORD; k++) assembler(
                ToolParts.make(k, m),
                5 + 3 * HEAD_PLATES[k],
                "plate" + m,
                HEAD_PLATES[k],
                new ItemStack(ForgedTier.partStamp, 0, k));
            assembler(ToolParts.make(ToolParts.HEAD_HAMMER, m), 30, sf, 6, rod, 2, GTUtility.getIntegratedCircuit(6));
            assembler(
                ToolParts.make(ToolParts.HEAD_EXCAVATOR, m),
                25,
                sf,
                4,
                rod,
                2,
                GTUtility.getIntegratedCircuit(7));
        } else EmbersModule.LOG
            .info("UEV: no Starforged Infinity plates (or tool stats); its plain forged heads are left out");
        // the Grandhammer of the Confluence's head: the reach trait forged in with a Reawakened Motive Core
        ItemStack head = UevForged.grandHead(UevForged.grandMaterial());
        if (head != null) assembler(head, 60, sf, 8, rod, 2, new ItemStack(UevContent.reawakenedCore), uev, 2);
        else EmbersModule.LOG.info("UEV: no material with tool stats for the Grandhammer; its head is left out");
    }
}
