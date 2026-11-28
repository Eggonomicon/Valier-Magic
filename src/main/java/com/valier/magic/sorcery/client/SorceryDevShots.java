package com.valier.magic.sorcery.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

import com.valier.magic.ValierMagic;
import com.valier.magic.client.dev.DevClient;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryGui;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.altar.TileLuminousTable;
import com.valier.magic.sorcery.codex.Knowledge;
import com.valier.magic.sorcery.item.ItemComponent;
import com.valier.magic.sorcery.item.ItemRockCrystal;

/**
 * Valier Sorcery's dev-client screenshots, taken by the core harness
 * ({@code gradlew runClient -PvalierDevClient -PforceEnableMixins=true}):
 * <ol>
 * <li>{@code sorcery-1-night-sky.png}: looking up at midnight, tonight's constellations among the stars;</li>
 * <li>{@code sorcery-2-blocks.png}: the Luminous Crafting Table, every marble shape, both ores, stairs and slab, by
 * day;</li>
 * <li>{@code sorcery-3-table-menu.png}: the table's menu with a parchment pattern and its starlight gauge;</li>
 * <li>{@code sorcery-4-tome.png}: the Astral Tome with Discovery and Luminous Crafting open;</li>
 * <li>{@code sorcery-5-creative-tab.png}: every Valier Sorcery block and item.</li>
 * </ol>
 */
public final class SorceryDevShots {

    private SorceryDevShots() {}

    public static void add() {
        DevClient.add(new NightSky());
        DevClient.add(new Blocks());
        DevClient.add(new TableMenu());
        DevClient.add(new Tome());
        DevClient.add(new DevClient.Shot() {

            @Override
            public String file() {
                return "sorcery-6-nei-table.png";
            }

            @Override
            public boolean hideGui() {
                return false;
            }

            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                if (t == 2) {
                    boolean ok = codechicken.nei.recipe.GuiCraftingRecipe
                        .openRecipeGui(com.valier.magic.sorcery.nei.LuminousTableNei.ID);
                    DevClient.log(
                        "NEI " + com.valier.magic.sorcery.nei.LuminousTableNei.ID
                            + " opened: "
                            + ok
                            + " ("
                            + mc.currentScreen
                            + ")");
                }
                if (t == 10) DevClient.mouse(mc, mc.displayWidth - 4, mc.displayHeight - 4);
                return t >= 20;
            }
        });
        DevClient.add(new DevClient.Shot() {

            @Override
            public String file() {
                return "sorcery-5-creative-tab.png";
            }

            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                if (t == 2) DevClient.creativeTab(mc, SorceryItems.TAB);
                if (t == 10) DevClient.mouse(mc, mc.displayWidth - 4, mc.displayHeight - 4);
                return t >= 20;
            }
        });
    }

    static void clearSky(WorldServer w, long time) {
        w.setWorldTime(time);
        w.getWorldInfo()
            .setRaining(false);
        w.getWorldInfo()
            .setThundering(false);
    }

    /** Midnight, looking up and south over the scene. */
    static final class NightSky implements DevClient.Shot {

        @Override
        public String file() {
            return "sorcery-1-night-sky.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            clearSky(w, 18000);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 2.6, z - 6, 0F, -62F);
            if (t == 50) DevClient
                .log("sky: starlit " + ClientProxy.starlit + ", constellations drawn " + SorcerySkyRenderer.lastDrawn);
            return t >= 60;
        }
    }

    /** The blocks by day: the table in the middle, marble left, sooty marble right, ores and stairs in front. */
    static final class Blocks implements DevClient.Shot {

        @Override
        public String file() {
            return "sorcery-2-blocks.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            clearSky(w, 6000);
            w.setBlock(x, y, z, SorceryBlocks.luminousTable);
            for (int i = 0; i < SorceryBlocks.marble.variants.length; i++)
                w.setBlock(x - 2 - i, y, z, SorceryBlocks.marble, i, 3);
            for (int i = 0; i < SorceryBlocks.sootyMarble.variants.length; i++)
                w.setBlock(x + 2 + i, y, z, SorceryBlocks.sootyMarble, i, 3);
            w.setBlock(x - 1, y, z - 2, SorceryBlocks.rockCrystalOre);
            w.setBlock(x + 1, y, z - 2, SorceryBlocks.aquamarineOre);
            w.setBlock(x - 3, y, z - 2, SorceryBlocks.marbleStairs);
            w.setBlock(x + 3, y, z - 2, SorceryBlocks.marbleSlab);
            w.setBlock(x, y, z - 2, SorceryBlocks.starlightGenerator);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 2.4, z - 4.5, 0F, 28F);
            return t >= 40;
        }
    }

    /** A table at midnight with the parchment pattern and some starlight, its menu opened by the server. */
    static final class TableMenu implements DevClient.Shot {

        @Override
        public String file() {
            return "sorcery-3-table-menu.png";
        }

        @Override
        public boolean hideGui() {
            return false;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            clearSky(w, 18000);
            w.setBlock(x, y, z, SorceryBlocks.luminousTable);
            TileLuminousTable t = (TileLuminousTable) w.getTileEntity(x, y, z);
            if (t == null) return;
            t.setCrafter(player);
            t.setInventorySlotContents(1, new ItemStack(Items.paper, 3));
            t.setInventorySlotContents(3, new ItemStack(Items.paper, 3));
            t.setInventorySlotContents(5, new ItemStack(Items.paper, 3));
            t.setInventorySlotContents(7, new ItemStack(Items.paper, 3));
            t.setInventorySlotContents(4, ItemComponent.make(ItemComponent.AQUAMARINE, 3));
            t.starlight = 620;
            player.inventory.addItemStackToInventory(new ItemStack(SorceryItems.wand));
            player.inventory.addItemStackToInventory(new ItemStack(SorceryItems.tome));
            player.inventory.addItemStackToInventory(
                ItemRockCrystal
                    .withProps(new ItemStack(SorceryItems.rockCrystal), new ItemRockCrystal.Props(280, 72, 10)));
            // The menu is opened by a real right-click from the client once it has the block (see client()): opening
            // it here, in the tick the table is placed, reaches the client before the block does, so it opens nothing.
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 1.6, z - 2.0, 0F, 35F);
            boolean open = mc.currentScreen instanceof GuiLuminousTable;
            boolean seen = mc.theWorld.getTileEntity(x, y, z) instanceof TileLuminousTable;
            if (!open && t >= 10 && t % 20 == 10) {
                DevClient.log(
                    "table menu: client sees the table " + seen
                        + ", screen "
                        + mc.currentScreen
                        + "; right-clicking it");
                if (seen) {
                    if (mc.currentScreen != null) mc.displayGuiScreen(null);
                    mc.thePlayer.setSneaking(false);
                    mc.playerController.onPlayerRightClick(
                        mc.thePlayer,
                        mc.theWorld,
                        mc.thePlayer.getHeldItem(),
                        x,
                        y,
                        z,
                        1,
                        net.minecraft.util.Vec3.createVectorHelper(x + 0.5, y + 1.0, z + 0.5));
                }
            }
            if (open && t % 10 == 0) DevClient.mouse(mc, mc.displayWidth - 4, mc.displayHeight - 4);
            return open && t >= 40;
        }
    }

    /** The Tome with the first two chapters open (granted by the server). */
    static final class Tome implements DevClient.Shot {

        @Override
        public String file() {
            return "sorcery-4-tome.png";
        }

        @Override
        public boolean hideGui() {
            return false;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            Knowledge.grant(player, Knowledge.Tier.BASIC_CRAFT);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            if (t >= 5 && !(mc.currentScreen instanceof GuiAstralTome) && Knowledge.clientTier >= 1) {
                mc.thePlayer.openGui(ValierMagic.instance, SorceryGui.TOME, mc.theWorld, 0, 0, 0);
            }
            if (t == 8) DevClient.mouse(mc, mc.displayWidth - 4, mc.displayHeight - 4);
            return t >= 20 && mc.currentScreen instanceof GuiAstralTome;
        }
    }
}
