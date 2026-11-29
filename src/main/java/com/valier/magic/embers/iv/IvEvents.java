package com.valier.magic.embers.iv;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.EnderTeleportEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import com.valier.magic.perf.Cost;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The IV hooks the socket events don't have: Tyrfing's piercing hit, the Rune of Anchoring's guard against being
 * teleported (a player's own ender pearl still works), and taking Anchoring off when nothing renews it. Registered on
 * both buses; each handler looks only at the entity involved.
 */
public final class IvEvents {

    public static final IvEvents INSTANCE = new IvEvents();
    /** Each player's last thrown ender pearl (their own teleports are allowed). */
    private final Map<EntityPlayer, EntityEnderPearl> pearls = new WeakHashMap<>();
    /** Self-tests: teleports stopped. */
    public int stopped;

    private IvEvents() {}

    /** Tyrfing: a piercing hit on a well-armoured creature (before armour counts). */
    @SubscribeEvent(priority = EventPriority.LOW)
    public void onHurt(LivingHurtEvent e) {
        if (e.isCanceled() || e.entityLiving.worldObj.isRemote) return;
        if (e.source != null && e.source.getEntity() instanceof EntityPlayer p)
            e.ammount = ItemTyrfing.pierce(p, e.entityLiving, e.source, e.ammount);
    }

    /** Remembers a player's ender pearl in flight. */
    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent e) {
        if (e.entity instanceof EntityEnderPearl pearl && !e.world.isRemote
            && pearl.getThrower() instanceof EntityPlayer p) pearls.put(p, pearl);
    }

    /** Anchoring: an anchored player isn't teleported, unless by their own pearl landing. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void onTeleport(EnderTeleportEvent e) {
        if (e.isCanceled() || !(e.entityLiving instanceof EntityPlayer p) || p.worldObj.isRemote) return;
        if (!IvContent.ANCHORING.anchored(p) || ownPearl(p, e.targetX, e.targetY, e.targetZ)) return;
        e.setCanceled(true);
        stopped++;
    }

    /** True if the player's own pearl is landing at that spot. */
    boolean ownPearl(EntityPlayer p, double x, double y, double z) {
        EntityEnderPearl pearl = pearls.get(p);
        return pearl != null && !pearl.isDead && pearl.getDistanceSq(x, y, z) < 4;
    }

    /** Once a second per player: unrenewed anchoring comes off. */
    @SubscribeEvent
    public void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.worldObj.isRemote
            || (e.player.ticksExisted + e.player.getEntityId()) % 20 != 11) return;
        if (IvContent.ANCHORING.expires.isEmpty()) return;
        long t0 = Cost.start();
        expire(e.player.worldObj.getTotalWorldTime());
        Cost.add("Sockets", t0);
    }

    static void expire(long now) {
        Map<EntityPlayer, Long> ex = IvContent.ANCHORING.expires;
        if (ex.isEmpty()) return;
        List<EntityPlayer> done = new ArrayList<>();
        for (Map.Entry<EntityPlayer, Long> en : ex.entrySet())
            if (en.getValue() < now && en.getKey() != null) done.add(en.getKey());
        for (EntityPlayer p : done) IvContent.ANCHORING.clear(p);
    }
}
