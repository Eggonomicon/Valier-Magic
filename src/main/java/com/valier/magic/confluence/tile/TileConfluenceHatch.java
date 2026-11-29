package com.valier.magic.confluence.tile;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.confluence.ConfluenceRites;
import com.valier.magic.confluence.IRite;
import com.valier.magic.confluence.RiteInfo;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.perf.MagicScheduler;

/**
 * The Confluence Hatch, set against a Confluence Stone: automation for the circle. Items and fluids come in from Valier
 * pipes, AE2 interfaces, GT pipes and covers or hoppers (slots 0-17, in only); when they hold every ingredient of a
 * Working or Calling and the stone is free, the hatch lays the centre item on the stone and the foci on empty plinths
 * and starts the rite. Results leave by slots 18-26 (out only). Quintessence piped in goes to the stone. An AE2
 * pattern can drive a circle this way like any machine. Sleeps until something arrives.
 */
public class TileConfluenceHatch extends TileBase implements ISidedInventory, IFluidHandler {

    public static final int IN = 18, OUT = 9;
    private final ItemStack[] slots = new ItemStack[IN + OUT];
    /** Self-tests and WAILA: rites started from this hatch. */
    public int started;
    public String lastRite;

    @Override
    public String costPart() {
        return "Confluence Circles";
    }

    /** The hatch beside this stone, or null. */
    public static TileConfluenceHatch near(TileConfluenceStone s) {
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            int x = s.xCoord + d.offsetX, y = s.yCoord + d.offsetY, z = s.zCoord + d.offsetZ;
            if (!s.getWorldObj()
                .blockExists(x, y, z)) continue;
            TileEntity te = s.getWorldObj()
                .getTileEntity(x, y, z);
            if (te instanceof TileConfluenceHatch h) return h;
        }
        return null;
    }

    public TileConfluenceStone stone() {
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            int x = xCoord + d.offsetX, y = yCoord + d.offsetY, z = zCoord + d.offsetZ;
            if (!worldObj.blockExists(x, y, z)) continue;
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (te instanceof TileConfluenceStone s) return s;
        }
        return null;
    }

    @Override
    protected int serverWork(long now) {
        boolean any = false;
        for (int i = 0; i < IN; i++) if (slots[i] != null) any = true;
        if (!any) return MagicScheduler.SLEEP;
        TileConfluenceStone s = stone();
        if (s == null) return MagicScheduler.SLEEP;
        melt(s);
        if (s.active() != null || s.getCentre() != null) return 100;
        for (IRite r : ConfluenceRites.all()) {
            if (r.kind() == RiteKind.VIGIL) continue;
            if (tryLay(s, r)) return 20;
        }
        return 100;
    }

    /** Quintessence crystals and clusters in the inputs melt into the stone's tank, while it has room. */
    private void melt(TileConfluenceStone s) {
        for (int i = 0; i < IN; i++) {
            int mb = com.valier.magic.confluence.quintessence.Quintessence.inItem(slots[i]);
            while (mb > 0 && slots[i] != null
                && s.quintTank()
                    .getCapacity()
                    - s.quintTank()
                        .getFluidAmount()
                    >= mb) {
                s.quintTank()
                    .fill(com.valier.magic.confluence.quintessence.Quintessence.stack(mb), true);
                take(i);
            }
        }
    }

    @Override
    public void wailaData(NBTTagCompound t) {
        t.setInteger("Started", started);
        if (lastRite != null) t.setString("Last", lastRite);
        t.setBoolean("Stone", stone() != null);
    }

    @Override
    public void wailaLines(NBTTagCompound t, java.util.List<String> tip, boolean sneaking) {
        tip.add(
            net.minecraft.util.StatCollector.translateToLocal(
                t.getBoolean("Stone") ? "valiermagic.confluence.waila.hatch.ok"
                    : "valiermagic.confluence.waila.hatch.nostone"));
        tip.add(
            net.minecraft.util.StatCollector
                .translateToLocalFormatted("valiermagic.confluence.waila.hatch.started", t.getInteger("Started")));
    }

    /** If the inputs hold rite r's ingredients and the circle has room, lays them out and starts it. */
    private boolean tryLay(TileConfluenceStone s, IRite r) {
        RiteInfo info = r.info();
        if (info == null) return false;
        List<ChunkCoordinates> free = new ArrayList<>();
        for (ChunkCoordinates p : s.plinths()) {
            TileEntity te = worldObj.getTileEntity(p.posX, p.posY, p.posZ);
            if (te instanceof TilePlinth pl && pl.item() == null) free.add(p);
        }
        if (free.size() < info.foci.size()) return false;
        // plan: which slot gives each ingredient (one item each)
        int[] used = new int[IN];
        Integer centreSlot = null;
        if (info.centre != null) {
            centreSlot = find(info.centre, used);
            if (centreSlot == null) return false;
            used[centreSlot]++;
        }
        List<Integer> fociSlots = new ArrayList<>();
        for (Object f : info.foci) {
            Integer i = find(f, used);
            if (i == null) return false;
            used[i]++;
            fociSlots.add(i);
        }
        ItemStack centre = centreSlot == null ? null : one(centreSlot);
        List<ItemStack> planned = new ArrayList<>();
        for (int i : fociSlots) planned.add(one(i));
        List<ItemStack> asFoci = new ArrayList<>(s.foci());
        int k = 0;
        for (int i = 0; i < asFoci.size() && k < planned.size(); i++)
            if (asFoci.get(i) == null) asFoci.set(i, planned.get(k++));
        if (!r.matches(centre, asFoci)) return false;
        // lay out
        if (centreSlot != null) take(centreSlot);
        s.setCentre(centre);
        for (int j = 0; j < fociSlots.size(); j++) {
            take(fociSlots.get(j));
            ChunkCoordinates p = free.get(j);
            ((TilePlinth) worldObj.getTileEntity(p.posX, p.posY, p.posZ)).setItem(planned.get(j));
        }
        String why = s.tryStart(null);
        if (why != null) {
            // not now (short of power, sky, cooldown...): take everything back and try later
            if (centre != null && s.getCentre() != null) {
                insert(s.getCentre());
                s.setCentre(null);
            }
            for (int j = 0; j < fociSlots.size(); j++) {
                ChunkCoordinates p = free.get(j);
                TilePlinth pl = (TilePlinth) worldObj.getTileEntity(p.posX, p.posY, p.posZ);
                if (pl.item() != null) {
                    insert(pl.item());
                    pl.setItem(null);
                }
            }
            return false;
        }
        started++;
        lastRite = r.id();
        markDirty();
        return true;
    }

    private Integer find(Object want, int[] used) {
        for (int i = 0; i < IN; i++) {
            ItemStack s = slots[i];
            if (s == null || s.stackSize - used[i] <= 0) continue;
            if (matches(want, s)) return i;
        }
        return null;
    }

    public static boolean matches(Object want, ItemStack s) {
        if (s == null || want == null) return false;
        if (want instanceof ItemStack w) return w.getItem() == s.getItem()
            && (w.getItemDamage() == OreDictionary.WILDCARD_VALUE || w.getItemDamage() == s.getItemDamage())
            && (!w.hasTagCompound() || ItemStack.areItemStackTagsEqual(w, s));
        if (want instanceof String ore) {
            for (int id : OreDictionary.getOreIDs(s)) if (OreDictionary.getOreName(id)
                .equals(ore)) return true;
        }
        return false;
    }

    private ItemStack one(int slot) {
        ItemStack c = slots[slot].copy();
        c.stackSize = 1;
        return c;
    }

    private void take(int slot) {
        slots[slot].stackSize--;
        if (slots[slot].stackSize <= 0) slots[slot] = null;
    }

    private void insert(ItemStack s) {
        for (int i = 0; i < IN && s != null; i++) {
            if (slots[i] == null) {
                slots[i] = s;
                s = null;
            } else if (slots[i].isItemEqual(s) && ItemStack.areItemStackTagsEqual(slots[i], s)
                && slots[i].stackSize < slots[i].getMaxStackSize()) {
                    slots[i].stackSize++;
                    s.stackSize--;
                    if (s.stackSize <= 0) s = null;
                }
        }
        if (s != null) worldObj.spawnEntityInWorld(
            new net.minecraft.entity.item.EntityItem(worldObj, xCoord + 0.5, yCoord + 1.2, zCoord + 0.5, s));
    }

    /** A result for the output slots; false (and the stack shrunk to what's left) if they're full. */
    public boolean offerOutput(ItemStack result) {
        ItemStack left = result.copy();
        for (int i = IN; i < IN + OUT && left != null; i++) {
            ItemStack s = slots[i];
            if (s == null) {
                slots[i] = left;
                left = null;
            } else if (s.isItemEqual(left) && ItemStack.areItemStackTagsEqual(s, left)) {
                int move = Math.min(left.stackSize, s.getMaxStackSize() - s.stackSize);
                s.stackSize += move;
                left.stackSize -= move;
                if (left.stackSize <= 0) left = null;
            }
        }
        markDirty();
        if (left == null) return true;
        result.stackSize = left.stackSize;
        return false;
    }

    // ---- slots
    private static final int[] ALL = new int[IN + OUT];

    static {
        for (int i = 0; i < ALL.length; i++) ALL[i] = i;
    }

    @Override
    public int[] getAccessibleSlotsFromSide(int side) {
        return ALL;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack s, int side) {
        return slot < IN;
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack s, int side) {
        return slot >= IN;
    }

    @Override
    public int getSizeInventory() {
        return IN + OUT;
    }

    @Override
    public ItemStack getStackInSlot(int i) {
        return slots[i];
    }

    @Override
    public ItemStack decrStackSize(int i, int n) {
        if (slots[i] == null) return null;
        ItemStack out = slots[i].splitStack(Math.min(n, slots[i].stackSize));
        if (slots[i].stackSize <= 0) slots[i] = null;
        markDirty();
        return out;
    }

    @Override
    public ItemStack getStackInSlotOnClosing(int i) {
        return null;
    }

    @Override
    public void setInventorySlotContents(int i, ItemStack s) {
        slots[i] = s;
        markDirty();
        if (i < IN) wake();
    }

    @Override
    public String getInventoryName() {
        return "valiermagic.confluence_hatch";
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
        return p.getDistanceSq(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5) <= 64;
    }

    @Override
    public void openInventory() {}

    @Override
    public void closeInventory() {}

    @Override
    public boolean isItemValidForSlot(int i, ItemStack s) {
        return i < IN;
    }

    @Override
    public void markDirty() {
        super.markDirty();
    }

    // ---- fluids: straight to and from the stone
    @Override
    public int fill(ForgeDirection from, FluidStack res, boolean doFill) {
        TileConfluenceStone s = stone();
        return s == null ? 0 : s.fill(ForgeDirection.UNKNOWN, res, doFill);
    }

    @Override
    public FluidStack drain(ForgeDirection from, FluidStack res, boolean doDrain) {
        TileConfluenceStone s = stone();
        return s == null ? null : s.drain(ForgeDirection.UNKNOWN, res, doDrain);
    }

    @Override
    public FluidStack drain(ForgeDirection from, int max, boolean doDrain) {
        TileConfluenceStone s = stone();
        return s == null ? null : s.drain(ForgeDirection.UNKNOWN, max, doDrain);
    }

    @Override
    public boolean canFill(ForgeDirection from, Fluid fluid) {
        TileConfluenceStone s = stone();
        return s != null && s.canFill(ForgeDirection.UNKNOWN, fluid);
    }

    @Override
    public boolean canDrain(ForgeDirection from, Fluid fluid) {
        TileConfluenceStone s = stone();
        return s != null && s.canDrain(ForgeDirection.UNKNOWN, fluid);
    }

    @Override
    public FluidTankInfo[] getTankInfo(ForgeDirection from) {
        TileConfluenceStone s = stone();
        return s == null ? new FluidTankInfo[0] : s.getTankInfo(ForgeDirection.UNKNOWN);
    }

    // ---- NBT
    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NBTTagList l = new NBTTagList();
        for (int i = 0; i < slots.length; i++) if (slots[i] != null) {
            NBTTagCompound t = slots[i].writeToNBT(new NBTTagCompound());
            t.setByte("Slot", (byte) i);
            l.appendTag(t);
        }
        tag.setTag("Slots", l);
        tag.setInteger("Started", started);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        java.util.Arrays.fill(slots, null);
        NBTTagList l = tag.getTagList("Slots", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound t = l.getCompoundTagAt(i);
            int s = t.getByte("Slot") & 255;
            if (s < slots.length) slots[s] = ItemStack.loadItemStackFromNBT(t);
        }
        started = tag.getInteger("Started");
    }
}
