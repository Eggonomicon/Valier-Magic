package com.valier.magic.embers.hybrid;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.StatCollector;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.socket.SocketEffect;

/** The socket effects of the batch-1 hybrids: the Kindled Crystal, the steel runes and the Hearthfire set. */
public final class HybridEffects {

    private HybridEffects() {}

    /** Kindled Crystal: more heat from use (1 + 0.15 x power) and burning hits (0.3 x power more damage). */
    public static final class Kindled implements SocketEffect {

        @Override
        public double heatMultiplier(ItemStack host, double power) {
            return 1 + 0.15 * power;
        }

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
            if (target.isImmuneToFire()) return damage;
            target.setFire((int) (1 + power));
            return damage + (float) (0.3 * power);
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                "  " + StatCollector.translateToLocalFormatted(
                    "valiermagic.embers.kindled_crystal.effect",
                    Math.round(15 * power),
                    String.format("%.1f", 0.3 * power)));
        }
    }

    /** Hearthfire (Superheater + Kindled Crystal): heat from use x1.5. */
    public static final class Hearthfire implements SocketEffect {

        @Override
        public double heatMultiplier(ItemStack host, double power) {
            return 1.5;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add("  " + StatCollector.translateToLocal("valiermagic.socket.set.embers.hearthfire.tip"));
        }
    }

    /** Rune of Mending: each use has a 8% x power chance to mend one point of the host's wear. */
    public static final class Mending implements SocketEffect {

        static void mend(EntityPlayer p, ItemStack host, double power) {
            if (host.isItemStackDamageable() && host.getItemDamage() > 0 && p.worldObj.rand.nextDouble() < 0.08 * power)
                host.setItemDamage(host.getItemDamage() - 1);
        }

        @Override
        public void harvest(EntityPlayer p, ItemStack host, BlockEvent.HarvestDropsEvent e, double power) {
            mend(p, host, power);
        }

        @Override
        public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
            mend(p, host, power);
            return damage;
        }

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource source, float damage, double power) {
            mend(p, host, power);
            return damage;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                "  " + StatCollector.translateToLocalFormatted(
                    "valiermagic.embers.rune.mending.effect",
                    Math.round(Math.min(100, 8 * power))));
        }
    }

    /** Rune of Haste: mining speed x (1 + 0.1 x power). Runs on both sides, as mining speed is worked out on both. */
    public static final class Haste implements SocketEffect {

        @Override
        public float breakSpeed(EntityPlayer p, ItemStack host, Block block, int meta, float speed, double power) {
            return (float) (speed * (1 + 0.1 * power));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                "  " + StatCollector
                    .translateToLocalFormatted("valiermagic.embers.rune.haste.effect", Math.round(10 * power)));
        }
    }

    /** Rune of Warding: damage taken x (1 - 4% x power), at most 40% less. */
    public static final class Warding implements SocketEffect {

        public static double reduction(double power) {
            return Math.min(0.4, 0.04 * power);
        }

        @Override
        public float defend(EntityPlayer p, ItemStack host, DamageSource source, float damage, double power) {
            if (source.isUnblockable()) return damage;
            return (float) (damage * (1 - reduction(power)));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                "  " + StatCollector.translateToLocalFormatted(
                    "valiermagic.embers.rune.warding.effect",
                    Math.round(100 * reduction(power))));
        }
    }
}
