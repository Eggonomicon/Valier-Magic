package com.valier.magic.embers.uiv;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.storage.MapStorage;
import net.minecraftforge.common.DimensionManager;

/**
 * The Ember Lattice's pools (UIV), the way GregTech's wireless EU keeps a player's power: one pool of ember per owner
 * (a GT team's leader, else the player), kept in the overworld's saved data
 * ({@code data/valiermagic_ember_lattice.dat}),
 * so a Lattice Node in any dimension puts ember in or takes it out of the same pool. Each pool holds at most
 * {@code latticePoolCapacity}; {@code latticeLoss} of what goes in is lost on the way. Nodes cap what they move a
 * second
 * themselves.
 * <p>
 * Thread-safe: every read and change holds this object's lock (the save runs under it too). It never loads a chunk or a
 * world: it is only data. Drawing nodes that found their pool empty wait in it ({@link #waitForEmber}) and depositing
 * nodes that found it full wait for room ({@link #waitForRoom}); the node that changes the pool wakes them (on the
 * server thread, through {@link #takeWaiters}).
 */
public class LatticeData extends WorldSavedData {

    public static final String NAME = "valiermagic_ember_lattice";

    private final Map<UUID, Double> pools = new HashMap<>();
    /** Ember lost on the way in, all owners (self-tests, WAILA when sneaking). */
    private double lost;
    private final Map<UUID, Set<TileLatticeNode>> wantEmber = new HashMap<>(), wantRoom = new HashMap<>();

    public LatticeData(String name) {
        super(name);
    }

    // ---- the overworld's copy

    private static LatticeData cached;
    private static MapStorage cachedFrom;

    /**
     * The pools of this server (from the overworld's storage, which every dimension shares), or null with no overworld
     * (a player's computer).
     */
    public static synchronized LatticeData get() {
        World ow = DimensionManager.getWorld(0);
        if (ow == null || ow.isRemote || ow.mapStorage == null) return null;
        if (cached != null && cachedFrom == ow.mapStorage) return cached;
        LatticeData d = (LatticeData) ow.mapStorage.loadData(LatticeData.class, NAME);
        if (d == null) {
            d = new LatticeData(NAME);
            ow.mapStorage.setData(NAME, d);
        }
        cached = d;
        cachedFrom = ow.mapStorage;
        return d;
    }

    /**
     * The pool a player's machines use: their GT team leader's (GregTech's wireless network does the same), else their
     * own; null for no owner.
     */
    public static UUID poolKey(UUID owner) {
        if (owner == null) return null;
        try {
            UUID leader = gregtech.common.misc.spaceprojects.SpaceProjectManager.getLeader(owner);
            return leader == null ? owner : leader;
        } catch (Throwable t) {
            return owner;
        }
    }

    // ---- the pools

    public synchronized double ember(UUID key) {
        Double v = key == null ? null : pools.get(key);
        return v == null ? 0 : v;
    }

    public static double capacity() {
        return UivConfig.poolCapacity;
    }

    /** Room left in the pool. */
    public synchronized double room(UUID key) {
        return Math.max(0, capacity() - ember(key));
    }

    /**
     * Puts up to {@code amount} ember into the owner's pool: {@code latticeLoss} of it is lost, the rest stored, never
     * past the capacity. Returns the ember taken from the giver (before the loss).
     */
    public synchronized double deposit(UUID key, double amount) {
        if (key == null || !(amount > 0)) return 0;
        double keep = 1 - Math.max(0, Math.min(0.99, UivConfig.loss));
        double room = capacity() - ember(key);
        if (room <= 1e-9) return 0;
        double in = Math.min(amount, room / keep);
        double stored = Math.min(room, in * keep);
        pools.put(key, ember(key) + stored);
        lost += in - stored;
        markDirty();
        return in;
    }

    /** Takes up to {@code amount} ember out of the owner's pool; returns what came out. */
    public synchronized double draw(UUID key, double amount) {
        if (key == null || !(amount > 0)) return 0;
        double has = ember(key), out = Math.min(amount, has);
        if (out <= 0) return 0;
        if (has - out <= 1e-9) pools.remove(key);
        else pools.put(key, has - out);
        markDirty();
        return out;
    }

    /** Puts back ember just drawn that found no taker: no loss, up to the capacity. */
    public synchronized void refund(UUID key, double amount) {
        if (key == null || !(amount > 0)) return;
        pools.put(key, Math.min(capacity(), ember(key) + amount));
        markDirty();
    }

    /** Sets a pool directly (self-tests, admins): no loss, clamped to the capacity; 0 removes it. */
    public synchronized void set(UUID key, double v) {
        if (key == null) return;
        if (v <= 0) pools.remove(key);
        else pools.put(key, Math.min(capacity(), v));
        markDirty();
    }

    public synchronized double lost() {
        return lost;
    }

    /** The owners with a pool. */
    public synchronized int pools() {
        return pools.size();
    }

    // ---- nodes waiting for ember or room

    public synchronized void waitForEmber(UUID key, TileLatticeNode n) {
        if (key != null) wantEmber.computeIfAbsent(key, k -> Collections.newSetFromMap(new WeakHashMap<>()))
            .add(n);
    }

    public synchronized void waitForRoom(UUID key, TileLatticeNode n) {
        if (key != null) wantRoom.computeIfAbsent(key, k -> Collections.newSetFromMap(new WeakHashMap<>()))
            .add(n);
    }

    /** The nodes waiting on this pool for ember ({@code ember}) or for room, taken off the list. */
    public synchronized List<TileLatticeNode> takeWaiters(UUID key, boolean ember) {
        Set<TileLatticeNode> s = (ember ? wantEmber : wantRoom).remove(key);
        return s == null ? Collections.emptyList() : new ArrayList<>(s);
    }

    /** Whether a node waits on this pool (self-tests). */
    public synchronized boolean waiting(UUID key, TileLatticeNode n, boolean ember) {
        Set<TileLatticeNode> s = (ember ? wantEmber : wantRoom).get(key);
        return s != null && s.contains(n);
    }

    // ---- saved

    @Override
    public synchronized void readFromNBT(NBTTagCompound tag) {
        pools.clear();
        NBTTagList l = tag.getTagList("Pools", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound e = l.getCompoundTagAt(i);
            double v = e.getDouble("Ember");
            if (v > 0) pools.put(new UUID(e.getLong("Most"), e.getLong("Least")), Math.min(capacity(), v));
        }
        lost = tag.getDouble("Lost");
    }

    @Override
    public synchronized void writeToNBT(NBTTagCompound tag) {
        NBTTagList l = new NBTTagList();
        for (Map.Entry<UUID, Double> e : pools.entrySet()) {
            if (e.getValue() <= 0) continue;
            NBTTagCompound k = new NBTTagCompound();
            k.setLong(
                "Most",
                e.getKey()
                    .getMostSignificantBits());
            k.setLong(
                "Least",
                e.getKey()
                    .getLeastSignificantBits());
            k.setDouble("Ember", e.getValue());
            l.appendTag(k);
        }
        tag.setTag("Pools", l);
        tag.setDouble("Lost", lost);
    }
}
