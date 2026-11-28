package com.valier.magic.sorcery.client;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.WorldServer;

import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryGui;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.altar.TileLuminousTable;
import com.valier.magic.sorcery.codex.Knowledge;
import com.valier.magic.sorcery.item.ItemComponent;
import com.valier.magic.sorcery.item.ItemRockCrystal;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The dev client's scene, built on the integrated server's thread once the player is in: midnight, clear sky, a
 * Luminous Crafting Table with the parchment pattern and some starlight, the marble shapes, both ores, and the player's
 * Tome chapters opened. {@link #tick} counts server ticks from then on for {@link DevClient}'s timeline.
 */
public final class DevScene {

    static volatile boolean built;
    static volatile int tick;
    static volatile int x, y, z;
    /** Set by the client: open the table's menu for the player (as a right-click would). */
    static volatile boolean openTable;

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null || server.worldServers == null || server.worldServers.length == 0) return;
        WorldServer w = server.worldServers[0];
        if (w.playerEntities.isEmpty()) return;
        EntityPlayerMP p = (EntityPlayerMP) w.playerEntities.get(0);
        if (!built) {
            build(w, p);
            built = true;
            DevClient.log("scene built at " + x + " " + y + " " + z);
            return;
        }
        tick++;
        // Keep it midnight and clear while the shots are taken.
        w.setWorldTime(18000);
        w.getWorldInfo()
            .setRaining(false);
        if (openTable) {
            openTable = false;
            p.openGui(com.valier.magic.ValierMagic.instance, SorceryGui.TABLE, w, x, y, z);
            DevClient.log("table menu opened");
        }
    }

    private static void build(WorldServer w, EntityPlayerMP p) {
        x = (int) Math.floor(p.posX);
        z = (int) Math.floor(p.posZ) + 6;
        y = w.getTopSolidOrLiquidBlock(x, z);
        w.setWorldTime(18000);
        w.getWorldInfo()
            .setRaining(false);
        w.getWorldInfo()
            .setThundering(false);
        w.setBlock(x, y, z, SorceryBlocks.luminousTable);
        TileLuminousTable t = (TileLuminousTable) w.getTileEntity(x, y, z);
        if (t != null) {
            t.setCrafter(p);
            t.setInventorySlotContents(1, new ItemStack(Items.paper, 3));
            t.setInventorySlotContents(3, new ItemStack(Items.paper, 3));
            t.setInventorySlotContents(5, new ItemStack(Items.paper, 3));
            t.setInventorySlotContents(7, new ItemStack(Items.paper, 3));
            t.setInventorySlotContents(4, ItemComponent.make(ItemComponent.AQUAMARINE, 3));
            t.starlight = 620;
        }
        // Marble shapes to the left, sooty marble to the right, ores and stairs in front.
        for (int i = 0; i < SorceryBlocks.marble.variants.length; i++)
            w.setBlock(x - 2 - i, y, z, SorceryBlocks.marble, i, 3);
        for (int i = 0; i < SorceryBlocks.sootyMarble.variants.length; i++)
            w.setBlock(x + 2 + i, y, z, SorceryBlocks.sootyMarble, i, 3);
        w.setBlock(x - 1, y, z - 2, SorceryBlocks.rockCrystalOre);
        w.setBlock(x + 1, y, z - 2, SorceryBlocks.aquamarineOre);
        w.setBlock(x - 3, y, z - 2, SorceryBlocks.marbleStairs);
        w.setBlock(x + 3, y, z - 2, SorceryBlocks.marbleSlab);
        p.inventory.addItemStackToInventory(new ItemStack(SorceryItems.wand));
        p.inventory.addItemStackToInventory(new ItemStack(SorceryItems.tome));
        p.inventory.addItemStackToInventory(
            ItemRockCrystal.withProps(new ItemStack(SorceryItems.rockCrystal), new ItemRockCrystal.Props(280, 72, 10)));
        Knowledge.grant(p, Knowledge.Tier.BASIC_CRAFT);
    }
}
