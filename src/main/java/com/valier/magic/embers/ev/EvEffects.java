package com.valier.magic.embers.ev;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.FoodStats;
import net.minecraft.util.StatCollector;

import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.socket.SocketEffect;
import com.valier.magic.socket.SocketEvents;

import cpw.mods.fml.relauncher.ReflectionHelper;

/**
 * EV socket effects: four augments (Eldritch Insignia, Intelligent Apparatus, Focal Lens, Shifting Scales) and two
 * titanium runes (Flight Step, Stillness). Every effect is capped; the ones that act on the world cost ember from
 * Mantle Jars or only push. None of them puts a potion effect or a packet on the player.
 */
public final class EvEffects {

    private EvEffects() {}

    static String tr(String key, Object... args) {
        return "  " + StatCollector.translateToLocalFormatted("valiermagic.embers.ev." + key, args);
    }

    static boolean ready(Map<EntityPlayer, Long> last, EntityPlayer p, int cooldown) {
        long now = p.worldObj.getTotalWorldTime();
        Long l = last.get(p);
        if (l != null && now - l < cooldown) return false;
        last.put(p, now);
        return true;
    }

    // ---------------------------------------------------------------- augments

    /**
     * Eldritch Insignia (worn or held): once a second, pushes up to {@code eldritchInsigniaMobs} monsters within 3 +
     * power/2 blocks (at most 8) away from you and makes them drop you as a target. Bosses are not moved.
     */
    public static final class EldritchInsignia implements SocketEffect {

        /** Self-tests: monsters pushed. */
        public int repelled;

        public static double radius(double power) {
            return Math.min(8, 3 + power / 2);
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            double r = radius(power);
            AxisAlignedBB box = AxisAlignedBB
                .getBoundingBox(p.posX - r, p.posY - r, p.posZ - r, p.posX + r, p.posY + r, p.posZ + r);
            @SuppressWarnings("unchecked")
            List<EntityLiving> near = p.worldObj.getEntitiesWithinAABB(EntityLiving.class, box);
            int n = 0;
            for (EntityLiving e : near) {
                if (n >= EvConfig.insigniaMobs) break;
                if (!(e instanceof IMob) || e instanceof IBossDisplayData || e.isDead) continue;
                double dx = e.posX - p.posX, dz = e.posZ - p.posZ, d = Math.sqrt(dx * dx + dz * dz);
                if (d > r) continue;
                if (d < 0.1) {
                    dx = 1;
                    dz = 0;
                    d = 1;
                }
                double push = 0.6 + 0.4 * (1 - d / r);
                e.motionX = dx / d * push;
                e.motionZ = dz / d * push;
                e.motionY = Math.max(e.motionY, 0.25);
                e.setAttackTarget(null);
                if (e instanceof EntityCreature c && c.getEntityToAttack() == p) c.setTarget(null);
                n++;
            }
            repelled += n;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("insignia.tip", String.format("%.1f", radius(power)), EvConfig.insigniaMobs));
        }
    }

    /**
     * Intelligent Apparatus (held): blocks broken and creatures killed with the host give 10% x power more Xp (at most
     * {@code intelligentApparatusMax}, double). The Xp is added by {@link EvEvents}; this only describes it.
     */
    public static final class IntelligentApparatus implements SocketEffect {

        public static double bonus(double power) {
            return Math.min(EvConfig.apparatusMax, 0.1 * power);
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("apparatus.tip", Math.round(100 * bonus(power))));
        }
    }

    /**
     * Focal Lens: right-click the air to fire a focused ember beam, 8 + 2 x power blocks (at most 32) for 2 + power
     * damage (at most 12), once a second, for {@code focalLensEmber} ember from Mantle Jars. In a Blazing Ray it also
     * lengthens the ray's beam.
     */
    public static final class FocalLens implements SocketEffect {

        private final Map<EntityPlayer, Long> last = new WeakHashMap<>();
        /** Self-tests: beams fired and creatures hit. */
        public int fired, hits;

        public static double range(double power) {
            return Math.min(32, 8 + 2 * power);
        }

        public static float damage(double power) {
            return (float) Math.min(12, 2 + power);
        }

        /** Blocks a Focal Lens adds to a Blazing Ray's beam (at most 24). */
        public static double rayBonus(double power) {
            return Math.min(24, 2 * power);
        }

        @Override
        public void use(EntityPlayer p, ItemStack host, double power) {
            if (host != null && host.getItem() instanceof ItemBlazingRay) return; // the ray uses the lens itself
            if (!ready(last, p, com.valier.magic.socket.SocketCooldowns.scaled(host, 20))) return;
            if (!EmberItems.take(p, EvConfig.focalEmber, false)) return;
            EvBeam.Hit hit = EvBeam.trace(p, range(power));
            fired++;
            if (hit.entity != null && EvBeam.target(p, hit.entity)) {
                final float dmg = damage(power);
                SocketEvents
                    .quietly(() -> hit.entity.attackEntityFrom(DamageSource.causeIndirectMagicDamage(p, p), dmg));
                hits++;
            }
            EvBeam.show(p.worldObj, hit.start, hit.end, 8);
            p.worldObj.playSoundAtEntity(p, "random.fizz", 0.5f, 1.8f);
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                tr(
                    "focal.tip",
                    Math.round(range(power)),
                    String.format("%.1f", damage(power)),
                    Math.round(EvConfig.focalEmber)));
        }
    }

    /**
     * Shifting Scales (worn): a shield that takes the damage first, up to 2 + power (at most
     * {@code shiftingScalesMax});
     * four seconds after the last hit it grows back by a quarter of power (at least 1) a second.
     */
    public static final class ShiftingScales implements SocketEffect {

        /** Per player: {shield, last hit tick}. */
        private final Map<EntityPlayer, double[]> state = new WeakHashMap<>();
        /** Self-tests: damage absorbed. */
        public double absorbed;

        public static double max(double power) {
            return Math.min(EvConfig.scalesMax, 2 + power);
        }

        public double shield(EntityPlayer p) {
            double[] s = state.get(p);
            return s == null ? 0 : s[0];
        }

        /** Forgets a player's shield (it starts full again). */
        public void reset(EntityPlayer p) {
            state.remove(p);
        }

        private double[] of(EntityPlayer p, double power) {
            double[] s = state.get(p);
            if (s == null) state.put(p, s = new double[] { max(power), -1000 });
            return s;
        }

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource source, float damage, double power) {
            if (damage <= 0 || source == DamageSource.outOfWorld || source == DamageSource.starve) return damage;
            double[] s = of(p, power);
            s[1] = p.worldObj.getTotalWorldTime();
            double take = Math.min(s[0], damage);
            if (take <= 0) return damage;
            s[0] -= take;
            absorbed += take;
            return (float) (damage - take);
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            if (!worn) return;
            recharge(p, power, p.worldObj.getTotalWorldTime());
        }

        /** Grows the shield back if the last hit was four seconds ago or more. */
        public void recharge(EntityPlayer p, double power, long now) {
            double[] s = of(p, power);
            if (now - s[1] < 80) return;
            s[0] = Math.min(max(power), s[0] + Math.max(1, power / 4));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("scales.tip", String.format("%.1f", max(power))));
        }
    }

    // ---------------------------------------------------------------- titanium runes

    /**
     * Rune of Flight Step (worn): no fall damage; after a fall of 2.5 blocks or more, an air step lifts you (0.3 +
     * 0.03 x power, at most 0.6) once every {@code flightStepCooldown} ticks.
     */
    public static final class FlightStep implements SocketEffect {

        private final Map<EntityPlayer, Long> last = new WeakHashMap<>();
        /** Self-tests: air steps taken. */
        public int steps;

        public static double lift(double power) {
            return Math.min(0.6, 0.3 + 0.03 * power);
        }

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource source, float damage, double power) {
            return source == DamageSource.fall ? 0 : damage;
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            // the server keeps a player's fall distance (its motion comes from the client)
            if (!worn || p.onGround || p.isInWater() || p.capabilities.isFlying || p.fallDistance < 2.5f) return;
            if (!ready(last, p, com.valier.magic.socket.SocketCooldowns.scaled(host, EvConfig.flightCooldown))) return;
            p.motionY = lift(power);
            p.fallDistance = 0;
            p.velocityChanged = true; // the new motion goes to the player's client
            steps++;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("rune.flight_step.effect", String.format("%.2f", lift(power))));
        }
    }

    /**
     * Rune of Stillness (worn): standing still for a second gives knockback resistance (10% x power, at most 80%) and
     * cuts the hunger you build up by 8% x power (at most 60%) while you stay still.
     */
    public static final class Stillness implements SocketEffect {

        static final UUID MODIFIER = UUID.fromString("6f1e2d3c-4b5a-4e69-8a7b-0c1d2e3f4a5b");
        private final Map<EntityPlayer, double[]> lastPos = new WeakHashMap<>();
        /** When each player's resistance runs out (removed by {@link EvEvents} if no tick renews it). */
        final Map<EntityPlayer, Long> expires = new WeakHashMap<>();
        private static java.lang.reflect.Field exhaustion;
        /** Self-tests: still seconds counted. */
        public int stillTicks;

        public static double resistance(double power) {
            return Math.min(0.8, 0.1 * power);
        }

        public static double hungerCut(double power) {
            return Math.min(0.6, 0.08 * power);
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            if (!worn) return;
            double[] pos = lastPos.get(p);
            boolean still = pos != null && (p.posX - pos[0]) * (p.posX - pos[0]) + (p.posY - pos[1]) * (p.posY - pos[1])
                + (p.posZ - pos[2]) * (p.posZ - pos[2]) < 0.01;
            lastPos.put(p, new double[] { p.posX, p.posY, p.posZ });
            if (!still) {
                clear(p);
                return;
            }
            stillTicks++;
            IAttributeInstance kb = p.getEntityAttribute(SharedMonsterAttributes.knockbackResistance);
            AttributeModifier old = kb.getModifier(MODIFIER);
            double amount = resistance(power);
            if (old == null || Math.abs(old.getAmount() - amount) > 1e-6) {
                if (old != null) kb.removeModifier(old);
                kb.applyModifier(new AttributeModifier(MODIFIER, "Valier Stillness", amount, 0).setSaved(false));
            }
            expires.put(p, p.worldObj.getTotalWorldTime() + 30);
            cutHunger(p.getFoodStats(), hungerCut(power));
        }

        /** Takes the resistance off (moved, or the rune no longer worn). */
        void clear(EntityPlayer p) {
            expires.remove(p);
            IAttributeInstance kb = p.getEntityAttribute(SharedMonsterAttributes.knockbackResistance);
            AttributeModifier old = kb == null ? null : kb.getModifier(MODIFIER);
            if (old != null) kb.removeModifier(old);
        }

        static void cutHunger(FoodStats food, double cut) {
            try {
                if (exhaustion == null)
                    exhaustion = ReflectionHelper.findField(FoodStats.class, "foodExhaustionLevel", "field_75126_c");
                exhaustion.setFloat(food, (float) (exhaustion.getFloat(food) * (1 - cut)));
            } catch (Exception e) {
                // another mod changed FoodStats: no hunger cut, the resistance still works
            }
        }

        static float exhaustion(FoodStats food) {
            try {
                if (exhaustion == null)
                    exhaustion = ReflectionHelper.findField(FoodStats.class, "foodExhaustionLevel", "field_75126_c");
                return exhaustion.getFloat(food);
            } catch (Exception e) {
                return -1;
            }
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                tr("rune.stillness.effect", Math.round(100 * resistance(power)), Math.round(100 * hungerCut(power))));
        }
    }
}
