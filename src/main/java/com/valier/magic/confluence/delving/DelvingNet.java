package com.valier.magic.confluence.delving;

import net.minecraft.entity.player.EntityPlayerMP;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;

/** Client to server: the shape chosen with sneak + mouse wheel (applied on the server thread, to the held wand). */
public final class DelvingNet {

    private DelvingNet() {}

    public static final SimpleNetworkWrapper NET = NetworkRegistry.INSTANCE.newSimpleChannel("vm_delving");

    public static void register() {
        NET.registerMessage(Shape.Handler.class, Shape.class, 0, Side.SERVER);
    }

    public static void sendShape(DelvingShape s) {
        NET.sendToServer(new Shape(s.ordinal()));
    }

    public static class Shape implements IMessage {

        int shape;

        public Shape() {}

        Shape(int shape) {
            this.shape = shape;
        }

        @Override
        public void fromBytes(ByteBuf b) {
            shape = b.readByte();
        }

        @Override
        public void toBytes(ByteBuf b) {
            b.writeByte(shape);
        }

        public static class Handler implements IMessageHandler<Shape, IMessage> {

            @Override
            public IMessage onMessage(Shape m, MessageContext ctx) {
                EntityPlayerMP p = ctx.getServerHandler().playerEntity;
                if (p != null && m.shape >= 0 && m.shape < DelvingShape.values().length)
                    DelvingJobs.SHAPES.add(new Object[] { p, m.shape });
                return null;
            }
        }
    }
}
