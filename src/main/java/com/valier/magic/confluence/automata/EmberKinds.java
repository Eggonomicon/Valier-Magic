package com.valier.magic.confluence.automata;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.gear.ConfluenceForces;

/**
 * Embers' automaton kinds (1.4), both workers from EV:
 * <ul>
 * <li><b>Vicio ferry:</b> carries items from the Dock to the chests in its workplace that already hold them (each chest
 * is its own filter), 16 an age past IV a trip, 2 ember an item.</li>
 * <li><b>Evorsio dig:</b> digs out its workplace below the marker, layer by layer from the top, as its owner (claims
 * apply; never bedrock, anything harder than obsidian, liquids or blocks with tile entities), and sends what it digs to
 * the Dock (or drops it where it stands without one), 30 ember a block.</li>
 * </ul>
 */
public final class EmberKinds {

    private EmberKinds() {}

    /** Self-tests: items ferried, blocks dug. */
    public static long ferried, dug;

    static void register() {
        Automata.registerKind(Aspect.VICIO, new Ferry());
        Automata.registerKind(Aspect.EVORSIO, new Digger());
    }

    static double distSq(EntityLiving e, double x, double y, double z) {
        double dx = e.posX - x, dy = e.posY + 0.8 - y, dz = e.posZ - z;
        return dx * dx + dy * dy + dz * dz;
    }

    /** How far it reaches: Silver-shaped automata two blocks further. */
    static double reach(IAutomatonView a, double base) {
        return a.entity() instanceof EntityAutomaton e && "silver".equals(e.ember) ? base + 2 : base;
    }

    /** Walks toward a place (its navigator bounds it to the workplace and waits after a failed search). */
    static boolean go(EntityLiving e, double x, double y, double z) {
        return e.getNavigator()
            .tryMoveToXYZ(x, y, z, 1.0);
    }

    /** The tile entities in a workplace box (its chunks that are loaded). */
    static List<TileEntity> tilesIn(World w, int[] wp) {
        List<TileEntity> out = new ArrayList<>();
        for (int cx = wp[0] >> 4; cx <= wp[3] >> 4; cx++) for (int cz = wp[2] >> 4; cz <= wp[5] >> 4; cz++) {
            if (!w.getChunkProvider()
                .chunkExists(cx, cz)) continue;
            for (Object o : w.getChunkFromChunkCoords(cx, cz).chunkTileEntityMap.values()) {
                TileEntity te = (TileEntity) o;
                if (!te.isInvalid() && te.xCoord >= wp[0]
                    && te.xCoord <= wp[3]
                    && te.yCoord >= wp[1]
                    && te.yCoord <= wp[4]
                    && te.zCoord >= wp[2]
                    && te.zCoord <= wp[5]) out.add(te);
            }
        }
        return out;
    }

    public static final class Ferry implements IAutomatonKind {

        @Override
        public String id() {
            return "confluence.ferry";
        }

        @Override
        public boolean escort() {
            return false;
        }

        @Override
        public int opens() {
            return 4;
        }

        @Override
        public int tick(IAutomatonView a, long now) {
            EntityLiving e = a.entity();
            World w = e.worldObj;
            int[] wp = a.workplace();
            IInventory dock = a.dock();
            if (wp == null || !(dock instanceof TileEntity dt)) return 200;
            NBTTagCompound d = a.data();
            ItemStack carry = d.hasKey("Carry") ? ItemStack.loadItemStackFromNBT(d.getCompoundTag("Carry")) : null;
            double dx = dt.xCoord + 0.5, dy = dt.yCoord + 0.5, dz = dt.zCoord + 0.5, r = reach(a, 3);
            if (carry == null) {
                if (distSq(e, dx, dy, dz) > r * r) return go(e, dx, dt.yCoord + 1, dz) ? 20 : 200;
                // at the Dock: the first stack some chest in the workplace holds
                List<int[]> targets = targets(a, w, wp, dt, now);
                for (int s = 0; s < dock.getSizeInventory(); s++) {
                    ItemStack st = dock.getStackInSlot(s);
                    if (st == null) continue;
                    for (int[] t : targets) {
                        if (!(w.getTileEntity(t[0], t[1], t[2]) instanceof IInventory inv)
                            || !AutomataContent.Courier.holds(inv, st)) continue;
                        int n = Math.min(st.stackSize, 16 * Math.max(1, a.age() - 3));
                        if (!a.take(2 * n, 0, true)) return 100;
                        ItemStack took = dock.decrStackSize(s, n);
                        d.setTag("Carry", took.writeToNBT(new NBTTagCompound()));
                        d.setIntArray("Target", t);
                        return 10;
                    }
                }
                return 100;
            }
            int[] t = d.getIntArray("Target");
            IInventory inv = t.length == 3 && w.blockExists(t[0], t[1], t[2])
                && w.getTileEntity(t[0], t[1], t[2]) instanceof IInventory i ? i : null;
            if (inv == null) {
                // nowhere to go: back to the Dock with it
                if (distSq(e, dx, dy, dz) > r * r) return go(e, dx, dt.yCoord + 1, dz) ? 20 : 200;
                int put = EmberSpirits.Stoker.putInto(dock, carry, carry.stackSize);
                carry.stackSize -= put;
                if (carry.stackSize <= 0) d.removeTag("Carry");
                else d.setTag("Carry", carry.writeToNBT(new NBTTagCompound()));
                return 40;
            }
            if (distSq(e, t[0] + 0.5, t[1] + 0.5, t[2] + 0.5) > r * r) {
                if (go(e, t[0] + 0.5, t[1], t[2] + 0.5)) return 20;
                d.removeTag("Target"); // can't get there now: take it back
                return 40;
            }
            if (!a.take(2 * carry.stackSize, 0, true)) return 100;
            int put = EmberSpirits.Stoker.putInto(inv, carry, carry.stackSize);
            a.take(2 * put, 0, false);
            ferried += put;
            carry.stackSize -= put;
            if (carry.stackSize <= 0) d.removeTag("Carry");
            else {
                d.setTag("Carry", carry.writeToNBT(new NBTTagCompound()));
                d.removeTag("Target"); // full
            }
            return 20;
        }

        /** Chests in the workplace (not the Dock), rescanned every 30 s. */
        static List<int[]> targets(IAutomatonView a, World w, int[] wp, TileEntity dockTe, long now) {
            NBTTagCompound d = a.data();
            List<int[]> out = new ArrayList<>();
            if (now < d.getLong("Scan") && d.hasKey("Chests")) {
                NBTTagList l = d.getTagList("Chests", 11);
                for (int i = 0; i < l.tagCount(); i++) out.add(l.func_150306_c(i));
                return out;
            }
            d.setLong("Scan", now + 600);
            NBTTagList save = new NBTTagList();
            for (TileEntity te : tilesIn(w, wp)) {
                if (te == dockTe || !(te instanceof IInventory inv) || inv.getSizeInventory() > 216) continue;
                if (te instanceof TileSpiritLantern) continue;
                int[] p = { te.xCoord, te.yCoord, te.zCoord };
                out.add(p);
                save.appendTag(new NBTTagIntArray(p));
                if (out.size() >= 64) break;
            }
            d.setTag("Chests", save);
            return out;
        }
    }

    public static final class Digger implements IAutomatonKind {

        @Override
        public String id() {
            return "confluence.digger";
        }

        @Override
        public boolean escort() {
            return false;
        }

        @Override
        public int opens() {
            return 4;
        }

        @Override
        public int tick(IAutomatonView a, long now) {
            EntityLiving e = a.entity();
            World w = e.worldObj;
            int[] wp = a.workplace();
            if (wp == null) return 200;
            NBTTagCompound d = a.data();
            if (d.getBoolean("Done")) return 1200;
            if (!d.hasKey("Top")) d.setInteger("Top", Math.min(wp[4], (int) Math.floor(e.posY) - 2));
            int top = d.getInteger("Top"), bottom = wp[1], side = wp[3] - wp[0] + 1, area = side * (wp[5] - wp[2] + 1);
            long total = (long) area * Math.max(0, top - bottom + 1);
            long cur = d.getLong("Cursor");
            float obsidian = Blocks.obsidian.getBlockHardness(w, 0, 0, 0);
            for (int look = 0; look < 64; look++, cur++) {
                if (cur >= total) {
                    d.setBoolean("Done", true);
                    d.setLong("Cursor", cur);
                    return 1200;
                }
                int y = top - (int) (cur / area), rem = (int) (cur % area), x = wp[0] + rem % side,
                    z = wp[2] + rem / side;
                if (!w.blockExists(x, y, z)) {
                    d.setLong("Cursor", cur);
                    return 100; // waits for the chunk
                }
                Block b = w.getBlock(x, y, z);
                if (b.isAir(w, x, y, z) || b.getMaterial()
                    .isLiquid() || w.getTileEntity(x, y, z) != null || b == AutomatonBlocks.marker) continue;
                float hard = b.getBlockHardness(w, x, y, z);
                if (hard < 0 || hard > obsidian) continue;
                d.setLong("Cursor", cur);
                double r = reach(a, 5.5);
                if (distSq(e, x + 0.5, y + 0.5, z + 0.5) > r * r) {
                    if (go(e, x + 0.5, y + 1, z + 0.5)) return 20;
                    int fails = d.getInteger("Fails") + 1;
                    if (fails >= 3) {
                        d.setLong("Cursor", cur + 1); // out of reach: leave it
                        fails = 0;
                    }
                    d.setInteger("Fails", fails);
                    return 40;
                }
                d.setInteger("Fails", 0);
                if (!a.take(30, 0, true)) return 100;
                if (!ConfluenceForces.mayChange(a.asOwner(), x, y, z)) {
                    d.setLong("Cursor", cur + 1);
                    return 20;
                }
                int meta = w.getBlockMetadata(x, y, z);
                ArrayList<ItemStack> drops = b.getDrops(w, x, y, z, meta, 0);
                w.setBlockToAir(x, y, z);
                a.take(30, 0, false);
                dug++;
                IInventory dock = a.dock();
                for (ItemStack s : drops) {
                    int left = s.stackSize;
                    if (dock != null) left -= EmberSpirits.Stoker.putInto(dock, s, s.stackSize);
                    if (left > 0) {
                        ItemStack rest = s.copy();
                        rest.stackSize = left;
                        w.spawnEntityInWorld(new EntityItem(w, e.posX, e.posY + 0.5, e.posZ, rest));
                    }
                }
                d.setLong("Cursor", cur + 1);
                return Math.max(4, 20 - 2 * a.age());
            }
            d.setLong("Cursor", cur);
            return 5;
        }
    }
}
