package com.valier.magic.compat;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Soft link to Valier Tweaks (pipes, barrels, the Grid), by reflection only: Valier Magic never needs it to build or
 * run.
 * <p>
 * Valier Magic machines work with Valier pipes, barrels and Grid nodes through the plain interfaces those use: item
 * pipes
 * and barrels through {@code IInventory}/{@code ISidedInventory}, fluid pipes through {@code IFluidHandler}, Grid Plugs
 * and
 * Points through GregTech's {@code IEnergyConnected}. This class only lets self-tests build and configure Valier Tweaks
 * blocks the way its own tests do.
 */
public final class ValierTweaks {

    private ValierTweaks() {}

    public static final String MODID = "valiertweaks";

    public static boolean loaded() {
        return Loader.isModLoaded(MODID);
    }

    public static Block block(String name) {
        return GameRegistry.findBlock(MODID, name);
    }

    // ---- pipes

    /** Places an item (or fluid) pipe of a tier, owned by {@code owner}, and connects it. Returns its tile entity. */
    public static TileEntity pipe(World w, int x, int y, int z, boolean fluid, int tier, UUID owner) throws Exception {
        Block b = block(fluid ? "fluid_pipe" : "item_pipe");
        w.setBlock(x, y, z, b, tier, 3);
        TileEntity te = w.getTileEntity(x, y, z);
        Class<?> tilePipe = Class.forName("com.valier.tweaks.pipe.TilePipe");
        Class<?> blockPipe = Class.forName("com.valier.tweaks.pipe.BlockPipe");
        blockPipe.getMethod("setOwner", tilePipe, UUID.class, String.class)
            .invoke(null, te, owner, "ValierMagicTest");
        tilePipe.getMethod("updateConnections")
            .invoke(te);
        return te;
    }

    /**
     * Sets a pipe face's mode: "OFF", "PROVIDE", "INSERT" (Push), "EXTRACT" (Pull), "REQUEST" or "PUSH_PULL"; with a
     * filter item, the face's allow list holds just that (and {@code keep} of it, for Request faces).
     */
    public static boolean face(TileEntity pipe, ForgeDirection side, String mode, ItemStack filter, int keep)
        throws Exception {
        Class<?> tilePipe = Class.forName("com.valier.tweaks.pipe.TilePipe");
        tilePipe.getMethod("updateConnections")
            .invoke(pipe);
        Object f = tilePipe.getMethod("face", int.class)
            .invoke(pipe, side.ordinal());
        if (f == null) return false;
        Class<?> faceMode = Class.forName("com.valier.tweaks.pipe.FaceMode");
        Field m = f.getClass()
            .getField("mode");
        m.set(f, enumValue(faceMode, mode));
        if (filter != null) {
            Object allow = f.getClass()
                .getField("allow")
                .get(f);
            try { // Valier Tweaks 2.5.0: paged lists, set through FilterList.set and setCount
                allow.getClass()
                    .getMethod("set", int.class, ItemStack.class)
                    .invoke(allow, 0, filter.copy());
                if (keep > 0) allow.getClass()
                    .getMethod("setCount", int.class, int.class)
                    .invoke(allow, 0, keep);
            } catch (NoSuchMethodException older) { // 2.4.x: the lists' arrays
                ((ItemStack[]) allow.getClass()
                    .getField("filter")
                    .get(allow))[0] = filter.copy();
                if (keep > 0) ((int[]) allow.getClass()
                    .getField("count")
                    .get(allow))[0] = keep;
            }
        }
        tilePipe.getMethod("faceChanged")
            .invoke(pipe);
        return true;
    }

    // ---- barrels

    public static TileEntity barrel(World w, int x, int y, int z, int tier, UUID owner) throws Exception {
        w.setBlock(x, y, z, block("barrel"), tier, 3);
        TileEntity te = w.getTileEntity(x, y, z);
        field(te.getClass(), "tier").setInt(te, tier);
        field(te.getClass(), "owner").set(te, owner); // package-private in Valier Tweaks
        te.getClass()
            .getMethod("store")
            .invoke(te);
        return te;
    }

    /** A field of the class or a superclass, whatever its access. */
    private static Field field(Class<?> c, String name) throws NoSuchFieldException {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            try {
                Field f = k.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {}
        }
        throw new NoSuchFieldException(name);
    }

    /**
     * Puts items straight into a barrel (BigStorage.bigInsert). A Barrel Controller only routes an item to barrels that
     * already hold it (unless its fill-empty setting is on), so a test seeds one first.
     */
    public static int seed(TileEntity barrel, ItemStack s) throws Exception {
        return (Integer) barrel.getClass()
            .getMethod("bigInsert", ItemStack.class, int.class)
            .invoke(barrel, s, s.stackSize);
    }

    public static TileEntity barrelController(World w, int x, int y, int z) {
        w.setBlock(x, y, z, block("barrel_controller"), 0, 3);
        return w.getTileEntity(x, y, z);
    }

    /** How many of an item a barrel (its store) or a Barrel Controller (its ManyStorage view) holds. */
    public static long count(TileEntity te, Item item) throws Exception {
        Method store = null;
        try {
            store = te.getClass()
                .getMethod("store");
        } catch (NoSuchMethodException ignored) {}
        if (store != null) { // a barrel: BarrelStore.item() / count()
            Object st = store.invoke(te);
            ItemStack in = (ItemStack) st.getClass()
                .getMethod("item")
                .invoke(st);
            return in != null && in.getItem() == item ? (Long) st.getClass()
                .getMethod("count")
                .invoke(st) : 0;
        }
        @SuppressWarnings("unchecked")
        List<ItemStack> l = (List<ItemStack>) te.getClass()
            .getMethod("manyPeek")
            .invoke(te);
        long n = 0;
        for (ItemStack s : l) if (s != null && s.getItem() == item) n += s.stackSize;
        return n;
    }

    // ---- the Grid

    /**
     * Places a Grid block ("grid_plug", "grid_point", ...) of a tier, owned by {@code owner}, on network {@code net}.
     */
    public static TileEntity grid(World w, int x, int y, int z, String kind, int tier, UUID owner, String net)
        throws Exception {
        w.setBlock(x, y, z, block(kind), tier, 3);
        TileEntity te = w.getTileEntity(x, y, z);
        Class<?> tileGrid = Class.forName("com.valier.tweaks.grid.TileGrid");
        tileGrid.getMethod("setOwner", UUID.class)
            .invoke(te, owner);
        Class.forName("com.valier.tweaks.grid.GridNets")
            .getMethod("link", tileGrid, String.class, String.class)
            .invoke(null, te, "p:" + owner, net);
        return te;
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    private static Object enumValue(Class<?> e, String name) {
        return Enum.valueOf((Class) e, name);
    }
}
