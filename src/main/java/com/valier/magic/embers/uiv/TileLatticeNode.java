package com.valier.magic.embers.uiv;

import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Lattice Node (UIV): one end of the Ember Lattice, wireless ember between stores in any dimension, as GregTech's
 * wireless EU does for power. It belongs to the player who placed it (and so to their GT team, whose leader's pool it
 * uses: {@link LatticeData#poolKey}).
 * <ul>
 * <li><b>Put in</b> (the default): takes ember like any store (receptors push in, bursts aimed at it land) and sends it
 * into its owner's pool, {@code latticeLoss} of it lost on the way.</li>
 * <li><b>Take out</b> (sneak and right-click, or the Lattice Tuner): fills its buffer from the pool and pushes into the
 * ember stores and machines beside it; emitters pull from it.</li>
 * </ul>
 * Either way it moves at most {@code latticeNodeRate} ember a second. It never loads a chunk, never ticks and never
 * works while idle: an empty putting node sleeps until ember arrives; a taking node sleeps when its pool is empty (the
 * next deposit wakes it), when it has nothing to feed (emitters pulling wake it) or when its pool is unknown; one with
 * full stores beside it looks again every {@code latticePollTicks} ticks while it holds ember.
 */
public class TileLatticeNode extends TileBase implements IEmberStorage, IEmberPacketTarget {

    /** Taking ember out of the lattice (else putting it in). */
    private boolean draw;
    /** The second (world ticks / 20) the window counts, and ember moved within it. */
    private long window = Long.MIN_VALUE;
    private double moved;
    /** Why it stopped ("" working or idle): "empty" (pool empty), "full" (pool full), "rate" (this second's share). */
    private String stop = "";
    /** Self-tests: ember put into and taken from the lattice, and pushed into neighbours. */
    public double deposited, drawn, pushed;

    public TileLatticeNode() {
        ember = new EmberStorage(UivConfig.nodeBuffer);
    }

    public boolean drawing() {
        return draw;
    }

    /** Switches between putting in and taking out (the buffer stays: a taking node pushes it out first). */
    public void setDrawing(boolean d) {
        if (d == draw) return;
        draw = d;
        stop = "";
        markDirty();
        syncSoon();
        wake();
    }

    /** The pool this node uses, or null (no owner). */
    public UUID poolKey() {
        return LatticeData.poolKey(owner);
    }

    /** What may still move this second. */
    public double allowance() {
        if (worldObj == null) return UivConfig.nodeRate;
        long w = worldObj.getTotalWorldTime() / 20;
        if (w != window) {
            window = w;
            moved = 0;
        }
        return Math.max(0, UivConfig.nodeRate - moved);
    }

    /** Ticks to the next second's window. */
    private int toNextSecond() {
        return worldObj == null ? 20 : (int) (20 - worldObj.getTotalWorldTime() % 20);
    }

    // ---- ember in and out (a putting node only takes, a taking node only gives)
    @Override
    public boolean acceptsEmberFrom(int side) {
        return !draw;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return draw;
    }

    @Override
    public double addEmber(double amount, boolean simulate) {
        return draw ? 0 : super.addEmber(amount, simulate);
    }

    @Override
    public double removeEmber(double amount, boolean simulate) {
        return draw ? super.removeEmber(amount, simulate) : 0;
    }

    @Override
    public double receivePacket(double amount) {
        return addEmber(amount, false);
    }

    @Override
    public boolean wantsPacket() {
        return !draw && ember.getEmber() < ember.getEmberCapacity();
    }

    @Override
    protected void onEmberChanged() {
        wake(); // ember to send on, or room to fill again
    }

    /** Nothing on a player's computer shows its ember or mode (WAILA asks the server): it only saves, never sends. */
    @Override
    public void syncSoon() {
        markDirty();
    }

    /**
     * Woken by a change to its pool (from any dimension): only while it is still in the world and its chunk is loaded
     * (a node in an unloaded chunk or world is left alone and looks again when it loads).
     */
    public void wakeFromPool() {
        if (worldObj == null || worldObj.isRemote || isInvalid() || !worldObj.blockExists(xCoord, yCoord, zCoord))
            return;
        if (worldObj.getTileEntity(xCoord, yCoord, zCoord) == this) wake();
    }

    // ---- work
    @Override
    protected int serverWork(long now) {
        UUID key = poolKey();
        LatticeData d = LatticeData.get();
        if (key == null || d == null) return MagicScheduler.SLEEP;
        stop = "";
        return draw ? drawWork(d, key) : depositWork(d, key);
    }

    private int depositWork(LatticeData d, UUID key) {
        double has = ember.getEmber();
        if (has <= 1e-9) return MagicScheduler.SLEEP;
        double allow = allowance();
        if (allow <= 1e-9) {
            stop = "rate";
            return toNextSecond();
        }
        double in = d.deposit(key, Math.min(has, allow));
        if (in > 0) {
            ember.removeEmber(in, false);
            moved += in;
            artWork(30);
            deposited += in;
            countOut(in);
            markDirty();
            for (TileLatticeNode n : d.takeWaiters(key, true)) n.wakeFromPool();
        }
        if (ember.getEmber() <= 1e-9) return MagicScheduler.SLEEP;
        if (d.room(key) <= 1e-9) {
            stop = "full";
            d.waitForRoom(key, this); // a draw anywhere wakes it
            return MagicScheduler.SLEEP;
        }
        stop = "rate";
        return toNextSecond();
    }

    private int drawWork(LatticeData d, UUID key) {
        double allow = allowance();
        double room = ember.getEmberCapacity() - ember.getEmber();
        if (room > 1e-9 && allow > 1e-9) {
            double got = d.draw(key, Math.min(room, allow));
            if (got > 0) {
                ember.addEmber(got, false);
                moved += got;
                artWork(30);
                drawn += got;
                countIn(got);
                markDirty();
                syncSoon();
                for (TileLatticeNode n : d.takeWaiters(key, false)) n.wakeFromPool();
            }
        }
        boolean stores = false;
        double out = 0;
        if (ember.getEmber() > 1e-9) {
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                int x = xCoord + dir.offsetX, y = yCoord + dir.offsetY, z = zCoord + dir.offsetZ;
                if (y < 0 || y > 255 || !worldObj.blockExists(x, y, z)) continue;
                TileEntity te = worldObj.getTileEntity(x, y, z);
                if (!(te instanceof IEmberStorage s) || te instanceof TileLatticeNode) continue;
                int face = dir.getOpposite()
                    .ordinal();
                if (!s.acceptsEmberFrom(face)) continue;
                stores = true;
                double left = ember.getEmber();
                if (left <= 1e-9) break;
                double put = s.addEmber(left, false);
                if (put > 0) {
                    ember.removeEmber(put, false);
                    out += put;
                }
            }
        }
        if (out > 0) {
            pushed += out;
            countOut(out);
            markDirty();
        }
        double poolLeft = d.ember(key);
        if (ember.getEmber() <= 1e-9 && poolLeft <= 1e-9) {
            stop = "empty";
            d.waitForEmber(key, this); // the next deposit anywhere wakes it
            return MagicScheduler.SLEEP;
        }
        if (allowance() <= 1e-9 && ember.getEmber() < ember.getEmberCapacity() && poolLeft > 1e-9) {
            stop = "rate";
            return toNextSecond();
        }
        if (out > 0) return 20; // feeding: again in a second
        if (stores) return UivConfig.nodePollTicks; // stores beside it are full: look again later
        if (ember.getEmber() < ember.getEmberCapacity() && poolLeft > 1e-9) return toNextSecond();
        return MagicScheduler.SLEEP; // full, nothing to feed: emitters pulling wake it
    }

    // ---- saved
    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setBoolean("Draw", draw);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        draw = tag.getBoolean("Draw");
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setBoolean("Draw", draw);
        UUID key = poolKey();
        LatticeData d = LatticeData.get();
        t.setBoolean("Own", key != null);
        if (key != null && d != null) {
            t.setDouble("Pool", d.ember(key));
            t.setDouble("Lost", d.lost());
        }
        t.setDouble("Cap", LatticeData.capacity());
        t.setDouble("Rate", UivConfig.nodeRate);
        t.setDouble("Win", UivConfig.nodeRate - allowance());
        t.setString("St", stop);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        tip.add(EmbersWaila.tr(t.getBoolean("Draw") ? "uiv.node.draw" : "uiv.node.deposit"));
        if (!t.getBoolean("Own")) tip.add(EmbersWaila.tr("uiv.node.unowned"));
        else tip.add(EmbersWaila.tr("uiv.node.pool", fmt(t.getDouble("Pool")), fmt(t.getDouble("Cap"))));
        String st = t.getString("St");
        if (!st.isEmpty()) tip.add(EmbersWaila.tr("uiv.node." + st));
        if (sneaking) {
            tip.add(EmbersWaila.tr("uiv.node.second", fmt(t.getDouble("Win")), fmt(t.getDouble("Rate"))));
            tip.add(EmbersWaila.tr("uiv.node.loss", Math.round(UivConfig.loss * 100)));
        }
        super.wailaLines(t, tip, sneaking);
    }
}
