package com.valier.magic.embers.zpm;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.embers.net.EmbersNet;
import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.socket.SocketEffect;
import com.valier.magic.socket.SocketEvents;

/**
 * ZPM socket effects and traits: the naquadah runes (Storm, Stillwater) and Nova alloy's trait. Every effect is capped;
 * the ones that add power cost ember from Mantle Jars. None puts a potion effect on the player.
 */
public final class ZpmEffects {

    private ZpmEffects() {}

    static String tr(String key, Object... args) {
        return "  " + StatCollector.translateToLocalFormatted("valiermagic.embers.zpm." + key, args);
    }

    // ---------------------------------------------------------------- Rune of Storm

    /**
     * Rune of Storm (held): a hit chains a small arc of ember, no lightning, to one other monster within 3 + power / 8
     * blocks of the creature hit (at most {@code stormMaxRadius}), for 2 + power / 4 damage (at most
     * {@code stormMaxDamage}), once every {@code stormCooldown} ticks, for {@code stormEmber} ember from Mantle Jars.
     * It never arcs to a player, and its own damage sets nothing off again.
     */
    public static final class Storm implements SocketEffect {

        private final Map<EntityPlayer, Long> last = Collections.synchronizedMap(new WeakHashMap<>());
        /** Self-tests: arcs struck. */
        public int arcs;

        public static double radius(double power) {
            return Math.min(ZpmConfig.stormMaxRadius, 3 + power / 8);
        }

        public static float damage(double power) {
            return (float) Math.min(ZpmConfig.stormMaxDamage, 2 + power / 4);
        }

        /** The nearest monster to {@code from} within the radius, other than it; null if none. */
        public static EntityLivingBase target(World w, EntityLivingBase from, double r) {
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(
                from.posX - r,
                from.posY - r,
                from.posZ - r,
                from.posX + r,
                from.posY + r,
                from.posZ + r);
            @SuppressWarnings("unchecked")
            List<EntityLiving> near = w.getEntitiesWithinAABB(EntityLiving.class, box);
            EntityLivingBase best = null;
            double bestD = r * r;
            for (EntityLiving e : near) {
                if (e == from || !(e instanceof IMob) || e.isDead || e.getHealth() <= 0) continue;
                double d = e.getDistanceSqToEntity(from);
                if (d <= bestD) {
                    bestD = d;
                    best = e;
                }
            }
            return best;
        }

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
            if (p.worldObj.isRemote || target == null) return damage;
            long now = p.worldObj.getTotalWorldTime();
            Long l = last.get(p);
            if (l != null && now - l < ZpmConfig.stormCooldown) return damage;
            EntityLivingBase next = target(p.worldObj, target, radius(power));
            if (next == null || next instanceof EntityPlayer) return damage;
            if (!EmberItems.take(p, ZpmConfig.stormEmber, false)) return damage;
            last.put(p, now);
            final float dmg = damage(power);
            SocketEvents.quietly(() -> next.attackEntityFrom(DamageSource.causeIndirectMagicDamage(p, p), dmg));
            arcs++;
            // a few glow puffs along the arc
            for (int i = 1; i <= 3; i++) {
                double f = i / 4.0;
                EmbersNet.fx(
                    p.worldObj,
                    1,
                    target.posX + (next.posX - target.posX) * f,
                    target.posY + target.height * 0.6 + (next.posY - target.posY) * f,
                    target.posZ + (next.posZ - target.posZ) * f);
            }
            p.worldObj.playSoundAtEntity(next, "random.fizz", 0.5f, 2.0f);
            return damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                tr(
                    "rune.storm.effect",
                    String.format("%.1f", damage(power)),
                    String.format("%.1f", radius(power)),
                    Math.round(ZpmConfig.stormEmber)));
        }
    }

    // ---------------------------------------------------------------- Rune of Stillwater

    /**
     * Rune of Stillwater (worn or held): breathing under water, full mining speed under water (the water and the
     * not-on-the-ground slowdowns lifted, never faster than on dry land: {@link ZpmEvents#breakSpeed}) and sinking no
     * faster than {@code stillwaterSink} (sneak to sink freely: {@link ZpmEvents#slowSink}). The breathing is this
     * tick; it only refills air the player is losing.
     */
    public static final class Stillwater implements SocketEffect {

        /** Self-tests: breaths given. */
        public int breaths;

        public static boolean underWater(EntityPlayer p) {
            return p.isInsideOfMaterial(Material.water);
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            if (!underWater(p) || p.getAir() >= 300) return;
            p.setAir(300);
            breaths++;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("rune.stillwater.effect"));
        }
    }

    // ---------------------------------------------------------------- Nova (Nova alloy's trait)

    /**
     * Nova (Nova alloy, ZPM): an ember-fed edge. While the player carries ember, mining is faster by 3% x power (at
     * most {@code novaMining}) and hits harder by 2% x power (at most {@code novaDamage}); each block broken and each
     * hit that gets the bonus costs {@code novaEmber} ember from Mantle Jars. Without ember it does nothing.
     */
    public static final class Nova implements SocketEffect {

        /** Whether each player had ember when last looked (once a second): breakSpeed runs every tick. */
        private final Map<EntityPlayer, long[]> seen = Collections.synchronizedMap(new WeakHashMap<>());
        /** Self-tests: ember paid, times. */
        public int paid;

        public static double mining(double power) {
            return Math.min(ZpmConfig.novaMining, 0.03 * power);
        }

        public static double damage(double power) {
            return Math.min(ZpmConfig.novaDamage, 0.02 * power);
        }

        boolean fed(EntityPlayer p) {
            long now = p.worldObj.getTotalWorldTime();
            long[] s = seen.get(p);
            if (s == null || now - s[0] >= 20 || now < s[0]) {
                s = new long[] { now, EmberItems.take(p, ZpmConfig.novaEmber, true) ? 1 : 0 };
                seen.put(p, s);
            }
            return s[1] == 1;
        }

        /** Forgets what was seen (a test emptied the jars). */
        public void forget(EntityPlayer p) {
            seen.remove(p);
        }

        @Override
        public float breakSpeed(EntityPlayer p, ItemStack host, Block block, int meta, float speed, double power) {
            return fed(p) ? (float) (speed * (1 + mining(power))) : speed;
        }

        @Override
        public void harvest(EntityPlayer p, ItemStack host, BlockEvent.HarvestDropsEvent e, double power) {
            if (EmberItems.take(p, ZpmConfig.novaEmber, false)) paid++;
            else forget(p);
        }

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
            if (!EmberItems.take(p, ZpmConfig.novaEmber, false)) {
                forget(p);
                return damage;
            }
            paid++;
            return (float) (damage * (1 + damage(power)));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                tr(
                    "nova.tip",
                    Math.round(100 * mining(power)),
                    Math.round(100 * damage(power)),
                    Math.round(ZpmConfig.novaEmber)));
        }
    }
}
