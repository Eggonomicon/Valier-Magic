package com.valier.magic.confluence;

/**
 * A pool of ember, starlight and Quintessence that a circle running short may draw on (1.5): a Confluence Field's
 * stone, a Worldbridge partner, a team's Confluence Engine. Sorcery's starlight devices draw on an Engine through this
 * too ({@code EngineRegistry.poolFor}).
 */
public interface IConfluencePool {

    double poolEmber();

    double poolStarlight();

    int poolQuint();

    /** Takes all of it or nothing. */
    boolean takePool(double ember, double starlight, int quintMb, boolean simulate);
}
