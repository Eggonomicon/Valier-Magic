package com.valier.magic.sorcery.machine;

import net.minecraft.tileentity.TileEntity;

/**
 * The Starlight Relay (IV): gathers nothing itself; whatever a collector (or anything else) gives it, it shares with
 * the
 * starlight users in its own reach, collectors and other relays excepted.
 */
public class TileStarlightRelay extends TileStarlightNode {

    public static final double CAPACITY = 8000;

    public TileStarlightRelay() {
        super(CAPACITY);
    }

    @Override
    public String costPart() {
        return "sorcery.relay";
    }

    @Override
    protected void gather(int ticks) {}

    @Override
    protected boolean feeds(TileEntity te) {
        return !(te instanceof TileStarlightNode);
    }

    /** Relays sleep while empty (woken when starlight arrives). */
    @Override
    public int work(long now) {
        if (store.getStarlight() <= 0) return com.valier.magic.perf.MagicScheduler.SLEEP;
        return super.work(now);
    }
}
