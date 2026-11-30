package com.valier.magic.confluence.alchemy;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;

import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.socket.SocketEffect;

/**
 * Embers' ember-picked infusions (two salts of one ember aspect), all from HV:
 * <ul>
 * <li>gear: Iron, Sturdy (armour takes 5% less damage a power, at most 30%); Copper, Conductive (mines 10% faster a
 * power); Lead, Heavy (8% more damage a power); Silver, Hallowed (25% more damage to the undead a power); Dawnstone,
 * Kindling (the forged trait: a chance to smelt what it mines);</li>
 * <li>self: Dawnstone, Emberblood (no fire or lava damage); Iron, Ironskin (8% less damage of every kind).</li>
 * </ul>
 * Sorcery adds its star-picked ones (a star salt and an ember salt) through {@link Infusions}.
 */
public final class EmbersInfusions {

    private EmbersInfusions() {}

    public static final String STURDY = "confluence.sturdy", CONDUCTIVE = "confluence.conductive",
        HEAVY = "confluence.heavy", HALLOWED = "confluence.hallowed", EMBERBLOOD = "confluence.emberblood",
        IRONSKIN = "confluence.ironskin";

    /** init. */
    public static void register() {
        ToolTraits.register(STURDY, new SocketEffect() {

            @Override
            public float defend(EntityPlayer p, ItemStack host, DamageSource src, float damage, double power) {
                return damage * (float) (1 - Math.min(0.3, 0.05 * power));
            }
        });
        ToolTraits.register(CONDUCTIVE, new SocketEffect() {

            @Override
            public float breakSpeed(EntityPlayer p, ItemStack host, Block b, int meta, float speed, double power) {
                return speed * (float) (1 + 0.1 * power);
            }
        });
        ToolTraits.register(HEAVY, new SocketEffect() {

            @Override
            public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
                return damage * (float) (1 + 0.08 * power);
            }
        });
        ToolTraits.register(HALLOWED, new SocketEffect() {

            @Override
            public float attack(EntityPlayer p, ItemStack host, EntityLivingBase target, float damage, double power) {
                return target.isEntityUndead() ? damage * (float) (1 + 0.25 * power) : damage;
            }
        });
        Infusions.gear(STURDY, Aspect.IRON, Aspect.IRON, 3);
        Infusions.gear(CONDUCTIVE, Aspect.COPPER, Aspect.COPPER, 3);
        Infusions.gear(HEAVY, Aspect.LEAD, Aspect.LEAD, 3);
        Infusions.gear(HALLOWED, Aspect.SILVER, Aspect.SILVER, 3);
        Infusions.gear(com.valier.magic.embers.forged.TraitEffects.KINDLING, Aspect.DAWNSTONE, Aspect.DAWNSTONE, 3);
        Infusions.self(EMBERBLOOD, Aspect.DAWNSTONE, Aspect.DAWNSTONE, 3, new Infusions.SelfEffect() {

            @Override
            public float hurt(EntityPlayer p, DamageSource source, float damage) {
                return source.isFireDamage() ? 0 : damage;
            }

            @Override
            public void tick(EntityPlayer p) {
                if (p.isBurning()) p.extinguish();
            }
        });
        Infusions.self(IRONSKIN, Aspect.IRON, Aspect.IRON, 3, new Infusions.SelfEffect() {

            @Override
            public float hurt(EntityPlayer p, DamageSource source, float damage) {
                return source.isUnblockable() ? damage : damage * 0.92f;
            }
        });
    }
}
