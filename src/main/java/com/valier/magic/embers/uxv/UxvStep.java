package com.valier.magic.embers.uxv;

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
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.TestArea;

/**
 * Base for the UXV self-test steps (as the UHV ones): each builds in its own chunk of the UXV test area (chunks x
 * 960..976, z 900..916 of the flat test world), keeps it loaded, and clears what it built at the end.
 */
abstract class UxvStep extends SelfTestStep {

    static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-0000000e5e4d");
    WorldServer w;
    final int cx, cz;
    int x0, z0;
    final List<int[]> placed = new ArrayList<>();

    UxvStep(int chunkX, int chunkZ) {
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

    /** A UXV (or UHV) multiblock's centre and its eight edges. */
    void multiblock(int x, int y, int z, Block centre) {
        put(x, y, z, centre, 0);
        if (centre instanceof BlockUxvCore c) c.placeEdges(w, x, y, z);
        else((com.valier.magic.embers.uhv.BlockUhvCore) centre).placeEdges(w, x, y, z);
        for (int[] e : com.valier.magic.embers.block.BlockEmberBore.EDGES)
            placed.add(new int[] { x + e[0], y, z + e[1] });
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

    /**
     * A host that takes heat, tempered {@code levels} times (as far as its host tier lets it), every open socket raised
     * to {@code socketTier} as it goes.
     */
    static ItemStack host(ItemStack s, int levels, int socketTier) {
        SocketHosts.enableHeat(s);
        for (int lv = 0; lv < levels; lv++) {
            SocketHosts.addHeat(s, SocketHosts.heatToTemper(SocketHosts.level(s)));
            if (!SocketHosts.temper(s)) break;
            while (socketTier > 0 && SocketHosts.raiseSocket(s, socketTier) >= 0) {}
        }
        return s;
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
