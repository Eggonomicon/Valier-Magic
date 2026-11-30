package com.valier.magic.confluence.automata;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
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

    /**
     * The tile entities in reach, one chunk a call: the chunks the reach overlaps, in turn (an unloaded chunk gives
     * none). For jobs that look for machines, tanks or inventories; much faster than walking blocks, an UHV lantern
     * sees its whole reach in 81 calls.
     */
    default List<TileEntity> nextTiles() {
        int r = radius(), x = x(), y = y(), z = z();
        int cx0 = (x - r) >> 4, cx1 = (x + r) >> 4, cz0 = (z - r) >> 4, cz1 = (z + r) >> 4;
        int wide = cx1 - cx0 + 1, n = wide * (cz1 - cz0 + 1);
        NBTTagCompound d = data();
        int i = Math.floorMod(d.getInteger("TileCursor"), n);
        d.setInteger("TileCursor", (i + 1) % n);
        int cx = cx0 + i % wide, cz = cz0 + i / wide;
        List<TileEntity> out = new ArrayList<>();
        World w = world();
        if (!w.getChunkProvider()
            .chunkExists(cx, cz)) return out;
        for (Object o : w.getChunkFromChunkCoords(cx, cz).chunkTileEntityMap.values()) {
            TileEntity te = (TileEntity) o;
            if (te.isInvalid() || Math.abs(te.xCoord - x) > r
                || Math.abs(te.yCoord - y) > r
                || Math.abs(te.zCoord - z) > r) continue;
            out.add(te);
        }
        return out;
    }

    /** Takes ember, starlight and Quintessence (mB) from the lantern's buffers, all or nothing. */
    boolean take(double ember, double starlight, int quintMb, boolean simulate);

    /** The job's own data, saved with the lantern. */
    NBTTagCompound data();
}
