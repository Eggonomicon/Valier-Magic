package com.valier.magic.codex;

import java.util.ArrayList;
import java.util.List;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/**
 * Server to client: the player's done research, either the whole list (login, respawn, dimension change, op changes)
 * or research just completed (shown with a toast).
 */
public final class ResearchMessage implements IMessage {

    public boolean full;
    public List<String> ids = new ArrayList<>();

    public ResearchMessage() {}

    public ResearchMessage(boolean full, List<String> ids) {
        this.full = full;
        this.ids = ids;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        full = buf.readBoolean();
        int n = buf.readShort();
        ids = new ArrayList<>(n);
        for (int i = 0; i < n; i++) ids.add(ByteBufUtils.readUTF8String(buf));
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeBoolean(full);
        buf.writeShort(ids.size());
        for (String id : ids) ByteBufUtils.writeUTF8String(buf, id);
    }

    public static final class Handler implements IMessageHandler<ResearchMessage, IMessage> {

        @Override
        public IMessage onMessage(ResearchMessage m, MessageContext ctx) {
            com.valier.magic.codex.client.ClientResearch.receive(m.full, m.ids);
            return null;
        }
    }
}
