package com.valier.magic.embers.uiv;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.energy.ember.IEmberItem;
import com.valier.magic.socket.SocketBoosts;
import com.valier.magic.socket.SocketCooldowns;
import com.valier.magic.socket.SocketEffect;
import com.valier.magic.socket.SocketHosts;

/**
 * The UIV socket effects: the transcendent runes (Stillfall, Kindling), the UIV augments (Lattice Link, Chrono Charm)
 * and Transcendent Sunsteel's forged-tool trait (timeless). At UIV a socketable's power is near 1.6^11 = 176 (times
 * grade and host), so every effect is capped well below what that power would give unchecked; the ones that make a
 * player faster cost ember, and none stands in for a GT machine.
 */
public final class UivEffects {

    private UivEffects() {}

    static String tr(String key, Object... args) {
        return "  " + StatCollector.translateToLocalFormatted("valiermagic.embers.uiv." + key, args);
    }

    static String pct(double f) {
        return String.valueOf(Math.round(f * 100));
    }

    // ---------------------------------------------------------------- transcendent runes

    /**
     * Rune of Stillfall: time stands nearly still round what its host strikes. A blow slows the target (Slowness, one
     * level per {@code 1 / stillfallPerPower} power, at most {@code stillfallMaxLevel}, for {@code stillfallTicks}),
     * and the first blow after {@code stillfallRootCooldown} ticks (Aeon shortens it) roots it for
     * {@code stillfallRootTicks} (Slowness VI). Never players. Worn, it turns aside a share of every projectile's
     * damage ({@code stillfallPerPower} x 0.1 a point, at most {@code stillfallProjectileCap}).
     */
    public static final class Stillfall implements SocketEffect {

        private final Map<EntityPlayer, Long> lastRoot = new WeakHashMap<>();
        /** Self-tests: targets slowed and rooted. */
        public int slowed, rooted;

        public static int level(double power) {
            return (int) Math
                .max(0, Math.min(UivConfig.stillfallMaxLevel, Math.floor(UivConfig.stillfallPerPower * power)));
        }

        public static double deflect(double power) {
            return Math.min(UivConfig.stillfallProjectileCap, Math.max(0, UivConfig.stillfallPerPower * 0.1 * power));
        }

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
            if (target instanceof EntityPlayer || target == p || UivConfig.stillfallTicks <= 0) return damage;
            target.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, UivConfig.stillfallTicks, level(power)));
            slowed++;
            if (UivConfig.stillfallRootTicks > 0) {
                long now = p.worldObj.getTotalWorldTime();
                Long l = lastRoot.get(p);
                if (l == null || now - l >= SocketCooldowns.scaled(host, UivConfig.stillfallRootCooldown)) {
                    lastRoot.put(p, now);
                    target.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, UivConfig.stillfallRootTicks, 5));
                    rooted++;
                }
            }
            return damage;
        }

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource source, float damage, double power) {
            return source.isProjectile() ? (float) (damage * (1 - deflect(power))) : damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                tr(
                    "rune.stillfall.effect",
                    level(power) + 1,
                    UivConfig.stillfallRootCooldown / 20,
                    pct(deflect(power))));
        }
    }

    /**
     * Rune of Kindling: kept lit, it raises the power of every other effect on its host by {@code kindlingPerPower} a
     * point of its power, at most {@code kindlingCap} however many (the core's {@link SocketBoosts}). It stays lit by
     * burning {@code kindlingEmber} ember a second from the player's ember jars while its host is held or worn; out of
     * ember, its heat lasts {@code kindlingSeconds} more seconds. Its heat is kept in the host ({@code Kindle} in the
     * sockets' NBT).
     */
    public static final class Kindling implements SocketEffect, SocketBoosts.Amplifier {

        public static final String HEAT = "Kindle";
        /** Self-tests: ember burnt. */
        public double burnt;

        public static double bonus(double power) {
            return Math.min(UivConfig.kindlingCap, Math.max(0, UivConfig.kindlingPerPower * power));
        }

        public static int heat(ItemStack host) {
            NBTTagCompound t = SocketHosts.tag(host);
            return t == null ? 0 : t.getInteger(HEAT);
        }

        static void setHeat(ItemStack host, int v) {
            NBTTagCompound t = SocketHosts.tag(host);
            if (t != null && t.getInteger(HEAT) != v) t.setInteger(HEAT, Math.max(0, v));
        }

        @Override
        public double powerFactor(ItemStack host, double power) {
            return heat(host) > 0 ? 1 + bonus(power) : 1;
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            if (UivConfig.kindlingEmber <= 0 || EmberItems.take(p, UivConfig.kindlingEmber, false)) {
                if (!p.capabilities.isCreativeMode) burnt += Math.max(0, UivConfig.kindlingEmber);
                setHeat(host, UivConfig.kindlingSeconds);
            } else setHeat(host, heat(host) - 1);
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                tr(
                    heat(host) > 0 ? "rune.kindling.lit" : "rune.kindling.out",
                    pct(bonus(power)),
                    Math.round(UivConfig.kindlingEmber)));
        }
    }

    // ---------------------------------------------------------------- UIV augments

    /**
     * Lattice Link (augment, held or worn): once a second, fills the ember jars in the player's inventory from their
     * Ember Lattice (their GT team's), {@code latticeLinkPerPower} ember a point of power, at most
     * {@code latticeLinkRate} a second. The lattice's own loss was paid on the way in.
     */
    public static final class LatticeLink implements SocketEffect {

        /** Self-tests: ember moved. */
        public double moved;

        public static double rate(double power) {
            return Math.min(UivConfig.linkRate, Math.max(0, UivConfig.linkPerPower * power));
        }

        /** Moves up to {@code rate(power)} from the player's pool into their jars; returns what moved. */
        public double pull(EntityPlayer p, double power) {
            LatticeData d = LatticeData.get();
            UUID key = LatticeData.poolKey(p.getUniqueID());
            if (d == null || key == null) return 0;
            double want = rate(power), room = 0;
            for (ItemStack s : p.inventory.mainInventory)
                if (s != null && s.getItem() instanceof IEmberItem e) room += e.addEmber(s, Double.MAX_VALUE, true);
            want = Math.min(want, room);
            if (want <= 1e-9) return 0;
            double got = d.draw(key, want), left = got;
            for (ItemStack s : p.inventory.mainInventory) {
                if (left <= 1e-9) break;
                if (s != null && s.getItem() instanceof IEmberItem e) left -= e.addEmber(s, left, false);
            }
            if (left > 1e-9) d.refund(key, left); // nothing took it after all (never more than the room seen)
            if (got > 0) for (TileLatticeNode n : d.takeWaiters(key, false)) n.wakeFromPool();
            moved += got - Math.max(0, left);
            return got - Math.max(0, left);
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            pull(p, power);
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("augment.lattice_link.effect", Math.round(rate(power))));
        }
    }

    /**
     * Chrono Charm (augment, weapons): a target struck is caught out of time, so its guard after a blow (10 ticks in
     * which further blows do nothing) is cut by {@code chronoCharmPerPower} ticks a point of power, at most
     * {@code chronoCharmMaxCut} ticks; each such blow costs {@code chronoCharmEmber} ember from the player's jars, and
     * without it the charm does nothing.
     */
    public static final class ChronoCharm implements SocketEffect {

        /** Self-tests: blows quickened. */
        public int quickened;

        public static int cut(double power) {
            return (int) Math.max(0, Math.min(UivConfig.charmMaxCut, Math.floor(UivConfig.charmPerPower * power)));
        }

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
            int c = cut(power);
            if (c <= 0 || target instanceof EntityPlayer) return damage;
            if (!EmberItems.take(p, UivConfig.charmEmber, false)) return damage;
            // the blow sets the guard to its full length just before this hook; take ticks off it (never lengthen it)
            target.hurtResistantTime = Math.max(0, Math.min(target.hurtResistantTime, target.maxHurtResistantTime - c));
            quickened++;
            return damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("augment.chrono_charm.effect", cut(power), Math.round(UivConfig.charmEmber)));
        }
    }

    // ---------------------------------------------------------------- forged-tool trait

    /**
     * Timeless (Transcendent Sunsteel parts): the tool barely ages. It spends {@code timelessPerPower} less of each use
     * a point of the trait's power, at most {@code timelessCap} ({@link ForgedTools.WearSaver}: the share left over is
     * carried, so a tool at the cap spends exactly every other use). Costs nothing: the alloy is out of time.
     */
    public static final class Timeless implements SocketEffect, ForgedTools.WearSaver {

        public static double share(double power) {
            return Math.min(UivConfig.timelessCap, Math.max(0, UivConfig.timelessPerPower * power));
        }

        @Override
        public double wearSaved(ItemStack tool, double power) {
            return share(power);
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                "  " + StatCollector
                    .translateToLocalFormatted("valiermagic.tool_trait.embers.timeless.tip", pct(share(power))));
        }
    }
}
