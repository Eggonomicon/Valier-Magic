package com.valier.magic.confluence.gear;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.perf.Cost;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Confluence Plate sets and core traits (1.3), once a second per player and on damage taken:
 * <ul>
 * <li><b>Set:</b> four pieces of one attunement run that constellation's {@link ConfluenceGear.SetEffect} at
 * {@link #level}.</li>
 * <li><b>Core traits</b> (each piece): Iron 2% less damage; Dawnstone 10% less fire damage; Silver 5% less damage from
 * the undead; Lead and Copper act through the Gauntlet and charging.</li>
 * </ul>
 * Without Confluence Plate on, a player costs one look at the four armour slots.
 */
public final class ConfluenceArmour {

    public static final ConfluenceArmour INSTANCE = new ConfluenceArmour();
    /** Self-tests: set ticks run. */
    public static long setTicks;

    private ConfluenceArmour() {}

    /** The set a player wears: its attunement and level, or null without four pieces of one attunement. */
    public static final class Worn {

        public final Aspect star;
        public final int level;

        Worn(Aspect star, int level) {
            this.star = star;
            this.level = level;
        }
    }

    /** 1 + the lowest piece's age / 3, one more when all four cores are of one age (Sorcery's rule). */
    public static int level(int lowestAge, boolean sameAge) {
        return 1 + lowestAge / 3 + (sameAge ? 1 : 0);
    }

    public static Worn worn(EntityPlayer p) {
        Aspect star = null;
        int lowest = Integer.MAX_VALUE, firstAge = -1;
        boolean sameAge = true;
        for (ItemStack s : p.inventory.armorInventory) {
            if (s == null || !(s.getItem() instanceof ItemConfluencePlate)) return null;
            Aspect a = ConfluenceGear.attunement(s);
            if (a == null || star != null && a != star) return null;
            star = a;
            int age = ConfluenceGear.coreAge(s);
            if (firstAge < 0) firstAge = age;
            else if (age != firstAge) sameAge = false;
            lowest = Math.min(lowest, ItemConfluencePlate.age(s));
        }
        return new Worn(star, level(lowest, sameAge && firstAge > 0));
    }

    @SubscribeEvent
    public void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.worldObj.isRemote
            || (e.player.ticksExisted + e.player.getEntityId()) % 20 != 7) return;
        long t0 = Cost.start();
        Worn w = worn(e.player);
        ConfluenceGear.SetEffect fx = w == null ? null : ConfluenceGear.set(w.star);
        if (fx != null) {
            fx.tick(e.player, w.level);
            setTicks++;
        }
        Cost.add("Confluence gear", t0);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void hurt(LivingHurtEvent e) {
        if (!(e.entityLiving instanceof EntityPlayer p) || p.worldObj.isRemote) return;
        float dmg = e.ammount;
        boolean any = false;
        for (ItemStack s : p.inventory.armorInventory) {
            if (s == null || !(s.getItem() instanceof ItemConfluencePlate)) continue;
            any = true;
            Aspect c = ConfluenceGear.coreAspect(s);
            if (c == Aspect.IRON) dmg *= 0.98f;
            else if (c == Aspect.DAWNSTONE && e.source.isFireDamage()) dmg *= 0.9f;
            else if (c == Aspect.SILVER && e.source.getEntity() instanceof EntityLivingBase l && l.isEntityUndead())
                dmg *= 0.95f;
        }
        if (!any) return;
        Worn w = worn(p);
        ConfluenceGear.SetEffect fx = w == null ? null : ConfluenceGear.set(w.star);
        if (fx != null) dmg = fx.hurt(p, e.source, dmg, w.level);
        e.ammount = dmg;
    }
}
