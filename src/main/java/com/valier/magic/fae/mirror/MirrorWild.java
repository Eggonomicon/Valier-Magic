package com.valier.magic.fae.mirror;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import forestry.api.apiculture.IAlleleBeeSpecies;
import forestry.api.core.EnumHumidity;
import forestry.api.core.EnumTemperature;

/**
 * Mirrored fairies in the wild: the root species (those no mutation makes: the bee mods' hive, loot and village bees)
 * whose climate is the place's own. A Fairy Hollow may free a pair of them besides its own fairies, and a wild fairy
 * caught with a net may turn out to be one ({@link MirrorConfig#hollowChance}, {@link MirrorConfig#wildChance}).
 * Lists are worked out once per climate.
 */
public final class MirrorWild {

    private MirrorWild() {}

    private static final java.util.Map<String, List<IAlleleBeeSpecies>> BY_CLIMATE = new java.util.HashMap<>();

    /** The root species living in this climate (not secret ones), or an empty list. */
    public static List<IAlleleBeeSpecies> roots(EnumTemperature t, EnumHumidity h) {
        String k = t + "/" + h;
        List<IAlleleBeeSpecies> l = BY_CLIMATE.get(k);
        if (l != null) return l;
        l = new ArrayList<>();
        for (IAlleleBeeSpecies s : MirrorFairies.species()) {
            if (!MirrorFairies.isRoot(s) || s.isSecret()) continue;
            if (s.getTemperature() == t && s.getHumidity() == h) l.add(s);
        }
        BY_CLIMATE.put(k, l);
        return l;
    }

    public static List<IAlleleBeeSpecies> rootsAt(World w, int x, int y, int z) {
        BiomeGenBase b = w.getBiomeGenForCoords(x, z);
        if (b == null) return new ArrayList<>();
        EnumTemperature t = b == BiomeGenBase.hell ? EnumTemperature.HELLISH : EnumTemperature.getFromBiome(b, x, y, z);
        return roots(t, EnumHumidity.getFromValue(b.rainfall));
    }

    /** A pure-bred fairy of a root species living here, of {@code caste}, or null when none lives here. */
    public static ItemStack at(World w, int x, int y, int z, int caste, Random r) {
        List<IAlleleBeeSpecies> l = rootsAt(w, x, y, z);
        if (l.isEmpty()) return null;
        return MirrorFairies.pure(l.get(r.nextInt(l.size())), caste);
    }

    /**
     * What a Fairy Hollow frees besides its own fairies: sometimes an Heir and a Sprite of a root species living here.
     */
    public static List<ItemStack> hollowExtra(World w, int x, int y, int z, Random r) {
        List<ItemStack> out = new ArrayList<>();
        if (!Mirror.available() || r.nextDouble() >= MirrorConfig.hollowChance) return out;
        List<IAlleleBeeSpecies> l = rootsAt(w, x, y, z);
        if (l.isEmpty()) return out;
        IAlleleBeeSpecies s = l.get(r.nextInt(l.size()));
        ItemStack h = MirrorFairies.pure(s, MirrorFairies.HEIR), d = MirrorFairies.pure(s, MirrorFairies.SPRITE);
        if (h != null) out.add(h);
        if (d != null) out.add(d);
        return out;
    }
}
