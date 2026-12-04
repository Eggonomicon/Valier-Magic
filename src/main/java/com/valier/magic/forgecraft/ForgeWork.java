package com.valier.magic.forgecraft;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockNetherWart;
import net.minecraft.block.BlockSapling;
import net.minecraft.block.IGrowable;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.perf.Cost;

import cpw.mods.fml.common.Loader;

/**
 * The felling axe's and scythe's work (1.7, server side).
 * <ul>
 * <li><b>Felling:</b> breaking a log with the felling axe (not sneaking) fells the tree above it, as Valier Tweaks
 * finishes trees: only a tree with natural leaves (not ones a player placed), at most
 * {@link ForgeConfig#fellingMaxLogs} logs, each log broken as the
 * player (a break event each, so claims hold; one use a log), {@link ForgeConfig#fellingPerTick} logs a tick per player
 * in a 0.5 ms budget. It stops if the axe is put away or breaks. The Replanter mark plants a sapling from the bag where
 * the tree stood.</li>
 * <li><b>Reaping:</b> right-clicking a crop with the scythe reaps the ripe crops round it (3x3, 5x5 from LuV heads),
 * vanilla crops, nether wart and CropsNH crop sticks, each with a break event; the drops go to the bag and a seed is
 * planted back. One use a crop.</li>
 * </ul>
 */
public final class ForgeWork {

    private ForgeWork() {}

    static final boolean CROPSNH = Loader.isModLoaded("cropsnh");

    /** Self-tests: trees started and logs felled; crops reaped. */
    public static long trees, felled, reaped;

    static final class Fell {

        final EntityPlayerMP player;
        final World world;
        final ItemStack axe;
        final ArrayDeque<int[]> logs;
        final int baseX, baseY, baseZ;

        Fell(EntityPlayerMP p, World w, ItemStack axe, List<int[]> logs, int x, int y, int z) {
            this.player = p;
            this.world = w;
            this.axe = axe;
            this.logs = new ArrayDeque<>(logs);
            this.baseX = x;
            this.baseY = y;
            this.baseZ = z;
        }
    }

    static final List<Fell> JOBS = new ArrayList<>();
    /** Set while a job breaks a log, so its break event doesn't start another. */
    static boolean busy;

    /**
     * The logs of the tree whose log at (x, y, z) was just broken: connected logs (diagonals too) at or above it. Null
     * if
     * it isn't a tree (no leaves touch its logs) or it is bigger than the cap.
     */
    public static List<int[]> tree(World w, int x, int y, int z) {
        List<int[]> logs = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[] { x, y, z });
        seen.add(key(x, y, z));
        int leaves = 0;
        while (!q.isEmpty()) {
            int[] c = q.poll();
            for (int dx = -1; dx <= 1; dx++) for (int dy = 0; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dy == 0 && dz == 0) continue;
                int nx = c[0] + dx, ny = c[1] + dy, nz = c[2] + dz;
                if (ny < y || !w.blockExists(nx, ny, nz) || !seen.add(key(nx, ny, nz))) continue;
                Block b = w.getBlock(nx, ny, nz);
                if (b.isLeaves(w, nx, ny, nz)) {
                    // natural leaves only: a placed leaf block carries the no-decay bit, so a log cabin trimmed with
                    // leaves is no tree
                    if ((w.getBlockMetadata(nx, ny, nz) & 4) == 0) leaves++;
                } else if (b.isWood(w, nx, ny, nz) && !b.hasTileEntity(w.getBlockMetadata(nx, ny, nz))) {
                    if (logs.size() >= ForgeConfig.fellingMaxLogs) return null; // too big: a build, not a tree
                    int[] n = { nx, ny, nz };
                    logs.add(n);
                    q.add(n);
                }
            }
        }
        return leaves >= 3 ? logs : null;
    }

    static long key(int x, int y, int z) {
        return ((long) x & 0x3FFFFFF) << 38 | ((long) y & 0xFFF) << 26 | (long) z & 0x3FFFFFF;
    }

    /** A log was broken: fell the tree if the player swung a felling axe. */
    static void broke(BlockEvent.BreakEvent e) {
        if (busy || !(e.getPlayer() instanceof EntityPlayerMP p)
            || e.getPlayer()
                .isSneaking())
            return;
        ItemStack held = p.getCurrentEquippedItem();
        if (ForgedTools.kind(held) != 6 || ForgedTools.isBroken(held)) return;
        if (!e.block.isWood(e.world, e.x, e.y, e.z)) return;
        for (Fell f : JOBS) if (f.player == p) return; // one tree at a time
        List<int[]> logs = tree(e.world, e.x, e.y, e.z);
        if (logs == null || logs.isEmpty()) return;
        JOBS.add(new Fell(p, e.world, held, logs, e.x, e.y, e.z));
        trees++;
    }

    static void tick() {
        if (JOBS.isEmpty()) return;
        long t0 = Cost.start(), start = System.nanoTime();
        Iterator<Fell> it = JOBS.iterator();
        while (it.hasNext()) {
            Fell f = it.next();
            if (!work(f, start)) {
                it.remove();
                replant(f);
            }
        }
        Cost.add("Forgecraft", t0);
    }

    /** Fells this tick's logs; false when the job is over. */
    static boolean work(Fell f, long start) {
        EntityPlayerMP p = f.player;
        if (p.isDead || p.playerNetServerHandler == null || p.worldObj != f.world) return false;
        if (p.getCurrentEquippedItem() != f.axe || ForgedTools.isBroken(f.axe)) return false;
        int n = 0;
        while (!f.logs.isEmpty() && n < ForgeConfig.fellingPerTick && System.nanoTime() - start < 500_000) {
            int[] c = f.logs.poll();
            if (!f.world.blockExists(c[0], c[1], c[2])) continue;
            Block b = f.world.getBlock(c[0], c[1], c[2]);
            if (!b.isWood(f.world, c[0], c[1], c[2])) continue;
            busy = true;
            try {
                if (p.theItemInWorldManager.tryHarvestBlock(c[0], c[1], c[2])) felled++;
            } finally {
                busy = false;
            }
            n++;
            if (ForgedTools.isBroken(f.axe)) return false;
        }
        return !f.logs.isEmpty();
    }

    /** The Replanter mark: a sapling from the bag where the tree stood, on soil, placed as the player. */
    static void replant(Fell f) {
        if (Mastery.markLevel(f.axe, Mastery.REPLANTER) <= 0) return;
        replantAt(f.player, f.world, f.baseX, f.baseY, f.baseZ);
    }

    static boolean replantAt(EntityPlayer p, World w, int x, int y, int z) {
        if (!w.isAirBlock(x, y, z)) return false;
        Block soil = w.getBlock(x, y - 1, z);
        if (soil != Blocks.dirt && soil != Blocks.grass) return false;
        ItemStack[] inv = p.inventory.mainInventory;
        for (int i = 0; i < inv.length; i++) {
            ItemStack s = inv[i];
            if (s == null || !(s.getItem() instanceof ItemBlock ib) || !(ib.field_150939_a instanceof BlockSapling))
                continue;
            boolean placed = s.tryPlaceItemIntoWorld(p, w, x, y - 1, z, 1, 0.5f, 1f, 0.5f);
            if (s.stackSize <= 0) inv[i] = null;
            if (placed) {
                replanted++;
                return true;
            }
            return false;
        }
        return false;
    }

    /** Self-tests: saplings planted by Replanter. */
    public static long replanted;

    // ---- the scythe

    /** Whether the crop at (x, y, z) is ripe (vanilla crops, nether wart, CropsNH sticks). */
    static boolean ripe(World w, Block b, int meta, int x, int y, int z) {
        if (b instanceof BlockNetherWart) return meta >= 3;
        if (b instanceof BlockCrops && b instanceof IGrowable g) return !g.func_149851_a(w, x, y, z, w.isRemote);
        return CROPSNH && b.hasTileEntity(meta) && CropsNHReap.ripe(w, x, y, z);
    }

    /** Reaps round (x, y, z) with the scythe; the number of crops reaped. */
    public static int reap(EntityPlayer p, World w, ItemStack scythe, int x, int y, int z) {
        PieceAge age = new PieceAge(scythe);
        int r = age.age >= ForgeAges.LUV ? ForgeConfig.scytheRadiusLuv : ForgeConfig.scytheRadius;
        int n = 0;
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) {
            if (ForgedTools.isBroken(scythe)) return n;
            int cx = x + dx, cz = z + dz;
            if (!w.blockExists(cx, y, cz)) continue;
            Block b = w.getBlock(cx, y, cz);
            int meta = w.getBlockMetadata(cx, y, cz);
            if (!ripe(w, b, meta, cx, y, cz) || !allowed(p, w, b, meta, cx, y, cz)) continue;
            List<ItemStack> drops;
            if (CROPSNH && b.hasTileEntity(meta) && CropsNHReap.ripe(w, cx, y, cz)) {
                drops = CropsNHReap.harvest(w, cx, y, cz);
                if (drops == null) continue;
            } else {
                drops = new ArrayList<>(b.getDrops(w, cx, y, cz, meta, 0));
                net.minecraftforge.event.ForgeEventFactory.fireBlockHarvesting(
                    (java.util.ArrayList<ItemStack>) drops,
                    w,
                    b,
                    cx,
                    y,
                    cz,
                    meta,
                    0,
                    1.0f,
                    false,
                    p);
                boolean replanted = false;
                for (ItemStack d : drops) if (d != null && d.getItem() instanceof IPlantable pl
                    && pl.getPlant(w, cx, y, cz) == b
                    && d.stackSize > 0) {
                        d.stackSize--;
                        replanted = true;
                        break;
                    }
                if (!replanted) replanted = seedFromBag(p, w, b, cx, y, cz); // the crop dropped no seed (GTNH's wheat)
                if (replanted) w.setBlockMetadataWithNotify(cx, y, cz, 0, 3);
                else w.setBlockToAir(cx, y, cz);
            }
            for (ItemStack d : drops) give(p, d);
            ForgedTools.use(scythe, 1, p);
            Mastery.add(scythe, 1);
            n++;
            reaped++;
        }
        p.inventoryContainer.detectAndSendChanges();
        return n;
    }

    /** Takes one seed of the crop {@code b} from the player's bag; false with none. */
    static boolean seedFromBag(EntityPlayer p, World w, Block b, int x, int y, int z) {
        ItemStack[] inv = p.inventory.mainInventory;
        for (int i = 0; i < inv.length; i++) {
            ItemStack s = inv[i];
            if (s != null && s.getItem() instanceof IPlantable pl && pl.getPlant(w, x, y, z) == b) {
                if (--s.stackSize <= 0) inv[i] = null;
                return true;
            }
        }
        return false;
    }

    /** A break event for the crop, so claims hold. */
    static boolean allowed(EntityPlayer p, World w, Block b, int meta, int x, int y, int z) {
        BlockEvent.BreakEvent e = new BlockEvent.BreakEvent(x, y, z, w, b, meta, p);
        MinecraftForge.EVENT_BUS.post(e);
        return !e.isCanceled();
    }

    static void give(EntityPlayer p, ItemStack d) {
        if (d == null || d.stackSize <= 0) return;
        if (!p.inventory.addItemStackToInventory(d) || d.stackSize > 0) {
            EntityItem e = new EntityItem(p.worldObj, p.posX, p.posY + 0.5, p.posZ, d.copy());
            e.delayBeforeCanPickup = 0;
            p.worldObj.spawnEntityInWorld(e);
        }
    }

    /** The scythe head's age. */
    static final class PieceAge {

        final int age;

        PieceAge(ItemStack tool) {
            com.valier.magic.embers.forged.ToolStats st = ForgedTools.stats(tool);
            age = st == null ? 0 : Math.max(0, ForgeAges.age(st.head));
        }
    }

    static void clear() {
        JOBS.clear();
    }
}
