package com.valier.magic.worldgen;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

/**
 * What {@link RetroSweep} has done, kept with the Overworld's saved data ({@code data/valiermagic_sweep.dat}): which
 * dimensions are queued, and per dimension where the sweep is (region and tile) and what it found. A restart resumes
 * from here.
 */
public class SweepData extends WorldSavedData {

    public static final String NAME = "valiermagic_sweep";

    public static final int IDLE = 0, QUEUED = 1, RUNNING = 2, DONE = 3, STOPPED = 4;
    static final String[] STATE_NAMES = { "not swept", "queued", "running", "done", "stopped" };

    /** One dimension's sweep. */
    public static final class Dim {

        public int state = IDLE;
        /** Cursor: the region (rx, rz) being worked and the tile in it. {@link #started} false: from the first. */
        public boolean started;
        public int rx, rz, tile;
        /** Chunks on disk (from the region headers; 0 until counted). */
        public long total;
        /** Chunks looked at (on disk, in finished tiles), those that still needed a feature, those finished now. */
        public long examined, needed, worked, waiting, timedOut, notPopulated, loads;
        /** Feature decisions in the swept chunks: placed, refused by the guards, nothing to place. */
        public long placed, rejected, empty;
        /** Running time in ms, and when it started and finished. */
        public long activeMs, startedAt, finishedAt;
        /** The features and versions it was swept for; a change makes a done dimension due again. */
        public String signature = "";
        public final Map<String, long[]> perFeature = new TreeMap<>(); // id -> {placed, rejected}

        void resetPass() {
            started = false;
            rx = rz = tile = 0;
            examined = needed = worked = waiting = timedOut = notPopulated = loads = placed = rejected = empty = 0;
            activeMs = 0;
            startedAt = System.currentTimeMillis();
            finishedAt = 0;
            perFeature.clear();
        }

        public String stateName() {
            return STATE_NAMES[Math.max(0, Math.min(STATE_NAMES.length - 1, state))];
        }
    }

    public final Map<Integer, Dim> dims = new TreeMap<>();
    public final List<Integer> queue = new ArrayList<>();
    public boolean running, paused;
    /** An op stopped it: the automatic start leaves it alone until an op starts it again. */
    public boolean stoppedByOp;

    public SweepData(String name) {
        super(name);
    }

    public static SweepData get(World overworld) {
        SweepData d = (SweepData) overworld.mapStorage.loadData(SweepData.class, NAME);
        if (d == null) {
            d = new SweepData(NAME);
            overworld.mapStorage.setData(NAME, d);
        }
        return d;
    }

    public Dim dim(int id) {
        return dims.computeIfAbsent(id, k -> new Dim());
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        dims.clear();
        queue.clear();
        running = tag.getBoolean("Running");
        paused = tag.getBoolean("Paused");
        stoppedByOp = tag.getBoolean("StoppedByOp");
        for (int q : tag.getIntArray("Queue")) queue.add(q);
        NBTTagList l = tag.getTagList("Dims", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound t = l.getCompoundTagAt(i);
            Dim d = dim(t.getInteger("Dim"));
            d.state = t.getInteger("State");
            d.started = t.getBoolean("Started");
            d.rx = t.getInteger("RX");
            d.rz = t.getInteger("RZ");
            d.tile = t.getInteger("Tile");
            d.total = t.getLong("Total");
            d.examined = t.getLong("Examined");
            d.needed = t.getLong("Needed");
            d.worked = t.getLong("Worked");
            d.waiting = t.getLong("Waiting");
            d.timedOut = t.getLong("TimedOut");
            d.notPopulated = t.getLong("NotPopulated");
            d.loads = t.getLong("Loads");
            d.placed = t.getLong("Placed");
            d.rejected = t.getLong("Rejected");
            d.empty = t.getLong("Empty");
            d.activeMs = t.getLong("ActiveMs");
            d.startedAt = t.getLong("StartedAt");
            d.finishedAt = t.getLong("FinishedAt");
            d.signature = t.getString("Signature");
            NBTTagCompound pf = t.getCompoundTag("PerFeature");
            for (Object k : pf.func_150296_c()) {
                int[] v = pf.getIntArray((String) k);
                if (v.length == 2) d.perFeature.put((String) k, new long[] { v[0], v[1] });
            }
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        tag.setBoolean("Running", running);
        tag.setBoolean("Paused", paused);
        tag.setBoolean("StoppedByOp", stoppedByOp);
        int[] q = new int[queue.size()];
        for (int i = 0; i < q.length; i++) q[i] = queue.get(i);
        tag.setIntArray("Queue", q);
        NBTTagList l = new NBTTagList();
        for (Map.Entry<Integer, Dim> e : dims.entrySet()) {
            Dim d = e.getValue();
            NBTTagCompound t = new NBTTagCompound();
            t.setInteger("Dim", e.getKey());
            t.setInteger("State", d.state);
            t.setBoolean("Started", d.started);
            t.setInteger("RX", d.rx);
            t.setInteger("RZ", d.rz);
            t.setInteger("Tile", d.tile);
            t.setLong("Total", d.total);
            t.setLong("Examined", d.examined);
            t.setLong("Needed", d.needed);
            t.setLong("Worked", d.worked);
            t.setLong("Waiting", d.waiting);
            t.setLong("TimedOut", d.timedOut);
            t.setLong("NotPopulated", d.notPopulated);
            t.setLong("Loads", d.loads);
            t.setLong("Placed", d.placed);
            t.setLong("Rejected", d.rejected);
            t.setLong("Empty", d.empty);
            t.setLong("ActiveMs", d.activeMs);
            t.setLong("StartedAt", d.startedAt);
            t.setLong("FinishedAt", d.finishedAt);
            t.setString("Signature", d.signature);
            NBTTagCompound pf = new NBTTagCompound();
            for (Map.Entry<String, long[]> f : d.perFeature.entrySet())
                pf.setIntArray(f.getKey(), new int[] { (int) f.getValue()[0], (int) f.getValue()[1] });
            t.setTag("PerFeature", pf);
            l.appendTag(t);
        }
        tag.setTag("Dims", l);
    }

    /** For status lines. */
    static Map<String, long[]> copy(Map<String, long[]> m) {
        Map<String, long[]> out = new LinkedHashMap<>();
        for (Map.Entry<String, long[]> e : m.entrySet()) out.put(
            e.getKey(),
            e.getValue()
                .clone());
        return out;
    }
}
