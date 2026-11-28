package com.valier.magic.embers.ev.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

import com.valier.magic.client.dev.DevClient;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.ev.ItemAspectAsh;

/** The EV age's dev-client screenshot: its machines on an ashen floor. */
public final class EvDevShots {

    private EvDevShots() {}

    public static void add() {
        DevClient.add(new Machines());
    }

    /**
     * Exchange Tablet ringed by pedestals, the Ember Injector, the Crystal Cell and the accelerators on a Heat Coil.
     */
    static final class Machines implements DevClient.Shot {

        @Override
        public String file() {
            return "embers-ev-1-machines.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(6000);
            for (int dx = -5; dx <= 5; dx++) for (int dz = -3; dz <= 4; dz++)
                w.setBlock(x + dx, y - 1, z + dz, (dx + dz & 1) == 0 ? Content.ashenTile : Content.ashenBrick, 0, 3);
            // alchemy: the tablet with five pedestals of ash around it
            w.setBlock(x, y, z + 1, EvContent.exchangeTablet, 0, 3);
            int[][] ped = { { -2, 0 }, { 2, 0 }, { -2, 2 }, { 2, 2 }, { 0, 3 } };
            for (int i = 0; i < ped.length; i++) {
                w.setBlock(x + ped[i][0], y, z + ped[i][1], EvContent.alchemyPedestal, 0, 3);
                if (w.getTileEntity(x + ped[i][0], y, z + ped[i][1]) instanceof net.minecraft.inventory.IInventory inv)
                    inv.setInventorySlotContents(
                        0,
                        new ItemStack(EvContent.aspectAsh, 8, i % ItemAspectAsh.ASPECTS.length));
            }
            // ember: the Crystal Cell and the Injector
            w.setBlock(x - 4, y, z - 1, EvContent.crystalCell, 0, 3);
            w.setBlock(x - 4, y + 1, z - 1, Content.emitter, 1, 3);
            w.setBlock(x + 4, y, z - 1, EvContent.emberInjector, 0, 3);
            // a Heat Coil with a Combustion Chamber beside it and a Catalytic Plug on top
            w.setBlock(x + 4, y, z + 2, Content.heatCoil, 0, 3);
            w.setBlock(x + 5, y, z + 2, EvContent.combustionChamber, 0, 3);
            w.setBlock(x + 4, y + 1, z + 2, EvContent.catalyticPlug, 1, 3);
            p.inventory.setInventorySlotContents(0, new ItemStack(EvContent.blazingRay));
            p.inventory.setInventorySlotContents(1, new ItemStack(EvContent.cinderStaff));
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 3.2, z - 5.5, 0F, 28F);
            return t >= 120 && mc.theWorld.getBlock(x, y, z + 1) == EvContent.exchangeTablet;
        }
    }
}
