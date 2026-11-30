package com.valier.magic.confluence.athanor;

import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

/** What a recipe's condition sees of the Athanor running it. Server side; nothing here loads a chunk. */
public interface IAthanorView {

    World world();

    /** The controller. */
    int x();

    int y();

    int z();

    /** The coils' GT age (LV = 1 ... UXV = 13); 0 if the structure isn't complete. */
    int coilTier();

    /** Recipes run at once (the coil's parallels, four times that in a Grand Athanor). */
    int parallels();

    boolean grand();

    /** The Starlight Lens Hatch, or null if the Athanor has none. */
    ChunkCoordinates lensHatch();

    /** True if the lens hatch sees the sky. */
    boolean skyAboveLens();
}
