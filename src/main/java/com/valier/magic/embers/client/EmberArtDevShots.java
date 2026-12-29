package com.valier.magic.embers.client;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.magic.embers.tile.TileBin;
import com.valier.magic.embers.tile.TileMelterTop;
import com.valier.magic.embers.tile.TileStampBase;

import com.valier.magic.client.dev.DevClient;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.block.BlockTwoPart;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.embers.tile.TileBore;
import com.valier.magic.embers.tile.TileStamper;

import cpw.mods.fml.common.registry.GameRegistry;

/** Dev-client pictures of every Embers machine's model: resting, at work, unformed, turned, the items. */
public final class EmberArtDevShots {

    private EmberArtDevShots() {}

    private static final String[][] SINGLES = {
        { "ember_activator", "melter", "mixer", "copper_cell", "ember_emitter", "ember_receiver", "ember_dial", "bin" },
        { "stamp_base", "stamper", "ember_dynamo", "ember_kindler", "starfire_hearth", "ember_prism",
            "socketing_table", "rune_scribe" },
        { "dawnstone_anvil", "starforge", "heat_coil", "ember_relay", "beam_splitter", "ember_siphon",
            "geo_separator", "exchange_tablet" },
        { "alchemy_pedestal", "crystal_cell", "ember_injector", "combustion_chamber", "catalytic_plug",
            "celestial_socketing_altar", "archaic_geyser", "geyser_tap" },
        { "beam_cannon", "ember_charger", "ember_charger_mk2", "lattice_node", "starforged_frame", "mech_core" } };
    private static final String[][] CORES = { { "ember_bore", "inferno_forge", "astral_forge", "ember_turbine" },
        { "dawn_reactor", "ember_infusion_matrix", "starfire_reactor", "ember_singularity" },
        { "dawn_reactor_mk2", "heart_of_the_forge", "chrono_forge", "rift_bore" },
        { "eternal_forge", "stellar_hearth" } };
    private static final String[] EDGES = { "mech_edge", "inferno_edge", "astral_edge", "turbine_edge", "dawn_edge",
        "ember_infusion_matrix_edge", "starfire_edge", "singularity_edge", "dawn_reactor_edge", "heart_edge",
        "chrono_edge", "rift_edge", "eternal_edge", "hearth_edge" };

    static Block block(String name) {
        Block b = GameRegistry.findBlock("valiermagic", name);
        if (b == null) throw new IllegalStateException("no block " + name);
        return b;
    }

    public static void add() {
        for (int i = 0; i < SINGLES.length; i++) {
            DevClient.add(new Row("art-single-" + i + "-idle.png", SINGLES[i], 2, false));
            DevClient.add(new Row("art-single-" + i + "-work.png", SINGLES[i], 2, true));
        }
        for (int i = 0; i < CORES.length; i++) {
            DevClient.add(new Row("art-core-" + i + "-idle.png", CORES[i], 4, false));
            DevClient.add(new Row("art-core-" + i + "-work.png", CORES[i], 4, true));
        }
        DevClient.add(new Row("art-edges.png", EDGES, 2, false));
        DevClient.add(new Turned());
        DevClient.add(new Stroke("art-stamper-0.png", 0));
        DevClient.add(new Stroke("art-stamper-1.png", 1));
        DevClient.add(new Stroke("art-stamper-half.png", 2));
        DevClient.add(new Bore("art-bore-a.png", -35F, 28F));
        DevClient.add(new Bore("art-bore-b.png", -90F, 8F));
        DevClient.add(new Bore("art-bore-c.png", 0F, -12F));
        DevClient.add(new Bore("art-bore-d.png", -50F, -18F));
        DevClient.add(new Real());
        DevClient.add(new Filled());
        DevClient.add(new Bowers("art-bowers-idle.png", false));
        DevClient.add(new Bowers("art-bowers-work.png", true));
        DevClient.add(new Hotbar("art-items-0.png", 0));
        DevClient.add(new Hotbar("art-items-1.png", 9));
    }

    static void floor(WorldServer w, int x, int y, int z, int x0, int x1, int z0, int z1) {
        w.setWorldTime(6000);
        for (int dx = x0; dx <= x1; dx++) for (int dz = z0; dz <= z1; dz++)
            w.setBlock(x + dx, y - 1, z + dz, (dx + dz & 1) == 0 ? Blocks.stone : Blocks.planks, 0, 3);
    }

    /** As a player places it: two-block machines both blocks, 3x3 machines their edges. */
    static void place(WorldServer w, EntityPlayerMP p, int x, int y, int z, Block b, int meta) {
        w.setBlock(x, y, z, b, meta, 3);
        if (b instanceof BlockTwoPart) w.setBlock(x, y + 1, z, b, 1, 3);
        else if (!b.getUnlocalizedName()
            .endsWith("edge") && b != Content.stampBase && b != Content.stamper)
            b.onBlockPlacedBy(w, x, y, z, p, new ItemStack(b));
    }

    /** What a working machine looks like to this client. */
    static void work(Minecraft mc, int x, int y, int z) {
        TileEntity te = mc.theWorld.getTileEntity(x, y, z);
        if (te instanceof TileBore b) b.running = true;
        if (te instanceof TileBase t) {
            t.art = 2;
            if (t instanceof com.valier.magic.embers.tile.TileCopperCell c && c.getEmber() <= 0) c.addEmber(100, false);
            if (t instanceof com.valier.magic.embers.ev.TileCrystalCell c && c.getEmber() <= 0) c.addEmber(100, false);
        }
    }

    abstract static class Scene implements DevClient.Shot {

        final String file;

        Scene(String file) {
            this.file = file;
        }

        @Override
        public String file() {
            return file;
        }

        boolean ready(Minecraft mc, int t, int x, int y, int z) {
            if (t == 60) mc.renderGlobal.loadRenderers();
            return t >= 120;
        }
    }

    static final class Row extends Scene {

        final String[] names;
        final int gap;
        final boolean working;

        Row(String file, String[] names, int gap, boolean working) {
            super(file);
            this.names = names;
            this.gap = gap;
            this.working = working;
        }

        /** Two rows for eight small ones, one for the big ones. */
        int[] at(int i) {
            int per = gap == 2 && names.length > 4 ? (names.length + 1) / 2 : names.length;
            return new int[] { ((per - 1) / 2 - i % per) * gap + (per % 2 == 0 ? 1 : 0), (i / per) * 3 };
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            floor(w, x, y, z, -10, 10, -4, 8);
            for (int i = 0; i < names.length; i++) place(w, p, x + at(i)[0], y, z + at(i)[1], block(names[i]), 0);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            boolean big = gap == 4;
            DevClient.camera(mc, x + 0.5, y + (big ? 5.6 : 3.3), z - (big ? 5.4 : 2.2), 0F, big ? 34F : 40F);
            if (working) for (int i = 0; i < names.length; i++) work(mc, x + at(i)[0], y, z + at(i)[1]);
            return ready(mc, t, x, y, z);
        }
    }

    /** The blocks that turn with the side they are on: on all six sides of a pillar of its own. */
    static final class Turned extends Scene {

        private final String[] names = { "ember_emitter", "ember_receiver", "ember_dial", "catalytic_plug", "beam_cannon" };

        Turned() {
            super("art-turned.png");
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            floor(w, x, y, z, -10, 10, -4, 6);
            int[][] side = { { 0, -1, 0 }, { 0, 1, 0 }, { 0, 0, -1 }, { 0, 0, 1 }, { -1, 0, 0 }, { 1, 0, 0 } };
            for (int i = 0; i < names.length; i++) {
                Block b = block(names[i]);
                int cx = x + (2 - i) * 4, cy = y + 1;
                w.setBlock(cx, cy, z, Blocks.cobblestone, 0, 3);
                for (int s = 0; s < 6; s++) {
                    int meta = b == block("beam_cannon") ? s ^ 1 : s;
                    w.setBlock(cx + side[s][0], cy + side[s][1], z + side[s][2], b, meta, 2);
                }
            }
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 3.0, y + 5.0, z - 8.0, 15F, 24F);
            return ready(mc, t, x, y, z);
        }
    }

    static final class Stroke extends Scene {

        final int how;

        Stroke(String file, int how) {
            super(file);
            this.how = how;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            floor(w, x, y, z, -5, 5, -4, 5);
            for (int k = 0; k < 2; k++) {
                int bx = x + (k == 0 ? 1 : -1);
                w.setBlock(bx, y, z, Content.bin, 0, 3);
                w.setBlock(bx, y + 1, z, Content.stampBase, 0, 3);
                w.setBlock(bx, y + 3, z, Content.stamper, 0, 3);
                TileEntity te = w.getTileEntity(bx, y + 1, z);
                if (te instanceof com.valier.magic.embers.tile.TileStampBase b)
                    b.setInventorySlotContents(0, new ItemStack(Items.iron_ingot));
                if (w.getTileEntity(bx, y, z) instanceof com.valier.magic.embers.tile.TileBin b)
                    b.setInventorySlotContents(0, new ItemStack(Items.gold_ingot));
            }
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 2.9, z - 3.6, 0F, 14F);
            if (mc.theWorld.getTileEntity(x + 1, y + 3, z) instanceof TileStamper s) {
                s.powered = how != 0;
                s.prevPowered = how == 1;
                // half way: powered with no last tick, so the stroke is at this frame's part of a tick
            }
            return ready(mc, t, x, y, z);
        }
    }

    /** The Ember Bore over a pit, so its digging blades under the floor show. */
    static final class Bore extends Scene {

        final float yaw, pitch;

        Bore(String file, float yaw, float pitch) {
            super(file);
            this.yaw = yaw;
            this.pitch = pitch;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            floor(w, x, y, z, -6, 6, -6, 6);
            int up = y + 3;
            place(w, p, x, up, z, Content.emberBore, 0);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            double d = 3.6, ry = Math.toRadians(yaw), rp = Math.toRadians(pitch);
            double cy = y + (pitch < 0 ? 2.3 : 3.3);
            DevClient.camera(
                mc,
                x + 0.5 + Math.sin(ry) * Math.cos(rp) * d,
                cy + Math.sin(rp) * d,
                z + 0.5 - Math.cos(ry) * Math.cos(rp) * d,
                yaw,
                pitch);
            work(mc, x, y + 3, z);
            return ready(mc, t, x, y, z);
        }
    }

    /** Machines really at work: what the server sends, nothing set on the client. */
    static final class Real extends Scene {

        Real() {
            super("art-real.png");
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            floor(w, x, y, z, -8, 8, -4, 6);
            // Melter with ore and ember
            place(w, p, x + 4, y, z, Content.melter, 0);
            if (w.getTileEntity(x + 4, y + 1, z) instanceof com.valier.magic.embers.tile.TileMelterTop m)
                m.setInventorySlotContents(0, new ItemStack(Blocks.iron_ore, 64));
            if (w.getTileEntity(x + 4, y, z) instanceof com.valier.magic.embers.tile.TileMelterBottom m)
                m.addEmber(m.getEmberCapacity(), false);
            // Bore with coal
            place(w, p, x, y, z + 2, Content.emberBore, 0);
            if (w.getTileEntity(x, y, z + 2) instanceof TileBore b)
                b.setInventorySlotContents(TileBore.FUEL, new ItemStack(Items.coal, 64));
            // Activator with shards
            place(w, p, x - 4, y, z, Content.activator, 0);
            if (w.getTileEntity(x - 4, y, z) instanceof com.valier.magic.embers.tile.TileActivatorBottom a)
                a.setInventorySlotContents(0, new ItemStack(Content.shardEmber, 64));
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 4.6, z - 4.6, 0F, 34F);
            if (t % 40 == 0) {
                TileEntity m = mc.theWorld.getTileEntity(x + 4, y, z), a = mc.theWorld.getTileEntity(x - 4, y, z),
                    b = mc.theWorld.getTileEntity(x, y, z + 2);
                DevClient.log(
                    "art-real t=" + t
                        + ": melter art "
                        + (m instanceof TileBase u ? u.art : -1)
                        + ", activator art "
                        + (a instanceof TileBase v ? v.art : -1)
                        + ", bore running "
                        + (b instanceof TileBore bore && bore.running));
            }
            return ready(mc, t, x, y, z);
        }
    }

    static final class Bowers extends Scene {

        private static final String[] KINDS = { "fairy_bower", "fairy_bower_arcane", "fairy_bower_electric" };
        final boolean working;

        Bowers(String file, boolean working) {
            super(file);
            this.working = working;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            floor(w, x, y, z, -7, 7, -4, 7);
            for (int i = 0; i < 3; i++) {
                Block b = GameRegistry.findBlock("valiermagic", KINDS[i]);
                if (b == null) continue; // the arcane one needs Thaumcraft
                w.setBlock(x + (1 - i) * 3, y, z, b, 2, 3);
                w.setBlock(x + (1 - i) * 3, y, z + 3, b, 3 + i, 3);
            }
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 3.2, z - 3.6, 0F, 30F);
            if (working) for (int i = 0; i < 3; i++) for (int k = 0; k < 2; k++) if (mc.theWorld.getTileEntity(
                x + (1 - i) * 3,
                y,
                z + k * 3) instanceof com.valier.magic.fae.bower.TileFaeBower b) b.clientSpecies = 0;
            return ready(mc, t, x, y, z);
        }
    }

    /** The live contents in the new models: metal and items in the Melter, Stamp Base and Bin. */
    static final class Filled extends Scene {

        Filled() {
            super("art-filled.png");
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            floor(w, x, y, z, -6, 6, -4, 6);
            place(w, p, x + 2, y, z, block("melter"), 0);
            w.setBlock(x, y, z, Content.stampBase, 0, 3);
            w.setBlock(x - 2, y, z, block("bin"), 0, 3);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 3.6, z - 1.2, 0F, 60F);
            ItemStack item = new ItemStack(net.minecraft.init.Items.iron_ingot);
            FluidStack metal = new FluidStack(FluidRegistry.LAVA, 1200);
            if (mc.theWorld.getTileEntity(x + 2, y + 1, z) instanceof TileMelterTop m) {
                m.setInventorySlotContents(0, item);
                m.tank.setFluid(new FluidStack(FluidRegistry.LAVA, 4000));
            }
            if (mc.theWorld.getTileEntity(x, y, z) instanceof TileStampBase b) {
                b.setInventorySlotContents(0, item);
                b.tank.setFluid(metal.copy());
            }
            if (mc.theWorld.getTileEntity(x - 2, y, z) instanceof TileBin b) b.setInventorySlotContents(0, item);
            return ready(mc, t, x, y, z);
        }
    }

    /** Items in the hotbar. */
    static final class Hotbar extends Scene {

        private static final String[] NAMES = { "ember_activator", "melter", "ember_bore", "stamper", "ember_emitter",
            "copper_cell", "inferno_forge", "starforged_frame", "fairy_bower", "heart_of_the_forge", "stamp_base",
            "ember_dial", "mixer", "bin", "rift_bore", "crystal_cell", "fairy_bower_electric", "mech_core" };
        final int from;

        Hotbar(String file, int from) {
            super(file);
            this.from = from;
        }

        @Override
        public boolean hideGui() {
            return false;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            floor(w, x, y, z, -4, 4, -4, 4);
            for (int i = 0; i < 9; i++)
                p.inventory.mainInventory[i] = new ItemStack(block(NAMES[from + i]));
            p.inventoryContainer.detectAndSendChanges();
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 2.0, z - 3.0, 0F, 20F);
            mc.thePlayer.inventory.currentItem = 0;
            return ready(mc, t, x, y, z);
        }

        @Override
        public void after(Minecraft mc) {
            for (int i = 0; i < 9; i++) mc.thePlayer.inventory.mainInventory[i] = null;
            super.after(mc);
        }
    }
}
