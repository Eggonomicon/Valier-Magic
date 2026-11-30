package com.valier.magic.sorcery.gear;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;

import com.valier.magic.boon.Boons;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.gear.ConfluenceArmour;
import com.valier.magic.confluence.gear.ConfluenceGear;
import com.valier.magic.sorcery.alchemy.StarEffects;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * The sixteen constellation armour sets (1.3): four Confluence Plate pieces of one attunement wake its set, at the
 * level
 * Embers' armour works out (1 + the lowest piece's age / 3, one more for matching cores). Ticked once a second and on
 * damage taken by Embers' armour; the sets that act on blows dealt or monsters' notice have their own event here, which
 * looks at what the player wears ({@link ConfluenceArmour#worn}).
 * <p>
 * Lasting effects are short potions or Valier boons renewed each second (3 s), so they end soon after a piece comes
 * off.
 */
public final class StarSets {

    private StarSets() {}

    static final int RENEW = 60;

    public static void register() {
        set(Aspect.AEVITAS, new ConfluenceGear.SetEffect() {

            @Override
            public void tick(EntityPlayer p, int lv) {
                if (p.getHealth() < p.getMaxHealth() && (p.ticksExisted / 20) % Math.max(1, 5 - lv) == 0) p.heal(1F);
            }
        });
        set(Aspect.ARMARA, new ConfluenceGear.SetEffect() {

            @Override
            public float hurt(EntityPlayer p, DamageSource s, float d, int lv) {
                return s.isUnblockable() ? d : d * (float) (1 - Math.min(0.3, 0.08 * lv));
            }
        });
        set(Aspect.DISCIDIA, new ConfluenceGear.SetEffect() {}); // its blows: the event below
        set(Aspect.EVORSIO, new ConfluenceGear.SetEffect() {

            @Override
            public void tick(EntityPlayer p, int lv) {
                potion(p, Potion.digSpeed, Math.min(2, lv / 2));
            }
        });
        set(Aspect.VICIO, new ConfluenceGear.SetEffect() {

            @Override
            public void tick(EntityPlayer p, int lv) {
                potion(p, Potion.moveSpeed, Math.min(2, lv / 2));
            }
        });
        set(Aspect.LUCERNA, new ConfluenceGear.SetEffect() {

            @Override
            public void tick(EntityPlayer p, int lv) {
                p.addPotionEffect(new PotionEffect(Potion.nightVision.id, 260, 0, true)); // over 10 s: no flicker
                Boons.give(p, StarEffects.FOE_GLOW, 1, RENEW, false);
            }
        });
        set(Aspect.MINERALIS, boon(StarEffects.ORE_SENSE));
        set(Aspect.HOROLOGIUM, boon(StarEffects.QUICK_RESTS));
        set(Aspect.OCTANS, new ConfluenceGear.SetEffect() {

            @Override
            public void tick(EntityPlayer p, int lv) {
                potion(p, Potion.waterBreathing, 0);
                Boons.give(p, StarEffects.SWIFT_SWIM, Math.min(3, lv), RENEW, false);
            }
        });
        set(Aspect.BOOTES, boon(StarEffects.HERD_CALM));
        set(Aspect.FORNAX, new ConfluenceGear.SetEffect() {

            @Override
            public void tick(EntityPlayer p, int lv) {
                potion(p, Potion.fireResistance, 0);
            }

            @Override
            public float hurt(EntityPlayer p, DamageSource s, float d, int lv) {
                if (s.getEntity() instanceof EntityLivingBase a && a != p && a.isBurning() && StarTargets.foe(p, a))
                    StarTargets.harm(p, a, lv);
                return d;
            }
        });
        set(Aspect.PELOTRUM, boon(StarEffects.HEARTY));
        set(Aspect.GELU, new ConfluenceGear.SetEffect() {

            @Override
            public void tick(EntityPlayer p, int lv) {
                if (p.isPotionActive(Potion.moveSlowdown)) p.removePotionEffect(Potion.moveSlowdown.id);
            }

            @Override
            public float hurt(EntityPlayer p, DamageSource s, float d, int lv) {
                if (s.getEntity() instanceof EntityLivingBase a && a != p && StarTargets.foe(p, a))
                    a.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 40 + 20 * lv, Math.min(2, lv / 2)));
                return d;
            }
        });
        set(Aspect.ULTERIA, boon(StarEffects.LONG_REACH));
        set(Aspect.ALCARA, boon(StarEffects.QUIET_STEP));
        set(Aspect.VORUX, boon(StarEffects.CREATURE_SIGHT));
        MinecraftForge.EVENT_BUS.register(new Events());
    }

    private static void set(Aspect a, ConfluenceGear.SetEffect e) {
        ConfluenceGear.registerSet(a, e);
    }

    /** A set that keeps a boon going at its level (capped by the boon's highest). */
    private static ConfluenceGear.SetEffect boon(String id) {
        return new ConfluenceGear.SetEffect() {

            @Override
            public void tick(EntityPlayer p, int lv) {
                Boons.give(p, id, lv, RENEW, false);
            }
        };
    }

    static void potion(EntityPlayer p, Potion pot, int amp) {
        p.addPotionEffect(new PotionEffect(pot.id, RENEW, amp, true));
    }

    /** The star of the set the player wears, and its level; null if none. */
    static ConfluenceArmour.Worn worn(EntityPlayer p) {
        return ConfluenceArmour.worn(p);
    }

    /**
     * Blows dealt (Discidia) and monsters' notice (Alcara, beyond its boon: a monster further than allowed forgets).
     */
    public static final class Events {

        @SubscribeEvent(priority = EventPriority.LOW)
        public void hurt(LivingHurtEvent e) {
            if (!(e.source.getEntity() instanceof EntityPlayer p) || p.worldObj.isRemote
                || e.source.getSourceOfDamage() != p) return; // melee only
            ConfluenceArmour.Worn w = worn(p);
            if (w != null && w.star == Aspect.DISCIDIA) e.ammount *= (float) (1 + 0.06 * w.level);
        }

        @SubscribeEvent
        public void target(LivingSetAttackTargetEvent e) {
            if (!(e.target instanceof EntityPlayer p) || !(e.entityLiving instanceof EntityLiving mob)
                || !(mob instanceof IMob)
                || p.worldObj.isRemote) return;
            ConfluenceArmour.Worn w = worn(p);
            if (w == null || w.star != Aspect.ALCARA || mob.getAITarget() == p) return;
            double range = Math.max(4, 16 - 2 * w.level);
            if (mob.getDistanceSqToEntity(p) > range * range) mob.setAttackTarget(null);
        }
    }
}
