package com.valier.magic.embers.uev;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.socket.SocketCooldowns;
import com.valier.magic.socket.SocketEffect;
import com.valier.magic.socket.SocketHosts;

/**
 * The UEV socket effects: the infinity runes (Genesis, Ending), two UEV augments (Flame Shield, Explosion Charm), the
 * Genesis Cycle set and two forged-tool traits (Starforged Infinity's starforged, the Grandhammer's reach). At UEV a
 * socketable's power is near 1.6^10 = 110 (times grade and host), so every effect is capped well below what that power
 * would give unchecked; whatever mends or shields costs ember from carried jars, and none stands in for a GT machine.
 */
public final class UevEffects {

    private UevEffects() {}

    static String tr(String key, Object... args) {
        return "  " + StatCollector.translateToLocalFormatted("valiermagic.embers.uev." + key, args);
    }

    static String pct(double f) {
        return String.valueOf(Math.round(f * 100));
    }

    static double capped(double perPower, double power, double cap) {
        return Math.min(cap, Math.max(0, perPower * power));
    }

    /** Only one shield of a kind acts on a player's blow each tick (several pieces never multiply it). */
    static boolean firstThisTick(Map<EntityPlayer, Long> last, EntityPlayer p) {
        long now = p.worldObj.getTotalWorldTime();
        Long l = last.get(p);
        if (l != null && l == now) return false;
        last.put(p, now);
        return true;
    }

    /** Ember for {@code units} at {@code each}, as many units as the carried jars pay for (all, for creative). */
    static int payUnits(EntityPlayer p, int units, double each) {
        if (units <= 0) return 0;
        if (each <= 0) return units;
        if (!EmberItems.take(p, units * each, true))
            units = (int) Math.min(units, Math.floor(EmberItems.available(p) / each + 1e-9));
        if (units <= 0 || !EmberItems.take(p, units * each, false)) return 0;
        return units;
    }

    // ---------------------------------------------------------------- infinity runes

    /**
     * Rune of Genesis: the host slowly mends itself and regrows heat. Every {@code genesisInterval} seconds (in the
     * hand or worn) it mends {@code genesisRepairPerPower} durability a second for each point of power (at most
     * {@code genesisRepairCap} a second; forged tools' uses too, not while broken) and regrows heat toward the next
     * tempering ({@code genesisHeatPerPower}, at most {@code genesisHeatCap} a second; the socketed items gain no
     * growth
     * from it). Each point mended costs {@code genesisEmberPerPoint} and each heat {@code genesisEmberPerHeat} ember
     * from
     * carried jars; without ember it does nothing.
     */
    public static final class Genesis implements SocketEffect {

        /** Self-tests: durability mended, heat regrown. */
        public double mended, regrown;

        public static double repairRate(double power) {
            return capped(UevConfig.genesisRepairPerPower, power, UevConfig.genesisRepairCap);
        }

        public static double heatRate(double power) {
            return capped(UevConfig.genesisHeatPerPower, power, UevConfig.genesisHeatCap);
        }

        /** Damage the host carries (forged tools: their uses; not a broken one), 0 if it can't be mended. */
        static int damageOf(ItemStack host) {
            if (ForgedTools.isTool(host)) return ForgedTools.isBroken(host) ? 0 : ForgedTools.damage(host);
            return host.isItemStackDamageable() ? host.getItemDamage() : 0;
        }

        static void setDamage(ItemStack host, int v) {
            if (ForgedTools.isTool(host)) {
                NBTTagCompound t = ForgedTools.tag(host);
                if (t != null) t.setInteger(ForgedTools.DAMAGE, Math.max(0, v));
            } else host.setItemDamage(Math.max(0, v));
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            int every = Math.max(1, UevConfig.genesisInterval);
            if ((p.worldObj.getTotalWorldTime() / 20) % every != 0) return;
            mend(p, host, power, every);
        }

        /** {@code seconds} worth of mending at once; returns {durability mended, heat regrown}. */
        public int[] mend(EntityPlayer p, ItemStack host, double power, int seconds) {
            int fix = Math.min(damageOf(host), (int) Math.floor(repairRate(power) * seconds + 1e-9));
            fix = payUnits(p, fix, UevConfig.genesisEmberPerPoint);
            if (fix > 0) {
                setDamage(host, damageOf(host) - fix);
                mended += fix;
            }
            int heat = 0;
            NBTTagCompound t = SocketHosts.tag(host);
            if (t != null) {
                int lv = t.getInteger(SocketHosts.LEVEL);
                if (lv < SocketHosts.maxSlots(host)) {
                    int room = SocketHosts.heatToTemper(lv) - t.getInteger(SocketHosts.HEAT);
                    heat = Math.min(room, (int) Math.floor(heatRate(power) * seconds + 1e-9));
                    heat = payUnits(p, heat, UevConfig.genesisEmberPerHeat);
                    if (heat > 0) {
                        t.setInteger(SocketHosts.HEAT, t.getInteger(SocketHosts.HEAT) + heat);
                        regrown += heat;
                    }
                }
            }
            return new int[] { fix, heat };
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                tr(
                    "rune.genesis.effect",
                    String.format("%.1f", repairRate(power)),
                    String.format("%.1f", heatRate(power)),
                    Math.round(UevConfig.genesisEmberPerPoint)));
        }
    }

    /**
     * Rune of Ending: a capped execute. A blow on a target below {@code endingThreshold} of its health lands harder
     * ({@code endingPerPower} a point, at most {@code endingCap}, and never more than {@code endingMaxExtra} extra
     * points); against bosses only {@code endingBossShare} of the bonus.
     */
    public static final class Ending implements SocketEffect {

        /** Self-tests: blows strengthened. */
        public int executed;

        public static double bonus(double power) {
            return capped(UevConfig.endingPerPower, power, UevConfig.endingCap);
        }

        /** The blow on {@code target} with the execute added (unchanged above the threshold). */
        public static float execute(EntityLivingBase target, float damage, double power) {
            if (damage <= 0 || target.getMaxHealth() <= 0) return damage;
            if (target.getHealth() / target.getMaxHealth() > UevConfig.endingThreshold) return damage;
            double b = bonus(power);
            if (target instanceof IBossDisplayData) b *= UevConfig.endingBossShare;
            return (float) (damage + Math.min(UevConfig.endingMaxExtra, damage * b));
        }

        @Override
        public float attack(EntityPlayer player, ItemStack host, EntityLivingBase target, float damage, double power) {
            float d = execute(target, damage, power);
            if (d > damage) executed++;
            return d;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("rune.ending.effect", pct(bonus(power)), pct(UevConfig.endingThreshold)));
        }
    }

    // ---------------------------------------------------------------- UEV augments

    /**
     * Flame Shield (armour): a share of each blow taken ({@code flameShieldPerPower} a point, at most
     * {@code flameShieldCap}) is paid in ember instead, {@code flameShieldEmberPerPoint} a point of damage from carried
     * jars; without the ember it lets the blow through. One shield a blow, however many pieces carry one; never for
     * blows nothing can stop (the void, starving).
     */
    public static final class FlameShield implements SocketEffect {

        private final Map<EntityPlayer, Long> last = new WeakHashMap<>();
        /** Self-tests: damage paid for with ember. */
        public double absorbed;

        public static double share(double power) {
            return capped(UevConfig.flameShieldPerPower, power, UevConfig.flameShieldCap);
        }

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource source, float damage, double power) {
            if (damage <= 0 || source.isUnblockable()) return damage;
            double take = damage * share(power);
            if (take <= 1e-6 || !firstThisTick(last, p)) return damage;
            if (!EmberItems.take(p, take * UevConfig.flameShieldEmberPerPoint, false)) return damage;
            absorbed += take;
            return (float) (damage - take);
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("flame_shield.effect", pct(share(power)), Math.round(UevConfig.flameShieldEmberPerPoint)));
        }
    }

    /**
     * Explosion Charm (armour): blasts and projectiles hurt less ({@code charmPerPower} a point, at most
     * {@code explosionCharmCap}). One charm a blow, however many pieces carry one.
     */
    public static final class ExplosionCharm implements SocketEffect {

        private final Map<EntityPlayer, Long> last = new WeakHashMap<>();

        public static double cut(double power) {
            return capped(UevConfig.charmPerPower, power, UevConfig.charmCap);
        }

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource source, float damage, double power) {
            if (damage <= 0 || !(source.isExplosion() || source.isProjectile()) || !firstThisTick(last, p))
                return damage;
            return (float) (damage * (1 - cut(power)));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("explosion_charm.effect", pct(cut(power))));
        }
    }

    // ---------------------------------------------------------------- the Genesis Cycle set

    /**
     * Genesis Cycle (Rune of Genesis, Rune of Ending, Flame Shield, Aevitas, Evorsio): a blow that fells a monster
     * gives
     * the wielder health back ({@code cyclePerPower} a point, at most {@code cycleHealCap}), once every
     * {@code cycleCooldown} ticks (the Rune of Aeon shortens it).
     */
    public static final class GenesisCycle implements SocketEffect {

        private final Map<EntityPlayer, Long> last = new WeakHashMap<>();
        /** Self-tests: health given back. */
        public double healed;

        public static double heal(double power) {
            return capped(UevConfig.cyclePerPower, power, UevConfig.cycleHealCap);
        }

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
            if (!(target instanceof IMob) || damage < target.getHealth()) return damage;
            long now = p.worldObj.getTotalWorldTime();
            Long l = last.get(p);
            if (l != null && now - l < SocketCooldowns.scaled(host, UevConfig.cycleCooldown)) return damage;
            last.put(p, now);
            float h = (float) heal(power);
            if (h > 0) {
                p.heal(h);
                healed += h;
            }
            return damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                "  " + StatCollector.translateToLocalFormatted(
                    "valiermagic.socket.set.embers.genesis_cycle.tip",
                    String.format("%.1f", heal(power)),
                    UevConfig.cycleCooldown / 20.0));
        }
    }

    // ---------------------------------------------------------------- forged-tool traits

    /**
     * Starforged (Starforged Infinity parts): unhindered. The tool gives back the mining speed a player loses in the
     * air
     * or under water (without Aqua Affinity), up to {@code starforgedRestore} times ({@code starforgedPerPower} a
     * point;
     * 5 is all of it, never faster than on the ground), and hits harder ({@code starforgedDamagePerPower}, at most
     * {@code starforgedDamageCap}). Costs nothing: it only takes away a hindrance.
     */
    public static final class Starforged implements SocketEffect {

        public static double restore(double power) {
            return Math.max(1, Math.min(UevConfig.starforgedRestore, 1 + UevConfig.starforgedPerPower * power));
        }

        public static double damage(double power) {
            return capped(UevConfig.starforgedDamagePerPower, power, UevConfig.starforgedDamageCap);
        }

        @Override
        public float breakSpeed(EntityPlayer player, ItemStack host, Block block, int meta, float speed, double power) {
            double r = restore(power), f = 1;
            if (!player.onGround) f *= r;
            if (player.isInsideOfMaterial(Material.water) && !EnchantmentHelper.getAquaAffinityModifier(player)) f *= r;
            return f <= 1 ? speed : (float) (speed * f);
        }

        @Override
        public float attack(EntityPlayer player, ItemStack host, EntityLivingBase target, float damage, double power) {
            return (float) (damage * (1 + damage(power)));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                "  " + StatCollector.translateToLocalFormatted(
                    "valiermagic.tool_trait.embers.starforged.tip",
                    String.format("%.1f", restore(power)),
                    pct(damage(power))));
        }
    }

    /**
     * Reach (the Grandhammer of the Confluence's head): the hammer also breaks the outer ring of the 5x5 around the
     * block hit, at most {@code grandhammerRing} blocks ({@code reachPerPower} a point), each paid with
     * {@code grandhammerEmber} ember from carried jars ({@link UevForged#breakRing}).
     */
    public static final class Reach implements SocketEffect {

        public static int ring(double power) {
            return (int) Math.max(0, Math.min(UevConfig.grandhammerRing, Math.floor(UevConfig.reachPerPower * power)));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                "  " + StatCollector.translateToLocalFormatted(
                    "valiermagic.tool_trait.embers.confluence_reach.tip",
                    ring(power),
                    Math.round(UevConfig.grandhammerEmber)));
        }
    }
}
