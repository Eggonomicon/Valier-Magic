package com.valier.magic.embers.iv;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;

import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.entity.EntityEmberPacket;
import com.valier.magic.embers.tile.IEmberLinkSource;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Geyser Tap (IV): set on an Archaic Geyser, it draws the geyser's ember ({@code geyserEmber} x the geyser's strength a
 * second) into its store. Siphons, emitters and cells take ember from its sides and top; linked with the Tinker's
 * Hammer it also sends IV bursts of up to {@code tapBurst} ember once a second to its target (an Ember Turbine, a
 * relay,
 * a receptor). Away from a geyser, or full with nowhere to send, it sleeps.
 */
public class TileGeyserTap extends TileBase implements IEmberStorage, IEmberLinkSource {

    public int[] target;
    private long lastFire = -1000;
    /** Self-tests: ember drawn, bursts sent. */
    public double drawn;
    public int bursts;

    public TileGeyserTap() {
        ember = new EmberStorage(IvConfig.tapCapacity);
    }

    /** The geyser under the tap, or null. */
    public TileArchaicGeyser geyser() {
        if (worldObj == null || !worldObj.blockExists(xCoord, yCoord - 1, zCoord)) return null;
        TileEntity te = worldObj.getTileEntity(xCoord, yCoord - 1, zCoord);
        return te instanceof TileArchaicGeyser g ? g : null;
    }

    @Override
    public boolean link(int x, int y, int z) {
        if (x == xCoord && y == yCoord && z == zCoord) return false;
        target = new int[] { x, y, z };
        sync();
        wake();
        return true;
    }

    private IEmberPacketTarget target() {
        if (target == null || !worldObj.blockExists(target[0], target[1], target[2])) return null;
        TileEntity te = worldObj.getTileEntity(target[0], target[1], target[2]);
        return te instanceof IEmberPacketTarget p && te != this ? p : null;
    }

    @Override
    protected void onEmberChanged() {
        wake();
    }

    @Override
    protected int serverWork(long now) {
        TileArchaicGeyser g = geyser();
        boolean full = ember.getEmber() >= ember.getEmberCapacity() - 1e-9;
        if (g != null && !full) {
            double got = ember.addEmber(g.rate() * elapsed(now, 40) / 20.0, false);
            if (got > 0) {
                artWork(30);
                drawn += got;
                countIn(got);
                markDirty();
            }
        }
        IEmberPacketTarget t = target();
        boolean sends = t != null && ember.getEmber() > 0;
        if (sends && now - lastFire >= 20 && t.wantsPacket()) fire(now, t);
        full = ember.getEmber() >= ember.getEmberCapacity() - 1e-9;
        if (g != null && !full) return 20;
        return sends ? 20 : MagicScheduler.SLEEP; // taking ember out, a link or a new neighbour wakes it
    }

    private void fire(long now, IEmberPacketTarget t) {
        double v = Math.min(IvConfig.tapBurst, ember.getEmber());
        // never more than the target has room for (a relay holds less than a burst): the rest would be lost
        if (t instanceof com.valier.magic.energy.ember.IEmberStorage s)
            v = Math.min(v, Math.max(0, s.getEmberCapacity() - s.getEmber()));
        if (v <= 1e-9) return;
        ember.removeEmber(v, false);
        countOut(v);
        double dx = target[0] - xCoord, dy = target[1] - yCoord, dz = target[2] - zCoord,
            len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6) len = 1;
        worldObj.spawnEntityInWorld(
            new EntityEmberPacket(
                worldObj,
                xCoord + 0.5,
                yCoord + 0.9,
                zCoord + 0.5,
                0.5 * dx / len,
                0.5 * Math.max(0.2, dy / len),
                0.5 * dz / len,
                target[0],
                target[1],
                target[2],
                v));
        worldObj.playSoundEffect(
            xCoord + 0.5,
            yCoord + 0.8,
            zCoord + 0.5,
            EmbersModule.SOUND + "block.ember_transfer.emit.big",
            0.8f,
            1f);
        bursts++;
        artWork(30);
        lastFire = now;
        syncSoon();
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        return false;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return side != 0; // not down, into the geyser
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (target != null) tag.setIntArray("Target", target);
        tag.setDouble("Drawn", drawn);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        int[] t = tag.getIntArray("Target");
        target = t.length == 3 ? t : null;
        drawn = tag.getDouble("Drawn");
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        TileArchaicGeyser g = geyser();
        if (g != null) t.setDouble("Rate", g.rate());
        if (target != null) t.setIntArray("T", target);
        t.setInteger("Bursts", bursts);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        if (t.hasKey("Rate")) tip.add(EmbersWaila.tr("iv.tap.drawing", fmt(t.getDouble("Rate"))));
        else tip.add(EmbersWaila.tr("iv.tap.nogeyser"));
        int[] a = t.getIntArray("T");
        if (a.length == 3) tip.add(EmbersWaila.tr("emitter.target", a[0], a[1], a[2]));
        else if (sneaking) tip.add(EmbersWaila.tr("iv.tap.notarget"));
        if (sneaking) tip.add(EmbersWaila.tr("emitter.bursts", t.getInteger("Bursts")));
        super.wailaLines(t, tip, sneaking);
    }
}
