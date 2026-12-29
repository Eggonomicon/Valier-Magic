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

    /** The block's render type: the model renderer on a client, a plain cube where there is none. */
    public static int renderType() {
        return com.valier.magic.confluence.ArtHooks.renderType();
    }

    /** A block drawn from {@code assets/valiermagic/models/block/sorcery/<model>.json}. */
    public interface Block {

        String starModel(int meta);
    }

    /** Render state bits; bits 4-7 hold a level (0-15: a tank's fill), bits 8-15 a constellation (index + 1). */
    public static final int LIT = 1, WORKING = 2, SENDING = 4, SPECIAL = 8;
    /** Looks only: sped up (Confluence Kindling or a Star Astrolabe); and the Celestial Altar's pillars stand. */
    public static final int BOOSTED = 1 << 16, FORMED = 1 << 17;

    public static int level(int state) {
        return (state >> 4) & 15;
    }

    public static int withLevel(int state, double fraction) {
        return state | (Math.max(0, Math.min(15, (int) Math.ceil(fraction * 15))) << 4);
    }

    /** The constellation index in a state, or -1. */
    public static int constellation(int state) {
        return ((state >> 8) & 255) - 1;
    }

    public static int withConstellation(int state, int index) {
        return index < 0 ? state : state | ((index + 1) << 8);
    }

    /**
     * Sends {@code state} (and the item the renderer shows, may be null) to the clients if either differs from what
     * was sent last ({@code sent}, two ints), with a block update. Cheap to call every tick: a packet only goes out on
     * a
     * change.
     */
    public static void sync(TileEntity te, int state, net.minecraft.item.ItemStack item, int[] sent) {
        if (te.getWorldObj() == null || te.getWorldObj().isRemote) return;
        int key = item == null || item.getItem() == null ? 0
            : (net.minecraft.item.Item.getIdFromItem(item.getItem()) << 16) ^ item.getItemDamage() ^ 0x5A5A0000;
        if (sent[0] == state && (sent.length < 2 || sent[1] == key)) return;
        sent[0] = state;
        if (sent.length > 1) sent[1] = key;
        te.getWorldObj()
            .markBlockForUpdate(te.xCoord, te.yCoord, te.zCoord);
    }

    public static void sync(TileEntity te, int state, int[] sent) {
        sync(te, state, null, sent);
    }

    public static Packet packet(TileEntity te, int state) {
        return packet(te, state, null);
    }

    public static Packet packet(TileEntity te, int state, net.minecraft.item.ItemStack item) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("S", state);
        if (item != null && item.getItem() != null) {
            net.minecraft.item.ItemStack one = item.copy();
            one.stackSize = 1;
            t.setTag("I", one.writeToNBT(new NBTTagCompound()));
        }
        return new S35PacketUpdateTileEntity(te.xCoord, te.yCoord, te.zCoord, 0, t);
    }

    public static int read(S35PacketUpdateTileEntity p) {
        NBTTagCompound t = p.func_148857_g();
        return t == null ? 0 : t.getInteger("S");
    }

    public static net.minecraft.item.ItemStack readItem(S35PacketUpdateTileEntity p) {
        NBTTagCompound t = p.func_148857_g();
        return t == null || !t.hasKey("I") ? null
            : net.minecraft.item.ItemStack.loadItemStackFromNBT(t.getCompoundTag("I"));
    }

    /** (For onDataPacket's signature; nothing else needed.) */
    public static void unused(NetworkManager n) {}
}
