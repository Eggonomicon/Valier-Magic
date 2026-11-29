package com.valier.magic.embers.uev;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.socket.SocketEvents;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketSet;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * The Confluence Crown's waking: once a second the worn crown counts the hybrid sets active on the other armour (the
 * chest, legs and boots; a hybrid set is a {@link SocketSet} with members of both arts, {@code embers.*} and
 * {@code sorcery.*}, so the sets HV, UV and UHV register with Sorcery's gems, and the UEV Genesis Cycle; a set counts
 * once however many pieces hold it). With {@code crownSets} of them, and {@code crownEmber} ember paid from carried
 * jars, the crown is awake until the next count: blows taken are cut by {@code crownCut}, melee blows dealt raised by
 * {@code crownBoost}. Nothing is kept per tick: one map of players awake, read only in the hurt event.
 */
public final class UevCrown {

    private UevCrown() {}

    /** Players whose crown is awake, and the world tick it was last counted. */
    private static final Map<EntityPlayer, Long> AWAKE = new WeakHashMap<>();
    /** Self-tests: extra sets that count as hybrid (only added when Sorcery's gems are absent). */
    static final Set<SocketSet> TEST_SETS = new LinkedHashSet<>();
    static final String TAG = "VMCrownAwake";
    public static final Events EVENTS = new Events();
    /** Self-tests: wakings, blows changed. */
    public static int woke, blows;

    /** A set of both arts (or a self-test stand-in). */
    public static boolean isHybrid(SocketSet s) {
        if (s == null) return false;
        if (TEST_SETS.contains(s)) return true;
        boolean embers = false, sorcery = false;
        for (String id : s.typeIds) {
            if (id.startsWith("embers.")) embers = true;
            else if (id.startsWith("sorcery.")) sorcery = true;
        }
        return embers && sorcery;
    }

    /** The distinct hybrid sets active on the player's chest, legs and boots. */
    public static Set<SocketSet> hybridSets(EntityPlayer p) {
        Set<SocketSet> l = null;
        ItemStack[] a = p.inventory.armorInventory;
        for (int i = 0; i < 3; i++) {
            if (!SocketHosts.hasHeat(a[i])) continue;
            for (SocketHosts.Active act : SocketHosts.effects(a[i])) if (act.set != null && isHybrid(act.set)) {
                if (l == null) l = new LinkedHashSet<>();
                l.add(act.set);
            }
        }
        return l == null ? Collections.emptySet() : l;
    }

    /** The crown the player wears, or null. */
    public static ItemStack worn(EntityPlayer p) {
        ItemStack h = p.inventory.armorInventory[3];
        return h != null && h.getItem() instanceof ItemConfluenceCrown ? h : null;
    }

    /** One count (once a second, from the worn crown): wakes it or lets it sleep; returns whether it is awake. */
    public static boolean update(EntityPlayer p, ItemStack crown) {
        boolean awake = crown != null && SocketHosts.socketsWork(crown)
            && hybridSets(p).size() >= UevConfig.crownSets
            && EmberItems.take(p, UevConfig.crownEmber, false);
        if (awake) {
            if (!AWAKE.containsKey(p)) woke++;
            AWAKE.put(p, p.worldObj.getTotalWorldTime());
        } else AWAKE.remove(p);
        if (crown != null && isAwakeTag(crown) != awake) {
            if (!crown.hasTagCompound()) crown.setTagCompound(new NBTTagCompound());
            crown.getTagCompound()
                .setBoolean(TAG, awake);
        }
        return awake;
    }

    /** Is the player's crown awake (counted within the last two seconds, and still worn)? */
    public static boolean awake(EntityPlayer p) {
        Long t = AWAKE.get(p);
        return t != null && p.worldObj.getTotalWorldTime() - t <= 40 && worn(p) != null;
    }

    /** The tooltip's flag (the server's last count). */
    public static boolean isAwakeTag(ItemStack crown) {
        return crown != null && crown.hasTagCompound()
            && crown.getTagCompound()
                .getBoolean(TAG);
    }

    /** A blow of {@code damage} taken by a player whose crown is awake. */
    public static float taken(float damage) {
        return (float) (damage * (1 - Math.max(0, Math.min(0.9, UevConfig.crownCut))));
    }

    /** A melee blow of {@code damage} dealt by a player whose crown is awake. */
    public static float dealt(float damage) {
        return (float) (damage * (1 + Math.max(0, Math.min(1, UevConfig.crownBoost))));
    }

    /** The crown's bonus on blows (after the socket effects, which run at LOW). */
    public static final class Events {

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void hurt(LivingHurtEvent e) {
            if (SocketEvents.busy() || e.entityLiving.worldObj.isRemote) return;
            if (e.entityLiving instanceof EntityPlayer p && awake(p) && !e.source.isUnblockable()) {
                e.ammount = taken(e.ammount);
                blows++;
            }
            if (e.source.getEntity() instanceof EntityPlayer p && e.source.getSourceOfDamage() == p && awake(p)) {
                e.ammount = dealt(e.ammount);
                blows++;
            }
        }
    }
}
