package com.valier.magic.boon;

import java.util.LinkedHashMap;
import java.util.Map;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Server to client: all of the player's boons (id, level, ticks left), whenever the set changes. */
public final class BoonMessage implements IMessage {

    /** id -> {level, ticks} */
    public final Map<String, int[]> boons = new LinkedHashMap<>();

    public BoonMessage() {}

    BoonMessage(Map<String, Boons.Active> active) {
        for (Map.Entry<String, Boons.Active> e : active.entrySet())
            boons.put(e.getKey(), new int[] { e.getValue().level, e.getValue().ticks });
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        int n = buf.readUnsignedByte();
        for (int i = 0; i < n; i++)
            boons.put(ByteBufUtils.readUTF8String(buf), new int[] { buf.readUnsignedByte(), buf.readInt() });
    }

    @Override
    public void toBytes(ByteBuf buf) {
        int n = Math.min(255, boons.size());
        buf.writeByte(n);
        int i = 0;
        for (Map.Entry<String, int[]> e : boons.entrySet()) {
            if (i++ >= n) break;
            ByteBufUtils.writeUTF8String(buf, e.getKey());
            buf.writeByte(Math.min(255, e.getValue()[0]));
            buf.writeInt(e.getValue()[1]);
        }
    }

    public static final class Handler implements IMessageHandler<BoonMessage, IMessage> {

        @Override
        public IMessage onMessage(BoonMessage m, MessageContext ctx) {
            com.valier.magic.boon.client.BoonHud.receive(m.boons);
            return null;
        }
    }
}
