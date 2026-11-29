package com.valier.magic.embers.uhv;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.embers.forged.TraitEffects;
import com.valier.magic.socket.SocketCooldowns;
import com.valier.magic.socket.SocketEffect;
import com.valier.magic.socket.SocketEvents;

/**
 * The UHV socket effects: the cosmic runes (Aeon, Hollow), the four constellation sets of five (Supernova, Event
 * Horizon, Meridian, Aurora) and two forged-tool traits (Cosmic Sunsteel's cosmic, the starlight core). At UHV a
 * socketable's power is near 1.6^9 = 69 (times grade and host), so every effect is capped well below what that power
 * would give unchecked, and none of them stands in for a GT machine.
 */
public final class UhvEffects {

    private UhvEffects() {}

    static String tr(String key, Object... args) {
        return "  " + StatCollector.translateToLocalFormatted("valiermagic.embers.uhv." + key, args);
    }

    static String trSet(String key, Object... args) {
        return "  " + StatCollector.translateToLocalFormatted("valiermagic.socket.set.embers." + key, args);
    }

    static String pct(double f) {
        return String.valueOf(Math.round(f * 100));
    }

    /** Has the host's (shortened) cooldown passed since the last time for this player? Records now if so. */
    static boolean ready(Map<EntityPlayer, Long> last, EntityPlayer p, ItemStack host, int cooldown) {
        long now = p.worldObj.getTotalWorldTime();
        Long l = last.get(p);
        if (l != null && now - l < SocketCooldowns.scaled(host, cooldown)) return false;
        last.put(p, now);
        return true;
    }

    // ---------------------------------------------------------------- cosmic runes

    /**
     * Rune of Aeon: time runs slower on its host, so the host's other effects come round sooner: every cooldown they
     * ask for ({@link SocketCooldowns#scaled}) is cut by {@code aeonPerPower} a point of power, never below
     * {@code aeonMin} of it (half). Works for use effects (Resonating Bell, Rocket Booster, Focal Lens), worn ones
     * (Flight Step), the ember weapons' own shots and the Supernova burst.
     */
    public static final class Aeon implements SocketEffect, SocketCooldowns.Shortener {

        @Override
        public double cooldownFactor(double power) {
            return Math.max(UhvConfig.aeonMin, 1 - UhvConfig.aeonPerPower * power);
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("rune.aeon.effect", pct(1 - cooldownFactor(power))));
        }
    }

    /**
     * Rune of Hollow: blows pass through armour and absorption. A share ({@code hollowPerPower} a point, at most
     * {@code hollowCap}) of the target's armour and absorption hearts is ignored: the blow is raised before armour so
     * that it lands as if they were that much thinner, never more than {@code hollowMaxMult} times.
     */
    public static final class Hollow implements SocketEffect {

        /** Self-tests: blows strengthened. */
        public int pierced;

        public static double share(double power) {
            return Math.min(UhvConfig.hollowCap, Math.max(0, UhvConfig.hollowPerPower * power));
        }

        /** The blow raised so that {@code share} of armour and absorption doesn't count (before armour is applied). */
        public static float through(EntityLivingBase target, float damage, double share) {
            if (damage <= 0 || share <= 0) return damage;
            double armour = Math.max(0, Math.min(24, target.getTotalArmorValue()));
            double keep = (25 - armour) / 25.0; // what armour lets through
            double want = damage * (25 - (1 - share) * armour) / 25.0; // as if the armour were thinner
            double absorb = target.getAbsorptionAmount();
            if (absorb > 0) want += share * Math.min(absorb, want); // as if the absorption were thinner
            double raised = want / keep;
            return (float) Math.min(damage * UhvConfig.hollowMaxMult, Math.max(damage, raised));
        }

        @Override
        public float attack(EntityPlayer player, ItemStack host, EntityLivingBase target, float damage, double power) {
            float d = through(target, damage, share(power));
            if (d > damage) pierced++;
            return d;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("rune.hollow.effect", pct(share(power))));
        }
    }

    // ---------------------------------------------------------------- constellation sets (five members)

    /**
     * Supernova (Caster Orb, Focal Lens, Rune of Hollow, Discidia, Vorux): blows land harder ({@code supernovaPerPower}
     * a point, at most {@code supernovaCap}), and every {@code supernovaCooldown} ticks a blow bursts over up to
     * {@code supernovaTargets} other monsters within 3 blocks of the target for {@code supernovaSplash} of it. Never
     * players or animals.
     */
    public static final class Supernova implements SocketEffect {

        private final Map<EntityPlayer, Long> last = new WeakHashMap<>();
        /** Self-tests: monsters hit by bursts. */
        public int splashed;

        public static double bonus(double power) {
            return Math.min(UhvConfig.supernovaCap, Math.max(0, UhvConfig.supernovaPerPower * power));
        }

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
            final float d = (float) (damage * (1 + bonus(power)));
            if (UhvConfig.supernovaTargets > 0 && ready(last, p, host, UhvConfig.supernovaCooldown)) {
                final float splash = (float) (d * UhvConfig.supernovaSplash);
                @SuppressWarnings("unchecked")
                List<Entity> near = target.worldObj.getEntitiesWithinAABBExcludingEntity(
                    target,
                    AxisAlignedBB.getBoundingBox(
                        target.posX - 3,
                        target.posY - 2,
                        target.posZ - 3,
                        target.posX + 3,
                        target.posY + 3,
                        target.posZ + 3));
                int n = 0;
                for (Entity e : near) {
                    if (n >= UhvConfig.supernovaTargets) break;
                    if (!(e instanceof EntityLivingBase l) || !(e instanceof IMob) || e == p || l.isDead) continue;
                    SocketEvents.quietly(() -> l.attackEntityFrom(DamageSource.causePlayerDamage(p), splash));
                    n++;
                }
                splashed += n;
                if (n > 0) p.worldObj.playSoundAtEntity(target, "random.explode", 0.4f, 1.6f);
            }
            return d;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                trSet("supernova.tip", pct(bonus(power)), UhvConfig.supernovaTargets, pct(UhvConfig.supernovaSplash)));
        }
    }

    /**
     * Event Horizon (Rune of Warding, Shifting Scales, Rune of Aeon, Armara, Aevitas), worn: blows taken are cut
     * ({@code horizonPerPower} a point, at most {@code eventHorizonCap}), and whatever strikes the wearer is caught
     * slow for {@code eventHorizonSlowTicks} ticks (not players).
     */
    public static final class EventHorizon implements SocketEffect {

        public static double cut(double power) {
            return Math.min(UhvConfig.horizonCap, Math.max(0, UhvConfig.horizonPerPower * power));
        }

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource source, float damage, double power) {
            Entity a = source.getEntity();
            if (a instanceof EntityLivingBase l && a != p
                && !(a instanceof EntityPlayer)
                && UhvConfig.horizonSlowTicks > 0)
                l.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, UhvConfig.horizonSlowTicks, 2));
            return (float) (damage * (1 - cut(power)));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(trSet("event_horizon.tip", pct(cut(power))));
        }
    }

    /**
     * Meridian (Superheater, Blasting Core, Rune of Haste, Horologium, Mineralis): the host digs faster
     * ({@code meridianPerPower} a point, at most {@code meridianCap}). Drops are untouched: GT ore processing stays
     * the better yield.
     */
    public static final class Meridian implements SocketEffect {

        public static double bonus(double power) {
            return Math.min(UhvConfig.meridianCap, Math.max(0, UhvConfig.meridianPerPower * power));
        }

        @Override
        public float breakSpeed(EntityPlayer player, ItemStack host, Block block, int meta, float speed, double power) {
            return (float) (speed * (1 + bonus(power)));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(trSet("meridian.tip", pct(bonus(power))));
        }
    }

    /**
     * Aurora (Winding Gears, Rocket Booster, Rune of Flight Step, Vicio, Ulteria), worn: Speed and Jump Boost at the
     * configured levels (renewed each second, so they never stack higher) and {@code auroraFallCut} of fall damage
     * taken away.
     */
    public static final class Aurora implements SocketEffect {

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            if (!worn || p instanceof FakePlayer) return;
            p.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 30, UhvConfig.auroraSpeed, true));
            p.addPotionEffect(new PotionEffect(Potion.jump.id, 30, UhvConfig.auroraJump, true));
        }

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource source, float damage, double power) {
            return source == DamageSource.fall ? (float) (damage * (1 - UhvConfig.auroraFallCut)) : damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                trSet("aurora.tip", UhvConfig.auroraSpeed + 1, UhvConfig.auroraJump + 1, pct(UhvConfig.auroraFallCut)));
        }
    }

    // ---------------------------------------------------------------- forged-tool traits

    /**
     * Cosmic (Cosmic Sunsteel parts): under any open sky, day or night, the tool digs faster and hits harder
     * ({@code cosmicPerPower} a point of the sky's strength, at most {@code cosmicMiningCap} and
     * {@code cosmicDamageCap}). Costs nothing: it uses only the sky.
     */
    public static final class Cosmic implements SocketEffect {

        static double sky(EntityPlayer p) {
            return Math.max(TraitEffects.day(p), TraitEffects.night(p));
        }

        public static double mining(double power) {
            return Math.min(UhvConfig.cosmicMiningCap, Math.max(0, UhvConfig.cosmicPerPower * power));
        }

        public static double damage(double power) {
            return Math.min(UhvConfig.cosmicDamageCap, Math.max(0, UhvConfig.cosmicPerPower * power));
        }

        @Override
        public float breakSpeed(EntityPlayer player, ItemStack host, Block block, int meta, float speed, double power) {
            double s = sky(player);
            return s <= 0 ? speed : (float) (speed * (1 + mining(power) * s));
        }

        @Override
        public float attack(EntityPlayer player, ItemStack host, EntityLivingBase target, float damage, double power) {
            double s = sky(player);
            return s <= 0 ? damage : (float) (damage * (1 + damage(power) * s));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                "  " + StatCollector.translateToLocalFormatted(
                    "valiermagic.tool_trait.embers.cosmic.tip",
                    pct(mining(power)),
                    pct(damage(power))));
        }
    }

    /**
     * The starlight core (a forged tool's fifth part, UHV): while it holds starlight the tool digs faster and hits
     * harder ({@code corePerPower} a point, at most {@code starlightCoreSpeedCap} and {@code starlightCoreDamageCap}),
     * and each block broken takes {@code starlightCoreDrainBlock} starlight from it and each strengthened hit
     * {@code starlightCoreDrainHit}. Empty, it does nothing; it is refilled at an Astral Forge or a Celestial
     * Socketing Altar ({@link UhvForged#refill}).
     */
    public static final class StarlightCore implements SocketEffect {

        /** Self-tests: starlight drained. */
        public double drained;

        public static double speed(double power) {
            return Math.min(UhvConfig.coreSpeedCap, Math.max(0, UhvConfig.corePerPower * power));
        }

        public static double damage(double power) {
            return Math.min(UhvConfig.coreDamageCap, Math.max(0, UhvConfig.corePerPower * power));
        }

        @Override
        public float breakSpeed(EntityPlayer player, ItemStack host, Block block, int meta, float speed, double power) {
            return UhvForged.charge(host) + 1e-9 >= UhvConfig.coreDrainBlock ? (float) (speed * (1 + speed(power)))
                : speed;
        }

        @Override
        public void harvest(EntityPlayer player, ItemStack host, BlockEvent.HarvestDropsEvent e, double power) {
            drained += UhvForged.drain(host, UhvConfig.coreDrainBlock);
        }

        @Override
        public float attack(EntityPlayer player, ItemStack host, EntityLivingBase target, float damage, double power) {
            double got = UhvForged.drain(host, UhvConfig.coreDrainHit);
            if (got + 1e-9 < UhvConfig.coreDrainHit) return damage;
            drained += got;
            return (float) (damage * (1 + damage(power)));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                "  " + StatCollector.translateToLocalFormatted(
                    "valiermagic.tool_trait.embers.starlight_core.tip",
                    Math.round(UhvForged.charge(host)),
                    Math.round(UhvConfig.coreCapacity),
                    pct(speed(power)),
                    pct(damage(power))));
        }
    }
}
