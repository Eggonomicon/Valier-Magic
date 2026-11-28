package com.valier.magic.worldgen;

import java.util.Random;

import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;

import cpw.mods.fml.common.IWorldGenerator;
import cpw.mods.fml.common.Loader;

/**
 * Runs features for new chunks where GregTech's generator doesn't ({@link GtBridge} covers the rest). The chunk marker
 * makes sure a feature runs once even if both get to a chunk.
 */
public class MagicWorldGenerator implements IWorldGenerator {

    private static final boolean GT = Loader.isModLoaded("gregtech");

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkProvider generator,
        IChunkProvider provider) {
        if (world.isRemote || WorldUtil.isPersonalSpace(world)) return;
        if (GT && GtBridge.coversChunk(world, chunkX, chunkZ)) return;
        Features.generateNew(world, chunkX, chunkZ, false);
    }
}
