package com.valier.magic.sorcery.machine;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.Packet;
import net.minecraft.network.play.server.S35PacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;

/**
 * The Starlight machines' 3D look, the parts both sides know: blocks drawn from a JSON model by the client's model
 * renderer ({@link #renderId}, set by the client; 0 = a plain cube on a server), and the small render state a tile
 * sends its clients (what its renderer shows: holding starlight, working, sending) only when it changes.
 */
public final class StarModel {

    private StarModel() {}

    /** The client's render type for model blocks; -1 until the client registers it. */
    public static int renderId = -1;

    /** The block's render type: the model renderer on a client, a plain cube where there is none. */
    public static int renderType() {
        return renderId >= 0 ? renderId : 0;
    }

    /** A block drawn from {@code assets/valiermagic/models/block/sorcery/<model>.json}. */
    public interface Block {

        String starModel(int meta);
    }

    /** Render state bits. */
    public static final int LIT = 1, WORKING = 2, SENDING = 4, SPECIAL = 8;

    /**
     * Sends {@code state} to the clients if it differs from what was sent last ({@code sent[0]}), with a block update.
     * Cheap to call every tick: a packet only goes out on a change.
     */
    public static void sync(TileEntity te, int state, int[] sent) {
        if (te.getWorldObj() == null || te.getWorldObj().isRemote || sent[0] == state) return;
        sent[0] = state;
        te.getWorldObj()
            .markBlockForUpdate(te.xCoord, te.yCoord, te.zCoord);
    }

    public static Packet packet(TileEntity te, int state) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("S", state);
        return new S35PacketUpdateTileEntity(te.xCoord, te.yCoord, te.zCoord, 0, t);
    }

    public static int read(S35PacketUpdateTileEntity p) {
        NBTTagCompound t = p.func_148857_g();
        return t == null ? 0 : t.getInteger("S");
    }

    /** (For onDataPacket's signature; nothing else needed.) */
    public static void unused(NetworkManager n) {}
}
