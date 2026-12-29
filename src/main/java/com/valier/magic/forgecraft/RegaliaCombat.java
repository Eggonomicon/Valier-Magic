package com.valier.magic.forgecraft;

import static com.valier.magic.forgecraft.RegaliaPowers.*;
import static com.valier.magic.forgecraft.RegaliaRules.*;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.boss.IBossDisplayData;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ItemForgedTool;
import com.valier.magic.embers.uev.UevCrown;
import com.valier.magic.perf.Cost;
import com.valier.magic.socket.SocketEvents;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** All harm and cue decisions occur on the server. Mining prediction uses the owner's synced preferences. */
public final class RegaliaCombat {
    static boolean affinity(EntityPlayer p, String key) {
        return RegaliaRules.affinity(key, p.posY, p.worldObj.isDaytime(), p.isSneaking(), p.isWet(), p.isBurning(),
            p.getHealth() * 2 < p.getMaxHealth());
    }
    private static boolean clear(EntityLivingBase p, Potion type) {
        if (!p.isPotionActive(type)) return false;
        p.removePotionEffect(type.id);
        return true;
    }
    private static boolean apply(EntityLivingBase e, Potion type, int seconds, int level) {
        PotionEffect current = e.getActivePotionEffect(type);
        if (current != null && (current.getAmplifier() > level || current.getDuration() >= 20 * seconds)) return false;
        PotionEffect proposed = new PotionEffect(type.id, 20 * seconds, level);
        if (!e.isPotionApplicable(proposed)) return false;
        e.addPotionEffect(proposed);
        return true;
    }
    static void gift(EntityPlayer p, String ability) {
        switch (ability) {
            case "douse" -> { p.extinguish(); p.heal(1); }
            case "sight" -> apply(p, Potion.nightVision, 20, 0);
            case "shadow" -> { clear(p, Potion.blindness); apply(p, Potion.nightVision, 32, 0); }
            case "jump" -> { clear(p, Potion.moveSlowdown); apply(p, Potion.jump, 9, 0); }
            case "sunward" -> { p.extinguish(); apply(p, Potion.fireResistance, 8, 0); }
            case "breath" -> { p.setAir(300); apply(p, Potion.waterBreathing, 24, 0); }
            case "bloom" -> { clear(p, Potion.poison); p.heal(3); }
            case "nova" -> { clear(p, Potion.weakness); p.heal(3); }
            case "veil" -> { apply(p, Potion.nightVision, 36, 0); apply(p, Potion.jump, 10, 0); }
            case "orbit" -> { apply(p, Potion.jump, 12, 1); p.heal(3); }
            case "zenith" -> { p.extinguish(); apply(p, Potion.jump, 12, 1); apply(p, Potion.fireResistance, 12, 0); }
            case "time" -> { clear(p, Potion.moveSlowdown); clear(p, Potion.weakness); clear(p, Potion.digSlowdown); }
            case "abyss" -> { p.setAir(300); apply(p, Potion.nightVision, 40, 0); apply(p, Potion.waterBreathing, 40, 0); }
            case "concord" -> {
                clear(p, Potion.poison); clear(p, Potion.blindness); clear(p, Potion.moveSlowdown);
                p.extinguish(); p.heal(5);
            }
        }
    }
    static boolean mark(EntityLivingBase enemy, String type, int seconds) {
        boolean slow = !type.equals("weak")
            && apply(enemy, Potion.moveSlowdown, seconds, type.equals("stasis") ? 1 : 0);
        boolean weak = !type.equals("slow") && apply(enemy, Potion.weakness, seconds, 0);
        return slow || weak;
    }
    private static boolean douse(EntityPlayer p) {
        if (!p.isBurning()) return false;
        p.extinguish();
        return true;
    }
    static boolean react(EntityPlayer p, EntityLivingBase enemy, String key) {
        return switch (key) {
            case "ember" -> douse(p);
            case "sun" -> clear(p, Potion.blindness);
            case "moon" -> !p.worldObj.isDaytime() && mark(enemy, "slow", 2);
            case "storm" -> p.isWet() && mark(enemy, "weak", 3);
            case "cinder" -> {
                if (!douse(p)) yield false;
                mark(enemy, "slow", 2);
                yield true;
            }
            case "tide" -> {
                if (!p.isInsideOfMaterial(Material.water) || p.getAir() >= 300) yield false;
                p.setAir(300);
                yield true;
            }
            case "briar" -> clear(p, Potion.poison);
            case "nova" -> p.getHealth() * 2 < p.getMaxHealth() && mark(enemy, "weak", 3);
            case "veil" -> clear(p, Potion.moveSlowdown);
            case "orbit" -> p.posY >= 80 && mark(enemy, "slow", 3);
            case "star" -> clear(p, Potion.weakness);
            case "hour" -> mark(enemy, "slow", 3) | clear(p, Potion.moveSlowdown);
            case "rift" -> p.posY < 48 && mark(enemy, "both", 3);
            case "union" -> douse(p) | mark(enemy, "weak", 4);
            default -> false;
        };
    }

    static boolean mob(EntityLivingBase entity) {
        return entity instanceof IMob && !(entity instanceof EntityPlayer) && !(entity instanceof IBossDisplayData)
            && entity.isEntityAlive();
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void harm(LivingHurtEvent e) {
        if (e.entityLiving == null || e.entityLiving.worldObj.isRemote || e.isCanceled() || !(e.ammount > 0)
            || !Float.isFinite(e.ammount) || SocketEvents.busy() || e.source == null || e.source.isProjectile()
            || e.source.getEntity() != e.source.getSourceOfDamage()) return;
        if (!(e.source.getEntity() instanceof EntityLivingBase source)) return;
        EntityLivingBase target = e.entityLiving;
        if (source.worldObj != target.worldObj || !(source.getDistanceSqToEntity(target) <= 64)) return;
        if (source instanceof EntityPlayer p && active(p) && "player".equals(e.source.damageType) && mob(target)) {
            long t = Cost.start();
            try { strike(e, p, target); } finally { Cost.add("Regalia", t); }
        } else if (target instanceof EntityPlayer p && active(p) && "mob".equals(e.source.damageType) && mob(source)
            && !disabled(mask(p), PAIR)) {
            long t = Cost.start();
            try {
                long c = counts(p);
                int age = best(c);
                if (!match(c, age)) return;
                long time = now(p);
                if (left(time, data(p,false).getLong("pair"), 32) > 0) return;
                School s = SET[age];
                if (react(p, source, s.pair())) {
                    data(p,true).setLong("pair", time + s.paircd() * 20L);
                    RegaliaSignals.cast(p, age, 1);
                }
            } finally { Cost.add("Regalia", t); }
        }
    }
    private static void strike(LivingHurtEvent e, EntityPlayer p, EntityLivingBase enemy) {
        NBTTagCompound root = p.getEntityData();
        int age = disabled(mask(p), SWORD) ? -1 : RegaliaEligibility.tool(p.getCurrentEquippedItem(), 3);
        if (age < 0 && !root.hasKey(SPELL, 10)) return;
        long c = counts(p), time = now(p);
        if (root.hasKey(SPELL, 10)) {
            NBTTagCompound tag = root.getCompoundTag(SPELL);
            int a = tag.getInteger("tier") - 1, n = tag.getInteger("hits");
            if (!full(c,a) || left(time, tag.getLong("until"), 12) == 0 || n <= 0 || n > SET[a].hits())
                root.removeTag(SPELL);
            else if (mark(enemy, SET[a].mark(), SET[a].seconds())) {
                if (n == 1) root.removeTag(SPELL);
                else tag.setInteger("hits", n - 1);
                RegaliaSignals.cast(p, a, 2);
            }
        }
        if (age < 0 || UevCrown.awake(p) || left(time, data(p,false).getLong("blade"), 5) > 0) return;
        School s = SET[age];
        if (!affinity(p, s.sword())) return;
        float next = add(e.ammount, s.edge(), s.cap(), match(c,age));
        if (next <= e.ammount) return;
        e.ammount = next;
        data(p,true).setLong("blade", time + 20L * s.bladecd());
        RegaliaSignals.cast(p, age, 3);
    }

    private static int workAge(EntityPlayer p, Block b, int meta, int kind) {
        if (b == null || p == null || p instanceof FakePlayer || !p.isEntityAlive() || p.capabilities.isCreativeMode
            || (!p.worldObj.isRemote && (!server(p) || ForgeWork.busy)) || disabled(mask(p), PICK + kind)) return -1;
        ItemStack held = p.getCurrentEquippedItem();
        int age = RegaliaEligibility.tool(held, kind);
        if (age < 0 || !((ItemForgedTool) held.getItem()).effectiveOn(b, meta)
            || b.getHarvestLevel(meta) > ForgedTools.stats(held).harvestLevel) return -1;
        Material m = b.getMaterial();
        if (kind == 0 ? (m != Material.rock && m != Material.iron && m != Material.anvil) : m != Material.wood)
            return -1;
        return affinity(p, kind == 0 ? SET[age].pick() : SET[age].axe()) ? age : -1;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void speed(PlayerEvent.BreakSpeed e) {
        if (e.isCanceled() || !(e.newSpeed > 0) || !Float.isFinite(e.newSpeed)) return;
        EntityPlayer p = e.entityPlayer;
        int kind = ForgedTools.kind(p.getCurrentEquippedItem());
        if (kind != 0 && kind != 1) return;
        int age = workAge(p, e.block, e.metadata, kind);
        if (age >= 0) e.newSpeed = add(e.newSpeed, SET[age].work(), 2f, match(counts(p), age));
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void harvest(BlockEvent.HarvestDropsEvent e) {
        if (e.world.isRemote || !active(e.harvester) || e.drops == null || e.drops.isEmpty() || !(e.dropChance > 0))
            return;
        int kind = ForgedTools.kind(e.harvester.getCurrentEquippedItem());
        if (kind != 0 && kind != 1) return;
        int age = workAge(e.harvester, e.block, e.blockMetadata, kind);
        if (age >= 0) RegaliaSignals.cast(e.harvester, age, 4 + kind);
    }
}
