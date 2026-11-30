package com.valier.magic.sorcery.gear;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import com.valier.magic.confluence.gear.Invocation;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The twelve star Forms of the Confluence Gauntlet (1.3): where a cast reaches. Each finds its hits (one entity box
 * query)
 * and calls the plate's ember Force for each; the Force checks team, PvP and claims. Forms never pass the caster to a
 * Force but Ward. Lasting Forms (Mark, Snare, Orbit) are kept in small lists, looked at every 5 ticks, capped per
 * player.
 */
public final class StarForms {

    private StarForms() {}

    static final List<Lasting> LASTING = new ArrayList<>();
    static final int MAX_LASTING_PER_PLAYER = 3;

    public static void register() {
        form("bolt", 1, (p, f, pw) -> { // a projectile: the first creature on the line, else the block it reaches
            EntityLivingBase t = StarTargets.looked(p, 24);
            if (t != null) {
                f.apply(p, t, pw);
                return 1;
            }
            return block(p, f, pw, 24);
        });
        form("touch", 0.75, (p, f, pw) -> {
            EntityLivingBase t = StarTargets.looked(p, 4.5);
            if (t != null) {
                f.apply(p, t, pw);
                return 1;
            }
            return block(p, f, pw, 4.5);
        });
        form("beam", 1.5, (p, f, pw) -> { // every creature on a 16-block line, then the block at its end
            int hits = 0;
            for (EntityLivingBase l : StarTargets.around(p, 16)) if (StarTargets.onLine(p, l, 0.8)) {
                f.apply(p, l, pw);
                hits++;
            }
            return hits + block(p, f, pw, 16);
        });
        form("ward", 1, (p, f, pw) -> {
            f.apply(p, p, pw);
            return 1;
        });
        form("burst", 1.5, (p, f, pw) -> { // everything within 4 blocks, and the ground under the caster
            int hits = 0;
            for (EntityLivingBase l : StarTargets.around(p, 4)) {
                f.apply(p, l, pw);
                hits++;
            }
            f.applyBlock(p, p.worldObj, floor(p.posX), floor(p.boundingBox.minY) - 1, floor(p.posZ), pw);
            return hits + 1;
        });
        form("mark", 1.25, (p, f, pw) -> { // the target now, and again when it next takes damage (30 s)
            EntityLivingBase t = StarTargets.looked(p, 16);
            if (t == null) return 0;
            f.apply(p, t, pw);
            add(new Lasting(Lasting.MARK, p, f, pw, t, 0, 0, 0, 600));
            return 1;
        });
        form("wave", 1.5, (p, f, pw) -> { // a widening cone 8 blocks ahead
            int hits = 0;
            for (EntityLivingBase l : StarTargets.around(p, 8)) if (StarTargets.inCone(p, l, 0.85)) {
                f.apply(p, l, pw);
                hits++;
            }
            return hits;
        });
        form("skyfall", 2, (p, f, pw) -> { // from above, at a point within 24 blocks that sees the sky
            MovingObjectPosition m = StarTargets.block(p, 24);
            if (m == null || !p.worldObj.canBlockSeeTheSky(m.blockX, m.blockY + 1, m.blockZ)) return 0;
            int hits = 1;
            f.applyBlock(p, p.worldObj, m.blockX, m.blockY, m.blockZ, pw);
            AxisAlignedBB box = AxisAlignedBB
                .getBoundingBox(m.blockX - 2, m.blockY, m.blockZ - 2, m.blockX + 3, m.blockY + 4, m.blockZ + 3);
            for (Object o : p.worldObj.getEntitiesWithinAABBExcludingEntity(p, box))
                if (o instanceof EntityLivingBase l) {
                    f.apply(p, l, pw);
                    hits++;
                }
            return hits;
        });
        form("chain", 1.75, (p, f, pw) -> { // a target, then up to three more, each within 5 blocks of the last
            EntityLivingBase t = StarTargets.looked(p, 16);
            if (t == null) return 0;
            List<EntityLivingBase> near = StarTargets.around(p, 32);
            Set<Entity> hit = new HashSet<>();
            int hits = 0;
            for (EntityLivingBase at = t; at != null && hits < 4;) {
                f.apply(p, at, pw);
                hit.add(at);
                hits++;
                EntityLivingBase next = null;
                double best = 25;
                for (EntityLivingBase l : near) {
                    if (hit.contains(l) || l.isDead) continue;
                    double d = l.getDistanceSqToEntity(at);
                    if (d < best) {
                        best = d;
                        next = l;
                    }
                }
                at = next;
            }
            return hits;
        });
        form("snare", 1, (p, f, pw) -> { // a spot on the ground: the first creature to step on it within 30 s
            MovingObjectPosition m = StarTargets.block(p, 8);
            if (m == null) return 0;
            add(new Lasting(Lasting.SNARE, p, f, pw, null, m.blockX, m.blockY, m.blockZ, 600));
            return 1;
        });
        form("orbit", 1.5, (p, f, pw) -> { // three motes circle the caster for 10 s, each hitting once
            add(new Lasting(Lasting.ORBIT, p, f, pw, null, 0, 0, 0, 200));
            return 1;
        });
        form("nova", 3, (p, f, pw) -> { // everything within 8 blocks and the ground under each (at most 64 blocks)
            int hits = 0, blocks = 0;
            for (EntityLivingBase l : StarTargets.around(p, 8)) {
                f.apply(p, l, pw);
                hits++;
                if (blocks < 64) {
                    f.applyBlock(p, p.worldObj, floor(l.posX), floor(l.boundingBox.minY) - 1, floor(l.posZ), pw);
                    blocks++;
                }
            }
            return hits;
        });
        Events e = new Events();
        MinecraftForge.EVENT_BUS.register(e);
        FMLCommonHandler.instance()
            .bus()
            .register(e);
    }

    interface Cast {

        int cast(EntityPlayer p, Invocation.Force f, double power);
    }

    private static void form(String name, double cost, Cast c) {
        Invocation.registerForm(new Invocation.Form() {

            @Override
            public String id() {
                return "sorcery." + name;
            }

            @Override
            public int cast(EntityPlayer caster, Invocation.Force force, double power) {
                return caster.worldObj.isRemote ? 0 : c.cast(caster, force, power);
            }

            @Override
            public double costMult() {
                return cost;
            }
        });
    }

    static int block(EntityPlayer p, Invocation.Force f, double pw, double range) {
        MovingObjectPosition m = StarTargets.block(p, range);
        if (m == null) return 0;
        f.applyBlock(p, p.worldObj, m.blockX, m.blockY, m.blockZ, pw);
        return 1;
    }

    static int floor(double d) {
        return MathHelper.floor_double(d);
    }

    static void add(Lasting l) {
        int mine = 0;
        for (Lasting o : LASTING) if (o.caster.equals(l.caster)) mine++;
        if (mine >= MAX_LASTING_PER_PLAYER)
            for (Iterator<Lasting> it = LASTING.iterator(); it.hasNext();) if (it.next().caster.equals(l.caster)) {
                it.remove(); // the oldest goes
                break;
            }
        LASTING.add(l);
    }

    /** A Form still working after its cast: a mark, a snare or an orbit. */
    static final class Lasting {

        static final int MARK = 0, SNARE = 1, ORBIT = 2;
        final int kind;
        final UUID caster;
        final World world;
        final Invocation.Force force;
        final double power;
        final EntityLivingBase target;
        final int x, y, z;
        long ends;
        int motes = 3;
        final Set<Entity> struck = new HashSet<>();

        Lasting(int kind, EntityPlayer p, Invocation.Force force, double power, EntityLivingBase target, int x, int y,
            int z, int ticks) {
            this.kind = kind;
            this.caster = p.getUniqueID();
            this.world = p.worldObj;
            this.force = force;
            this.power = power;
            this.target = target;
            this.x = x;
            this.y = y;
            this.z = z;
            this.ends = p.worldObj.getTotalWorldTime() + ticks;
        }

        EntityPlayer player() {
            return world.func_152378_a(caster);
        }
    }

    /** Lasting Forms: snares and orbits looked at every 5 ticks, marks on the target's next hurt. */
    public static final class Events {

        private boolean inMark;

        @SubscribeEvent
        public void tick(TickEvent.ServerTickEvent e) {
            if (e.phase != TickEvent.Phase.END || LASTING.isEmpty()) return;
            for (Iterator<Lasting> it = LASTING.iterator(); it.hasNext();) {
                Lasting l = it.next();
                if (l.world.getTotalWorldTime() % 5 != 0) continue;
                EntityPlayer p = l.player();
                if (p == null || l.world.getTotalWorldTime() > l.ends) {
                    it.remove();
                    continue;
                }
                if (l.kind == Lasting.SNARE) {
                    if (!l.world.blockExists(l.x, l.y, l.z)) continue;
                    AxisAlignedBB box = AxisAlignedBB.getBoundingBox(l.x, l.y + 1, l.z, l.x + 1, l.y + 2.5, l.z + 1);
                    for (Object o : l.world.getEntitiesWithinAABBExcludingEntity(p, box))
                        if (o instanceof EntityLivingBase t) {
                            l.force.apply(p, t, l.power);
                            it.remove();
                            break;
                        }
                } else if (l.kind == Lasting.ORBIT) {
                    if (p.worldObj != l.world) {
                        it.remove();
                        continue;
                    }
                    for (EntityLivingBase t : StarTargets.around(p, 2.5)) {
                        if (l.motes <= 0) break;
                        if (l.struck.contains(t) || !StarTargets.foe(p, t) && !l.force.helpful()) continue;
                        l.force.apply(p, t, l.power);
                        l.struck.add(t);
                        l.motes--;
                    }
                    if (l.motes <= 0) it.remove();
                }
            }
        }

        @SubscribeEvent
        public void hurt(LivingHurtEvent e) {
            if (LASTING.isEmpty() || inMark || e.entityLiving.worldObj.isRemote) return;
            for (Iterator<Lasting> it = LASTING.iterator(); it.hasNext();) {
                Lasting l = it.next();
                if (l.kind != Lasting.MARK || l.target != e.entityLiving) continue;
                it.remove();
                EntityPlayer p = l.player();
                if (p == null) return;
                inMark = true; // a Force that deals damage must not set the mark off again
                try {
                    l.force.apply(p, l.target, l.power);
                } finally {
                    inMark = false;
                }
                return;
            }
        }
    }
}
