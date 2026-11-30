package com.valier.magic.sorcery.machine;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightStorage;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.sorcery.sky.Gathering;
import com.valier.magic.sorcery.sky.SkyEvents;

/**
 * The Astral Gateway (UV): tuned with a Star Chart to a constellation, it links with every other gateway of the same
 * owner and constellation in the world (see {@link GatewayRegistry}). A player using it under the open sky steps to
 * the next gateway of the ring, for {@value #JUMP_COST} starlight from this gateway, which gathers from the sky and
 * takes starlight from neighbours and the network. Only the owner's gateways link, so no one can tune into another
 * player's base.
 */
public class TileAstralGateway extends TileEntity implements MagicScheduler.Worker, IStarlightHandler {

    // ---- what the client renderer shows (StarModel): sent only when it changes
    /** Client: the render state and the item the renderer shows, from the server. */
    public int clientState;
    public net.minecraft.item.ItemStack clientItem;
    private final int[] sentState = { -1, -1 };

    @Override
    public net.minecraft.network.Packet getDescriptionPacket() {
        return com.valier.magic.sorcery.machine.StarModel.packet(this, renderState(), null);
    }

    @Override
    public void onDataPacket(net.minecraft.network.NetworkManager net,
        net.minecraft.network.play.server.S35PacketUpdateTileEntity p) {
        clientState = com.valier.magic.sorcery.machine.StarModel.read(p);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.AxisAlignedBB getRenderBoundingBox() {
        return net.minecraft.util.AxisAlignedBB
            .getBoundingBox(xCoord - 1, yCoord, zCoord - 1, xCoord + 2, yCoord + 3, zCoord + 2);
    }

    protected void syncState() {
        com.valier.magic.sorcery.machine.StarModel.sync(this, renderState(), null, sentState);
    }

    @Override
    public void markDirty() {
        super.markDirty();
        syncState();
    }

    /** Starlight a jump costs here (the Gate of Worlds' is more). */
    protected double jumpCost() {
        return JUMP_COST;
    }

    protected int renderState() {
        int s = (starlight.getStarlight() >= jumpCost() ? com.valier.magic.sorcery.machine.StarModel.LIT : 0)
            | (constellation >= 0 ? com.valier.magic.sorcery.machine.StarModel.WORKING : 0);
        return com.valier.magic.sorcery.machine.StarModel.withConstellation(s, constellation);
    }

    public static final double JUMP_COST = 2000, RATE = 40;
    public final StarlightStorage starlight = new StarlightStorage(16000, Double.MAX_VALUE, 0);
    public UUID owner;
    public String ownerName = "";
    public int constellation = -1;

    @Override
    public boolean canUpdate() {
        return false;
    }

    @Override
    public void validate() {
        super.validate();
        if (worldObj != null && !worldObj.isRemote) MagicScheduler.INSTANCE.schedule(worldObj, this, 1);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (worldObj != null) MagicScheduler.INSTANCE.remove(worldObj, this);
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        if (worldObj != null) MagicScheduler.INSTANCE.remove(worldObj, this);
    }

    @Override
    public boolean isWorkerValid() {
        // the chunk first, so a stale copy never loads it
        return !isInvalid() && worldObj != null
            && worldObj.getChunkProvider()
                .chunkExists(xCoord >> 4, zCoord >> 4)
            && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this;
    }

    @Override
    public String costPart() {
        return "sorcery.gateway";
    }

    @Override
    public int work(long now) {
        int next = workStep(now);
        syncState();
        return next;
    }

    int workStep(long now) {
        starlight.addStarlight(
            Gathering.rate(worldObj, SkyEvents.seed(worldObj), xCoord, yCoord, zCoord, 20) * RATE * 20,
            false);
        return 20;
    }

    /** Server: sets who owns it (who placed it) and records it. */
    public void setOwner(EntityPlayer p) {
        if (p == null || p.getGameProfile() == null) return;
        owner = p.getGameProfile()
            .getId();
        ownerName = p.getCommandSenderName();
        record();
    }

    /** Server: tunes it to constellation {@code c} (a Star Chart's index). */
    public void tune(int c) {
        constellation = c;
        record();
    }

    void record() {
        if (worldObj == null || worldObj.isRemote) return;
        GatewayRegistry.of(worldObj)
            .put(xCoord, yCoord, zCoord, owner, constellation);
        markDirty();
    }

    /** How many gateways share its ring (itself included). */
    public int linkedCount() {
        return ring().size();
    }

    /** The gateways in its ring (itself included). */
    public List<GatewayRegistry.Entry> ring() {
        return owner == null || constellation < 0 ? java.util.Collections.emptyList()
            : GatewayRegistry.of(worldObj)
                .ring(owner, constellation);
    }

    /**
     * Server: {@code p} steps through. Returns 0 on success; 1 not tuned or no partner; 2 not the owner; 3 no
     * starlight;
     * 4 no open sky; 5 the partner is blocked.
     */
    public int jump(EntityPlayer p) {
        if (owner == null || p.getGameProfile() == null
            || !owner.equals(
                p.getGameProfile()
                    .getId()))
            return 2;
        List<GatewayRegistry.Entry> ring = ring();
        if (ring.size() < 2) return 1;
        if (!worldObj.canBlockSeeTheSky(xCoord, yCoord + 1, zCoord)) return 4;
        if (starlight.getStarlight() < JUMP_COST) return 3;
        int me = 0;
        for (int i = 0; i < ring.size(); i++)
            if (ring.get(i).x == xCoord && ring.get(i).y == yCoord && ring.get(i).z == zCoord) me = i;
        GatewayRegistry.Entry to = ring.get((me + 1) % ring.size());
        worldObj.getChunkProvider()
            .loadChunk(to.x >> 4, to.z >> 4);
        if (!worldObj.isAirBlock(to.x, to.y + 1, to.z) || !worldObj.isAirBlock(to.x, to.y + 2, to.z)) return 5;
        starlight.setStarlight(starlight.getStarlight() - JUMP_COST);
        double x = to.x + 0.5, y = to.y + 1.05, z = to.z + 0.5;
        // a bare setPlayerLocation over a long jump can leave the player out of the world (no more chunks)
        com.valier.magic.Teleports.move(p, x, y, z);
        p.fallDistance = 0;
        markDirty();
        return 0;
    }

    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return starlight;
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        starlight.writeToNBT(tag, "Starlight");
        tag.setInteger("Constellation", constellation);
        if (owner != null) {
            tag.setString("Owner", owner.toString());
            tag.setString("OwnerName", ownerName);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        starlight.readFromNBT(tag, "Starlight");
        constellation = tag.hasKey("Constellation") ? tag.getInteger("Constellation") : -1;
        try {
            owner = tag.hasKey("Owner") ? UUID.fromString(tag.getString("Owner")) : null;
        } catch (IllegalArgumentException e) {
            owner = null;
        }
        ownerName = tag.getString("OwnerName");
    }
}
