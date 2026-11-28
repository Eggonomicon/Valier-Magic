package com.valier.magic.worldgen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

/**
 * Every structure candidate decided in a dimension ({@code data/valiermagic_structures.dat} in its folder): placed or
 * rejected, with where and why. A rejected candidate is never tried again, so a ruin can't turn up after the players
 * who
 * blocked it leave.
 */
public class StructureRecords extends WorldSavedData {

    public static final String NAME = "valiermagic_structures";

    public static final byte PLACED = 1, REJECTED = 2;

    public static final class Rec {

        public final String feature;
        public final int cx, cz, x, y, z;
        public final byte state;
        public final String reason;
        public final long time;

        Rec(String feature, int cx, int cz, byte state, int x, int y, int z, String reason, long time) {
            this.feature = feature;
            this.cx = cx;
            this.cz = cz;
            this.state = state;
            this.x = x;
            this.y = y;
            this.z = z;
            this.reason = reason;
            this.time = time;
        }
    }

    private final Map<String, Rec> recs = new LinkedHashMap<>();

    public StructureRecords(String name) {
        super(name);
    }

    public static StructureRecords get(World w) {
        StructureRecords r = (StructureRecords) w.perWorldStorage.loadData(StructureRecords.class, NAME);
        if (r == null) {
            r = new StructureRecords(NAME);
            w.perWorldStorage.setData(NAME, r);
        }
        return r;
    }

    private static String k(String feature, int cx, int cz) {
        return feature + "|" + cx + "|" + cz;
    }

    public Rec find(String feature, int cx, int cz) {
        return recs.get(k(feature, cx, cz));
    }

    public boolean decided(String feature, int cx, int cz) {
        return recs.containsKey(k(feature, cx, cz));
    }

    public void record(String feature, int cx, int cz, byte state, int x, int y, int z, String reason) {
        recs.put(k(feature, cx, cz), new Rec(feature, cx, cz, state, x, y, z, reason, System.currentTimeMillis()));
        markDirty();
    }

    /** Self-tests only. */
    public void forget(String feature, int cx, int cz) {
        if (recs.remove(k(feature, cx, cz)) != null) markDirty();
    }

    public List<Rec> all() {
        return new ArrayList<>(recs.values());
    }

    public int count(String feature, byte state) {
        int n = 0;
        for (Rec r : recs.values()) if (r.state == state && (feature == null || r.feature.equals(feature))) n++;
        return n;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        recs.clear();
        NBTTagList list = tag.getTagList("Recs", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound t = list.getCompoundTagAt(i);
            Rec r = new Rec(
                t.getString("F"),
                t.getInteger("CX"),
                t.getInteger("CZ"),
                t.getByte("S"),
                t.getInteger("X"),
                t.getInteger("Y"),
                t.getInteger("Z"),
                t.getString("Why"),
                t.getLong("T"));
            recs.put(k(r.feature, r.cx, r.cz), r);
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (Rec r : recs.values()) {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("F", r.feature);
            t.setInteger("CX", r.cx);
            t.setInteger("CZ", r.cz);
            t.setByte("S", r.state);
            t.setInteger("X", r.x);
            t.setInteger("Y", r.y);
            t.setInteger("Z", r.z);
            if (r.reason != null) t.setString("Why", r.reason);
            t.setLong("T", r.time);
            list.appendTag(t);
        }
        tag.setTag("Recs", list);
    }

    public static List<String> describeAll() {
        List<String> lines = new ArrayList<>();
        for (WorldServer w : DimensionManager.getWorlds()) {
            StructureRecords r = get(w);
            if (r.recs.isEmpty()) continue;
            lines.add(
                "dim " + w.provider.dimensionId
                    + ": "
                    + r.count(null, PLACED)
                    + " structures placed, "
                    + r.count(null, REJECTED)
                    + " candidates rejected");
            int shown = 0;
            List<Rec> all = r.all();
            for (int i = all.size() - 1; i >= 0 && shown < 10; i--, shown++) {
                Rec x = all.get(i);
                lines.add(
                    "  " + x.feature
                        + (x.state == PLACED ? " placed at " + x.x + " " + x.y + " " + x.z
                            : " rejected in chunk " + x.cx + "," + x.cz + ": " + x.reason));
            }
        }
        if (lines.isEmpty()) lines.add("No Valier Magic structures decided yet.");
        return lines;
    }
}
