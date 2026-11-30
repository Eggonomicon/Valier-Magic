package com.valier.magic.confluence.automata;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

/** What a spirit job sees of its lantern. Server side, from the lantern's scheduler worker. */
public interface ILanternView {

    World world();

    int x();

    int y();

    int z();

    /** The lantern's reach in blocks (5 at MV ... 65 from UHV). */
    int radius();

    /** The lantern's age (MV = 2 ...). */
    int age();

    UUID owner();

    /** A fake player acting as the owner, for block changes and anything that checks who acts. */
    EntityPlayer asOwner();

    /**
     * A cursor over the lantern's reach, kept between wakes: the next position to look at, as {dx, dy, dz} from the
     * lantern, walking the cube row by row (jobs look at most 64 a wake).
     */
    int[] nextCursor();

    /** Takes ember, starlight and Quintessence (mB) from the lantern's buffers, all or nothing. */
    boolean take(double ember, double starlight, int quintMb, boolean simulate);

    /** The job's own data, saved with the lantern. */
    NBTTagCompound data();
}
