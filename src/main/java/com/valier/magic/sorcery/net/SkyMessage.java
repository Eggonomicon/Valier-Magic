package com.valier.magic.sorcery.net;

import com.valier.magic.sorcery.ValierSorcery;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Server to client: the sky of the dimension the player is in. */
public final class SkyMessage implements IMessage {

    public int dim;
    public long skySeed;
    public boolean starlit;
    public float factor;

    public SkyMessage() {}

    public SkyMessage(int dim, long skySeed, boolean starlit, float factor) {
        this.dim = dim;
        this.skySeed = skySeed;
        this.starlit = starlit;
        this.factor = factor;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        dim = buf.readInt();
        skySeed = buf.readLong();
        starlit = buf.readBoolean();
        factor = buf.readFloat();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(dim);
        buf.writeLong(skySeed);
        buf.writeBoolean(starlit);
        buf.writeFloat(factor);
    }

    public static final class Handler implements IMessageHandler<SkyMessage, IMessage> {

        @Override
        public IMessage onMessage(SkyMessage message, MessageContext ctx) {
            ValierSorcery.proxy.onSky(message);
            return null;
        }
    }
}
