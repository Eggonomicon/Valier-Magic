package com.valier.magic.sorcery.codex;

import com.valier.magic.sorcery.ValierSorcery;

import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Server to client: the player's own Astral Tome tier. */
public final class KnowledgeMessage implements IMessage {

    public int tier;

    public KnowledgeMessage() {}

    public KnowledgeMessage(int tier) {
        this.tier = tier;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        tier = buf.readByte();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeByte(tier);
    }

    public static final class Handler implements IMessageHandler<KnowledgeMessage, IMessage> {

        @Override
        public IMessage onMessage(KnowledgeMessage message, MessageContext ctx) {
            ValierSorcery.proxy.onKnowledge(message);
            return null;
        }
    }
}
