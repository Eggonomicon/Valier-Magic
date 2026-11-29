package com.valier.magic.sorcery.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

import com.valier.magic.client.dev.DevClient;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.altar.TileLuminousTable;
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
 * <li>{@code sorcery-4-codex-map.png}: the research map's Sorcery tab, partly learned;</li>
 * <li>{@code sorcery-5-creative-tab.png}: every Valier Sorcery block and item;</li>
 * <li>{@code sorcery-6-nei-table.png}, {@code sorcery-7-nei-altar.png}: the table's and the altar's NEI pages;</li>
 * <li>{@code sorcery-8-table-pattern.png}: the table's menu after a craft used up the paper: the emptied cells show
 * the pattern they remember, faded;</li>
 * <li>{@code sorcery-9-waila-lightwell.png}: WAILA on a working Lightwell, sneaking (all its lines);</li>
 * <li>{@code sorcery-10-waila-table.png}: WAILA on a table mid-craft;</li>
 * <li>{@code sorcery-11-codex-page.png}: the Luminous Crafting Table's research, at its recipe;</li>
 * <li>{@code sorcery-12-codex-basics.png}: the Basics tab (the codex and the GregTech ages).</li>
 * </ol>
 */
public final class SorceryDevShots {

    private SorceryDevShots() {}

    public static void add() {
        DevClient.add(new NightSky());
        DevClient.add(new Blocks());
        DevClient.add(new TableMenu());
        DevClient.add(new TablePattern());
        DevClient.add(new WailaLightwell());
        DevClient.add(new WailaTable());
        DevClient.add(new CodexMap());
        DevClient.add(new CodexPage());
        DevClient.add(new CodexBasics());
        DevClient.add(new CodexConstellations());
        DevClient.add(new AttunementWaila());
        DevClient.add(new RitualWaila());
        DevClient.add(new LateAges());
        DevClient.add(new CodexLate());
        DevClient.add(new DevClient.Shot() {

            @Override
            public String file() {
                return "sorcery-15-nei-attunement.png";
            }

            @Override
            public boolean hideGui() {
                return false;
            }

            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                if (t == 2) DevClient.log(
                    "NEI " + com.valier.magic.sorcery.nei.AttunementNei.ID
                        + " opened: "
                        + codechicken.nei.recipe.GuiCraftingRecipe
                            .openRecipeGui(com.valier.magic.sorcery.nei.AttunementNei.ID));
                if (t == 10) DevClient.mouse(mc, mc.displayWidth - 4, mc.displayHeight - 4);
                return t >= 20;
            }
        });
        DevClient.add(new DevClient.Shot() {

            @Override
            public String file() {
                return "sorcery-7-nei-altar.png";
            }

            @Override
            public boolean hideGui() {
                return false;
            }

            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                if (t == 2) DevClient.log(
                    "NEI " + com.valier.magic.sorcery.nei.LuminousTableNei.ALTAR_ID
                        + " opened: "
                        + codechicken.nei.recipe.GuiCraftingRecipe
                            .openRecipeGui(com.valier.magic.sorcery.nei.LuminousTableNei.ALTAR_ID));
                if (t == 10) DevClient.mouse(mc, mc.displayWidth - 4, mc.displayHeight - 4);
                return t >= 20;
            }
        });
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
            // Batch 2: a Dawnstone lens on the table, the altar with an Ember-charged lens, the Lightwell, a Mk II.
            w.setBlock(x, y + 1, z, SorceryBlocks.lens, 0, 3);
            w.setBlock(x - 2, y, z - 4, SorceryBlocks.starlightAltar);
            w.setBlock(x - 2, y + 1, z - 4, SorceryBlocks.lens, 1, 3);
            w.setBlock(x, y, z - 4, SorceryBlocks.lightwell);
            w.setBlock(x + 2, y, z - 4, SorceryBlocks.starlightGenerator, 1, 3);
            // HV: the Attunement Altar and the Mk III.
            w.setBlock(x - 4, y, z - 4, SorceryBlocks.attunementAltar);
            w.setBlock(x + 4, y, z - 4, SorceryBlocks.starlightGenerator, 2, 3);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 3.2, z - 8.0, 0F, 24F);
            return t >= 40;
        }
    }

    /** A table at midnight with the parchment pattern and some starlight, its menu opened by the server. */
    static class TableMenu implements DevClient.Shot {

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

    /** The table after one craft used the last paper: the four paper cells remember their item (drawn faded). */
    static final class TablePattern extends TableMenu {

        @Override
        public String file() {
            return "sorcery-8-table-pattern.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            clearSky(w, 18000);
            w.setBlock(x, y, z, SorceryBlocks.luminousTable);
            TileLuminousTable t = (TileLuminousTable) w.getTileEntity(x, y, z);
            if (t == null) return;
            for (int c : new int[] { 1, 3, 5, 7 }) t.setInventorySlotContents(c, new ItemStack(Items.paper));
            t.setInventorySlotContents(4, ItemComponent.make(ItemComponent.AQUAMARINE, 3));
            t.starlight = t.maxStarlight();
            for (int i = 0; i < 120 && t.getStackInSlot(TileLuminousTable.OUTPUT) == null; i++) t.updateEntity();
            DevClient.log(
                "pattern: crafted " + t.getStackInSlot(TileLuminousTable.OUTPUT) + ", cell 1 remembers " + t.ghost(1));
        }
    }

    /**
     * Looks at the middle of block (x, y, z) from the north, close, HUD on: the pitch is worked out from where the
     * player's eye really is (the client player's posY is its eye height).
     */
    static void lookAt(Minecraft mc, int x, int y, int z) {
        mc.ingameGUI.getChatGUI()
            .clearChatMessages(); // earlier shots' chat lines out of the picture
        DevClient.camera(mc, x + 0.5, y + 1.75, z - 1.6, 0F, 40F);
        double dy = (y + 0.5) - mc.thePlayer.posY, dz = (z + 0.5) - mc.thePlayer.posZ;
        float pitch = (float) -(Math.atan2(dy, Math.abs(dz)) * 180.0 / Math.PI);
        mc.thePlayer.rotationPitch = mc.thePlayer.prevRotationPitch = pitch;
    }

    /** A working Lightwell under the night sky; the player sneaks, so WAILA shows every line. */
    static final class WailaLightwell implements DevClient.Shot {

        @Override
        public String file() {
            return "sorcery-9-waila-lightwell.png";
        }

        @Override
        public boolean hideGui() {
            return false;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            clearSky(w, 18000);
            w.setBlock(x, y, z, SorceryBlocks.lightwell);
            com.valier.magic.sorcery.machine.TileLightwell t = (com.valier.magic.sorcery.machine.TileLightwell) w
                .getTileEntity(x, y, z);
            if (t == null) return;
            t.tank.fill(com.valier.magic.sorcery.fluid.SorceryFluids.stack(3200), true);
            t.setInventorySlotContents(
                0,
                ItemRockCrystal
                    .withProps(new ItemStack(SorceryItems.rockCrystal, 3), new ItemRockCrystal.Props(240, 60, 8)));
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            lookAt(mc, x, y, z);
            net.minecraft.client.settings.KeyBinding.setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), true);
            if (t == 45) DevClient.log("waila: looking at " + mc.objectMouseOver);
            return t >= 50;
        }

        @Override
        public void after(Minecraft mc) {
            net.minecraft.client.settings.KeyBinding.setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), false);
            mc.displayGuiScreen(null);
        }
    }

    /** A table at night halfway through a parchment craft. */
    static final class WailaTable implements DevClient.Shot {

        @Override
        public String file() {
            return "sorcery-10-waila-table.png";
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
            for (int c : new int[] { 1, 3, 5, 7 }) t.setInventorySlotContents(c, new ItemStack(Items.paper, 16));
            t.setInventorySlotContents(4, ItemComponent.make(ItemComponent.AQUAMARINE, 16));
            t.starlight = 760;
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            lookAt(mc, x, y, z);
            return t >= 50;
        }
    }

    /**
     * The research map on the Sorcery tab: Discovery to Crafting by Starlight known (gold), what comes next available
     * (blue, pulsing), the rest locked. The server grants it; the map opens once the client has the list.
     */
    static final class CodexMap implements DevClient.Shot {

        @Override
        public String file() {
            return "sorcery-4-codex-map.png";
        }

        @Override
        public boolean hideGui() {
            return false;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            com.valier.magic.codex.Codex.force(player, "sorcery.basic_craft");
            com.valier.magic.codex.Codex.force(player, "sorcery.wand");
            com.valier.magic.codex.Codex.force(player, "sorcery.lens");
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            boolean open = mc.currentScreen instanceof com.valier.magic.codex.client.GuiResearchMap;
            if (!open && t >= 5 && com.valier.magic.codex.client.ClientResearch.done.contains("sorcery.basic_craft")) {
                // the start of the tree (the tab's middle is empty sky now that it runs to UXV)
                com.valier.magic.codex.client.GuiResearchMap.centerOn("sorcery", 5, 0, 1F);
                com.valier.magic.codex.client.CodexClient.open("sorcery");
                DevClient.log(
                    "codex: map opened, " + com.valier.magic.codex.client.ClientResearch.done.size()
                        + " research known");
            }
            if (t % 10 == 0) DevClient.mouse(mc, mc.displayWidth - 4, mc.displayHeight - 4);
            return open && t >= 40;
        }
    }

    /** A research's pages: the Luminous Crafting Table, turned to its recipe (drawn by NEI's handler). */
    static final class CodexPage implements DevClient.Shot {

        @Override
        public String file() {
            return "sorcery-11-codex-page.png";
        }

        @Override
        public boolean hideGui() {
            return false;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            com.valier.magic.codex.Codex.force(player, "sorcery.luminous_table");
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            if (t == 5) {
                com.valier.magic.codex.client.GuiResearchPage page = new com.valier.magic.codex.client.GuiResearchPage(
                    com.valier.magic.codex.Codex.get("sorcery.luminous_table"),
                    null);
                mc.displayGuiScreen(page);
                page.showSpread(1);
            }
            if (t % 10 == 0) DevClient.mouse(mc, mc.displayWidth - 4, mc.displayHeight - 4);
            return t >= 30 && mc.currentScreen instanceof com.valier.magic.codex.client.GuiResearchPage;
        }
    }

    /** The Basics tab: the codex and the GregTech ages. */
    static final class CodexBasics implements DevClient.Shot {

        @Override
        public String file() {
            return "sorcery-12-codex-basics.png";
        }

        @Override
        public boolean hideGui() {
            return false;
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            if (t == 5) com.valier.magic.codex.client.CodexClient.open("basics");
            if (t % 10 == 0) DevClient.mouse(mc, mc.displayWidth - 4, mc.displayHeight - 4);
            return t >= 30 && mc.currentScreen instanceof com.valier.magic.codex.client.GuiResearchMap;
        }
    }

    /** The constellation wheel on the Sorcery tab: six constellations found, the rest hidden ("?"). */
    static final class CodexConstellations implements DevClient.Shot {

        @Override
        public String file() {
            return "sorcery-13-codex-constellations.png";
        }

        @Override
        public boolean hideGui() {
            return false;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            com.valier.magic.codex.Codex.force(player, "sorcery.looking_glass");
            for (int i : new int[] { 0, 1, 3, 5, 10, 13 }) com.valier.magic.sorcery.sky.Discovery
                .discover(player, com.valier.magic.sorcery.sky.Constellations.ALL.get(i));
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            if (t == 8) {
                mc.ingameGUI.getChatGUI()
                    .clearChatMessages();
                com.valier.magic.codex.client.GuiResearchMap.centerOn("sorcery", 6, -9, 0.9F);
                com.valier.magic.codex.client.CodexClient.open("sorcery");
            }
            if (t % 10 == 0) DevClient.mouse(mc, mc.displayWidth - 4, mc.displayHeight - 4);
            return t >= 36 && mc.currentScreen instanceof com.valier.magic.codex.client.GuiResearchMap;
        }
    }

    /** An Attunement Altar at night with a Resonant crystal and ember, attuning; WAILA on it, sneaking. */
    static final class AttunementWaila implements DevClient.Shot {

        @Override
        public String file() {
            return "sorcery-14-attunement-waila.png";
        }

        @Override
        public boolean hideGui() {
            return false;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            clearSky(w, 18000);
            com.valier.magic.codex.Codex.force(player, "sorcery.attunement");
            for (com.valier.magic.sorcery.sky.Constellation c : com.valier.magic.sorcery.sky.Discovery.tonight(w))
                com.valier.magic.sorcery.sky.Discovery.discover(player, c);
            w.setBlock(x, y, z, SorceryBlocks.attunementAltar);
            com.valier.magic.sorcery.machine.TileAttunementAltar a = (com.valier.magic.sorcery.machine.TileAttunementAltar) w
                .getTileEntity(x, y, z);
            if (a == null) return;
            a.setInventorySlotContents(
                0,
                ItemRockCrystal.withProps(
                    com.valier.magic.sorcery.socket.SorcerySockets.crystal(3),
                    new ItemRockCrystal.Props(300, 75, 15)));
            a.setAttuner(player);
            a.addEmber(6000, false);
            a.starlight.addStarlight(1500, false);
            for (int i = 0; i < 25; i++) a.work(w.getTotalWorldTime());
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            lookAt(mc, x, y, z);
            net.minecraft.client.settings.KeyBinding.setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), true);
            return t >= 50;
        }

        @Override
        public void after(Minecraft mc) {
            net.minecraft.client.settings.KeyBinding.setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), false);
            mc.displayGuiScreen(null);
        }
    }

    /** A Ritual Pedestal with an Aevitas gem among wheat at night, fed ember; WAILA on it. */
    static final class RitualWaila implements DevClient.Shot {

        @Override
        public String file() {
            return "sorcery-16-ritual-waila.png";
        }

        @Override
        public boolean hideGui() {
            return false;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            clearSky(w, 18000);
            for (int dx = -3; dx <= 3; dx++) for (int dz = 1; dz <= 4; dz++) {
                w.setBlock(x + dx, y - 1, z + dz, net.minecraft.init.Blocks.farmland, 7, 3);
                w.setBlock(x + dx, y, z + dz, net.minecraft.init.Blocks.wheat, (dx + dz + 7) % 8, 3);
            }
            w.setBlock(x, y, z, SorceryBlocks.ritualPedestal);
            com.valier.magic.sorcery.machine.TileRitualPedestal p = (com.valier.magic.sorcery.machine.TileRitualPedestal) w
                .getTileEntity(x, y, z);
            if (p == null) return;
            p.setGem(new ItemStack(SorceryItems.gems[0], 1, 3), player);
            p.addEmber(3000, false);
            p.starlight.addStarlight(1500, false);
            p.work(w.getTotalWorldTime());
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            lookAt(mc, x, y, z);
            return t >= 50;
        }
    }

    /** The late ages' blocks by day: IV network, LuV pool and observatory, UV/UEV gates, UIV-MAX machines, Mk V-XIV. */
    static final class LateAges implements DevClient.Shot {

        @Override
        public String file() {
            return "sorcery-17-late-ages.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            clearSky(w, 6000);
            int[][] row1 = { { 0, 0 }, { 0, 1 }, { 0, 2 } }; // collector, relay, array
            for (int i = 0; i < row1.length; i++)
                w.setBlock(x - 4 + 2 * i, y, z, SorceryBlocks.starlightNode, row1[i][1], 3);
            w.setBlock(x + 2, y, z, SorceryBlocks.luvMachine, 0, 3);
            w.setBlock(x + 4, y, z, SorceryBlocks.luvMachine, 1, 3);
            w.setBlock(x - 4, y, z - 3, SorceryBlocks.astralGateway, 0, 3);
            w.setBlock(x - 2, y, z - 3, SorceryBlocks.astralGateway, 1, 3);
            w.setBlock(x, y, z - 3, SorceryBlocks.attunementAltar, 1, 3);
            w.setBlock(x + 2, y, z - 3, SorceryBlocks.endgame, 0, 3);
            w.setBlock(x + 4, y, z - 3, SorceryBlocks.endgame, 1, 3);
            w.setBlock(x + 6, y, z - 3, SorceryBlocks.endgame, 2, 3);
            for (int m = 4; m < 14; m++)
                w.setBlock(x - 9 + (m - 4) * 2, y, z - 6, SorceryBlocks.starlightGenerator, m, 3);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 3.0, z - 11.0, 0F, 20F);
            return t >= 40;
        }
    }

    /** The research map's late columns: from the network to the Throne of Stars. */
    static final class CodexLate implements DevClient.Shot {

        @Override
        public String file() {
            return "sorcery-18-codex-late.png";
        }

        @Override
        public boolean hideGui() {
            return false;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            com.valier.magic.codex.Codex.force(player, "sorcery.gateway");
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            if (t == 8) {
                mc.ingameGUI.getChatGUI()
                    .clearChatMessages();
                com.valier.magic.codex.client.GuiResearchMap.centerOn("sorcery", 34, 1, 0.75F);
                com.valier.magic.codex.client.CodexClient.open("sorcery");
            }
            if (t % 10 == 0) DevClient.mouse(mc, mc.displayWidth - 4, mc.displayHeight - 4);
            return t >= 36 && mc.currentScreen instanceof com.valier.magic.codex.client.GuiResearchMap;
        }
    }
}
