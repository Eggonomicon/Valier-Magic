package com.valier.magic.embers.uv;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.socket.SocketEffect;

/**
 * UV socket effects: the neutronium runes (Eclipse, Nadir), the four cosmic sets (two Embers socketables and two of
 * Sorcery's constellation gems in one host) and the Eventide forged-tool trait, nightfall. Every bonus is capped, and
 * every one that makes a player faster costs ember from the jars and cartridges they carry.
 */
public final class UvEffects {

    private UvEffects() {}

    static String tr(String key, Object... args) {
        return "  " + StatCollector.translateToLocalFormatted("valiermagic.embers.uv." + key, args);
    }

    static String trSet(String key, Object... args) {
        return "  " + StatCollector.translateToLocalFormatted("valiermagic.socket.set.embers." + key, args);
    }

    static String pct(double f) {
        return String.valueOf(Math.round(f * 100));
    }

    /** Night in a world with a sky (the moon well up: dusk and dawn don't count). */
    public static boolean isNight(World w) {
        if (w == null || w.provider.hasNoSky) return false;
        double d = Math.cos((w.getCelestialAngle(1f) - 0.5) * 2 * Math.PI); // 1 at midnight
        return d > 0.1;
    }

    /** Day in a world with a sky (the sun well up). */
    public static boolean isDay(World w) {
        if (w == null || w.provider.hasNoSky) return false;
        double d = Math.cos(w.getCelestialAngle(1f) * 2 * Math.PI); // 1 at noon
        return d > 0.1;
    }

    /** Takes {@code amount} ember from the player's jars and cartridges; true if it was there. */
    static boolean pay(EntityPlayer p, double amount) {
        return amount <= 0 || EmberItems.take(p, amount, false);
    }

    /** A player still "paid up" for an effect until a world time (renewed by its tick hook once a second). */
    static final class Fuel {

        private final Map<EntityPlayer, Long> until = new WeakHashMap<>();

        /** Pays this second's ember; true if paid (the effect works for the next 1.5 s). */
        boolean renew(EntityPlayer p, double ember) {
            if (!pay(p, ember)) return false;
            until.put(p, p.worldObj.getTotalWorldTime() + 30);
            return true;
        }

        boolean on(EntityPlayer p) {
            Long u = until.get(p);
            return u != null && u >= p.worldObj.getTotalWorldTime();
        }

        void reset(EntityPlayer p) {
            until.remove(p);
        }
    }

    // ---------------------------------------------------------------- runes

    /**
     * Rune of Eclipse (held or worn): at night your blows land harder (0.8% x power, at most 50%) and, for
     * {@code eclipseSpeedEmber} ember a second from your jars, you move faster (Speed I, II from power 40).
     */
    public static final class Eclipse implements SocketEffect {

        final Fuel fuel = new Fuel();

        public static double damage(double power) {
            return Math.min(UvConfig.eclipseDamageCap, UvConfig.eclipseDamageStep * power);
        }

        public static int speedAmp(double power) {
            return power >= 40 ? 1 : 0;
        }

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float dmg, double power) {
            return isNight(p.worldObj) ? (float) (dmg * (1 + damage(power))) : dmg;
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            if (!isNight(p.worldObj) || !fuel.renew(p, UvConfig.eclipseSpeedEmber)) return;
            if (!(p instanceof FakePlayer))
                p.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 30, speedAmp(power), true));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                tr("rune.eclipse.effect", pct(damage(power)), speedAmp(power) + 1, (int) UvConfig.eclipseSpeedEmber));
        }
    }

    /**
     * Rune of Nadir (worn): no fall damage; it remembers the last solid ground you stood on, and when you fall into the
     * void it lifts you back there once, then rests {@code nadirCooldown} ticks (5 minutes by default). Only within one
     * world (dimension).
     */
    public static final class Nadir implements SocketEffect {

        public static final String TAG = "ValierMagic.Nadir";
        /** Self-tests: rescues made. */
        public int rescues;

        static NBTTagCompound data(EntityPlayer p) {
            NBTTagCompound root = p.getEntityData();
            if (!root.hasKey(TAG, 10)) root.setTag(TAG, new NBTTagCompound());
            return root.getCompoundTag(TAG);
        }

        /** Records a safe block to come back to (the block the player stands on, in this dimension). */
        public static void remember(EntityPlayer p, int x, int y, int z) {
            NBTTagCompound d = data(p);
            d.setInteger("Dim", p.dimension);
            d.setInteger("X", x);
            d.setInteger("Y", y);
            d.setInteger("Z", z);
            d.setBoolean("Set", true);
        }

        /** World time until which the rune rests (0: ready). */
        public static long restsUntil(EntityPlayer p) {
            return data(p).getLong("Rest");
        }

        public static void clear(EntityPlayer p) {
            p.getEntityData()
                .removeTag(TAG);
        }

        /** In the void: below the world, falling. */
        static boolean inVoid(EntityPlayer p) {
            return p.posY < 0;
        }

        /** Lifts the player to the remembered block if it can now; true if it did. */
        public boolean rescue(EntityPlayer p) {
            NBTTagCompound d = data(p);
            long now = p.worldObj.getTotalWorldTime();
            if (!d.getBoolean("Set") || d.getInteger("Dim") != p.dimension || now < d.getLong("Rest")) return false;
            double x = d.getInteger("X") + 0.5, y = d.getInteger("Y") + 1.05, z = d.getInteger("Z") + 0.5;
            p.motionX = p.motionY = p.motionZ = 0;
            p.fallDistance = 0;
            if (p instanceof EntityPlayerMP mp && mp.playerNetServerHandler != null)
                mp.playerNetServerHandler.setPlayerLocation(x, y, z, p.rotationYaw, p.rotationPitch);
            else p.setPosition(x, y, z);
            d.setLong("Rest", now + UvConfig.nadirCooldown);
            p.worldObj.playSoundAtEntity(p, "mob.endermen.portal", 0.8f, 0.6f);
            rescues++;
            return true;
        }

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource source, float damage, double power) {
            if (source == DamageSource.fall) return 0;
            if (source == DamageSource.outOfWorld && inVoid(p) && rescue(p)) return 0;
            return damage;
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            if (!worn) return;
            if (inVoid(p)) {
                rescue(p);
                return;
            }
            if (!p.onGround || p.capabilities.isFlying || p.posY < 1) return;
            int x = MathHelper.floor_double(p.posX), y = MathHelper.floor_double(p.posY - 0.2),
                z = MathHelper.floor_double(p.posZ);
            Block b = p.worldObj.getBlock(x, y, z);
            if (b.getMaterial()
                .isSolid()
                && !b.getMaterial()
                    .isLiquid())
                remember(p, x, y, z);
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("rune.nadir.effect", UvConfig.nadirCooldown / 20));
        }
    }

    // ---------------------------------------------------------------- cosmic sets

    /**
     * Umbral Hunt (Rune of Eclipse, Rune of Tracking, Discidia, Vorux), a weapon set: every blow lands harder (0.6% x
     * power, at most {@code umbralHuntCap}) for {@code cosmicEmber} ember a blow.
     */
    public static final class UmbralHunt implements SocketEffect {

        public static double bonus(double power) {
            return Math.min(UvConfig.umbralCap, 0.006 * power);
        }

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float dmg, double power) {
            return pay(p, UvConfig.cosmicEmber) ? (float) (dmg * (1 + bonus(power))) : dmg;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(trSet("cosmic_umbral_hunt.tip", pct(bonus(power)), (int) UvConfig.cosmicEmber));
        }
    }

    /**
     * Event Horizon (Rune of Nadir, Shifting Scales, Armara, Gelu), an armour set: turns aside 0.5% x power of every
     * blow (at most {@code eventHorizonCap}) for {@code cosmicEmber} ember a blow, and whatever struck you is slowed.
     */
    public static final class EventHorizon implements SocketEffect {

        public static double cut(double power) {
            return Math.min(UvConfig.horizonCap, 0.005 * power);
        }

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource source, float damage, double power) {
            if (source.canHarmInCreative() || damage <= 0 || !pay(p, UvConfig.cosmicEmber)) return damage;
            Entity a = source.getEntity();
            if (a instanceof EntityLivingBase l && a != p && !(a instanceof EntityPlayer))
                l.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 60, 1));
            return (float) (damage * (1 - cut(power)));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(trSet("cosmic_event_horizon.tip", pct(cut(power)), (int) UvConfig.cosmicEmber));
        }
    }

    /**
     * Stellar Forge (Superheater, Blasting Core, Horologium, Mineralis), a mining set: in hand, for {@code cosmicEmber}
     * ember a second, you mine faster (0.8% x power, at most {@code stellarForgeCap}); heat from use x1.5.
     */
    public static final class StellarForge implements SocketEffect {

        final Fuel fuel = new Fuel();

        public static double bonus(double power) {
            return Math.min(UvConfig.forgeCap, 0.008 * power);
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            if (!worn) fuel.renew(p, UvConfig.cosmicEmber);
        }

        @Override
        public float breakSpeed(EntityPlayer p, ItemStack host, Block block, int meta, float speed, double power) {
            return fuel.on(p) ? (float) (speed * (1 + bonus(power))) : speed;
        }

        @Override
        public double heatMultiplier(ItemStack host, double power) {
            return 1.5;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(trSet("cosmic_stellar_forge.tip", pct(bonus(power)), (int) UvConfig.cosmicEmber));
        }
    }

    /**
     * Starstride (Winding Gears, Rocket Booster, Vicio, Ulteria), a travelling set: worn, for {@code cosmicEmber} ember
     * a second, Speed (II from power 40) and Jump Boost I, and falls hurt {@code starstrideFallCut} less.
     */
    public static final class Starstride implements SocketEffect {

        final Fuel fuel = new Fuel();

        public static int speedAmp(double power) {
            return power >= 40 ? 1 : 0;
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            if (!worn || !fuel.renew(p, UvConfig.cosmicEmber) || p instanceof FakePlayer) return;
            p.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 30, speedAmp(power), true));
            p.addPotionEffect(new PotionEffect(Potion.jump.id, 30, 0, true));
        }

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource source, float damage, double power) {
            return source == DamageSource.fall && fuel.on(p) ? (float) (damage * (1 - UvConfig.strideFallCut)) : damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                trSet(
                    "cosmic_starstride.tip",
                    speedAmp(power) + 1,
                    pct(UvConfig.strideFallCut),
                    (int) UvConfig.cosmicEmber));
        }
    }

    // ---------------------------------------------------------------- forged tools: nightfall

    /**
     * Nightfall (Eventide parts): each kill at night with the tool adds a stack (at most {@code nightfallMaxStacks});
     * each stack adds 0.08% x power damage (at most {@code nightfallStackCap}) and half that mining speed. In daylight
     * the tool in hand loses a stack every {@code nightfallDecaySeconds}, and a tool left unused for a whole day loses
     * them all. Stacks live on the tool ({@code ValierMagic.Tool.Nightfall}).
     */
    public static final class Nightfall implements SocketEffect {

        public static final String STACKS = "Nightfall", WHEN = "NightfallT";
        private final Map<EntityPlayer, Integer> daylight = new WeakHashMap<>();

        static NBTTagCompound tag(ItemStack tool) {
            return ForgedTools.tag(tool);
        }

        public static int stacks(ItemStack tool) {
            NBTTagCompound t = tag(tool);
            return t == null ? 0 : t.getInteger(STACKS);
        }

        static void set(ItemStack tool, int n, long now) {
            NBTTagCompound t = tag(tool);
            if (t == null) return;
            t.setInteger(STACKS, Math.max(0, Math.min(UvConfig.nightfallMaxStacks, n)));
            t.setLong(WHEN, now);
        }

        /** Damage bonus (a factor - 1) of {@code stacks} stacks at a trait power. */
        public static double bonus(int stacks, double power) {
            double per = Math.min(UvConfig.nightfallStackCap, UvConfig.nightfallStep * power);
            return Math.max(0, Math.min(UvConfig.nightfallMaxStacks, stacks)) * per;
        }

        /** A kill with the tool: a stack if it is night; returns the new count. */
        public static int kill(ItemStack tool, boolean night, long now) {
            int n = stacks(tool);
            if (!night || n >= UvConfig.nightfallMaxStacks) return n;
            set(tool, n + 1, now);
            return n + 1;
        }

        /** One second in hand: daylight wears a stack away now and then; a tool idle for a day loses them all. */
        public void second(EntityPlayer p, ItemStack tool, boolean day, long now) {
            int n = stacks(tool);
            if (n <= 0) return;
            NBTTagCompound t = tag(tool);
            if (now - t.getLong(WHEN) > 24000) {
                set(tool, 0, now);
                daylight.remove(p);
                return;
            }
            if (!day) return;
            int seconds = daylight.getOrDefault(p, 0) + 1;
            if (seconds >= UvConfig.nightfallDecaySeconds) {
                seconds = 0;
                set(tool, n - 1, now);
            }
            daylight.put(p, seconds);
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            if (!worn) second(p, host, isDay(p.worldObj), p.worldObj.getTotalWorldTime());
        }

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float dmg, double power) {
            int n = stacks(host);
            return n <= 0 ? dmg : (float) (dmg * (1 + bonus(n, power)));
        }

        @Override
        public float breakSpeed(EntityPlayer p, ItemStack host, Block block, int meta, float speed, double power) {
            int n = stacks(host);
            return n <= 0 ? speed : (float) (speed * (1 + bonus(n, power) / 2));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            int n = stacks(host);
            lines.add(
                "  " + StatCollector.translateToLocalFormatted(
                    "valiermagic.tool_trait.embers.nightfall.tip",
                    n,
                    UvConfig.nightfallMaxStacks,
                    pct(bonus(n, power)),
                    pct(bonus(UvConfig.nightfallMaxStacks, power))));
        }
    }
}
