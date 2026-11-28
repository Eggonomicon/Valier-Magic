package com.valier.magic.sorcery.machine;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

/**
 * Where a world's Astral Gateways are, by owner and constellation, so a gateway finds its partners even when they sit
 * in
 * unloaded chunks. Kept in the world's save ({@value #NAME}).
 */
public final class GatewayRegistry extends WorldSavedData {

    public static final String NAME = "valiermagic_gateways";

    public static final class Entry {

        public final int x, y, z;
        public final UUID owner;
        public final int constellation;

        Entry(int x, int y, int z, UUID owner, int constellation) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.owner = owner;
            this.constellation = constellation;
        }
    }

    final List<Entry> entries = new ArrayList<>();

    public GatewayRegistry(String name) {
        super(name);
    }

    public static GatewayRegistry of(World w) {
        GatewayRegistry r = (GatewayRegistry) w.perWorldStorage.loadData(GatewayRegistry.class, NAME);
        if (r == null) {
            r = new GatewayRegistry(NAME);
            w.perWorldStorage.setData(NAME, r);
        }
        return r;
    }

    /** Records (or updates) the gateway at (x, y, z). */
    public void put(int x, int y, int z, UUID owner, int constellation) {
        remove(x, y, z);
        if (owner != null && constellation >= 0) entries.add(new Entry(x, y, z, owner, constellation));
        markDirty();
    }

    public void remove(int x, int y, int z) {
        if (entries.removeIf(e -> e.x == x && e.y == y && e.z == z)) markDirty();
    }

    /**
     * The gateways linked with the one at (x, y, z): same owner and constellation, in placing order, itself included.
     */
    public List<Entry> ring(UUID owner, int constellation) {
        List<Entry> out = new ArrayList<>();
        for (Entry e : entries) if (e.owner.equals(owner) && e.constellation == constellation) out.add(e);
        return out;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        entries.clear();
        NBTTagList l = tag.getTagList("Gateways", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound e = l.getCompoundTagAt(i);
            try {
                entries.add(
                    new Entry(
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
            t.setInteger("X", e.x);
            t.setInteger("Y", e.y);
            t.setInteger("Z", e.z);
            t.setString("Owner", e.owner.toString());
            t.setInteger("C", e.constellation);
            l.appendTag(t);
        }
        tag.setTag("Gateways", l);
    }
}
