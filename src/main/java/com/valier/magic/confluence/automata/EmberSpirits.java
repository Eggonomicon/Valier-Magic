package com.valier.magic.confluence.automata;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidHandler;

import com.valier.magic.confluence.gear.ConfluenceForces;

/**
 * Embers' ember-led spirit jobs (1.4) beside the Courier: the Pourer, the Stoker, the Hand and the Breaker. Each works
 * from the lantern's position: what is under it is the source, the block over it is the one it acts on.
 */
public final class EmberSpirits {

    private EmberSpirits() {}

    /** Self-tests: work done. */
    public static long poured, stoked, handled, broken;

    /** Remembers up to 16 target positions of a kind, finding 64 places a wake. */
    static List<int[]> targets(ILanternView l, String key, java.util.function.Predicate<Object> isTarget) {
        World w = l.world();
        NBTTagCompound d = l.data();
        NBTTagList found = d.getTagList(key, 11);
        List<int[]> out = new ArrayList<>();
        for (int i = 0; i < found.tagCount(); i++) out.add(found.func_150306_c(i));
        for (int i = 0; i < 64 && out.size() < 16; i++) {
            int[] c = l.nextCursor();
            int x = l.x() + c[0], y = l.y() + c[1], z = l.z() + c[2];
            if (x == l.x() && z == l.z() && (y == l.y() - 1 || y == l.y())) continue;
            if (!w.blockExists(x, y, z) || !isTarget.test(w.getTileEntity(x, y, z))) continue;
            boolean known = false;
            for (int[] t : out) if (t[0] == x && t[1] == y && t[2] == z) known = true;
            if (!known) out.add(new int[] { x, y, z });
        }
        NBTTagList save = new NBTTagList();
        for (int[] t : out) save.appendTag(new NBTTagIntArray(t));
        d.setTag(key, save);
        return out;
    }

    /**
     * The Pourer (Octans + Copper, MV): moves fluid from the tank under the lantern into tanks in reach that already
     * hold that fluid (Quintessence included), 250 mB an age a second, 1 ember a 100 mB.
     */
    public static final class Pourer implements ISpiritJob {

        @Override
        public String id() {
            return "confluence.pourer";
        }

        @Override
        public int opens() {
            return 2;
        }

        @Override
        public int work(ILanternView l, long now) {
            World w = l.world();
            if (!(w.getTileEntity(l.x(), l.y() - 1, l.z()) instanceof IFluidHandler src)) return 100;
            FluidStack have = src.drain(ForgeDirection.UP, 250 * l.age(), false);
            if (have == null || have.amount <= 0) return 60;
            int done = 0;
            for (int[] t : targets(l, "Tanks", o -> o instanceof IFluidHandler)) {
                if (!(w.getTileEntity(t[0], t[1], t[2]) instanceof IFluidHandler dst) || dst == src) continue;
                if (!holds(dst, have)) continue;
                int room = dst.fill(ForgeDirection.UNKNOWN, have, false);
                if (room <= 0) continue;
                double cost = Math.ceil(room / 100.0);
                if (!l.take(cost, 0, 0, true)) return 40;
                FluidStack got = src.drain(ForgeDirection.UP, room, true);
                if (got == null) break;
                int put = dst.fill(ForgeDirection.UNKNOWN, got, true);
                l.take(Math.ceil(put / 100.0), 0, 0, false);
                done += put;
                poured += put;
                have = src.drain(ForgeDirection.UP, 250 * l.age() - done, false);
                if (have == null || have.amount <= 0) break;
            }
            return done > 0 ? 20 : 60;
        }

        static boolean holds(IFluidHandler h, FluidStack f) {
            net.minecraftforge.fluids.FluidTankInfo[] info = h.getTankInfo(ForgeDirection.UNKNOWN);
            if (info == null) return false;
            for (net.minecraftforge.fluids.FluidTankInfo i : info)
                if (i != null && i.fluid != null && i.fluid.isFluidEqual(f)) return true;
            return false;
        }
    }

    /**
     * The Stoker (Fornax + Dawnstone, MV): keeps the furnaces in reach fed from the inventory under the lantern (any
     * furnace fuel), and takes their finished smelting back into it, 4 items an age a second, 1 ember an item.
     */
    public static final class Stoker implements ISpiritJob {

        @Override
        public String id() {
            return "confluence.stoker";
        }

        @Override
        public int opens() {
            return 2;
        }

        @Override
        public int work(ILanternView l, long now) {
            World w = l.world();
            if (!(w.getTileEntity(l.x(), l.y() - 1, l.z()) instanceof IInventory src)) return 100;
            int budget = 4 * l.age(), did = 0;
            for (int[] t : targets(l, "Furnaces", o -> o instanceof TileEntityFurnace)) {
                if (did >= budget) break;
                if (!(w.getTileEntity(t[0], t[1], t[2]) instanceof TileEntityFurnace f)) continue;
                // finished smelting back
                ItemStack out = f.getStackInSlot(2);
                if (out != null && l.take(1, 0, 0, true)) {
                    int n = Math.min(out.stackSize, budget - did), put = putInto(src, out, n);
                    if (put > 0) {
                        f.decrStackSize(2, put);
                        l.take(put, 0, 0, false);
                        did += put;
                        stoked += put;
                    }
                }
                // fuel in
                ItemStack fuel = f.getStackInSlot(1);
                if (fuel != null && fuel.stackSize >= 8) continue;
                for (int s = 0; s < src.getSizeInventory() && did < budget; s++) {
                    ItemStack st = src.getStackInSlot(s);
                    if (st == null || !TileEntityFurnace.isItemFuel(st)) continue;
                    if (fuel != null && (!fuel.isItemEqual(st) || !ItemStack.areItemStackTagsEqual(fuel, st))) continue;
                    if (!l.take(1, 0, 0, true)) return 40;
                    int n = Math.min(Math.min(8 - (fuel == null ? 0 : fuel.stackSize), st.stackSize), budget - did);
                    if (n <= 0) break;
                    ItemStack moved = src.decrStackSize(s, n);
                    if (fuel == null) f.setInventorySlotContents(1, moved);
                    else fuel.stackSize += moved.stackSize;
                    l.take(moved.stackSize, 0, 0, false);
                    did += moved.stackSize;
                    stoked += moved.stackSize;
                    break;
                }
            }
            return did > 0 ? 20 : 60;
        }

        /** Puts up to {@code n} of {@code like} into an inventory (stacks of it first, then empty slots). */
        static int putInto(IInventory inv, ItemStack like, int n) {
            int left = n;
            for (int pass = 0; pass < 2 && left > 0; pass++)
                for (int i = 0; i < inv.getSizeInventory() && left > 0; i++) {
                    ItemStack s = inv.getStackInSlot(i);
                    if (pass == 0 && s != null && s.isItemEqual(like) && ItemStack.areItemStackTagsEqual(s, like)) {
                        int k = Math
                            .min(left, Math.min(s.getMaxStackSize(), inv.getInventoryStackLimit()) - s.stackSize);
                        if (k > 0) {
                            s.stackSize += k;
                            left -= k;
                        }
                    } else if (pass == 1 && s == null && inv.isItemValidForSlot(i, like)) {
                        ItemStack c = like.copy();
                        c.stackSize = Math.min(left, like.getMaxStackSize());
                        inv.setInventorySlotContents(i, c);
                        left -= c.stackSize;
                    }
                }
            if (left < n) inv.markDirty();
            return n - left;
        }
    }

    /**
     * The Hand (Horologium + Iron, EV): once every 2 seconds, uses the first item in the inventory under the lantern
     * on the block over it, as its owner (claims and protection see the owner), 20 ember a use.
     */
    public static final class Hand implements ISpiritJob {

        @Override
        public String id() {
            return "confluence.hand";
        }

        @Override
        public int opens() {
            return 4;
        }

        @Override
        public int work(ILanternView l, long now) {
            World w = l.world();
            if (!(w.getTileEntity(l.x(), l.y() - 1, l.z()) instanceof IInventory src)) return 100;
            int slot = -1;
            for (int i = 0; i < src.getSizeInventory(); i++) if (src.getStackInSlot(i) != null) {
                slot = i;
                break;
            }
            if (slot < 0 || !l.take(20, 0, 0, true)) return 60;
            EntityPlayer p = l.asOwner();
            if (!(p instanceof EntityPlayerMP mp)) return 100;
            int x = l.x(), y = l.y() + 1, z = l.z();
            if (!ConfluenceForces.mayChange(p, x, y, z)) return 200;
            ItemStack use = src.getStackInSlot(slot);
            mp.setPosition(x + 0.5, y + 1.5, z + 0.5);
            mp.inventory.setInventorySlotContents(mp.inventory.currentItem, use);
            boolean did = mp.theItemInWorldManager.activateBlockOrUseItem(mp, w, use, x, y, z, 1, 0.5f, 0.5f, 0.5f);
            ItemStack after = mp.inventory.getStackInSlot(mp.inventory.currentItem);
            src.setInventorySlotContents(slot, after != null && after.stackSize > 0 ? after : null);
            mp.inventory.setInventorySlotContents(mp.inventory.currentItem, null);
            if (did) {
                l.take(20, 0, 0, false);
                handled++;
            }
            return 40;
        }
    }

    /**
     * The Breaker (Evorsio + Lead, IV): breaks the block over the lantern as its owner (claims and protection apply;
     * never bedrock or harder than obsidian, never a block with a tile entity), and puts its drops into the inventory
     * under the lantern (or drops them), 50 ember a block, one a second.
     */
    public static final class Breaker implements ISpiritJob {

        @Override
        public String id() {
            return "confluence.breaker";
        }

        @Override
        public int opens() {
            return 5;
        }

        @Override
        public int work(ILanternView l, long now) {
            World w = l.world();
            int x = l.x(), y = l.y() + 1, z = l.z();
            if (!w.blockExists(x, y, z) || w.isAirBlock(x, y, z) || w.getTileEntity(x, y, z) != null) return 60;
            Block b = w.getBlock(x, y, z);
            float hard = b.getBlockHardness(w, x, y, z);
            if (hard < 0 || hard > net.minecraft.init.Blocks.obsidian.getBlockHardness(w, x, y, z)) return 200;
            if (!l.take(50, 0, 0, true)) return 40;
            if (!ConfluenceForces.mayChange(l.asOwner(), x, y, z)) return 200;
            int meta = w.getBlockMetadata(x, y, z);
            java.util.ArrayList<ItemStack> drops = b.getDrops(w, x, y, z, meta, 0);
            w.setBlockToAir(x, y, z);
            l.take(50, 0, 0, false);
            broken++;
            IInventory out = w.getTileEntity(x, l.y() - 1, z) instanceof IInventory i ? i : null;
            for (ItemStack d : drops) {
                int left = d.stackSize;
                if (out != null) left -= Stoker.putInto(out, d, d.stackSize);
                if (left > 0) {
                    ItemStack rest = d.copy();
                    rest.stackSize = left;
                    w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 0.5, z + 0.5, rest));
                }
            }
            return 20;
        }
    }
}
