package com.valier.magic.worldgen;

import java.util.Random;

import net.minecraft.world.World;

import com.valier.magic.ValierMagic;

/**
 * The one way structures are placed: candidate chunks come from {@link #isCandidate} (one seeded chunk per region),
 * each
 * candidate is decided once ({@link StructureRecords}), and {@link StructureGuard} must say OK first.
 */
public final class StructurePlacer {

    private StructurePlacer() {}

    /** What a structure does once it is allowed: build the blocks (inside loaded chunks only). */
    public interface Builder {

        void build(World w);
    }

    /**
     * True when (cx, cz) is the one candidate chunk of its {@code regionSize}x{@code regionSize}-chunk region for this
     * feature and the region's roll ({@code chance}) passed. The candidate stays {@code edge} chunks inside the
     * region's
     * border, so two structures of the same kind are at least 2*edge chunks apart.
     */
    public static boolean isCandidate(World w, String featureId, int cx, int cz, int regionSize, int edge,
        double chance) {
        int rx = Math.floorDiv(cx, regionSize), rz = Math.floorDiv(cz, regionSize);
        Random r = WorldUtil.random(w, rx, rz, featureId + "#region");
        if (r.nextDouble() >= chance) return false;
        int span = Math.max(1, regionSize - 2 * edge);
        int ox = edge + r.nextInt(span), oz = edge + r.nextInt(span);
        return cx == rx * regionSize + ox && cz == rz * regionSize + oz;
    }

    /**
     * Decides the candidate in chunk (cx, cz) for a structure occupying the box: {@code PLACED}, {@code REJECTED}
     * (recorded, never retried), {@code WAIT} (retro-gen: a needed chunk isn't loaded) or {@code NOTHING} (decided
     * before).
     */
    public static Feature.Result place(World w, String featureId, int cx, int cz, int x0, int y0, int z0, int x1,
        int y1, int z1, boolean retro, Builder builder) {
        StructureRecords recs = StructureRecords.get(w);
        if (recs.decided(featureId, cx, cz)) return Feature.Result.NOTHING;
        StructureGuard.Result g = StructureGuard.check(w, x0, y0, z0, x1, y1, z1, retro);
        if (g.verdict == StructureGuard.Verdict.WAIT) return Feature.Result.WAIT;
        int mx = (x0 + x1) / 2, my = (y0 + y1) / 2, mz = (z0 + z1) / 2;
        if (g.verdict == StructureGuard.Verdict.REJECT) {
            recs.record(featureId, cx, cz, StructureRecords.REJECTED, mx, my, mz, g.reason);
            ValierMagic.LOG
                .info("{} not placed in dim {} chunk {},{}: {}", featureId, w.provider.dimensionId, cx, cz, g.reason);
            return Feature.Result.REJECTED;
        }
        builder.build(w);
        recs.record(featureId, cx, cz, StructureRecords.PLACED, mx, my, mz, retro ? "retro-gen" : "new chunk");
        ValierMagic.LOG.info(
            "{} placed in dim {} at {} {} {} ({})",
            featureId,
            w.provider.dimensionId,
            mx,
            my,
            mz,
            retro ? "retro-gen" : "new chunk");
        return Feature.Result.PLACED;
    }
}
