package com.valier.magic.codex;

import net.minecraftforge.event.entity.player.EntityItemPickupEvent;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Server events that unlock research: crafting and smelting, picking items up, and a look through each player's
 * inventory every {@value #SCAN} ticks (staggered by player) for items held and GregTech tiers reached; plus the full
 * list at login, respawn and dimension change.
 */
public final class CodexEvents {

    static final int SCAN = 100;

    @SubscribeEvent
    public void crafted(PlayerEvent.ItemCraftedEvent e) {
        Codex.item(e.player, e.crafting, Unlock.Kind.CRAFTED);
    }

    @SubscribeEvent
    public void smelted(PlayerEvent.ItemSmeltedEvent e) {
        Codex.item(e.player, e.smelting, Unlock.Kind.CRAFTED);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void pickup(EntityItemPickupEvent e) {
        if (e.isCanceled() || e.item == null) return;
        Codex.item(e.entityPlayer, e.item.getEntityItem(), Unlock.Kind.PICKED_UP);
    }

    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.worldObj.isRemote || Codex.BY_ITEM.isEmpty()) return;
        if ((e.player.ticksExisted + (e.player.getEntityId() & 0x7F)) % SCAN != 0) return;
        Codex.scan(e.player);
    }

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent e) {
        Codex.login(e.player);
    }

    @SubscribeEvent
    public void respawn(PlayerEvent.PlayerRespawnEvent e) {
        Codex.sync(e.player);
    }

    @SubscribeEvent
    public void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        Codex.sync(e.player);
    }
}
