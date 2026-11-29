package com.valier.magic.embers.uiv;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.TestArea;

/**
 * Base for the UIV self-test steps (as the UHV ones): each builds in its own chunk of the UIV test area (chunks x 920
 * to
 * 932, z 900 to 912 of the overworld), keeps it loaded, and clears what it built at the end.
 */
abstract class UivStep extends SelfTestStep {

    static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-0000000e5e4b");
    WorldServer w;
    final int cx, cz;
    int x0, z0;
    final List<int[]> placed = new ArrayList<>();

    UivStep(int chunkX, int chunkZ) {
        cx = chunkX;
        cz = chunkZ;
    }

    @Override
    public final void begin() throws Exception {
        w = TestArea.overworld();
        TestArea.keepLoaded(w, cx - 1, cz - 1, cx + 1, cz + 1);
        x0 = (cx << 4) + 8;
        z0 = (cz << 4) + 8;
        TestArea.clear(w, x0 - 8, 4, z0 - 8, x0 + 7, 40, z0 + 7);
        setUp();
    }

    abstract void setUp() throws Exception;

    @Override
    public void tick(int t) throws Exception {
        TestArea.keepLoaded(w, cx - 1, cz - 1, cx + 1, cz + 1);
        step(t);
    }

    void step(int t) throws Exception {}

    void put(int x, int y, int z, Block b, int meta) {
        w.setBlock(x, y, z, b, meta, 3);
        placed.add(new int[] { x, y, z });
    }

    /** The Chrono Forge's centre and its eight edges. */
    void forge(int x, int y, int z) {
        put(x, y, z, UivContent.chronoForge, 0);
        BlockChronoForge.placeEdges(w, x, y, z);
        for (int[] e : BlockEmberBore.EDGES) placed.add(new int[] { x + e[0], y, z + e[1] });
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
            if (te instanceof IInventory inv)
                for (int i = 0; i < inv.getSizeInventory(); i++) inv.setInventorySlotContents(i, null);
        }
        TestArea.fill(w, x0 - 8, 4, z0 - 8, x0 + 7, 40, z0 + 7, Blocks.air, 0);
        TestArea.killEntities(w, x0 - 8, 0, z0 - 8, x0 + 7, 60, z0 + 7);
    }
}
