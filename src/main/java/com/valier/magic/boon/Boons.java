package com.valier.magic.boon;

import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.PlayerUseItemEvent;

import com.valier.magic.ValierMagic;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

/**
 * Valier boons (1.2, shared by both schools): timed personal effects kept in the player's data, not as potions, so
 * Valier Magic adds no potion ids. Elixirs, vapours and infusions give them; each school's effect code applies them
 * from
 * the events they change, asking {@link #level(EntityPlayer, String)}.
 * <ul>
 * <li>Kept in the player's Forge data (saved with the player, gone on death, as potions are).</li>
 * <li>Counted down once a second on the server; the client counts down by itself between updates.</li>
 * <li>Milk clears them, except steady ones (the Lead modifier).</li>
 * <li>A stronger boon replaces a weaker one; the same level keeps the longer time; a weaker one is ignored.</li>
 * <li>Cheap: one map per player, read from memory; the data is written only when something changes.</li>
 * </ul>
 */
public final class Boons {

    public static final String TAG = "ValierBoons";
    public static final SimpleNetworkWrapper NET = NetworkRegistry.INSTANCE.newSimpleChannel("vm_boons");
    static final Map<String, BoonType> TYPES = new LinkedHashMap<>();
    /** Each player's active boons, read from their data on first use. */
    private static final Map<EntityPlayer, Map<String, Active>> CACHE = new WeakHashMap<>();
    private static boolean started;

    /** One boon on a player. */
    public static final class Active {

        public int level, ticks;
        public boolean steady;

        Active(int level, int ticks, boolean steady) {
            this.level = level;
            this.ticks = ticks;
            this.steady = steady;
        }
    }

    private Boons() {}

    /** Called once by ValierMagic in preInit: the channel and the event handlers. */
    public static void preInit() {
        if (started) return;
        started = true;
        NET.registerMessage(BoonMessage.Handler.class, BoonMessage.class, 0, Side.CLIENT);
        Events ev = new Events();
        FMLCommonHandler.instance()
            .bus()
            .register(ev);
        MinecraftForge.EVENT_BUS.register(ev);
        if (FMLCommonHandler.instance()
            .getSide()
            .isClient()) com.valier.magic.boon.client.BoonHud.register();
        BoonSelfTest.register();
    }

    /** Registers a kind of boon (in preInit or init). */
    public static BoonType register(BoonType t) {
        if (TYPES.put(t.id, t) != null) ValierMagic.LOG.warn("[Boons] {} registered twice", t.id);
        return t;
    }

    public static BoonType type(String id) {
        return TYPES.get(id);
    }

    public static Map<String, BoonType> types() {
        return Collections.unmodifiableMap(TYPES);
    }

    // ---- giving and asking

    /** Gives a boon for {@code ticks} (server side); see the class rules for what an existing one does. */
    public static void give(EntityPlayer p, String id, int level, int ticks, boolean steady) {
        BoonType t = TYPES.get(id);
        if (p == null || p.worldObj.isRemote || t == null || level <= 0 || ticks <= 0) return;
        level = Math.min(level, t.maxLevel);
        Map<String, Active> m = active(p);
        Active a = m.get(id);
        if (a == null || level > a.level) m.put(id, new Active(level, ticks, steady));
        else if (level == a.level) {
            a.ticks = Math.max(a.ticks, ticks);
            a.steady |= steady;
        } else return;
        changed(p);
    }

    /** The boon's level on the player now (0 without it). Works on both sides (the client from the last update). */
    public static int level(EntityPlayer p, String id) {
        if (p == null) return 0;
        if (p.worldObj.isRemote) return com.valier.magic.boon.client.BoonHud.level(id);
        Active a = active(p).get(id);
        return a == null ? 0 : a.level;
    }

    /** Ticks left (0 without it), server side. */
    public static int ticksLeft(EntityPlayer p, String id) {
        Active a = p == null ? null : active(p).get(id);
        return a == null ? 0 : a.ticks;
    }

    /** Takes one boon away. */
    public static void clear(EntityPlayer p, String id) {
        if (p != null && !p.worldObj.isRemote && active(p).remove(id) != null) changed(p);
    }

    /** Takes every boon away; with {@code keepSteady}, steady ones stay (milk). */
    public static void clearAll(EntityPlayer p, boolean keepSteady) {
        if (p == null || p.worldObj.isRemote) return;
        boolean any = false;
        for (Iterator<Active> it = active(p).values()
            .iterator(); it.hasNext();) {
            Active a = it.next();
            if (keepSteady && a.steady) continue;
            it.remove();
            any = true;
        }
        if (any) changed(p);
    }

    /** The player's active boons, server side (a live view; don't change it). */
    public static Map<String, Active> all(EntityPlayer p) {
        return Collections.unmodifiableMap(active(p));
    }

    /** Counts every boon down by {@code ticks} (the server does it once a second); true when one ran out. */
    public static boolean tick(EntityPlayer p, int ticks) {
        Map<String, Active> m = active(p);
        if (m.isEmpty()) return false;
        boolean gone = false;
        for (Iterator<Active> it = m.values()
            .iterator(); it.hasNext();) {
            Active a = it.next();
            a.ticks -= ticks;
            if (a.ticks <= 0) {
                it.remove();
                gone = true;
            }
        }
        save(p, m); // the times are saved too, so a relog keeps what is left
        if (gone) sync(p);
        return gone;
    }

    /** Self-tests: drops the cached copy so the next call reads the player's data again. */
    public static void forget(EntityPlayer p) {
        CACHE.remove(p);
    }

    // ---- storage and sync

    static Map<String, Active> active(EntityPlayer p) {
        Map<String, Active> m = CACHE.get(p);
        if (m == null) {
            m = new LinkedHashMap<>();
            NBTTagList l = p.getEntityData()
                .getTagList(TAG, 10);
            for (int i = 0; i < l.tagCount(); i++) {
                NBTTagCompound t = l.getCompoundTagAt(i);
                String id = t.getString("Id");
                int lv = t.getInteger("Level"), ticks = t.getInteger("Ticks");
                if (!id.isEmpty() && lv > 0 && ticks > 0) m.put(id, new Active(lv, ticks, t.getBoolean("Steady")));
            }
            CACHE.put(p, m);
        }
        return m;
    }

    static void save(EntityPlayer p, Map<String, Active> m) {
        if (m.isEmpty()) {
            p.getEntityData()
                .removeTag(TAG);
            return;
        }
        NBTTagList l = new NBTTagList();
        for (Map.Entry<String, Active> e : m.entrySet()) {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("Id", e.getKey());
            t.setInteger("Level", e.getValue().level);
            t.setInteger("Ticks", e.getValue().ticks);
            if (e.getValue().steady) t.setBoolean("Steady", true);
            l.appendTag(t);
        }
        p.getEntityData()
            .setTag(TAG, l);
    }

    static void changed(EntityPlayer p) {
        save(p, active(p));
        sync(p);
    }

    static void sync(EntityPlayer p) {
        if (p instanceof EntityPlayerMP mp && mp.playerNetServerHandler != null
            && !(p instanceof net.minecraftforge.common.util.FakePlayer)) NET.sendTo(new BoonMessage(active(p)), mp);
    }

    /** Server events: the countdown, milk, and a full update on login, respawn and dimension change. */
    public static final class Events {

        @SubscribeEvent
        public void tick(TickEvent.PlayerTickEvent e) {
            if (e.phase != TickEvent.Phase.END || e.player.worldObj.isRemote) return;
            if ((e.player.ticksExisted + (e.player.getEntityId() & 0x0F)) % 20 != 0) return;
            if (!active(e.player).isEmpty()) Boons.tick(e.player, 20);
        }

        @SubscribeEvent
        public void milk(PlayerUseItemEvent.Finish e) {
            if (e.item != null && e.item.getItem() == Items.milk_bucket && !e.entityPlayer.worldObj.isRemote)
                clearAll(e.entityPlayer, true);
        }

        @SubscribeEvent
        public void login(PlayerEvent.PlayerLoggedInEvent e) {
            sync(e.player);
        }

        @SubscribeEvent
        public void respawn(PlayerEvent.PlayerRespawnEvent e) {
            sync(e.player);
        }

        @SubscribeEvent
        public void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
            sync(e.player);
        }
    }
}
