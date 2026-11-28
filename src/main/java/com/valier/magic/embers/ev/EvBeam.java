package com.valier.magic.embers.ev;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;

import com.valier.magic.embers.net.EmbersNet;

/**
 * Ember beams for the EV weapons and the Focal Lens: a straight line from the shooter's eyes, stopped by the first
 * solid block, hitting the first creature on it. No entity is spawned; a few glow puffs mark the beam.
 */
final class EvBeam {

    private EvBeam() {}

    /** Where a beam ends and what it hit. */
    static final class Hit {

        final Vec3 start, end;
        final EntityLivingBase entity;

        Hit(Vec3 start, Vec3 end, EntityLivingBase entity) {
            this.start = start;
            this.end = end;
            this.entity = entity;
        }
    }

    static Vec3 eyes(EntityLivingBase e) {
        return Vec3.createVectorHelper(e.posX, e.posY + e.getEyeHeight(), e.posZ);
    }

    /** Traces a beam of {@code range} blocks from the shooter's eyes along its look. */
    static Hit trace(EntityLivingBase shooter, double range) {
        World w = shooter.worldObj;
        Vec3 start = eyes(shooter), look = shooter.getLookVec();
        Vec3 end = start.addVector(look.xCoord * range, look.yCoord * range, look.zCoord * range);
        MovingObjectPosition block = w.func_147447_a(
            Vec3.createVectorHelper(start.xCoord, start.yCoord, start.zCoord),
            Vec3.createVectorHelper(end.xCoord, end.yCoord, end.zCoord),
            false,
            true,
            false);
        if (block != null && block.hitVec != null) end = block.hitVec;
        AxisAlignedBB box = AxisAlignedBB
            .getBoundingBox(
                Math.min(start.xCoord, end.xCoord),
                Math.min(start.yCoord, end.yCoord),
                Math.min(start.zCoord, end.zCoord),
                Math.max(start.xCoord, end.xCoord),
                Math.max(start.yCoord, end.yCoord),
                Math.max(start.zCoord, end.zCoord))
            .expand(1, 1, 1);
        EntityLivingBase best = null;
        double bestD = Double.MAX_VALUE;
        Vec3 bestAt = null;
        @SuppressWarnings("unchecked")
        List<Entity> list = w.getEntitiesWithinAABBExcludingEntity(shooter, box);
        for (Entity e : list) {
            if (!(e instanceof EntityLivingBase l) || !e.canBeCollidedWith() || l.isDead || l.getHealth() <= 0)
                continue;
            AxisAlignedBB bb = e.boundingBox.expand(0.3, 0.3, 0.3);
            MovingObjectPosition m = bb.calculateIntercept(start, end);
            Vec3 at = m != null ? m.hitVec : bb.isVecInside(start) ? start : null;
            if (at == null) continue;
            double d = start.distanceTo(at);
            if (d < bestD) {
                bestD = d;
                best = l;
                bestAt = at;
            }
        }
        return new Hit(start, best != null ? bestAt : end, best);
    }

    /** Glow puffs along the beam, at most {@code max} (one packet each, to players within 48 blocks). */
    static void show(World w, Vec3 a, Vec3 b, int max) {
        double len = a.distanceTo(b);
        int n = (int) Math.max(1, Math.min(max, len / 3));
        for (int i = 1; i <= n; i++) {
            double f = i / (double) n;
            EmbersNet.fx(
                w,
                1,
                a.xCoord + (b.xCoord - a.xCoord) * f,
                a.yCoord + (b.yCoord - a.yCoord) * f,
                a.zCoord + (b.zCoord - a.zCoord) * f);
        }
    }

    /** May this beam or blast harm that creature? Never the shooter, never another player. */
    static boolean target(EntityLivingBase shooter, EntityLivingBase e) {
        return e != shooter && !(e instanceof EntityPlayer) && !e.isDead;
    }
}
