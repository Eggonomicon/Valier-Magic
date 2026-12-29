package com.valier.magic.embers.hv;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.entity.EntityEmberPacket;
import com.valier.magic.embers.tile.IEmberLinkSource;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.embers.tile.TileEmitter;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.perf.MagicScheduler;

/**
 * Ember Relay (HV): catches bursts and sends them on to its own target, in bursts of up to {@code relayBurst} (four
 * emitter bursts), so several emitters can feed one long line. A Beam Splitter ({@link #splitter}) has two targets and
 * sends each burst half to each. No redstone needed; it holds a small buffer and sleeps when empty.
 */
public class TileEmberRelay extends TileBase implements IEmberPacketTarget, IEmberLinkSource {

    /** Up to two targets (a relay uses the first). */
    public final int[][] targets = new int[2][];
    private final boolean splitter;
    private int nextLink;
    /** Self-tests: bursts sent on. */
    public int sent;

    public TileEmberRelay() {
        this(false);
    }

    protected TileEmberRelay(boolean splitter) {
        this.splitter = splitter;
        ember = new EmberStorage(EmbersConfig.relayBurst * 4);
    }

    public boolean isSplitter() {
        return splitter;
    }

    @Override
    public boolean link(int x, int y, int z) {
        if (x == xCoord && y == yCoord && z == zCoord) return false;
        int slot = splitter ? nextLink : 0;
        targets[slot] = new int[] { x, y, z };
        if (splitter) nextLink = (nextLink + 1) % 2;
        sync();
        wake();
        return true;
    }

    private IEmberPacketTarget target(int[] t) {
        if (t == null || !worldObj.blockExists(t[0], t[1], t[2])) return null;
        TileEntity te = worldObj.getTileEntity(t[0], t[1], t[2]);
        return te instanceof IEmberPacketTarget p && te != this ? p : null;
    }

    @Override
    protected int serverWork(long now) {
        if (ember.getEmber() <= 0) return MagicScheduler.SLEEP;
        int live = 0;
        for (int[] t : targets) {
            IEmberPacketTarget p = target(t);
            if (p != null && p.wantsPacket()) live++;
        }
        if (live == 0) return 20; // nobody wants it now: look again in a second
        double burst = Math.min(EmbersConfig.relayBurst, ember.getEmber());
        double each = burst / live;
        for (int[] t : targets) {
            IEmberPacketTarget p = target(t);
            if (p == null || !p.wantsPacket()) continue;
            ember.removeEmber(each, false);
            countOut(each);
            double dx = t[0] - xCoord, dy = t[1] - yCoord, dz = t[2] - zCoord,
                len = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (len < 1e-6) len = 1;
            worldObj.spawnEntityInWorld(
                new EntityEmberPacket(
                    worldObj,
                    xCoord + 0.5,
                    yCoord + 0.5,
                    zCoord + 0.5,
                    0.5 * dx / len,
                    0.5 * dy / len,
                    0.5 * dz / len,
                    t[0],
                    t[1],
                    t[2],
                    each));
            sent++;
            artWork(30);
        }
        worldObj.playSoundEffect(
            xCoord + 0.5,
            yCoord + 0.5,
            zCoord + 0.5,
            EmbersModule.SOUND + "block.ember_transfer.emit.small",
            0.6f,
            1.3f);
        syncSoon();
        return ember.getEmber() > 0 ? 10 : MagicScheduler.SLEEP;
    }

    // ---- packets in
    @Override
    public double receivePacket(double amount) {
        double took = ember.addEmber(amount, false);
        countIn(took);
        markDirty();
        wake();
        return took;
    }

    @Override
    public boolean wantsPacket() {
        return ember.getEmber() < ember.getEmberCapacity() && (targets[0] != null || targets[1] != null);
    }

    /** Link range, as an emitter's. */
    public static int maxLink() {
        return TileEmitter.MAX_LINK;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        for (int i = 0; i < 2; i++) if (targets[i] != null) tag.setIntArray("T" + i, targets[i]);
        tag.setInteger("Next", nextLink);
        tag.setInteger("Sent", sent);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        for (int i = 0; i < 2; i++) {
            int[] t = tag.getIntArray("T" + i);
            targets[i] = t.length == 3 ? t : null;
        }
        nextLink = tag.getInteger("Next");
        sent = tag.getInteger("Sent");
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        for (int i = 0; i < 2; i++) if (targets[i] != null) t.setIntArray("T" + i, targets[i]);
        t.setInteger("Sent", sent);
        t.setBoolean("Split", splitter);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        boolean any = false;
        for (int i = 0; i < 2; i++) {
            int[] a = t.getIntArray("T" + i);
            if (a.length != 3) continue;
            tip.add(EmbersWaila.tr("emitter.target", a[0], a[1], a[2]));
            any = true;
        }
        if (!any) tip.add(EmbersWaila.tr("emitter.notarget"));
        if (t.getBoolean("Split") && t.getIntArray("T1").length != 3) tip.add(EmbersWaila.tr("relay.second"));
        if (sneaking) tip.add(EmbersWaila.tr("emitter.bursts", t.getInteger("Sent")));
        super.wailaLines(t, tip, sneaking);
    }

    /** Beam Splitter: two targets, half of each burst to each. */
    public static class Splitter extends TileEmberRelay {

        public Splitter() {
            super(true);
        }
    }
}
