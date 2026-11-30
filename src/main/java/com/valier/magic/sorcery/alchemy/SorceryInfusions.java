package com.valier.magic.sorcery.alchemy;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;

import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.alchemy.Infusions;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.socket.SocketEffect;

/**
 * Sorcery's star-picked infusions (1.2), written at a circle by Embers' Infusion Working: a star salt and an ember salt
 * on the plinths, HV heartstone and up.
 * <ul>
 * <li>Gear: <b>Keen</b> (Discidia + Iron: 10% more damage a power), <b>Swift Dig</b> (Evorsio + Dawnstone: 15% faster
 * mining a power), <b>Bulwark</b> (Armara + Lead: arrows and bolts hit 10% softer a power, at most half; other blows
 * 4%, at most a fifth), <b>Mending</b> (Aevitas + Silver: held or worn, it mends a point every few seconds, faster with
 * power).</li>
 * <li>Self: <b>Starlit Eyes</b> (Lucerna + Silver: night vision), <b>Fleetfoot</b> (Vicio + Copper: swiftness),
 * <b>Starward</b> (Armara + Iron: magic hurts 15% less).</li>
 * </ul>
 */
public final class SorceryInfusions {

    public static final String KEEN = "sorcery.keen", SWIFT_DIG = "sorcery.swift_dig", BULWARK = "sorcery.bulwark",
        MENDING = "sorcery.mending", STARLIT_EYES = "sorcery.starlit_eyes", FLEETFOOT = "sorcery.fleetfoot",
        STARWARD = "sorcery.starward";

    private SorceryInfusions() {}

    /** init (after Embers' Infusions framework exists). */
    public static void register() {
        ToolTraits.register(KEEN, new SocketEffect() {

            @Override
            public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
                return damage * (float) (1 + 0.1 * power);
            }
        });
        ToolTraits.register(SWIFT_DIG, new SocketEffect() {

            @Override
            public float breakSpeed(EntityPlayer p, ItemStack host, Block b, int meta, float speed, double power) {
                return speed * (float) (1 + 0.15 * power);
            }
        });
        ToolTraits.register(BULWARK, new SocketEffect() {

            @Override
            public float defend(EntityPlayer p, ItemStack host, DamageSource src, float damage, double power) {
                double cut = src.isProjectile() ? Math.min(0.5, 0.1 * power) : Math.min(0.2, 0.04 * power);
                return damage * (float) (1 - cut);
            }
        });
        ToolTraits.register(MENDING, new SocketEffect() {

            @Override
            public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
                if (host == null || !host.isItemStackDamageable() || host.getItemDamage() <= 0) return;
                int every = Math.max(20, (int) (200 / Math.max(1, power))); // ticks per point
                if (p.worldObj.getTotalWorldTime() % every < 20) host.setItemDamage(host.getItemDamage() - 1);
            }
        });
        Infusions.gear(KEEN, Aspect.DISCIDIA, Aspect.IRON, 3);
        Infusions.gear(SWIFT_DIG, Aspect.EVORSIO, Aspect.DAWNSTONE, 3);
        Infusions.gear(BULWARK, Aspect.ARMARA, Aspect.LEAD, 3);
        Infusions.gear(MENDING, Aspect.AEVITAS, Aspect.SILVER, 3);
        Infusions.self(STARLIT_EYES, Aspect.LUCERNA, Aspect.SILVER, 3, new Infusions.SelfEffect() {

            @Override
            public void tick(EntityPlayer p) {
                p.addPotionEffect(new PotionEffect(Potion.nightVision.id, 260, 0, true)); // over 10 s: no flicker
            }
        });
        Infusions.self(FLEETFOOT, Aspect.VICIO, Aspect.COPPER, 3, new Infusions.SelfEffect() {

            @Override
            public void tick(EntityPlayer p) {
                p.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 30, 0, true));
            }
        });
        Infusions.self(STARWARD, Aspect.ARMARA, Aspect.IRON, 3, new Infusions.SelfEffect() {

            @Override
            public float hurt(EntityPlayer p, DamageSource source, float damage) {
                return source.isMagicDamage() ? damage * 0.85f : damage;
            }
        });
    }
}
