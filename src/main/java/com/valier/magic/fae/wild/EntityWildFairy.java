package com.valier.magic.fae.wild;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.valier.magic.fae.genetics.FaeGenome;
import com.valier.magic.fae.genetics.FaeSpecies;
import com.valier.magic.fae.item.ItemFae;
import com.valier.magic.fae.item.ItemFairyNet;
import com.valier.magic.fae.look.FairyLook;
import com.valier.magic.perf.Cost;

import cpw.mods.fml.common.registry.IEntityAdditionalSpawnData;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import io.netty.buffer.ByteBuf;

/**
 * A wild fairy: a real creature that hovers, drifts and follows players, caught with a Fairy Net into the same item a
 * Bower
 * breeds (its genes kept). Built to cost next to nothing:
 * <ul>
 * <li>a plain {@link Entity}, not a mob: no AI tasks, no pathfinding, no attributes, no collision (it slips through
 * leaves and grass), no gravity, fire or water handling;</li>
 * <li>it steers toward one point at a time, picked every few seconds (one height lookup, one block check), or a point
 * by the player it follows;</li>
 * <li>once a second it asks whether to stay: a player within {@code fae.wildDespawn}, its hours, its time left; if
 * not, it vanishes. With no player near nothing of it is left to tick;</li>
 * <li>it is never saved: a chunk that unloads takes it with it.</li>
 * </ul>
 * The client draws it ({@code fae.client.RenderWildFairy}) from three numbers sent once at spawn: species, caste and a
 * seed for its wingbeat; its moves are interpolated as a mob's are.
 */
public class EntityWildFairy extends Entity implements IEntityAdditionalSpawnData {

    /** The genes it carries (server); a caught fae keeps them. */
    FaeGenome genome;
    /** Both sides: the species that shows, the caste it is caught as ({@link ItemFae#HEIR} or SPRITE), a seed. */
    public int species, caste = ItemFae.SPRITE, seed;
    /** Posed (the dev client's pictures): it stays where it was put and never leaves. */
    public boolean still;
    /** Client, the dev client's comparison pictures only: draw this one with this model (-1: the player's choice). */
    public int modelOverride = -1;
    /** Server: ticks it may still stay, where it wanders round, where it is heading. */
    int lifeLeft = 6000;
    double homeX, homeY, homeZ, tx, ty, tz;
    int retarget, check;
    /** The player it follows, and for how many ticks still. */
    EntityPlayer follow;
    int followTicks;
    /** Client: interpolation toward the server's position, as a mob's. */
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYaw;

    public EntityWildFairy(World w) {
        super(w);
        setSize(0.6f, 0.9f);
        noClip = true;
        isImmuneToFire = true;
        renderDistanceWeight = 1.5;
    }

    public EntityWildFairy(World w, FaeGenome g, int caste, double x, double y, double z) {
        this(w);
        this.genome = g;
        this.species = g.species().index;
        this.caste = caste;
        this.seed = rand.nextInt(1 << 15);
        setLocationAndAngles(x, y, z, rand.nextFloat() * 360f, 0f);
        homeX = tx = x;
        homeY = ty = y;
        homeZ = tz = z;
    }

    public FaeGenome genome() {
        return genome;
    }

    java.util.Random random() {
        return rand;
    }

    public FaeSpecies speciesRow() {
        return FaeSpecies.byIndex(species);
    }

    public boolean dark() {
        return FairyLook.of(species)
            .dark();
    }

    /** The fae item this one becomes when caught: its caste, its genes, unread. */
    public ItemStack asItem() {
        FaeGenome g = genome != null ? genome
            : FaeSpecies.byIndex(species)
                .template();
        return ItemFae.make(caste, g.copy(), false);
    }

    @Override
    protected void entityInit() {}

    // ---- the tick: a few sums, one decision a second
    @Override
    public void onUpdate() {
        // no super.onUpdate(): Entity's own update handles fire, water, portals and falling, none of which a fae needs
        prevPosX = posX;
        prevPosY = posY;
        prevPosZ = posZ;
        prevRotationYaw = rotationYaw;
        prevRotationPitch = rotationPitch;
        ticksExisted++;
        if (worldObj.isRemote) {
            clientTick();
            return;
        }
        long t0 = Cost.start();
        if (WildFairies.recording) WildFairies.recorded(this::serverTick);
        else serverTick();
        Cost.add(WildFairies.COST, t0);
    }

    void serverTick() {
        if (still) {
            motionX = motionY = motionZ = 0;
            return;
        }
        if (--check <= 0) {
            check = 20;
            lifeLeft -= 20;
            if (!WildFairies.stays(this)) {
                vanish(false);
                return;
            }
            WildFairies.thinkAboutPlayers(this);
        }
        if (follow != null) {
            if (--followTicks <= 0 || follow.isDead || follow.worldObj != worldObj) stopFollowing();
            else if ((ticksExisted & 3) == 0) aimAtFollowed();
        }
        double dx = tx - posX, dy = ty - posY, dz = tz - posZ;
        double d2 = dx * dx + dy * dy + dz * dz;
        if (follow == null && (--retarget <= 0 || d2 < 0.09)) {
            pickTarget();
            dx = tx - posX;
            dy = ty - posY;
            dz = tz - posZ;
            d2 = dx * dx + dy * dy + dz * dz;
        }
        double speed = follow != null ? 0.16 : 0.055, vx = 0, vy = 0, vz = 0;
        if (d2 > 0.02) {
            double d = Math.sqrt(d2);
            vx = dx / d * speed;
            vy = dy / d * speed * 0.7;
            vz = dz / d * speed;
        }
        motionX += (vx - motionX) * 0.08;
        motionY += (vy - motionY) * 0.08;
        motionZ += (vz - motionZ) * 0.08;
        setPosition(posX + motionX, posY + motionY, posZ + motionZ);
        // facing: every other tick at twice the step (an atan2 is the dearest sum here; the client smooths the turn)
        if ((ticksExisted & 1) != 0) return;
        float want;
        if (follow != null && d2 < 9) want = yawTo(follow.posX - posX, follow.posZ - posZ);
        else if (motionX * motionX + motionZ * motionZ > 4e-4) want = yawTo(motionX, motionZ);
        else return;
        rotationYaw += MathHelper.clamp_float(MathHelper.wrapAngleTo180_float(want - rotationYaw), -18f, 18f);
    }

    static float yawTo(double dx, double dz) {
        return (float) (Math.atan2(-dx, dz) * 180.0 / Math.PI);
    }

    /** A new point to drift to: near home, over the ground (leaves don't count), in open air. Never loads a chunk. */
    void pickTarget() {
        retarget = 40 + rand.nextInt(70);
        for (int i = 0; i < 3; i++) {
            double x = homeX + (rand.nextDouble() * 2 - 1) * 6, z = homeZ + (rand.nextDouble() * 2 - 1) * 6;
            int ix = MathHelper.floor_double(x), iz = MathHelper.floor_double(z);
            if (!worldObj.blockExists(ix, 64, iz)) continue;
            int ground = worldObj.getTopSolidOrLiquidBlock(ix, iz);
            if (ground <= 0) continue;
            double y = ground + 0.5 + rand.nextDouble() * 1.8;
            Block b = worldObj.getBlock(ix, MathHelper.floor_double(y), iz);
            if (b.isOpaqueCube()) continue;
            tx = x;
            ty = y;
            tz = z;
            return;
        }
        tx = posX;
        ty = posY;
        tz = posZ;
    }

    void startFollowing(EntityPlayer p, int ticks) {
        follow = p;
        followTicks = ticks;
        aimAtFollowed();
    }

    void stopFollowing() {
        follow = null;
        homeX = posX;
        homeY = posY;
        homeZ = posZ;
        retarget = 0;
    }

    /** Round the followed player's head: light fae close (1.6 blocks), dark fae watching from further off (4.5). */
    void aimAtFollowed() {
        double a = (ticksExisted + seed) * 0.035, r = dark() ? 4.5 : 1.6;
        tx = follow.posX + Math.cos(a) * r;
        tz = follow.posZ + Math.sin(a) * r;
        ty = follow.boundingBox.minY + 1.4 + Math.sin(a * 1.7) * 0.3;
    }

    /** Gone: caught, startled, out of range, out of its hours or its time. */
    void vanish(boolean caught) {
        if (isDead) return;
        if (!worldObj.isRemote) {
            worldObj.setEntityState(this, caught ? (byte) 61 : (byte) 60);
            WildFairies.vanished++;
        }
        setDead();
    }

    // ---- players: the net catches, a blow startles
    @Override
    public boolean interactFirst(EntityPlayer p) {
        ItemStack held = p.getCurrentEquippedItem();
        if (held == null || !(held.getItem() instanceof ItemFairyNet)) return false;
        if (worldObj.isRemote) return true;
        return WildFairies.catchWith(this, p, held);
    }

    @Override
    public boolean attackEntityFrom(DamageSource src, float amount) {
        if (isEntityInvulnerable() || isDead) return false;
        if (!worldObj.isRemote) vanish(false); // a fae struck at flits away: never killed, never loot
        return true;
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isDead;
    }

    @Override
    public boolean canBePushed() {
        return false;
    }

    @Override
    public boolean canAttackWithItem() {
        return true;
    }

    @Override
    public boolean doesEntityNotTriggerPressurePlate() {
        return true;
    }

    // ---- never saved; spawn data once
    @Override
    public boolean writeToNBTOptional(NBTTagCompound t) {
        return false;
    }

    @Override
    protected void readEntityFromNBT(NBTTagCompound t) {
        genome = FaeGenome.read(t);
        if (genome == null) genome = FaeSpecies.byIndex(t.getInteger("Species"))
            .template();
        species = genome.species().index;
        caste = t.getInteger("Caste") == ItemFae.HEIR ? ItemFae.HEIR : ItemFae.SPRITE;
        seed = t.getInteger("Seed");
        lifeLeft = t.hasKey("Life") ? t.getInteger("Life") : lifeLeft;
        homeX = tx = posX;
        homeY = ty = posY;
        homeZ = tz = posZ;
    }

    @Override
    protected void writeEntityToNBT(NBTTagCompound t) {
        if (genome != null) genome.write(t);
        t.setInteger("Species", species);
        t.setInteger("Caste", caste);
        t.setInteger("Seed", seed);
        t.setInteger("Life", lifeLeft);
    }

    @Override
    public void writeSpawnData(ByteBuf b) {
        b.writeShort(species);
        b.writeByte(caste);
        b.writeShort(seed);
        b.writeBoolean(still);
    }

    @Override
    public void readSpawnData(ByteBuf b) {
        species = b.readShort();
        caste = b.readByte();
        seed = b.readShort();
        still = b.readBoolean();
    }

    // ---- the client: interpolation, a few motes
    @Override
    @SideOnly(Side.CLIENT)
    public void setPositionAndRotation2(double x, double y, double z, float yaw, float pitch, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yaw;
        lerpSteps = Math.max(1, steps);
    }

    @SideOnly(Side.CLIENT)
    void clientTick() {
        if (lerpSteps > 0) {
            double x = posX + (lerpX - posX) / lerpSteps, y = posY + (lerpY - posY) / lerpSteps,
                z = posZ + (lerpZ - posZ) / lerpSteps;
            rotationYaw += (float) (MathHelper.wrapAngleTo180_double(lerpYaw - rotationYaw) / lerpSteps);
            lerpSteps--;
            setPosition(x, y, z);
        }
        if (!still && rand.nextInt(14) == 0) mote(1);
    }

    @SideOnly(Side.CLIENT)
    void mote(int n) {
        int c = FaeSpecies.byIndex(species).glowColor;
        float r = Math.max(0.01f, ((c >> 16) & 255) / 255f), g = ((c >> 8) & 255) / 255f, b = (c & 255) / 255f;
        for (int i = 0; i < n; i++) worldObj.spawnParticle(
            "reddust",
            posX + (rand.nextDouble() - 0.5) * 0.9,
            posY + 0.2 + rand.nextDouble() * 0.8,
            posZ + (rand.nextDouble() - 0.5) * 0.9,
            r,
            g,
            b);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void handleHealthUpdate(byte b) {
        if (b == 60 || b == 61) {
            mote(b == 61 ? 14 : 8);
            for (int i = 0; i < 4; i++) worldObj.spawnParticle(
                "instantSpell",
                posX + (rand.nextDouble() - 0.5) * 0.6,
                posY + 0.4 + rand.nextDouble() * 0.5,
                posZ + (rand.nextDouble() - 0.5) * 0.6,
                0,
                0,
                0);
        } else super.handleHealthUpdate(b);
    }

    /** Fae shine a little: never drawn darker than block light 10 (dark fae 8), so a dusk glade still shows them. */
    @Override
    @SideOnly(Side.CLIENT)
    public int getBrightnessForRender(float partial) {
        int i = super.getBrightnessForRender(partial), block = i & 0xFFFF, sky = (i >> 16) & 0xFFFF;
        int floor = (dark() ? 8 : 10) << 4;
        return sky << 16 | Math.max(block, floor);
    }
}
