package com.valier.magic.confluence.realm;

import net.minecraft.entity.ai.EntityAIAttackOnCollide;
import net.minecraft.entity.ai.EntityAIHurtByTarget;
import net.minecraft.entity.ai.EntityAILookIdle;
import net.minecraft.entity.ai.EntityAIMoveTowardsRestriction;
import net.minecraft.entity.ai.EntityAINearestAttackableTarget;
import net.minecraft.entity.ai.EntityAISwimming;
import net.minecraft.entity.ai.EntityAIWatchClosest;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

import com.valier.magic.confluence.engine.Engine;
import com.valier.magic.sorcery.confluence.boss.ArtDamage;
import com.valier.magic.sorcery.confluence.boss.EntityConfluenceBoss;

/**
 * The realm's Embers bosses (1.5), on Sorcery's boss framework (both arts' ward, arena leash, entity damage only, no
 * block changes, gone when nobody is near). Each drops its own reward, not a trophy: the wardens their Warden Keys, the
 * Gyre its Heart.
 */
public final class RealmWardens {

    private RealmWardens() {}

    abstract static class RealmBoss extends EntityConfluenceBoss {

        RealmBoss(World w) {
            super(w);
        }
    }

    /**
     * preInit: the three bosses in Sorcery's framework (their drops given there), and their entities (ids 50 to 52).
     */
    static void register() {
        com.valier.magic.sorcery.confluence.boss.ConfluenceBosses.register(
            "cinder_warden_realm",
            11,
            "UIV",
            5000,
            34,
            0.55f,
            -1,
            com.valier.magic.sorcery.confluence.boss.BossDef.Sky.ANY,
            "",
            w -> new EntityConfluenceBoss[] { new CinderWarden(w) },
            () -> new ItemStack(RealmAltars.key, 1, RealmAltars.CINDER));
        com.valier.magic.sorcery.confluence.boss.ConfluenceBosses.register(
            "forge_warden_realm",
            11,
            "UIV",
            5200,
            36,
            0.55f,
            -1,
            com.valier.magic.sorcery.confluence.boss.BossDef.Sky.ANY,
            "",
            w -> new EntityConfluenceBoss[] { new ForgeWarden(w) },
            () -> new ItemStack(RealmAltars.key, 1, RealmAltars.FORGE));
        com.valier.magic.sorcery.confluence.boss.ConfluenceBosses.register(
            "the_gyre",
            12,
            "UMV",
            6500,
            38,
            0.58f,
            -1,
            com.valier.magic.sorcery.confluence.boss.BossDef.Sky.ANY,
            "",
            w -> new EntityConfluenceBoss[] { new Gyre(w) },
            () -> new ItemStack(Engine.gyreHeart));
        Object mod = com.valier.magic.ValierMagic.instance;
        cpw.mods.fml.common.registry.EntityRegistry
            .registerModEntity(CinderWarden.class, "boss_realm_cinder_warden", 50, mod, 96, 2, true);
        cpw.mods.fml.common.registry.EntityRegistry
            .registerModEntity(ForgeWarden.class, "boss_realm_forge_warden", 51, mod, 96, 2, true);
        cpw.mods.fml.common.registry.EntityRegistry
            .registerModEntity(Gyre.class, "boss_the_gyre", 52, mod, 128, 2, true);
    }

    /** Players within r of a place (creative ones count; the attacks skip them where it matters). */
    @SuppressWarnings("unchecked")
    static java.util.List<EntityPlayer> near(World w, double x, double y, double z, double r) {
        java.util.List<EntityPlayer> out = new java.util.ArrayList<>();
        for (EntityPlayer p : (java.util.List<EntityPlayer>) w.getEntitiesWithinAABB(
            EntityPlayer.class,
            net.minecraft.util.AxisAlignedBB.getBoundingBox(x - r, y - r, z - r, x + r, y + r, z + r)))
            if (!p.isDead && p.getDistanceSq(x, y, z) <= r * r) out.add(p);
        return out;
    }

    static void walker(EntityConfluenceBoss b) {
        b.tasks.addTask(0, new EntityAISwimming(b));
        b.tasks.addTask(2, new EntityAIAttackOnCollide(b, 1.0, true));
        b.tasks.addTask(5, new EntityAIMoveTowardsRestriction(b, 1.0));
        b.tasks.addTask(8, new EntityAIWatchClosest(b, EntityPlayer.class, 16f));
        b.tasks.addTask(8, new EntityAILookIdle(b));
        b.targetTasks.addTask(1, new EntityAIHurtByTarget(b, false));
        b.targetTasks.addTask(2, new EntityAINearestAttackableTarget(b, EntityPlayer.class, 10, true));
    }

    /**
     * UIV, the Cinder isle: the Warden of Cinders, a giant of banked ember. Homing ember bolts every 3 s, a ground slam
     * every 6 s (within 6 blocks), burning ground; below half health, a rain of three bolts every 2 s. Fireproof.
     */
    public static class CinderWarden extends RealmBoss {

        public CinderWarden(World w) {
            super(w);
            setSize(1.4f, 3.6f);
            walker(this);
        }

        @Override
        public String bossId() {
            return "cinder_warden_realm";
        }

        @Override
        protected boolean fireproof() {
            return true;
        }

        @Override
        protected void bossTick() {
            int t = ticksExisted;
            boolean low = getHealth() < getMaxHealth() / 2;
            if (low && phase() == 0) setPhase(1);
            if (t % 60 == 30 && getAttackTarget() != null)
                bolt(getAttackTarget(), ArtDamage.EMBER, damage() * 0.6f, 0.7, true);
            if (t % 120 == 0 && getAttackTarget() != null && getDistanceSqToEntity(getAttackTarget()) < 64)
                slam(6, damage() * 0.8f, ArtDamage.EMBER, 1.2);
            if (low && t % 40 == 10) for (EntityPlayer p : near(worldObj, posX, posY, posZ, 20))
                bolt(p, ArtDamage.EMBER, damage() * 0.4f, 0.8, false);
            if (t % 40 == 20) {
                for (EntityPlayer p : near(worldObj, posX, posY, posZ, 7))
                    if (p.onGround && !p.capabilities.isCreativeMode) p.setFire(3);
                particles("lava", 10, 4);
            }
        }
    }

    /**
     * UIV, the Forge isle: the Warden of the Forge, a smith in plate. Heavy blows; every 5 s an anvil falls where its
     * target stood a breath earlier (marked by sparks; 1.5x its blow within 2 blocks); below half health it tempers
     * itself every 20 s, for 6 s taking half from both arts.
     */
    public static class ForgeWarden extends RealmBoss {

        double markX, markY, markZ;
        int markAt = -1, temperUntil = -1;

        public ForgeWarden(World w) {
            super(w);
            setSize(0.9f, 3.2f);
            walker(this);
        }

        @Override
        public String bossId() {
            return "forge_warden_realm";
        }

        @Override
        protected float artFactor(DamageSource s, int art) {
            if (ticksExisted < temperUntil && art != ArtDamage.PLAIN) return 0.5f;
            return super.artFactor(s, art);
        }

        @Override
        protected void bossTick() {
            int t = ticksExisted;
            boolean low = getHealth() < getMaxHealth() / 2;
            if (low && phase() == 0) setPhase(1);
            if (t % 100 == 0 && getAttackTarget() != null) {
                markX = getAttackTarget().posX;
                markY = getAttackTarget().posY;
                markZ = getAttackTarget().posZ;
                markAt = t + 30;
                worldObj.spawnParticle("fireworksSpark", markX, markY + 0.2, markZ, 0, 0.1, 0);
            }
            if (t == markAt) {
                for (EntityPlayer p : near(worldObj, markX, markY, markZ, 2))
                    p.attackEntityFrom(DamageSource.causeMobDamage(this), damage() * 1.5f);
                particles("largeexplode", 1, 0.5);
                markAt = -1;
            }
            if (low && t % 400 == 200) {
                temperUntil = t + 120;
                particles("flame", 20, 1.5);
            }
        }

        @Override
        protected void writeBoss(NBTTagCompound b) {
            b.setInteger("Temper", temperUntil - ticksExisted);
        }
    }

    /**
     * UMV, the Heart isle: the Gyre, the storm at the realm's heart. It flies round its arena; every 2 s a bolt of
     * light strikes the nearest player (no fire, no blocks touched); every half second it pulls players within 16
     * blocks toward it (harder below half health); below a quarter, bolts of both arts in turn every second.
     */
    public static class Gyre extends RealmBoss {

        public Gyre(World w) {
            super(w);
            setSize(2.4f, 2.4f);
        }

        @Override
        public String bossId() {
            return "the_gyre";
        }

        @Override
        public boolean flies() {
            return true;
        }

        @Override
        protected boolean fireproof() {
            return true;
        }

        /** Its attack target while alive and within 24 blocks (in play only ever a player), else the nearest player. */
        net.minecraft.entity.EntityLivingBase strikeTarget() {
            net.minecraft.entity.EntityLivingBase a = getAttackTarget();
            return a != null && a.isEntityAlive() && getDistanceSqToEntity(a) < 576 ? a : nearestPlayer(24);
        }

        @Override
        protected void bossTick() {
            int t = ticksExisted;
            float hp = getHealth() / getMaxHealth();
            if (hp < 0.5f && phase() == 0) setPhase(1);
            if (hp < 0.25f && phase() == 1) setPhase(2);
            if (t % 40 == 0) pickFlyingTarget(10);
            if (t % 40 == 20) {
                net.minecraft.entity.EntityLivingBase p = strikeTarget();
                if (p != null) {
                    p.attackEntityFrom(DamageSource.causeMobDamage(this), damage() * 0.7f);
                    worldObj.spawnParticle("fireworksSpark", p.posX, p.posY + 1, p.posZ, 0, 0.3, 0);
                }
            }
            if (t % 10 == 0) {
                double pull = phase() >= 1 ? 0.18 : 0.1;
                for (EntityPlayer p : near(worldObj, posX, posY, posZ, 16)) {
                    if (p.capabilities.isCreativeMode) continue;
                    double dx = posX - p.posX, dy = posY - p.posY, dz = posZ - p.posZ,
                        d = Math.max(1, Math.sqrt(dx * dx + dy * dy + dz * dz));
                    p.motionX += dx / d * pull;
                    p.motionY += dy / d * pull * 0.5;
                    p.motionZ += dz / d * pull;
                    p.velocityChanged = true;
                }
            }
            if (phase() >= 2 && t % 20 == 5) {
                net.minecraft.entity.EntityLivingBase p = strikeTarget();
                if (p != null)
                    bolt(p, (t / 20) % 2 == 0 ? ArtDamage.EMBER : ArtDamage.STAR, damage() * 0.5f, 0.9, true);
            }
        }
    }
}
