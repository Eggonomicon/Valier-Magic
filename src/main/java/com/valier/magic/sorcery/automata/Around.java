package com.valier.magic.sorcery.automata;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

/**
 * Helpers the star-led spirits share (1.4): a cursor that walks the lantern's box a little each wake (never loading a
 * chunk), the inventories beside the lantern (where spirits take from and put into), and how often a lantern of each
 * age
 * wakes.
 */
public final class Around {

    private Around() {}

    /** Per-lantern working state, kept while the lantern is loaded (rebuilt by walking after a reload). */
    public static final class State {

        /** Inventories found in range (packed positions), for the Sorter. */
        public final java.util.Set<Long> found = new java.util.LinkedHashSet<>();
    }

    private static final Map<Object, State> STATES = new WeakHashMap<>();

    public static State state(LanternWork l) {
        return STATES.computeIfAbsent(l.key(), k -> new State());
    }

    /** Ticks between busy wakes: 40 at MV, 30 at HV, 20 from EV (larger lanterns do more each wake instead). */
    public static int interval(int age) {
        int[] t = { 40, 40, 40, 30, 20 };
        return t[Math.max(0, Math.min(t.length - 1, age))];
    }

    /** What one action costs: a quarter of a mB of Quintessence from EV up (paid a whole mB at a time). */
    public static double quint(int age) {
        return age >= 4 ? 0.25 : 0;
    }

    static final String QUINT = "SorceryQuint", CURSOR = "SorceryCursor";

    /** Pays for one action, or says it can't. */
    public static boolean pay(LanternWork l, double ember, double star) {
        double owed = l.data()
            .getDouble(QUINT) + quint(l.age());
        int q = (int) owed;
        if (!l.take(ember, star, q, true) || !l.take(ember, star, q, false)) return false;
        l.data()
            .setDouble(QUINT, owed - q);
        return true;
    }

    public interface BlockVisitor {

        /** Returns false to stop the walk early (it resumes from the next block). */
        boolean visit(World w, int x, int y, int z);
    }

    /**
     * Walks up to {@code budget} positions of the lantern's box (half-height {@code dy}), from where the last walk
     * stopped. Positions in chunks that aren't loaded are skipped, never loaded.
     */
    public static void walk(LanternWork l, int dy, int budget, BlockVisitor v) {
        net.minecraft.nbt.NBTTagCompound data = l.data();
        long cursor = data.getLong(CURSOR);
        int r = l.radius(), side = 2 * r + 1, height = 2 * dy + 1;
        long size = (long) side * side * height;
        World w = l.world();
        try {
            for (int i = 0; i < budget; i++) {
                long c = Math.floorMod(cursor, size);
                cursor = c + 1;
                int ox = (int) (c % side), oz = (int) ((c / side) % side), oy = (int) (c / ((long) side * side));
                int x = l.x() - r + ox, z = l.z() - r + oz, y = l.y() - dy + oy;
                if (y < 0 || y > 255 || !w.blockExists(x, y, z)) continue;
                if (!v.visit(w, x, y, z)) return;
            }
        } finally {
            data.setLong(CURSOR, cursor); // kept with the lantern, so a reload resumes the walk
        }
    }

    /** The lantern's box, for entity queries. */
    public static AxisAlignedBB box(LanternWork l) {
        int r = l.radius();
        return AxisAlignedBB
            .getBoundingBox(l.x() - r, l.y() - r, l.z() - r, l.x() + r + 1, l.y() + r + 1, l.z() + r + 1);
    }

    public static long pack(int x, int y, int z) {
        return ((long) (x + 30_000_000) << 34) | ((long) (z + 30_000_000) << 8) | (y & 255);
    }

    public static int px(long p) {
        return (int) (p >>> 34) - 30_000_000;
    }

    public static int pz(long p) {
        return (int) ((p >>> 8) & 0x3FF_FFFFL) - 30_000_000;
    }

    public static int py(long p) {
        return (int) (p & 255);
    }

    /** An inventory at a position, or null (never loads a chunk). */
    public static IInventory inventory(World w, int x, int y, int z) {
        if (!w.blockExists(x, y, z)) return null;
        TileEntity t = w.getTileEntity(x, y, z);
        return t instanceof IInventory i && !t.isInvalid() ? i : null;
    }

    /** The inventory under the lantern, else the first one beside it: where spirits take what they need. */
    public static IInventory source(LanternWork l) {
        IInventory below = inventory(l.world(), l.x(), l.y() - 1, l.z());
        if (below != null) return below;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            IInventory i = inventory(l.world(), l.x() + d.offsetX, l.y() + d.offsetY, l.z() + d.offsetZ);
            if (i != null) return i;
        }
        return null;
    }

    /** Where spirits put things: the sides and top first, the inventory under the lantern (their source) last. */
    static final ForgeDirection[] OUT_ORDER = { ForgeDirection.UP, ForgeDirection.NORTH, ForgeDirection.SOUTH,
        ForgeDirection.WEST, ForgeDirection.EAST, ForgeDirection.DOWN };

    /** Whether an inventory beside the lantern has room for at least part of this stack. */
    public static boolean roomFor(LanternWork l, ItemStack s) {
        for (ForgeDirection d : OUT_ORDER) {
            IInventory i = inventory(l.world(), l.x() + d.offsetX, l.y() + d.offsetY, l.z() + d.offsetZ);
            if (i != null && room(
                i,
                s,
                d.getOpposite()
                    .ordinal())
                > 0) return true;
        }
        return false;
    }

    /** Puts a stack into the inventories beside the lantern; returns what didn't fit (null if all did). */
    public static ItemStack store(LanternWork l, ItemStack s) {
        for (ForgeDirection d : OUT_ORDER) {
            if (s == null) break;
            IInventory i = inventory(l.world(), l.x() + d.offsetX, l.y() + d.offsetY, l.z() + d.offsetZ);
            if (i != null) s = insert(
                i,
                s,
                d.getOpposite()
                    .ordinal());
        }
        return s;
    }

    /** Stores the stack beside the lantern, and drops what doesn't fit on top of it. */
    public static void storeOrDrop(LanternWork l, ItemStack s) {
        ItemStack left = store(l, s);
        if (left == null || left.stackSize <= 0) return;
        EntityItem e = new EntityItem(l.world(), l.x() + 0.5, l.y() + 1.2, l.z() + 0.5, left);
        e.motionX = e.motionY = e.motionZ = 0;
        l.world()
            .spawnEntityInWorld(e);
    }

    static int[] slots(IInventory i, int side) {
        if (i instanceof ISidedInventory s) return s.getAccessibleSlotsFromSide(side);
        int[] a = new int[i.getSizeInventory()];
        for (int k = 0; k < a.length; k++) a[k] = k;
        return a;
    }

    static boolean same(ItemStack a, ItemStack b) {
        return a != null && b != null
            && a.getItem() == b.getItem()
            && a.getItemDamage() == b.getItemDamage()
            && ItemStack.areItemStackTagsEqual(a, b);
    }

    /** How many of this stack the inventory takes from this side. */
    public static int room(IInventory i, ItemStack s, int side) {
        int room = 0, max = Math.min(s.getMaxStackSize(), i.getInventoryStackLimit());
        for (int k : slots(i, side)) {
            if (!i.isItemValidForSlot(k, s)) continue;
            if (i instanceof ISidedInventory si && !si.canInsertItem(k, s, side)) continue;
            ItemStack in = i.getStackInSlot(k);
            if (in == null) room += max;
            else if (same(in, s)) room += Math.max(0, max - in.stackSize);
            if (room >= s.stackSize) return room;
        }
        return room;
    }

    /** Inserts into an inventory from a side; returns what didn't fit (null if all did). */
    public static ItemStack insert(IInventory i, ItemStack s, int side) {
        if (s == null) return null;
        s = s.copy();
        int max = Math.min(s.getMaxStackSize(), i.getInventoryStackLimit());
        int[] ks = slots(i, side);
        for (int pass = 0; pass < 2 && s.stackSize > 0; pass++) { // fill matching stacks first, then empty slots
            for (int k : ks) {
                if (s.stackSize <= 0) break;
                if (!i.isItemValidForSlot(k, s)) continue;
                if (i instanceof ISidedInventory si && !si.canInsertItem(k, s, side)) continue;
                ItemStack in = i.getStackInSlot(k);
                if (pass == 0 && same(in, s) && in.stackSize < max) {
                    int n = Math.min(s.stackSize, max - in.stackSize);
                    in.stackSize += n;
                    s.stackSize -= n;
                    i.setInventorySlotContents(k, in);
                } else if (pass == 1 && in == null) {
                    ItemStack put = s.copy();
                    put.stackSize = Math.min(s.stackSize, max);
                    s.stackSize -= put.stackSize;
                    i.setInventorySlotContents(k, put);
                }
            }
        }
        i.markDirty();
        return s.stackSize > 0 ? s : null;
    }

    /** Whether the inventory already holds this item (the Sorter's mark: a chest takes the kinds it holds). */
    public static boolean holds(IInventory i, ItemStack s) {
        for (int k = 0; k < i.getSizeInventory(); k++) if (same(i.getStackInSlot(k), s)) return true;
        return false;
    }
}
