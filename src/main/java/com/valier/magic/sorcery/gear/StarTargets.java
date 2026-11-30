package com.valier.magic.sorcery.gear;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;

import com.valier.magic.confluence.gear.ConfluenceForces;
import com.valier.magic.socket.SocketEvents;

/**
 * Targeting for Sorcery's gear (abilities and Forms), bounded as the gear rules ask: every query is one entity box
 * around the player, then filtered by distance, cone or line. Harm goes through Embers' rule ({@link
 * ConfluenceForces#mayHarm}: never the caster's team, another player only with PvP on) and is halved against players
 * (the user's call for PvP).
 */
public final class StarTargets {

    private StarTargets() {}

    /** Living entities (not the player) within {@code range}: one box query. */
    public static List<EntityLivingBase> around(EntityPlayer p, double range) {
        List<EntityLivingBase> out = new ArrayList<>();
        AxisAlignedBB box = p.boundingBox.expand(range, range, range);
        for (Object o : p.worldObj.getEntitiesWithinAABBExcludingEntity(p, box))
            if (o instanceof EntityLivingBase l && !l.isDead
                && l.getHealth() > 0
                && l.getDistanceSqToEntity(p) <= range * range) out.add(l);
        return out;
    }

    static Vec3 eyes(EntityPlayer p) {
        return Vec3.createVectorHelper(p.posX, p.posY + p.getEyeHeight(), p.posZ);
    }

    /** True when {@code e} lies within the cone of half-angle whose cosine is {@code cos} along the player's look. */
    public static boolean inCone(EntityPlayer p, Entity e, double cos) {
        Vec3 look = p.getLookVec(), eye = eyes(p);
        Vec3 to = Vec3.createVectorHelper(e.posX - eye.xCoord, e.posY + e.height / 2 - eye.yCoord, e.posZ - eye.zCoord);
        double len = to.lengthVector();
        return len < 0.01 || look.dotProduct(to) / len >= cos;
    }

    /** True when the look line from the eyes passes within {@code width} of {@code e}'s middle, ahead of the player. */
    public static boolean onLine(EntityPlayer p, Entity e, double width) {
        Vec3 look = p.getLookVec(), eye = eyes(p);
        double tx = e.posX - eye.xCoord, ty = e.posY + e.height / 2 - eye.yCoord, tz = e.posZ - eye.zCoord;
        double along = tx * look.xCoord + ty * look.yCoord + tz * look.zCoord;
        if (along <= 0) return false;
        double px = tx - look.xCoord * along, py = ty - look.yCoord * along, pz = tz - look.zCoord * along;
        return px * px + py * py + pz * pz <= (width + e.width / 2) * (width + e.width / 2);
    }

    /** The nearest living entity on the look line within {@code range}, or null. */
    public static EntityLivingBase looked(EntityPlayer p, double range) {
        EntityLivingBase best = null;
        double bestD = Double.MAX_VALUE;
        double wall = blockDistance(p, range);
        for (EntityLivingBase l : around(p, range)) {
            if (!onLine(p, l, 0.6)) continue;
            double d = l.getDistanceToEntity(p);
            if (d < bestD && d <= wall + 1) {
                bestD = d;
                best = l;
            }
        }
        return best;
    }

    /** The block the player looks at within {@code range} (null if none). */
    public static MovingObjectPosition block(EntityPlayer p, double range) {
        Vec3 eye = eyes(p), look = p.getLookVec();
        Vec3 end = eye.addVector(look.xCoord * range, look.yCoord * range, look.zCoord * range);
        MovingObjectPosition m = p.worldObj.func_147447_a(eye, end, false, true, false);
        return m != null && m.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK ? m : null;
    }

    static double blockDistance(EntityPlayer p, double range) {
        MovingObjectPosition m = block(p, range);
        return m == null ? range : eyes(p).distanceTo(m.hitVec);
    }

    /** May the player harm this entity (Embers' rule)? */
    public static boolean foe(EntityPlayer p, Entity e) {
        return ConfluenceForces.mayHarm(p, e);
    }

    /** Harms a foe as the player, without setting off socket effects again; half against players. */
    public static float harm(EntityPlayer p, EntityLivingBase t, float damage) {
        if (!foe(p, t)) return 0;
        float amount = t instanceof EntityPlayer ? damage / 2 : damage;
        float[] dealt = { 0 };
        SocketEvents.quietly(() -> {
            float before = t.getHealth();
            int pause = t.hurtResistantTime;
            t.hurtResistantTime = 0;
            if (t.attackEntityFrom(DamageSource.causePlayerDamage(p), amount))
                dealt[0] = Math.max(0, before - t.getHealth());
            if (dealt[0] == 0) t.hurtResistantTime = pause;
        });
        return dealt[0];
    }
}
