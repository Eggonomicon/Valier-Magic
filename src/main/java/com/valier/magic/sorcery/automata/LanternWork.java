package com.valier.magic.sorcery.automata;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;

/**
 * What a star-led spirit job needs from its Spirit Lantern (1.4). Embers' {@code confluence.automata.ILanternView} is
 * the lantern's real face; {@link StarJobs} talks to this small view of it so the job logic stays the same whichever
 * way
 * the lantern grows (and so the jobs can be tested on their own).
 */
public interface LanternWork {

    World world();

    int x();

    int y();

    int z();

    /** Blocks worked around the lantern (5 at MV up to 65 from UHV). */
    int radius();

    /** The lantern's age (GT tier: 2 = MV). */
    int age();

    /**
     * Acts for the lantern's owner: claims and protection checks ({@code ConfluenceForces.mayChange}, {@code mayHarm})
     * and breeding go through it. A fake player named for the owner.
     */
    EntityPlayer actor();

    /**
     * Takes ember, starlight and Quintessence from the lantern's buffer; with {@code simulate}, only says if it has
     * them.
     */
    boolean take(double ember, double star, int quintMb, boolean simulate);

    /** The job's own data, saved with the lantern (the walk's cursor, Quintessence owed). */
    net.minecraft.nbt.NBTTagCompound data();

    /**
     * The tile entities in reach, one chunk of it a call (Embers' {@code ILanternView.nextTiles}): how jobs find
     * inventories and machines without walking blocks.
     */
    java.util.List<net.minecraft.tileentity.TileEntity> nextTiles();

    /** An identity for per-lantern working state (a cursor, found inventories); the lantern itself. */
    Object key();
}
