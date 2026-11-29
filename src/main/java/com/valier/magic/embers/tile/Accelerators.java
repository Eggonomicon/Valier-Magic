package com.valier.magic.embers.tile;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

/**
 * Machine accelerators (EV: the Combustion Chamber and the Catalytic Plug): blocks set against an Embers machine that
 * burn fuel or a catalyst while the machine works, for a speed factor. Machines read them through this class only, so
 * a build without the ages that add accelerators runs them at speed 1.
 * <ul>
 * <li>Only the best accelerator of each {@link Accelerator#kind() kind} touching a machine counts; the kinds multiply,
 * and the total is capped at {@link #cap} (config of the age that adds them).</li>
 * <li>Accelerators never tick: a machine asks {@link #time} or {@link #speed} when it plans its work and pays with
 * {@link #run} for the ticks it worked, so the fuel only burns while the machine is busy.</li>
 * <li>The ember a machine uses per item stays the same; it only comes in faster.</li>
 * </ul>
 */
public final class Accelerators {

    private Accelerators() {}

    /** Most speed a machine can get from all of its accelerators together (set from the age's config). */
    public static double cap = 2.0;
    /** Self-tests: neighbour scans made. */
    public static long scans;

    /** A block that speeds up the Embers machines it touches. */
    public interface Accelerator {

        /** 0 to 7: accelerators of one kind don't stack (Combustion Chamber 0, Catalytic Plug 1). */
        int kind();

        /**
         * The speed factor (1 = none) it gives a touching machine for {@code ticks} ticks of work. With
         * {@code simulate} false it pays its running cost for them (burns fuel), and gives what it could pay for.
         */
        double boost(int ticks, boolean simulate);
    }

    private static final int[][] SIDES = { { 0, -1, 0 }, { 0, 1, 0 }, { 0, 0, -1 }, { 0, 0, 1 }, { -1, 0, 0 },
        { 1, 0, 0 } };

    /** The machine's speed factor now (nothing is paid). */
    public static double speed(TileEntity machine) {
        return scan(machine, 1, true);
    }

    /**
     * The machine worked {@code ticks} ticks at its accelerated speed: its accelerators pay for them. Returns the speed
     * they gave.
     */
    public static double run(TileEntity machine, int ticks) {
        return ticks <= 0 ? 1 : scan(machine, ticks, false);
    }

    /** A work time of {@code base} ticks at the machine's speed now (at least 1). */
    public static int time(TileEntity machine, int base) {
        double s = speed(machine);
        return s <= 1 ? base : Math.max(1, (int) Math.ceil(base / s));
    }

    /** Confluence Circles' Kindling Vigil: Embers machines within its reach run faster (never GT machines). */
    public static double kindling(TileEntity machine) {
        com.valier.magic.confluence.rite.AreaEffects.Area a = com.valier.magic.confluence.rite.AreaEffects.at(
            machine.getWorldObj(),
            com.valier.magic.confluence.rite.AreaEffects.Kind.KINDLING,
            machine.xCoord + 0.5,
            machine.yCoord + 0.5,
            machine.zCoord + 0.5);
        return a == null ? 1 : com.valier.magic.confluence.ConfluenceConfig.kindlingFactor;
    }

    private static double scan(TileEntity machine, int ticks, boolean simulate) {
        World w = machine.getWorldObj();
        if (w == null || w.isRemote) return 1;
        scans++;
        Accelerator[] best = null;
        double[] bestBoost = null;
        for (int[] d : SIDES) {
            int x = machine.xCoord + d[0], y = machine.yCoord + d[1], z = machine.zCoord + d[2];
            if (y < 0 || y > 255 || !w.blockExists(x, y, z)) continue;
            TileEntity te = w.getTileEntity(x, y, z);
            if (!(te instanceof Accelerator a)) continue;
            int k = a.kind() & 7;
            double b = a.boost(ticks, true);
            if (b <= 1) continue;
            if (best == null) {
                best = new Accelerator[8];
                bestBoost = new double[8];
            }
            if (b > bestBoost[k]) {
                best[k] = a;
                bestBoost[k] = b;
            }
        }
        double area = kindling(machine);
        if (best == null) return Math.min(Math.max(1, cap), area);
        double s = area;
        for (int k = 0; k < 8; k++) {
            if (best[k] == null) continue;
            s *= simulate ? bestBoost[k] : Math.max(1, best[k].boost(ticks, false));
        }
        return Math.min(Math.max(1, cap), s);
    }
}
