package com.valier.magic.embers.uxv.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

import com.valier.magic.client.dev.DevClient;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.uxv.BlockUxvCore;
import com.valier.magic.embers.uxv.ItemConfluenceArmor;
import com.valier.magic.embers.uxv.UxvContent;
import com.valier.magic.embers.uxv.UxvForged;

/**
 * The UXV age's dev-client screenshot: the Eternal Forge feeding the Stellar Hearth on an archaic floor, the player in
 * the Confluence Ascendant.
 */
public final class UxvDevShots {

    private UxvDevShots() {}

    public static void add() {
        DevClient.add(new Scene());
    }

    /**
     * The Eternal Forge (left) and the Stellar Hearth (right) side by side, so the forge pushes into the hearth, with a
     * receptor on the forge and an emitter on the hearth; the player wears the four pieces and holds the Last Hammer
     * and the three runes.
     */
    static final class Scene implements DevClient.Shot {

        @Override
        public String file() {
            return "embers-uxv-1-scene.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(18000);
            for (int dx = -7; dx <= 7; dx++) for (int dz = -2; dz <= 6; dz++)
                w.setBlock(x + dx, y - 1, z + dz, (dx + dz & 1) == 0 ? Content.archaicBricks : Content.ashenTile, 0, 3);
            w.setBlock(x - 2, y, z + 3, UxvContent.forge, 0, 3);
            ((BlockUxvCore) UxvContent.forge).placeEdges(w, x - 2, y, z + 3);
            w.setBlock(x - 2, y + 1, z + 2, Content.receiver, 1, 3);
            w.setBlock(x + 1, y, z + 3, UxvContent.hearth, 0, 3);
            ((BlockUxvCore) UxvContent.hearth).placeEdges(w, x + 1, y, z + 3);
            w.setBlock(x + 1, y + 1, z + 2, Content.emitter, 1, 3);
            p.inventory.armorInventory[3] = ItemConfluenceArmor.fresh(UxvContent.helm);
            p.inventory.armorInventory[2] = ItemConfluenceArmor.fresh(UxvContent.chest);
            p.inventory.armorInventory[1] = ItemConfluenceArmor.fresh(UxvContent.legs);
            p.inventory.armorInventory[0] = ItemConfluenceArmor.fresh(UxvContent.boots);
            ItemStack hammer = UxvForged.lastHammer(UxvForged.metal());
            if (hammer != null) p.inventory.setInventorySlotContents(0, hammer);
            p.inventory.setInventorySlotContents(1, new ItemStack(UxvContent.runeNova, 1, UxvContent.TIER));
            p.inventory.setInventorySlotContents(2, new ItemStack(UxvContent.runeHearth, 1, UxvContent.TIER));
            p.inventory.setInventorySlotContents(3, new ItemStack(UxvContent.runeEternity, 1, UxvContent.TIER));
            p.inventory.currentItem = 0;
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 4.5, z - 5.5, 0F, 30F);
            return t >= 120 && mc.theWorld.getBlock(x - 2, y, z + 3) == UxvContent.forge;
        }
    }
}
