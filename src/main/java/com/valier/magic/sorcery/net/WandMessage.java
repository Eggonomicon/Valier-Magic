package com.valier.magic.sorcery.net;

import com.valier.magic.sorcery.ValierSorcery;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Server to client: Rock Crystal ores a held Resonating Wand found (positions to sparkle). */
public final class WandMessage implements IMessage {

    public int[] xyz = new int[0];

    public WandMessage() {}

    public WandMessage(int[] xyz) {
        this.xyz = xyz;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int n = buf.readUnsignedByte();
        xyz = new int[n * 3];
        for (int i = 0; i < xyz.length; i++) xyz[i] = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        int n = Math.min(xyz.length / 3, 255);
        buf.writeByte(n);
        for (int i = 0; i < n * 3; i++) buf.writeInt(xyz[i]);
    }

    public static final class Handler implements IMessageHandler<WandMessage, IMessage> {

        @Override
        public IMessage onMessage(WandMessage message, MessageContext ctx) {
            ValierSorcery.proxy.onWand(message);
            return null;
        }
    }
}
