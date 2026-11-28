package com.valier.magic.sorcery;

import net.minecraft.block.Block;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemSlab;
import net.minecraft.item.ItemStack;

import com.valier.magic.sorcery.altar.BlockLuminousTable;
import com.valier.magic.sorcery.altar.TileLuminousTable;
import com.valier.magic.sorcery.block.BlockAquamarineOre;
import com.valier.magic.sorcery.block.BlockMarble;
import com.valier.magic.sorcery.block.BlockMarbleSlab;
import com.valier.magic.sorcery.block.BlockMarbleStairs;
import com.valier.magic.sorcery.block.BlockRockCrystalOre;

import cpw.mods.fml.common.registry.GameRegistry;

/** Valier Sorcery's blocks. Registered on both sides whatever the settings, so ids match the server's. */
public final class SorceryBlocks {

    private SorceryBlocks() {}

    public static BlockRockCrystalOre rockCrystalOre;
    public static BlockAquamarineOre aquamarineOre;
    public static BlockMarble marble, sootyMarble;
    public static BlockMarbleStairs marbleStairs;
    public static BlockMarbleSlab marbleSlab, marbleDoubleSlab;
    public static BlockLuminousTable luminousTable;
    public static com.valier.magic.sorcery.altar.BlockStarlightAltar starlightAltar;
    public static com.valier.magic.sorcery.machine.BlockStarlightGenerator starlightGenerator;
    public static com.valier.magic.sorcery.machine.BlockStarlightLens lens;
    public static com.valier.magic.sorcery.machine.BlockLightwell lightwell;
    public static com.valier.magic.sorcery.machine.BlockAttunementAltar attunementAltar;
    public static com.valier.magic.sorcery.machine.BlockRitualPedestal ritualPedestal;

    static void register() {
        rockCrystalOre = reg(new BlockRockCrystalOre(), "rock_crystal_ore");
        aquamarineOre = reg(new BlockAquamarineOre(), "aquamarine_ore");
        marble = new BlockMarble("marble", BlockMarble.MARBLE);
        GameRegistry.registerBlock(marble, ItemBlockVariants.class, "marble");
        sootyMarble = new BlockMarble("sooty_marble", BlockMarble.SOOTY);
        GameRegistry.registerBlock(sootyMarble, ItemBlockVariants.class, "sooty_marble");
        marbleStairs = reg(new BlockMarbleStairs(marble, marble.meta("bricks")), "marble_stairs");
        marbleSlab = new BlockMarbleSlab(false);
        marbleDoubleSlab = new BlockMarbleSlab(true);
        GameRegistry.registerBlock(marbleSlab, SlabItem.class, "marble_slab", marbleSlab, marbleDoubleSlab, false);
        GameRegistry
            .registerBlock(marbleDoubleSlab, SlabItem.class, "marble_double_slab", marbleSlab, marbleDoubleSlab, true);
        luminousTable = reg(new BlockLuminousTable(), "luminous_table");
        GameRegistry.registerTileEntity(TileLuminousTable.class, "valiermagic.luminous_table");
        starlightGenerator = new com.valier.magic.sorcery.machine.BlockStarlightGenerator();
        GameRegistry.registerBlock(
            starlightGenerator,
            com.valier.magic.sorcery.machine.BlockStarlightGenerator.TierItem.class,
            "starlight_generator");
        GameRegistry.registerTileEntity(
            com.valier.magic.sorcery.machine.TileStarlightGenerator.class,
            "valiermagic.starlight_generator");
        lens = new com.valier.magic.sorcery.machine.BlockStarlightLens();
        GameRegistry
            .registerBlock(lens, com.valier.magic.sorcery.machine.BlockStarlightLens.LensItem.class, "starlight_lens");
        GameRegistry.registerTileEntity(com.valier.magic.sorcery.machine.TileEmberLens.class, "valiermagic.ember_lens");
        lightwell = reg(new com.valier.magic.sorcery.machine.BlockLightwell(), "lightwell");
        GameRegistry.registerTileEntity(com.valier.magic.sorcery.machine.TileLightwell.class, "valiermagic.lightwell");
        starlightAltar = reg(new com.valier.magic.sorcery.altar.BlockStarlightAltar(), "starlight_altar");
        GameRegistry
            .registerTileEntity(com.valier.magic.sorcery.altar.TileStarlightAltar.class, "valiermagic.starlight_altar");
        attunementAltar = reg(new com.valier.magic.sorcery.machine.BlockAttunementAltar(), "attunement_altar");
        GameRegistry.registerTileEntity(
            com.valier.magic.sorcery.machine.TileAttunementAltar.class,
            "valiermagic.attunement_altar");
        ritualPedestal = reg(new com.valier.magic.sorcery.machine.BlockRitualPedestal(), "ritual_pedestal");
        GameRegistry.registerTileEntity(
            com.valier.magic.sorcery.machine.TileRitualPedestal.class,
            "valiermagic.ritual_pedestal");
    }

    private static <B extends Block> B reg(B block, String name) {
        GameRegistry.registerBlock(block, name);
        return block;
    }

    /** Item form of a block with variants: its name carries the variant. */
    public static class ItemBlockVariants extends ItemBlock {

        public ItemBlockVariants(Block block) {
            super(block);
            setHasSubtypes(true);
            setMaxDamage(0);
        }

        @Override
        public int getMetadata(int damage) {
            return damage;
        }

        @Override
        public String getUnlocalizedName(ItemStack stack) {
            BlockMarble b = (BlockMarble) field_150939_a;
            int m = stack.getItemDamage();
            return "tile.valiersorcery." + b.prefix + "." + b.variants[m >= 0 && m < b.variants.length ? m : 0];
        }
    }

    /** Vanilla's slab item, with the constructor GameRegistry calls (block, half, double, isDouble). */
    public static class SlabItem extends ItemSlab {

        public SlabItem(Block block, BlockMarbleSlab half, BlockMarbleSlab full, Boolean isDouble) {
            super(block, half, full, isDouble);
        }
    }
}
