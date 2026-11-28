package com.valier.magic.worldgen;

import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.ChunkPosition;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import com.valier.magic.config.MagicConfig;

/**
 * Whether a structure may go in a box. All of these must hold:
 * <ol>
 * <li>no ServerUtilities claim within {@code claimRadiusChunks} of any chunk under the box;</li>
 * <li>no chunk under the box, or next to it, where players spent more than {@code maxInhabitedTicks};</li>
 * <li>the box plus {@code marginBlocks} around it holds only natural blocks ({@link NaturalBlocks}) and no tile
 * entities.</li>
 * </ol>
 * It never loads a chunk. In retro-gen an unloaded chunk means {@link Verdict#WAIT}; in a chunk being generated now,
 * the
 * neighbours that aren't loaded are new land and are skipped.
 */
public final class StructureGuard {

    private StructureGuard() {}

    public enum Verdict {
        OK,
        WAIT,
        REJECT
    }

    public static final class Result {

        public final Verdict verdict;
        public final String reason;

        Result(Verdict v, String reason) {
            this.verdict = v;
            this.reason = reason;
        }

        @Override
        public String toString() {
            return verdict + (reason == null ? "" : " (" + reason + ")");
        }
    }

    static final Result OK = new Result(Verdict.OK, null);

    /** Checks the box (inclusive block coordinates). */
    public static Result check(World w, int x0, int y0, int z0, int x1, int y1, int z1, boolean retro) {
        int cx0 = x0 >> 4, cz0 = z0 >> 4, cx1 = x1 >> 4, cz1 = z1 >> 4;
        int r = MagicConfig.structureClaimRadius;
        if (Claims.anyClaimed(w, cx0 - r, cz0 - r, cx1 + r, cz1 + r))
            return new Result(Verdict.REJECT, "claimed land nearby");

        for (int cx = cx0 - 1; cx <= cx1 + 1; cx++) for (int cz = cz0 - 1; cz <= cz1 + 1; cz++) {
            Chunk c = WorldUtil.chunkIfLoaded(w, cx, cz);
            if (c == null) {
                if (retro) return new Result(Verdict.WAIT, "chunk " + cx + "," + cz + " not loaded");
                continue;
            }
            if (c.inhabitedTime > MagicConfig.structureMaxInhabitedTicks) return new Result(
                Verdict.REJECT,
                "players spent " + c.inhabitedTime / 20 + " s in chunk " + cx + "," + cz);
        }

        int m = MagicConfig.structureMargin;
        int bx0 = x0 - m, by0 = Math.max(0, y0 - m), bz0 = z0 - m, bx1 = x1 + m, by1 = Math.min(255, y1 + m),
            bz1 = z1 + m;
        for (int cx = bx0 >> 4; cx <= bx1 >> 4; cx++) for (int cz = bz0 >> 4; cz <= bz1 >> 4; cz++) {
            Chunk c = WorldUtil.chunkIfLoaded(w, cx, cz);
            if (c == null) {
                if (retro) return new Result(Verdict.WAIT, "chunk " + cx + "," + cz + " not loaded");
                continue;
            }
            int lx0 = Math.max(bx0, cx << 4) & 15, lx1 = Math.min(bx1, (cx << 4) + 15) & 15;
            int lz0 = Math.max(bz0, cz << 4) & 15, lz1 = Math.min(bz1, (cz << 4) + 15) & 15;
            for (int lx = lx0; lx <= lx1; lx++) for (int lz = lz0; lz <= lz1; lz++) for (int y = by0; y <= by1; y++) {
                Block b = c.getBlock(lx, y, lz);
                if (!NaturalBlocks.isNatural(b, c.getBlockMetadata(lx, y, lz))) return new Result(
                    Verdict.REJECT,
                    "player block " + Block.blockRegistry
                        .getNameForObject(b) + " at " + ((cx << 4) + lx) + " " + y + " " + ((cz << 4) + lz));
            }
            @SuppressWarnings("unchecked")
            Map<ChunkPosition, TileEntity> tes = c.chunkTileEntityMap;
            for (TileEntity te : tes.values()) {
                if (te.xCoord >= bx0 && te.xCoord <= bx1
                    && te.yCoord >= by0
                    && te.yCoord <= by1
                    && te.zCoord >= bz0
                    && te.zCoord <= bz1)
                    return new Result(
                        Verdict.REJECT,
                        "tile entity " + te.getClass()
                            .getSimpleName() + " at " + te.xCoord + " " + te.yCoord + " " + te.zCoord);
            }
        }
        return OK;
    }
}
