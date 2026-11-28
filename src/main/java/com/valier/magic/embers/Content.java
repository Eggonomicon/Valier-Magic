package com.valier.magic.embers;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;

import com.valier.magic.embers.block.BlockActivator;
import com.valier.magic.embers.block.BlockBin;
import com.valier.magic.embers.block.BlockCopperCell;
import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.block.BlockEmberDial;
import com.valier.magic.embers.block.BlockEmitter;
import com.valier.magic.embers.block.BlockMechEdge;
import com.valier.magic.embers.block.BlockMelter;
import com.valier.magic.embers.block.BlockMixer;
import com.valier.magic.embers.block.BlockModelBase;
import com.valier.magic.embers.block.BlockReceiver;
import com.valier.magic.embers.block.BlockSimple;
import com.valier.magic.embers.block.BlockStampBase;
import com.valier.magic.embers.block.BlockStamper;
import com.valier.magic.embers.block.ItemBlockTwoPart;
import com.valier.magic.embers.item.ItemCodex;
import com.valier.magic.embers.item.ItemEmberDetector;
import com.valier.magic.embers.item.ItemSimple;
import com.valier.magic.embers.item.ItemTinkerHammer;
import com.valier.magic.embers.tile.TileActivatorBottom;
import com.valier.magic.embers.tile.TileActivatorTop;
import com.valier.magic.embers.tile.TileBin;
import com.valier.magic.embers.tile.TileBore;
import com.valier.magic.embers.tile.TileCopperCell;
import com.valier.magic.embers.tile.TileEmitter;
import com.valier.magic.embers.tile.TileMelterBottom;
import com.valier.magic.embers.tile.TileMelterTop;
import com.valier.magic.embers.tile.TileMixerBottom;
import com.valier.magic.embers.tile.TileMixerTop;
import com.valier.magic.embers.tile.TileReceiver;
import com.valier.magic.embers.tile.TileStampBase;
import com.valier.magic.embers.tile.TileStamper;

import cpw.mods.fml.common.registry.GameRegistry;

/** Every block and item of Valier Embers. Names follow Embers where they can. */
public final class Content {

    private Content() {}

    public static final CreativeTabs TAB = new CreativeTabs("valiermagic.embers") {

        @Override
        public Item getTabIconItem() {
            return crystalEmber;
        }
    };

    // items
    public static Item dustEmber, shardEmber, crystalEmber, blendCaminite, brickCaminite, plateCaminite,
        plateCaminiteRaw, brickArchaic, ancientMotiveCore, tinkerHammer, codex, emberDetector, stampBar, stampPlate,
        stampFlat, stampBarRaw, stampPlateRaw, stampFlatRaw, superheater, blastingCore, socketFrame, kindledCrystal,
        runeMending, runeHaste, runeWarding, runeStencil, runeVigor, runeSundering, casterOrb, emberJar, resonatingBell,
        windingGears, rocketBooster, runeLumen, runeTracking;

    // blocks
    public static Block archaicBricks, archaicEdge, archaicLight, ashenTile, ashenBrick, caminiteBricks, mechCore,
        emberBore, mechEdge, activator, emitter, receiver, copperCell, emberDial, melter, stamper, stampBase, bin,
        mixer, emberDynamo, emberKindler, starfireHearth, emberPrism, socketingTable, runeScribe, dawnstoneAnvil,
        starforge, infernoForge, infernoEdge, heatCoil, emberRelay, beamSplitter, emberSiphon, geoSeparator;

    public static void register() {
        dustEmber = item(new ItemSimple("dust_ember"));
        shardEmber = item(new ItemSimple("shard_ember"));
        crystalEmber = item(new ItemSimple("crystal_ember"));
        blendCaminite = item(new ItemSimple("blend_caminite"));
        brickCaminite = item(new ItemSimple("brick_caminite"));
        plateCaminite = item(new ItemSimple("plate_caminite"));
        plateCaminiteRaw = item(new ItemSimple("plate_caminite_raw"));
        brickArchaic = item(new ItemSimple("brick_archaic"));
        ancientMotiveCore = item(new ItemSimple("ancient_motive_core"));
        superheater = item(new com.valier.magic.embers.augment.ItemAugment("superheater", "embers.superheater"));
        blastingCore = item(new com.valier.magic.embers.augment.ItemAugment("blasting_core", "embers.blasting_core"));
        com.valier.magic.embers.augment.Augments.registerTypes(superheater, blastingCore);
        socketFrame = item(new com.valier.magic.embers.hybrid.ItemSocketFrame());
        kindledCrystal = item(new com.valier.magic.embers.hybrid.ItemKindledCrystal());
        runeMending = item(
            new com.valier.magic.embers.hybrid.ItemRune("rune_mending", "embers.rune_mending", 0x60D070));
        runeHaste = item(new com.valier.magic.embers.hybrid.ItemRune("rune_haste", "embers.rune_haste", 0xF0D040));
        runeWarding = item(
            new com.valier.magic.embers.hybrid.ItemRune("rune_warding", "embers.rune_warding", 0x6090F0));
        runeStencil = item(new com.valier.magic.embers.hybrid.ItemRuneStencil());
        runeVigor = item(new com.valier.magic.embers.hybrid.ItemRune("rune_vigor", "embers.rune_vigor", 0xE05050));
        runeSundering = item(
            new com.valier.magic.embers.hybrid.ItemRune("rune_sundering", "embers.rune_sundering", 0xC0C0C0));
        casterOrb = item(new com.valier.magic.embers.augment.ItemAugment("caster_orb", "embers.caster_orb"));
        emberJar = item(new com.valier.magic.embers.item.ItemEmberJar());
        com.valier.magic.embers.hybrid.HybridContent.registerTypes();
        // batch 3 (HV)
        resonatingBell = item(
            new com.valier.magic.embers.augment.ItemAugment("resonating_bell", "embers.resonating_bell", 3));
        windingGears = item(
            new com.valier.magic.embers.augment.ItemAugment("winding_gears", "embers.winding_gears", 3));
        rocketBooster = item(
            new com.valier.magic.embers.augment.ItemAugment("rocket_booster", "embers.rocket_booster", 3));
        runeLumen = item(new com.valier.magic.embers.hybrid.ItemRune("rune_lumen", "embers.rune_lumen", 0xFFF0A0));
        runeTracking = item(
            new com.valier.magic.embers.hybrid.ItemRune("rune_tracking", "embers.rune_tracking", 0xB070E0));
        com.valier.magic.embers.hv.HvContent.registerTypes();
        stampBar = item(new ItemSimple("stamp_bar").setMaxStackSize(1));
        stampPlate = item(new ItemSimple("stamp_plate").setMaxStackSize(1));
        stampFlat = item(new ItemSimple("stamp_flat").setMaxStackSize(1));
        stampBarRaw = item(new ItemSimple("stamp_bar_raw", "bar_stamp_raw"));
        stampPlateRaw = item(new ItemSimple("stamp_plate_raw", "plate_stamp_raw"));
        stampFlatRaw = item(new ItemSimple("stamp_flat_raw", "flat_stamp_raw"));
        tinkerHammer = item(new ItemTinkerHammer());
        codex = item(new ItemCodex());
        emberDetector = item(new ItemEmberDetector());

        archaicBricks = block(new BlockSimple(Material.rock, "archaic_bricks", "archaic_bricks", null), null);
        archaicLight = block(
            new BlockSimple(Material.rock, "archaic_light", "archaic_light_side", "archaic_light_top")
                .setLightLevel(1f),
            null);
        ashenTile = block(new BlockSimple(Material.rock, "ashen_tile", "ashen_tile", null), null);
        ashenBrick = block(new BlockSimple(Material.rock, "ashen_brick", "ashen_brick", null), null);
        caminiteBricks = block(new BlockSimple(Material.rock, "caminite_bricks", "block_caminite_brick", null), null);
        archaicEdge = block(new BlockModelBase(Material.rock, "archaic_edge", "archaic_edge", "archaic_edge"), null);
        mechCore = block(new BlockModelBase(Material.iron, "mech_core", "mech_core", "machine_accessor_top"), null);

        emberBore = block(new BlockEmberBore(), null);
        mechEdge = block(new BlockMechEdge(), null);
        mechEdge.setCreativeTab(null); // placed by the bore
        activator = block(new BlockActivator(), ItemBlockTwoPart.class);
        emitter = block(new BlockEmitter(), null);
        receiver = block(new BlockReceiver(), null);
        copperCell = block(new BlockCopperCell(), null);
        emberDial = block(new BlockEmberDial(), null);
        melter = block(new BlockMelter(), ItemBlockTwoPart.class);
        stamper = block(new BlockStamper(), null);
        stampBase = block(new BlockStampBase(), null);
        bin = block(new BlockBin(), null);
        mixer = block(new BlockMixer(), ItemBlockTwoPart.class);
        emberDynamo = block(new com.valier.magic.embers.block.BlockEmberDynamo(), null);
        emberKindler = block(new com.valier.magic.embers.block.BlockEmberKindler(), null);
        starfireHearth = block(com.valier.magic.embers.bridge.BlockBridge.hearth(), null);
        emberPrism = block(com.valier.magic.embers.bridge.BlockBridge.prism(), null);
        socketingTable = block(
            new com.valier.magic.embers.hybrid.BlockHybrid(
                Material.iron,
                "socketing_table",
                "socketing_table",
                "dawnstone_side",
                com.valier.magic.embers.hybrid.TileSocketingTable::new),
            null);
        runeScribe = block(
            new com.valier.magic.embers.hybrid.BlockHybrid(
                Material.iron,
                "rune_scribe",
                "rune_scribe",
                "auto_hammer",
                com.valier.magic.embers.hybrid.TileRuneScribe::new),
            null);
        dawnstoneAnvil = block(
            new com.valier.magic.embers.hybrid.BlockHybrid(
                Material.anvil,
                "dawnstone_anvil",
                "dawnstone_anvil",
                "anvil_sides",
                com.valier.magic.embers.hybrid.TileDawnstoneAnvil::new),
            null);
        starforge = block(
            new com.valier.magic.embers.hybrid.BlockHybrid(
                Material.iron,
                "starforge",
                "starforge",
                "plates",
                com.valier.magic.embers.hybrid.TileStarforge::new),
            null);
        // batch 3 (HV)
        infernoForge = block(new com.valier.magic.embers.hv.BlockInfernoForge(), null);
        infernoEdge = block(new com.valier.magic.embers.hv.BlockInfernoForge.Edge(), null);
        heatCoil = block(
            new com.valier.magic.embers.hybrid.BlockHybrid(
                Material.iron,
                "heat_coil",
                "heat_coil",
                "plates",
                com.valier.magic.embers.hv.TileHeatCoil::new),
            null);
        emberRelay = block(
            new com.valier.magic.embers.hybrid.BlockHybrid(
                Material.iron,
                "ember_relay",
                "ember_relay",
                "beam_splitter_plates",
                com.valier.magic.embers.hv.TileEmberRelay::new),
            null);
        beamSplitter = block(
            new com.valier.magic.embers.hybrid.BlockHybrid(
                Material.iron,
                "beam_splitter",
                "beam_splitter",
                "beam_splitter_center",
                com.valier.magic.embers.hv.TileEmberRelay.Splitter::new),
            null);
        emberSiphon = block(
            new com.valier.magic.embers.hybrid.BlockHybrid(
                Material.iron,
                "ember_siphon",
                "ember_siphon",
                "siphon",
                com.valier.magic.embers.hv.TileEmberSiphon::new),
            null);
        geoSeparator = block(
            new com.valier.magic.embers.hybrid.BlockHybrid(
                Material.iron,
                "geo_separator",
                "geo_separator",
                "plates",
                com.valier.magic.embers.hv.TileGeoSeparator::new),
            null);

        tile(TileBore.class, "bore");
        tile(TileActivatorBottom.class, "activator_bottom");
        tile(TileActivatorTop.class, "activator_top");
        tile(TileEmitter.class, "emitter");
        tile(TileReceiver.class, "receiver");
        tile(TileCopperCell.class, "copper_cell");
        tile(TileMelterBottom.class, "melter_bottom");
        tile(TileMelterTop.class, "melter_top");
        tile(TileStamper.class, "stamper");
        tile(TileStampBase.class, "stamp_base");
        tile(TileBin.class, "bin");
        tile(TileMixerBottom.class, "mixer_bottom");
        tile(TileMixerTop.class, "mixer_top");
        tile(com.valier.magic.embers.tile.TileEmberDynamo.class, "ember_dynamo");
        tile(com.valier.magic.embers.tile.TileEmberKindler.class, "ember_kindler");
        tile(com.valier.magic.embers.bridge.TileStarfireHearth.class, "starfire_hearth");
        tile(com.valier.magic.embers.bridge.TileEmberPrism.class, "ember_prism");
        tile(com.valier.magic.embers.hybrid.TileSocketingTable.class, "socketing_table");
        tile(com.valier.magic.embers.hybrid.TileRuneScribe.class, "rune_scribe");
        tile(com.valier.magic.embers.hybrid.TileDawnstoneAnvil.class, "dawnstone_anvil");
        tile(com.valier.magic.embers.hybrid.TileStarforge.class, "starforge");
        tile(com.valier.magic.embers.hv.TileInfernoForge.class, "inferno_forge");
        tile(com.valier.magic.embers.hv.TileHeatCoil.class, "heat_coil");
        tile(com.valier.magic.embers.hv.TileEmberRelay.class, "ember_relay");
        tile(com.valier.magic.embers.hv.TileEmberRelay.Splitter.class, "beam_splitter");
        tile(com.valier.magic.embers.hv.TileEmberSiphon.class, "ember_siphon");
        tile(com.valier.magic.embers.hv.TileGeoSeparator.class, "geo_separator");
    }

    /** Registers an Embers item (name from its unlocalised name); tier packages register through these. */
    public static Item item(Item item) {
        String name = item.getUnlocalizedName()
            .substring("item.valiermagic.".length());
        item.setCreativeTab(TAB);
        GameRegistry.registerItem(item, name);
        return item;
    }

    public static Block block(Block block, Class<? extends ItemBlock> itemBlock) {
        String name = block.getUnlocalizedName()
            .substring("tile.valiermagic.".length());
        block.setCreativeTab(TAB);
        if (itemBlock == null) GameRegistry.registerBlock(block, name);
        else GameRegistry.registerBlock(block, itemBlock, name);
        return block;
    }

    public static void tile(Class<? extends net.minecraft.tileentity.TileEntity> c, String name) {
        GameRegistry.registerTileEntity(c, EmbersModule.DOMAIN + "." + name);
    }
}
