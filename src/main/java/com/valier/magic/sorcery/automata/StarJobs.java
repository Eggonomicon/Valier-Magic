package com.valier.magic.sorcery.automata;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCactus;
import net.minecraft.block.BlockCocoa;
import net.minecraft.block.BlockDoublePlant;
import net.minecraft.block.BlockGrass;
import net.minecraft.block.BlockReed;
import net.minecraft.block.BlockStem;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.block.IGrowable;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraftforge.common.IPlantable;
import net.minecraftforge.common.IShearable;

import com.valier.magic.confluence.gear.ConfluenceForces;

import cpw.mods.fml.common.Loader;

/**
 * The star-led spirits' jobs (1.4): Gatherer, Harvester, Grower, Sorter, Herder, Lamplighter and Warden. Each wake does
 * a bounded piece of work around its lantern and pays for each action from the lantern's buffer; a wake that finds
 * nothing to do costs nothing. Every block change goes through {@link ConfluenceForces#mayChange} as the lantern's
 * owner, every strike through {@link ConfluenceForces#mayHarm}, and Wardens strike monsters only.
 */
public final class StarJobs {

    private StarJobs() {}

    public static final boolean CROPSNH = Loader.isModLoaded("cropsnh");

    /** One spirit's job: what it does each wake; returns the ticks until the next. */
    public interface Job {

        String id();

        /** The binding: star aspect and ember aspect (lantern slots), the age it opens at. */
        String star();

        String ember();

        int opens();

        int work(LanternWork l, long now);
    }

    /** Blocks a walk may look at each wake (the agreed lantern rule). */
    public static final int WALK = 64;
    /** Starlight and ember per action (tunable). */
    public static final double STAR = 4, EMBER = 2;

    public static final List<Job> ALL = new ArrayList<>();

    static Job job(String id, String star, String ember, int opens,
        java.util.function.ToIntBiFunction<LanternWork, Long> f) {
        Job j = new Job() {

            @Override
            public String id() {
                return id;
            }

            @Override
            public String star() {
                return star;
            }

            @Override
            public String ember() {
                return ember;
            }

            @Override
            public int opens() {
                return opens;
            }

            @Override
            public int work(LanternWork l, long now) {
                return f.applyAsInt(l, now);
            }
        };
        ALL.add(j);
        return j;
    }

    public static final Job GATHERER = job("gatherer", "alcara", "iron", 2, (l, now) -> gather(l));
    public static final Job HARVESTER = job("harvester", "pelotrum", "iron", 3, (l, now) -> harvest(l));
    public static final Job GROWER = job("grower", "aevitas", "silver", 3, (l, now) -> grow(l));
    public static final Job SORTER = job("sorter", "mineralis", "silver", 3, (l, now) -> sort(l));
    public static final Job HERDER = job("herder", "bootes", "lead", 4, (l, now) -> herd(l));
    public static final Job LAMPLIGHTER = job("lamplighter", "lucerna", "dawnstone", 4, (l, now) -> light(l));
    public static final Job WARDEN = job("warden", "armara", "iron", 5, (l, now) -> ward(l));

    public static Job byId(String id) {
        for (Job j : ALL) if (j.id()
            .equals(id)) return j;
        return null;
    }

    static int idle(LanternWork l) {
        return Around.interval(l.age()) * 3;
    }

    // ---------------------------------------------------------------- Gatherer

    /** Picks up dropped items into the inventories beside the lantern, and gathers experience into one orb on top. */
    static int gather(LanternWork l) {
        World w = l.world();
        int done = 0, max = 8 + 4 * l.age();
        List<?> items = w.getEntitiesWithinAABB(EntityItem.class, Around.box(l));
        for (Object o : items) {
            if (done >= max) break;
            EntityItem e = (EntityItem) o;
            ItemStack s = e.getEntityItem();
            if (e.isDead || s == null || e.delayBeforeCanPickup > 0 || !Around.roomFor(l, s)) continue;
            if (!Around.pay(l, EMBER / 2, STAR / 2)) return idle(l);
            ItemStack left = Around.store(l, s);
            if (left == null) e.setDead();
            else e.setEntityItemStack(left);
            done++;
        }
        List<?> orbs = w.getEntitiesWithinAABB(EntityXPOrb.class, Around.box(l));
        EntityXPOrb keep = null;
        double tx = l.x() + 0.5, ty = l.y() + 1.2, tz = l.z() + 0.5;
        for (Object o : orbs) {
            EntityXPOrb orb = (EntityXPOrb) o;
            if (orb.isDead) continue;
            if (keep == null && orb.getDistanceSq(tx, ty, tz) < 1) {
                keep = orb;
                continue;
            }
            if (!Around.pay(l, EMBER / 4, STAR / 4)) break;
            if (keep == null) {
                orb.setPosition(tx, ty, tz);
                orb.motionX = orb.motionY = orb.motionZ = 0;
                keep = orb;
            } else {
                keep.xpValue += orb.xpValue;
                orb.setDead();
            }
            done++;
        }
        if (keep != null) keep.xpOrbAge = 0; // gathered experience waits for its player
        return done > 0 ? Around.interval(l.age()) : idle(l);
    }

    // ---------------------------------------------------------------- Harvester

    /** Reaps ripe crops in range and replants them (crop sticks too); the harvest goes beside the lantern. */
    static int harvest(LanternWork l) {
        int[] done = { 0 };
        int max = 2 + l.age();
        EntityPlayer actor = l.actor();
        Around.walk(l, Math.min(l.radius(), 4), WALK, (w, x, y, z) -> {
            if (done[0] >= max) return false;
            List<ItemStack> drops = reap(w, x, y, z, actor, () -> Around.pay(l, EMBER, STAR));
            if (drops == null) return true;
            for (ItemStack d : drops) Around.storeOrDrop(l, d);
            done[0]++;
            return true;
        });
        return done[0] > 0 ? Around.interval(l.age()) : idle(l);
    }

    /** Reaps one block if it is a ripe crop the owner may change and {@code pay} pays; null otherwise. */
    public static List<ItemStack> reap(World w, int x, int y, int z, EntityPlayer actor,
        java.util.function.BooleanSupplier pay) {
        Block b = w.getBlock(x, y, z);
        if (b == Blocks.air) return null;
        int meta = w.getBlockMetadata(x, y, z);
        if (CROPSNH && b.hasTileEntity(meta) && CropSticks.isStick(w, x, y, z)) {
            // a crop stick: only a ripe crop, and the plant stays
            if (!CropSticks.ripe(w, x, y, z) || !mayAndPay(w, x, y, z, actor, pay)) return null;
            return CropSticks.harvest(w, x, y, z);
        }
        if (b == Blocks.nether_wart) {
            if (meta < 3 || !mayAndPay(w, x, y, z, actor, pay)) return null;
            ArrayList<ItemStack> out = b.getDrops(w, x, y, z, meta, 0);
            takeOne(out, st -> st.getItem() == Items.nether_wart);
            w.setBlockMetadataWithNotify(x, y, z, 0, 3);
            return out;
        }
        if (b instanceof BlockReed || b instanceof BlockCactus) {
            // the part above the base: everything from here up
            if (w.getBlock(x, y - 1, z) != b || w.getBlock(x, y - 2, z) == b) return null;
            if (!mayAndPay(w, x, y, z, actor, pay)) return null;
            int top = y;
            while (top < 255 && w.getBlock(x, top + 1, z) == b) top++;
            List<ItemStack> out = new ArrayList<>();
            for (int yy = top; yy >= y; yy--) {
                out.addAll(b.getDrops(w, x, yy, z, w.getBlockMetadata(x, yy, z), 0));
                w.setBlock(x, yy, z, Blocks.air, 0, 2);
            }
            return out;
        }
        if (b == Blocks.melon_block || b == Blocks.pumpkin) {
            if (!nextToStem(w, x, y, z) || !mayAndPay(w, x, y, z, actor, pay)) return null;
            ArrayList<ItemStack> out = b.getDrops(w, x, y, z, meta, 0);
            w.setBlock(x, y, z, Blocks.air, 0, 3);
            return out;
        }
        if (b instanceof BlockCocoa) {
            if (BlockCocoa.func_149987_c(meta) < 2 || !mayAndPay(w, x, y, z, actor, pay)) return null;
            ArrayList<ItemStack> out = b.getDrops(w, x, y, z, meta, 0);
            takeOne(out, s -> s.getItem() == Items.dye && s.getItemDamage() == 3);
            w.setBlockMetadataWithNotify(x, y, z, meta & 3, 3);
            return out;
        }
        if (!(b instanceof IGrowable g) || b instanceof BlockStem
            || b instanceof BlockGrass
            || b instanceof BlockTallGrass
            || b instanceof BlockDoublePlant) return null;
        if (g.func_149851_a(w, x, y, z, false)) return null; // still growing
        ArrayList<ItemStack> out = b.getDrops(w, x, y, z, meta, 0);
        // replant: one seed that plants this block goes back
        if (!hasSeedFor(out, w, x, y, z, b) || !mayAndPay(w, x, y, z, actor, pay)) return null;
        takeOne(out, s -> s.getItem() instanceof IPlantable p && p.getPlant(w, x, y, z) == b);
        w.setBlockMetadataWithNotify(x, y, z, 0, 3);
        return out;
    }

    static boolean hasSeedFor(List<ItemStack> drops, World w, int x, int y, int z, Block b) {
        for (ItemStack s : drops)
            if (s != null && s.getItem() instanceof IPlantable p && p.getPlant(w, x, y, z) == b) return true;
        return false;
    }

    static void takeOne(List<ItemStack> drops, java.util.function.Predicate<ItemStack> which) {
        for (int i = 0; i < drops.size(); i++) {
            ItemStack s = drops.get(i);
            if (s == null || !which.test(s)) continue;
            if (--s.stackSize <= 0) drops.remove(i);
            return;
        }
    }

    static boolean nextToStem(World w, int x, int y, int z) {
        return w.getBlock(x + 1, y, z) instanceof BlockStem || w.getBlock(x - 1, y, z) instanceof BlockStem
            || w.getBlock(x, y, z + 1) instanceof BlockStem
            || w.getBlock(x, y, z - 1) instanceof BlockStem;
    }

    static boolean mayAndPay(World w, int x, int y, int z, EntityPlayer actor, java.util.function.BooleanSupplier pay) {
        return ConfluenceForces.mayChange(actor, x, y, z) && pay.getAsBoolean();
    }

    // ---------------------------------------------------------------- Grower

    /** Gives crops, saplings and crop sticks in range extra growth ticks (a few each wake). */
    static int grow(LanternWork l) {
        int[] done = { 0 };
        int max = 2 + 2 * l.age();
        Around.walk(l, Math.min(l.radius(), 4), WALK, (w, x, y, z) -> {
            if (done[0] >= max) return false;
            Block b = w.getBlock(x, y, z);
            if (b == Blocks.air) return true;
            int meta = w.getBlockMetadata(x, y, z);
            if (CROPSNH && b.hasTileEntity(meta) && CropSticks.isStick(w, x, y, z)) {
                if (!CropSticks.growing(w, x, y, z)) return true;
                if (!Around.pay(l, EMBER / 2, STAR / 2)) return false;
                CropSticks.grow(w, x, y, z);
                done[0]++;
                return true;
            }
            if (!growable(w, x, y, z, b)) return true;
            if (!Around.pay(l, EMBER / 2, STAR / 2)) return false;
            b.updateTick(w, x, y, z, w.rand);
            done[0]++;
            return true;
        });
        return done[0] > 0 ? Around.interval(l.age()) : idle(l);
    }

    /**
     * One growth tick for the plant at a block (a crop stick's growth tick, or the block's random tick); false if
     * nothing
     * grows there.
     */
    public static boolean growTick(World w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        if (b == Blocks.air) return false;
        if (CROPSNH && b.hasTileEntity(w.getBlockMetadata(x, y, z)) && CropSticks.isStick(w, x, y, z)) {
            if (!CropSticks.growing(w, x, y, z)) return false;
            CropSticks.grow(w, x, y, z);
            return true;
        }
        if (!growable(w, x, y, z, b)) return false;
        b.updateTick(w, x, y, z, w.rand);
        return true;
    }

    /** Crops and saplings that grow on random ticks and still can; never grass or flowers. */
    static boolean growable(World w, int x, int y, int z, Block b) {
        if (!b.getTickRandomly() || b instanceof BlockGrass
            || b instanceof BlockTallGrass
            || b instanceof BlockDoublePlant
            || b instanceof net.minecraft.block.BlockMushroom) return false;
        if (b instanceof BlockStem) return true; // a grown stem still needs ticks to bear its fruit
        if (b instanceof IGrowable g) return g.func_149851_a(w, x, y, z, false);
        return b instanceof IPlantable && (b instanceof BlockReed || b instanceof BlockCactus
            || b == Blocks.nether_wart && w.getBlockMetadata(x, y, z) < 3);
    }

    // ---------------------------------------------------------------- Sorter

    /**
     * Sorts the inventory under the lantern into inventories in range that already hold the same kind (a chest is
     * marked by what is in it). One stack a wake; it finds inventories a chunk of tile entities at a time.
     */
    static int sort(LanternWork l) {
        Around.State st = Around.state(l);
        World w = l.world();
        IInventory src = Around.source(l);
        long srcPos = sourcePos(l);
        // inventories in reach: one chunk of tile entities a wake (no block walk), kept while the lantern is loaded
        int r = l.radius(), dy = Math.min(r, 8);
        for (net.minecraft.tileentity.TileEntity te : l.nextTiles()) {
            if (!(te instanceof IInventory) || te.isInvalid()) continue;
            if (Math.abs(te.xCoord - l.x()) > r || Math.abs(te.zCoord - l.z()) > r || Math.abs(te.yCoord - l.y()) > dy)
                continue;
            long p = Around.pack(te.xCoord, te.yCoord, te.zCoord);
            if (p == srcPos || te.xCoord == l.x() && te.yCoord == l.y() && te.zCoord == l.z()) continue;
            st.found.add(p);
        }
        if (src == null || st.found.isEmpty()) return idle(l);
        int side = 1; // taken from the top, where the lantern is
        int[] ks = Around.slots(src, side);
        int tries = 0;
        for (int k : ks) {
            ItemStack s = src.getStackInSlot(k);
            if (s == null) continue;
            if (src instanceof ISidedInventory si && !si.canExtractItem(k, s, side)) continue;
            if (++tries > 9) break;
            for (java.util.Iterator<Long> it = st.found.iterator(); it.hasNext();) {
                long p = it.next();
                IInventory t = Around.inventory(w, Around.px(p), Around.py(p), Around.pz(p));
                if (t == null) {
                    it.remove();
                    continue;
                }
                if (t == src || !Around.holds(t, s) || Around.room(t, s, 1) <= 0) continue;
                if (!ConfluenceForces.mayChange(l.actor(), Around.px(p), Around.py(p), Around.pz(p))) continue;
                if (!Around.pay(l, EMBER, STAR)) return idle(l);
                ItemStack left = Around.insert(t, s, 1);
                int moved = s.stackSize - (left == null ? 0 : left.stackSize);
                src.decrStackSize(k, moved);
                src.markDirty();
                return Around.interval(l.age());
            }
        }
        return idle(l);
    }

    static long sourcePos(LanternWork l) {
        if (Around.inventory(l.world(), l.x(), l.y() - 1, l.z()) != null) return Around.pack(l.x(), l.y() - 1, l.z());
        for (net.minecraftforge.common.util.ForgeDirection d : net.minecraftforge.common.util.ForgeDirection.VALID_DIRECTIONS) {
            int x = l.x() + d.offsetX, y = l.y() + d.offsetY, z = l.z() + d.offsetZ;
            if (Around.inventory(l.world(), x, y, z) != null) return Around.pack(x, y, z);
        }
        return Long.MIN_VALUE;
    }

    // ---------------------------------------------------------------- Herder

    /** Most animals of one kind a Herder keeps in its range. */
    public static final int HERD = 16;

    /**
     * Shears what can be shorn, and breeds pairs of a kind while there are fewer than {@link #HERD} of it, feeding them
     * from the inventory under the lantern.
     */
    static int herd(LanternWork l) {
        World w = l.world();
        List<?> found = w.getEntitiesWithinAABB(EntityAnimal.class, Around.box(l));
        if (found.isEmpty()) return idle(l);
        int done = 0;
        ItemStack shears = new ItemStack(Items.shears);
        Map<Class<?>, List<EntityAnimal>> kinds = new HashMap<>();
        for (Object o : found) {
            EntityAnimal a = (EntityAnimal) o;
            if (a.isDead) continue;
            kinds.computeIfAbsent(a.getClass(), k -> new ArrayList<>())
                .add(a);
            if (a instanceof IShearable sh && done < 4
                && sh.isShearable(shears, w, (int) a.posX, (int) a.posY, (int) a.posZ)) {
                if (!Around.pay(l, EMBER, STAR)) return idle(l);
                for (ItemStack d : sh.onSheared(shears, w, (int) a.posX, (int) a.posY, (int) a.posZ, 0))
                    Around.storeOrDrop(l, d);
                done++;
            }
        }
        IInventory food = Around.source(l);
        EntityPlayer actor = l.actor();
        if (food != null) for (List<EntityAnimal> kind : kinds.values()) {
            if (kind.size() >= HERD) continue;
            EntityAnimal first = null;
            for (EntityAnimal a : kind) {
                if (a.getGrowingAge() != 0 || a.isInLove()) continue;
                if (first == null) {
                    first = a;
                    continue;
                }
                int s1 = foodSlot(food, first), s2 = s1 < 0 ? -1 : foodSlot(food, a, s1);
                if (s1 < 0 || s2 < 0) break;
                if (!Around.pay(l, EMBER * 2, STAR * 2)) return idle(l);
                food.decrStackSize(s1, 1);
                food.decrStackSize(s2, 1);
                food.markDirty();
                first.func_146082_f(actor);
                a.func_146082_f(actor);
                done++;
                break; // one pair of a kind each wake
            }
        }
        return done > 0 ? Around.interval(l.age()) : idle(l);
    }

    /** A slot holding food this animal breeds on (with {@code taken} items already used from slot {@code s1}). */
    static int foodSlot(IInventory inv, EntityAnimal a, int... used) {
        for (int k = 0; k < inv.getSizeInventory(); k++) {
            ItemStack s = inv.getStackInSlot(k);
            if (s == null || !a.isBreedingItem(s)) continue;
            int need = 1;
            for (int u : used) if (u == k) need++;
            if (s.stackSize >= need) return k;
        }
        return -1;
    }

    // ---------------------------------------------------------------- Lamplighter

    /** Light under which a Lamplighter leaves a mote. */
    public static final int DARK = 8;

    /** Leaves Starlit Motes in dark spots where a monster could stand (a few each wake, spaced apart). */
    static int light(LanternWork l) {
        int[] done = { 0 };
        int max = 2 + l.age() / 2;
        EntityPlayer actor = l.actor();
        Around.walk(l, Math.min(l.radius(), 8), WALK, (w, x, y, z) -> {
            if (done[0] >= max) return false;
            if (!dark(w, x, y, z) || moteNear(w, x, y, z)) return true;
            if (!ConfluenceForces.mayChange(actor, x, y, z)) return true;
            if (!Around.pay(l, EMBER, STAR)) return false;
            w.setBlock(x, y, z, SorceryAutomata.starlitMote, 0, 3);
            done[0]++;
            return true;
        });
        return done[0] > 0 ? Around.interval(l.age()) : idle(l);
    }

    /** An empty space on a solid floor with room to stand, darker than {@link #DARK} by block light. */
    static boolean dark(World w, int x, int y, int z) {
        if (y < 1 || y > 254 || !w.isAirBlock(x, y, z) || !w.isAirBlock(x, y + 1, z)) return false;
        if (!World.doesBlockHaveSolidTopSurface(w, x, y - 1, z)) return false;
        return w.getSavedLightValue(EnumSkyBlock.Block, x, y, z) < DARK;
    }

    /** Another mote within 3 blocks (light updates can lag behind: this keeps motes apart regardless). */
    static boolean moteNear(World w, int x, int y, int z) {
        for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++) for (int dy = -2; dy <= 2; dy++) {
            int yy = y + dy;
            if (yy < 0 || yy > 255 || !w.blockExists(x + dx, yy, z + dz)) continue;
            if (w.getBlock(x + dx, yy, z + dz) == SorceryAutomata.starlitMote) return true;
        }
        return false;
    }

    // ---------------------------------------------------------------- Warden

    /** Strikes hostile monsters in range, a few each wake; never players, tame animals or bosses. */
    static int ward(LanternWork l) {
        World w = l.world();
        EntityPlayer actor = l.actor();
        List<?> found = w.getEntitiesWithinAABB(EntityLivingBase.class, Around.box(l));
        int done = 0, max = 2 + l.age() / 2;
        float damage = 3 + l.age();
        for (Object o : found) {
            if (done >= max) break;
            EntityLivingBase e = (EntityLivingBase) o;
            if (!wardable(actor, e)) continue;
            if (!Around.pay(l, EMBER, STAR)) return idle(l);
            DamageSource src = new EntityDamageSource("valiermagic.warden", actor).setMagicDamage();
            e.attackEntityFrom(src, damage);
            done++;
        }
        return done > 0 ? Around.interval(l.age()) : idle(l);
    }

    /** Monsters only: never a player, a tame or owned creature, or a boss. */
    public static boolean wardable(EntityPlayer actor, Entity e) {
        return e instanceof IMob && !(e instanceof EntityPlayer)
            && !(e instanceof IBossDisplayData)
            && !(e instanceof net.minecraft.entity.IEntityOwnable)
            && e.isEntityAlive()
            && ConfluenceForces.mayHarm(actor, e);
    }
}
