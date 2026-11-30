package com.valier.magic.sorcery.confluence.boss;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;

import com.valier.magic.ValierMagic;
import com.valier.magic.codex.Codex;
import com.valier.magic.perf.Cost;
import com.valier.magic.sorcery.confluence.ConfluenceConfig;

/**
 * A boss called at a Confluence Circle. What every one of them shares, so the server stays safe and cheap:
 * <ul>
 * <li><b>Stats</b> from its {@link BossDef} (health, damage, armour by GT age, scaled by config).</li>
 * <li><b>Both arts:</b> it wards against one art at a time ({@link #ward()}, switched every 10 to 20 s): that art does
 * 20%, the other 125%, plain damage 100% ({@link ArtDamage}). Subclasses may change the rule
 * ({@link #artFactor}).</li>
 * <li><b>Its arena:</b> leashed to the stone that called it (it walks back past {@code leashRadius}, and is put back if
 * it gets far beyond); gone, without a drop, after {@code despawnMinutes} with no player near.</li>
 * <li><b>No block changes:</b> its attacks are entity damage, entity fire and particles only.</li>
 * <li><b>Its drop:</b> the trophy, when a real player hit it in its last 30 s (automated killers don't count); Codex
 * event {@code confluence.boss.<id>} for those players and the summoner.</li>
 * <li><b>Cost:</b> its whole update counts in {@code /vmagic cost} under "Bosses"; the slow checks run once a
 * second.</li>
 * <li><b>Exactly as designed:</b> it is an {@link net.minecraft.entity.IEntityOwnable} with no owner, so Infernal Mobs
 * (in GTNH) never makes it an elite: no random modifiers (Bulwark broke the ward rule) and no Infernal loot.</li>
 * </ul>
 */
public abstract class EntityConfluenceBoss extends EntityMob
    implements IBossDisplayData, net.minecraft.entity.IEntityOwnable {

    protected static final int DW_WARD = 20, DW_PHASE = 21;
    private static final int HIT_MEMORY_TICKS = 600;

    private int homeX, homeY, homeZ;
    private boolean homeSet;
    private String team = "", summonerName = "";
    private UUID summoner;
    private String pair; // the Twin Lights share a pair key
    private long wardUntil;
    private int lonelyTicks;
    private final Map<UUID, Long> hitters = new HashMap<>();
    private long lastRealHit = -1;
    private long lastMelee = -100;
    protected int bolts; // its projectiles alive (EntityBossBolt counts down when one goes)

    /** Self-tests only: a fake player's hits count as a player's (the trophy rule), as no real player is online. */
    public static volatile boolean countFakePlayersForTests;

    protected EntityConfluenceBoss(World w) {
        super(w);
        experienceValue = 50 + 25 * def().age;
        func_110163_bv(); // persistent: never despawns like a normal mob (its own rule is below)
    }

    /** The boss id ({@link ConfluenceBosses}); a constant, called from the constructor. */
    public abstract String bossId();

    public BossDef def() {
        return ConfluenceBosses.def(bossId());
    }

    /**
     * Fireproof bosses ignore fire, lava and burning from the world. Not vanilla's isImmuneToFire: that would also
     * shrug off every fire-flagged hit, and Embers' ember weapons strike with fire.
     */
    protected boolean fireproof() {
        return false;
    }

    /** Flying bosses (no gravity, own movement); spawn spots then need no floor. */
    public boolean flies() {
        return false;
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        dataWatcher.addObject(DW_WARD, (byte) 0);
        dataWatcher.addObject(DW_PHASE, (byte) 0);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        BossDef d = def();
        getEntityAttribute(SharedMonsterAttributes.maxHealth)
            .setBaseValue(Math.max(1, d.health * ConfluenceConfig.healthScale));
        getEntityAttribute(SharedMonsterAttributes.attackDamage)
            .setBaseValue(Math.max(1, d.damage * ConfluenceConfig.damageScale));
        getEntityAttribute(SharedMonsterAttributes.knockbackResistance).setBaseValue(1);
        // its leash: further targets don't matter, and vanilla's path search costs grow with the square of this
        getEntityAttribute(SharedMonsterAttributes.followRange).setBaseValue(ConfluenceConfig.leashRadius);
        getEntityAttribute(SharedMonsterAttributes.movementSpeed).setBaseValue(0.28);
    }

    @Override
    protected boolean isAIEnabled() {
        return true;
    }

    // ------------------------------------------------------------------ calling

    void setHome(int x, int y, int z, String team, UUID summoner, String summonerName, String pair) {
        homeX = x;
        homeY = y;
        homeZ = z;
        homeSet = true;
        this.team = team == null ? "" : team;
        this.summoner = summoner;
        this.summonerName = summonerName == null ? "" : summonerName;
        this.pair = pair;
        setHomeArea(x, y, z, ConfluenceConfig.leashRadius);
    }

    /** Spawned by a Calling: full health, a first ward. */
    void onSummoned() {
        setHealth(getMaxHealth());
        switchWard();
    }

    /** The Twin Lights learn each other here; one boss does nothing. */
    void linkPair(List<EntityConfluenceBoss> all) {}

    String pairKey() {
        return pair;
    }

    public int homeX() {
        return homeX;
    }

    public int homeY() {
        return homeY;
    }

    public int homeZ() {
        return homeZ;
    }

    public String team() {
        return team;
    }

    // ------------------------------------------------------------------ wards

    /** No owner (Infernal Mobs skips owned mobs, and nothing else treats an ownerless one as a pet). */
    @Override
    public String func_152113_b() {
        return "";
    }

    @Override
    public Entity getOwner() {
        return null;
    }

    /** The art it is warded against now ({@link ArtDamage#EMBER} or {@link ArtDamage#STAR}; 0 none). */
    public int ward() {
        return dataWatcher.getWatchableObjectByte(DW_WARD);
    }

    protected void setWard(int art) {
        dataWatcher.updateObject(DW_WARD, (byte) art);
    }

    /** Switches to the other art's ward for 10 to 20 s; subclasses with a fixed ward override. */
    protected void switchWard() {
        int now = ward();
        setWard(
            now == ArtDamage.EMBER ? ArtDamage.STAR
                : now == ArtDamage.STAR ? ArtDamage.EMBER : rand.nextBoolean() ? ArtDamage.EMBER : ArtDamage.STAR);
        int s = ConfluenceConfig.wardMinSeconds
            + rand.nextInt(Math.max(1, ConfluenceConfig.wardMaxSeconds - ConfluenceConfig.wardMinSeconds + 1));
        wardUntil = worldObj.getTotalWorldTime() + s * 20L;
    }

    protected int phase() {
        return dataWatcher.getWatchableObjectByte(DW_PHASE);
    }

    protected void setPhase(int p) {
        dataWatcher.updateObject(DW_PHASE, (byte) p);
    }

    /** How much of a hit of this art gets through: the ward rule; subclasses add their own (weak spots, light). */
    protected float artFactor(DamageSource s, int art) {
        int w = ward();
        if (art == ArtDamage.PLAIN || w == 0) return 1f;
        return (float) (art == w ? ConfluenceConfig.wardedArt : ConfluenceConfig.otherArt);
    }

    // ------------------------------------------------------------------ the update

    @Override
    public void onUpdate() {
        long t0 = Cost.start(), gc0 = 0;
        int chunks0 = 0;
        if (!worldObj.isRemote) {
            gc0 = gcPauseMs();
            chunks0 = loadedChunks();
            pathArea = pathAreaLoaded();
            if (com.valier.magic.test.SelfTests.ENABLED) Watchdog.start(this);
        }
        super.onUpdate();
        long t1 = System.nanoTime();
        if (!worldObj.isRemote && !isDead) {
            if (ticksExisted % 20 == 0) slowChecks();
            if (getHealth() > 0) bossTick();
        }
        if (!worldObj.isRemote) {
            if (com.valier.magic.test.SelfTests.ENABLED) Watchdog.stop();
            long d = System.nanoTime() - t0;
            if (d >= SLOW_NANOS) slowUpdate(d, t1 - t0, gcPauseMs() - gc0, loadedChunks() - chunks0);
            Cost.add("Bosses", t0);
        }
    }

    /** An update this long (10 ms) is logged (at most once every 10 s) with where the time went. */
    static final long SLOW_NANOS = 10_000_000L;
    /** Updates of 10 ms or more since the server started, and how many of them were mostly a GC pause. */
    public static int slowUpdates, slowUpdatesGc;
    private static long lastSlowLog;
    private static java.util.List<java.lang.management.GarbageCollectorMXBean> pauseBeans;

    /** Whether every chunk vanilla's path search would read is loaded (checked each update, before the AI runs). */
    private boolean pathArea = true;

    /**
     * Vanilla's AI only while the area its path search reads (its follow range and 16 more, around it) is loaded: a
     * path
     * search builds a cache of that area and would load, or even generate, a missing chunk inside this tick.
     */
    @Override
    protected void updateAITasks() {
        long t = System.nanoTime();
        if (worldObj.isRemote || pathArea) super.updateAITasks();
        else getNavigator().clearPathEntity();
        aiNanos = System.nanoTime() - t;
    }

    /** The last update's vanilla AI time (targeting, path search, steering), for the slow-update log. */
    private long aiNanos;

    private boolean pathAreaLoaded() {
        int r = (int) getEntityAttribute(SharedMonsterAttributes.followRange).getAttributeValue() + 16,
            x = MathHelper.floor_double(posX), z = MathHelper.floor_double(posZ);
        return worldObj.checkChunksExist(x - r, 0, z - r, x + r, 0, z + r);
    }

    private int loadedChunks() {
        return worldObj instanceof net.minecraft.world.WorldServer ws ? ws.theChunkProviderServer.getLoadedChunkCount()
            : 0;
    }

    private void slowUpdate(long nanos, long vanillaNanos, long gcMs, int chunksLoaded) {
        slowUpdates++;
        boolean gc = gcMs * 1_000_000L * 2 >= nanos; // half or more of it was the JVM's collector, not the boss
        if (gc) slowUpdatesGc++;
        long now = System.currentTimeMillis();
        if (now - lastSlowLog < 10_000) return;
        lastSlowLog = now;
        ValierMagic.LOG.warn(
            "Valier Magic: a {} update took {} ms ({} ms of it vanilla, {} ms of that the AI; age {} ticks; target {} at {} blocks, path {}; {} ms a GC pause, {} chunks loaded, path area loaded {}) in dim {} at {} {} {}",
            bossId(),
            String.format("%.1f", nanos / 1e6),
            String.format("%.1f", vanillaNanos / 1e6),
            String.format("%.1f", aiNanos / 1e6),
            ticksExisted,
            getAttackTarget() == null ? "none"
                : getAttackTarget().getClass()
                    .getSimpleName(),
            getAttackTarget() == null ? "-" : String.format("%.1f", getDistanceToEntity(getAttackTarget())),
            getNavigator().noPath() ? "none" : "set",
            gcMs,
            chunksLoaded,
            pathArea,
            worldObj.provider.dimensionId,
            (int) posX,
            (int) posY,
            (int) posZ);
    }

    /**
     * Self-test servers only: a daemon thread that, when one boss update has run for 20 ms, logs the server thread's
     * stack once (where a slow update spends its time).
     */
    static final class Watchdog implements Runnable {

        private static volatile long started;
        private static volatile String who;
        private static volatile boolean dumped;
        private static Thread server, dog;

        static void start(EntityConfluenceBoss b) {
            if (dog == null) {
                server = Thread.currentThread();
                dog = new Thread(new Watchdog(), "ValierMagic boss watchdog");
                dog.setDaemon(true);
                dog.start();
            }
            who = b.bossId() + " (age " + b.ticksExisted + ")";
            dumped = false;
            started = System.nanoTime();
        }

        static void stop() {
            started = 0;
        }

        @Override
        public void run() {
            while (true) {
                try {
                    Thread.sleep(4);
                } catch (InterruptedException e) {
                    return;
                }
                long s = started;
                if (s == 0 || dumped || System.nanoTime() - s < 20_000_000L) continue;
                dumped = true;
                StringBuilder sb = new StringBuilder("Valier Magic: a ").append(who)
                    .append(" update is past 20 ms; the server thread is at:");
                StackTraceElement[] st = server.getStackTrace();
                for (int i = 0; i < Math.min(45, st.length); i++) sb.append(System.lineSeparator())
                    .append("    at ")
                    .append(st[i]);
                ValierMagic.LOG.warn(sb.toString());
            }
        }
    }

    /** The JVM collectors' pause time so far, ms (cheap counters; only pauses stop the server thread). */
    static long gcPauseMs() {
        if (pauseBeans == null) {
            java.util.List<java.lang.management.GarbageCollectorMXBean> all = java.lang.management.ManagementFactory
                .getGarbageCollectorMXBeans(), pauses = new java.util.ArrayList<>();
            for (java.lang.management.GarbageCollectorMXBean b : all) if (b.getName()
                .contains("Pauses")) pauses.add(b);
            pauseBeans = pauses.isEmpty() ? all : pauses;
        }
        long t = 0;
        for (java.lang.management.GarbageCollectorMXBean b : pauseBeans) t += Math.max(0, b.getCollectionTime());
        return t;
    }

    /** Once a second: the server cap, ward switching, the leash, leaving when lonely. */
    private void slowChecks() {
        ConfluenceBosses.seen(this);
        if (!homeSet) { // a boss without a stone (spawned by a command or an egg): its home is where it stands
            setHome(
                MathHelper.floor_double(posX),
                MathHelper.floor_double(posY),
                MathHelper.floor_double(posZ),
                team,
                summoner,
                summonerName,
                pair);
        }
        if (wardUntil > 0 && worldObj.getTotalWorldTime() >= wardUntil) switchWard();
        double dx = posX - (homeX + 0.5), dz = posZ - (homeZ + 0.5);
        double far = ConfluenceConfig.leashRadius + 12;
        if (dx * dx + dz * dz > far * far) { // dragged or knocked far: back to the arena
            double[] spot = ConfluenceBosses.spot(worldObj, this, homeX, homeY, homeZ, rand.nextDouble() * 6.28);
            if (spot != null) setPositionAndUpdate(spot[0], spot[1], spot[2]);
        }
        int range = ConfluenceConfig.despawnPlayerRange;
        if (ConfluenceBosses.playersNear(worldObj, homeX + 0.5, homeY, homeZ + 0.5, range)
            .isEmpty()) {
            lonelyTicks += 20;
            if (lonelyTicks >= ConfluenceConfig.despawnMinutes * 1200) {
                ValierMagic.LOG.info(
                    "Valier Magic: {} left (no player near for {} min) in dim {} at {} {} {}",
                    bossId(),
                    ConfluenceConfig.despawnMinutes,
                    worldObj.provider.dimensionId,
                    homeX,
                    homeY,
                    homeZ);
                setDead();
            }
        } else lonelyTicks = 0;
    }

    /** Self-tests: how long it has been alone (ticks), to test leaving without waiting ten minutes. */
    public void setLonelyTicksForTests(int ticks) {
        lonelyTicks = ticks;
    }

    /** The boss's own moves, every tick on the server while it lives. Keep it cheap: work on timers. */
    protected abstract void bossTick();

    @Override
    public void setDead() {
        super.setDead();
        ConfluenceBosses.gone(this);
    }

    // ------------------------------------------------------------------ damage

    @Override
    public boolean attackEntityFrom(DamageSource s, float amount) {
        if (worldObj.isRemote) return false;
        if (s == DamageSource.inWall || s == DamageSource.drown || s == DamageSource.fall || s == DamageSource.cactus)
            return false;
        if (s == DamageSource.outOfWorld) return super.attackEntityFrom(s, amount);
        if (fireproof() && (s == DamageSource.inFire || s == DamageSource.onFire || s == DamageSource.lava)) {
            extinguish();
            return false;
        }
        Entity src = s.getEntity();
        if (src instanceof EntityConfluenceBoss || isMinion(src)) return false;
        int art = ArtDamage.artOf(s);
        float f = artFactor(s, art) * (1f - def().armour);
        if (src instanceof EntityPlayerMP p && (!(p instanceof FakePlayer) || countFakePlayersForTests)) {
            long now = worldObj.getTotalWorldTime();
            hitters.put(p.getUniqueID(), now);
            lastRealHit = now;
            if (!(p instanceof FakePlayer)) Codex.event(p, "confluence.boss." + bossId() + ".met");
        }
        return super.attackEntityFrom(s, amount * f);
    }

    /** Minions a boss calls (the Forge-Father's golems) carry this tag; they never hurt their boss. */
    public static boolean isMinion(Entity e) {
        return e != null && e.getEntityData()
            .getBoolean("ValierBossMinion");
    }

    @Override
    public void onDeath(DamageSource s) {
        super.onDeath(s);
        if (worldObj.isRemote) return;
        ConfluenceBosses.gone(this);
        long now = worldObj.getTotalWorldTime();
        boolean real = lastRealHit >= 0 && now - lastRealHit <= HIT_MEMORY_TICKS;
        List<String> who = new ArrayList<>();
        for (Object o : worldObj.playerEntities) {
            EntityPlayer p = (EntityPlayer) o;
            Long t = hitters.get(p.getUniqueID());
            boolean hit = t != null && now - t <= HIT_MEMORY_TICKS;
            if (hit || p.getUniqueID()
                .equals(summoner)) {
                Codex.event(p, "confluence.boss." + bossId());
                if (hit) who.add(p.getCommandSenderName());
            }
        }
        if (real && dropsTrophy()) {
            ItemStack t = ConfluenceBosses.trophy(bossId());
            if (t != null) entityDropItem(t, 0.5f);
        }
        ValierMagic.LOG.info(
            "Valier Magic: {} slain in dim {} near {} {} {} by {}{}",
            bossId(),
            worldObj.provider.dimensionId,
            homeX,
            homeY,
            homeZ,
            who.isEmpty() ? "no player" : who,
            real && dropsTrophy() ? " (trophy dropped)" : "");
    }

    /** False for a twin while the other twin lives. */
    protected boolean dropsTrophy() {
        return true;
    }

    @Override
    protected void dropFewItems(boolean recentlyHit, int looting) {} // the trophy is dropped in onDeath

    @Override
    protected boolean canDespawn() {
        return false;
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    protected void fall(float distance) {}

    /** Flying bosses move as EntityFlying does: no gravity, gentle drag; {@link #flyToward} steers. */
    @Override
    public void moveEntityWithHeading(float strafe, float forward) {
        if (!flies()) {
            super.moveEntityWithHeading(strafe, forward);
            return;
        }
        moveFlying(strafe, forward, 0.02f);
        moveEntity(motionX, motionY, motionZ);
        motionX *= 0.91;
        motionY *= 0.91;
        motionZ *= 0.91;
    }

    @Override
    public boolean isOnLadder() {
        return false;
    }

    /** Steers a flying boss toward a point (cheap: one vector a tick), facing where it goes or its target. */
    protected void flyToward(double x, double y, double z, double accel, double max) {
        double dx = x - posX, dy = y - posY, dz = z - posZ, d = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (d > 0.3) {
            motionX += dx / d * accel;
            motionY += dy / d * accel;
            motionZ += dz / d * accel;
        }
        double v = Math.sqrt(motionX * motionX + motionY * motionY + motionZ * motionZ);
        if (v > max) {
            motionX *= max / v;
            motionY *= max / v;
            motionZ *= max / v;
        }
        EntityLivingBase t = getAttackTarget();
        double fx = t != null ? t.posX - posX : motionX, fz = t != null ? t.posZ - posZ : motionZ;
        if (fx * fx + fz * fz > 1e-4)
            rotationYaw = rotationYawHead = renderYawOffset = (float) (Math.atan2(fz, fx) * 180 / Math.PI) - 90f;
    }

    /** A flying boss's target: the nearest player in range, looked for twice a second. */
    protected void pickFlyingTarget(double range) {
        if (ticksExisted % 10 != 0) return;
        EntityLivingBase t = getAttackTarget();
        if (t != null && !t.isDead && getDistanceSqToEntity(t) < range * range) return;
        setAttackTarget(nearestPlayer(range));
    }

    // ------------------------------------------------------------------ attacks (entity damage only)

    /**
     * At most one melee blow a second: 1.7.10's melee AI swings every tick in reach, held back only by the target's
     * own hurt cooldown, which would mean two boss blows a second on a player.
     */
    @Override
    public boolean attackEntityAsMob(Entity target) {
        long now = worldObj.getTotalWorldTime();
        if (now - lastMelee < 20) return false;
        lastMelee = now;
        return super.attackEntityAsMob(target);
    }

    protected float damage() {
        return (float) getEntityAttribute(SharedMonsterAttributes.attackDamage).getAttributeValue();
    }

    /** Fires a bolt of an art at the target (at most 6 alive per boss). */
    protected void bolt(EntityLivingBase target, int art, float dmg, double speed, boolean homing) {
        if (target == null || bolts >= 6) return;
        double sx = posX, sy = posY + height * 0.7, sz = posZ;
        double dx = target.posX - sx, dy = target.posY + target.height * 0.5 - sy, dz = target.posZ - sz;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 0.01) return;
        EntityBossBolt b = new EntityBossBolt(
            worldObj,
            this,
            art,
            dmg,
            sx,
            sy,
            sz,
            dx / len * speed,
            dy / len * speed,
            dz / len * speed,
            homing ? target : null);
        if (worldObj.spawnEntityInWorld(b)) bolts++;
    }

    /**
     * Hits every player within {@code r} blocks (and the creature it is fighting) with this art and throws them back;
     * ember also sets them alight.
     */
    protected int slam(double r, float dmg, int art, double knock) {
        int n = 0;
        List<EntityLivingBase> hit = new ArrayList<>(ConfluenceBosses.playersNear(worldObj, posX, posY, posZ, r));
        EntityLivingBase t = getAttackTarget(); // a pet or golem it is fighting is in the blast too
        if (t != null && !(t instanceof EntityPlayer) && !t.isDead && getDistanceSqToEntity(t) <= r * r) hit.add(t);
        for (EntityLivingBase p : hit) {
            if (p instanceof EntityPlayer pl && pl.capabilities.isCreativeMode) continue;
            DamageSource s = art == ArtDamage.STAR ? ArtDamage.star(this, this)
                : art == ArtDamage.EMBER ? ArtDamage.ember(this, this) : DamageSource.causeMobDamage(this);
            if (p.attackEntityFrom(s, dmg)) {
                n++;
                double dx = p.posX - posX, dz = p.posZ - posZ, d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
                p.addVelocity(dx / d * knock, 0.35, dz / d * knock);
                p.velocityChanged = true;
                if (art == ArtDamage.EMBER) p.setFire(3);
            }
        }
        particles(
            art == ArtDamage.STAR ? "fireworksSpark" : art == ArtDamage.EMBER ? "flame" : "largesmoke",
            40,
            r * 0.5);
        return n;
    }

    /** Particles around the boss, sent to the players watching (none on a dedicated server's own thread). */
    protected void particles(String name, int count, double spread) {
        if (worldObj instanceof WorldServer ws)
            ws.func_147487_a(name, posX, posY + height * 0.5, posZ, count, spread, height * 0.4, spread, 0.02);
    }

    /** The nearest player it may attack (not creative, not spectating), within {@code r}. */
    protected EntityPlayer nearestPlayer(double r) {
        EntityPlayer best = null;
        double bd = r * r;
        for (EntityPlayer p : ConfluenceBosses.playersNear(worldObj, posX, posY, posZ, r)) {
            if (p.capabilities.isCreativeMode || p.isDead) continue;
            double d = getDistanceSqToEntity(p);
            if (d < bd) {
                bd = d;
                best = p;
            }
        }
        return best;
    }

    /** WAILA lines (Embers' provider shows them). */
    public List<String> wailaLines() {
        List<String> out = new ArrayList<>();
        out.add(String.format("%s (%s)", def().ageName, bossId()));
        out.add(String.format("%.0f / %.0f", getHealth(), getMaxHealth()));
        int w = ward();
        if (w != 0) out.add("warded against " + ArtDamage.name(w));
        return out;
    }

    // ------------------------------------------------------------------ saving

    @Override
    public void writeEntityToNBT(NBTTagCompound t) {
        super.writeEntityToNBT(t);
        NBTTagCompound b = new NBTTagCompound();
        b.setInteger("hx", homeX);
        b.setInteger("hy", homeY);
        b.setInteger("hz", homeZ);
        b.setBoolean("home", homeSet);
        b.setString("team", team);
        b.setString("summonerName", summonerName);
        if (summoner != null) b.setString("summoner", summoner.toString());
        if (pair != null) b.setString("pair", pair);
        b.setByte("ward", (byte) ward());
        b.setLong("wardLeft", Math.max(0, wardUntil - worldObj.getTotalWorldTime()));
        b.setInteger("lonely", lonelyTicks);
        b.setByte("phase", (byte) phase());
        NBTTagList hl = new NBTTagList();
        long now = worldObj.getTotalWorldTime();
        for (Map.Entry<UUID, Long> e : hitters.entrySet()) {
            if (now - e.getValue() > HIT_MEMORY_TICKS) continue;
            NBTTagCompound h = new NBTTagCompound();
            h.setString(
                "id",
                e.getKey()
                    .toString());
            h.setLong("ago", now - e.getValue());
            hl.appendTag(h);
        }
        b.setTag("hitters", hl);
        b.setLong("lastRealAgo", lastRealHit < 0 ? -1 : now - lastRealHit);
        writeBoss(b);
        t.setTag("ValierBoss", b);
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound t) {
        super.readEntityFromNBT(t);
        NBTTagCompound b = t.getCompoundTag("ValierBoss");
        homeX = b.getInteger("hx");
        homeY = b.getInteger("hy");
        homeZ = b.getInteger("hz");
        homeSet = b.getBoolean("home");
        team = b.getString("team");
        summonerName = b.getString("summonerName");
        try {
            summoner = b.hasKey("summoner") ? UUID.fromString(b.getString("summoner")) : null;
        } catch (IllegalArgumentException e) {
            summoner = null;
        }
        pair = b.hasKey("pair") ? b.getString("pair") : null;
        setWard(b.getByte("ward"));
        long now = worldObj == null ? 0 : worldObj.getTotalWorldTime();
        wardUntil = now + b.getLong("wardLeft");
        lonelyTicks = b.getInteger("lonely");
        setPhase(b.getByte("phase"));
        hitters.clear();
        NBTTagList hl = b.getTagList("hitters", 10);
        for (int i = 0; i < hl.tagCount(); i++) {
            NBTTagCompound h = hl.getCompoundTagAt(i);
            try {
                hitters.put(UUID.fromString(h.getString("id")), now - h.getLong("ago"));
            } catch (IllegalArgumentException ignored) {}
        }
        long ago = b.getLong("lastRealAgo");
        lastRealHit = ago < 0 ? -1 : now - ago;
        if (homeSet) setHomeArea(homeX, homeY, homeZ, ConfluenceConfig.leashRadius);
        readBoss(b);
    }

    protected void writeBoss(NBTTagCompound b) {}

    protected void readBoss(NBTTagCompound b) {}
}
