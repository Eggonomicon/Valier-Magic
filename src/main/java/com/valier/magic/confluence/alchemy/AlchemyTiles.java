package com.valier.magic.confluence.alchemy;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.Teams;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

/** The two elixir machines: the Conjoining Vessel (LV) and the Vapour Censer (HV). */
public final class AlchemyTiles {

    private AlchemyTiles() {}

    /** Brews done (self-tests). */
    public static long brews, spoils, pulses;

    /** The aspect of an aspect salt, or null. */
    public static Aspect saltAspect(ItemStack s) {
        if (s == null || s.getItem() != ConfluenceContent.aspectSalt) return null;
        return Aspect.byMeta(s.getItemDamage());
    }

    /**
     * The Conjoining Vessel: one star salt, one ember salt and 1,000 mB of water become 500 mB of their essence over 10
     * seconds, for 2 ember a tick (half the Athanor's yield and no Quintessence). If the ember runs out mid-brew the
     * batch spoils into Muddied Essence, which the Athanor's Calcination turns back into salts. Salts go in by hand,
     * hopper or pipe (any side); water in by pipe; essence out by pipe or into an Ampoule (right-click).
     */
    public static final class Vessel extends TileBase
        implements ISidedInventory, IFluidHandler, IEmberStorage, IEmberPacketTarget {

        public static final int WATER = 1000, YIELD = 500, TICKS = 200;
        public static final double EMBER_PER_TICK = 2;
        public final FluidTank water = new FluidTank(4000), out = new FluidTank(4000);
        final ItemStack[] slots = new ItemStack[2];
        /** The brew underway (the essence it will make), and its progress. */
        public Essences.Essence brewing;
        public int progress;
        /** The brew lost its ember: it comes out as Muddied Essence. */
        public boolean spoilt;
        /** What the brew underway makes: 500 mB from water, 1,000 from Elixir Base. */
        public int batch = YIELD;

        /** 1,000 mB of essence from Elixir Base, 500 from water. */
        public static int yieldOf(FluidStack base) {
            return base != null && base.getFluid() == EmberDistillation.elixirBase ? 2 * YIELD : YIELD;
        }

        public Vessel() {
            ember = new EmberStorage(4000);
        }

        @Override
        public String costPart() {
            return "Elixir machines";
        }

        @Override
        protected int serverWork(long now) {
            int dt = elapsed(now, 20);
            if (brewing != null) {
                if (!spoilt) {
                    double need = EMBER_PER_TICK * dt;
                    if (removeEmber(need, true) + 1e-9 < need) {
                        spoilt = true; // the power went out: the brew spoils
                        spoils++;
                        syncSoon();
                    } else {
                        removeEmber(need, false);
                        progress += dt;
                        if (progress < TICKS) return Math.min(20, TICKS - progress);
                    }
                }
                FluidStack made = spoilt ? new FluidStack(AthanorContent.muddied, YIELD)
                    : new FluidStack(brewing, batch);
                if (!emit(made)) return MagicScheduler.SLEEP; // waits while the output is full (a drain wakes it)
                if (!spoilt) brews++;
                brewing = null;
                spoilt = false;
                progress = 0;
                syncSoon();
            }
            Essences.Essence next = recipe();
            if (next == null) return MagicScheduler.SLEEP;
            if (out.getFluidAmount() > 0 && out.getFluid()
                .getFluid() != next) return MagicScheduler.SLEEP;
            int yield = yieldOf(water.getFluid());
            if (out.getCapacity() - out.getFluidAmount() < yield) return MagicScheduler.SLEEP;
            if (getEmber() < EMBER_PER_TICK * 20) return MagicScheduler.SLEEP; // a second of ember to start
            decrStackSize(0, 1);
            decrStackSize(1, 1);
            water.drain(WATER, true);
            batch = yield;
            brewing = next;
            progress = 0;
            syncSoon();
            return 20;
        }

        /** The essence the salts and water in it would make now, or null. */
        /** Both sides: a sound brew is under way (the art's glow). */
        public boolean shownWorking() {
            return brewing != null && !spoilt;
        }

        Essences.Essence recipe() {
            if (water.getFluidAmount() < WATER) return null;
            Aspect a = saltAspect(slots[0]), b = saltAspect(slots[1]);
            if (a == null || b == null) return null;
            Aspect star = a.art == Aspect.Art.STAR ? a : b, emb = a.art == Aspect.Art.EMBER ? a : b;
            if (star.art != Aspect.Art.STAR || emb.art != Aspect.Art.EMBER) return null;
            return Essences.get(star, emb);
        }

        boolean emit(FluidStack f) {
            if (out.fill(f, false) < f.amount) return false;
            out.fill(f, true);
            return true;
        }

        @Override
        protected void onEmberChanged() {
            if (brewing == null) wake(); // a running brew draws its own ember; only an idle Vessel waits for it
        }

        /** A hopper tops a stack up in place and only calls this: an idle Vessel looks at its inputs again. */
        @Override
        public void markDirty() {
            super.markDirty();
            if (brewing == null && worldObj != null && !worldObj.isRemote) wake();
        }

        @Override
        public double receivePacket(double amount) {
            return addEmber(amount, false);
        }

        @Override
        public boolean wantsPacket() {
            return getEmber() < getEmberCapacity();
        }

        // ---- inventory: slot 0 and 1 take aspect salts (one star, one ember)
        @Override
        public int[] getAccessibleSlotsFromSide(int side) {
            return new int[] { 0, 1 };
        }

        @Override
        public boolean canInsertItem(int slot, ItemStack s, int side) {
            return isItemValidForSlot(slot, s);
        }

        @Override
        public boolean canExtractItem(int slot, ItemStack s, int side) {
            return false;
        }

        @Override
        public int getSizeInventory() {
            return 2;
        }

        @Override
        public ItemStack getStackInSlot(int i) {
            return slots[i];
        }

        @Override
        public ItemStack decrStackSize(int i, int n) {
            if (slots[i] == null) return null;
            ItemStack r = slots[i].splitStack(Math.min(n, slots[i].stackSize));
            if (slots[i].stackSize <= 0) slots[i] = null;
            markDirty();
            return r;
        }

        @Override
        public ItemStack getStackInSlotOnClosing(int i) {
            return null;
        }

        @Override
        public void setInventorySlotContents(int i, ItemStack s) {
            slots[i] = s;
            markDirty();
            wake();
        }

        @Override
        public String getInventoryName() {
            return "valiermagic.conjoining_vessel";
        }

        @Override
        public boolean hasCustomInventoryName() {
            return false;
        }

        @Override
        public int getInventoryStackLimit() {
            return 64;
        }

        @Override
        public boolean isUseableByPlayer(EntityPlayer p) {
            return p.getDistanceSq(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5) < 64;
        }

        @Override
        public void openInventory() {}

        @Override
        public void closeInventory() {}

        /** Slot 0 holds the star salt, slot 1 the ember salt. */
        @Override
        public boolean isItemValidForSlot(int i, ItemStack s) {
            Aspect a = saltAspect(s);
            if (a == null) return false;
            if (a.art != (i == 0 ? Aspect.Art.STAR : Aspect.Art.EMBER)) return false;
            return slots[i] == null || slots[i].getItemDamage() == s.getItemDamage();
        }

        /** Puts a salt from a hand into its slot; returns what's left. */
        public ItemStack insert(ItemStack s) {
            for (int i = 0; i < 2; i++) {
                if (!isItemValidForSlot(i, s)) continue;
                int room = 64 - (slots[i] == null ? 0 : slots[i].stackSize), n = Math.min(room, s.stackSize);
                if (n <= 0) continue;
                if (slots[i] == null) {
                    slots[i] = s.copy();
                    slots[i].stackSize = n;
                } else slots[i].stackSize += n;
                s.stackSize -= n;
                markDirty();
                wake();
                return s.stackSize <= 0 ? null : s;
            }
            return s;
        }

        // ---- fluids: water in, essence (or muddied) out
        @Override
        public int fill(ForgeDirection from, FluidStack res, boolean doFill) {
            if (res == null || res.getFluid() != FluidRegistry.WATER && res.getFluid() != EmberDistillation.elixirBase)
                return 0;
            int n = water.fill(res, doFill);
            if (doFill && n > 0 && brewing == null) wake();
            return n;
        }

        @Override
        public FluidStack drain(ForgeDirection from, FluidStack res, boolean doDrain) {
            if (res == null || out.getFluid() == null || !res.isFluidEqual(out.getFluid())) return null;
            return drain(from, res.amount, doDrain);
        }

        @Override
        public FluidStack drain(ForgeDirection from, int max, boolean doDrain) {
            FluidStack d = out.drain(max, doDrain);
            if (doDrain && d != null && (brewing == null || progress >= TICKS || spoilt)) wake(); // room for a result
            return d;
        }

        @Override
        public boolean canFill(ForgeDirection from, Fluid f) {
            return f == FluidRegistry.WATER || f == EmberDistillation.elixirBase;
        }

        @Override
        public boolean canDrain(ForgeDirection from, Fluid f) {
            return true;
        }

        @Override
        public FluidTankInfo[] getTankInfo(ForgeDirection from) {
            return new FluidTankInfo[] { water.getInfo(), out.getInfo() };
        }

        @Override
        public void wailaData(NBTTagCompound t) {
            if (brewing != null) {
                t.setString("Brewing", brewing.getName());
                t.setInteger("Pct", progress * 100 / TICKS);
            }
            super.wailaData(t);
        }

        @Override
        public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
            Fluid b = t.hasKey("Brewing") ? FluidRegistry.getFluid(t.getString("Brewing")) : null;
            if (b != null) tip.add(
                StatCollector.translateToLocalFormatted(
                    "valiermagic.vessel.brewing",
                    b.getLocalizedName(new FluidStack(b, 1)),
                    t.getInteger("Pct")));
            super.wailaLines(t, tip, sneaking);
        }

        @Override
        public void writeToNBT(NBTTagCompound tag) {
            super.writeToNBT(tag);
            tag.setTag("Water", water.writeToNBT(new NBTTagCompound()));
            tag.setTag("Out", out.writeToNBT(new NBTTagCompound()));
            NBTTagList l = new NBTTagList();
            for (int i = 0; i < 2; i++) if (slots[i] != null) {
                NBTTagCompound c = slots[i].writeToNBT(new NBTTagCompound());
                c.setByte("Slot", (byte) i);
                l.appendTag(c);
            }
            tag.setTag("Items", l);
            if (brewing != null) tag.setString("Brewing", brewing.getName());
            tag.setInteger("Progress", progress);
            tag.setBoolean("Spoilt", spoilt);
            tag.setInteger("Batch", batch);
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            water.readFromNBT(tag.getCompoundTag("Water"));
            out.readFromNBT(tag.getCompoundTag("Out"));
            slots[0] = slots[1] = null;
            NBTTagList l = tag.getTagList("Items", 10);
            for (int i = 0; i < l.tagCount(); i++) {
                NBTTagCompound c = l.getCompoundTagAt(i);
                int s = c.getByte("Slot");
                if (s >= 0 && s < 2) slots[s] = ItemStack.loadItemStackFromNBT(c);
            }
            Fluid b = tag.hasKey("Brewing") ? FluidRegistry.getFluid(tag.getString("Brewing")) : null;
            brewing = b instanceof Essences.Essence e ? e : null;
            progress = tag.getInteger("Progress");
            spoilt = tag.getBoolean("Spoilt");
            batch = tag.hasKey("Batch") ? tag.getInteger("Batch") : YIELD;
        }
    }

    /**
     * The Vapour Censer: holds up to 8,000 mB of one essence and, every 20 seconds while one of its owner's team is
     * within 8 blocks (16 with the Copper modifier), spends 50 mB and 100 ember to give each of them its effect for 45
     * seconds (the modifiers apply). Nobody near, nothing spent. Only the owner's team: it never touches anyone else.
     */
    public static final class Censer extends TileBase implements IFluidHandler, IEmberStorage, IEmberPacketTarget {

        public static final int PERIOD = 400, COST_MB = 50, BASE_TICKS = 900;
        public static final double COST_EMBER = 100;
        /** Self-tests: the players every Censer's own timed pulses look at (null: the world's). */
        public static Iterable<?> testPlayers;
        public final FluidTank tank = new FluidTank(8000);
        /** Asleep for want of essence, ember or an owner: only then does an arrival wake it (its pulses keep time). */
        boolean idle = true;
        /** World time of the next pulse: it never pulses sooner, however it is woken (syncs, arrivals). */
        long nextPulse;
        /** Players it reached on its last pulse; pulses it made. */
        public int lastReached, made;

        /** Both sides: its last pulse reached someone (the art's glow). */
        private boolean reached;

        public boolean shownWorking() {
            return reached;
        }

        private void reached(boolean now) {
            if (now == reached) return;
            reached = now;
            syncSoon();
        }

        public Censer() {
            ember = new EmberStorage(10_000);
        }

        @Override
        public String costPart() {
            return "Elixir machines";
        }

        public Essences.Essence essence() {
            return Essences.of(tank.getFluid());
        }

        public int radius() {
            Essences.Essence e = essence();
            return e != null && e.ember == Aspect.COPPER ? 16 : 8;
        }

        @Override
        protected int serverWork(long now) {
            Essences.Essence e = essence();
            if (e == null || tank.getFluidAmount() < COST_MB || getEmber() < COST_EMBER || owner == null) {
                idle = true;
                reached(false);
                return MagicScheduler.SLEEP;
            }
            idle = false;
            if (now < nextPulse) return (int) Math.min(PERIOD, nextPulse - now);
            boolean hit = pulse(e, testPlayers != null ? testPlayers : worldObj.playerEntities);
            nextPulse = now + (hit ? PERIOD : 100); // nobody near: look again in 5 s
            return (int) (nextPulse - now);
        }

        /** One pulse now over these players; false if none of the team was in reach (nothing spent). */
        public boolean pulse(Essences.Essence e, Iterable<?> players) {
            int r = radius(), level = Essences.level(e), ticks = Essences.ticks(e, BASE_TICKS);
            boolean steady = e.ember == Aspect.LEAD;
            double cx = xCoord + 0.5, cy = yCoord + 0.5, cz = zCoord + 0.5;
            int n = 0;
            for (Object o : players) {
                if (!(o instanceof EntityPlayer p) || p.getDistanceSq(cx, cy, cz) > r * r) continue;
                if (!Teams.same(owner, p.getUniqueID())) continue;
                Essences.give(p, e, level, ticks, steady);
                n++;
            }
            lastReached = n;
            reached(n > 0);
            if (n == 0) return false;
            tank.drain(COST_MB, true);
            removeEmber(COST_EMBER, false);
            pulses++;
            made++;
            syncSoon();
            return true;
        }

        @Override
        protected void onEmberChanged() {
            if (idle) wake();
        }

        @Override
        public double receivePacket(double amount) {
            return addEmber(amount, false);
        }

        @Override
        public boolean wantsPacket() {
            return getEmber() < getEmberCapacity();
        }

        @Override
        public int fill(ForgeDirection from, FluidStack res, boolean doFill) {
            if (Essences.of(res) == null) return 0;
            int n = tank.fill(res, doFill);
            if (doFill && n > 0 && idle) wake();
            return n;
        }

        @Override
        public FluidStack drain(ForgeDirection from, FluidStack res, boolean doDrain) {
            return null;
        }

        @Override
        public FluidStack drain(ForgeDirection from, int max, boolean doDrain) {
            return null;
        }

        @Override
        public boolean canFill(ForgeDirection from, Fluid f) {
            return f instanceof Essences.Essence;
        }

        @Override
        public boolean canDrain(ForgeDirection from, Fluid f) {
            return false;
        }

        @Override
        public FluidTankInfo[] getTankInfo(ForgeDirection from) {
            return new FluidTankInfo[] { tank.getInfo() };
        }

        @Override
        public void wailaData(NBTTagCompound t) {
            t.setInteger("Reach", radius());
            t.setInteger("Last", lastReached);
            super.wailaData(t);
        }

        @Override
        public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
            tip.add(
                StatCollector.translateToLocalFormatted(
                    "valiermagic.censer.reach",
                    t.getInteger("Reach"),
                    t.getInteger("Last")));
            super.wailaLines(t, tip, sneaking);
        }

        @Override
        public void writeToNBT(NBTTagCompound tag) {
            super.writeToNBT(tag);
            tag.setBoolean("Reached", reached);
            tag.setTag("Tank", tank.writeToNBT(new NBTTagCompound()));
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            reached = tag.getBoolean("Reached");
            tank.readFromNBT(tag.getCompoundTag("Tank"));
        }
    }
}
