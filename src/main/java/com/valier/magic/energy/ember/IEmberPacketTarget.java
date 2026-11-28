package com.valier.magic.energy.ember;

/**
 * A tile entity that ember packets (the glowing sparks emitters fire) can be aimed at: receptors, relays, beam
 * splitters, and later the ember-starlight converter.
 */
public interface IEmberPacketTarget {

    /** A packet arrived with {@code amount}; returns how much was taken (the rest is lost, as in Embers). */
    double receivePacket(double amount);

    /** Whether it would take a packet now (receptors refuse when nearly full). */
    boolean wantsPacket();
}
