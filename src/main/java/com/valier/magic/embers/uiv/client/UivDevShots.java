package com.valier.magic.embers.uiv.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

import com.valier.magic.client.dev.DevClient;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.uiv.BlockChronoForge;
import com.valier.magic.embers.uiv.TileChronoForge;
import com.valier.magic.embers.uiv.TileLatticeNode;
import com.valier.magic.embers.uiv.UivContent;

/**
 * The UIV age's dev-client screenshot: the Chrono Forge between two Lattice Nodes on an archaic floor, a Crystal Cell
 * under each node, a receptor feeding one; the player holds the transcendent runes and the Lattice Tuner.
 */
public final class UivDevShots {

    private UivDevShots() {}

    public static void add() {
        DevClient.add(new Scene());
    }

    static final class Scene implements DevClient.Shot {

        @Override
        public String file() {
            return "embers-uiv-1-scene.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(18000);
            for (int dx = -7; dx <= 7; dx++) for (int dz = -2; dz <= 6; dz++)
                w.setBlock(x + dx, y - 1, z + dz, (dx + dz & 1) == 0 ? Content.archaicBricks : Content.ashenTile, 0, 3);
            // the Chrono Forge in the middle, a host and Time Crystals in it
            w.setBlock(x, y, z + 3, UivContent.chronoForge, 0, 3);
            BlockChronoForge.placeEdges(w, x, y, z + 3);
            if (w.getTileEntity(x, y, z + 3) instanceof TileChronoForge f) {
                f.setInventorySlotContents(TileChronoForge.CATALYST, new ItemStack(UivContent.timeCrystal, 2));
                f.owner = p.getUniqueID();
            }
            // a putting node (left) fed by a receptor on a cell, a taking node (right) on a cell
            w.setBlock(x - 5, y, z + 3, EvContent.crystalCell, 0, 3);
            w.setBlock(x - 5, y + 1, z + 3, UivContent.latticeNode, 0, 3);
            w.setBlock(x - 5, y + 2, z + 3, Content.receiver, 1, 3);
            w.setBlock(x + 5, y, z + 3, EvContent.crystalCell, 0, 3);
            w.setBlock(x + 5, y + 1, z + 3, UivContent.latticeNode, 0, 3);
            w.setBlock(x + 5, y + 2, z + 3, Content.emitter, 1, 3);
            if (w.getTileEntity(x - 5, y + 1, z + 3) instanceof TileLatticeNode a) a.owner = p.getUniqueID();
            if (w.getTileEntity(x + 5, y + 1, z + 3) instanceof TileLatticeNode b) {
                b.owner = p.getUniqueID();
                b.setDrawing(true);
            }
            p.inventory.setInventorySlotContents(0, new ItemStack(UivContent.runeStillfall, 1, UivContent.TIER));
            p.inventory.setInventorySlotContents(1, new ItemStack(UivContent.runeKindling, 1, UivContent.TIER));
            p.inventory.setInventorySlotContents(2, new ItemStack(UivContent.latticeTuner));
            p.inventory.setInventorySlotContents(3, new ItemStack(UivContent.transcendentJar));
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 4.5, z - 5.5, 0F, 30F);
            return t >= 120 && mc.theWorld.getBlock(x, y, z + 3) == UivContent.chronoForge;
        }
    }
}
