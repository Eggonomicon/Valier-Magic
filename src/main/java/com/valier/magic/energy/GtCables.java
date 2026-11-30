package com.valier.magic.energy;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.confluence.ClaimCheck;
import com.valier.magic.confluence.Teams;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import gregtech.api.interfaces.tileentity.IEnergyConnected;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.implementations.MTECable;

/**
 * GT6-style cables (Valier Tweaks 2.4.3 on) connect only where a player connects them, so a Valier Magic block with an
 * EU side (the Ember Kindler and Dynamo, the Athanor's Kindling Hatch, the reactors and engines) connects the GT cables
 * already touching it when a player places it, on the sides where it takes or gives EU, as Valier Tweaks' Grid blocks
 * do. Only cables in land the placer may change (ServerUtilities claims). Wire cutters work on these blocks as on any
 * GT machine.
 */
public final class GtCables {

    public static final GtCables INSTANCE = new GtCables();
    /** Self-tests: cables connected. */
    public static long connected;

    private GtCables() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void placed(BlockEvent.PlaceEvent e) {
        if (e.isCanceled() || e.world.isRemote || e.player == null) return;
        TileEntity te = e.world.getTileEntity(e.x, e.y, e.z);
        if (te instanceof IEnergyConnected c && te.getClass()
            .getName()
            .startsWith("com.valier.magic.")) connectAround(e.world, e.x, e.y, e.z, c, e.player);
    }

    /** Connects the touching GT cables on the block's EU sides; returns how many. */
    public static int connectAround(World w, int x, int y, int z, IEnergyConnected block, EntityPlayer placer) {
        int n = 0;
        String team = placer == null ? null : Teams.of(placer.getUniqueID());
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            if (!block.inputEnergyFrom(d) && !block.outputsEnergyTo(d)) continue;
            int cx = x + d.offsetX, cy = y + d.offsetY, cz = z + d.offsetZ;
            if (!w.blockExists(cx, cy, cz)) continue;
            TileEntity te = w.getTileEntity(cx, cy, cz);
            if (!(te instanceof IGregTechTileEntity g) || !(g.getMetaTileEntity() instanceof MTECable cable)) continue;
            if (team != null && !ClaimCheck.allowed(w, cx >> 4, cz >> 4, team)) continue;
            ForgeDirection back = d.getOpposite();
            if (cable.isConnectedAtSide(back)) continue;
            if (cable.connect(back) > 0 && cable.isConnectedAtSide(back)) {
                n++;
                connected++;
            }
        }
        return n;
    }
}
