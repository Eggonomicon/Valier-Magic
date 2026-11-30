package com.valier.magic.confluence.automata;

import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;

import net.minecraft.entity.Entity;
import net.minecraft.pathfinding.PathEntity;
import net.minecraft.pathfinding.PathFinder;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

/**
 * A walking A* in vanilla's manner, with a ceiling: it looks at {@link #MAX_NODES} places at most, never looks into
 * chunks that aren't loaded (and never loads one), and stays inside a box (the workplace). A target it can't reach
 * within the ceiling gives a part-way path only if that gets meaningfully closer; otherwise none (and the navigator
 * waits). Block passability is vanilla's own ({@link PathFinder#func_82565_a}); steps, one-block jumps and safe falls
 * as vanilla walks them.
 */
final class BoundedPathFinder {

    static final int MAX_NODES = 256;
    /** Self-tests: searches run, searches that hit the ceiling. */
    static long searches, capped;

    static final class Node implements Comparable<Node> {

        final int x, y, z;
        float g, f;
        Node prev;
        boolean closed;

        Node(int x, int y, int z) {
            this.x = x;
            this.y = y;
            this.z = z;
        }

        float dist(Node o) {
            float dx = o.x - x, dy = o.y - y, dz = o.z - z;
            return MathHelper.sqrt_float(dx * dx + dy * dy + dz * dz);
        }

        float distSq(Node o) {
            float dx = o.x - x, dy = o.y - y, dz = o.z - z;
            return dx * dx + dy * dy + dz * dz;
        }

        @Override
        public int compareTo(Node o) {
            return Float.compare(f, o.f);
        }
    }

    private final World world;
    private final Map<Long, Node> nodes = new HashMap<>();
    private final boolean avoidWater;
    private final int[] box;
    private PathPoint size;

    BoundedPathFinder(World world, boolean avoidWater, int[] box) {
        this.world = world;
        this.avoidWater = avoidWater;
        this.box = box;
    }

    PathEntity find(Entity e, double x, double y, double z, float maxDist) {
        searches++;
        size = new PathPoint(
            MathHelper.floor_float(e.width + 1f),
            MathHelper.floor_float(e.height + 1f),
            MathHelper.floor_float(e.width + 1f));
        Node start = node(
            MathHelper.floor_double(e.boundingBox.minX),
            MathHelper.floor_double(e.boundingBox.minY + 0.5),
            MathHelper.floor_double(e.boundingBox.minZ));
        Node end = node(
            MathHelper.floor_double(x - e.width / 2f),
            MathHelper.floor_double(y),
            MathHelper.floor_double(z - e.width / 2f));
        PriorityQueue<Node> open = new PriorityQueue<>();
        start.g = 0;
        start.f = start.distSq(end);
        open.add(start);
        Node best = start;
        int looked = 0;
        Node[] around = new Node[4];
        while (!open.isEmpty()) {
            Node cur = open.poll();
            if (cur.closed) continue;
            if (cur == end) return path(end);
            if (cur.distSq(end) < best.distSq(end)) best = cur;
            cur.closed = true;
            if (++looked >= MAX_NODES) {
                capped++;
                break;
            }
            int jump = offset(e, cur.x, cur.y + 1, cur.z) == 1 ? 1 : 0;
            around[0] = safe(e, cur.x, cur.y, cur.z + 1, jump);
            around[1] = safe(e, cur.x - 1, cur.y, cur.z, jump);
            around[2] = safe(e, cur.x + 1, cur.y, cur.z, jump);
            around[3] = safe(e, cur.x, cur.y, cur.z - 1, jump);
            for (Node next : around) {
                if (next == null || next.closed || next.dist(end) >= maxDist) continue;
                float g = cur.g + cur.dist(next);
                if (next.prev == null && next != start || g < next.g) {
                    next.prev = cur;
                    next.g = g;
                    next.f = g + next.distSq(end);
                    open.add(next); // a better entry; the stale one is skipped when it comes up closed
                }
            }
        }
        // part of the way, only if it gets meaningfully closer
        if (best == start || best.distSq(end) > start.distSq(end) - 4) return null;
        return path(best);
    }

    private boolean inBox(int x, int y, int z) {
        return box == null
            || x >= box[0] && x <= box[3] && z >= box[2] && z <= box[5] && y >= box[1] - 1 && y <= box[4] + 2;
    }

    /** Vanilla's passability; unloaded and out-of-box places count as solid (0). */
    private int offset(Entity e, int x, int y, int z) {
        if (!inBox(x, y, z) || !world.blockExists(x, y, z)
            || !world.blockExists(x + size.xCoord - 1, y, z + size.zCoord - 1)) return 0;
        return PathFinder.func_82565_a(e, x, y, z, size, false, false, true);
    }

    private Node safe(Entity e, int x, int y, int z, int jump) {
        Node p = null;
        int o = offset(e, x, y, z);
        if (o == 2) return node(x, y, z);
        if (o == 1) p = node(x, y, z);
        if (p == null && jump > 0 && o != -3 && o != -4 && offset(e, x, y + jump, z) == 1) {
            p = node(x, y + jump, z);
            y += jump;
        }
        if (p != null) {
            int fall = 0, below = 0;
            while (y > 0) {
                below = offset(e, x, y - 1, z);
                if (avoidWater && below == -1) return null;
                if (below != 1) break;
                if (fall++ >= e.getMaxSafePointTries()) return null;
                y--;
                if (y > 0) p = node(x, y, z);
            }
            if (below == -2) return null; // lava
        }
        return p;
    }

    private Node node(int x, int y, int z) {
        long key = ((long) x & 0x3FFFFFF) << 38 | ((long) z & 0x3FFFFFF) << 12 | (y & 0xFFF);
        Node n = nodes.get(key);
        if (n == null) {
            n = new Node(x, y, z);
            nodes.put(key, n);
        }
        return n;
    }

    private static PathEntity path(Node end) {
        int n = 1;
        for (Node p = end; p.prev != null; p = p.prev) n++;
        PathPoint[] out = new PathPoint[n];
        Node p = end;
        while (p != null) {
            out[--n] = new PathPoint(p.x, p.y, p.z);
            p = p.prev;
        }
        return new PathEntity(out);
    }
}
