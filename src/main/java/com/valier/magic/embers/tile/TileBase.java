package com.valier.magic.embers.tile;

import java.util.List;
import java.util.Locale;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.energy.FlowMeter;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.perf.MagicScheduler;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Shared tile entity plumbing, following Valier's performance rules:
 * <ul>
 * <li>Nothing ticks on the server. Each machine is a {@link MagicScheduler.Worker}: {@link #serverWork} says when it
 * next has work, or sleeps until {@link #wake()} (items, fluids or ember changing, or a neighbour changing).</li>
 * <li>Only machines with moving parts or particles tick on the client ({@link #clientTicks()}).</li>
 * <li>Client sync is the full NBT, at most once every 10 ticks ({@link #syncSoon()}).</li>
 * </ul>
 * Subclasses that hold ember declare {@code implements IEmberStorage}; the methods are here.
 */
public abstract class TileBase extends TileEntity implements MagicScheduler.Worker {

    protected EmberStorage ember;
    /** For the machine's model: 0 idle, 1 at work, 2 at work and sped up. Sent to players when it changes. */
    public byte art;
    private long artUntil;
    private boolean artFast;
    /** The player who placed this machine (for research triggers), or null. */
    public java.util.UUID owner;
    private boolean syncPending;
    private long lastSync = -100, lastRun;

    // ---- ticking: client only, for visuals
    protected boolean clientTicks() {
        return false;
    }

    @Override
    public boolean canUpdate() {
        return worldObj != null && worldObj.isRemote && clientTicks();
    }

    @Override
    public void updateEntity() {
        if (worldObj != null && worldObj.isRemote) clientTick();
    }

    protected void clientTick() {}

    // ---- server work through the scheduler
    /** Work due now; returns ticks until the next call or {@link MagicScheduler#SLEEP}. Server only. */
    protected int serverWork(long now) {
        return MagicScheduler.SLEEP;
    }

    /** Ticks since this machine last worked (1 the first time), capped so a long sleep doesn't count as work time. */
    protected int elapsed(long now, int cap) {
        int e = lastRun == 0 ? 1 : (int) Math.max(1, Math.min(cap, now - lastRun));
        return e;
    }

    @Override
    public final int work(long now) {
        int r;
        try {
            r = serverWork(now);
        } finally {
            lastRun = now;
        }
        long showing = artUntil - now;
        byte a = (byte) (showing > 0 ? artFast ? 2 : 1 : 0);
        if (a != art) {
            art = a;
            syncPending = true;
        }
        // asleep while it still shows: look once more when it should stop showing
        if (showing > 0 && r == MagicScheduler.SLEEP) r = (int) showing;
        if (syncPending) {
            if (now - lastSync >= 10) sync();
            else {
                int wait = (int) (10 - (now - lastSync));
                r = r == MagicScheduler.SLEEP ? wait : Math.min(r, wait);
            }
        }
        return r;
    }

    /**
     * Server: this machine has just done some work, and shows it for the next {@code ticks} (longer than until it next
     * works, so a busy machine never flickers). {@code fast}: an accelerator sped it up.
     */
    public void artWork(int ticks, boolean fast) {
        if (worldObj == null || worldObj.isRemote) return;
        long until = MagicScheduler.INSTANCE.now() + ticks;
        if (until > artUntil) artUntil = until;
        artFast = fast;
        if (art != (fast ? 2 : 1)) wake(); // the next work() sends it
    }

    public void artWork(int ticks) {
        artWork(ticks, false);
    }

    /** The models reach past their own block (3x3 and two-block machines, the Stamper's stroke). */
    @Override
    @SideOnly(Side.CLIENT)
    public AxisAlignedBB getRenderBoundingBox() {
        return AxisAlignedBB.getBoundingBox(xCoord - 2, yCoord - 2, zCoord - 2, xCoord + 3, yCoord + 3, zCoord + 3);
    }

    @Override
    public boolean isWorkerValid() {
        if (isInvalid() || worldObj == null) return false;
        // a stale copy (its chunk unloaded and loaded again under it) never runs: the chunk must be loaded (checked
        // first, so this never loads a chunk) and still hold this very tile
        if (!worldObj.getChunkProvider()
            .chunkExists(xCoord >> 4, zCoord >> 4)) return false;
        return worldObj.getTileEntity(xCoord, yCoord, zCoord) == this;
    }

    @Override
    public String costPart() {
        return "Embers machines";
    }

    /** Makes this machine work next tick. */
    public void wake() {
        if (worldObj != null && !worldObj.isRemote) MagicScheduler.INSTANCE.wake(worldObj, this);
    }

    /** A neighbouring block changed (from the block's onNeighborBlockChange). */
    public void neighborChanged() {
        wake();
    }

    /** Ember went in or out; machines that wait for ember wake here. */
    protected void onEmberChanged() {}

    @Override
    public void validate() {
        super.validate();
        if (worldObj != null && !worldObj.isRemote) MagicScheduler.INSTANCE.schedule(worldObj, this, 1);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (worldObj != null) MagicScheduler.INSTANCE.remove(worldObj, this);
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        if (worldObj != null) MagicScheduler.INSTANCE.remove(worldObj, this);
    }

    /** Saves and sends the full state to watching players now. */
    public void sync() {
        syncPending = false;
        markDirty();
        if (worldObj != null && !worldObj.isRemote) {
            lastSync = MagicScheduler.INSTANCE.now();
            worldObj.markBlockForUpdate(xCoord, yCoord, zCoord);
        }
    }

    /** Saves now and sends the state within 10 ticks. */
    public void syncSoon() {
        markDirty();
        if (worldObj == null || worldObj.isRemote) return;
        long now = MagicScheduler.INSTANCE.now();
        if (now - lastSync >= 10) sync();
        else {
            syncPending = true;
            MagicScheduler.INSTANCE.soon(worldObj, this, (int) (10 - (now - lastSync)));
        }
    }

    // ---- IEmberStorage, for subclasses that implement it
    public double getEmber() {
        return ember == null ? 0 : ember.getEmber();
    }

    public double getEmberCapacity() {
        return ember == null ? 0 : ember.getEmberCapacity();
    }

    public double addEmber(double amount, boolean simulate) {
        if (ember == null) return 0;
        double a = ember.addEmber(amount, simulate);
        if (a > 0 && !simulate) {
            countIn(a);
            syncSoon();
            onEmberChanged();
        }
        return a;
    }

    public double removeEmber(double amount, boolean simulate) {
        if (ember == null) return 0;
        double r = ember.removeEmber(amount, simulate);
        if (r > 0 && !simulate) {
            countOut(r);
            syncSoon();
            onEmberChanged();
        }
        return r;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (ember != null) ember.writeToNBT(tag, "Ember");
        if (owner != null) tag.setString("Owner", owner.toString());
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        if (ember != null) ember.readFromNBT(tag, "Ember");
        if (tag.hasKey("Owner")) try {
            owner = java.util.UUID.fromString(tag.getString("Owner"));
        } catch (IllegalArgumentException e) {
            owner = null;
        }
    }

    /** The owner, if online in this world. */
    public net.minecraft.entity.player.EntityPlayer ownerOnline() {
        if (owner == null || worldObj == null || worldObj.isRemote) return null;
        for (Object o : worldObj.playerEntities)
            if (o instanceof net.minecraft.entity.player.EntityPlayer p && owner.equals(p.getUniqueID())) return p;
        return null;
    }

    /** Fires a research event ({@code Codex.event}) for the owner, when the owner is online. */
    protected void ownerEvent(String key) {
        net.minecraft.entity.player.EntityPlayer p = ownerOnline();
        if (p != null) com.valier.magic.codex.Codex.event(p, key);
    }

    @Override
    public Packet getDescriptionPacket() {
        NBTTagCompound tag = new NBTTagCompound();
        writeToNBT(tag);
        tag.setByte("Art", art);
        return new S35PacketUpdateTileEntity(xCoord, yCoord, zCoord, 1, tag);
    }

    @Override
    public void onDataPacket(NetworkManager net, S35PacketUpdateTileEntity pkt) {
        readFromNBT(pkt.func_148857_g());
        art = pkt.func_148857_g()
            .getByte("Art");
        clientState();
    }

    /** Client: the server's state just arrived (sounds that follow it start here). */
    protected void clientState() {}

    // ---- WAILA (EmbersWaila): small server data while a player looks at the block, lines on the client

    /** Ember that went in and out per second: the ember API, bursts, and what machines burn. */
    protected final FlowMeter flowIn = new FlowMeter(), flowOut = new FlowMeter();

    /** Counts ember that came in without {@link #addEmber} (bursts caught, EU turned into ember, emitter pulls). */
    protected void countIn(double amount) {
        if (amount > 0 && worldObj != null && !worldObj.isRemote) flowIn.add(MagicScheduler.INSTANCE.now(), amount);
    }

    /** Counts ember that went out without {@link #removeEmber} (bursts sent, ember burnt by a machine). */
    protected void countOut(double amount) {
        if (amount > 0 && worldObj != null && !worldObj.isRemote) flowOut.add(MagicScheduler.INSTANCE.now(), amount);
    }

    /**
     * Server: what WAILA shows for this block, only while a player looks at it, so keep it small. The base sends
     * ember, flows, tanks and up to 6 stacks; machines add their own and call this.
     */
    public void wailaData(NBTTagCompound t) {
        long now = MagicScheduler.INSTANCE.now();
        if (ember != null) {
            t.setDouble("E", ember.getEmber());
            t.setDouble("EC", ember.getEmberCapacity());
            t.setDouble("In", flowIn.perSecond(now));
            t.setDouble("Out", flowOut.perSecond(now));
        }
        if (this instanceof IFluidHandler fh) {
            NBTTagList tanks = new NBTTagList();
            FluidTankInfo[] infos = fh.getTankInfo(ForgeDirection.UNKNOWN);
            if (infos != null) for (int i = 0; i < infos.length && i < 6; i++) {
                NBTTagCompound k = new NBTTagCompound();
                if (infos[i].fluid != null && infos[i].fluid.getFluid() != null) {
                    k.setString(
                        "F",
                        infos[i].fluid.getFluid()
                            .getName());
                    k.setInteger("A", infos[i].fluid.amount);
                }
                k.setInteger("C", infos[i].capacity);
                tanks.appendTag(k);
            }
            t.setTag("Tanks", tanks);
        }
        if (this instanceof IInventory inv) {
            NBTTagList items = new NBTTagList();
            for (int i = 0; i < inv.getSizeInventory() && items.tagCount() < 6; i++) {
                ItemStack st = inv.getStackInSlot(i);
                if (st == null || st.getItem() == null) continue;
                NBTTagCompound k = stackTag(st);
                k.setInteger("N", st.stackSize);
                items.appendTag(k);
            }
            t.setTag("Items", items);
        }
    }

    /** Client: WAILA body lines from {@link #wailaData} (sneak for more). Machines add theirs first, then call this. */
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        if (t.hasKey("E")) {
            tip.add(EmbersWaila.tr("ember", fmt(t.getDouble("E")), fmt(t.getDouble("EC"))));
            double in = t.getDouble("In"), out = t.getDouble("Out");
            if (in > 0 || out > 0 || sneaking) tip.add(EmbersWaila.tr("flow", fmt(in), fmt(out)));
        }
        if (t.hasKey("Tanks")) {
            NBTTagList tanks = t.getTagList("Tanks", 10);
            for (int i = 0; i < tanks.tagCount(); i++) {
                NBTTagCompound k = tanks.getCompoundTagAt(i);
                Fluid f = k.hasKey("F") ? FluidRegistry.getFluid(k.getString("F")) : null;
                if (f != null) tip.add(
                    EmbersWaila
                        .tr("tank", f.getLocalizedName(new FluidStack(f, 1)), k.getInteger("A"), k.getInteger("C")));
                else if (sneaking) tip.add(EmbersWaila.tr("tank.empty", k.getInteger("C")));
            }
        }
        if (t.hasKey("Items") && (sneaking || showContents())) {
            NBTTagList items = t.getTagList("Items", 10);
            StringBuilder b = new StringBuilder();
            for (int i = 0; i < items.tagCount(); i++) {
                NBTTagCompound k = items.getCompoundTagAt(i);
                String name = stackName(k);
                if (name == null) continue;
                if (b.length() > 0) b.append(", ");
                b.append(k.getInteger("N"))
                    .append(" x ")
                    .append(name);
            }
            if (b.length() > 0) tip.add(EmbersWaila.tr("contents", b.toString()));
        }
    }

    /** Show the contents line without sneaking (machines whose contents are the point). */
    protected boolean showContents() {
        return false;
    }

    /** A stack as {Id, M} for WAILA (no NBT, so it stays small). */
    public static NBTTagCompound stackTag(ItemStack s) {
        NBTTagCompound k = new NBTTagCompound();
        if (s == null || s.getItem() == null) return k;
        k.setInteger("Id", Item.getIdFromItem(s.getItem()));
        k.setInteger("M", s.getItemDamage());
        return k;
    }

    /** The display name of a {@link #stackTag}, or null. */
    public static String stackName(NBTTagCompound k) {
        if (k == null || !k.hasKey("Id")) return null;
        Item it = Item.getItemById(k.getInteger("Id"));
        return it == null ? null : new ItemStack(it, 1, k.getInteger("M")).getDisplayName();
    }

    /** 1234.5 -> "1235", 12.34 -> "12.3", 0.25 -> "0.25". */
    public static String fmt(double v) {
        double a = Math.abs(v);
        if (a >= 100) return String.valueOf(Math.round(v));
        if (a >= 10) return String.format(Locale.ROOT, "%.1f", v);
        return String.format(Locale.ROOT, "%.2f", v);
    }

    /** 0.456 -> "46%". */
    public static String pct(double f) {
        return Math.round(Math.max(0, Math.min(1, f)) * 100) + "%";
    }

    /** Wakes the Embers machine at x, y, z, if there is one. */
    protected void wakeAt(int x, int y, int z) {
        if (worldObj == null || !worldObj.blockExists(x, y, z)) return;
        TileEntity te = worldObj.getTileEntity(x, y, z);
        if (te instanceof TileBase b) b.wake();
    }
}
