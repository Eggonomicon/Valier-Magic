package com.valier.magic.embers.uv.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

import com.valier.magic.client.dev.DevClient;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.uv.BlockStarfireReactor;
import com.valier.magic.embers.uv.UvContent;

import gregtech.api.enums.ItemList;

/** The UV age's dev-client screenshot: the Starfire Reactor fed by both arts, beside the Ember Charger Mk II. */
public final class UvDevShots {

    private UvDevShots() {}

    public static void add() {
        DevClient.add(new Scene());
    }

    /**
     * At night on an ashen floor: the Starfire Reactor's ring with a UV hull on its centre, receptors and an emitter on
     * its edges, an Ember Prism at its side; the Ember Charger Mk II with a Grand Cartridge, and the neutronium runes
     * in
     * the hotbar.
     */
    static final class Scene implements DevClient.Shot {

        @Override
        public String file() {
            return "embers-uv-1-starfire.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(18000); // midnight: the reactor's starlight and the Eclipse rune's hour
            for (int dx = -5; dx <= 5; dx++) for (int dz = -3; dz <= 4; dz++)
                w.setBlock(x + dx, y - 1, z + dz, (dx + dz & 1) == 0 ? Content.ashenTile : Content.ashenBrick, 0, 3);
            // the reactor, centre at (x, y, z + 1), with a UV hull standing on it
            w.setBlock(x, y, z + 1, UvContent.starfireReactor, 0, 3);
            BlockStarfireReactor.placeEdges(w, x, y, z + 1);
            ItemStack hull = ItemList.Hull_UV.get(1);
            if (hull != null) hull.tryPlaceItemIntoWorld(p, w, x, y, z + 1, 1, 0.5f, 1f, 0.5f);
            // ember: a receptor on an edge, an emitter aimed at it; starlight: an Ember Prism at the west edge
            w.setBlock(x + 1, y + 1, z + 2, Content.receiver, 1, 3);
            w.setBlock(x + 3, y, z + 3, Content.emitter, 1, 3);
            w.setBlock(x - 2, y, z + 1, Content.emberPrism, 0, 3);
            // the charger with a Grand Cartridge in it
            w.setBlock(x + 4, y, z - 1, UvContent.emberChargerMk2, 0, 3);
            if (w.getTileEntity(x + 4, y, z - 1) instanceof net.minecraft.inventory.IInventory inv)
                inv.setInventorySlotContents(0, new ItemStack(UvContent.grandCartridge));
            p.inventory.setInventorySlotContents(0, new ItemStack(UvContent.grandCartridge));
            p.inventory.setInventorySlotContents(1, new ItemStack(UvContent.runeEclipse, 1, UvContent.UV));
            p.inventory.setInventorySlotContents(2, new ItemStack(UvContent.runeNadir, 1, UvContent.UV));
            p.inventory.setInventorySlotContents(3, new ItemStack(Content.socketFrame, 1, UvContent.UV));
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 3.4, z - 5.0, 0F, 30F);
            return t >= 120 && mc.theWorld.getBlock(x, y, z + 1) == UvContent.starfireReactor;
        }
    }
}
