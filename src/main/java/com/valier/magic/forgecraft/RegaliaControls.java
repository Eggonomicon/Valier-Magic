package com.valier.magic.forgecraft;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.minecraftforge.common.util.FakePlayer;

import com.valier.magic.perf.Cost;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.network.FMLEventChannel;
import cpw.mods.fml.common.network.FMLNetworkEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.internal.FMLProxyPacket;
import io.netty.buffer.Unpooled;

/** C2S requests carry only an action. The server owns equipment, targets, costs, cooldowns and all toggle state. */
public final class RegaliaControls {

    private static final String CHANNEL = "vm_regalia";
    private static final RegaliaInput<NetworkManager> INPUT = new RegaliaInput<>();
    private static final RegaliaInput.Mirror<NetworkManager> CLIENT = new RegaliaInput.Mirror<>();
    private static FMLEventChannel network;

    private RegaliaControls() {}

    /** ForgeContent.init on both physical sides. The channel and listeners live for the process lifetime. */
    public static void init() {
        if (network != null) return;
        network = NetworkRegistry.INSTANCE.newEventDrivenChannel(CHANNEL);
        network.register(new Packets());
        FMLCommonHandler.instance().bus().register(new RegaliaControls());
    }

    public static void serverStopped() {
        INPUT.clear();
    }

    private static FMLProxyPacket packet(int value) {
        // FML 1.7.10 sends the backing array, so it must be exactly one byte.
        return new FMLProxyPacket(Unpooled.wrappedBuffer(new byte[] { (byte) value }), CHANNEL);
    }

    /** Client input. Wait for a valid initial sync before sending requests to a potentially older server. */
    public static void request(int action) {
        if (network != null && CLIENT.ready() && RegaliaInput.validAction(action)) network.sendToServer(packet(action));
    }

    /** Server only. Send the four disabled bits to this player, never to observers. */
    public static void sync(EntityPlayer p, int disabledMask) {
        if (network == null || !(p instanceof EntityPlayerMP mp) || p instanceof FakePlayer) return;
        NetHandlerPlayServer h = mp.playerNetServerHandler;
        if (h != null && h.playerEntity == mp && h.netManager != null && h.netManager.isChannelOpen()) {
            network.sendTo(packet(disabledMask & RegaliaInput.MASK), mp);
        }
    }

    /** Client-side local mining prediction only. The server must read its own player state. */
    public static int clientMask() {
        return CLIENT.mask();
    }

    public static final class Packets {

        @SubscribeEvent
        public void request(FMLNetworkEvent.ServerCustomPacketEvent e) {
            // Channel thread. No lookup of the player, inventory or world on this thread.
            if (CHANNEL.equals(e.packet.channel())) INPUT.offer(e.manager, RegaliaInput.decode(e.packet.payload()));
        }

        @SubscribeEvent
        public void snapshot(FMLNetworkEvent.ClientCustomPacketEvent e) {
            if (CHANNEL.equals(e.packet.channel())) CLIENT.accept(e.manager, RegaliaInput.decode(e.packet.payload()));
        }
    }

    @SubscribeEvent
    public void connected(FMLNetworkEvent.ClientConnectedToServerEvent e) {
        CLIENT.connect(e.manager);
    }

    @SubscribeEvent
    public void disconnected(FMLNetworkEvent.ClientDisconnectionFromServerEvent e) {
        CLIENT.disconnect(e.manager);
    }

    @SubscribeEvent
    public void disconnectedOnServer(FMLNetworkEvent.ServerDisconnectionFromClientEvent e) {
        INPUT.close(e.manager);
    }

    private static NetworkManager connection(EntityPlayer player) {
        if (!(player instanceof EntityPlayerMP p) || p instanceof FakePlayer || p.playerNetServerHandler == null)
            return null;
        return p.playerNetServerHandler.netManager;
    }

    @SubscribeEvent
    public void login(PlayerEvent.PlayerLoggedInEvent e) {
        NetworkManager manager = connection(e.player);
        if (manager != null && manager.isChannelOpen()) INPUT.open(manager);
    }

    @SubscribeEvent
    public void respawn(PlayerEvent.PlayerRespawnEvent e) {
        INPUT.invalidate(connection(e.player));
    }

    @SubscribeEvent
    public void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        INPUT.invalidate(connection(e.player));
    }

    @SubscribeEvent
    public void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        INPUT.close(connection(e.player));
    }

    @SubscribeEvent
    public void end(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        int n = INPUT.beginTick();
        if (n == 0) return;
        long start = Cost.start();
        try {
            while (n-- > 0) {
                RegaliaInput.Order<NetworkManager> order = INPUT.poll();
                if (order == null) break;
                NetworkManager manager = order.connection;
                if (!manager.isChannelOpen() || !(manager.getNetHandler() instanceof NetHandlerPlayServer h)) continue;
                EntityPlayerMP p = h.playerEntity;
                if (p == null || p instanceof FakePlayer || p.playerNetServerHandler != h || h.netManager != manager
                    || p.worldObj == null || p.worldObj.isRemote || !p.isEntityAlive()) continue;
                RegaliaPowers.action(p, order.action);
            }
        } finally {
            Cost.add("Regalia controls", start);
        }
    }
}
