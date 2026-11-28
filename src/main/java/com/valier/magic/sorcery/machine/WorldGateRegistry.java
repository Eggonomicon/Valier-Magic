package com.valier.magic.sorcery.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

/**
 * Where the Gates of Worlds are, in every dimension, by owner and constellation (kept in the server-wide save,
 * {@value #NAME}), so a gate finds its partners in other dimensions.
 */
public final class WorldGateRegistry extends WorldSavedData {

    public static final String NAME = "valiermagic_worldgates";

    public static final class Entry {

        public final int dim, x, y, z, constellation;
        public final UUID owner;

        Entry(int dim, int x, int y, int z, UUID owner, int constellation) {
            this.dim = dim;
            this.x = x;
            this.y = y;
            this.z = z;
            this.owner = owner;
            this.constellation = constellation;
        }
    }

    final List<Entry> entries = new ArrayList<>();

    public WorldGateRegistry(String name) {
        super(name);
    }

    /** The server-wide list (the same from every dimension's world). */
    public static WorldGateRegistry of(World w) {
        WorldGateRegistry r = (WorldGateRegistry) w.mapStorage.loadData(WorldGateRegistry.class, NAME);
        if (r == null) {
            r = new WorldGateRegistry(NAME);
            w.mapStorage.setData(NAME, r);
        }
        return r;
    }

    public void put(int dim, int x, int y, int z, UUID owner, int constellation) {
        remove(dim, x, y, z);
        if (owner != null && constellation >= 0) entries.add(new Entry(dim, x, y, z, owner, constellation));
        markDirty();
    }

    public void remove(int dim, int x, int y, int z) {
        if (entries.removeIf(e -> e.dim == dim && e.x == x && e.y == y && e.z == z)) markDirty();
    }

    public List<Entry> ring(UUID owner, int constellation) {
        List<Entry> out = new ArrayList<>();
        for (Entry e : entries) if (e.owner.equals(owner) && e.constellation == constellation) out.add(e);
        return out;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        entries.clear();
        NBTTagList l = tag.getTagList("Gates", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound e = l.getCompoundTagAt(i);
            try {
                entries.add(
                    new Entry(
                        e.getInteger("D"),
                        e.getInteger("X"),
                        e.getInteger("Y"),
                        e.getInteger("Z"),
                        UUID.fromString(e.getString("Owner")),
                        e.getInteger("C")));
            } catch (IllegalArgumentException ignored) {}
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        NBTTagList l = new NBTTagList();
        for (Entry e : entries) {
            NBTTagCompound t = new NBTTagCompound();
            t.setInteger("D", e.dim);
            t.setInteger("X", e.x);
            t.setInteger("Y", e.y);
            t.setInteger("Z", e.z);
            t.setString("Owner", e.owner.toString());
            t.setInteger("C", e.constellation);
            l.appendTag(t);
        }
        tag.setTag("Gates", l);
    }
}
