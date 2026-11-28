package com.valier.magic.embers.entity;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.EmbersModule;

import cpw.mods.fml.common.registry.EntityRegistry;

/** Entity registration and the Ancient Golem's natural spawns. */
public final class EmbersEntities {

    private EmbersEntities() {}

    public static void register() {
        EntityRegistry.registerModEntity(
            EntityEmberPacket.class,
            "ember_packet",
            0,
            com.valier.magic.ValierMagic.instance,
            64,
            1,
            true);
        EntityRegistry.registerModEntity(
            EntityAncientGolem.class,
            "ancient_golem",
            1,
            com.valier.magic.ValierMagic.instance,
            80,
            3,
            true);
        EntityRegistry.registerModEntity(
            EntityEmberBolt.class,
            "ember_bolt",
            2,
            com.valier.magic.ValierMagic.instance,
            64,
            1,
            true);
    }

    /** Embers: cold, dry, snowy, hot and ocean biomes. Weight from config (0 = golems only at ruins). */
    public static void spawns() {
        if (EmbersConfig.golemSpawnWeight <= 0) return;
        List<BiomeGenBase> biomes = new ArrayList<>();
        for (BiomeGenBase b : BiomeGenBase.getBiomeGenArray()) {
            if (b == null || BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.NETHER)
                || BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.END)
                || BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.MUSHROOM)) continue;
            if (BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.COLD)
                || BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.SANDY)
                || BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.SNOWY)
                || BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.HOT)
                || BiomeDictionary.isBiomeOfType(b, BiomeDictionary.Type.OCEAN)) biomes.add(b);
        }
        EntityRegistry.addSpawn(
            EntityAncientGolem.class,
            EmbersConfig.golemSpawnWeight,
            1,
            1,
            EnumCreatureType.monster,
            biomes.toArray(new BiomeGenBase[0]));
        EmbersModule.LOG
            .info("Ancient Golems spawn in {} biomes (weight {})", biomes.size(), EmbersConfig.golemSpawnWeight);
    }
}
