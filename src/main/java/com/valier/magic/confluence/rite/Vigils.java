package com.valier.magic.confluence.rite;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSapling;
import net.minecraft.block.IGrowable;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraftforge.common.IPlantable;

import com.valier.magic.confluence.ConfluenceConfig;
import com.valier.magic.confluence.ICircle;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.confluence.Teams;
import com.valier.magic.confluence.tile.TilePlinth;
import com.valier.magic.socket.SocketHosts;

/** Embers' area Vigils, each paid per second and bounded per step (at most 64 blocks, one entity box query). */
public final class Vigils {

    private Vigils() {}

    private static AxisAlignedBB box(ICircle c, int r) {
        return AxisAlignedBB.getBoundingBox(c.x() - r, c.y() - 16, c.z() - r, c.x() + r + 1, c.y() + 16, c.z() + r + 1);
    }

    /** A Vigil whose effect is an event area (spawns, teleports, damage, machine speed). */
    abstract static class AreaVigil extends ConfluenceRite {

        final AreaEffects.Kind area;

        AreaVigil(String name, int sigil, int tier, int ring, double cost, AreaEffects.Kind area, Object... foci) {
            super(name, sigil, RiteKind.VIGIL, tier, ring, cost, foci);
            this.area = area;
        }

        abstract int reach(ICircle c);

        @Override
        public void begin(ICircle c) {
            AreaEffects.add(c.world(), area, c.x(), c.y(), c.z(), reach(c), c.ownerTeam());
        }

        @Override
        public int step(ICircle c, long now) {
            AreaEffects.add(c.world(), area, c.x(), c.y(), c.z(), reach(c), c.ownerTeam()); // also after a reload
            return act(c) ? 20 : 100;
        }

        /** Per-second work besides the area; true if it needs to run each second. */
        boolean act(ICircle c) {
            return false;
        }

        @Override
        public void end(ICircle c) {
            AreaEffects.remove(c.world(), area, c.x(), c.y(), c.z());
        }

        @Override
        public void describe(ICircle c, List<String> lines) {
            lines.add("valiermagic.confluence.waila.reach|" + reach(c));
        }
    }

    /** No hostile spawns within 16 blocks (LV). */
    public static final class Hearthward extends AreaVigil {

        public Hearthward() {
            super("hearthward", 1, 1, 1, 1, AreaEffects.Kind.NO_SPAWNS);
        }

        @Override
        int reach(ICircle c) {
            return c.reach(ConfluenceConfig.hearthwardReach, tier);
        }
    }

    /** No hostile spawns within 64 blocks (UV). */
    public static final class EventideWatch extends AreaVigil {

        public EventideWatch() {
            super("eventide_watch", 12, 8, 4, 1, AreaEffects.Kind.NO_SPAWNS);
        }

        @Override
        int reach(ICircle c) {
            return Math.min(64, ConfluenceConfig.eventideReach);
        }
    }

    /** Monsters within reach move at half speed and cannot teleport (IV). */
    public static final class Stillness extends AreaVigil {

        public Stillness() {
            super("stillness", 8, 5, 3, 1, AreaEffects.Kind.STILLNESS);
        }

        @Override
        int reach(ICircle c) {
            return c.reach(tier);
        }

        @Override
        boolean act(ICircle c) {
            int r = reach(c);
            // slowness III is -45%: about half speed
            int amp = ConfluenceConfig.stillnessSlow <= 0.55 ? 2 : ConfluenceConfig.stillnessSlow <= 0.7 ? 1 : 0;
            for (Object o : c.world()
                .getEntitiesWithinAABB(net.minecraft.entity.EntityLiving.class, box(c, r))) {
                net.minecraft.entity.EntityLiving e = (net.minecraft.entity.EntityLiving) o;
                if (e instanceof IMob && within(c, e.posX, e.posZ, r))
                    e.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 60, amp, true));
            }
            return true;
        }
    }

    /** The owner's team regenerates and takes 20% less damage within reach (LuV). */
    public static final class Sanctuary extends AreaVigil {

        public Sanctuary() {
            super("sanctuary", 9, 6, 3, 1, AreaEffects.Kind.SANCTUARY);
        }

        @Override
        int reach(ICircle c) {
            return c.reach(tier);
        }

        @Override
        boolean act(ICircle c) {
            int r = reach(c);
            String team = c.ownerTeam();
            for (Object o : c.world()
                .getEntitiesWithinAABB(EntityPlayer.class, box(c, r))) {
                EntityPlayer p = (EntityPlayer) o;
                if (within(c, p.posX, p.posZ, r) && team.equals(Teams.of(p.getUniqueID())))
                    p.addPotionEffect(new PotionEffect(Potion.regeneration.id, 60, 0, true));
            }
            return true;
        }
    }

    /** Embers machines within reach run 25% faster (never GT machines) (MV). */
    public static final class Kindling extends AreaVigil {

        public Kindling() {
            super("kindling", 5, 2, 1, 1, AreaEffects.Kind.KINDLING);
        }

        @Override
        int reach(ICircle c) {
            return c.reach(tier);
        }
    }

    /** Every Confluence Stone of the owner's team within 64 blocks shares this stone's stores (UHV). */
    public static final class ConfluenceField extends ConfluenceRite {

        public ConfluenceField() {
            super("confluence_field", 14, RiteKind.VIGIL, 9, 5, 1);
        }

        @Override
        public int step(ICircle c, long now) {
            return 200;
        }
    }

    /** Crops and saplings within reach grow about twice as fast (MV). */
    public static final class Greening extends ConfluenceRite {

        public Greening() {
            super("greening", 3, RiteKind.VIGIL, 2, 1, 1);
        }

        /** Self-tests: extra growth ticks given. */
        public static long ticksGiven;

        @Override
        public int step(ICircle c, long now) {
            World w = c.world();
            int r = c.reach(tier), side = 2 * r + 1, columns = side * side;
            int cur = c.riteData()
                .getInteger("Cur");
            // one random tick per plant per vanilla interval (3 per 4096 blocks a tick): the chance over one pass
            int passTicks = (columns + 63) / 64 * 20;
            double chance = Math.min(1, passTicks * 3.0 / 4096.0);
            int ops = 0;
            for (int n = 0; n < 64; n++) {
                int i = (cur + n) % columns;
                int x = c.x() - r + i % side, z = c.z() - r + i / side;
                if (!within(c, x + 0.5, z + 0.5, r) || !w.blockExists(x, c.y(), z)) continue;
                for (int y = c.y() + 6; y >= c.y() - 3 && ops < 64; y--) {
                    Block b = w.getBlock(x, y, z);
                    if (b.isAir(w, x, y, z)) continue;
                    if ((b instanceof IGrowable || b instanceof IPlantable || b instanceof BlockSapling)
                        && b.getTickRandomly()) {
                        if (w.rand.nextDouble() < chance) {
                            b.updateTick(w, x, y, z, w.rand);
                            ticksGiven++;
                            ops++;
                        }
                    }
                }
            }
            c.riteData()
                .setInteger("Cur", (cur + 64) % columns);
            return 20;
        }
    }

    /** Dropped items within reach go into the stone (or its hatch) (MV). */
    public static final class Lodestar extends ConfluenceRite {

        public Lodestar() {
            super("lodestar", 4, RiteKind.VIGIL, 2, 1, 1);
        }

        @Override
        public int step(ICircle c, long now) {
            int r = c.reach(tier), moved = 0;
            for (Object o : c.world()
                .getEntitiesWithinAABB(EntityItem.class, box(c, r))) {
                if (moved >= ConfluenceConfig.lodestarItems) break;
                EntityItem e = (EntityItem) o;
                if (e.isDead || e.delayBeforeCanPickup > 0 || !within(c, e.posX, e.posZ, r)) continue;
                ItemStack s = e.getEntityItem();
                if (s == null) continue;
                ItemStack copy = s.copy();
                if (c.output(copy)) e.setDead();
                else {
                    s.stackSize = copy.stackSize;
                    e.setEntityItemStack(s);
                    break; // full
                }
                moved++;
            }
            return 20;
        }
    }

    /** Socket hosts on the plinths fill with heat (LV). */
    public static final class Tempering extends ConfluenceRite {

        public Tempering() {
            super("tempering", 2, RiteKind.VIGIL, 1, 1, 1);
        }

        @Override
        public int step(ICircle c, long now) {
            long last = c.riteData()
                .getLong("Last");
            int secs = last == 0 ? 1 : (int) Math.max(1, Math.min(60, (now - last) / 20));
            c.riteData()
                .setLong("Last", now);
            int heat = (int) Math.round(ConfluenceConfig.tempHeat * c.power(tier) * secs);
            for (ChunkCoordinates p : c.plinths()) {
                TileEntity te = c.world()
                    .getTileEntity(p.posX, p.posY, p.posZ);
                if (!(te instanceof TilePlinth pl) || pl.item() == null) continue;
                ItemStack s = pl.item()
                    .copy();
                if (!SocketHosts.hasHeat(s)) continue;
                SocketHosts.addHeat(s, heat);
                pl.setItem(s);
            }
            return 20;
        }
    }
}
