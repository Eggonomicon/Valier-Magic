package com.valier.magic.embers.luv;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.TestArea;

/**
 * Base for the LuV self-test steps (as the EV ones): each builds in its own chunk of the Embers test area (the LuV
 * chunks are x 762..770, z 610..620 of the flat test world, ground at y 3), keeps it loaded, and clears what it built.
 */
abstract class LuvStep extends SelfTestStep {

    static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-00000000a1f6");
    WorldServer w;
    final int cx, cz;
    int x0, z0;
    final List<int[]> placed = new ArrayList<>();

    LuvStep(int chunkX, int chunkZ) {
        cx = chunkX;
        cz = chunkZ;
    }

    @Override
    public final void begin() throws Exception {
        w = TestArea.overworld();
        TestArea.keepLoaded(w, cx - 2, cz - 2, cx + 2, cz + 2);
        x0 = (cx << 4) + 8;
        z0 = (cz << 4) + 8;
        TestArea.clear(w, x0 - 8, 4, z0 - 8, x0 + 7, 40, z0 + 7);
        setUp();
    }

    abstract void setUp() throws Exception;

    @Override
    public void tick(int t) throws Exception {
        TestArea.keepLoaded(w, cx - 2, cz - 2, cx + 2, cz + 2);
        step(t);
    }

    void step(int t) throws Exception {}

    void put(int x, int y, int z, Block b, int meta) {
        w.setBlock(x, y, z, b, meta, 3);
        placed.add(new int[] { x, y, z });
    }

    /** A Dawn Reactor centred on (x, y, z), with its edges. */
    TileDawnReactor reactor(int x, int y, int z) {
        put(x, y, z, LuvContent.dawnReactor, 0);
        BlockDawnReactor.placeEdges(w, x, y, z);
        for (int[] e : com.valier.magic.embers.block.BlockEmberBore.EDGES)
            placed.add(new int[] { x + e[0], y, z + e[1] });
        return tile(x, y, z, TileDawnReactor.class);
    }

    @SuppressWarnings("unchecked")
    <T extends TileEntity> T tile(int x, int y, int z, Class<T> c) {
        TileEntity te = w.getTileEntity(x, y, z);
        return c.isInstance(te) ? (T) te : null;
    }

    FakePlayer player(String name) {
        FakePlayer p = FakePlayerFactory
            .get(w, new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), "[" + name + "]"));
        // hooks that move the player or break blocks send packets: a connection that goes nowhere
        if (p.playerNetServerHandler == null) new net.minecraft.network.NetHandlerPlayServer(
            net.minecraft.server.MinecraftServer.getServer(),
            new net.minecraft.network.NetworkManager(false),
            p);
        return p;
    }

    /** A host that takes heat, tempered {@code levels} times. */
    static ItemStack host(ItemStack s, int levels) {
        SocketHosts.enableHeat(s);
        for (int lv = 0; lv < levels; lv++) {
            SocketHosts.addHeat(s, SocketHosts.heatToTemper(lv));
            SocketHosts.temper(s);
        }
        return s;
    }

    static List<String> waila(TileBase te) {
        List<String> l = new ArrayList<>();
        EmbersWaila.lines(te, EmbersWaila.data(te), l, true);
        return l;
    }

    static double us(long t0, int n) {
        return (System.nanoTime() - t0) / 1000.0 / n;
    }

    @Override
    public void cleanup() {
        if (w == null) return;
        for (int[] p : placed) {
            TileEntity te = w.getTileEntity(p[0], p[1], p[2]);
            if (te instanceof net.minecraft.inventory.IInventory inv)
                for (int i = 0; i < inv.getSizeInventory(); i++) inv.setInventorySlotContents(i, null);
        }
        TestArea.fill(w, x0 - 8, 4, z0 - 8, x0 + 7, 40, z0 + 7, Blocks.air, 0);
        TestArea.killEntities(w, x0 - 8, 0, z0 - 8, x0 + 7, 60, z0 + 7);
    }
}
