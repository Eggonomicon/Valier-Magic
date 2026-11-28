package com.valier.magic.energy.starlight;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

/** Helpers around the starlight interfaces. Never loads a chunk. */
public final class StarlightApi {

    private StarlightApi() {}

    /**
     * The starlight store of the block next to (x, y, z) in direction {@code dir}, as seen from (x, y, z); null if that
     * chunk isn't loaded, there is no starlight tile there, or it offers nothing on that side.
     */
    public static IStarlightStorage storage(World w, int x, int y, int z, ForgeDirection dir) {
        int nx = x + dir.offsetX, ny = y + dir.offsetY, nz = z + dir.offsetZ;
        if (ny < 0 || ny > 255
            || !w.getChunkProvider()
                .chunkExists(nx >> 4, nz >> 4))
            return null;
        TileEntity te = w.getTileEntity(nx, ny, nz);
        return te instanceof IStarlightHandler ? ((IStarlightHandler) te).getStarlightStorage(dir.getOpposite()) : null;
    }

    /** Moves up to {@code max} from one store to another; returns what moved. */
    public static double transfer(IStarlightStorage from, IStarlightStorage to, double max) {
        if (from == null || to == null || max <= 0) return 0;
        double can = to.addStarlight(from.removeStarlight(max, true), true);
        if (can <= 0) return 0;
        double taken = from.removeStarlight(can, false);
        return to.addStarlight(taken, false);
    }
}
