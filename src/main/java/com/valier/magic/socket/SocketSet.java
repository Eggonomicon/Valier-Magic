package com.valier.magic.socket;

/**
 * A set bonus: when every listed socketable type is socketed in one host, the set's own effect runs too, with the
 * average power of its members. Sets are data, so each school adds its own and hybrid sets name types from both (e.g.
 * Hearthfire = {@code embers.superheater} + {@code embers.kindled_crystal}). Lang key of the name:
 * {@code valiermagic.socket.set.<id>}.
 */
public final class SocketSet {

    public final String id;
    public final String[] typeIds;
    public final SocketEffect bonus;

    public SocketSet(String id, SocketEffect bonus, String... typeIds) {
        if (typeIds.length < 2) throw new IllegalArgumentException("a set needs two or more types: " + id);
        this.id = id;
        this.bonus = bonus;
        this.typeIds = typeIds.clone();
    }

    public String nameKey() {
        return "valiermagic.socket.set." + id;
    }
}
