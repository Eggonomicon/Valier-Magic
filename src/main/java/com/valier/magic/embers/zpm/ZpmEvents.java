package com.valier.magic.embers.zpm;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;

import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolStats;
import com.valier.magic.socket.SocketHosts;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The parts of the Rune of Stillwater that the socket hooks can't do, because they must also see worn armour and must
 * not be applied twice: full mining speed under water (one handler for the held tool, its forged traits and the worn
 * armour), and slow sinking, on the side that moves the player (the player's own client; motion is the client's).
 * Registered on the Forge bus (break speed) and the FML bus (player ticks).
 */
public final class ZpmEvents {

    public static final ZpmEvents INSTANCE = new ZpmEvents();

    private ZpmEvents() {}

    /** Does the player hold or wear a Rune of Stillwater (socketed, or etched or infused into a forged tool)? */
    public static boolean hasStillwater(EntityPlayer p) {
        if (ZpmContent.stillwaterType == null) return false;
        ItemStack held = p.getCurrentEquippedItem();
        if (has(held)) return true;
        if (ForgedTools.isTool(held) && !ForgedTools.isBroken(held)) {
            ToolStats st = ForgedTools.stats(held);
            if (st != null && st.traits.containsKey(ZpmContent.stillwaterType.id)) return true;
        }
        for (ItemStack a : p.inventory.armorInventory) if (has(a)) return true;
        return false;
    }

    private static boolean has(ItemStack s) {
        return s != null && SocketHosts.socketsWork(s)
            && SocketHosts.powerByType(s)
                .containsKey(ZpmContent.stillwaterType);
    }

    /**
     * The speed with the under-water slowdowns lifted: x5 for being in water without Aqua Affinity, x5 more for not
     * standing on the ground in water, as vanilla took them off. Never faster than the same dig on dry land.
     */
    public static float lifted(EntityPlayer p, float speed) {
        if (!ZpmEffects.Stillwater.underWater(p)) return speed;
        float s = speed;
        if (!EnchantmentHelper.getAquaAffinityModifier(p)) s *= 5f;
        if (!p.onGround) s *= 5f;
        return s;
    }

    /** First, so the other hooks scale the lifted speed (both sides compute dig speed). */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void breakSpeed(PlayerEvent.BreakSpeed e) {
        EntityPlayer p = e.entityPlayer;
        if (p == null || !p.isInWater() || !hasStillwater(p)) return;
        e.newSpeed = lifted(p, e.newSpeed);
    }

    /** Checked once every 10 ticks per player, the tick handler stays cheap. */
    private final java.util.Map<EntityPlayer, Boolean> wearing = java.util.Collections
        .synchronizedMap(new java.util.WeakHashMap<>());

    @SubscribeEvent
    public void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !e.player.worldObj.isRemote) return;
        EntityPlayer p = e.player;
        if (!p.isInWater()) return;
        Boolean w = wearing.get(p);
        if (w == null || (p.ticksExisted % 10) == 0) {
            w = hasStillwater(p);
            wearing.put(p, w);
        }
        if (w) slowSink(p);
    }

    /** Sinking no faster than {@code stillwaterSink} in water, unless sneaking; true if it slowed the player. */
    public static boolean slowSink(EntityPlayer p) {
        if (p.isSneaking() || !p.isInWater() || p.motionY >= -ZpmConfig.stillwaterSink) return false;
        p.motionY = -ZpmConfig.stillwaterSink;
        p.fallDistance = 0;
        return true;
    }
}
