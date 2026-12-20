package com.valier.magic.fae.genetics;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeDictionary.Type;

/**
 * A fae's haunt: the biome themes it thrives in (the design's ten traits). Each haunt holds some of the RWG2 fork's
 * themed biomes, by name, and the ordinary biomes of the matching Forge biome-dictionary types, so a player far from a
 * magical biome still has somewhere for every haunt. A Bower works out its biome's haunts once (a bit each) when it is
 * placed; a Sovereign works only where its haunt is among them. Append-only (the ordinal is saved in items).
 */
public enum Haunt {

    WILDWOOD("wildwood", true, new String[] { "Faewood", "Enchanted Grove", "Glimmerwood", "Mistwood" }, Type.FOREST,
        Type.JUNGLE, Type.CONIFEROUS, Type.LUSH, Type.SPOOKY),
    MEADOW("meadow", true, new String[] { "Bloomvale", "Sunlit Steppe", "Starfall Meadow", "Crystal Steppe" },
        Type.PLAINS, Type.SAVANNA),
    FEN("fen", true, new String[] { "Moonlit Fen", "Ley Marsh" }, Type.SWAMP, Type.RIVER, Type.WET),
    EMBER("ember", true, new String[] { "Ember Vale" }, Type.HOT, Type.NETHER, Type.MESA, Type.SANDY, Type.DESERT),
    FROST("frost", true, new String[] { "Frost Glade" }, Type.COLD, Type.SNOWY, Type.FROZEN),
    COAST("coast", true, new String[] { "Amber Coast", "Coral Shallows" }, Type.OCEAN, Type.BEACH),
    HIGHLAND("highland", true, new String[] { "Arcane Highlands", "Runestone Hills" }, Type.MOUNTAIN, Type.HILLS),
    /**
     * Every themed biome of the RWG2 fork (harmless if absent), and any biome the dictionary calls magical, spooky or
     * mushroom (GTNH's real ones).
     */
    ARCANE("arcane", false, themedList(), Type.MAGICAL, Type.SPOOKY, Type.MUSHROOM),
    /** Anywhere. */
    WANDERER("wanderer", false, new String[0]);

    public static final Haunt[] ALL = values();

    /** The RWG2 fork's sixteen themed biomes (the design's list), as their registered names. */
    static String[] themedList() {
        return new String[] { "Enchanted Grove", "Faewood", "Bloomvale", "Arcane Highlands", "Runestone Hills",
            "Starfall Meadow", "Ember Vale", "Crystal Steppe", "Glimmerwood", "Mistwood", "Moonlit Fen", "Ley Marsh",
            "Amber Coast", "Coral Shallows", "Sunlit Steppe", "Frost Glade" };
    }

    public final String key;
    public final boolean dominant;
    final Set<String> names;
    final Type[] types;

    Haunt(String key, boolean dominant, String[] names, Type... types) {
        this.key = key;
        this.dominant = dominant;
        this.names = new HashSet<>(Arrays.asList(names));
        this.types = types;
    }

    /** The themed biomes it holds, by name (NEI's species page). */
    public Set<String> biomeNames() {
        return java.util.Collections.unmodifiableSet(names);
    }

    /** The Forge biome-dictionary types it holds (NEI's species page). */
    public Type[] biomeTypes() {
        return types.clone();
    }

    public boolean holds(BiomeGenBase b) {
        if (this == WANDERER) return true;
        if (b == null) return false;
        if (names.contains(b.biomeName)) return true;
        for (Type t : types) if (BiomeDictionary.isBiomeOfType(b, t)) return true;
        return false;
    }

    /** The haunts that hold the biome, a bit each (the Bower keeps this from when it was placed). */
    public static int mask(BiomeGenBase b) {
        int m = 0;
        for (Haunt h : ALL) if (h.holds(b)) m |= 1 << h.ordinal();
        return m;
    }

    /** Whether a fae of haunt allele {@code h} thrives in a biome of haunt mask {@code mask}. */
    public static boolean thrives(int h, int mask) {
        if (h < 0 || h >= ALL.length) return false;
        return ALL[h] == WANDERER || (mask & (1 << h)) != 0;
    }

    /** Whether the biome is one of the RWG2 fork's themed (magical) biomes. */
    public static boolean themed(BiomeGenBase b) {
        return b != null && ARCANE.names.contains(b.biomeName);
    }

    /** The themed biome names (the world-gen self-test checks them against RWG2's registered biomes). */
    public static Set<String> themedNames() {
        return ARCANE.names;
    }
}
