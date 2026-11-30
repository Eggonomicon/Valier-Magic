package com.valier.magic.sorcery.sky;

import java.security.MessageDigest;

import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;

import com.valier.magic.sorcery.SorceryConfig;

/**
 * Which dimensions have a starry sky, how strong it is there, and each one's sky seed. Kinds found on their own: the
 * Overworld, Personal Space dimensions, and Galacticraft/GalaxySpace planets, moons and stations. Any other dimension
 * only by id in the config.
 */
public final class SkyDims {

    private SkyDims() {}

    static final String PERSONAL_SPACE = "me.eigenraven.personalspace.world.PersonalWorldProvider";
    static final String GC_WORLD = "micdoodle8.mods.galacticraft.api.world.IGalacticraftWorldProvider";

    public static boolean isStarlit(WorldProvider p) {
        if (p == null) return false;
        if (isRealm(p)) return true; // the Confluence Realm (1.5): always night, every constellation up
        int dim = p.dimensionId;
        if (SorceryConfig.darkDims.contains(dim)) return false;
        if (dim == 0 || SorceryConfig.starlitDims.contains(dim)) return true;
        if (isPersonalSpace(p)) return SorceryConfig.personalSpaceStarlit;
        if (isSpace(p)) return SorceryConfig.spaceStarlit;
        return false;
    }

    /** Starlight there, times the Overworld's. */
    public static double factor(WorldProvider p) {
        if (isRealm(p)) return SorceryConfig.realmFactor;
        return isSpace(p) ? SorceryConfig.spaceFactor : 1.0;
    }

    /** The Confluence Realm (1.5, Embers' dimension). */
    public static boolean isRealm(WorldProvider p) {
        return p instanceof com.valier.magic.confluence.realm.RealmProvider;
    }

    public static boolean isPersonalSpace(WorldProvider p) {
        return p != null && isA(p.getClass(), PERSONAL_SPACE);
    }

    /** Whether a provider class (by name) would count as Personal Space; false if it isn't loaded. */
    public static boolean isPersonalSpaceClass(String className) {
        try {
            return isA(Class.forName(className), PERSONAL_SPACE) && SorceryConfig.personalSpaceStarlit;
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isSpace(WorldProvider p) {
        return p != null && isA(p.getClass(), GC_WORLD);
    }

    /** Whether the class, a superclass or an interface of either has that name (no hard dependency on the mods). */
    static boolean isA(Class<?> c, String name) {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            if (k.getName()
                .equals(name)) return true;
            for (Class<?> i : k.getInterfaces()) if (isA(i, name)) return true;
        }
        return false;
    }

    /**
     * The sky seed of a world: the first 8 bytes of SHA-256 over its seed and dimension. Clients get this instead of
     * the
     * world seed, which would tell them where every structure and ore vein is.
     */
    public static long skySeed(World world) {
        return skySeed(world.getSeed(), world.provider.dimensionId);
    }

    public static long skySeed(long worldSeed, int dim) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] h = md.digest(("valiermagic:sorcery/" + worldSeed + ":" + dim).getBytes("UTF-8"));
            long v = 0;
            for (int i = 0; i < 8; i++) v = v << 8 | (h[i] & 0xFF);
            return v;
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
