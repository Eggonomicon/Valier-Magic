package com.valier.magic.embers.uev.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

import com.valier.magic.client.dev.DevClient;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.uev.BlockUevCore;
import com.valier.magic.embers.uev.UevContent;
import com.valier.magic.embers.uev.UevForged;
import com.valier.magic.embers.uhv.BlockUhvCore;
import com.valier.magic.embers.uhv.UhvContent;

/**
 * The UEV age's dev-client screenshot: the Heart of the Forge on its cradle of Starforged Frames with an Ember
 * Singularity on it, on an archaic floor.
 */
public final class UevDevShots {

    private UevDevShots() {}

    public static void add() {
        DevClient.add(new Scene());
    }

    /**
     * The Heart (centre) on nine Starforged Frames with catalysts in it and an emitter on an edge, an Ember Singularity
     * beside it; the player wears the Confluence Crown and holds the infinity runes, a Starforged Jar and the
     * Grandhammer.
     */
    static final class Scene implements DevClient.Shot {

        @Override
        public String file() {
            return "embers-uev-1-scene.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(18000);
            for (int dx = -7; dx <= 7; dx++) for (int dz = -2; dz <= 7; dz++)
                w.setBlock(x + dx, y - 1, z + dz, (dx + dz & 1) == 0 ? Content.archaicBricks : Content.ashenTile, 0, 3);
            int hx = x, hz = z + 4;
            w.setBlock(hx, y, hz, UevContent.frame, 0, 3);
            for (int[] e : BlockEmberBore.EDGES) w.setBlock(hx + e[0], y, hz + e[1], UevContent.frame, 0, 3);
            w.setBlock(hx, y + 1, hz, UevContent.heart, 0, 3);
            ((BlockUevCore) UevContent.heart).placeEdges(w, hx, y + 1, hz);
            w.setBlock(hx + 1, y + 2, hz - 1, Content.emitter, 1, 3);
            if (w.getTileEntity(hx, y + 1, hz) instanceof net.minecraft.inventory.IInventory inv)
                inv.setInventorySlotContents(0, new ItemStack(UevContent.catalyst, 16));
            w.setBlock(x - 5, y, z + 4, UhvContent.singularity, 0, 3);
            ((BlockUhvCore) UhvContent.singularity).placeEdges(w, x - 5, y, z + 4);
            p.inventory.armorInventory[3] = new ItemStack(UevContent.crown);
            p.inventory.setInventorySlotContents(0, new ItemStack(UevContent.runeGenesis, 1, UevContent.TIER));
            p.inventory.setInventorySlotContents(1, new ItemStack(UevContent.runeEnding, 1, UevContent.TIER));
            p.inventory.setInventorySlotContents(2, new ItemStack(UevContent.jar));
            ItemStack hammer = UevForged.grandhammer(UevForged.grandMaterial());
            if (hammer != null) p.inventory.setInventorySlotContents(3, hammer);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 4.5, z - 5.5, 0F, 30F);
            return t >= 120 && mc.theWorld.getBlock(x, y + 1, z + 4) == UevContent.heart;
        }
    }
}
