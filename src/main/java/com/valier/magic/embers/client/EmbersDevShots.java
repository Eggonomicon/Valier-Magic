package com.valier.magic.embers.client;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

import com.valier.magic.client.dev.DevClient;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.entity.EntityAncientGolem;
import com.valier.magic.embers.tile.TileCopperCell;
import com.valier.magic.embers.tile.TileEmitter;
import com.valier.magic.socket.SocketHosts;

/**
 * The Embers school's dev-client screenshots: its machines in daylight with an Ancient Golem, the Ancient Codex
 * (contents
 * and the Superheater entry), the Atmospheric Gauge's needle, a socketed pickaxe's tooltip, and the creative tab.
 */
public final class EmbersDevShots {

    private EmbersDevShots() {}

    public static void add() {
        for (com.valier.magic.embers.EmbersTier t : com.valier.magic.embers.EmbersTier.loaded()) t.devShots();
        DevClient.add(new Machines());
        DevClient.add(screen("embers-2-codex.png", () -> new GuiCodex()));
        DevClient.add(screen("embers-3-codex-superheater.png", () -> new GuiCodex("superheater")));
        DevClient.add(new Gauge());
        DevClient.add(new Tooltip());
        DevClient.add(nei("embers-7-nei-melter.png", "valiermagic.melter"));
        DevClient.add(nei("embers-8-nei-mixer.png", "valiermagic.mixer"));
        DevClient.add(new Hybrids());
        DevClient.add(new HearthfireTooltip());
        DevClient.add(nei("embers-11-nei-rune-scribe.png", "valiermagic.rune_scribe"));
        DevClient.add(nei("embers-12-nei-socketing.png", "valiermagic.socketing"));
        DevClient.add(new MvScene());
        DevClient.add(new MvTooltip());
        DevClient.add(nei("embers-15-nei-starforge.png", "valiermagic.starforge"));
        DevClient.add(new WailaTable());
        DevClient.add(new WailaDynamo());
        DevClient.add(new HvScene());
        DevClient.add(new WailaInferno());
        DevClient.add(new DevClient.Shot() {

            @Override
            public String file() {
                return "embers-6-creative-tab.png";
            }

            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                if (t == 2) DevClient.creativeTab(mc, Content.TAB);
                if (t == 10) DevClient.mouse(mc, mc.displayWidth - 4, mc.displayHeight - 4);
                return t >= 20;
            }
        });
    }

    static void set(WorldServer w, int x, int y, int z, Block b, int meta) {
        w.setBlock(x, y, z, b, meta, 3);
    }

    /**
     * WAILA under the crosshair, HUD on: the camera 2 blocks north of the block at (x, y, z), looking down at its north
     * face; {@code sneak} holds the sneak key for WAILA's longer view.
     */
    abstract static class WailaShot implements DevClient.Shot {

        final String file;
        final boolean sneak;

        WailaShot(String file, boolean sneak) {
            this.file = file;
            this.sneak = sneak;
        }

        @Override
        public String file() {
            return file;
        }

        @Override
        public boolean hideGui() {
            return false;
        }

        abstract Block block();

        /** The camera: 2 blocks north of the block, looking down at its north face. */
        void aim(Minecraft mc, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 1.6, z - 1.0, 0F, 50F);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            mc.thePlayer.inventory.currentItem = 8; // an empty hand
            if (sneak) net.minecraft.client.settings.KeyBinding
                .setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), true);
            aim(mc, x, y, z);
            boolean seen = mc.theWorld.getBlock(x, y, z) == block();
            boolean aimed = mc.objectMouseOver != null && mc.objectMouseOver.blockX == x
                && mc.objectMouseOver.blockY == y
                && mc.objectMouseOver.blockZ == z;
            if (t % 40 == 0) DevClient.log(file + " t=" + t + ": block seen " + seen + ", crosshair on it " + aimed);
            return t >= 100 && seen && aimed || t >= 300;
        }

        @Override
        public void after(Minecraft mc) {
            if (sneak) net.minecraft.client.settings.KeyBinding
                .setKeyBindState(mc.gameSettings.keyBindSneak.getKeyCode(), false);
            DevClient.Shot.super.after(mc);
        }
    }

    /** WAILA on a Socketing Table: its next job and cost, waiting for starlight, the host's level and sockets. */
    static final class WailaTable extends WailaShot {

        WailaTable() {
            super("embers-16-waila-socketing-table.png", false);
        }

        @Override
        Block block() {
            return Content.socketingTable;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(6000);
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++)
                set(w, x + dx, y - 1, z + dz, (dx + dz & 1) == 0 ? Content.archaicBricks : Content.caminiteBricks, 0);
            set(w, x, y, z, Content.socketingTable, 0);
            ItemStack pick = new ItemStack(Items.iron_pickaxe);
            SocketHosts.enableHeat(pick);
            for (int lv = 0; lv < 2; lv++) {
                SocketHosts.addHeat(pick, SocketHosts.heatToTemper(lv));
                SocketHosts.temper(pick);
            }
            SocketHosts.raiseSocket(pick, 1);
            SocketHosts.insert(pick, new ItemStack(Content.blastingCore, 1, 0));
            if (w.getTileEntity(x, y, z) instanceof com.valier.magic.embers.hybrid.TileSocketingTable table) {
                table.setInventorySlotContents(com.valier.magic.embers.hybrid.TileSocketingTable.HOST, pick);
                table.setInventorySlotContents(
                    com.valier.magic.embers.hybrid.TileSocketingTable.PART,
                    new ItemStack(Content.superheater, 1, 1));
                table.addEmber(8000, false);
            }
        }
    }

    /**
     * Batch 3 (HV): the Inferno Forge, Heat Coil, Siphon, a Melter with its Geologic Separator, a relay and a splitter.
     */
    static final class HvScene implements DevClient.Shot {

        @Override
        public String file() {
            return "embers-18-hv.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(6000);
            for (int dx = -6; dx <= 6; dx++) for (int dz = -3; dz <= 5; dz++)
                set(w, x + dx, y - 1, z + dz, (dx + dz & 1) == 0 ? Content.archaicBricks : Content.caminiteBricks, 0);
            set(w, x, y, z + 2, Content.infernoForge, 0);
            com.valier.magic.embers.hv.BlockInfernoForge.placeEdges(w, x, y, z + 2);
            set(w, x - 4, y, z, Content.heatCoil, 0);
            set(w, x - 4, y, z + 3, Content.emberSiphon, 0);
            set(w, x + 4, y, z, Content.melter, 0);
            set(w, x + 4, y + 1, z, Content.melter, 1);
            set(w, x + 5, y + 1, z, Content.geoSeparator, 0);
            set(w, x + 4, y, z + 3, Content.emberRelay, 0);
            set(w, x + 4, y + 1, z + 4, Content.beamSplitter, 0);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 3.2, z - 5.0, 0F, 25F);
            return t >= 120 && mc.theWorld.getBlock(x, y, z + 2) == Content.infernoForge || t >= 300;
        }
    }

    /** WAILA on the Inferno Forge holding a level-4 host and Ember Crystals: what it needs, cost, the host. */
    static final class WailaInferno extends WailaShot {

        WailaInferno() {
            super("embers-19-waila-inferno-forge.png", false);
        }

        /** Above the centre, looking down past the edges onto its top. */
        @Override
        void aim(Minecraft mc, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 2.8, z - 0.6, 0F, 72F);
        }

        @Override
        Block block() {
            return Content.infernoForge;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(6000);
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++)
                set(w, x + dx, y - 1, z + dz, (dx + dz & 1) == 0 ? Content.archaicBricks : Content.caminiteBricks, 0);
            set(w, x, y, z, Content.infernoForge, 0);
            com.valier.magic.embers.hv.BlockInfernoForge.placeEdges(w, x, y, z);
            ItemStack pick = new ItemStack(Items.diamond_pickaxe);
            SocketHosts.enableHeat(pick);
            for (int lv = 0; lv < 2; lv++) {
                SocketHosts.addHeat(pick, SocketHosts.heatToTemper(lv));
                SocketHosts.temper(pick);
            }
            SocketHosts.raiseSocket(pick, 3);
            if (w.getTileEntity(x, y, z) instanceof com.valier.magic.embers.hv.TileInfernoForge f) {
                f.setInventorySlotContents(com.valier.magic.embers.hv.TileInfernoForge.HOST, pick);
                f.setInventorySlotContents(
                    com.valier.magic.embers.hv.TileInfernoForge.CRYSTALS,
                    new ItemStack(Content.crystalEmber, 3));
                f.addEmber(12000, false);
            }
        }
    }

    /** WAILA on an Ember Dynamo feeding a Kindler, sneaking: EU/t, the EU total, ember and its flow out. */
    static final class WailaDynamo extends WailaShot {

        WailaDynamo() {
            super("embers-17-waila-dynamo-sneaking.png", true);
        }

        @Override
        Block block() {
            return Content.emberDynamo;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(6000);
            for (int dx = -3; dx <= 3; dx++) for (int dz = -3; dz <= 3; dz++)
                set(w, x + dx, y - 1, z + dz, (dx + dz & 1) == 0 ? Content.archaicBricks : Content.caminiteBricks, 0);
            set(w, x, y, z, Content.emberDynamo, 0);
            set(w, x + 1, y, z, Content.emberKindler, 0);
            if (w.getTileEntity(x, y, z) instanceof com.valier.magic.embers.tile.TileEmberDynamo d)
                d.addEmber(8000, false);
        }
    }

    /** All the machines in a row, linked emitter to receptor and firing, an Ancient Golem beside them. */
    static final class Machines implements DevClient.Shot {

        @Override
        public String file() {
            return "embers-1-machines.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(6000);
            for (int dx = -9; dx <= 12; dx++) for (int dz = -3; dz <= 8; dz++)
                set(w, x + dx, y - 1, z + dz, (dx + dz & 1) == 0 ? Content.archaicBricks : Content.caminiteBricks, 0);
            set(w, x - 7, y, z, Content.emberBore, 0);
            BlockEmberBore.placeEdges(w, x - 7, y, z);
            set(w, x - 3, y, z, Content.activator, 0);
            set(w, x - 3, y + 1, z, Content.activator, 1);
            set(w, x, y, z, Content.copperCell, 0);
            set(w, x, y + 1, z, Content.emitter, 1);
            set(w, x - 1, y + 1, z, Blocks.redstone_block, 0);
            set(w, x, y, z + 6, Content.copperCell, 0);
            set(w, x, y + 1, z + 6, Content.receiver, 1);
            if (w.getTileEntity(x, y, z) instanceof TileCopperCell c) c.addEmber(20000, false);
            if (w.getTileEntity(x, y + 1, z) instanceof TileEmitter em) em.setTarget(x, y + 1, z + 6);
            set(w, x + 3, y, z, Content.melter, 0);
            set(w, x + 3, y + 1, z, Content.melter, 1);
            set(w, x + 6, y, z, Content.bin, 0);
            set(w, x + 6, y + 1, z, Content.stampBase, 0);
            set(w, x + 6, y + 3, z, Content.stamper, 0);
            set(w, x + 9, y, z, Content.mixer, 0);
            set(w, x + 9, y + 1, z, Content.mixer, 1);
            set(w, x + 11, y, z + 3, Content.emberDynamo, 0);
            set(w, x + 11, y, z + 5, Content.emberKindler, 0);
            set(w, x - 3, y, z + 4, Content.archaicLight, 0);
            set(w, x + 3, y, z + 4, Content.mechCore, 0);
            set(w, x + 6, y, z + 5, Content.starfireHearth, 0);
            set(w, x + 8, y, z + 5, Content.emberPrism, 0);
            EntityAncientGolem g = new EntityAncientGolem(w);
            g.setLocationAndAngles(x - 4.5, y, z + 6.5, 200, 0);

            w.spawnEntityInWorld(g);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            // facing south (+z), so +x is on the left of the picture
            DevClient.camera(mc, x + 2.0, y + 3.6, z - 6.0, 0F, 26F);
            boolean cell = mc.theWorld.getBlock(x, y, z) == Content.copperCell,
                bore = mc.theWorld.getBlock(x - 7, y, z) == Content.emberBore,
                mixer = mc.theWorld.getBlock(x + 9, y, z) == Content.mixer;
            if (t % 40 == 0) DevClient.log(
                "machines t=" + t
                    + ": client sees cell "
                    + cell
                    + ", bore "
                    + bore
                    + ", mixer "
                    + mixer
                    + ", player at "
                    + (int) mc.thePlayer.posX
                    + ","
                    + (int) mc.thePlayer.posZ);
            if (t == 120 && !(cell && mixer)) mc.renderGlobal.loadRenderers(); // redraw every chunk
            return t >= 160 && cell && bore && mixer || t >= 390;
        }
    }

    /** Holding the Atmospheric Gauge, HUD on. */
    static final class Gauge implements DevClient.Shot {

        @Override
        public String file() {
            return "embers-4-gauge.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            p.inventory.currentItem = 0;
            p.inventory.setInventorySlotContents(0, new ItemStack(Content.emberDetector));
            p.inventoryContainer.detectAndSendChanges();
        }

        @Override
        public boolean hideGui() {
            return false;
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            mc.thePlayer.inventory.currentItem = 0;
            DevClient.camera(mc, x + 0.5, y + 1.6, z - 3, 0F, 10F);
            return t >= 40;
        }
    }

    /** A pickaxe at level 2 with a Superheater (LV) and a Blasting Core socketed, its tooltip in the inventory. */
    static final class Tooltip implements DevClient.Shot {

        @Override
        public String file() {
            return "embers-5-socketed-tooltip.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            ItemStack pick = new ItemStack(Items.iron_pickaxe);
            SocketHosts.enableHeat(pick);
            for (int lv = 0; lv < 2; lv++) {
                SocketHosts.addHeat(pick, SocketHosts.heatToTemper(lv));
                SocketHosts.temper(pick);
            }
            SocketHosts.raiseSocket(pick, 1);
            SocketHosts.insert(pick, new ItemStack(Content.superheater, 1, 1));
            SocketHosts.insert(pick, new ItemStack(Content.blastingCore, 1, 0));
            SocketHosts.addHeat(pick, 431);
            p.inventory.setInventorySlotContents(0, pick);
            p.inventory.setInventorySlotContents(1, new ItemStack(Content.superheater, 1, 0));
            p.inventory.setInventorySlotContents(2, new ItemStack(Content.blastingCore, 1, 1));
            p.inventoryContainer.detectAndSendChanges();
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            // creative mode: the creative inventory (its bottom row is the hotbar), on the Embers tab
            if (t == 2) DevClient.creativeTab(mc, Content.TAB);
            if (t >= 4) {
                ScaledResolution r = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
                int f = r.getScaleFactor();
                int left = (r.getScaledWidth() - 195) / 2, top = (r.getScaledHeight() - 136) / 2;
                DevClient.mouse(mc, (left + 9 + 8) * f, (top + 112 + 8) * f); // hotbar slot 1: the pickaxe
            }
            return t >= 30;
        }
    }

    /** Batch 1: Socketing Table, Rune Scribe, Dawnstone Anvil with a sword on it, Starfire Hearth and Ember Prism. */
    static final class Hybrids implements DevClient.Shot {

        @Override
        public String file() {
            return "embers-9-hybrids.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(6000);
            for (int dx = -5; dx <= 5; dx++) for (int dz = -2; dz <= 4; dz++)
                set(w, x + dx, y - 1, z + dz, (dx + dz & 1) == 0 ? Content.archaicBricks : Content.caminiteBricks, 0);
            set(w, x + 3, y, z, Content.socketingTable, 0);
            set(w, x + 3, y + 1, z, Content.receiver, 1);
            set(w, x + 2, y, z, Content.emberPrism, 0);
            set(w, x, y, z, Content.runeScribe, 0);
            set(w, x - 3, y, z, Content.dawnstoneAnvil, 0);
            set(w, x - 3, y, z + 3, Content.starfireHearth, 0);
            set(w, x, y, z + 3, Content.emberPrism, 0);
            if (w.getTileEntity(x - 3, y, z) instanceof com.valier.magic.embers.tile.TileInventory a)
                a.setInventorySlotContents(0, new ItemStack(Items.iron_sword));
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 2.6, z - 4.5, 0F, 28F);
            return t >= 120 && mc.theWorld.getBlock(x + 3, y, z) == Content.socketingTable;
        }
    }

    /** A pickaxe with a Kindled Crystal, a Superheater (the Hearthfire set) and a Rune of Haste, its tooltip. */
    static final class HearthfireTooltip implements DevClient.Shot {

        @Override
        public String file() {
            return "embers-10-hearthfire-tooltip.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            ItemStack pick = new ItemStack(Items.diamond_pickaxe);
            SocketHosts.enableHeat(pick);
            for (int lv = 0; lv < 2; lv++) {
                SocketHosts.addHeat(pick, SocketHosts.heatToTemper(lv));
                SocketHosts.temper(pick);
            }
            SocketHosts.raiseSocket(pick, 1);
            SocketHosts.addHeat(pick, SocketHosts.heatToTemper(2));
            SocketHosts.temper(pick);
            SocketHosts.raiseSocket(pick, 1);
            ItemStack k = com.valier.magic.sorcery.item.ItemRockCrystal.withProps(
                new ItemStack(Content.kindledCrystal),
                new com.valier.magic.sorcery.item.ItemRockCrystal.Props(320, 80, 60));
            SocketHosts.insert(pick, k);
            SocketHosts.insert(pick, new ItemStack(Content.runeHaste, 1, 1));
            SocketHosts.insert(pick, new ItemStack(Content.superheater, 1, 0));
            SocketHosts.addHeat(pick, 120);
            p.inventory.setInventorySlotContents(0, pick);
            p.inventory.setInventorySlotContents(1, k.copy());
            p.inventory.setInventorySlotContents(2, new ItemStack(Content.runeWarding, 1, 1));
            p.inventoryContainer.detectAndSendChanges();
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            if (t == 2) DevClient.creativeTab(mc, Content.TAB);
            if (t >= 4) {
                ScaledResolution r = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
                int f = r.getScaleFactor();
                int left = (r.getScaledWidth() - 195) / 2, top = (r.getScaledHeight() - 136) / 2;
                DevClient.mouse(mc, (left + 9 + 8) * f, (top + 112 + 8) * f);
            }
            return t >= 30;
        }
    }

    /** Batch 2 (MV): the Starforge fed by an Ember Prism, a Socketing Table, a Rune Scribe, a Copper Cell. */
    static final class MvScene implements DevClient.Shot {

        @Override
        public String file() {
            return "embers-13-mv.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(6000);
            for (int dx = -4; dx <= 4; dx++) for (int dz = -2; dz <= 3; dz++)
                set(w, x + dx, y - 1, z + dz, (dx + dz & 1) == 0 ? Content.archaicBricks : Content.caminiteBricks, 0);
            set(w, x, y, z, Content.starforge, 0);
            set(w, x + 1, y, z, Content.emberPrism, 0);
            set(w, x + 1, y + 1, z, Content.receiver, 1);
            set(w, x - 2, y, z, Content.socketingTable, 0);
            set(w, x + 3, y, z + 2, Content.runeScribe, 0);
            set(w, x - 3, y, z + 2, Content.copperCell, 0);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 2.2, z - 3.5, 0F, 30F);
            return t >= 120 && mc.theWorld.getBlock(x, y, z) == Content.starforge;
        }
    }

    /** A level-3 diamond sword with MV sockets: Caster Orb (MV), Rune of Sundering (MV), a tuned Kindled Crystal. */
    static final class MvTooltip implements DevClient.Shot {

        @Override
        public String file() {
            return "embers-14-mv-tooltip.png";
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            ItemStack sword = new ItemStack(Items.diamond_sword);
            SocketHosts.enableHeat(sword);
            for (int lv = 0; lv < 2; lv++) {
                SocketHosts.addHeat(sword, SocketHosts.heatToTemper(lv));
                SocketHosts.temper(sword);
            }
            SocketHosts.raiseSocket(sword, 2);
            SocketHosts.raiseSocket(sword, 2);
            SocketHosts.addHeat(sword, SocketHosts.heatToTemper(2));
            SocketHosts.temper(sword);
            SocketHosts.raiseSocket(sword, 2);
            ItemStack k = com.valier.magic.sorcery.item.ItemRockCrystal.withProps(
                new ItemStack(Content.kindledCrystal),
                new com.valier.magic.sorcery.item.ItemRockCrystal.Props(360, 90, 70));
            k = SocketHosts.withTier(k, 2);
            SocketHosts.insert(sword, new ItemStack(Content.casterOrb, 1, 2));
            SocketHosts.insert(sword, new ItemStack(Content.runeSundering, 1, 2));
            SocketHosts.insert(sword, k);
            SocketHosts.addHeat(sword, 600);
            p.inventory.setInventorySlotContents(0, sword);
            ItemStack jar = new ItemStack(Content.emberJar);
            ((com.valier.magic.embers.item.ItemEmberJar) Content.emberJar).addEmber(jar, 1400, false);
            p.inventory.setInventorySlotContents(1, jar);
            p.inventory.setInventorySlotContents(2, new ItemStack(Content.socketFrame, 1, 2));
            p.inventoryContainer.detectAndSendChanges();
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            if (t == 2) DevClient.creativeTab(mc, Content.TAB);
            if (t >= 4) {
                ScaledResolution r = new ScaledResolution(mc, mc.displayWidth, mc.displayHeight);
                int f = r.getScaleFactor();
                int left = (r.getScaledWidth() - 195) / 2, top = (r.getScaledHeight() - 136) / 2;
                DevClient.mouse(mc, (left + 9 + 8) * f, (top + 112 + 8) * f);
            }
            return t >= 30;
        }
    }

    /** NEI's recipe screen on one of the Embers pages. */
    static DevClient.Shot nei(String file, String handlerId) {
        return new DevClient.Shot() {

            @Override
            public String file() {
                return file;
            }

            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                // NEI opens its recipe screen over a container screen
                if (t == 2) DevClient.creativeTab(mc, Content.TAB);
                if (t == 8) DevClient.log(
                    "NEI " + handlerId
                        + " opened: "
                        + codechicken.nei.recipe.GuiCraftingRecipe.openRecipeGui(handlerId)
                        + " ("
                        + mc.currentScreen
                        + ")");
                if (t == 10) DevClient.mouse(mc, mc.displayWidth - 4, 4);
                return t >= 30;
            }
        };
    }

    interface ScreenFactory {

        net.minecraft.client.gui.GuiScreen make();
    }

    /** A screen opened over the world, the mouse out of the way. */
    static DevClient.Shot screen(String file, ScreenFactory f) {
        return new DevClient.Shot() {

            @Override
            public String file() {
                return file;
            }

            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                if (t == 2) mc.displayGuiScreen(f.make());
                if (t == 4) DevClient.mouse(mc, mc.displayWidth - 4, 4);
                DevClient.camera(mc, x + 0.5, y + 1.6, z - 3, 0F, 10F);
                return t >= 20;
            }
        };
    }
}
