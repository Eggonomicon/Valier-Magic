package com.valier.magic.worldgen;

import java.util.Random;

import net.minecraft.world.World;

/**
 * Something that generates once per chunk: an ore scatter, a ruin, a flower patch. The same {@link #generate} runs for
 * new chunks (inside GregTech's world generation, or the core's own generator where GT makes no ores) and, through
 * {@link RetroGen}, for chunks that already existed. Raising {@link #version} makes retro-gen run it again in chunks
 * that
 * have an older version.
 * <p>
 * Rules for {@link #generate}:
 * <ul>
 * <li>write only inside the chunk and, if {@link #reach()} &gt; 0, inside chunks that many away (retro-gen waits until
 * they are loaded; new chunks should keep to their own chunk);</li>
 * <li>never read or write a block in a chunk that isn't loaded (use {@link WorldUtil#loaded});</li>
 * <li>use only the {@link Random} given, so the result doesn't depend on the order chunks are visited in;</li>
 * <li>structures go through {@link StructurePlacer}, which keeps them out of claims and away from player blocks.</li>
 * </ul>
 */
public abstract class Feature {

    public enum Result {
        /** Something was placed. */
        PLACED,
        /** Nothing belongs in this chunk. */
        NOTHING,
        /** Something belonged here, but a safety check said no (recorded, never retried). */
        REJECTED,
        /** Retro-gen only: needed chunks aren't loaded yet; try again later (the chunk is not marked). */
        WAIT
    }

    /** School-prefixed id, e.g. {@code embers.small_ruin}; also the key in the chunk marker. */
    public final String id;
    protected int version;

    protected Feature(String id, int version) {
        this.id = id;
        this.version = version;
    }

    public int version() {
        return version;
    }

    /** How many chunks around its own this feature may write into (0 = its own chunk only). */
    public int reach() {
        return 0;
    }

    /** Dimensions this feature belongs in (on top of the core rules: never Personal Spaces). Default: the Overworld. */
    public boolean allowedIn(World world) {
        return world.provider.dimensionId == 0;
    }

    /** Narrower filter by chunk, for features that only exist in some area (self-test features). */
    public boolean appliesTo(World world, int cx, int cz) {
        return true;
    }

    /**
     * Generates in chunk (cx, cz).
     *
     * @param retro true when the chunk already existed (retro-gen), false while it is being generated now
     */
    public abstract Result generate(World world, int cx, int cz, Random rand, boolean retro);
}
