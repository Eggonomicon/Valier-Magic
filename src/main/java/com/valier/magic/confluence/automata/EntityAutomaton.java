package com.valier.magic.confluence.automata;

import java.util.UUID;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.perf.Cost;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.socket.SocketHosts;

import cpw.mods.fml.relauncher.ReflectionHelper;

/**
 * A mobile automaton (1.4): a worker bound to the box of a Workplace Marker, or an escort bound to its owner.
 * <ul>
 * <li><b>Cheap when idle:</b> the vanilla living update runs only while it walks, falls, burns or was just hit (and
 * once a second otherwise); its kind's step runs only when due.</li>
 * <li><b>Pathing:</b> its own navigator: a worker never paths out of its workplace, any failed path makes it wait 10 s,
 * and the search reaches 24 blocks (40 for a 65 workplace).</li>
 * <li><b>Stores:</b> ember and starlight buffers. A worker tops them up from a Dock in its workplace every 5 s; an
 * escort takes ember from its owner's Mantle Jars and pays for starlight with ember (4 a point) unless Sorcery's
 * {@link Roster#ownerStarlight} hook gives it.</li>
 * <li><b>Escorts</b> never stray more than 32 blocks (they catch up), and fold back to their owner when the owner logs
 * off, changes dimension or isn't in its world.</li>
 * <li><b>Harm:</b> players never hurt automata; monsters, fire and lava can. An Eventide or later body never breaks. A
 * broken automaton drops folded, body, anima and sockets kept.</li>
 * <li>Its owner folds it with an empty hand while sneaking; without sneaking they see its state.</li>
 * </ul>
 */
public class EntityAutomaton extends EntityCreature implements IAutomatonView {

    /** Self-tests: kind steps run, living updates skipped while idle. */
    public static long steps, idleSkips;
    /** Slow updates logged (at most 20 a run). */
    static int slowLogs;
    /** Self-tests: nanoseconds spent in automata updates, all told. */
    public static long totalNanos;
    /** Escorts out, by owner (server side). */
    static final java.util.Map<UUID, java.util.List<EntityAutomaton>> ESCORTS = new java.util.HashMap<>();

    /** The i-th escort's own stack for this player, if it is out in their world (its sockets work for them). */
    public static ItemStack escortStack(EntityPlayer p, int i) {
        java.util.List<EntityAutomaton> l = ESCORTS.get(p.getUniqueID());
        if (l == null || i >= l.size()) return null;
        EntityAutomaton a = l.get(i);
        return a.isDead || a.worldObj != p.worldObj ? null : a.stack;
    }

    UUID owner;
    String kind = "", ember = "";
    int bodyIndex;
    /** The workplace box {x0, y0, z0, x1, y1, z1}, or null for an escort. */
    int[] workplace;
    /** The folded stack it came from (sockets, heat); goes back on fold. */
    ItemStack stack;
    double bufEmber, bufStar;
    NBTTagCompound data = new NBTTagCompound();
    long nextJob, nextRefill, nextFollow;
    int[] dock;
    long dockSearch;
    /** Filled sockets (each makes a worker 10% faster). */
    int filled;

    public EntityAutomaton(World w) {
        super(w);
        setSize(0.6f, 1.45f);
        try {
            ReflectionHelper
                .setPrivateValue(EntityLiving.class, this, new Navigate(this, w), "navigator", "field_70699_by");
        } catch (RuntimeException e) {
            // keep the vanilla navigator: only the workplace bound and the wait after a failure are lost
        }
        getNavigator().setAvoidsWater(true);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        getDataWatcher().addObject(20, 0);
        getDataWatcher().addObject(21, "");
    }

    /** Sets it up from a folded stack. */
    void setup(ItemStack folded, UUID owner, int[] workplace) {
        this.stack = folded.copy();
        this.stack.stackSize = 1;
        this.owner = owner;
        this.kind = AutomatonParts.kind(folded);
        this.ember = AutomatonParts.ember(folded);
        this.bodyIndex = AutomatonParts.bodyIndex(folded);
        this.workplace = workplace;
        NBTTagCompound t = AutomatonParts.tag(this.stack);
        bufEmber = t.getDouble(AutomatonParts.BUF_EMBER);
        bufStar = t.getDouble(AutomatonParts.BUF_STAR);
        filled = SocketHosts.hasHeat(this.stack) ? SocketHosts.effects(this.stack)
            .size() : 0;
        applyBody();
        setHealth(getMaxHealth());
    }

    void applyBody() {
        AutomatonParts.Body b = body();
        getDataWatcher().updateObject(20, bodyIndex);
        getDataWatcher().updateObject(21, ember == null ? "" : ember);
        double hp = b.health * ("iron".equals(ember) ? 1.5 : 1.0);
        double speed = b.speed * ("copper".equals(ember) ? 1.25 : 1.0);
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(hp);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(speed);
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue("lead".equals(ember) ? 1.0 : 0.3);
        getEntityAttribute(SharedMonsterAttributes.followRange)
            .setBaseValue(workplace != null && AutomatonParts.workplaceRadius(b.age) >= 32 ? 40 : 24);
        isImmuneToFire = b.eternal;
    }

    public AutomatonParts.Body body() {
        return AutomatonParts.body(bodyIndex);
    }

    /** The body index, for the renderer (synced). */
    public int bodyShown() {
        return getDataWatcher().getWatchableObjectInt(20);
    }

    /** The form (ember aspect id), for the renderer (synced). */
    public String formShown() {
        return getDataWatcher().getWatchableObjectString(21);
    }

    public IAutomatonKind kindOf() {
        Aspect a = Aspect.byId(kind);
        return a == null ? null : Automata.kind(a);
    }

    /** Self-tests: path searches run, searches that hit the 256-place ceiling. */
    public static long[] pathStats() {
        return new long[] { BoundedPathFinder.searches, BoundedPathFinder.capped };
    }

    /** True when its own navigator is in place (the workplace bound and the wait after a failure). */
    public boolean ownNavigator() {
        return getNavigator() instanceof Navigate;
    }

    public String kindId() {
        return kind;
    }

    public double storedEmber() {
        return bufEmber;
    }

    public double storedStar() {
        return bufStar;
    }

    /** The owner's name (from the server's profile cache), or the start of their id. */
    public String ownerName() {
        if (owner == null) return "";
        net.minecraft.server.MinecraftServer s = net.minecraft.server.MinecraftServer.getServer();
        com.mojang.authlib.GameProfile g = s == null ? null
            : s.func_152358_ax()
                .func_152652_a(owner);
        return g != null ? g.getName()
            : owner.toString()
                .substring(0, 8);
    }

    public boolean isEscort() {
        return workplace == null;
    }

    public double emberCapacity() {
        return 2500.0 * body().age;
    }

    public double starCapacity() {
        return 1000.0 * body().age;
    }

    // ---- vanilla behaviour

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(40);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.25);
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(24);
    }

    @Override
    public boolean isAIEnabled() {
        return true;
    }

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    protected void fall(float distance) {}

    @Override
    public boolean allowLeashing() {
        return false;
    }

    @Override
    protected boolean canTriggerWalking() {
        return false;
    }

    @Override
    public boolean attackEntityFrom(DamageSource src, float amount) {
        if (src == DamageSource.outOfWorld) return super.attackEntityFrom(src, amount);
        if (body().eternal) return false;
        if (src.getEntity() instanceof EntityPlayer) return false; // players never hurt automata
        return super.attackEntityFrom(src, amount);
    }

    @Override
    protected void dropFewItems(boolean byPlayer, int looting) {}

    @Override
    protected void dropEquipment(boolean byPlayer, int looting) {}

    @Override
    public void onDeath(DamageSource src) {
        super.onDeath(src);
        if (!worldObj.isRemote && stack != null) {
            // broken: it drops folded, body, anima and sockets kept
            entityDropItem(folded(), 0.5f);
            stack = null;
            Roster.get()
                .removed(owner, getUniqueID());
        }
    }

    @Override
    protected boolean interact(EntityPlayer p) {
        if (worldObj.isRemote || owner == null || !owner.equals(p.getUniqueID()) || p.getHeldItem() != null)
            return false;
        if (p.isSneaking()) {
            ItemStack f = fold();
            if (f != null && !p.inventory.addItemStackToInventory(f)) entityDropItem(f, 0.5f);
            return true;
        }
        p.addChatMessage(
            new ChatComponentTranslation(
                "valiermagic.automaton.state",
                AutomatonParts.kindName(kind),
                (int) bufEmber,
                (int) bufStar,
                (int) getHealth()));
        return true;
    }

    /** The folded stack as it is now (buffers kept). */
    public ItemStack folded() {
        ItemStack f = stack == null ? AutomatonParts.fold(bodyIndex, kind, ember) : stack.copy();
        NBTTagCompound t = AutomatonParts.tag(f);
        if (owner != null) t.setString(AutomatonParts.OWNER, owner.toString());
        t.setDouble(AutomatonParts.BUF_EMBER, bufEmber);
        t.setDouble(AutomatonParts.BUF_STAR, bufStar);
        return f;
    }

    @Override
    public void setDead() {
        super.setDead();
        java.util.List<EntityAutomaton> l = owner == null ? null : ESCORTS.get(owner);
        if (l != null && l.remove(this) && l.isEmpty()) ESCORTS.remove(owner);
    }

    /** Folds it: removes it from the world and the roster; returns its stack (null if already gone). */
    public ItemStack fold() {
        if (isDead || stack == null) return null;
        ItemStack f = folded();
        stack = null;
        setDead();
        Roster.get()
            .removed(owner, getUniqueID());
        return f;
    }

    // ---- the update

    @Override
    public void onUpdate() {
        if (worldObj.isRemote) {
            super.onUpdate();
            return;
        }
        long t0 = Cost.start();
        long now = worldObj.getTotalWorldTime();
        boolean active = !getNavigator().noPath() || !onGround
            || hurtTime > 0
            || isBurning()
            || isInWater()
            || handleLavaMovement()
            || Math.abs(motionX) + Math.abs(motionZ) > 0.003
            || posY < 0;
        if (active || (now + getEntityId()) % 20 == 0) super.onUpdate();
        else {
            ticksExisted++;
            idleSkips++;
        }
        long t1 = System.nanoTime(), t2 = t1;
        if (!isDead && stack != null) {
            if (owner != null && (now + getEntityId()) % 600 == 0) Roster.get()
                .seen(owner, getUniqueID(), dimension, chunkCoordX, chunkCoordZ);
            if (isEscort()) escort(now);
            else if (now >= nextRefill) refillFromDock(now);
            t2 = System.nanoTime();
            if (!isDead && now >= nextJob) runJob(now);
        }
        long t3 = System.nanoTime();
        totalNanos += t3 - t0;
        if (t3 - t0 > 20_000_000L && slowLogs++ < 20) com.valier.magic.ValierMagic.LOG.warn(
            "Slow automaton update ({}): {} ms living, {} ms stores, {} ms job (active {})",
            kind,
            (t1 - t0) / 1e6,
            (t2 - t1) / 1e6,
            (t3 - t2) / 1e6,
            active);
        Cost.add("Automata", t0);
    }

    void runJob(long now) {
        if (!Automata.warm(worldObj, owner, "[ValierAutomaton]")) {
            nextJob = now + 1;
            return;
        }
        IAutomatonKind k = kindOf();
        int wait = k == null ? MagicScheduler.SLEEP : k.tick(this, now);
        steps++;
        if (wait < 0) wait = 200;
        double speed = 1 + 0.1 * filled + ("dawnstone".equals(ember) ? 0.25 : 0);
        nextJob = now + Math.max(1, Math.round(Math.max(1, wait) / (isEscort() ? 1.0 : speed)));
    }

    /** Escorts: fold when the owner isn't here; catch up past 32 blocks; walk after them past 5. */
    void escort(long now) {
        if (now < nextFollow) return;
        nextFollow = now + 10;
        EntityPlayer p = owner == null ? null : worldObj.func_152378_a(owner);
        if (p == null || p.isDead) {
            Roster.get()
                .returnTo(owner, fold());
            return;
        }
        java.util.List<EntityAutomaton> mine = ESCORTS.computeIfAbsent(owner, k -> new java.util.ArrayList<>());
        if (!mine.contains(this)) mine.add(this);
        double d = getDistanceSqToEntity(p);
        if (d > 32 * 32) {
            setLocationAndAngles(p.posX + rand.nextGaussian(), p.posY, p.posZ + rand.nextGaussian(), rotationYaw, 0);
            getNavigator().clearPathEntity();
        } else if (d > 25 && getNavigator().noPath()) getNavigator().tryMoveToEntityLiving(p, 1.2);
        if (now >= nextRefill) {
            nextRefill = now + 100;
            double want = emberCapacity() - bufEmber;
            if (want >= 100 && !p.capabilities.isCreativeMode) {
                double n = Math.min(want, 500);
                if (EmberItems.take(p, n, false)) bufEmber += n;
            } else if (p.capabilities.isCreativeMode) bufEmber = emberCapacity();
            double wantStar = starCapacity() - bufStar;
            if (wantStar > 0 && Roster.ownerStarlight != null)
                bufStar += Math.max(0, Roster.ownerStarlight.apply(p, Math.min(wantStar, 250.0)));
        }
    }

    /** Workers: top up from a Dock in the workplace every 5 s. */
    void refillFromDock(long now) {
        nextRefill = now + 100;
        TileAutomatonDock d = dockTile(now);
        if (d == null) return;
        bufEmber += d.give(emberCapacity() - bufEmber, true);
        bufStar += d.give(starCapacity() - bufStar, false);
    }

    TileAutomatonDock dockTile(long now) {
        if (dock != null && worldObj.blockExists(dock[0], dock[1], dock[2])
            && worldObj.getTileEntity(dock[0], dock[1], dock[2]) instanceof TileAutomatonDock d
            && inWorkplace(d.xCoord, d.yCoord, d.zCoord)) return d;
        dock = null;
        if (workplace == null || now < dockSearch) return null;
        dockSearch = now + 600;
        for (int cx = workplace[0] >> 4; cx <= workplace[3] >> 4; cx++)
            for (int cz = workplace[2] >> 4; cz <= workplace[5] >> 4; cz++) {
                if (!worldObj.getChunkProvider()
                    .chunkExists(cx, cz)) continue;
                for (Object o : worldObj.getChunkFromChunkCoords(cx, cz).chunkTileEntityMap.values())
                    if (o instanceof TileAutomatonDock d && !d.isInvalid()
                        && inWorkplace(d.xCoord, d.yCoord, d.zCoord)) {
                            dock = new int[] { d.xCoord, d.yCoord, d.zCoord };
                            return d;
                        }
            }
        return null;
    }

    public boolean inWorkplace(double x, double y, double z) {
        int[] w = workplace;
        return w == null || x >= w[0] && x < w[3] + 1 && y >= w[1] - 1 && y < w[4] + 2 && z >= w[2] && z < w[5] + 1;
    }

    // ---- IAutomatonView

    @Override
    public EntityLiving entity() {
        return this;
    }

    @Override
    public UUID owner() {
        return owner;
    }

    @Override
    public EntityPlayer asOwner() {
        UUID id = owner != null ? owner : new UUID(0, 0);
        return FakePlayerFactory.get((WorldServer) worldObj, new GameProfile(id, "[ValierAutomaton]"));
    }

    @Override
    public int[] workplace() {
        return workplace;
    }

    @Override
    public int age() {
        return body().age;
    }

    @Override
    public boolean take(double e, double s, boolean simulate) {
        double needE = e, needS = s;
        // an escort with no starlight source pays for starlight with ember, 4 a point
        if (isEscort() && bufStar + 1e-9 < s && Roster.ownerStarlight == null) {
            needE += 4 * s;
            needS = 0;
        }
        if (bufEmber + 1e-9 < needE || bufStar + 1e-9 < needS) return false;
        if (!simulate) {
            bufEmber -= needE;
            bufStar -= needS;
        }
        return true;
    }

    @Override
    public NBTTagCompound data() {
        return data;
    }

    @Override
    public IInventory dock() {
        return workplace == null ? null : dockTile(worldObj.getTotalWorldTime());
    }

    // ---- NBT

    @Override
    public void writeEntityToNBT(NBTTagCompound tag) {
        super.writeEntityToNBT(tag);
        if (owner != null) tag.setString("Owner", owner.toString());
        tag.setString("Kind", kind);
        tag.setString("Ember", ember == null ? "" : ember);
        tag.setInteger("Body", bodyIndex);
        if (workplace != null) tag.setTag("Workplace", new NBTTagIntArray(workplace));
        if (stack != null) tag.setTag("Stack", stack.writeToNBT(new NBTTagCompound()));
        tag.setDouble("BufEmber", bufEmber);
        tag.setDouble("BufStar", bufStar);
        tag.setTag("Data", data);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound tag) {
        super.readEntityFromNBT(tag);
        try {
            owner = tag.hasKey("Owner") ? UUID.fromString(tag.getString("Owner")) : null;
        } catch (IllegalArgumentException e) {
            owner = null;
        }
        kind = tag.getString("Kind");
        ember = tag.getString("Ember");
        bodyIndex = tag.getInteger("Body");
        workplace = tag.hasKey("Workplace") ? tag.getIntArray("Workplace") : null;
        if (workplace != null && workplace.length != 6) workplace = null;
        stack = tag.hasKey("Stack") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Stack")) : null;
        bufEmber = tag.getDouble("BufEmber");
        bufStar = tag.getDouble("BufStar");
        data = tag.getCompoundTag("Data");
        filled = stack != null && SocketHosts.hasHeat(stack) ? SocketHosts.effects(stack)
            .size() : 0;
        float hp = getHealth();
        applyBody();
        setHealth(hp);
    }

    /**
     * The automaton's navigator: a worker never paths out of its workplace; a failed path makes it wait 10 s before it
     * searches again.
     */
    static final class Navigate extends PathNavigate {

        final EntityAutomaton a;
        long waitUntil;
        /** Self-tests: path searches refused while waiting or out of the workplace. */
        static long refused;

        Navigate(EntityAutomaton a, World w) {
            super(a, w);
            this.a = a;
        }

        /** Paths come from the bounded finder: 256 places at most, loaded chunks only, inside the workplace. */
        @Override
        public net.minecraft.pathfinding.PathEntity getPathToXYZ(double x, double y, double z) {
            if (!a.onGround && !a.isInWater()) return null;
            return new BoundedPathFinder(a.worldObj, true, a.workplace).find(a, x, y, z, getPathSearchRange());
        }

        @Override
        public net.minecraft.pathfinding.PathEntity getPathToEntityLiving(net.minecraft.entity.Entity e) {
            if (!a.onGround && !a.isInWater()) return null;
            return new BoundedPathFinder(a.worldObj, true, a.workplace)
                .find(a, e.posX, e.boundingBox.minY, e.posZ, getPathSearchRange());
        }

        boolean waiting() {
            if (a.worldObj.getTotalWorldTime() < waitUntil) {
                refused++;
                return true;
            }
            return false;
        }

        @Override
        public boolean tryMoveToXYZ(double x, double y, double z, double speed) {
            if (waiting()) return false;
            if (!a.inWorkplace(x, y, z)) {
                refused++;
                return false;
            }
            boolean ok = super.tryMoveToXYZ(x, y, z, speed);
            if (!ok) waitUntil = a.worldObj.getTotalWorldTime() + 200;
            return ok;
        }

        @Override
        public boolean tryMoveToEntityLiving(net.minecraft.entity.Entity e, double speed) {
            if (waiting()) return false;
            if (!a.inWorkplace(e.posX, e.posY, e.posZ)) {
                refused++;
                return false;
            }
            boolean ok = super.tryMoveToEntityLiving(e, speed);
            if (!ok) waitUntil = a.worldObj.getTotalWorldTime() + 200;
            return ok;
        }
    }
}
