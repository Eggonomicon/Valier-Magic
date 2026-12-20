package com.valier.magic.worldgen;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockStem;
import net.minecraft.block.material.Material;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import cpw.mods.fml.common.Loader;
import gregtech.api.enums.StoneType;
import gregtech.common.ores.OreManager;

/**
 * Blocks that world generation makes, so finding anything else near a structure site means players have been there.
 * Natural: air, liquids, fire, vanilla and GregTech stones and ores (and any block with an {@code ore*} name), dirt,
 * grass, sand, gravel, clay, snow, ice, logs of any mod, leaves, plants (not crops), netherrack, end stone, obsidian,
 * glowstone, mycelium, hardened clay, bee hives, and the terrain of the pack's world-gen mods ({@link #MOD_TERRAIN}).
 * Not natural: anything else, e.g. planks, cobblestone, bricks, glass, torches, rails, farmland, and the blocks of
 * dungeons, mineshafts and strongholds (mossy cobblestone, fences, stone bricks): structures stay away from those too.
 * <p>
 * {@link #MOD_TERRAIN} comes from a census of fresh GTNH 2.9 land (29 Nov, the embers.ruins and embers.iv.geysers
 * self-tests on an RWG2_CONTINENTS world and its Nether): before it, Biomes O' Plenty's Nether floor, Et Futurum's
 * magma and amethyst geodes and the like counted as player blocks, and kept geysers out of most of the Nether.
 */
public final class NaturalBlocks {

    private NaturalBlocks() {}

    private static final boolean GT = Loader.isModLoaded("gregtech");

    /** Other mods' world-gen terrain in GTNH 2.9, by registry name (every meta). */
    static final java.util.Set<String> MOD_TERRAIN = new java.util.HashSet<>(
        java.util.Arrays.asList(
            // Et Futurum Requiem: amethyst geodes, the Nether's magma
            "etfuturum:calcite",
            "etfuturum:amethyst_block",
            "etfuturum:budding_amethyst",
            "etfuturum:amethyst_cluster_1",
            "etfuturum:amethyst_cluster_2",
            "etfuturum:magma",
            // Biomes O' Plenty: Nether floors and graves, wet and dry ground
            "BiomesOPlenty:flesh",
            "BiomesOPlenty:overgrownNetherrack",
            "BiomesOPlenty:grave",
            "BiomesOPlenty:ash",
            "BiomesOPlenty:mud",
            "BiomesOPlenty:hardDirt",
            "BiomesOPlenty:hardSand",
            "BiomesOPlenty:driedDirt",
            // Natura: clouds and the Nether's glowshrooms
            "Natura:Cloud",
            "Natura:greenGlowshroom",
            "Natura:blueGlowshroom",
            "Natura:purpleGlowshroom",
            "Natura:bloodwood", // the Nether's bloodwood trees (not every part of them is in the ore dictionary)
            // Fether's Nether trees
            "fether:ignis_fruit",
            // Thaumcraft aura nodes
            "Thaumcraft:blockAiry",
            // our own ores
            "valiermagic:rock_crystal_ore",
            "valiermagic:aquamarine_ore",
            // the Fairy Hollow (1.8)
            "valiermagic:fairy_hollow"));
    private static final Map<Integer, Boolean> CACHE = new HashMap<>();

    public static boolean isNatural(Block b, int meta) {
        if (b == Blocks.air) return true;
        int key = Block.getIdFromBlock(b) << 16 | meta & 0xffff;
        Boolean c = CACHE.get(key);
        if (c == null) {
            c = compute(b, meta);
            CACHE.put(key, c);
        }
        return c;
    }

    private static boolean compute(Block b, int meta) {
        if (b == Blocks.farmland || b == Blocks.hay_block || b instanceof BlockCrops || b instanceof BlockStem)
            return false;
        if (b == Blocks.stone || b == Blocks.bedrock
            || b == Blocks.netherrack
            || b == Blocks.end_stone
            || b == Blocks.obsidian
            || b == Blocks.glowstone
            || b == Blocks.gravel
            || b == Blocks.hardened_clay
            || b == Blocks.stained_hardened_clay
            || b == Blocks.log
            || b == Blocks.log2
            || b == Blocks.mycelium
            || b == Blocks.coal_ore
            || b == Blocks.iron_ore
            || b == Blocks.gold_ore
            || b == Blocks.diamond_ore
            || b == Blocks.redstone_ore
            || b == Blocks.lit_redstone_ore
            || b == Blocks.lapis_ore
            || b == Blocks.emerald_ore
            || b == Blocks.quartz_ore
            || b == Blocks.web
            || b == Blocks.reeds
            || b == Blocks.cactus) return true;
        if (b == Blocks.sandstone || b == Blocks.monster_egg) return meta == 0;
        if (b instanceof net.minecraft.block.BlockLog) return true; // trees of every mod
        String name = Block.blockRegistry.getNameForObject(b);
        if (name != null && (MOD_TERRAIN.contains(name) || name.endsWith(":hive")
            || name.endsWith(":beehives")
            || name.endsWith(":nether_log"))) return true;
        Material m = b.getMaterial();
        if (m == Material.fire) return true;
        if (m == Material.water || m == Material.lava
            || m == Material.ground
            || m == Material.grass
            || m == Material.sand
            || m == Material.clay
            || m == Material.leaves
            || m == Material.plants
            || m == Material.vine
            || m == Material.snow
            || m == Material.craftedSnow
            || m == Material.ice
            || m == Material.packedIce
            || m == Material.gourd
            || m == Material.coral) return true;
        if (GT && Gt.natural(b, meta)) return true;
        Item item = Item.getItemFromBlock(b);
        if (item != null) {
            try {
                for (int id : OreDictionary.getOreIDs(new ItemStack(item, 1, meta))) {
                    String ore = OreDictionary.getOreName(id);
                    // ores, and trees whose logs don't extend vanilla's (Biomes O' Plenty, Natura)
                    if (ore.startsWith("ore") || ore.equals("logWood") || ore.equals("treeLeaves")) return true;
                }
            } catch (RuntimeException ignored) {}
        }
        return false;
    }

    /** GregTech stones (granites, marble, basalt, planet stones...) and GT ores. Only loaded with GregTech. */
    private static final class Gt {

        static boolean natural(Block b, int meta) {
            try {
                if (StoneType.findStoneType(b, meta) != null) return true;
                return OreManager.isOre(b, meta)
                    .orElse(false);
            } catch (Throwable t) {
                return false;
            }
        }
    }
}
