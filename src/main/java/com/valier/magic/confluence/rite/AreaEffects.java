package com.valier.magic.confluence.rite;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.EnderTeleportEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;

import com.valier.magic.confluence.Teams;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * The areas of the Vigils that act through events instead of steps: no hostile spawns (Hearthward, Eventide Watch), no
 * teleporting monsters (Stillness), less damage to the team (Sanctuary), faster Embers machines (Kindling). A Vigil
 * adds
 * its area when it starts and removes it when it ends; the lists are short (one active circle per chunk).
 */
public final class AreaEffects {

    private AreaEffects() {}

    public enum Kind {
        NO_SPAWNS,
        STILLNESS,
        SANCTUARY,
        KINDLING
    }

    public static final class Area {

        public final Kind kind;
        public final int x, y, z, reach;
        public final String team;

        Area(Kind kind, int x, int y, int z, int reach, String team) {
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.z = z;
            this.reach = reach;
            this.team = team;
        }

        public boolean covers(double px, double py, double pz) {
            double dx = px - (x + 0.5), dz = pz - (z + 0.5);
            return dx * dx + dz * dz <= (double) reach * reach && Math.abs(py - y) <= Math.max(16, reach);
        }
    }

    private static final Map<World, List<Area>> AREAS = new WeakHashMap<>();
    public static final AreaEffects.Events EVENTS = new Events();
    /** Self-tests: spawns refused. */
    public static long spawnsRefused;

    public static void add(World w, Kind k, int x, int y, int z, int reach, String team) {
        remove(w, k, x, y, z);
        AREAS.computeIfAbsent(w, a -> new ArrayList<>())
            .add(new Area(k, x, y, z, reach, team));
    }

    public static void remove(World w, Kind k, int x, int y, int z) {
        List<Area> l = AREAS.get(w);
        if (l != null) l.removeIf(a -> a.kind == k && a.x == x && a.y == y && a.z == z);
    }

    /** Every area of the stone at (x, y, z) (its chunk unloads). */
    public static void removeAt(World w, int x, int y, int z) {
        List<Area> l = w == null ? null : AREAS.get(w);
        if (l != null) l.removeIf(a -> a.x == x && a.y == y && a.z == z);
    }

    /** The first area of this kind covering the point, or null. */
    public static Area at(World w, Kind k, double x, double y, double z) {
        List<Area> l = AREAS.get(w);
        if (l == null) return null;
        for (Area a : l) if (a.kind == k && a.covers(x, y, z)) return a;
        return null;
    }

    public static List<Area> all(World w) {
        List<Area> l = AREAS.get(w);
        return l == null ? new ArrayList<>() : new ArrayList<>(l);
    }

    public static final class Events {

        @SubscribeEvent(priority = EventPriority.HIGH)
        public void checkSpawn(LivingSpawnEvent.CheckSpawn e) {
            if (e.world.isRemote || !(e.entityLiving instanceof IMob)) return;
            if (at(e.world, Kind.NO_SPAWNS, e.x, e.y, e.z) != null) {
                e.setResult(Event.Result.DENY);
                spawnsRefused++;
            }
        }

        @SubscribeEvent
        public void teleport(EnderTeleportEvent e) {
            EntityLivingBase m = e.entityLiving;
            if (m.worldObj.isRemote || !(m instanceof IMob)) return;
            if (at(m.worldObj, Kind.STILLNESS, m.posX, m.posY, m.posZ) != null) e.setCanceled(true);
        }

        @SubscribeEvent
        public void hurt(LivingHurtEvent e) {
            if (!(e.entityLiving instanceof EntityPlayer p) || p.worldObj.isRemote) return;
            Area a = at(p.worldObj, Kind.SANCTUARY, p.posX, p.posY, p.posZ);
            if (a != null && a.team.equals(Teams.of(p.getUniqueID())))
                e.ammount *= (float) (1 - com.valier.magic.confluence.ConfluenceConfig.sanctuaryCut);
        }
    }
}
