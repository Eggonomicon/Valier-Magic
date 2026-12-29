package com.valier.magic.confluence.client.art;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.client.Minecraft;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.valier.magic.confluence.RingShape;
import com.valier.magic.confluence.athanor.AthanorShape;
import com.valier.magic.confluence.athanor.TileAthanor;
import com.valier.magic.confluence.engine.TileConfluenceEngine;
import com.valier.magic.confluence.tile.TileConfluenceStone;
import com.valier.magic.forgecraft.TileGrandForge;
import com.valier.magic.sorcery.altar.TileCelestialAltar;

/**
 * Which blocks stand in a finished multiblock, so they draw nothing and its controller draws the whole model. Kept
 * from the controllers' synced state (client thread); chunk builds only look it up.
 */
public final class Formed {

    private Formed() {}

    private static final Map<Long, TileEntity> CLAIMS = new ConcurrentHashMap<>();
    /** Each formed controller's cells, x, y, z after one another. */
    private static final Map<TileEntity, int[]> OWNERS = new IdentityHashMap<>();

    private static long key(int x, int y, int z) {
        return ((long) (x & 0x3FFFFFF)) << 38 | ((long) (z & 0x3FFFFFF)) << 12 | (y & 0xFFF);
    }

    /** The controller whose formed model covers this block, or null. */
    public static TileEntity at(int x, int y, int z) {
        if (CLAIMS.isEmpty()) return null;
        TileEntity t = CLAIMS.get(key(x, y, z));
        return t == null || t.isInvalid() || t.getWorldObj() != Minecraft.getMinecraft().theWorld ? null : t;
    }

    public static boolean formed(TileEntity controller) {
        return at(controller.xCoord, controller.yCoord, controller.zCoord) == controller;
    }

    /** The formed model's id, or null. */
    public static String model(TileEntity te) {
        if (te instanceof TileAthanor a) return !a.formed() ? null : a.grand() ? "grand_athanor" : "athanor";
        if (te instanceof TileGrandForge g) return g.formed() ? "grand_forge" : null;
        if (te instanceof TileConfluenceStone s)
            return s.ring() > 0 ? "confluence_stone_" + Math.min(5, s.ring()) : null;
        if (te instanceof TileConfluenceEngine e) return e.formed() ? "confluence_engine" : null;
        if (te instanceof TileCelestialAltar c) return c.shownFormed() ? "celestial_altar_formed" : null;
        return null;
    }

    private static int[] cells(TileEntity te) {
        if (te.isInvalid() || model(te) == null) return null;
        List<int[]> l = new ArrayList<>();
        l.add(new int[] { 0, 0, 0 });
        if (te instanceof TileAthanor a) {
            for (AthanorShape.Cell c : AthanorShape.cells(a.grand()))
                if (c.part != AthanorShape.Part.AIR) l.add(AthanorShape.offset(c, a.facing()));
        } else if (te instanceof TileGrandForge g) {
            for (AthanorShape.Cell c : AthanorShape.cells(false)) l.add(AthanorShape.offset(c, g.facing()));
        } else if (te instanceof TileConfluenceStone s) {
            for (RingShape.Cell c : RingShape.upTo(s.ring())) l.add(new int[] { c.dx, 0, c.dz });
        } else if (te instanceof TileConfluenceEngine) {
            for (int dx = -1; dx <= 1; dx++) for (int dy = -2; dy <= 0; dy++) for (int dz = -1; dz <= 1; dz++)
                if (!(dx == 0 && dz == 0 && dy >= -1)) l.add(new int[] { dx, dy, dz });
        } else for (int dx = -2; dx <= 2; dx += 4) for (int dz = -2; dz <= 2; dz += 4) {
            l.add(new int[] { dx, 0, dz }); // the two marble pillars; the Starmetal caps stay the player's blocks
            l.add(new int[] { dx, 1, dz });
        }
        int[] out = new int[l.size() * 3];
        for (int i = 0; i < l.size(); i++) {
            out[i * 3] = te.xCoord + l.get(i)[0];
            out[i * 3 + 1] = te.yCoord + l.get(i)[1];
            out[i * 3 + 2] = te.zCoord + l.get(i)[2];
        }
        return out;
    }

    /** A controller's state may have changed. */
    public static void refresh(TileEntity te) {
        World w = te.getWorldObj();
        if (w == null || !w.isRemote) return;
        for (Iterator<Map.Entry<TileEntity, int[]>> i = OWNERS.entrySet()
            .iterator(); i.hasNext();) { // worlds left behind
            Map.Entry<TileEntity, int[]> e = i.next();
            if (e.getKey()
                .getWorldObj() != w) {
                release(e.getKey(), e.getValue());
                i.remove();
            }
        }
        int[] now = cells(te), was = OWNERS.get(te);
        if (Arrays.equals(now, was)) return;
        if (was != null) release(te, was);
        if (now == null) OWNERS.remove(te);
        else {
            OWNERS.put(te, now);
            for (int i = 0; i < now.length; i += 3) CLAIMS.put(key(now[i], now[i + 1], now[i + 2]), te);
        }
        redraw(w, was);
        redraw(w, now);
    }

    /** A controller's chunk unloaded: its claims go (nothing to redraw). */
    public static void drop(TileEntity te) {
        int[] was = OWNERS.remove(te);
        if (was != null) release(te, was);
    }

    private static void release(TileEntity te, int[] c) {
        for (int i = 0; i < c.length; i += 3) CLAIMS.remove(key(c[i], c[i + 1], c[i + 2]), te);
    }

    private static void redraw(World w, int[] c) {
        if (c == null) return;
        int x0 = c[0], y0 = c[1], z0 = c[2], x1 = x0, y1 = y0, z1 = z0;
        for (int i = 3; i < c.length; i += 3) {
            x0 = Math.min(x0, c[i]);
            x1 = Math.max(x1, c[i]);
            y0 = Math.min(y0, c[i + 1]);
            y1 = Math.max(y1, c[i + 1]);
            z0 = Math.min(z0, c[i + 2]);
            z1 = Math.max(z1, c[i + 2]);
        }
        w.markBlockRangeForRenderUpdate(x0, y0, z0, x1, y1, z1);
    }
}
