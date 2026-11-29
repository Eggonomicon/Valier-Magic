package com.valier.magic.embers.luv;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

import com.valier.magic.socket.SocketHosts;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/** The LuV hook the socket events don't have: the Rune of Rebirth turning a death away. Forge bus. */
public final class LuvEvents {

    public static final LuvEvents INSTANCE = new LuvEvents();

    private LuvEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void onDeath(LivingDeathEvent e) {
        if (e.isCanceled() || !(e.entityLiving instanceof EntityPlayer p) || p.worldObj.isRemote) return;
        if (rebirth(p, e.source)) e.setCanceled(true);
    }

    /** The strongest Rune of Rebirth worn, or 0. */
    public static double rebirthPower(EntityPlayer p) {
        if (LuvContent.rebirthType == null) return 0;
        double best = 0;
        for (ItemStack armour : p.inventory.armorInventory) {
            if (!SocketHosts.hasHeat(armour) || !SocketHosts.socketsWork(armour)) continue;
            Double pw = SocketHosts.powerByType(armour)
                .get(LuvContent.rebirthType);
            if (pw != null) best = Math.max(best, pw);
        }
        return best;
    }

    /** True if a worn Rune of Rebirth saved the player from {@code s} (self-tests call it directly). */
    public static boolean rebirth(EntityPlayer p, DamageSource s) {
        double power = rebirthPower(p);
        return power > 0 && LuvContent.REBIRTH.save(p, s, power);
    }
}
