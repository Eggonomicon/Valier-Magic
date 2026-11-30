package com.valier.magic.sorcery.automata;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.world.World;
import net.minecraftforge.common.EnumPlantType;
import net.minecraftforge.common.IPlantable;

import com.valier.magic.confluence.gear.ConfluenceForces;

/**
 * The star-led automaton kinds (1.4), by the kindled anima's star aspect and how the automaton is bound:
 * <ul>
 * <li>Armara: a worker guards its workplace; an escort draws monsters off its owner and fights them.</li>
 * <li>Aevitas: a worker plants, tends and reaps the crops in its workplace from its Dock's seeds; an escort mends its
 * owner.</li>
 * <li>Discidia: an escort strikes monsters near its owner. Ulteria: an escort shoots them.</li>
 * </ul>
 * Monsters only ({@link StarJobs#wardable}), never players or pets; block changes go through
 * {@link ConfluenceForces#mayChange}; every action is paid from the automaton's stores. A tick returns at once with the
 * ticks until it is next due.
 */
public final class StarKinds {

    private StarKinds() {}

    /** Starlight and ember per action (tunable). */
    public static final double STAR = 6, EMBER = 3;
    /** Ticks it waits after finding no path (10 s). */
    public static final int NO_PATH = 200;
    /** How near the owner an escort looks for monsters, and how near it keeps. */
    public static final double GUARD = 10, HEEL = 4;

    static final class State {

        long nextAct;
        long cursor;
        int[] goal;
    }

    private static final Map<Object, State> STATES = new WeakHashMap<>();

    static State state(AutomatonWork a) {
        return STATES.computeIfAbsent(a.key(), k -> new State());
    }

    /** The star aspects with a star-led kind. */
    public static boolean has(String star, boolean worker) {
        return switch (star) {
            case "armara", "aevitas" -> true;
            case "discidia", "ulteria" -> !worker;
            default -> false;
        };
    }

    /** One tick of a star-led automaton; returns the ticks until it is next due. */
    public static int tick(String star, AutomatonWork a, long now) {
        boolean worker = a.workplace() != null;
        return switch (star) {
            case "armara" -> worker ? guard(a, now) : guardian(a, now);
            case "aevitas" -> worker ? fields(a, now) : mend(a, now);
            case "discidia" -> worker ? 100 : strike(a, now);
            case "ulteria" -> worker ? 100 : shoot(a, now);
            default -> 100;
        };
    }

    static boolean pay(AutomatonWork a, double mult) {
        return a.take(EMBER * mult, STAR * mult, true) && a.take(EMBER * mult, STAR * mult, false);
    }

    /** Melee damage: 4 at EV, 2 more an age. */
    public static float damage(int age) {
        return 4 + 2 * Math.max(0, age - 4);
    }

    /** The nearest monster in a box around a point, or one already after the owner if there is one. */
    static EntityLivingBase foe(AutomatonWork a, AxisAlignedBB box, EntityPlayer owner) {
        World w = a.body().worldObj;
        List<?> found = w.getEntitiesWithinAABB(EntityLivingBase.class, box);
        EntityLivingBase best = null;
        double bestD = Double.MAX_VALUE;
        for (Object o : found) {
            EntityLivingBase e = (EntityLivingBase) o;
            if (e == a.body() || !StarJobs.wardable(a.actor(), e)) continue;
            double d = e.getDistanceSqToEntity(a.body());
            if (owner != null && e instanceof EntityLiving l && l.getAttackTarget() == owner) d -= 10_000;
            if (d < bestD) {
                bestD = d;
                best = e;
            }
        }
        return best;
    }

    static AxisAlignedBB around(EntityLivingBase e, double r) {
        return AxisAlignedBB
            .getBoundingBox(e.posX - r, e.posY - r / 2, e.posZ - r, e.posX + r, e.posY + r / 2, e.posZ + r);
    }

    static AxisAlignedBB box(int[] wp) {
        return AxisAlignedBB.getBoundingBox(wp[0], wp[1], wp[2], wp[3] + 1, wp[4] + 1, wp[5] + 1);
    }

    /** Walks to the foe and strikes it when in reach (once a second). */
    static int fight(AutomatonWork a, EntityLivingBase foe, long now) {
        EntityLiving b = a.body();
        State s = state(a);
        double reach = 2.0 + b.width;
        if (b.getDistanceSqToEntity(foe) > reach * reach) return a.moveTo(foe.posX, foe.posY, foe.posZ) ? 5 : NO_PATH;
        if (now < s.nextAct) return (int) Math.max(1, s.nextAct - now);
        if (!pay(a, 1)) return 40;
        b.swingItem();
        b.faceEntity(foe, 30, 30);
        foe.attackEntityFrom(new EntityDamageSource("valiermagic.automaton", b), damage(a.age()));
        s.nextAct = now + 20;
        return 20;
    }

    /** Keeps within {@link #HEEL} of the owner. */
    static int heel(AutomatonWork a, EntityPlayer owner) {
        if (owner == null) return 40;
        if (a.body()
            .getDistanceSqToEntity(owner) > HEEL * HEEL) a.moveTo(owner.posX, owner.posY, owner.posZ);
        return 10;
    }

    // ---------------------------------------------------------------- Armara

    /** Worker: fights monsters inside its workplace. */
    static int guard(AutomatonWork a, long now) {
        EntityLivingBase foe = foe(a, box(a.workplace()), null);
        return foe == null ? 40 : fight(a, foe, now);
    }

    /** Escort: turns monsters after its owner onto itself, then fights them. */
    static int guardian(AutomatonWork a, long now) {
        EntityPlayer owner = a.owner();
        if (owner == null) return 40;
        List<?> near = a.body().worldObj.getEntitiesWithinAABB(EntityLiving.class, around(owner, GUARD));
        for (Object o : near) {
            EntityLiving e = (EntityLiving) o;
            if (e.getAttackTarget() != owner || !StarJobs.wardable(a.actor(), e) || !pay(a, 0.5)) continue;
            e.setAttackTarget(a.body());
            if (e instanceof EntityCreature c) c.setTarget(a.body());
        }
        EntityLivingBase foe = foe(a, around(owner, GUARD), owner);
        return foe == null ? heel(a, owner) : fight(a, foe, now);
    }

    // ---------------------------------------------------------------- Discidia, Ulteria

    /** Escort: strikes monsters near its owner. */
    static int strike(AutomatonWork a, long now) {
        EntityPlayer owner = a.owner();
        if (owner == null) return 40;
        EntityLivingBase foe = foe(a, around(owner, GUARD), owner);
        return foe == null ? heel(a, owner) : fight(a, foe, now);
    }

    /** Escort: shoots monsters near its owner from where it stands (an arrow every 1.5 s, never picked up). */
    static int shoot(AutomatonWork a, long now) {
        EntityPlayer owner = a.owner();
        if (owner == null) return 40;
        EntityLivingBase foe = foe(a, around(owner, GUARD + 6), owner);
        if (foe == null) return heel(a, owner);
        EntityLiving b = a.body();
        State s = state(a);
        if (!b.canEntityBeSeen(foe)) {
            a.moveTo(foe.posX, foe.posY, foe.posZ);
            return 10;
        }
        if (now < s.nextAct) return (int) Math.max(1, s.nextAct - now);
        if (!pay(a, 1)) return 40;
        b.faceEntity(foe, 30, 30);
        EntityArrow arrow = new EntityArrow(b.worldObj, b, foe, 1.6F, 2.0F);
        arrow.setDamage(1.5 + 0.5 * a.age());
        arrow.canBePickedUp = 0;
        b.worldObj.spawnEntityInWorld(arrow);
        s.nextAct = now + 30;
        return 30;
    }

    // ---------------------------------------------------------------- Aevitas

    /** Escort: mends its owner (every 2 s while hurt). */
    static int mend(AutomatonWork a, long now) {
        EntityPlayer owner = a.owner();
        if (owner == null) return 40;
        State s = state(a);
        if (owner.getHealth() < owner.getMaxHealth() && now >= s.nextAct
            && a.body()
                .getDistanceSqToEntity(owner) < 64
            && pay(a, 2)) {
            owner.heal(1 + a.age() / 4f);
            s.nextAct = now + 40;
        }
        return heel(a, owner);
    }

    /**
     * Worker: reaps ripe crops in its workplace into its Dock (replanting them), plants its Dock's seeds on empty
     * farmland, and gives growing crops a tick. Finds work with a bounded walk, then goes to it.
     */
    static int fields(AutomatonWork a, long now) {
        State s = state(a);
        EntityLiving b = a.body();
        World w = b.worldObj;
        if (s.goal != null) {
            int[] g = s.goal;
            if (b.getDistanceSq(g[0] + 0.5, g[1] + 0.5, g[2] + 0.5) > 9) {
                if (a.moveTo(g[0] + 0.5, g[1], g[2] + 0.5)) return 10;
                s.goal = null;
                return NO_PATH;
            }
            s.goal = null;
            if (!w.blockExists(g[0], g[1], g[2])) return 10;
            work(a, w, g[0], g[1], g[2]);
            return 10;
        }
        int[] wp = a.workplace();
        int sx = wp[3] - wp[0] + 1, sy = wp[4] - wp[1] + 1, sz = wp[5] - wp[2] + 1;
        long size = (long) sx * sy * sz;
        for (int i = 0; i < 256; i++) {
            long c = Math.floorMod(s.cursor, size);
            s.cursor = c + 1;
            int x = wp[0] + (int) (c % sx), z = wp[2] + (int) ((c / sx) % sz), y = wp[1] + (int) (c / ((long) sx * sz));
            if (y < 1 || y > 254 || !w.blockExists(x, y, z)) continue;
            if (wanted(a, w, x, y, z)) {
                s.goal = new int[] { x, y, z };
                return 2;
            }
        }
        return 40;
    }

    /** Whether there is field work at this block: a ripe crop, empty farmland it has seed for, or a growing crop. */
    static boolean wanted(AutomatonWork a, World w, int x, int y, int z) {
        Block blk = w.getBlock(x, y, z);
        if (blk == Blocks.farmland) return w.isAirBlock(x, y + 1, z) && seed(a.store(), w, x, y + 1, z) >= 0;
        if (!(blk instanceof IPlantable)) return false;
        if (blk instanceof net.minecraft.block.IGrowable g && !(blk instanceof net.minecraft.block.BlockStem)
            && !g.func_149851_a(w, x, y, z, false)) return true; // ripe: to reap
        return StarJobs.growable(w, x, y, z, blk); // growing: to tend
    }

    /** Does the work at a block it reached. */
    static void work(AutomatonWork a, World w, int x, int y, int z) {
        EntityPlayer actor = a.actor();
        Block blk = w.getBlock(x, y, z);
        if (blk == Blocks.farmland) {
            IInventory store = a.store();
            int k = seed(store, w, x, y + 1, z);
            if (k < 0 || !w.isAirBlock(x, y + 1, z) || !ConfluenceForces.mayChange(actor, x, y + 1, z) || !pay(a, 0.5))
                return;
            ItemStack seed = store.getStackInSlot(k);
            Block plant = ((IPlantable) seed.getItem()).getPlant(w, x, y + 1, z);
            w.setBlock(x, y + 1, z, plant, ((IPlantable) seed.getItem()).getPlantMetadata(w, x, y + 1, z), 3);
            store.decrStackSize(k, 1);
            store.markDirty();
            return;
        }
        List<ItemStack> drops = StarJobs.reap(w, x, y, z, actor, () -> pay(a, 1));
        if (drops != null) {
            for (ItemStack d : drops) storeOrDrop(a, d);
            return;
        }
        if (StarJobs.growable(w, x, y, z, blk) && pay(a, 0.25)) blk.updateTick(w, x, y, z, w.rand);
    }

    /** A slot holding a crop seed that can be planted here, or -1. */
    static int seed(IInventory store, World w, int x, int y, int z) {
        if (store == null) return -1;
        for (int k = 0; k < store.getSizeInventory(); k++) {
            ItemStack s = store.getStackInSlot(k);
            if (s == null || !(s.getItem() instanceof IPlantable p) || p.getPlantType(w, x, y, z) != EnumPlantType.Crop)
                continue;
            Block plant = p.getPlant(w, x, y, z);
            if (plant != null && plant.canPlaceBlockAt(w, x, y, z)) return k;
        }
        return -1;
    }

    static void storeOrDrop(AutomatonWork a, ItemStack s) {
        IInventory store = a.store();
        ItemStack left = store == null ? s : Around.insert(store, s, 1);
        if (left == null || left.stackSize <= 0) return;
        EntityLiving b = a.body();
        b.worldObj.spawnEntityInWorld(new EntityItem(b.worldObj, b.posX, b.posY + 0.5, b.posZ, left));
    }
}
