package com.valier.magic.sorcery.confluence.sky;

import com.valier.magic.sorcery.ValierSorcery;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Server to client: the Clearsky zones of the player's dimension (x, z, radius triples), all of them each time. */
public final class ClearskyMessage implements IMessage {

    public int dim;
    public int[] zones = new int[0];

    public ClearskyMessage() {}

    public ClearskyMessage(int dim, int[] zones) {
        this.dim = dim;
        this.zones = zones;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        dim = buf.readInt();
        int n = Math.min(buf.readShort(), 3 * 256);
        zones = new int[n];
        for (int i = 0; i < n; i++) zones[i] = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(dim);
        int n = Math.min(zones.length, 3 * 256);
        buf.writeShort(n);
        for (int i = 0; i < n; i++) buf.writeInt(zones[i]);
    }

    public static final class Handler implements IMessageHandler<ClearskyMessage, IMessage> {

        @Override
        public IMessage onMessage(ClearskyMessage m, MessageContext ctx) {
            ValierSorcery.proxy.onClearsky(m.dim, m.zones);
            return null;
        }
    }
}
