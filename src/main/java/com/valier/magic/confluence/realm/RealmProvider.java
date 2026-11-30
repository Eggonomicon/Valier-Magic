package com.valier.magic.confluence.realm;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraft.world.biome.WorldChunkManagerHell;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Confluence Realm (1.5): one shared dimension of floating isles under a sky that is always midnight (Sorcery
 * draws it with every constellation up). No weather, no respawning here (you wake at home), no natural creatures. It
 * loads only while someone is in it: with nobody there and no forced chunks, Forge unloads it.
 */
public class RealmProvider extends WorldProvider {

    /** True in the Confluence Realm (Sorcery's sky and starlight read this). */
    public static boolean isRealm(World w) {
        return w != null && w.provider instanceof RealmProvider;
    }

    @Override
    public void registerWorldChunkManager() {
        worldChunkMgr = new WorldChunkManagerHell(BiomeGenBase.sky, 0f);
        dimensionId = Realm.dimension;
        hasNoSky = false;
    }

    @Override
    public IChunkProvider createChunkGenerator() {
        return new RealmChunkProvider(worldObj);
    }

    @Override
    public String getDimensionName() {
        return "Confluence Realm";
    }

    @Override
    public String getSaveFolder() {
        return "VALIER_REALM";
    }

    /** Always midnight. */
    @Override
    public float calculateCelestialAngle(long time, float partial) {
        return 0.5f;
    }

    @Override
    public boolean isDaytime() {
        return false;
    }

    @Override
    public boolean canRespawnHere() {
        return false;
    }

    @Override
    public int getRespawnDimension(EntityPlayerMP p) {
        return 0;
    }

    @Override
    public boolean canCoordinateBeSpawn(int x, int z) {
        return false;
    }

    @Override
    public ChunkCoordinates getEntrancePortalLocation() {
        int[] a = RealmLayout.arrival();
        return new ChunkCoordinates(a[0], a[1], a[2]);
    }

    @Override
    public ChunkCoordinates getSpawnPoint() {
        return getEntrancePortalLocation();
    }

    @Override
    public int getAverageGroundLevel() {
        return RealmLayout.GATE.top;
    }

    @Override
    public boolean canDoLightning(Chunk chunk) {
        return false;
    }

    @Override
    public boolean canDoRainSnowIce(Chunk chunk) {
        return false;
    }

    @Override
    public void updateWeather() {
        worldObj.getWorldInfo()
            .setRaining(false);
        worldObj.getWorldInfo()
            .setThundering(false);
        worldObj.rainingStrength = worldObj.prevRainingStrength = 0;
        worldObj.thunderingStrength = worldObj.prevThunderingStrength = 0;
    }

    @Override
    public boolean canBlockFreeze(int x, int y, int z, boolean byWater) {
        return false;
    }

    @Override
    public double getHorizon() {
        return 0;
    }

    @Override
    public boolean getWorldHasVoidParticles() {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public float getCloudHeight() {
        return -64f; // below the floor: no clouds in the realm's sky
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean isSkyColored() {
        return true;
    }
}
