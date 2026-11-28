package com.valier.magic.embers.augment;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.StatCollector;

import com.valier.magic.socket.SocketEffect;
import com.valier.magic.socket.SocketEvents;

/**
 * Blasting Core (Embers): small blasts that hurt monsters, never blocks (so it is safe in claimed land and builds).
 * <ul>
 * <li>Weapon: a hit blasts monsters within 1.5 + 0.5 x power blocks of the target for 1 x power damage.</li>
 * <li>Armour: a monster that hurts the wearer is blown back, with 0.5 x power damage.</li>
 * </ul>
 * Players, pets and other animals are never hurt by it. (Embers' version also breaks blocks around a mined one; that
 * waits for a claim-aware area-mining helper in the core.)
 */
public final class BlastingCoreEffect implements SocketEffect {

    public static double radius(double power) {
        return Math.min(5.0, 1.5 + 0.5 * power);
    }

    public static float blastDamage(double power) {
        return (float) Math.min(20.0, power);
    }

    static DamageSource source(EntityPlayer p) {
        return new EntityDamageSource("valiermagic.blast", p).setExplosion();
    }

    @Override
    public float attack(EntityPlayer player, ItemStack host, EntityLivingBase target, float damage, double power) {
        double r = radius(power);
        float dmg = blastDamage(power);
        AxisAlignedBB box = target.boundingBox.expand(r, r / 2, r);
        @SuppressWarnings("unchecked")
        List<Entity> near = target.worldObj.getEntitiesWithinAABBExcludingEntity(target, box);
        SocketEvents.quietly(() -> {
            for (Entity e : near) if (e instanceof EntityLivingBase l && e instanceof IMob
                && l.isEntityAlive()
                && l.getDistanceSqToEntity(target) <= r * r) l.attackEntityFrom(source(player), dmg);
        });
        target.worldObj.playSoundAtEntity(target, "random.explode", 0.35f, 1.6f);
        return damage;
    }

    @Override
    public float defend(EntityPlayer player, ItemStack host, DamageSource source, float damage, double power) {
        if (!(source.getEntity() instanceof EntityLivingBase attacker) || !(attacker instanceof IMob)) return damage;
        double dx = attacker.posX - player.posX, dz = attacker.posZ - player.posZ;
        double len = Math.max(0.01, Math.sqrt(dx * dx + dz * dz));
        double push = 0.4 + 0.2 * Math.min(power, 5);
        attacker.addVelocity(dx / len * push, 0.25, dz / len * push);
        attacker.velocityChanged = true;
        float dmg = (float) Math.min(10.0, 0.5 * power);
        SocketEvents.quietly(() -> attacker.attackEntityFrom(source(player), dmg));
        player.worldObj.playSoundAtEntity(player, "random.explode", 0.25f, 1.8f);
        return damage;
    }

    @Override
    public void tooltip(ItemStack host, double power, List<String> lines) {
        lines.add(
            "  " + StatCollector.translateToLocalFormatted(
                "valiermagic.embers.augment.blasting_core.tip",
                String.format("%.1f", blastDamage(power)),
                String.format("%.1f", radius(power))));
    }
}
