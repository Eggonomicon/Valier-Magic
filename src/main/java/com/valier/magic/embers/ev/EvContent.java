package com.valier.magic.embers.ev;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.hybrid.ItemRune;
import com.valier.magic.embers.hybrid.ItemRuneStencil;
import com.valier.magic.embers.hybrid.ItemSocketFrame;
import com.valier.magic.embers.item.ItemSimple;
import com.valier.magic.embers.recipe.EmberValues;
import com.valier.magic.embers.tile.Accelerators;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

/**
 * The EV age's items, blocks, tile entities and socketables (preInit, after {@link Content#register}), and the Exchange
 * Tablet's transmutations.
 */
public final class EvContent {

    private EvContent() {}

    // items
    public static Item aspectAsh, crystalCluster, wildfireCore, ashenCloth, ashenCloak, ashenLeggings, ashenBoots,
        blazingRay, cinderStaff, eldritchInsignia, intelligentApparatus, focalLens, shiftingScales, runeFlightStep,
        runeStillness;
    // blocks
    public static Block exchangeTablet, alchemyPedestal, crystalCell, emberInjector, combustionChamber, catalyticPlug;
    // socketables
    public static SocketType eldritchInsigniaType, intelligentApparatusType, focalLensType, shiftingScalesType,
        flightStepType, stillnessType;
    public static final EvEffects.EldritchInsignia INSIGNIA = new EvEffects.EldritchInsignia();
    public static final EvEffects.IntelligentApparatus APPARATUS = new EvEffects.IntelligentApparatus();
    public static final EvEffects.FocalLens FOCAL = new EvEffects.FocalLens();
    public static final EvEffects.ShiftingScales SCALES = new EvEffects.ShiftingScales();
    public static final EvEffects.FlightStep FLIGHT = new EvEffects.FlightStep();
    public static final EvEffects.Stillness STILLNESS = new EvEffects.Stillness();
    /** Rune Stencil damage values of the titanium runes. */
    public static int stencilFlightStep, stencilStillness;

    public static void register() {
        // the shared registries the ages open: EV augments, titanium runes, the Celestial (tier-4) Socket Frame
        ItemAugment.CRAFTED_TIERS = Math.max(ItemAugment.CRAFTED_TIERS, 5);
        ItemRune.maxTier = Math.max(ItemRune.maxTier, 4);
        ItemSocketFrame.CRAFTED.add(4);
        Accelerators.cap = EvConfig.accelCap;

        aspectAsh = Content.item(new ItemAspectAsh());
        crystalCluster = Content.item(new ItemCrystalCluster());
        wildfireCore = Content.item(new ItemSimple("wildfire_core"));
        ashenCloth = Content.item(new ItemSimple("ashen_cloth"));
        ashenCloak = Content.item(new ItemAshenArmor("ashen_cloak_chest", 1));
        ashenLeggings = Content.item(new ItemAshenArmor("ashen_cloak_legs", 2));
        ashenBoots = Content.item(new ItemAshenArmor("ashen_cloak_boots", 3));
        blazingRay = Content.item(new ItemBlazingRay());
        cinderStaff = Content.item(new ItemCinderStaff());
        eldritchInsignia = Content.item(new ItemAugment("eldritch_insignia", "embers.eldritch_insignia", 4));
        intelligentApparatus = Content
            .item(new ItemAugment("intelligent_apparatus", "embers.intelligent_apparatus", 4));
        focalLens = Content.item(new ItemAugment("focal_lens", "embers.focal_lens", 4));
        shiftingScales = Content.item(new ItemAugment("shifting_scales", "embers.shifting_scales", 4));
        runeFlightStep = Content.item(new ItemRune("rune_flight_step", "embers.rune_flight_step", 0xF0F0FF));
        runeStillness = Content.item(new ItemRune("rune_stillness", "embers.rune_stillness", 0x40A0A0));
        stencilFlightStep = ItemRuneStencil.add("flight_step", 0xF0F0FF, () -> runeFlightStep);
        stencilStillness = ItemRuneStencil.add("stillness", 0x40A0A0, () -> runeStillness);

        eldritchInsigniaType = SocketTypes
            .register(new SocketType("embers.eldritch_insignia", SocketKind.AUGMENT, eldritchInsignia, INSIGNIA));
        intelligentApparatusType = SocketTypes.register(
            new SocketType("embers.intelligent_apparatus", SocketKind.AUGMENT, intelligentApparatus, APPARATUS));
        focalLensType = SocketTypes.register(new SocketType("embers.focal_lens", SocketKind.AUGMENT, focalLens, FOCAL));
        shiftingScalesType = SocketTypes
            .register(new SocketType("embers.shifting_scales", SocketKind.AUGMENT, shiftingScales, SCALES));
        flightStepType = SocketTypes
            .register(new SocketType("embers.rune_flight_step", SocketKind.RUNE, runeFlightStep, FLIGHT));
        stillnessType = SocketTypes
            .register(new SocketType("embers.rune_stillness", SocketKind.RUNE, runeStillness, STILLNESS));

        exchangeTablet = Content.block(
            new BlockEv("exchange_tablet", "exchange_tablet", "tablet_parts", TileExchangeTablet::new, false),
            null);
        alchemyPedestal = Content.block(
            new BlockEv("alchemy_pedestal", "alchemy_pedestal", "alchemy_pedestal", TileAlchemyPedestal::new, false),
            null);
        crystalCell = Content.block(new BlockCrystalCell(), null);
        emberInjector = Content.block(
            new BlockEv("ember_injector", "ember_injector", "crystal_grower", TileEmberInjector::new, false),
            null);
        combustionChamber = Content.block(
            new BlockEv("combustion_chamber", "combustion_chamber", "combustor", () -> new TileAccelerator(0), false),
            null);
        catalyticPlug = Content
            .block(new BlockEv("catalytic_plug", "catalytic_plug", "plug", () -> new TileAccelerator(1), true), null);

        Content.tile(TileExchangeTablet.class, "exchange_tablet");
        Content.tile(TileAlchemyPedestal.class, "alchemy_pedestal");
        Content.tile(TileCrystalCell.class, "crystal_cell");
        Content.tile(TileEmberInjector.class, "ember_injector");
        Content.tile(TileAccelerator.class, "accelerator");

        EmberValues.EXTRA.put(wildfireCore, () -> EvConfig.wildfireEmber);
        exchangeRecipes();
    }

    /**
     * Rare Embers parts only. Aspects: iron, copper, lead, silver, Dawnstone. The Wildfire Core costs a little more
     * ember (crystal 2400 + 4000 + 8000) than the Activator gets back from it (14000): a dense store, not a source of
     * free ember.
     */
    static void exchangeRecipes() {
        ExchangeRecipes.add(
            new ItemStack(Blocks.wool, 1, OreDictionary.WILDCARD_VALUE),
            new ItemStack(ashenCloth, 2),
            1000,
            2,
            0,
            2,
            0,
            0);
        ExchangeRecipes
            .add(new ItemStack(Content.brickCaminite), new ItemStack(Content.brickArchaic, 4), 1500, 0, 2, 2, 0, 0);
        ExchangeRecipes
            .add(new ItemStack(Content.crystalEmber), new ItemStack(Content.ancientMotiveCore), 6000, 8, 4, 0, 0, 4);
        ExchangeRecipes.add(new ItemStack(Content.crystalEmber), new ItemStack(crystalCluster), 4000, 0, 4, 0, 4, 8);
        ExchangeRecipes.add(new ItemStack(crystalCluster, 1, 0), new ItemStack(wildfireCore), 8000, 4, 0, 0, 8, 8);
    }
}
