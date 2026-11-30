package com.valier.magic.sorcery.alchemy;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemFood;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingSetAttackTargetEvent;
import net.minecraftforge.event.entity.player.PlayerUseItemEvent;

import com.valier.magic.boon.BoonType;
import com.valier.magic.boon.Boons;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The 16 star aspects' elixir effects (1.2): an elixir's star aspect picks its effect (its ember aspect, in Embers'
 * essence framework, the modifier). Vanilla effects where they fit; the rest are Valier boons ({@link Boons}), applied
 * here from the events they change:
 * <ul>
 * <li>aevitas regeneration; armara resistance; discidia strength; evorsio mining speed; vicio speed; fornax fire
 * immunity (vanilla);</li>
 * <li>lucerna night vision, and foes within 16 blocks glow (client); octans water breathing, and swimming 20% a level
 * faster (client);</li>
 * <li>mineralis ore pings within 8 blocks (client); vorux creatures within 12 blocks seen through walls (client);</li>
 * <li>horologium shorter ability rests ({@link #restFactor}); bootes animals near you come into love now and then;
 * pelotrum more from food; gelu attackers are slowed; ulteria reach +2 (through Botania's reach, always in GTNH);
 * alcara monsters notice you only nearer.</li>
 * </ul>
 * The one entry point for the essence framework is {@link #apply}.
 */
public final class StarEffects {

    public static final String FOE_GLOW = "sorcery.foe_glow", ORE_SENSE = "sorcery.ore_sense",
        QUICK_RESTS = "sorcery.quick_rests", SWIFT_SWIM = "sorcery.swift_swim", HERD_CALM = "sorcery.herd_calm",
        HEARTY = "sorcery.hearty", FROST_WARD = "sorcery.frost_ward", LONG_REACH = "sorcery.long_reach",
        QUIET_STEP = "sorcery.quiet_step", CREATURE_SIGHT = "sorcery.creature_sight";
    /** The star aspects, in constellation order. */
    public static final String[] ASPECTS = { "aevitas", "armara", "discidia", "evorsio", "vicio", "lucerna",
        "mineralis", "horologium", "octans", "bootes", "fornax", "pelotrum", "gelu", "ulteria", "alcara", "vorux" };
    /** The reach each player has from ulteria now (server and client apply it to Botania's reach as a change). */
    private static final Map<EntityPlayer, Float> REACH = new WeakHashMap<>();

    private StarEffects() {}

    public static void register() {
        boon(FOE_GLOW, "foe_glow", 0xF3E06B, 1);
        boon(ORE_SENSE, "ore_sense", 0xB65FE0, 3);
        boon(QUICK_RESTS, "quick_rests", 0xE8B83A, 3);
        boon(SWIFT_SWIM, "swift_swim", 0x2F6FE0, 3);
        boon(HERD_CALM, "herd_calm", 0xA9805A, 3);
        boon(HEARTY, "hearty", 0x9BDB3A, 3);
        boon(FROST_WARD, "frost_ward", 0xBFEFFF, 3);
        boon(LONG_REACH, "long_reach", 0xD8D8F0, 1);
        boon(QUIET_STEP, "quiet_step", 0x8A3FD8, 3);
        boon(CREATURE_SIGHT, "creature_sight", 0xC0303A, 1);
        Events e = new Events();
        MinecraftForge.EVENT_BUS.register(e);
        FMLCommonHandler.instance()
            .bus()
            .register(e);
    }

    private static void boon(String id, String icon, int colour, int max) {
        Boons.register(new BoonType(id, "sorcery_" + icon, colour, max));
    }

    /**
     * Gives the star aspect's effect: level 1 and up, for {@code ticks}; steady effects are not cleared by milk (the
     * Lead modifier). Returns false for an unknown aspect.
     */
    public static boolean apply(EntityPlayer p, String aspect, int level, int ticks, boolean steady) {
        if (p == null || p.worldObj.isRemote || level <= 0 || ticks <= 0) return false;
        switch (aspect) {
            case "aevitas" -> potion(p, Potion.regeneration, level, ticks, steady);
            case "armara" -> potion(p, Potion.resistance, level, ticks, steady);
            case "discidia" -> potion(p, Potion.damageBoost, level, ticks, steady);
            case "evorsio" -> potion(p, Potion.digSpeed, level, ticks, steady);
            case "vicio" -> potion(p, Potion.moveSpeed, level, ticks, steady);
            case "lucerna" -> {
                potion(p, Potion.nightVision, 1, ticks, steady);
                Boons.give(p, FOE_GLOW, level, ticks, steady);
            }
            case "mineralis" -> Boons.give(p, ORE_SENSE, level, ticks, steady);
            case "horologium" -> Boons.give(p, QUICK_RESTS, level, ticks, steady);
            case "octans" -> {
                potion(p, Potion.waterBreathing, 1, ticks, steady);
                Boons.give(p, SWIFT_SWIM, level, ticks, steady);
            }
            case "bootes" -> Boons.give(p, HERD_CALM, level, ticks, steady);
            case "fornax" -> potion(p, Potion.fireResistance, 1, ticks, steady);
            case "pelotrum" -> Boons.give(p, HEARTY, level, ticks, steady);
            case "gelu" -> Boons.give(p, FROST_WARD, level, ticks, steady);
            case "ulteria" -> Boons.give(p, LONG_REACH, level, ticks, steady);
            case "alcara" -> Boons.give(p, QUIET_STEP, level, ticks, steady);
            case "vorux" -> Boons.give(p, CREATURE_SIGHT, level, ticks, steady);
            default -> {
                return false;
            }
        }
        return true;
    }

    static void potion(EntityPlayer p, Potion pot, int level, int ticks, boolean steady) {
        PotionEffect e = new PotionEffect(pot.id, ticks, Math.max(0, level - 1), true); // ambient: fewer particles
        if (steady) e.setCurativeItems(new ArrayList<>()); // milk doesn't clear it
        p.addPotionEffect(e);
    }

    /**
     * A weapon oiled with a star aspect's essence: called by Embers' essence framework once per hit that went through
     * (claims and PvP have had their say). Small, sure effects, at most level 5:
     * <ul>
     * <li>aevitas heals the attacker half a heart a level; armara and vicio give the attacker 2 s of resistance or
     * speed;</li>
     * <li>discidia deals 1 more a level, mineralis half a heart a level past armour (magic, so it never counts as a
     * second hit by the player);</li>
     * <li>evorsio weakens the target 3 s, horologium and gelu slow it (2 s, 3 s stronger), alcara blinds it 2 s, vorux
     * withers it 2 s, fornax sets it alight 2 s a level;</li>
     * <li>octans puts out fire on both and slows a wet target; bootes knocks the target back further; pelotrum may feed
     * the attacker; lucerna makes foes glow for the attacker 10 s; ulteria arcs 1 a level to the nearest other monster
     * within 3 blocks (monsters only, never players or pets).</li>
     * </ul>
     */
    public static void onOiledHit(EntityPlayer a, EntityLivingBase t, String aspect, int level) {
        if (a == null || t == null || a.worldObj.isRemote || level <= 0 || t.isDead) return;
        int lv = Math.min(level, 5);
        switch (aspect) {
            case "aevitas" -> a.heal(0.5F * lv);
            case "armara" -> a.addPotionEffect(new PotionEffect(Potion.resistance.id, 40, 0));
            case "discidia" -> extra(t, 1F * lv);
            case "evorsio" -> t.addPotionEffect(new PotionEffect(Potion.weakness.id, 60, 0));
            case "vicio" -> a.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 40, 0));
            case "lucerna" -> Boons.give(a, FOE_GLOW, 1, 200, false);
            case "mineralis" -> extra(t, 0.5F * lv);
            case "horologium" -> t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 40, 0));
            case "octans" -> {
                t.extinguish();
                a.extinguish();
                if (t.isWet()) t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 40, 1));
            }
            case "bootes" -> t.knockBack(a, 0, a.posX - t.posX, a.posZ - t.posZ);
            case "fornax" -> t.setFire(2 * lv);
            case "pelotrum" -> {
                if (a.worldObj.rand.nextFloat() < 0.15F * lv) a.getFoodStats()
                    .addStats(1, 0.3F);
            }
            case "gelu" -> t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 60, 1));
            case "ulteria" -> {
                EntityLivingBase next = null;
                double best = 9;
                for (Object o : t.worldObj
                    .getEntitiesWithinAABB(EntityLivingBase.class, t.boundingBox.expand(3, 2, 3))) {
                    EntityLivingBase e = (EntityLivingBase) o;
                    if (e == t || e == a || !(e instanceof IMob) || e.isDead) continue;
                    double d = e.getDistanceSqToEntity(t);
                    if (d < best) {
                        best = d;
                        next = e;
                    }
                }
                if (next != null) extra(next, 1F * lv);
            }
            case "alcara" -> t.addPotionEffect(new PotionEffect(Potion.blindness.id, 40, 0));
            case "vorux" -> t.addPotionEffect(new PotionEffect(Potion.wither.id, 40, 0));
            default -> {}
        }
    }

    /**
     * Extra damage on top of a hit that just landed: magic, with no attacker (so no oil fires again from it), through
     * the target's hurt pause.
     */
    static void extra(EntityLivingBase t, float dmg) {
        int pause = t.hurtResistantTime;
        t.hurtResistantTime = 0;
        t.attackEntityFrom(net.minecraft.util.DamageSource.magic, dmg);
        t.hurtResistantTime = Math.max(t.hurtResistantTime, pause);
    }

    /** Ability rests are this many times as long (horologium: 15% shorter a level). */
    public static double restFactor(EntityPlayer p) {
        return 1 - 0.15 * Boons.level(p, QUICK_RESTS);
    }

    /** How far, in blocks, a monster notices a player with alcara (16 without it). */
    public static double noticeRange(EntityPlayer p) {
        int lv = Boons.level(p, QUIET_STEP);
        return lv <= 0 ? Double.MAX_VALUE : 10 - 2 * lv;
    }

    /** Applies ulteria's reach as a change to Botania's extra reach (both sides call it once a second). */
    public static void updateReach(EntityPlayer p) {
        if (!Loader.isModLoaded("Botania")) return;
        float want = Boons.level(p, LONG_REACH) > 0 ? 2F : 0F, had = REACH.getOrDefault(p, 0F);
        if (want == had) return;
        try {
            Object proxy = Class.forName("vazkii.botania.common.Botania")
                .getField("proxy")
                .get(null);
            proxy.getClass()
                .getMethod("setExtraReach", EntityLivingBase.class, float.class)
                .invoke(proxy, p, want - had);
            REACH.put(p, want);
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            REACH.put(p, want); // Botania changed: no reach, and no retrying every second
        }
    }

    /** The reach ulteria has given this player (self-tests). */
    public static float reachGiven(EntityPlayer p) {
        return REACH.getOrDefault(p, 0F);
    }

    /** Server events. */
    public static final class Events {

        @SubscribeEvent
        public void tick(TickEvent.PlayerTickEvent e) {
            if (e.phase != TickEvent.Phase.END || e.player.worldObj.isRemote) return;
            EntityPlayer p = e.player;
            if ((p.ticksExisted + (p.getEntityId() & 0x1F)) % 20 != 0) return;
            updateReach(p);
            int calm = Boons.level(p, HERD_CALM);
            if (calm > 0 && (p.ticksExisted / 20) % 10 == 0) herd(p, calm);
        }

        @SubscribeEvent
        public void ate(PlayerUseItemEvent.Finish e) {
            if (e.entityPlayer.worldObj.isRemote || e.item == null || !(e.item.getItem() instanceof ItemFood)) return;
            int lv = Boons.level(e.entityPlayer, HEARTY);
            if (lv > 0) e.entityPlayer.getFoodStats()
                .addStats(lv, 0.5F);
        }

        @SubscribeEvent
        public void hurt(LivingHurtEvent e) {
            if (!(e.entityLiving instanceof EntityPlayer p) || p.worldObj.isRemote) return;
            int lv = Boons.level(p, FROST_WARD);
            if (lv > 0 && e.source.getEntity() instanceof EntityLivingBase a && a != p)
                a.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 40 * lv, lv - 1));
        }

        @SubscribeEvent
        public void target(LivingSetAttackTargetEvent e) {
            if (!(e.target instanceof EntityPlayer p) || !(e.entityLiving instanceof EntityLiving mob)
                || !(mob instanceof IMob)
                || p.worldObj.isRemote) return;
            double range = noticeRange(p);
            if (range == Double.MAX_VALUE || mob.getAITarget() == p) return; // it was hit by the player: it fights
            if (mob.getDistanceSqToEntity(p) > range * range) mob.setAttackTarget(null);
        }
    }

    /** Bootes: up to two grown, breedable animals within 6 blocks come into love (a chance of 10% a level each). */
    static void herd(EntityPlayer p, int level) {
        List<?> l = p.worldObj.getEntitiesWithinAABB(
            EntityAnimal.class,
            AxisAlignedBB.getBoundingBox(p.posX - 6, p.posY - 3, p.posZ - 6, p.posX + 6, p.posY + 3, p.posZ + 6));
        int n = 0;
        for (Object o : l) {
            EntityAnimal a = (EntityAnimal) o;
            if (n >= 2) break;
            if (a.getGrowingAge() != 0 || a.isInLove() || p.worldObj.rand.nextFloat() >= 0.1F * level) continue;
            a.func_146082_f(p);
            n++;
        }
    }

    /** Self-tests: as {@link #herd}, with every chance taken. */
    public static int herdForTests(EntityPlayer p) {
        int before = 0, after = 0;
        List<?> l = p.worldObj.getEntitiesWithinAABB(
            EntityAnimal.class,
            AxisAlignedBB.getBoundingBox(p.posX - 6, p.posY - 3, p.posZ - 6, p.posX + 6, p.posY + 3, p.posZ + 6));
        for (Object o : l) if (((EntityAnimal) o).isInLove()) before++;
        herd(p, 10);
        for (Object o : l) if (((EntityAnimal) o).isInLove()) after++;
        return after - before;
    }
}
