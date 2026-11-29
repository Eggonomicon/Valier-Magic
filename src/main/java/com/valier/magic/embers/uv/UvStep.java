package com.valier.magic.embers.uv;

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
 * Base for the UV self-test steps (as the EV steps): each builds in its own chunk of the Embers test area (the UV age
 * uses chunks x 782..790, z 610..620 of the flat test world, ground at y 3), keeps it loaded, and clears what it built
 * at the end.
 */
abstract class UvStep extends SelfTestStep {

    static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-0000000e5e48");
    WorldServer w;
    final int cx, cz;
    int x0, z0;
    final List<int[]> placed = new ArrayList<>();

    UvStep(int chunkX, int chunkZ) {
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

    @SuppressWarnings("unchecked")
    <T extends TileEntity> T tile(int x, int y, int z, Class<T> c) {
        TileEntity te = w.getTileEntity(x, y, z);
        return c.isInstance(te) ? (T) te : null;
    }

    FakePlayer player(String name) {
        FakePlayer p = FakePlayerFactory
            .get(w, new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), "[" + name + "]"));
        // hooks that move the player send packets: a connection that goes nowhere
        if (p.playerNetServerHandler == null) new net.minecraft.network.NetHandlerPlayServer(
            net.minecraft.server.MinecraftServer.getServer(),
            new net.minecraft.network.NetworkManager(false),
            p);
        return p;
    }

    /** A host that takes heat, tempered as far as its sockets allow, up to {@code levels} times. */
    static ItemStack host(ItemStack s, int levels) {
        SocketHosts.enableHeat(s);
        temper(s, levels);
        return s;
    }

    /** Tempers a host up to {@code levels} more times (stops where its socket tiers cap it). */
    static void temper(ItemStack s, int levels) {
        for (int i = 0; i < levels; i++) {
            SocketHosts.addHeat(s, SocketHosts.heatToTemper(SocketHosts.level(s)));
            if (!SocketHosts.temper(s)) return;
        }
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
