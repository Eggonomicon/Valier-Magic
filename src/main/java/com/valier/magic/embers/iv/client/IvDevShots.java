package com.valier.magic.embers.iv.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

import com.valier.magic.client.dev.DevClient;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.iv.ArchaicGeyserFeature;
import com.valier.magic.embers.iv.BlockEmberTurbine;
import com.valier.magic.embers.iv.IvContent;
import com.valier.magic.embers.iv.TileGeyserTap;

/** The IV age's dev-client screenshot: a tapped geyser feeding an Ember Turbine, and a Beam Cannon. */
public final class IvDevShots {

    private IvDevShots() {}

    public static void add() {
        DevClient.add(new Scene());
    }

    /** An Archaic Geyser in its archaic ring, a Geyser Tap linked to an Ember Turbine, a Beam Cannon beside them. */
    static final class Scene implements DevClient.Shot {

        @Override
        public String file() {
            return "embers-iv-1-scene.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(6000);
            for (int dx = -6; dx <= 6; dx++) for (int dz = -3; dz <= 5; dz++)
                w.setBlock(x + dx, y - 1, z + dz, (dx + dz & 1) == 0 ? Content.ashenTile : Content.ashenBrick, 0, 3);
            // the geyser in its ring of archaic bricks (sunk into the floor), the tap on it
            ArchaicGeyserFeature.build(w, x - 4, y - 1, z + 1, 1.6);
            w.setBlock(x - 4, y, z + 1, IvContent.geyserTap, 0, 3);
            // the turbine, its dynamo face over a cable spot
            w.setBlock(x + 2, y, z + 2, IvContent.emberTurbine, 0, 3);
            BlockEmberTurbine.placeEdges(w, x + 2, y, z + 2);
            if (w.getTileEntity(x - 4, y, z + 1) instanceof TileGeyserTap tap) tap.link(x + 2, y, z + 2);
            // the cannon, barrel up, at the front
            w.setBlock(x + 5, y, z - 1, IvContent.beamCannon, 0, 3);
            w.setBlock(x - 1, y, z - 1, IvContent.beamCannon, 0, 3);
            p.inventory.setInventorySlotContents(0, new ItemStack(IvContent.grandhammer));
            p.inventory.setInventorySlotContents(1, new ItemStack(IvContent.tyrfing));
            p.inventory.currentItem = 0;
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 3.4, z - 6.5, 0F, 26F);
            return t >= 120 && mc.theWorld.getBlock(x + 2, y, z + 2) == IvContent.emberTurbine;
        }
    }
}
