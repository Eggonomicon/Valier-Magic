package com.valier.magic.embers.umv;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.embers.forged.TraitEffects;
import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.socket.SocketCooldowns;
import com.valier.magic.socket.SocketEffect;
import com.valier.magic.socket.SocketEvents;
import com.valier.magic.socket.SocketHosts;

/**
 * The UMV socket effects: the spacetime runes (Before, After), the four Spacetime sets of five (Hindsight, Foresight,
 * Interval, Continuum), the fifth bonus they wake together (Worldline) and SpaceTime Astralite's forged-tool trait
 * (starborn). At UMV a socketable's power is near 1.6^12 = 281 (times grade and host), so every effect is capped well
 * below what that power would give unchecked, and none of them stands in for a GT machine.
 */
public final class UmvEffects {

    private UmvEffects() {}

    static String tr(String key, Object... args) {
        return "  " + StatCollector.translateToLocalFormatted("valiermagic.embers.umv." + key, args);
    }

    static String trSet(String key, Object... args) {
        return "  " + StatCollector.translateToLocalFormatted("valiermagic.socket.set.embers." + key, args);
    }

    static String pct(double f) {
        return String.valueOf(Math.round(f * 100));
    }

    static double capped(double perPower, double power, double cap) {
        return Math.min(cap, Math.max(0, perPower * power));
    }

    // ---------------------------------------------------------------- spacetime runes

    /**
     * Rune of Before, worn: a capped rewind. Once a second it notes the wearer's health (the last
     * {@code beforeSeconds} records are kept); when a blow would kill, it winds the wearer back to the health they had
     * that many seconds earlier, but never above {@code beforePerPower} a point of power of full health (at most
     * {@code beforeCap}), and at least half a heart. Then it waits {@code beforeCooldown} ticks (shortened by a Rune of
     * Aeon on its host, as any cooldown). Falling out of the world is never undone.
     */
    public static final class Before implements SocketEffect {

        static final String READY = "ValierMagic.BeforeReady";

        static final class History {

            final float[] hp;
            int next, count;
            long at = -1;

            History(int n) {
                hp = new float[n];
            }
        }

        private final Map<EntityPlayer, History> history = new WeakHashMap<>();
        /** Self-tests: deaths wound back. */
        public int rewinds;

        public static double share(double power) {
            return capped(UmvConfig.beforePerPower, power, UmvConfig.beforeCap);
        }

        /** Notes the player's health now (at most once a world tick); keeps the last {@code beforeSeconds}. */
        public void record(EntityPlayer p) {
            int n = Math.max(1, UmvConfig.beforeSeconds);
            History h = history.get(p);
            if (h == null || h.hp.length != n) {
                h = new History(n);
                history.put(p, h);
            }
            long now = p.worldObj.getTotalWorldTime();
            if (h.at == now) return;
            h.at = now;
            h.hp[h.next] = p.getHealth();
            h.next = (h.next + 1) % n;
            h.count = Math.min(n, h.count + 1);
        }

        /** The health the player had about {@code beforeSeconds} ago (the oldest record kept), or -1 with none. */
        public float recalled(EntityPlayer p) {
            History h = history.get(p);
            if (h == null || h.count == 0) return -1;
            return h.hp[h.count < h.hp.length ? 0 : h.next];
        }

        /** Forgets the player's records (self-tests). */
        public void forget(EntityPlayer p) {
            history.remove(p);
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

        /** The health a rewind would give now. */
        public double target(EntityPlayer p, double power) {
            double cap = p.getMaxHealth() * share(power);
            float then = recalled(p);
            return Math.max(1, then < 0 ? cap : Math.min(then, cap));
        }

        /** The player would die from {@code s}: true if the rune winds them back (the death is then cancelled). */
        public boolean rewind(EntityPlayer p, ItemStack host, DamageSource s, double power) {
            if (power <= 0 || s == DamageSource.outOfWorld) return false;
            long now = p.worldObj.getTotalWorldTime();
            if (now < readyAt(p)) return false;
            double back = target(p, power);
            int cooldown = SocketCooldowns.scaled(host, UmvConfig.beforeCooldown);
            p.getEntityData()
                .setLong(READY, now + cooldown);
            p.setHealth((float) back);
            p.extinguish();
            p.fallDistance = 0;
            p.worldObj.playSoundAtEntity(p, "portal.travel", 0.3f, 1.8f);
            p.addChatComponentMessage(
                new ChatComponentTranslation(
                    "valiermagic.embers.umv.before.rewound",
                    UmvConfig.beforeSeconds,
                    Math.round(cooldown / 20.0)));
            rewinds++;
            return true;
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            if (worn) record(p);
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                tr(
                    "rune.before.effect",
                    UmvConfig.beforeSeconds,
                    pct(share(power)),
                    Math.round(SocketCooldowns.scaled(host, UmvConfig.beforeCooldown) / 20.0)));
        }
    }

    /**
     * Rune of After, in hand: a capped echo. Every blow lands again {@code afterDelay} ticks later for
     * {@code afterPerPower} a point of power of it (at most {@code afterCap}); the echo passes the target's moment of
     * invulnerability, never echoes itself and sets off no socket effects.
     */
    public static final class After implements SocketEffect {

        /** Self-tests: echoes landed, and their damage. */
        public int echoed;
        public double echoDamage;

        public static double share(double power) {
            return capped(UmvConfig.afterPerPower, power, UmvConfig.afterCap);
        }

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
            final float echo = (float) (damage * share(power));
            if (echo <= 1e-3 || target == null) return damage;
            UmvEvents.later(target.worldObj, UmvConfig.afterDelay, () -> land(p, target, echo));
            return damage;
        }

        void land(EntityPlayer p, EntityLivingBase target, float echo) {
            if (target.isDead || target.getHealth() <= 0 || target.worldObj != p.worldObj) return;
            target.hurtResistantTime = 0;
            SocketEvents.quietly(() -> target.attackEntityFrom(DamageSource.causePlayerDamage(p), echo));
            echoed++;
            echoDamage += echo;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("rune.after.effect", pct(share(power)), UmvConfig.afterDelay));
        }
    }

    // ---------------------------------------------------------------- the Spacetime sets (five members, worn)

    /** Each set's once-a-second tick also looks after the fifth bonus. */
    abstract static class SpacetimeSet implements SocketEffect {

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            if (!worn) return;
            Worldline.pulse(p);
            wornTick(p, host, power);
        }

        void wornTick(EntityPlayer p, ItemStack host, double power) {}
    }

    /**
     * Hindsight (Rune of Before, Rune of Mending, Rune of Vigor, Aevitas, Octans), worn: a share of every blow taken
     * ({@code hindsightPerPower} a point, at most {@code hindsightCap}) is undone {@code hindsightDelay} ticks later,
     * healed back if the wearer still lives.
     */
    public static final class Hindsight extends SpacetimeSet {

        /** Self-tests: health given back. */
        public double healed;

        public static double share(double power) {
            return capped(UmvConfig.hindsightPerPower, power, UmvConfig.hindsightCap);
        }

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource source, float damage, double power) {
            final float heal = (float) (damage * share(power));
            if (heal > 1e-3) UmvEvents.later(p.worldObj, UmvConfig.hindsightDelay, () -> {
                if (p.isDead || p.getHealth() <= 0) return;
                p.heal(heal);
                healed += heal;
            });
            return damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(trSet("hindsight.tip", pct(share(power)), Math.round(UmvConfig.hindsightDelay / 20.0)));
        }
    }

    /**
     * Foresight (Rune of After, Rune of Sight, Focal Lens, Discidia, Lucerna), worn: night vision, and whatever strikes
     * the wearer takes a share of the blow back first ({@code foresightPerPower} a point, at most
     * {@code foresightCap}; never players).
     */
    public static final class Foresight extends SpacetimeSet {

        /** Self-tests: damage sent back. */
        public double reflected;

        public static double share(double power) {
            return capped(UmvConfig.foresightPerPower, power, UmvConfig.foresightCap);
        }

        @Override
        void wornTick(EntityPlayer p, ItemStack host, double power) {
            p.addPotionEffect(new PotionEffect(Potion.nightVision.id, 300, 0, true));
        }

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource source, float damage, double power) {
            Entity a = source.getEntity();
            if (damage > 0 && a instanceof EntityLivingBase l && a != p && !(a instanceof EntityPlayer) && !l.isDead) {
                final float back = (float) (damage * share(power));
                SocketEvents.quietly(() -> l.attackEntityFrom(DamageSource.causeThornsDamage(p), back));
                reflected += back;
            }
            return damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(trSet("foresight.tip", pct(share(power))));
        }
    }

    /**
     * Interval (Winding Gears, Rocket Booster, Rune of Haste, Horologium, Vicio), worn: Speed and Haste at the
     * configured levels (renewed each second, so they never stack higher), for {@code intervalEmber} ember a second
     * from the ember the wearer carries (jars, cartridges). Without ember it does nothing.
     */
    public static final class Interval extends SpacetimeSet {

        /** Self-tests: seconds paid for, and seconds without ember. */
        public int paid, starved;

        @Override
        void wornTick(EntityPlayer p, ItemStack host, double power) {
            if (!EmberItems.take(p, UmvConfig.intervalEmber, false)) {
                starved++;
                return;
            }
            paid++;
            p.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 30, UmvConfig.intervalSpeed, true));
            p.addPotionEffect(new PotionEffect(Potion.digSpeed.id, 30, UmvConfig.intervalHaste, true));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                trSet(
                    "interval.tip",
                    UmvConfig.intervalSpeed + 1,
                    UmvConfig.intervalHaste + 1,
                    Math.round(UmvConfig.intervalEmber)));
        }
    }

    /**
     * Continuum (Rune of Aeon, Rune of Stillness, Eldritch Insignia, Ulteria, Alcara), worn: the wearer's own time runs
     * clean, so Wither and Poison wear off each second, and fire and lava hurt {@code continuumFireCut} less.
     */
    public static final class Continuum extends SpacetimeSet {

        /** Self-tests: effects cleared. */
        public int cleared;

        @Override
        void wornTick(EntityPlayer p, ItemStack host, double power) {
            for (Potion po : new Potion[] { Potion.wither, Potion.poison }) if (p.isPotionActive(po)) {
                p.removePotionEffect(po.id);
                cleared++;
            }
        }

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource source, float damage, double power) {
            return source.isFireDamage() ? (float) (damage * (1 - UmvConfig.continuumFireCut)) : damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(trSet("continuum.tip", pct(UmvConfig.continuumFireCut)));
        }
    }

    /**
     * Worldline, the set of sets: when the four Spacetime armour pieces are worn and each holds one of the four
     * Spacetime sets (all four awake at once), every blow taken is {@code worldlineCut} lighter (once a blow, however
     * the pieces are arranged) and the wearer keeps Regeneration at {@code worldlineRegen}. Capped: it adds nothing to
     * the sets' own caps.
     */
    public static final class Worldline {

        private Worldline() {}

        private static final Map<EntityPlayer, Long> LAST = new WeakHashMap<>();
        /** Self-tests: blows cut, pulses given. */
        public static int cut, pulses;
        /**
         * Other armour that counts as Spacetime armour here (1.7.1: Forgecraft's forged armour plated in SpaceTime
         * Astralite).
         */
        public static final java.util.List<java.util.function.Predicate<ItemStack>> COUNTS_AS = new java.util.concurrent.CopyOnWriteArrayList<>();

        /** Spacetime armour, or a piece that counts as it. */
        public static boolean isSpacetime(ItemStack s) {
            if (s == null) return false;
            if (s.getItem() instanceof ItemSpacetimeArmor) return true;
            for (java.util.function.Predicate<ItemStack> p : COUNTS_AS) if (p.test(s)) return true;
            return false;
        }

        /** Which of the four Spacetime sets are awake in the player's worn Spacetime pieces (bits 0-3). */
        public static int awake(EntityPlayer p) {
            int mask = 0;
            for (ItemStack s : p.inventory.armorInventory) {
                if (!isSpacetime(s) || !SocketHosts.hasHeat(s)) continue;
                for (SocketHosts.Active a : SocketHosts.effects(s)) {
                    int i = a.set == null ? -1 : UmvContent.setIndex(a.set);
                    if (i >= 0) mask |= 1 << i;
                }
            }
            return mask;
        }

        /** All four worn pieces are Spacetime armour and all four sets are awake in them. */
        public static boolean active(EntityPlayer p) {
            for (ItemStack s : p.inventory.armorInventory) if (!isSpacetime(s)) return false;
            return awake(p) == (1 << UmvContent.SET_TYPES.length) - 1;
        }

        /** A blow taken, as Worldline leaves it. */
        public static float cut(float damage) {
            cut++;
            return (float) (damage * (1 - Math.max(0, Math.min(1, UmvConfig.worldlineCut))));
        }

        /** Once a second at most per player (the sets' ticks call it): Regeneration while Worldline is awake. */
        public static boolean pulse(EntityPlayer p) {
            long now = p.worldObj.getTotalWorldTime();
            Long l = LAST.get(p);
            if (l != null && now - l < 20) return false;
            LAST.put(p, now);
            if (!active(p)) return false;
            p.addPotionEffect(new PotionEffect(Potion.regeneration.id, 60, UmvConfig.worldlineRegen, true));
            pulses++;
            return true;
        }

        /** Forgets when the player was last pulsed (self-tests). */
        public static void reset(EntityPlayer p) {
            LAST.remove(p);
        }
    }

    // ---------------------------------------------------------------- forged-tool trait

    /**
     * Starborn (SpaceTime Astralite parts): born between the stars, the tool digs faster under the stars:
     * {@code starbornPerPower} a point of power (at most {@code starbornCap}) under an open night sky or where there is
     * no sky at all (the End, the void between worlds), and {@code starbornDayShare} of that under an open day sky.
     * Nothing under a roof, nothing in the Nether. Costs nothing: it uses only the sky.
     */
    public static final class Starborn implements SocketEffect {

        /** 0..1: how starry the player's place is. */
        public static double sky(EntityPlayer p) {
            World w = p == null ? null : p.worldObj;
            if (w == null) return 0;
            if (w.provider.hasNoSky) return w.provider.isHellWorld ? 0 : 1;
            return Math.max(TraitEffects.night(p), UmvConfig.starbornDayShare * TraitEffects.day(p));
        }

        public static double mining(double power) {
            return capped(UmvConfig.starbornPerPower, power, UmvConfig.starbornCap);
        }

        @Override
        public float breakSpeed(EntityPlayer player, ItemStack host, Block block, int meta, float speed, double power) {
            double s = sky(player);
            return s <= 0 ? speed : (float) (speed * (1 + mining(power) * s));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                "  " + StatCollector.translateToLocalFormatted(
                    "valiermagic.tool_trait.embers.starborn.tip",
                    pct(mining(power)),
                    pct(mining(power) * UmvConfig.starbornDayShare)));
        }
    }
}
