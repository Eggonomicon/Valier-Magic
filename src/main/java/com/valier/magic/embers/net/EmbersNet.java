package com.valier.magic.embers.net;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.world.World;

import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.world.EmberDensity;

import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import io.netty.buffer.ByteBuf;

/** Server to client only: visual effects and the ember density drift. */
public final class EmbersNet {

    private EmbersNet() {}

    public static final SimpleNetworkWrapper NET = NetworkRegistry.INSTANCE.newSimpleChannel(EmbersModule.CHANNEL);

    public static void register() {
        NET.registerMessage(Fx.Handler.class, Fx.class, 0, Side.CLIENT);
        NET.registerMessage(Density.Handler.class, Density.class, 1, Side.CLIENT);
    }

    /** Sends an effect to players within 48 blocks. */
    public static void fx(World w, int type, double x, double y, double z) {
        if (w.isRemote) return;
        NET.sendToAllAround(
            new Fx(type, x, y, z),
            new NetworkRegistry.TargetPoint(w.provider.dimensionId, x, y, z, 48));
    }

    /** Sends the drift offsets to one player, or everyone (null). */
    public static void sendDensity(EntityPlayerMP to) {
        Density d = new Density(EmberDensity.offX, EmberDensity.offZ);
        if (to == null) NET.sendToAll(d);
        else NET.sendTo(d, to);
    }

    public static class Fx implements IMessage {

        int type;
        double x, y, z;

        public Fx() {}

        Fx(int type, double x, double y, double z) {
            this.type = type;
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public void fromBytes(ByteBuf b) {
            type = b.readByte();
            x = b.readDouble();
            y = b.readDouble();
            z = b.readDouble();
        }

        @Override
        public void toBytes(ByteBuf b) {
            b.writeByte(type);
            b.writeDouble(x);
            b.writeDouble(y);
            b.writeDouble(z);
        }

        public static class Handler implements IMessageHandler<Fx, IMessage> {

            @Override
            public IMessage onMessage(Fx m, MessageContext ctx) {
                EmbersModule.proxy.fx(m.type, m.x, m.y, m.z);
                return null;
            }
        }
    }

    public static class Density implements IMessage {

        int ox, oz;

        public Density() {}

        Density(int ox, int oz) {
            this.ox = ox;
            this.oz = oz;
        }

        @Override
        public void fromBytes(ByteBuf b) {
            ox = b.readInt();
            oz = b.readInt();
        }

        @Override
        public void toBytes(ByteBuf b) {
            b.writeInt(ox);
            b.writeInt(oz);
        }

        public static class Handler implements IMessageHandler<Density, IMessage> {

            @Override
            public IMessage onMessage(Density m, MessageContext ctx) {
                EmberDensity.offX = m.ox;
                EmberDensity.offZ = m.oz;
                return null;
            }
        }
    }
}
