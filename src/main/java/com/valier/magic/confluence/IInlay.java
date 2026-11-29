package com.valier.magic.confluence;

import net.minecraft.world.IBlockAccess;

/**
 * On a ring's inlay blocks (Embers' ember inlays, Sorcery's star inlays), so the ring check needs no list of block ids.
 * The ring check reads {@link #art} and {@link #grade} of each block on the band and says which grade a ring needs.
 */
public interface IInlay {

    int EMBER = 1, STAR = 2;

    /** {@link #EMBER} or {@link #STAR}; 0 if this block (metadata) is not an inlay. */
    int art(IBlockAccess w, int x, int y, int z);

    /** 1 = first grade (ring I); higher grades for the outer rings. */
    int grade(IBlockAccess w, int x, int y, int z);
}
