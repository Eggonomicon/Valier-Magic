package com.valier.magic.embers.uv;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolStats;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * The UV age's Forge event hook: a kill counts towards nightfall when the killer holds a working forged tool whose
 * traits include it. Looks only at the killer's held item, and only for player kills.
 */
public final class UvEvents {

    public static final UvEvents INSTANCE = new UvEvents();
    /** Self-tests: nightfall stacks given. */
    public static int stacked;

    private UvEvents() {}

    /** Whether this held item is a working forged tool with the nightfall trait. */
    public static boolean hasNightfall(ItemStack held) {
        if (!ForgedTools.isTool(held) || ForgedTools.isBroken(held)) return false;
        for (ToolStats.Active a : ForgedTools.stats(held).actives) if (UvContent.NIGHTFALL_ID.equals(a.id)) return true;
        return false;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void death(LivingDeathEvent e) {
        if (e.entityLiving.worldObj.isRemote || !(e.source.getEntity() instanceof EntityPlayer p)
            || e.entityLiving instanceof EntityPlayer) return;
        ItemStack held = p.getCurrentEquippedItem();
        if (!hasNightfall(held)) return;
        int before = UvEffects.Nightfall.stacks(held);
        if (UvEffects.Nightfall.kill(held, UvEffects.isNight(p.worldObj), p.worldObj.getTotalWorldTime()) > before)
            stacked++;
    }
}
