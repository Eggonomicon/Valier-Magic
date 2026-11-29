package com.valier.magic.embers.uhv.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

import com.valier.magic.client.dev.DevClient;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.uhv.BlockUhvCore;
import com.valier.magic.embers.uhv.UhvContent;
import com.valier.magic.embers.uhv.UhvForged;

/** The UHV age's dev-client screenshot: the Ember Singularity and the Dawn Reactor Mk II on an archaic floor. */
public final class UhvDevShots {

    private UhvDevShots() {}

    public static void add() {
        DevClient.add(new Scene());
    }

    /**
     * The Singularity (left) with a receptor on an edge, the reactor (right) with an emitter on an edge and Wildfire
     * Cores in it, a Crystal Cell between them; the player holds the cosmic runes and a starlight core.
     */
    static final class Scene implements DevClient.Shot {

        @Override
        public String file() {
            return "embers-uhv-1-scene.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(18000);
            for (int dx = -7; dx <= 7; dx++) for (int dz = -2; dz <= 6; dz++)
                w.setBlock(x + dx, y - 1, z + dz, (dx + dz & 1) == 0 ? Content.archaicBricks : Content.ashenTile, 0, 3);
            w.setBlock(x - 4, y, z + 3, UhvContent.singularity, 0, 3);
            ((BlockUhvCore) UhvContent.singularity).placeEdges(w, x - 4, y, z + 3);
            w.setBlock(x - 4, y + 1, z + 2, Content.receiver, 1, 3);
            w.setBlock(x + 4, y, z + 3, UhvContent.reactor, 0, 3);
            ((BlockUhvCore) UhvContent.reactor).placeEdges(w, x + 4, y, z + 3);
            w.setBlock(x + 4, y + 1, z + 2, Content.emitter, 1, 3);
            if (w.getTileEntity(x + 4, y, z + 3) instanceof net.minecraft.inventory.IInventory inv)
                inv.setInventorySlotContents(0, new ItemStack(EvContent.wildfireCore, 16));
            w.setBlock(x, y, z + 3, EvContent.crystalCell, 0, 3);
            p.inventory.setInventorySlotContents(0, new ItemStack(UhvContent.runeAeon, 1, UhvContent.TIER));
            p.inventory.setInventorySlotContents(1, new ItemStack(UhvContent.runeHollow, 1, UhvContent.TIER));
            String m = UhvForged.coreMaterial();
            if (m != null) p.inventory.setInventorySlotContents(2, UhvForged.core(m, 2000));
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 4.5, z - 5.5, 0F, 30F);
            return t >= 120 && mc.theWorld.getBlock(x - 4, y, z + 3) == UhvContent.singularity;
        }
    }
}
