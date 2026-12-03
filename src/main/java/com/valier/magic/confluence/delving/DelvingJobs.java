package com.valier.magic.confluence.delving;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentLinkedQueue;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.perf.Cost;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The server side of the Delving Wand. Breaking a block with a wand whose shape is not Single starts a job: the rest of
 * the shape is broken over the next ticks, at most {@code blocksPerTick} a player and {@code budgetMs} for all jobs a
 * tick, each block as the player ({@code tryHarvestBlock}: BreakEvent, so claims hold; harvest level; the wand's
 * ember).
 * A player has one job at a time; it ends if the player leaves, changes world, puts the wand away or runs out of
 * ember. Whatever a wand breaks drops into its holder's inventory, and the XP goes to them.
 */
public final class DelvingJobs {

    public static final DelvingJobs INSTANCE = new DelvingJobs();

    private DelvingJobs() {}

    /** True while a job breaks a block (its break is no new use). */
    static boolean busy;
    /** True while a right-click action asks claims about blocks (a question, no break: no XP, no use). */
    static boolean acting;

    static final class Job {

        final EntityPlayerMP p;
        final World w;
        final List<int[]> todo;
        final Block[] block;
        final int[] meta;
        int next, done;
        final long started;
        boolean empty;
        /** The wand (this very stack) and the ember the job owes it, paid once when the job ends. */
        final ItemStack wand;
        double owed;

        Job(EntityPlayerMP p, World w, List<int[]> todo, ItemStack wand) {
            this.p = p;
            this.w = w;
            this.todo = todo;
            this.wand = wand;
            block = new Block[todo.size()];
            meta = new int[todo.size()];
            for (int i = 0; i < todo.size(); i++) {
                int[] c = todo.get(i);
                block[i] = w.getBlock(c[0], c[1], c[2]);
                meta[i] = w.getBlockMetadata(c[0], c[1], c[2]);
            }
            started = w.getTotalWorldTime();
        }
    }

    static final Map<EntityPlayerMP, Job> JOBS = new LinkedHashMap<>();
    /** Shape changes from the network thread, applied on the server thread: {player, shape index}. */
    static final ConcurrentLinkedQueue<Object[]> SHAPES = new ConcurrentLinkedQueue<>();

    /** Self-tests: jobs started, blocks broken by jobs, blocks a job passed over, the slowest tick (ms). */
    public static long started, broken, passed, worked;
    /** Self-tests: the most blocks one job broke in a tick. */
    public static int mostInATick;
    public static double worstMs, totalMs;

    public static boolean running(EntityPlayer p) {
        return JOBS.containsKey(p);
    }

    public static int jobs() {
        return JOBS.size();
    }

    /** Self-tests: drop every job and zero the counters. */
    public static void reset() {
        for (Job j : JOBS.values()) settle(j);
        JOBS.clear();
        started = broken = passed = worked = 0;
        mostInATick = 0;
        worstMs = totalMs = 0;
    }

    // ---- a use starts

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void broke(BlockEvent.BreakEvent e) {
        if (acting || e.isCanceled() || e.world.isRemote) return;
        if (!(e.getPlayer() instanceof EntityPlayerMP p) || p.playerNetServerHandler == null) return;
        ItemStack held = p.getCurrentEquippedItem();
        if (!ItemDelvingWand.is(held)) return;
        int xp = e.getExpToDrop();
        if (xp > 0) { // to the player, not on the block (the first block and every block of a job)
            e.setExpToDrop(0);
            p.addExperience(xp);
        }
        if (busy || !DelvingConfig.enabled || JOBS.containsKey(p)) return;
        DelvingShape shape = ItemDelvingWand.shape(held);
        if (shape == DelvingShape.SINGLE) return;
        if (!ItemDelvingWand.charged(held, p)) ItemDelvingWand.refill(held, p);
        if (!ItemDelvingWand.charged(held, p)) return; // an empty wand digs one block, as a hand
        long t0 = Cost.start();
        int age = ItemDelvingWand.age(held);
        List<int[]> found = ShapeSearch.find(
            e.world,
            e.x,
            e.y,
            e.z,
            sideHit(p, e.x, e.y, e.z),
            facing(p),
            feetY(p),
            shape,
            DelvingConfig.cap(age),
            ItemDelvingWand.harvestLevel(age));
        Cost.add("Delving", t0);
        if (found.size() <= 1) return;
        JOBS.put(p, new Job(p, e.world, new ArrayList<>(found.subList(1, found.size())), held));
        started++;
    }

    /** The face the player is breaking: from a ray trace, else from where they look. */
    public static int sideHit(EntityPlayer p, int x, int y, int z) {
        MovingObjectPosition mop = ((ItemDelvingWand) DelvingContent.wand).rayTrace(p.worldObj, p);
        if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
            && mop.blockX == x
            && mop.blockY == y
            && mop.blockZ == z) return mop.sideHit;
        if (p.rotationPitch > 45) return 1;
        if (p.rotationPitch < -45) return 0;
        int f = facing(p);
        return f == 0 ? 2 : f == 1 ? 5 : f == 2 ? 3 : 4;
    }

    /** 0 south, 1 west, 2 north, 3 east. */
    public static int facing(EntityPlayer p) {
        return MathHelper.floor_double(p.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
    }

    /** The block the player's feet are in. */
    public static int feetY(EntityPlayer p) {
        return MathHelper.floor_double(p.boundingBox.minY + 0.001);
    }

    // ---- jobs run

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        for (Object[] r; (r = SHAPES.poll()) != null;) {
            EntityPlayerMP p = (EntityPlayerMP) r[0];
            ItemStack held = p.getCurrentEquippedItem();
            if (ItemDelvingWand.is(held)) ItemDelvingWand.setShape(held, DelvingShape.byIndex((Integer) r[1]));
        }
        if (JOBS.isEmpty()) return;
        long c0 = Cost.start();
        long t0 = System.nanoTime(), budget = (long) (DelvingConfig.budgetMs * 1_000_000);
        List<Job> again = new ArrayList<>();
        Iterator<Job> it = JOBS.values()
            .iterator();
        while (it.hasNext()) {
            Job j = it.next();
            boolean alive = true;
            int n = 0;
            while (alive && j.next < j.todo.size()
                && n < DelvingConfig.blocksPerTick
                && System.nanoTime() - t0 < budget) {
                alive = step(j);
                n++;
            }
            mostInATick = Math.max(mostInATick, n);
            if (!alive || j.next >= j.todo.size() || j.w.getTotalWorldTime() - j.started > 1200) {
                it.remove();
                settle(j);
                if (j.empty) j.p.addChatComponentMessage(new ChatComponentTranslation("valiermagic.delving.empty"));
            } else if (n > 0) { // round robin: a job that worked goes to the back
                it.remove();
                again.add(j);
            }
            if (System.nanoTime() - t0 >= budget) break;
        }
        for (Job j : again) JOBS.put(j.p, j);
        double ms = (System.nanoTime() - t0) / 1e6;
        worked++;
        totalMs += ms;
        worstMs = Math.max(worstMs, ms);
        Cost.add("Delving", c0);
    }

    /**
     * The job's ember comes off the wand once, at its end: a held item whose NBT changes every tick would make the
     * player's client start its next block over and over.
     */
    static void settle(Job j) {
        if (j.owed <= 0) return;
        ItemDelvingWand.setCharge(j.wand, ItemDelvingWand.charge(j.wand) - j.owed);
        ItemDelvingWand.spent += j.owed;
        j.owed = 0;
    }

    /** Ember the job may still spend: the charge less what it owes, topped up from the bag if short. */
    static boolean canPay(Job j) {
        if (j.p.capabilities.isCreativeMode) return true;
        double cost = DelvingConfig.emberPerBlock;
        if (ItemDelvingWand.charge(j.wand) - j.owed + 1e-9 >= cost) return true;
        settle(j); // the refill writes the charge anyway: pay what is owed first
        ItemDelvingWand.refill(j.wand, j.p);
        return ItemDelvingWand.charge(j.wand) + 1e-9 >= cost;
    }

    /** One block of a job; false when the job must end. */
    static boolean step(Job j) {
        EntityPlayerMP p = j.p;
        if (p.isDead || p.playerNetServerHandler == null || p.worldObj != j.w) return false;
        ItemStack held = p.getCurrentEquippedItem();
        if (held != j.wand) return false; // put away (or moved)
        int i = j.next++;
        int[] c = j.todo.get(i);
        World w = j.w;
        int age = ItemDelvingWand.age(held);
        if (!w.blockExists(c[0], c[1], c[2]) || w.getBlock(c[0], c[1], c[2]) != j.block[i]
            || w.getBlockMetadata(c[0], c[1], c[2]) != j.meta[i]
            || !ShapeSearch.breakable(w, c[0], c[1], c[2], ItemDelvingWand.harvestLevel(age))) {
            passed++;
            return true;
        }
        if (!canPay(j)) {
            j.empty = true;
            return false;
        }
        busy = true; // the wand's own onBlockDestroyed leaves the paying to the job
        try {
            if (p.theItemInWorldManager.tryHarvestBlock(c[0], c[1], c[2])) {
                broken++;
                j.done++;
                if (!p.capabilities.isCreativeMode && w.getBlock(c[0], c[1], c[2]) != j.block[i])
                    j.owed += DelvingConfig.emberPerBlock;
            } else passed++;
        } finally {
            busy = false;
        }
        return true;
    }

    // ---- drops into the inventory

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void drops(BlockEvent.HarvestDropsEvent e) {
        if (e.world.isRemote || !(e.harvester instanceof EntityPlayerMP p) || e.drops == null || e.drops.isEmpty())
            return;
        if (!ItemDelvingWand.is(p.getCurrentEquippedItem())) return;
        for (ItemStack d : e.drops) {
            if (d == null || d.stackSize <= 0) continue;
            if (e.dropChance < 1 && e.world.rand.nextFloat() > e.dropChance) continue;
            give(p, d.copy());
        }
        e.drops.clear();
    }

    /** Into the inventory; what doesn't fit lands at the player's feet. */
    public static void give(EntityPlayer p, ItemStack s) {
        if (s == null || s.stackSize <= 0) return;
        if (p.inventory.addItemStackToInventory(s) && s.stackSize <= 0) return;
        if (s.stackSize <= 0) return;
        EntityItem item = new EntityItem(p.worldObj, p.posX, p.posY + 0.2, p.posZ, s);
        item.delayBeforeCanPickup = 0;
        item.motionX = item.motionY = item.motionZ = 0;
        p.worldObj.spawnEntityInWorld(item);
    }

    // ---- right-click actions

    /**
     * First of all handlers: other mods turn grass to path or strip logs for any item that is a shovel or an axe, and
     * the wand's own action asks claims about every block itself (a BreakEvent each), the clicked one included.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void interact(PlayerInteractEvent e) {
        if (e.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK || e.world.isRemote || !DelvingConfig.actions)
            return;
        if (!(e.entityPlayer instanceof EntityPlayerMP p) || p.playerNetServerHandler == null) return;
        ItemStack held = p.getCurrentEquippedItem();
        if (!ItemDelvingWand.is(held) || e.world.getTileEntity(e.x, e.y, e.z) != null) return;
        long t0 = Cost.start();
        acting = true;
        int done;
        try {
            done = DelvingActions.use(p, held, e.x, e.y, e.z, e.face);
        } finally {
            acting = false;
        }
        Cost.add("Delving", t0);
        // acted (or found the right block with nothing to pay): nobody else's tool handling runs on it
        if (done != 0) e.setCanceled(true);
    }
}
