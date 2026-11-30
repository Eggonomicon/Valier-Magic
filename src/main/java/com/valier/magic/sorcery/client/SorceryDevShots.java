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
        if (com.valier.magic.client.dev.DevShots.WIKI) wiki();
        DevClient.add(new MachinesA());
        DevClient.add(new MachinesB());
        DevClient.add(new MachinesC(false));
        DevClient.add(new Compare());
        DevClient.add(new MachinesC(true));
        DevClient.add(new CodexShot("sorcery-19-codex-entry.png", "sorcery.attunement", 0, null));
        DevClient.add(new CodexShot("sorcery-20-codex-eternal.png", "sorcery.eternal_tools", 0, null));
        DevClient.add(new CodexShot("sorcery-21-codex-recipe.png", "sorcery.starmetal_lens", 0, null));
        DevClient.add(new CodexShot("sorcery-22-codex-search.png", null, 0, "altar"));
        DevClient.add(new BoonShot()); // 1.2: the boon HUD row and the star elixirs' outlines
        DevClient.add(new DevClient.Shot() {

            @Override
            public String file() {
                return n("sorcery-15-nei-attunement.png", "wiki-sorcery-nei-attunement.png");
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
                return n("sorcery-7-nei-altar.png", "wiki-sorcery-nei-starlight-altar.png");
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
                return n("sorcery-6-nei-table.png", "wiki-sorcery-nei-luminous-table.png");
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
                return n("sorcery-5-creative-tab.png", "wiki-sorcery-creative-tab.png");
            }

            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                if (t == 2) DevClient.creativeTab(mc, SorceryItems.TAB);
                if (t == 10) DevClient.mouse(mc, mc.displayWidth - 4, mc.displayHeight - 4);
                return t >= 20;
            }
        });
    }

    /** A shot's file: its classic name, or its wiki name ({@code wiki-sorcery-<page>}) with -PvalierWiki. */
    static String n(String classic, String wiki) {
        return com.valier.magic.client.dev.DevShots.WIKI ? wiki : classic;
    }

    /**
     * The wiki's Starlight shots that the shared set ({@code DevShots.registerWiki}: every block's first subtype, every
     * item card, every codex tab and page, every quest) doesn't make: later subtypes, scenes, infused and Eternal tool
     * cards, the Eternal grid; and the altar recipes for the data dump.
     */
    static void wiki() {
        DevClient.add(new CelestialScene()); // scenes first: the block shots move the player away
        DevClient.add(new EternalMenu());
        Object[][] blocks = { { "wiki-sorcery-ember-lens.png", SorceryBlocks.lens, 1 },
            { "wiki-sorcery-generator-mk4.png", SorceryBlocks.starlightGenerator, 3 },
            { "wiki-sorcery-relay.png", SorceryBlocks.starlightNode, 1 },
            { "wiki-sorcery-celestial-array.png", SorceryBlocks.starlightNode, 2 },
            { "wiki-sorcery-observatory.png", SorceryBlocks.luvMachine, 1 },
            { "wiki-sorcery-astral-nexus.png", SorceryBlocks.attunementAltar, 1 },
            { "wiki-sorcery-gate-of-worlds.png", SorceryBlocks.astralGateway, 1 },
            { "wiki-sorcery-firmament-ward.png", SorceryBlocks.endgame, 1 },
            { "wiki-sorcery-throne-of-stars.png", SorceryBlocks.endgame, 2 } };
        for (Object[] b : blocks) DevClient.add(
            com.valier.magic.client.dev.DevShots
                .block((String) b[0], (net.minecraft.block.Block) b[1], (Integer) b[2]));
        DevClient.add(
            com.valier.magic.client.dev.DevShots.tooltip(
                "wiki-sorcery-rock-crystal-tooltip.png",
                () -> ItemRockCrystal
                    .withProps(new ItemStack(SorceryItems.rockCrystal), new ItemRockCrystal.Props(312, 81, 40))));
        DevClient.add(
            com.valier.magic.client.dev.DevShots.tooltip(
                "wiki-sorcery-gem-tooltip.png",
                () -> SorceryItems.gems[1].make(3, new ItemRockCrystal.Props(360, 90, 60))));
        DevClient.add(com.valier.magic.client.dev.DevShots.tooltip("wiki-sorcery-infused-tooltip.png", () -> {
            ItemStack head = com.valier.magic.embers.forged.ToolParts
                .make(com.valier.magic.embers.forged.ToolParts.HEAD_PICKAXE, "Titanium");
            ItemStack attuned = com.valier.magic.sorcery.socket.SorceryTraits.attune(
                head,
                com.valier.magic.sorcery.sky.Constellations.byName("evorsio"),
                com.valier.magic.sorcery.socket.SorceryTraits.ALTAR_LEVEL);
            return attuned != null ? attuned : head;
        }));
        DevClient.add(com.valier.magic.client.dev.DevShots.tooltip("wiki-sorcery-starlit-tooltip.png", () -> {
            ItemStack binding = com.valier.magic.embers.forged.ToolParts
                .make(com.valier.magic.embers.forged.ToolParts.BINDING, "Steel");
            ItemStack soaked = binding;
            for (int i = 0; i < 6; i++) {
                ItemStack next = com.valier.magic.sorcery.socket.SorceryTraits.soak(soaked);
                if (next == null) break;
                soaked = next;
            }
            return soaked;
        }));
        DevClient.add(com.valier.magic.client.dev.DevShots.tooltip("wiki-sorcery-eternal-tooltip.png", () -> {
            ItemStack t = eternalReady();
            ItemStack e = t == null ? null : com.valier.magic.embers.forged.ForgedTools.withEternal(t);
            return e != null ? e : new ItemStack(SorceryBlocks.celestialAltar);
        }));
        com.valier.magic.client.dev.WikiDump.addRecipeSource("sorcery_altars", SorceryDevShots::altarRecipes);
    }

    /** A Titanium pickaxe at Reinforced III (ready for the Eternal step), or null. */
    static ItemStack eternalReady() {
        ItemStack t = com.valier.magic.embers.forged.ForgedTools.make(0, "Titanium", "Titanium", "Titanium");
        for (int lvl = 1; t != null && lvl <= com.valier.magic.embers.forged.ForgedTools.MAX_REINFORCED; lvl++)
            t = com.valier.magic.embers.forged.ForgedTools.withReinforcement(t, lvl);
        return t;
    }

    /** The table and altar recipes (tier 1 table, 2 Starlight altar, 3 Celestial altar) and the Eternal grid. */
    static java.util.List<java.util.Map<String, Object>> altarRecipes() {
        java.util.List<java.util.Map<String, Object>> out = new java.util.ArrayList<>();
        String[] machine = { "", "Luminous Crafting Table", "Starlight Crafting Altar", "Celestial Crafting Altar" };
        for (com.valier.magic.sorcery.altar.AltarRecipe r : com.valier.magic.sorcery.altar.AltarRecipes.all()) {
            java.util.Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("id", "sorcery." + r.id);
            m.put("machine", machine[Math.max(1, Math.min(3, r.tier))]);
            m.put("starlight", r.starlight);
            m.put("seconds", r.ticks / 20.0);
            java.util.List<Object> grid = new java.util.ArrayList<>();
            for (int i = 0; i < 9; i++) {
                Object c = r.cell(i);
                grid.add(c instanceof ItemStack ? com.valier.magic.client.dev.WikiDump.item((ItemStack) c) : c);
            }
            m.put("grid", grid);
            m.put("output", com.valier.magic.client.dev.WikiDump.item(r.output()));
            if (r.keepsCrystal) m.put("note", "keeps the crystal's size, purity and cut");
            out.add(m);
        }
        java.util.Map<String, Object> e = new java.util.LinkedHashMap<>();
        e.put("id", "sorcery.eternal");
        e.put("machine", "Celestial Crafting Altar");
        e.put("starlight", com.valier.magic.sorcery.altar.EternalCraft.STARLIGHT);
        e.put("ember", com.valier.magic.sorcery.altar.EternalCraft.EMBER);
        e.put("seconds", com.valier.magic.sorcery.altar.EternalCraft.TICKS / 20.0);
        java.util.List<Object> grid = new java.util.ArrayList<>();
        for (int i = 0; i < 9; i++) {
            boolean corner = i == 0 || i == 2 || i == 6 || i == 8, field = i == 1 || i == 7, plate = i == 3 || i == 5;
            grid.add(
                corner ? com.valier.magic.sorcery.altar.EternalCraft.CIRCUIT
                    : plate ? com.valier.magic.sorcery.altar.EternalCraft.plate()
                        : field
                            ? (Object) com.valier.magic.client.dev.WikiDump
                                .item(com.valier.magic.sorcery.altar.EternalCraft.fieldGenerator())
                            : "a Reinforced III forged tool");
        }
        e.put("grid", grid);
        e.put(
            "note",
            "the tool comes out Eternal (unbreakable) and mended; drawn a little each tick, the altar is fed while it works");
        out.add(e);
        return out;
    }

    /** The Celestial altar in its four pillars, at dusk. */
    static final class CelestialScene implements DevClient.Shot {

        @Override
        public String file() {
            return "wiki-sorcery-celestial-altar-scene.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            clearSky(w, 12500);
            w.setBlock(x, y, z, SorceryBlocks.celestialAltar);
            ItemStack star = com.valier.magic.material.MagicMaterials
                .get(com.valier.magic.material.MagicMaterial.STARMETAL, gregtech.api.enums.OrePrefixes.block, 1);
            net.minecraft.block.Block cap = star == null ? net.minecraft.init.Blocks.gold_block
                : net.minecraft.block.Block.getBlockFromItem(star.getItem());
            int capMeta = star == null ? 0 : star.getItemDamage();
            int pillar = SorceryBlocks.marble.meta("pillar");
            for (int dx = -2; dx <= 2; dx += 4) for (int dz = -2; dz <= 2; dz += 4) {
                w.setBlock(x + dx, y, z + dz, SorceryBlocks.marble, pillar, 3);
                w.setBlock(x + dx, y + 1, z + dz, SorceryBlocks.marble, pillar, 3);
                w.setBlock(x + dx, y + 2, z + dz, cap, capMeta, 3);
            }
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5 - 4.5, y + 3.5, z + 0.5 - 5.5, -40F, 25F);
            return t >= 40;
        }
    }

    /** The Celestial altar's menu with the Eternal grid laid around a Reinforced III pickaxe, part way through. */
    static final class EternalMenu extends TableMenu {

        @Override
        public String file() {
            return "wiki-sorcery-eternal-grid.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            clearSky(w, 18000);
            w.setBlock(x, y, z, SorceryBlocks.celestialAltar);
            if (!(w.getTileEntity(x, y, z) instanceof com.valier.magic.sorcery.altar.TileCelestialAltar)) return;
            com.valier.magic.sorcery.altar.TileCelestialAltar a = (com.valier.magic.sorcery.altar.TileCelestialAltar) w
                .getTileEntity(x, y, z);
            a.setCrafter(player);
            ItemStack[] grid = com.valier.magic.sorcery.altar.EternalCraft.lay(eternalReady());
            if (grid != null) for (int i = 0; i < 9; i++) a.setInventorySlotContents(i, grid[i]);
            a.starlight = 9200;
            a.addEmber(11000, false);
        }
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
            return n("sorcery-1-night-sky.png", "wiki-sorcery-night-sky.png");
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
            return n("sorcery-2-blocks.png", "wiki-sorcery-blocks.png");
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
            return n("sorcery-3-table-menu.png", "wiki-sorcery-luminous-table-gui.png");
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
            return n("sorcery-8-table-pattern.png", "wiki-sorcery-luminous-table-pattern.png");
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

    /**
     * 1.2: the boons from the star elixirs on the HUD (top right: icons, levels, time left), with lucerna's glowing
     * foes in sight and vorux's creatures seen through a stone wall, at night.
     */
    static final class BoonShot implements DevClient.Shot {

        @Override
        public String file() {
            return "sorcery-23-boons.png";
        }

        @Override
        public boolean hideGui() {
            return false;
        }

        @Override
        public void build(net.minecraft.world.WorldServer w, net.minecraft.entity.player.EntityPlayerMP player, int x,
            int y, int z) {
            w.setWorldTime(18000);
            for (int dz = -4; dz <= 4; dz++)
                for (int dy = 0; dy < 3; dy++) w.setBlock(x + 7, y + dy, z + dz, net.minecraft.init.Blocks.stone);
            for (int i = 0; i < 2; i++) {
                net.minecraft.entity.monster.EntityZombie zb = new net.minecraft.entity.monster.EntityZombie(w);
                zb.setLocationAndAngles(x + 10.5, y, z - 1.5 + 3 * i, 90F, 0F);
                zb.func_110163_bv(); // stays
                w.spawnEntityInWorld(zb);
            }
            net.minecraft.entity.monster.EntitySkeleton sk = new net.minecraft.entity.monster.EntitySkeleton(w);
            sk.setLocationAndAngles(x + 4.5, y, z + 2.5, 90F, 0F);
            sk.func_110163_bv();
            w.spawnEntityInWorld(sk);
            net.minecraft.entity.passive.EntityCow cow = new net.minecraft.entity.passive.EntityCow(w);
            cow.setLocationAndAngles(x + 4.5, y, z - 2.5, 90F, 0F);
            w.spawnEntityInWorld(cow);
            com.valier.magic.sorcery.alchemy.StarEffects.apply(player, "lucerna", 1, 6000, false);
            com.valier.magic.sorcery.alchemy.StarEffects.apply(player, "vorux", 1, 2400, false);
            com.valier.magic.sorcery.alchemy.StarEffects.apply(player, "horologium", 3, 900, true);
            com.valier.magic.sorcery.alchemy.StarEffects.apply(player, "pelotrum", 2, 1800, false);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            mc.ingameGUI.getChatGUI()
                .clearChatMessages();
            DevClient.camera(mc, x + 0.5, y + 1.62, z + 0.5, -90F, 8F);
            return t >= 60;
        }
    }

    /** A working Lightwell under the night sky; the player sneaks, so WAILA shows every line. */
    static final class WailaLightwell implements DevClient.Shot {

        @Override
        public String file() {
            return n("sorcery-9-waila-lightwell.png", "wiki-sorcery-lightwell-waila.png");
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
            return n("sorcery-10-waila-table.png", "wiki-sorcery-luminous-table-waila.png");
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
            return n("sorcery-4-codex-map.png", "wiki-sorcery-codex-map.png");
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

    /**
     * A codex screen with every Starlight research shown as known: a research's pages at a spread, or (research null)
     * the map with a search typed in.
     */
    static final class CodexShot implements DevClient.Shot {

        final String file, research, query;
        final int spread;

        CodexShot(String file, String research, int spread, String query) {
            this.file = file;
            this.research = research;
            this.spread = spread;
            this.query = query;
        }

        @Override
        public String file() {
            return file;
        }

        @Override
        public boolean hideGui() {
            return false;
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            if (t == 5) {
                mc.ingameGUI.getChatGUI()
                    .clearChatMessages();
                com.valier.magic.codex.client.CodexClient.showTabAs("sorcery", com.valier.magic.codex.Codex.State.DONE);
                com.valier.magic.codex.client.CodexClient.showTabAs("basics", com.valier.magic.codex.Codex.State.DONE);
                if (research != null) com.valier.magic.codex.client.CodexClient.openPage(research, spread);
                else {
                    com.valier.magic.codex.client.GuiResearchMap.presetSearch(query);
                    com.valier.magic.codex.client.GuiResearchMap.centerOn("sorcery", 12, 0, 0.8F);
                    com.valier.magic.codex.client.CodexClient.open("sorcery");
                }
            }
            if (t % 10 == 0) DevClient.mouse(mc, mc.displayWidth - 4, mc.displayHeight - 4);
            return t >= 30 && mc.currentScreen != null;
        }

        @Override
        public void after(Minecraft mc) {
            mc.displayGuiScreen(null);
            com.valier.magic.codex.client.CodexClient.clearShown();
            com.valier.magic.codex.client.GuiResearchMap.presetSearch("");
        }
    }

    /**
     * The reworked machines, batch (a), at night: the three crafting altars (the Celestial one working, its
     * constellation in the air), both lenses, and the network's Collector, Relay and Celestial Array, all holding
     * starlight.
     */
    static final class MachinesA implements DevClient.Shot {

        @Override
        public String file() {
            return n("sorcery-23-machines-a.png", "wiki-sorcery-machines-a.png");
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            clearSky(w, 12600);
            w.setBlock(x - 5, y, z, SorceryBlocks.luminousTable);
            w.setBlock(x - 3, y, z, SorceryBlocks.starlightAltar);
            w.setBlock(x - 1, y, z, SorceryBlocks.celestialAltar);
            w.setBlock(x + 1, y, z, SorceryBlocks.lens, 0, 3);
            w.setBlock(x + 2, y, z, SorceryBlocks.lens, 1, 3);
            w.setBlock(x + 4, y, z, SorceryBlocks.starlightNode, 0, 3);
            w.setBlock(x + 5, y, z, SorceryBlocks.starlightNode, 1, 3);
            w.setBlock(x + 7, y, z, SorceryBlocks.starlightNode, 2, 3);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 1.0, y + 1.9, z - 4.6, 0F, 16F);
            int lit = com.valier.magic.sorcery.machine.StarModel.LIT,
                work = com.valier.magic.sorcery.machine.StarModel.WORKING;
            int[][] at = { { -5, lit }, { -3, lit }, { -1, lit | work }, { 4, lit | work }, { 5, lit },
                { 7, lit | work } };
            for (int[] a : at) {
                net.minecraft.tileentity.TileEntity te = mc.theWorld.getTileEntity(x + a[0], y, z);
                if (te instanceof TileLuminousTable) ((TileLuminousTable) te).clientState = a[1];
                if (te instanceof com.valier.magic.sorcery.machine.TileStarlightNode)
                    ((com.valier.magic.sorcery.machine.TileStarlightNode) te).clientState = a[1];
            }
            return t >= 50;
        }
    }

    /**
     * The reworked machines, batch (b), at dusk: the Attunement Altar attuning a Resonant crystal (its constellation
     * overhead), the Astral Nexus with its ring of sixteen stars, a working Ritual Pedestal with its gem, a Lightwell
     * and a Crystal Pool full of liquid starlight, and a working Observatory.
     */
    static final class MachinesB implements DevClient.Shot {

        @Override
        public String file() {
            return n("sorcery-24-machines-b.png", "wiki-sorcery-machines-b.png");
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            clearSky(w, 12600);
            w.setBlock(x - 5, y, z, SorceryBlocks.attunementAltar, 0, 3);
            w.setBlock(x - 3, y, z, SorceryBlocks.attunementAltar, 1, 3);
            w.setBlock(x - 1, y, z, SorceryBlocks.ritualPedestal);
            w.setBlock(x + 1, y, z, SorceryBlocks.lightwell);
            w.setBlock(x + 3, y, z, SorceryBlocks.luvMachine, 0, 3);
            w.setBlock(x + 5, y, z, SorceryBlocks.luvMachine, 1, 3);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.0, y + 1.9, z - 4.6, 0F, 16F);
            int lit = com.valier.magic.sorcery.machine.StarModel.LIT,
                work = com.valier.magic.sorcery.machine.StarModel.WORKING;
            net.minecraft.world.World cw = mc.theWorld;
            if (cw.getTileEntity(x - 5, y, z) instanceof com.valier.magic.sorcery.machine.TileAttunementAltar a) {
                a.clientState = com.valier.magic.sorcery.machine.StarModel.withConstellation(lit | work, 1);
                a.clientItem = new ItemStack(SorceryItems.starlitCrystal, 1, 3);
            }
            if (cw.getTileEntity(x - 3, y, z) instanceof com.valier.magic.sorcery.machine.TileAttunementAltar a) {
                a.clientState = lit;
                a.clientItem = ItemComponentTool.part();
            }
            if (cw.getTileEntity(x - 1, y, z) instanceof com.valier.magic.sorcery.machine.TileRitualPedestal p) {
                p.clientState = com.valier.magic.sorcery.machine.StarModel.withConstellation(lit | work, 0);
                p.clientItem = new ItemStack(SorceryItems.gems[0], 1, 3);
            }
            if (cw.getTileEntity(x + 1, y, z) instanceof com.valier.magic.sorcery.machine.TileLightwell l) {
                l.clientState = com.valier.magic.sorcery.machine.StarModel.withLevel(lit | work, 0.7);
                l.clientItem = new ItemStack(SorceryItems.rockCrystal);
            }
            if (cw.getTileEntity(x + 3, y, z) instanceof com.valier.magic.sorcery.machine.TileCrystalPool p) {
                p.clientState = com.valier.magic.sorcery.machine.StarModel.withLevel(lit | work, 0.85);
                p.clientItem = new ItemStack(SorceryItems.gems[4], 1, 3);
            }
            if (cw.getTileEntity(x + 5, y, z) instanceof com.valier.magic.sorcery.machine.TileObservatory o)
                o.clientState = lit | work;
            return t >= 50;
        }
    }

    /**
     * The reworked machines, batch (c), at dusk: the generator line's four grades (Mk I, IV, VII, X and XIII, sending),
     * or the gateways (tuned, charged) with the Celestial Engine, the Firmament Ward and the Throne of Stars.
     */
    static final class MachinesC implements DevClient.Shot {

        final boolean endgame;

        MachinesC(boolean endgame) {
            this.endgame = endgame;
        }

        @Override
        public String file() {
            return endgame ? n("sorcery-26-machines-endgame.png", "wiki-sorcery-machines-endgame.png")
                : n("sorcery-25-generators.png", "wiki-sorcery-generators-line.png");
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            clearSky(w, 12600);
            if (!endgame) {
                int[] metas = { 0, 3, 6, 9, 12 };
                for (int i = 0; i < metas.length; i++)
                    w.setBlock(x - 4 + 2 * i, y, z, SorceryBlocks.starlightGenerator, metas[i], 3);
            } else {
                w.setBlock(x - 5, y, z, SorceryBlocks.astralGateway, 0, 3);
                w.setBlock(x - 3, y, z, SorceryBlocks.astralGateway, 1, 3);
                w.setBlock(x - 0, y, z, SorceryBlocks.endgame, 0, 3);
                w.setBlock(x + 2, y, z, SorceryBlocks.endgame, 1, 3);
                w.setBlock(x + 4, y, z, SorceryBlocks.endgame, 2, 3);
            }
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.0, y + 2.0, z - 4.8, 0F, 17F);
            int lit = com.valier.magic.sorcery.machine.StarModel.LIT,
                work = com.valier.magic.sorcery.machine.StarModel.WORKING;
            net.minecraft.world.World cw = mc.theWorld;
            for (int dx = -6; dx <= 6; dx++) {
                net.minecraft.tileentity.TileEntity te = cw.getTileEntity(x + dx, y, z);
                if (te instanceof com.valier.magic.sorcery.machine.TileStarlightGenerator g) g.clientState = lit | work;
                if (te instanceof com.valier.magic.sorcery.machine.TileAstralGateway g)
                    g.clientState = com.valier.magic.sorcery.machine.StarModel
                        .withConstellation(lit | work, dx < -4 ? 2 : 9);
                if (te instanceof com.valier.magic.sorcery.machine.TileCelestialEngine e)
                    e.clientState = com.valier.magic.sorcery.machine.StarModel.withLevel(lit | work, 0.8);
                if (te instanceof com.valier.magic.sorcery.machine.TileSkyField f) f.clientState = lit | work;
            }
            return t >= 50;
        }
    }

    /**
     * Quality check: the Starlight machines in daylight between GregTech's machine casings and Thaumcraft's devices
     * (arcane worktable, crucible, infusion matrix and pedestal, alembic), as the user compares them.
     */
    static final class Compare implements DevClient.Shot {

        @Override
        public String file() {
            return cpw.mods.fml.common.Loader.isModLoaded("Thaumcraft") ? "sorcery-28-compare-thaumcraft.png"
                : "sorcery-27-compare.png";
        }

        static void put(WorldServer w, int x, int y, int z, String mod, String name, int meta) {
            net.minecraft.block.Block b = cpw.mods.fml.common.registry.GameRegistry.findBlock(mod, name);
            if (b != null) w.setBlock(x, y, z, b, meta, 3);
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            clearSky(w, 4000);
            // back row: GregTech's machine casings, then Thaumcraft's devices when it is loaded (-PvalierThaumcraft),
            // else the Valier Embers machines
            put(w, x - 6, y, z + 2, "gregtech", "gt.blockcasings", 1);
            put(w, x - 5, y, z + 2, "gregtech", "gt.blockcasings", 3);
            put(w, x - 4, y, z + 2, "gregtech", "gt.blockcasings2", 0);
            if (cpw.mods.fml.common.Loader.isModLoaded("Thaumcraft")) {
                put(w, x - 2, y, z + 2, "Thaumcraft", "blockTable", 15); // Arcane Worktable
                put(w, x + 0, y, z + 2, "Thaumcraft", "blockMetalDevice", 0); // Crucible
                put(w, x + 2, y, z + 2, "Thaumcraft", "blockStoneDevice", 1); // pedestal
                put(w, x + 3, y, z + 2, "Thaumcraft", "blockStoneDevice", 2); // runic (infusion) matrix
                put(w, x + 4, y, z + 2, "Thaumcraft", "blockStoneDevice", 1);
                put(w, x + 6, y, z + 2, "Thaumcraft", "blockMetalDevice", 10); // Thaumatorium
                put(w, x + 6, y + 1, z + 2, "Thaumcraft", "blockMetalDevice", 11);
                put(w, x + 7, y, z + 2, "Thaumcraft", "blockMetalDevice", 1); // alembic
            } else {
                put(w, x - 2, y, z + 2, "valiermagic", "dawnstone_anvil", 0);
                put(w, x - 0, y, z + 2, "valiermagic", "socketing_table", 0);
                put(w, x + 2, y, z + 2, "valiermagic", "alchemy_pedestal", 0);
                put(w, x + 4, y, z + 2, "valiermagic", "ember_emitter", 0);
                put(w, x + 6, y, z + 2, "valiermagic", "starforge", 0);
            }
            // front row: Starlight
            w.setBlock(x - 5, y, z, SorceryBlocks.luminousTable);
            w.setBlock(x - 3, y, z, SorceryBlocks.starlightAltar);
            w.setBlock(x - 1, y, z, SorceryBlocks.attunementAltar, 0, 3);
            w.setBlock(x + 1, y, z, SorceryBlocks.ritualPedestal);
            w.setBlock(x + 3, y, z, SorceryBlocks.starlightNode, 0, 3);
            w.setBlock(x + 5, y, z, SorceryBlocks.starlightGenerator, 3, 3);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 2.4, z - 5.2, 0F, 22F);
            for (int dx = -6; dx <= 6; dx++) {
                net.minecraft.tileentity.TileEntity te = mc.theWorld.getTileEntity(x + dx, y, z);
                if (te instanceof TileLuminousTable l) l.clientState = com.valier.magic.sorcery.machine.StarModel.LIT;
                if (te instanceof com.valier.magic.sorcery.machine.TileStarlightNode nd)
                    nd.clientState = com.valier.magic.sorcery.machine.StarModel.LIT;
                if (te instanceof com.valier.magic.sorcery.machine.TileStarlightGenerator g)
                    g.clientState = com.valier.magic.sorcery.machine.StarModel.LIT;
            }
            return t >= 50;
        }
    }

    /** A forged pickaxe head for the Nexus to hold in the shot. */
    static final class ItemComponentTool {

        static ItemStack part() {
            ItemStack h = com.valier.magic.embers.forged.ToolParts
                .make(com.valier.magic.embers.forged.ToolParts.HEAD_PICKAXE, "Titanium");
            return h != null ? h : new ItemStack(SorceryItems.starlitCrystal, 1, 4);
        }
    }

    /** A research's pages: the Luminous Crafting Table, turned to its recipe (drawn by NEI's handler). */
    static final class CodexPage implements DevClient.Shot {

        @Override
        public String file() {
            return n("sorcery-11-codex-page.png", "wiki-sorcery-codex-page.png");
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
            return n("sorcery-12-codex-basics.png", "wiki-sorcery-codex-basics.png");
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
            return n("sorcery-13-codex-constellations.png", "wiki-sorcery-codex-constellations.png");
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
            return n("sorcery-14-attunement-waila.png", "wiki-sorcery-attunement-waila.png");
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
            return n("sorcery-16-ritual-waila.png", "wiki-sorcery-ritual-waila.png");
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
            return n("sorcery-17-late-ages.png", "wiki-sorcery-late-ages.png");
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
            return n("sorcery-18-codex-late.png", "wiki-sorcery-codex-late.png");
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
