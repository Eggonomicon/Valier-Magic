package com.valier.magic.sorcery.machine;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Teleporter;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

/**
 * The Gate of Worlds (UEV): an Astral Gateway whose ring spans every dimension ({@link WorldGateRegistry}): the owner
 * steps to the next gate of the ring, whatever world it stands in, for {@value #WORLD_JUMP_COST} starlight. Only the
 * owner's gates link.
 */
public class TileWorldGate extends TileAstralGateway {

    @Override
    protected double jumpCost() {
        return WORLD_JUMP_COST;
    }

    public static final double WORLD_JUMP_COST = 8000;

    @Override
    public String costPart() {
        return "sorcery.world_gate";
    }

    @Override
    void record() {
        if (worldObj == null || worldObj.isRemote) return;
        WorldGateRegistry.of(worldObj)
            .put(worldObj.provider.dimensionId, xCoord, yCoord, zCoord, owner, constellation);
        markDirty();
    }

    @Override
    public int linkedCount() {
        return worldRing().size();
    }

    /** The gates in its ring, in every dimension. */
    public List<WorldGateRegistry.Entry> worldRing() {
        return owner == null || constellation < 0 ? java.util.Collections.emptyList()
            : WorldGateRegistry.of(worldObj)
                .ring(owner, constellation);
    }

    @Override
    public List<GatewayRegistry.Entry> ring() {
        return java.util.Collections.emptyList(); // (the world ring is used instead)
    }

    @Override
    public int jump(EntityPlayer p) {
        if (owner == null || p.getGameProfile() == null
            || !owner.equals(
                p.getGameProfile()
                    .getId()))
            return 2;
        List<WorldGateRegistry.Entry> ring = worldRing();
        if (ring.size() < 2) return 1;
        if (!worldObj.canBlockSeeTheSky(xCoord, yCoord + 1, zCoord)) return 4;
        if (starlight.getStarlight() < WORLD_JUMP_COST) return 3;
        int dim = worldObj.provider.dimensionId, me = 0;
        for (int i = 0; i < ring.size(); i++) {
            WorldGateRegistry.Entry e = ring.get(i);
            if (e.dim == dim && e.x == xCoord && e.y == yCoord && e.z == zCoord) me = i;
        }
        WorldGateRegistry.Entry to = ring.get((me + 1) % ring.size());
        WorldServer target = DimensionManager.getWorld(to.dim);
        if (target == null) {
            DimensionManager.initDimension(to.dim);
            target = DimensionManager.getWorld(to.dim);
        }
        if (target == null) return 1;
        target.getChunkProvider()
            .loadChunk(to.x >> 4, to.z >> 4);
        if (!target.isAirBlock(to.x, to.y + 1, to.z) || !target.isAirBlock(to.x, to.y + 2, to.z)) return 5;
        starlight.setStarlight(starlight.getStarlight() - WORLD_JUMP_COST);
        double x = to.x + 0.5, y = to.y + 1.05, z = to.z + 0.5;
        if (to.dim != dim && p instanceof EntityPlayerMP && ((EntityPlayerMP) p).playerNetServerHandler != null) {
            EntityPlayerMP mp = (EntityPlayerMP) p;
            MinecraftServer.getServer()
                .getConfigurationManager()
                .transferPlayerToDimension(mp, to.dim, new Still(target));
            mp.playerNetServerHandler.setPlayerLocation(x, y, z, mp.rotationYaw, mp.rotationPitch);
        } else if (p instanceof EntityPlayerMP && ((EntityPlayerMP) p).playerNetServerHandler != null)
            ((EntityPlayerMP) p).playerNetServerHandler.setPlayerLocation(x, y, z, p.rotationYaw, p.rotationPitch);
        else p.setPosition(x, y, z);
        p.fallDistance = 0;
        markDirty();
        return 0;
    }

    /** A teleporter that makes no portal: the player is placed by the gate itself. */
    static final class Still extends Teleporter {

        Still(WorldServer w) {
            super(w);
        }

        @Override
        public void placeInPortal(net.minecraft.entity.Entity e, double x, double y, double z, float yaw) {}

        @Override
        public boolean placeInExistingPortal(net.minecraft.entity.Entity e, double x, double y, double z, float yaw) {
            return true;
        }

        @Override
        public boolean makePortal(net.minecraft.entity.Entity e) {
            return true;
        }

        @Override
        public void removeStalePortalLocations(long time) {}
    }
}
