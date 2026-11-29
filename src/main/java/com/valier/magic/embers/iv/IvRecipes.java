package com.valier.magic.embers.iv;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.forged.ForgedTier;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.recipe.EmbersRecipes;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;

/**
 * IV recipes (postInit, once GregTech and BartWorks have their ore names): everything needs IV parts (an IV hull, IV
 * circuits, tungstensteel) and Astralite where it fits ({@code plateAstralite}, falling back to tungstensteel while
 * Astralite isn't in the build).
 */
public final class IvRecipes {

    private IvRecipes() {}

    static final int IV = 7680;
    /** Plates a forged head takes in the assembler: pickaxe 3, axe 3, shovel 1, sword 2 (as the forged age's). */
    static final int[] HEAD_PLATES = { 3, 3, 1, 2 };

    /** The augments raised to IV: every augment of the earlier ages. */
    static Item[] augments() {
        return new Item[] { Content.superheater, Content.blastingCore, Content.casterOrb, Content.resonatingBell,
            Content.windingGears, Content.rocketBooster, EvContent.eldritchInsignia, EvContent.intelligentApparatus,
            EvContent.focalLens, EvContent.shiftingScales };
    }

    /** Forged head recipes added (self-tests). */
    static int forgedHeads;

    public static void register() {
        String iv = OrePrefixes.circuit.get(Materials.IV)
            .toString();
        String ts = "plateTungstenSteel";
        String astral = EmbersRecipes.ore("plateAstralite", ts);
        String astralRod = EmbersRecipes.ore("stickAstralite", "stickTungstenSteel");
        String astralLong = EmbersRecipes.ore("stickLongAstralite", "stickLongTungstenSteel");
        ItemStack hull = ItemList.Hull_IV.get(1);

        // Socket Frame tier 5 (socket tier VI): only the Celestial Socketing Altar works it. More of everything than an
        // augment's raise, so an assembler holding an augment never makes a frame instead.
        EmbersRecipes.assemblerAt(new ItemStack(Content.socketFrame, 1, 5), 10, IV, ts, 4, astral, 1, iv, 2);

        // every augment raised to IV
        for (Item a : augments()) if (a != null)
            EmbersRecipes.assemblerAt(new ItemStack(a, 1, 5), 20, IV, new ItemStack(a, 1, 4), ts, 2, astral, 1, iv, 1);

        // tungstensteel rune stencils: Sight (a golden carrot), Anchoring (an anvil)
        Object[][] stencils = { { IvContent.stencilSight, new ItemStack(Items.golden_carrot) },
            { IvContent.stencilAnchoring, new ItemStack(Blocks.anvil) } };
        for (Object[] st : stencils) EmbersRecipes.shaped(
            new ItemStack(Content.runeStencil, 1, (Integer) st[0]),
            "APA",
            "SKS",
            "APA",
            'A',
            ts,
            'P',
            new ItemStack(Items.paper),
            'S',
            Content.shardEmber,
            'K',
            st[1]);

        // the Astralite Turbine Rotor, then the Ember Turbine around two of them
        EmbersRecipes.assemblerAt(
            new ItemStack(IvContent.astraliteRotor),
            20,
            IV,
            astral,
            4,
            astralLong,
            1,
            "ringTungstenSteel",
            2);
        EmbersRecipes.shaped(
            new ItemStack(IvContent.emberTurbine),
            "ARA",
            "DHD",
            "CRC",
            'A',
            astral,
            'R',
            IvContent.astraliteRotor,
            'D',
            Content.emberDynamo,
            'H',
            hull,
            'C',
            iv);

        // the Geyser Tap: an Ember Siphon and an emitter on an IV hull
        EmbersRecipes.shaped(
            new ItemStack(IvContent.geyserTap),
            "PSP",
            "CHC",
            "PEP",
            'P',
            astral,
            'S',
            Content.emberSiphon,
            'C',
            iv,
            'H',
            hull,
            'E',
            Content.emitter);

        // the Beam Cannon: an IV Focal Lens (raised in the IV assembler above) over an IV hull
        ItemStack lens = EvContent.focalLens == null ? new ItemStack(Items.ender_eye)
            : new ItemStack(EvContent.focalLens, 1, 5);
        EmbersRecipes.shaped(
            new ItemStack(IvContent.beamCannon),
            " L ",
            "PHP",
            "CAC",
            'L',
            lens,
            'P',
            ts,
            'H',
            hull,
            'C',
            iv,
            'A',
            astral);

        // weapons
        ItemStack core = EvContent.wildfireCore == null ? new ItemStack(Content.crystalEmber)
            : new ItemStack(EvContent.wildfireCore);
        EmbersRecipes
            .shaped(new ItemStack(IvContent.grandhammer), "AAA", "AWA", " R ", 'A', astral, 'W', core, 'R', astralLong);
        EmbersRecipes.shaped(
            new ItemStack(IvContent.tyrfing),
            " LA",
            "LAL",
            "RL ",
            'L',
            "plateLead",
            'A',
            astral,
            'R',
            astralRod);

        forgedHeads();
    }

    /**
     * Astralite forged heads through the forged-tool API: Astralite plates over a fired part stamp (the mould, not used
     * up) in an IV assembler. Astralite rings and rods are bindings and handles themselves. Only once Astralite exists
     * with tool stats.
     */
    static void forgedHeads() {
        if (!IvContent.astraliteParts() || ForgedTier.partStamp == null
            || OreDictionary.getOres("plateAstralite")
                .isEmpty()) {
            EmbersModule.LOG.info("Embers IV: no Astralite (with tool stats) yet, its forged heads are left out");
            return;
        }
        for (int k = 0; k <= ToolParts.HEAD_SWORD; k++) {
            GTValues.RA.stdBuilder()
                .itemInputs(
                    new Object[] { "plateAstralite", HEAD_PLATES[k] },
                    new ItemStack(ForgedTier.partStamp, 0, k))
                .itemOutputs(ToolParts.make(k, IvContent.ASTRALITE))
                .duration((5 + 3 * HEAD_PLATES[k]) * 20)
                .eut(IV)
                .addTo(RecipeMaps.assemblerRecipes);
            forgedHeads++;
        }
    }
}
