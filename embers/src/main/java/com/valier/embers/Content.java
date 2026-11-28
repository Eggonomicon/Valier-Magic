package com.valier.embers;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;

import com.valier.embers.block.BlockActivator;
import com.valier.embers.block.BlockBin;
import com.valier.embers.block.BlockCopperCell;
import com.valier.embers.block.BlockEmberBore;
import com.valier.embers.block.BlockEmberDial;
import com.valier.embers.block.BlockEmitter;
import com.valier.embers.block.BlockMechEdge;
import com.valier.embers.block.BlockMelter;
import com.valier.embers.block.BlockMixer;
import com.valier.embers.block.BlockModelBase;
import com.valier.embers.block.BlockReceiver;
import com.valier.embers.block.BlockSimple;
import com.valier.embers.block.BlockStampBase;
import com.valier.embers.block.BlockStamper;
import com.valier.embers.block.ItemBlockTwoPart;
import com.valier.embers.item.ItemCodex;
import com.valier.embers.item.ItemEmberDetector;
import com.valier.embers.item.ItemSimple;
import com.valier.embers.item.ItemTinkerHammer;
import com.valier.embers.tile.TileActivatorBottom;
import com.valier.embers.tile.TileActivatorTop;
import com.valier.embers.tile.TileBin;
import com.valier.embers.tile.TileBore;
import com.valier.embers.tile.TileCopperCell;
import com.valier.embers.tile.TileEmitter;
import com.valier.embers.tile.TileMelterBottom;
import com.valier.embers.tile.TileMelterTop;
import com.valier.embers.tile.TileMixerBottom;
import com.valier.embers.tile.TileMixerTop;
import com.valier.embers.tile.TileReceiver;
import com.valier.embers.tile.TileStampBase;
import com.valier.embers.tile.TileStamper;

import cpw.mods.fml.common.registry.GameRegistry;

/** Every block and item of Valier Embers. Names follow Embers where they can. */
public final class Content {

    private Content() {}

    public static final CreativeTabs TAB = new CreativeTabs("valierembers") {

        @Override
        public Item getTabIconItem() {
            return crystalEmber;
        }
    };

    // items
    public static Item dustEmber, shardEmber, crystalEmber, blendCaminite, brickCaminite, plateCaminite,
        plateCaminiteRaw, brickArchaic, ancientMotiveCore, tinkerHammer, codex, emberDetector, stampBar, stampPlate,
        stampFlat, stampBarRaw, stampPlateRaw, stampFlatRaw;

    // blocks
    public static Block archaicBricks, archaicEdge, archaicLight, ashenTile, ashenBrick, caminiteBricks, mechCore,
        emberBore, mechEdge, activator, emitter, receiver, copperCell, emberDial, melter, stamper, stampBase, bin,
        mixer, emberDynamo, emberKindler;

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
        emberDynamo = block(new com.valier.embers.block.BlockEmberDynamo(), null);
        emberKindler = block(new com.valier.embers.block.BlockEmberKindler(), null);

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
        tile(com.valier.embers.tile.TileEmberDynamo.class, "ember_dynamo");
        tile(com.valier.embers.tile.TileEmberKindler.class, "ember_kindler");
    }

    private static Item item(Item item) {
        String name = item.getUnlocalizedName()
            .substring("item.valierembers.".length());
        item.setCreativeTab(TAB);
        GameRegistry.registerItem(item, name);
        return item;
    }

    private static Block block(Block block, Class<? extends ItemBlock> itemBlock) {
        String name = block.getUnlocalizedName()
            .substring("tile.valierembers.".length());
        block.setCreativeTab(TAB);
        if (itemBlock == null) GameRegistry.registerBlock(block, name);
        else GameRegistry.registerBlock(block, itemBlock, name);
        return block;
    }

    private static void tile(Class<? extends net.minecraft.tileentity.TileEntity> c, String name) {
        GameRegistry.registerTileEntity(c, ValierEmbers.MODID + "." + name);
    }
}
