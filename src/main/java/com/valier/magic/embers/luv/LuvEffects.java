package com.valier.magic.embers.luv;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.util.Vec3;

import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.socket.SocketEffect;

/**
 * LuV socket effects: two augments (Cinder Jet, Inflictor Gem) and two HSS-G runes (Phasing, Rebirth). Each is capped
 * and costs ember or a long cooldown; none puts a potion effect on the player.
 */
public final class LuvEffects {

    private LuvEffects() {}

    static String tr(String key, Object... args) {
        return "  " + StatCollector.translateToLocalFormatted("valiermagic.embers.luv." + key, args);
    }

    // ---------------------------------------------------------------- augments

    /**
     * Cinder Jet: right-click the air for a burst of flight (up to {@code cinderJetLift}), for {@code cinderJetEmber}
     * ember from Mantle Jars or Cartridges, once a second. No flying on it: at most {@code cinderJetBursts} bursts
     * before you land again, none more than {@code cinderJetHeight} (+ power / 8, at most 4 more) blocks above the
     * ground, and none while flying.
     */
    public static final class CinderJet implements SocketEffect {

        /** Per player: {last burst tick, bursts since the ground}. */
        private final Map<EntityPlayer, long[]> state = new WeakHashMap<>();
        /** Self-tests: bursts given. */
        public int bursts;

        public static double lift(double power) {
            return Math.min(LuvConfig.jetLift, 0.5 + 0.015 * power);
        }

        public static int maxHeight(double power) {
            return (int) Math.min(LuvConfig.jetHeight + 4, LuvConfig.jetHeight + power / 8);
        }

        /** Air blocks under the player's feet, counted up to {@code limit} + 1. */
        public static int heightAboveGround(EntityPlayer p, int limit) {
            int x = MathHelper.floor_double(p.posX), z = MathHelper.floor_double(p.posZ);
            int y = MathHelper.floor_double(p.boundingBox == null ? p.posY : p.boundingBox.minY) - 1;
            int n = 0;
            while (n <= limit && y - n >= 0) {
                if (!p.worldObj.blockExists(x, y - n, z)) return n;
                if (!p.worldObj.isAirBlock(x, y - n, z)) return n;
                n++;
            }
            return n;
        }

        private long[] of(EntityPlayer p) {
            long[] s = state.get(p);
            if (s == null) state.put(p, s = new long[] { -1000, 0 });
            return s;
        }

        /** Forgets a player's bursts (self-tests: the fake player outlives a run). */
        public void reset(EntityPlayer p) {
            state.remove(p);
        }

        @Override
        public void use(EntityPlayer p, ItemStack host, double power) {
            if (p.capabilities.isFlying) return;
            long now = p.worldObj.getTotalWorldTime();
            long[] s = of(p);
            if (now - s[0] < LuvConfig.jetCooldown) return;
            if (p.onGround) s[1] = 0;
            if (s[1] >= LuvConfig.jetBursts) return; // land first
            int max = maxHeight(power);
            if (heightAboveGround(p, max) > max) return; // too high above the ground: no climbing on bursts
            if (!EmberItems.take(p, LuvConfig.jetEmber, false)) return;
            s[0] = now;
            s[1]++;
            Vec3 look = p.getLookVec();
            p.motionY = lift(power);
            p.motionX += look.xCoord * 0.4;
            p.motionZ += look.zCoord * 0.4;
            p.fallDistance = 0;
            p.velocityChanged = true; // the new motion goes to the player's client
            p.worldObj.playSoundAtEntity(p, "fireworks.blast", 0.6f, 0.8f);
            bursts++;
        }

        /** Once a second with the host in hand: landing gives the bursts back. */
        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            if (p.onGround) {
                long[] s = state.get(p);
                if (s != null) s[1] = 0;
            }
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                tr(
                    "cinder_jet.tip",
                    String.format("%.2f", lift(power)),
                    LuvConfig.jetBursts,
                    maxHeight(power),
                    Math.round(LuvConfig.jetEmber)));
        }
    }

    /**
     * Inflictor Gem (worn): the wearer picks one kind of damage (melee, projectiles, fire, explosions, magic, falls)
     * and takes 30% + 1.5% x power less of it (at most {@code inflictorMax}). Right-click the air with the host in hand
     * to pick the next kind; the choice is kept on the host.
     */
    public static final class InflictorGem implements SocketEffect {

        public static final String[] KINDS = { "melee", "projectile", "fire", "explosion", "magic", "fall" };
        static final String TAG = "ValierMagic.Inflictor";
        private final Map<EntityPlayer, Long> last = new WeakHashMap<>();

        public static double resist(double power) {
            return Math.min(LuvConfig.inflictorMax, 0.3 + 0.015 * power);
        }

        /** The kind a host's gem resists (0 melee by default). */
        public static int chosen(ItemStack host) {
            return host != null && host.hasTagCompound() ? Math.floorMod(
                host.getTagCompound()
                    .getByte(TAG),
                KINDS.length) : 0;
        }

        public static void choose(ItemStack host, int kind) {
            if (!host.hasTagCompound()) host.setTagCompound(new NBTTagCompound());
            host.getTagCompound()
                .setByte(TAG, (byte) Math.floorMod(kind, KINDS.length));
        }

        /** The kind of a damage source, or -1 (the void, starving, drowning, suffocating: never resisted). */
        public static int kindOf(DamageSource s) {
            if (s == null || s == DamageSource.outOfWorld || s == DamageSource.starve) return -1;
            if (s.isExplosion()) return 3;
            if (s.isFireDamage()) return 2;
            if (s.isProjectile()) return 1;
            if (s.isMagicDamage()) return 4;
            if (s == DamageSource.fall) return 5;
            if (s.getEntity() != null && s.getSourceOfDamage() == s.getEntity()) return 0;
            return -1;
        }

        @Override
        public void use(EntityPlayer p, ItemStack host, double power) {
            long now = p.worldObj.getTotalWorldTime();
            Long l = last.get(p);
            if (l != null && now - l < 10) return;
            last.put(p, now);
            int k = (chosen(host) + 1) % KINDS.length;
            choose(host, k);
            p.addChatComponentMessage(
                new ChatComponentTranslation(
                    "valiermagic.embers.luv.inflictor.chosen",
                    new ChatComponentTranslation("valiermagic.embers.luv.damage." + KINDS[k]),
                    Math.round(100 * resist(power))));
        }

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource source, float damage, double power) {
            int k = kindOf(source);
            return k >= 0 && k == chosen(host) ? (float) (damage * (1 - resist(power))) : damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                tr(
                    "inflictor.tip",
                    StatCollector.translateToLocal("valiermagic.embers.luv.damage." + KINDS[chosen(host)]),
                    Math.round(100 * resist(power))));
        }
    }

    // ---------------------------------------------------------------- HSS-G runes

    /**
     * Rune of Phasing (worn): a hit of at least {@code phasingShare} of your health (6 at least) starts a window of 1 +
     * power/20 seconds (at most {@code phasingMaxTicks}) in which nothing hurts you; then it rests
     * {@code phasingCooldown} ticks. The big hit itself lands.
     */
    public static final class Phasing implements SocketEffect {

        /** Per player: {window start, window end, ready again}. */
        private final Map<EntityPlayer, long[]> state = new WeakHashMap<>();
        /** Self-tests: windows opened, damage ignored. */
        public int phased;
        public double ignored;

        public static int ticks(double power) {
            return (int) Math.min(LuvConfig.phasingMaxTicks, 20 + power);
        }

        public static double threshold(EntityPlayer p) {
            return Math.max(6, p.getMaxHealth() * LuvConfig.phasingShare);
        }

        private long[] of(EntityPlayer p) {
            long[] s = state.get(p);
            if (s == null) state.put(p, s = new long[] { -1000, -1000, -1000 });
            return s;
        }

        /** Forgets a player's window and cooldown. */
        public void reset(EntityPlayer p) {
            state.remove(p);
        }

        /** Is the player in a phasing window at {@code now}? */
        public boolean phasing(EntityPlayer p, long now) {
            long[] s = state.get(p);
            return s != null && now > s[0] && now < s[1];
        }

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource source, float damage, double power) {
            if (damage <= 0 || source == DamageSource.outOfWorld || source == DamageSource.starve) return damage;
            long now = p.worldObj.getTotalWorldTime();
            long[] s = of(p);
            if (now > s[0] && now < s[1]) { // after the hit that opened it (a second piece sees that hit too)
                ignored += damage;
                return 0;
            }
            if (damage >= threshold(p) && now >= s[2]) {
                s[0] = now;
                s[1] = now + ticks(power);
                s[2] = now + LuvConfig.phasingCooldown;
                phased++;
                p.worldObj.playSoundAtEntity(p, "mob.endermen.portal", 0.6f, 1.4f);
            }
            return damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                tr(
                    "rune.phasing.effect",
                    String.format("%.1f", ticks(power) / 20.0),
                    Math.round(LuvConfig.phasingCooldown / 20.0)));
        }
    }

    /**
     * Rune of Rebirth (worn): once in {@code rebirthCooldown} ticks (1% x power shorter, at most 40%), a blow that
     * would kill you leaves you at one heart instead ({@link LuvEvents}); never against the void. The cooldown is kept
     * on the player, so logging out doesn't reset it.
     */
    public static final class Rebirth implements SocketEffect {

        static final String READY = "ValierMagic.RebirthReady";
        /** Self-tests: deaths turned away. */
        public int reborn;

        public static int cooldown(double power) {
            return (int) Math.max(LuvConfig.rebirthCooldown * 0.6, LuvConfig.rebirthCooldown * (1 - 0.01 * power));
        }

        /** World time the rune is ready again for this player (0: ready). */
        public static long readyAt(EntityPlayer p) {
            return p.getEntityData()
                .getLong(READY);
        }

        public static void clear(EntityPlayer p) {
            p.getEntityData()
                .removeTag(READY);
        }

        /** The player would die from {@code s}: true if the rune saves them (the death is then cancelled). */
        public boolean save(EntityPlayer p, DamageSource s, double power) {
            if (power <= 0 || s == DamageSource.outOfWorld) return false;
            long now = p.worldObj.getTotalWorldTime();
            if (now < readyAt(p)) return false;
            p.getEntityData()
                .setLong(READY, now + cooldown(power));
            p.setHealth(2f);
            p.extinguish();
            p.fallDistance = 0;
            p.worldObj.playSoundAtEntity(p, "random.levelup", 0.8f, 0.6f);
            p.addChatComponentMessage(
                new ChatComponentTranslation(
                    "valiermagic.embers.luv.rebirth.saved",
                    Math.round(cooldown(power) / 1200.0)));
            reborn++;
            return true;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("rune.rebirth.effect", Math.round(cooldown(power) / 1200.0)));
        }
    }
}
