package com.valier.magic.embers.umv.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

import com.valier.magic.client.dev.DevClient;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.uhv.BlockUhvCore;
import com.valier.magic.embers.uhv.UhvContent;
import com.valier.magic.embers.umv.BlockRiftBore;
import com.valier.magic.embers.umv.UmvContent;

/**
 * The UMV age's dev-client screenshot: the Rift Bore on a Singularity at night, with a chest of Void Ember Cells on
 * top; the player holds the spacetime runes, a catalyst and the Spacetime armour.
 */
public final class UmvDevShots {

    private UmvDevShots() {}

    public static void add() {
        DevClient.add(new Scene());
    }

    static final class Scene implements DevClient.Shot {

        @Override
        public String file() {
            return "embers-umv-1-scene.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(18000);
            for (int dx = -7; dx <= 7; dx++) for (int dz = -2; dz <= 7; dz++)
                w.setBlock(x + dx, y - 1, z + dz, (dx + dz & 1) == 0 ? Content.archaicBricks : Content.ashenTile, 0, 3);
            // the bore on a Singularity, a chest of its cells on top, catalysts in it
            w.setBlock(x - 3, y, z + 4, UhvContent.singularity, 0, 3);
            ((BlockUhvCore) UhvContent.singularity).placeEdges(w, x - 3, y, z + 4);
            w.setBlock(x - 3, y + 1, z + 4, UmvContent.riftBore, 0, 3);
            ((BlockRiftBore) UmvContent.riftBore).placeEdges(w, x - 3, y + 1, z + 4);
            w.setBlock(x - 3, y + 2, z + 4, Blocks.chest, 0, 3);
            if (w.getTileEntity(x - 3, y + 2, z + 4) instanceof net.minecraft.inventory.IInventory inv)
                inv.setInventorySlotContents(0, new ItemStack(UmvContent.voidCell, 24));
            if (w.getTileEntity(x - 3, y + 1, z + 4) instanceof net.minecraft.inventory.IInventory bore)
                bore.setInventorySlotContents(8, new ItemStack(UmvContent.catalyst, 4));
            // a second bore alone, to show it needs no deep rock
            w.setBlock(x + 4, y, z + 4, UmvContent.riftBore, 0, 3);
            ((BlockRiftBore) UmvContent.riftBore).placeEdges(w, x + 4, y, z + 4);
            w.setBlock(x + 4, y + 1, z + 3, Content.emitter, 1, 3);
            p.inventory.setInventorySlotContents(0, new ItemStack(UmvContent.runeBefore, 1, UmvContent.TIER));
            p.inventory.setInventorySlotContents(1, new ItemStack(UmvContent.runeAfter, 1, UmvContent.TIER));
            p.inventory.setInventorySlotContents(2, new ItemStack(UmvContent.catalyst, 4));
            p.inventory.setInventorySlotContents(3, new ItemStack(UmvContent.voidCell, 16));
            for (int t = 0; t < 4; t++)
                p.inventory.setInventorySlotContents(4 + t, new ItemStack(UmvContent.ARMOUR[t]));
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 4.5, z - 5.5, 0F, 30F);
            return t >= 120 && mc.theWorld.getBlock(x - 3, y + 1, z + 4) == UmvContent.riftBore;
        }
    }
}
