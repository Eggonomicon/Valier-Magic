package com.valier.magic.embers.tile;

/**
 * Something the Tinker's Hammer aims at a packet target: an emitter, a relay, a beam splitter. The hammer remembers a
 * target (right-click it), then links a source to it (right-click the source).
 */
public interface IEmberLinkSource {

    /** Aims this source at x, y, z; false if it refuses (itself). */
    boolean link(int x, int y, int z);
}
