package com.valier.magic.confluence.delving;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.BlockNetherWart;
import net.minecraft.block.IGrowable;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.world.BlockEvent;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * The Delving Wand's right-click actions (1.6), on the clicked block and the connected blocks of its kind (only the
 * clicked one in Single shape), up to the use's cap:
 * <ul>
 * <li>mature crops: harvested and replanted (a seed from the drops, else from the inventory);</li>
 * <li>grass or dirt with air above: tilled to farmland (sneaking: Et Futurum's dirt path, grass, dirt or
 * mycelium);</li>
 * <li>logs: stripped (Et Futurum's stripped logs, read from its StrippedLogRegistry; nothing without it).</li>
 * </ul>
 * Each block is checked as a break first (BreakEvent: claims); each past the clicked one costs a block's ember. Returns
 * how many blocks
 * changed, or -1 if it was such a block but nothing could be done (so no other tool handling runs on it).
 */
public final class DelvingActions {

    private DelvingActions() {}

    public enum Kind {
        HARVEST,
        TILL,
        PATH,
        STRIP
    }

    /** Self-tests: blocks changed by each action. */
    public static long harvested, tilled, pathed, stripped;

    public static int use(EntityPlayerMP p, ItemStack wand, int x, int y, int z, int side) {
        World w = p.worldObj;
        Block b = w.getBlock(x, y, z);
        int meta = w.getBlockMetadata(x, y, z);
        Kind kind = kind(w, b, meta, x, y, z, p.isSneaking());
        if (kind == null) return 0;
        int cap = ItemDelvingWand.shape(wand) == DelvingShape.SINGLE ? 1 : DelvingConfig.cap(ItemDelvingWand.age(wand));
        List<int[]> area = area(w, kind, b, meta, x, y, z, cap);
        int done = 0;
        boolean first = true; // the clicked block is free, as a broken one is
        for (int[] c : area) {
            boolean free = first;
            first = false;
            if (!free && !ItemDelvingWand.charged(wand, p)) {
                ItemDelvingWand.refill(wand, p);
                if (!ItemDelvingWand.charged(wand, p)) {
                    p.addChatComponentMessage(
                        new net.minecraft.util.ChatComponentTranslation("valiermagic.delving.empty"));
                    break;
                }
            }
            if (!allowed(p, c[0], c[1], c[2])) continue;
            if (!apply(p, kind, c[0], c[1], c[2])) continue;
            if (!free) ItemDelvingWand.pay(wand, p);
            done++;
        }
        if (done > 0) sound(w, kind, x, y, z);
        return done > 0 ? done : -1;
    }

    /** What a right-click does to this block, or null. */
    public static Kind kind(World w, Block b, int meta, int x, int y, int z, boolean sneaking) {
        if (mature(w, b, meta, x, y, z)) return Kind.HARVEST;
        boolean airAbove = w.isAirBlock(x, y + 1, z);
        if (sneaking) {
            if (airAbove && path() != null
                && (b == Blocks.grass || b == Blocks.dirt && meta == 0 || b == Blocks.mycelium)) return Kind.PATH;
        } else if (airAbove && (b == Blocks.grass || b == Blocks.dirt && meta == 0)) return Kind.TILL;
        if (stripped(b, meta) != null) return Kind.STRIP;
        return null;
    }

    static boolean mature(World w, Block b, int meta, int x, int y, int z) {
        if (b instanceof BlockNetherWart) return meta >= 3;
        if (b instanceof BlockCrops && b instanceof IGrowable g) return !g.func_149851_a(w, x, y, z, w.isRemote);
        return false;
    }

    /** The blocks of the same kind connected to the clicked one, it first, up to the cap. */
    static List<int[]> area(World w, Kind kind, Block b, int meta, int x, int y, int z, int cap) {
        List<int[]> out = new ArrayList<>();
        Set<Long> seen = new HashSet<>();
        ArrayDeque<int[]> queue = new ArrayDeque<>();
        out.add(new int[] { x, y, z });
        seen.add(ShapeSearch.key(x, y, z));
        queue.add(new int[] { x, y, z });
        boolean flat = kind != Kind.STRIP; // fields on their own layer; trees in all 26 directions
        while (!queue.isEmpty() && out.size() < cap) {
            int[] c = queue.poll();
            for (int dx = -1; dx <= 1 && out.size() < cap; dx++)
                for (int dy = flat ? 0 : -1; dy <= (flat ? 0 : 1) && out.size() < cap; dy++)
                    for (int dz = -1; dz <= 1 && out.size() < cap; dz++) {
                        int nx = c[0] + dx, ny = c[1] + dy, nz = c[2] + dz;
                        if (ny < 0 || ny > 255 || !seen.add(ShapeSearch.key(nx, ny, nz)) || !w.blockExists(nx, ny, nz))
                            continue;
                        if (!same(w, kind, b, meta, nx, ny, nz)) continue;
                        out.add(new int[] { nx, ny, nz });
                        queue.add(new int[] { nx, ny, nz });
                    }
        }
        return out;
    }

    static boolean same(World w, Kind kind, Block b, int meta, int x, int y, int z) {
        Block o = w.getBlock(x, y, z);
        int om = w.getBlockMetadata(x, y, z);
        return switch (kind) {
            case HARVEST -> o == b && mature(w, o, om, x, y, z);
            case TILL -> (o == Blocks.grass || o == Blocks.dirt && om == 0) && w.isAirBlock(x, y + 1, z);
            case PATH -> (o == Blocks.grass || o == Blocks.dirt && om == 0 || o == Blocks.mycelium)
                && w.isAirBlock(x, y + 1, z);
            case STRIP -> o == b && (om & 3) == (meta & 3);
        };
    }

    /** May the player change this block? Asked as a break, which is what claims protect. */
    static boolean allowed(EntityPlayerMP p, int x, int y, int z) {
        World w = p.worldObj;
        BlockEvent.BreakEvent ev = new BlockEvent.BreakEvent(
            x,
            y,
            z,
            w,
            w.getBlock(x, y, z),
            w.getBlockMetadata(x, y, z),
            p);
        MinecraftForge.EVENT_BUS.post(ev);
        return !ev.isCanceled();
    }

    static boolean apply(EntityPlayerMP p, Kind kind, int x, int y, int z) {
        World w = p.worldObj;
        Block b = w.getBlock(x, y, z);
        int meta = w.getBlockMetadata(x, y, z);
        switch (kind) {
            case TILL -> {
                w.setBlock(x, y, z, Blocks.farmland, 0, 3);
                tilled++;
            }
            case PATH -> {
                Block path = path();
                if (path == null) return false;
                w.setBlock(x, y, z, path, 0, 3);
                pathed++;
            }
            case STRIP -> {
                Object[] to = stripped(b, meta);
                if (to == null) return false;
                w.setBlock(x, y, z, (Block) to[0], (Integer) to[1] | meta & 12, 3);
                stripped++;
            }
            case HARVEST -> {
                java.util.ArrayList<ItemStack> drops = b.getDrops(w, x, y, z, meta, 0);
                // the seed: a drop that plants this crop, else one from the bag
                boolean planted = false;
                for (ItemStack d : drops) if (plants(d, w, x, y, z, b)) {
                    d.stackSize--;
                    planted = true;
                    break;
                }
                if (!planted) for (int i = 0; i < p.inventory.mainInventory.length && !planted; i++) {
                    ItemStack d = p.inventory.mainInventory[i];
                    if (plants(d, w, x, y, z, b)) {
                        p.inventory.decrStackSize(i, 1);
                        planted = true;
                    }
                }
                drops.removeIf(d -> d == null || d.stackSize <= 0);
                // other mods may change the drops; the wand's own handler puts them in the inventory
                ForgeEventFactory.fireBlockHarvesting(drops, w, b, x, y, z, meta, 0, 1.0f, false, p);
                for (ItemStack d : drops) DelvingJobs.give(p, d);
                if (planted) w.setBlockMetadataWithNotify(x, y, z, 0, 3);
                else w.setBlockToAir(x, y, z);
                harvested++;
            }
        }
        return true;
    }

    /** Is this stack the seed of crop block {@code b}? */
    static boolean plants(ItemStack s, World w, int x, int y, int z, Block b) {
        if (s == null || s.stackSize <= 0 || !(s.getItem() instanceof net.minecraftforge.common.IPlantable pl))
            return false;
        try {
            return pl.getPlant(w, x, y, z) == b;
        } catch (Throwable t) {
            return false;
        }
    }

    static void sound(World w, Kind kind, int x, int y, int z) {
        Block.SoundType s = switch (kind) {
            case TILL, PATH -> Blocks.farmland.stepSound;
            case STRIP -> Blocks.log.stepSound;
            case HARVEST -> Blocks.wheat.stepSound;
        };
        w.playSoundEffect(
            x + 0.5,
            y + 0.5,
            z + 0.5,
            s.getStepResourcePath(),
            (s.getVolume() + 1) / 2,
            s.getPitch() * 0.8F);
    }

    // ---- Et Futurum, read by reflection (optional)

    private static boolean pathLooked;
    private static Block pathBlock;

    /** Et Futurum's dirt path block, or null (not installed, or turned off in its config). */
    public static Block path() {
        if (!pathLooked) {
            pathLooked = true;
            for (String n : new String[] { "grass_path", "dirt_path" }) {
                Block b = GameRegistry.findBlock("etfuturum", n);
                if (b != null && b != Blocks.air) {
                    pathBlock = b;
                    break;
                }
            }
        }
        return pathBlock;
    }

    private static boolean stripLooked;
    private static java.lang.reflect.Method getLog, getObject, getMeta;

    /** The stripped log for this log {block, meta (without the axis bits)}, or null. */
    public static Object[] stripped(Block b, int meta) {
        if (!stripLooked) {
            stripLooked = true;
            try {
                Class<?> reg = Class.forName("ganymedes01.etfuturum.api.StrippedLogRegistry");
                Class<?> map = Class.forName("ganymedes01.etfuturum.api.mappings.RegistryMapping");
                getLog = reg.getMethod("getLog", Block.class, int.class);
                getObject = map.getMethod("getObject");
                getMeta = map.getMethod("getMeta");
            } catch (Throwable t) {
                getLog = null; // no Et Futurum
            }
        }
        if (getLog == null || b == null || b == Blocks.air) return null;
        try {
            Object m = getLog.invoke(null, b, meta & 3);
            if (m == null) return null;
            Object to = getObject.invoke(m);
            if (!(to instanceof Block nb) || nb == b) return null;
            return new Object[] { nb, (Integer) getMeta.invoke(m) & 3 };
        } catch (Throwable t) {
            return null;
        }
    }
}
