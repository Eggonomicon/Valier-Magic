package com.valier.magic.embers.iv;

import java.util.List;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import com.valier.magic.embers.block.BlockModelBase;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.net.EmbersNet;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

/**
 * Beam Cannon (IV): an ember turret. Its barrel points away from the face it was set on; it shoots the nearest monster
 * in front of it (the half-space its barrel faces) that it can see, within {@code beamCannonRange} blocks (at most 32),
 * for {@code beamCannonDamage} (at most 64) and {@code beamCannonEmber} ember a shot, once every
 * {@code beamCannonCooldown} ticks.
 * <ul>
 * <li>Only monsters ({@code IMob}): never a player (fake players too), a tamed or named creature, a villager, a golem
 * or a boss; and never a block: the beam is a line of sight, nothing else.</li>
 * <li>Its kills count as no player's (no player-only drops or Xp).</li>
 * <li>A redstone signal turns it off. Without the ember for a shot it sleeps; with ember and nothing to shoot it looks
 * again every {@code beamCannonScan} ticks.</li>
 * </ul>
 */
public class TileBeamCannon extends TileBase implements IEmberStorage, IEmberPacketTarget {

    public static final DamageSource BEAM = new DamageSource("valiermagic.beam_cannon");
    private long lastShot = -100000;
    private boolean powered, poweredKnown;
    /** Self-tests: shots fired, scans run. */
    public int shots, scans;
    /** The last creature shot (self-tests). */
    public EntityLiving lastTarget;

    public TileBeamCannon() {
        ember = new EmberStorage(IvConfig.cannonCapacity);
    }

    /** The barrel's direction: away from the face it was set on ({@link BlockIv#side}). */
    public int[] facing() {
        return BlockModelBase.DIRS[BlockIv.side(getBlockMetadata())];
    }

    /** May the cannon shoot this creature at all? Monsters only; never players, pets, named creatures or bosses. */
    public static boolean shootable(EntityLivingBase e) {
        if (!(e instanceof EntityLiving l) || e instanceof EntityPlayer) return false;
        if (l.isDead || l.getHealth() <= 0 || !(l instanceof IMob)) return false;
        if (l instanceof IBossDisplayData || l.hasCustomNameTag()) return false;
        return !(l instanceof net.minecraft.entity.IEntityOwnable o && o.getOwner() != null);
    }

    @Override
    protected void onEmberChanged() {
        wake();
    }

    @Override
    public void neighborChanged() {
        poweredKnown = false;
        wake();
    }

    @Override
    protected int serverWork(long now) {
        if (!poweredKnown) {
            powered = worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord);
            poweredKnown = true;
        }
        if (powered || ember.getEmber() + 1e-9 < IvConfig.cannonEmber) return MagicScheduler.SLEEP;
        long wait = lastShot + IvConfig.cannonCooldown - now;
        if (wait > 0) return (int) wait;
        EntityLiving t = findTarget();
        if (t == null) return IvConfig.cannonScan;
        shoot(t, now);
        return IvConfig.cannonCooldown;
    }

    /** The muzzle: half a block out of the barrel's face. */
    Vec3 muzzle() {
        int[] d = facing();
        return Vec3.createVectorHelper(xCoord + 0.5 + 0.6 * d[0], yCoord + 0.5 + 0.6 * d[1], zCoord + 0.5 + 0.6 * d[2]);
    }

    /** The nearest shootable monster in front of the barrel, in range and in sight; null if none. */
    public EntityLiving findTarget() {
        scans++;
        double r = Math.min(IvConfig.CANNON_MAX_RANGE, IvConfig.cannonRange);
        int[] d = facing();
        Vec3 m = muzzle();
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
            xCoord + 0.5 - r + (d[0] > 0 ? r : 0),
            yCoord + 0.5 - r + (d[1] > 0 ? r : 0),
            zCoord + 0.5 - r + (d[2] > 0 ? r : 0),
            xCoord + 0.5 + r - (d[0] < 0 ? r : 0),
            yCoord + 0.5 + r - (d[1] < 0 ? r : 0),
            zCoord + 0.5 + r - (d[2] < 0 ? r : 0));
        @SuppressWarnings("unchecked")
        List<EntityLivingBase> near = worldObj.getEntitiesWithinAABB(EntityLivingBase.class, box);
        EntityLiving best = null;
        double bestD = Double.MAX_VALUE;
        for (EntityLivingBase e : near) {
            if (!shootable(e)) continue;
            double ex = e.posX - m.xCoord, ey = e.posY + e.height * 0.5 - m.yCoord, ez = e.posZ - m.zCoord;
            double dist = ex * ex + ey * ey + ez * ez;
            if (dist > r * r || dist >= bestD) continue;
            if (ex * d[0] + ey * d[1] + ez * d[2] <= 0) continue; // behind the barrel
            if (!inSight(m, e)) continue;
            best = (EntityLiving) e;
            bestD = dist;
        }
        return best;
    }

    private boolean inSight(Vec3 m, EntityLivingBase e) {
        Vec3 to = Vec3.createVectorHelper(e.posX, e.posY + e.height * 0.5, e.posZ);
        MovingObjectPosition hit = worldObj
            .func_147447_a(Vec3.createVectorHelper(m.xCoord, m.yCoord, m.zCoord), to, false, true, false);
        return hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK;
    }

    private void shoot(EntityLiving t, long now) {
        double dmg = Math.min(IvConfig.CANNON_MAX_DAMAGE, IvConfig.cannonDamage);
        ember.removeEmber(IvConfig.cannonEmber, false);
        countOut(IvConfig.cannonEmber);
        t.hurtResistantTime = 0;
        t.attackEntityFrom(BEAM, (float) dmg);
        lastShot = now;
        artWork(30);
        lastTarget = t;
        shots++;
        Vec3 a = muzzle();
        Vec3 b = Vec3.createVectorHelper(t.posX, t.posY + t.height * 0.5, t.posZ);
        int n = (int) Math.max(1, Math.min(12, a.distanceTo(b) / 1.5));
        for (int i = 1; i <= n; i++) {
            double f = i / (double) n;
            EmbersNet.fx(
                worldObj,
                1,
                a.xCoord + (b.xCoord - a.xCoord) * f,
                a.yCoord + (b.yCoord - a.yCoord) * f,
                a.zCoord + (b.zCoord - a.zCoord) * f);
        }
        worldObj.playSoundEffect(xCoord + 0.5, yCoord + 0.5, zCoord + 0.5, "mob.blaze.hit", 0.8f, 1.4f);
        syncSoon();
    }

    // ---- ember in
    @Override
    public double receivePacket(double amount) {
        return addEmber(amount, false);
    }

    @Override
    public boolean wantsPacket() {
        return ember.getEmber() < ember.getEmberCapacity();
    }

    @Override
    public boolean givesEmberTo(int side) {
        return false;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        tag.setInteger("Shots", shots);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        shots = tag.getInteger("Shots");
    }

    // ---- WAILA
    @Override
    public void wailaData(NBTTagCompound t) {
        super.wailaData(t);
        t.setDouble("R", Math.min(IvConfig.CANNON_MAX_RANGE, IvConfig.cannonRange));
        t.setDouble("D", Math.min(IvConfig.CANNON_MAX_DAMAGE, IvConfig.cannonDamage));
        t.setDouble("C", IvConfig.cannonEmber);
        t.setBoolean("Off", worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord));
        t.setInteger("Shots", shots);
    }

    @Override
    public void wailaLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        if (t.getBoolean("Off")) tip.add(EmbersWaila.tr("iv.cannon.off"));
        else if (t.getDouble("E") + 1e-9 < t.getDouble("C")) tip.add(EmbersWaila.tr("iv.cannon.noember"));
        else tip.add(EmbersWaila.tr("iv.cannon.ready"));
        tip.add(
            EmbersWaila.tr(
                "iv.cannon.stats",
                Math.round(t.getDouble("R")),
                fmt(t.getDouble("D")),
                Math.round(t.getDouble("C"))));
        if (sneaking) tip.add(EmbersWaila.tr("iv.cannon.shots", t.getInteger("Shots")));
        super.wailaLines(t, tip, sneaking);
    }
}
