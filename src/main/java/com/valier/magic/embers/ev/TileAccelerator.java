package com.valier.magic.embers.ev;

import java.util.List;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.tile.Accelerators;
import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.perf.MagicScheduler;

import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;

/**
 * Combustion Chamber and Catalytic Plug (EV): set against an Embers machine (Melter bottom, Stamper, Mixer bottom, Heat
 * Coil, Ember Injector, Exchange Tablet), they make it work faster while it works, burning what is in them for it
 * ({@link Accelerators}). They never run on their own.
 * <ul>
 * <li>Combustion Chamber: any furnace fuel (no containers); one item speeds a machine up for its burn time over
 * {@code combustionFuelDivisor} ticks (coal: 400), x{@code combustionSpeed}. It leaves GregTech ash (one per
 * {@code ashPerBurn} furnace ticks burnt) in its ash slot for pipes to take.</li>
 * <li>Catalytic Plug: redstone (200 ticks), sulfur (300), glowstone (600) or blaze powder (800),
 * x{@code catalyticSpeed}.</li>
 * </ul>
 * Only the best of each kind on a machine counts; both together are capped at {@code acceleratorCap}.
 */
public class TileAccelerator extends TileInventory implements Accelerators.Accelerator {

    public static final int FUEL = 0, ASH = 1;
    /** 0 Combustion Chamber, 1 Catalytic Plug. */
    private int kind = -1;
    /** Machine ticks of speed paid for and not used yet. */
    private double burn;
    private double ashBurnt;
    /** Self-tests: items burnt and machine ticks sped up. */
    public int used;
    public long ran;

    public TileAccelerator() {
        super(2);
    }

    public TileAccelerator(int kind) {
        this();
        this.kind = kind;
    }

    @Override
    public int kind() {
        if (kind < 0 && worldObj != null) kind = getBlockType() == EvContent.catalyticPlug ? 1 : 0;
        return Math.max(0, kind);
    }

    public boolean combustion() {
        return kind() == 0;
    }

    public double speed() {
        return combustion() ? EvConfig.combustionSpeed : EvConfig.catalyticSpeed;
    }

    /** Machine ticks one item of this fuel or catalyst gives, or 0. */
    public double ticksOf(ItemStack s) {
        if (s == null) return 0;
        if (combustion()) {
            if (s.getItem()
                .getContainerItem(s) != null) return 0; // lava buckets and the like: no empty containers to keep
            int t = TileEntityFurnace.getItemBurnTime(s);
            return t <= 0 ? 0 : t / Math.max(0.01, EvConfig.combustionFuelDivisor);
        }
        if (s.getItem() == Items.blaze_powder) return 800;
        for (int id : OreDictionary.getOreIDs(s)) {
            String n = OreDictionary.getOreName(id);
            if ("dustRedstone".equals(n)) return 200;
            if ("dustSulfur".equals(n)) return 300;
            if ("dustGlowstone".equals(n)) return 600;
        }
        return 0;
    }

    @Override
    public double boost(int ticks, boolean simulate) {
        if (speed() <= 1) return 1;
        if (burn >= ticks) {
            if (!simulate) pay(ticks);
            return speed();
        }
        ItemStack f = slots[FUEL];
        double per = ticksOf(f);
        if (per <= 0) {
            if (burn <= 0) return 1;
            if (!simulate) pay(burn); // the last of it
            return speed();
        }
        if (simulate) return speed();
        while (burn < ticks && slots[FUEL] != null && per > 0) {
            if (combustion()) ash(TileEntityFurnace.getItemBurnTime(slots[FUEL]));
            burn += per;
            used++;
            decrStackSize(FUEL, 1);
        }
        pay(Math.min(ticks, burn));
        return speed();
    }

    private void pay(double ticks) {
        artWork(30);
        burn = Math.max(0, burn - ticks);
        ran += Math.round(ticks);
        markDirty();
    }

    private void ash(int furnaceTicks) {
        ashBurnt += furnaceTicks;
        while (ashBurnt >= EvConfig.ashPerBurn) {
            ashBurnt -= EvConfig.ashPerBurn;
            ItemStack ash = GTOreDictUnificator.get(OrePrefixes.dust, Materials.Ash, 1);
            if (ash == null) return;
            if (slots[ASH] == null) slots[ASH] = ash.copy();
            else if (slots[ASH].isItemEqual(ash) && slots[ASH].stackSize < 64) slots[ASH].stackSize++;
            // a full ash slot: the ash is lost
        }
    }

    /** Machine ticks of speed it holds now (paid, plus what its fuel slot holds). */
    public double stored() {
        return burn + (slots[FUEL] == null ? 0 : ticksOf(slots[FUEL]) * slots[FUEL].stackSize);
    }

    @Override
    protected int serverWork(long now) {
        return MagicScheduler.SLEEP; // machines pay it as they work
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack s) {
        return slot == FUEL && ticksOf(s) > 0;
    }

    @Override
    protected int[] handInsertSlots() {
        return new int[] { FUEL };
    }

    @Override
    protected int[] handTakeSlots() {
        return new int[] { ASH, FUEL };
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return combustion() ? new int[] { FUEL, ASH } : new int[] { FUEL };
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return slot == FUEL && isItemValidForSlot(slot, s);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return slot == ASH;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setDouble("Burn", burn);
        tag.setDouble("AshBurnt", ashBurnt);
        tag.setInteger("Used", used);
        tag.setLong("Ran", ran);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        burn = tag.getDouble("Burn");
        ashBurnt = tag.getDouble("AshBurnt");
        used = tag.getInteger("Used");
        ran = tag.getLong("Ran");
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setDouble("Left", stored());
        t.setDouble("Speed", Math.min(speed(), Accelerators.cap));
        t.setLong("Ran", ran);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        double left = t.getDouble("Left");
        if (left > 0) tip.add(EmbersWaila.tr("ev.accel.ready", fmt(t.getDouble("Speed")), Math.round(left / 20)));
        else tip.add(EmbersWaila.tr(combustion() ? "ev.accel.no_fuel" : "ev.accel.no_catalyst"));
        tip.add(EmbersWaila.tr("ev.accel.cap", fmt(Accelerators.cap)));
        if (sneaking) tip.add(EmbersWaila.tr("ev.accel.ran", Math.round(t.getLong("Ran") / 20.0)));
        super.wailaLines(t, tip, sneaking);
    }

    @Override
    protected boolean showContents() {
        return true;
    }
}
