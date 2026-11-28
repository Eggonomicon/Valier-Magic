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
 * Natural: air, liquids, vanilla and GregTech stones and ores (and any block with an {@code ore*} name), dirt, grass,
 * sand, gravel, clay, snow, ice, logs, leaves, plants (not crops), netherrack, end stone, obsidian, glowstone,
 * mycelium,
 * hardened clay. Not natural: anything else, e.g. planks, cobblestone, bricks, glass, torches, rails, farmland.
 */
public final class NaturalBlocks {

    private NaturalBlocks() {}

    private static final boolean GT = Loader.isModLoaded("gregtech");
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
        Material m = b.getMaterial();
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
                    if (OreDictionary.getOreName(id)
                        .startsWith("ore")) return true;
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
