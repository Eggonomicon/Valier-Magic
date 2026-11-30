package com.valier.magic.sorcery.gear;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.gear.ConfluenceGear;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * The sixteen star weapon abilities (1.3): a Confluence weapon's right-click, picked by its attunement. Each takes its
 * own starlight from the player's Star Vessels ({@link ItemStarVessel#take}; nothing happens, and no rest starts,
 * without it); Embers' weapon keeps the rest timer ({@link ConfluenceGear.Ability#cooldown()}). One entity box query a
 * use; harm only to foes (never the team, players only with PvP on, and then half); no block is ever changed.
 */
public final class StarAbilities {

    private StarAbilities() {}

    /** Starlight a use costs at attunement level 1; each level adds half again. */
    public static final double COST = 200;
    /** Marked targets (Vorux) and when the mark ends, world ticks. */
    static final Map<EntityLivingBase, Long> MARKED = new WeakHashMap<>();

    public static double cost(int level) {
        return COST * (1 + 0.5 * (Math.max(1, level) - 1));
    }

    public static void register() {
        ab(Aspect.DISCIDIA, 120, (p, w, lv) -> { // Cleave: a 3-block arc ahead
            int hits = 0;
            for (EntityLivingBase l : StarTargets.around(p, 3.5))
                if (StarTargets.inCone(p, l, 0.5) && StarTargets.harm(p, l, 4 + 2 * lv) > 0) hits++;
            return hits > 0;
        });
        ab(Aspect.VICIO, 160, (p, w, lv) -> { // Dash strike: a dash along the look, striking the first foe
            EntityLivingBase t = StarTargets.looked(p, 6);
            double s = 1.4;
            p.motionX = p.getLookVec().xCoord * s;
            p.motionZ = p.getLookVec().zCoord * s;
            p.motionY = Math.max(p.motionY, 0.2);
            p.velocityChanged = true;
            if (t != null) StarTargets.harm(p, t, 5 + 2 * lv);
            return true;
        });
        ab(Aspect.GELU, 200, (p, w, lv) -> { // Frost arc: slows foes in a cone, puts out fire
            int hits = 0;
            for (EntityLivingBase l : StarTargets.around(p, 6)) {
                if (!StarTargets.inCone(p, l, 0.7) || !StarTargets.foe(p, l)) continue;
                l.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 80, Math.min(3, lv)));
                l.extinguish();
                hits++;
            }
            p.extinguish();
            return hits > 0;
        });
        ab(Aspect.FORNAX, 200, (p, w, lv) -> { // Flame wave: sets foes on a short line alight (never blocks)
            int hits = 0;
            for (EntityLivingBase l : StarTargets.around(p, 7)) {
                if (!StarTargets.onLine(p, l, 1.2) || !StarTargets.foe(p, l)) continue;
                l.setFire(3 + lv);
                hits++;
            }
            return hits > 0;
        });
        ab(Aspect.VORUX, 240, (p, w, lv) -> { // Mark: the target takes 25% more damage for 8 s
            EntityLivingBase t = StarTargets.looked(p, 16);
            if (t == null || !StarTargets.foe(p, t)) return false;
            MARKED.put(t, p.worldObj.getTotalWorldTime() + 160 + 20 * lv);
            t.addPotionEffect(new PotionEffect(Potion.weakness.id, 20, 0)); // a visible sign (particles)
            return true;
        });
        ab(Aspect.AEVITAS, 400, (p, w, lv) -> { // Second wind
            if (p.getHealth() >= p.getMaxHealth()) return false;
            p.heal(6 + 2 * lv);
            return true;
        });
        ab(Aspect.ARMARA, 300, (p, w, lv) -> { // Bulwark stance
            p.addPotionEffect(new PotionEffect(Potion.resistance.id, 60, 2));
            p.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 60, 0));
            return true;
        });
        ab(Aspect.EVORSIO, 240, (p, w, lv) -> { // Sunder: strips resistance and absorption
            EntityLivingBase t = StarTargets.looked(p, 5);
            if (t == null || !StarTargets.foe(p, t)) return false;
            t.removePotionEffect(Potion.resistance.id);
            t.setAbsorptionAmount(0);
            StarTargets.harm(p, t, 2 + lv);
            return true;
        });
        ab(Aspect.LUCERNA, 240, (p, w, lv) -> { // Flare: blinds foes near
            int hits = 0;
            for (EntityLivingBase l : StarTargets.around(p, 6)) {
                if (!StarTargets.foe(p, l)) continue;
                l.addPotionEffect(new PotionEffect(Potion.blindness.id, 40, 0));
                hits++;
            }
            return hits > 0;
        });
        ab(Aspect.MINERALIS, 200, (p, w, lv) -> { // Shatter-strike: more against armour
            EntityLivingBase t = StarTargets.looked(p, 5);
            if (t == null) return false;
            return StarTargets.harm(p, t, 3 + lv + t.getTotalArmorValue() * 0.5f) > 0;
        });
        ab(Aspect.HOROLOGIUM, 400, (p, w, lv) -> { // Stillness: a monster stops for a second (never bosses or
                                                   // players)
            EntityLivingBase t = StarTargets.looked(p, 12);
            if (!(t instanceof IMob) || t instanceof IBossDisplayData || !StarTargets.foe(p, t)) return false;
            t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 20 + 4 * lv, 9));
            t.motionX = t.motionY = t.motionZ = 0;
            if (t instanceof EntityLiving m) m.setAttackTarget(null);
            return true;
        });
        ab(Aspect.OCTANS, 200, (p, w, lv) -> { // Tide pull: the target 4 blocks towards you
            EntityLivingBase t = StarTargets.looked(p, 12);
            if (t == null || !StarTargets.foe(p, t) || t instanceof IBossDisplayData) return false;
            double dx = p.posX - t.posX, dz = p.posZ - t.posZ, d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
            t.motionX = dx / d * 1.1;
            t.motionZ = dz / d * 1.1;
            t.motionY = 0.3;
            t.velocityChanged = true;
            return true;
        });
        ab(Aspect.BOOTES, 600, (p, w, lv) -> { // Rally: your tamed animals near you grow strong and swift
            int n = 0;
            for (EntityLivingBase l : StarTargets.around(p, 12)) {
                if (!(l instanceof EntityTameable a) || !a.isTamed() || a.getOwner() != p) continue;
                a.addPotionEffect(new PotionEffect(Potion.damageBoost.id, 200, Math.min(2, lv / 2)));
                a.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 200, 0));
                n++;
            }
            return n > 0;
        });
        ab(Aspect.PELOTRUM, 200, (p, w, lv) -> { // Feast-strike: a kill feeds you
            EntityLivingBase t = StarTargets.looked(p, 5);
            if (t == null || StarTargets.harm(p, t, 3 + lv) <= 0) return false;
            if (t.getHealth() <= 0) p.getFoodStats()
                .addStats(4, 0.6F);
            return true;
        });
        ab(Aspect.ULTERIA, 160, (p, w, lv) -> { // Reach strike: a foe up to 8 blocks ahead
            EntityLivingBase t = StarTargets.looked(p, 8);
            return t != null && StarTargets.harm(p, t, 4 + 2 * lv) > 0;
        });
        ab(Aspect.ALCARA, 400, (p, w, lv) -> { // Vanish: monsters lose track of you
            int n = 0;
            for (EntityLivingBase l : StarTargets.around(p, 16))
                if (l instanceof EntityLiving m && m instanceof IMob && m.getAttackTarget() == p) {
                    m.setAttackTarget(null);
                    n++;
                }
            p.addPotionEffect(new PotionEffect(Potion.invisibility.id, 60, 0));
            return true;
        });
        MinecraftForge.EVENT_BUS.register(new Events());
    }

    interface Use {

        boolean use(EntityPlayer p, ItemStack weapon, int level);
    }

    /** Registers an ability that first checks, then takes, its starlight. */
    private static void ab(Aspect a, int rest, Use u) {
        ConfluenceGear.registerAbility(a, new ConfluenceGear.Ability() {

            @Override
            public boolean use(EntityPlayer p, ItemStack weapon, int level) {
                if (p.worldObj.isRemote) return false;
                double c = cost(level);
                if (!ItemStarVessel.take(p, c, true)) {
                    p.addChatMessage(new ChatComponentTranslation("valiersorcery.ability.no_starlight"));
                    return false;
                }
                if (!u.use(p, weapon, level)) return false;
                ItemStarVessel.take(p, c, false);
                return true;
            }

            @Override
            public int cooldown() {
                return rest;
            }
        });
    }

    /** Vorux's mark: a marked target takes 25% more. */
    public static final class Events {

        @SubscribeEvent
        public void hurt(LivingHurtEvent e) {
            if (MARKED.isEmpty() || e.entityLiving.worldObj.isRemote) return;
            Long until = MARKED.get(e.entityLiving);
            if (until == null) return;
            if (e.entityLiving.worldObj.getTotalWorldTime() > until) MARKED.remove(e.entityLiving);
            else e.ammount *= 1.25f;
        }
    }
}
