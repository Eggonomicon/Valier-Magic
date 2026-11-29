package com.valier.magic.embers.luv.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

import com.valier.magic.client.dev.DevClient;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.confluence.ConfluenceTier;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.luv.LuvContent;

/** The LuV age's dev-client screenshot: the Dawn Reactor with its stores, the Ember Charger and the LuV gear. */
public final class LuvDevShots {

    private LuvDevShots() {}

    public static void add() {
        DevClient.add(new Scene());
    }

    /**
     * The Dawn Reactor on a caminite floor, emitters on its edges, a Crystal Cell beside it, the Ember Charger with
     * cartridges, the Celestial Socketing Altar; the player holds the hammer and carries the excavator and augments.
     */
    static final class Scene implements DevClient.Shot {

        @Override
        public String file() {
            return "embers-luv-1-scene.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(18000); // night: the reactor glows
            for (int dx = -6; dx <= 6; dx++) for (int dz = -4; dz <= 5; dz++) w.setBlock(
                x + dx,
                y - 1,
                z + dz,
                (dx + dz & 1) == 0 ? Content.caminiteBricks : Content.archaicBricks,
                0,
                3);
            // the reactor: the centre builds its edges
            w.setBlock(x, y, z + 2, LuvContent.dawnReactor, 0, 3);
            com.valier.magic.embers.luv.BlockDawnReactor.placeEdges(w, x, y, z + 2);
            if (w.getTileEntity(x, y, z + 2) instanceof IInventory inv)
                inv.setInventorySlotContents(0, new ItemStack(Content.crystalEmber, 32));
            w.setBlock(x - 1, y + 1, z + 1, Content.emitter, 1, 3);
            w.setBlock(x + 1, y + 1, z + 1, Content.emitter, 1, 3);
            // a Crystal Cell against its side, and a Starfire Hearth for the look of the starlight side
            if (EvContent.crystalCell != null) w.setBlock(x + 2, y, z + 2, EvContent.crystalCell, 0, 3);
            w.setBlock(x - 2, y, z + 2, Content.starfireHearth, 0, 3);
            // the Ember Charger with two cartridges and a jar
            w.setBlock(x - 4, y, z - 1, LuvContent.emberCharger, 0, 3);
            if (w.getTileEntity(x - 4, y, z - 1) instanceof IInventory inv) {
                inv.setInventorySlotContents(0, new ItemStack(LuvContent.emberCartridge));
                inv.setInventorySlotContents(1, new ItemStack(LuvContent.emberCartridge));
                inv.setInventorySlotContents(2, new ItemStack(Content.emberJar));
            }
            if (ConfluenceTier.celestialAltar != null) w.setBlock(x + 4, y, z - 1, ConfluenceTier.celestialAltar, 0, 3);
            String m = LuvContent.headMaterial();
            ItemStack hammer = ForgedTools.make(ToolParts.HEAD_HAMMER, m, m, m),
                excavator = ForgedTools.make(ToolParts.HEAD_EXCAVATOR, m, m, m);
            if (hammer != null) p.inventory.setInventorySlotContents(0, hammer);
            if (excavator != null) p.inventory.setInventorySlotContents(1, excavator);
            p.inventory.setInventorySlotContents(2, new ItemStack(LuvContent.cinderJet, 1, 6));
            p.inventory.setInventorySlotContents(3, new ItemStack(LuvContent.inflictorGem, 1, 6));
            p.inventory.setInventorySlotContents(4, new ItemStack(LuvContent.runePhasing, 1, 6));
            p.inventory.setInventorySlotContents(5, new ItemStack(LuvContent.runeRebirth, 1, 6));
            p.inventory.setInventorySlotContents(6, new ItemStack(Content.socketFrame, 1, 6));
            p.inventory.currentItem = 0;
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 3.4, z - 5.5, 0F, 30F);
            return t >= 120 && mc.theWorld.getBlock(x, y, z + 2) == LuvContent.dawnReactor;
        }
    }
}
