package com.valier.magic.confluence.test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;

import com.mojang.authlib.GameProfile;
import com.valier.magic.codex.Codex;
import com.valier.magic.confluence.delving.DelvingActions;
import com.valier.magic.confluence.delving.DelvingConfig;
import com.valier.magic.confluence.delving.DelvingContent;
import com.valier.magic.confluence.delving.DelvingJobs;
import com.valier.magic.confluence.delving.DelvingShape;
import com.valier.magic.confluence.delving.ItemDelvingWand;
import com.valier.magic.confluence.delving.ShapeSearch;
import com.valier.magic.confluence.gear.ConfluenceGear;
import com.valier.magic.confluence.gear.GearMining;
import com.valier.magic.embers.Content;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;
import com.valier.magic.worldgen.OreHelper;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import gregtech.api.enums.Materials;

/**
 * Self-tests for the Delving Wand (1.6), chunk 1820, 1340:
 * <ul>
 * <li>{@code delving.shapes}: every shape's blocks, found as the outline finds them (line, both tunnels and where
 * their second row goes, the mining tunnel's ores, both stairs, the flat layer, veins of a GT ore by metal and of
 * logs by wood); what is never taken (bedrock, a chest, water, obsidian below the tier); the caps and tool numbers of
 * every tier; and how long a 256-block search takes.</li>
 * <li>{@code delving.break}: uses by a player: the shape broken over ticks, at most blocksPerTick a tick, drops and XP
 * into the player's bag, 4 ember a block past the first (which is free); a claimed block kept; a chest kept; a GT
 * copper vein; the Steam cap; an
 * empty wand digs one block; the charge tops up from a shard and a Mantle Jar, fills at a Copper Cell; creative pays
 * nothing; one job at a time, and putting the wand away ends it; the tier-up keeps shape and charge; recipes and
 * codex entry; no sockets, so neither Starbore nor area mining can stack with it.</li>
 * <li>{@code delving.actions}: right-click: tilling a field (Single shape: one block), harvest and replant wheat,
 * stripping a trunk and making a path (Et Futurum), a claimed block kept.</li>
 * <li>{@code delving.perf}: a UXV wand's 256-block tunnel: the slowest tick, spread over ticks.</li>
 * </ul>
 */
public final class DelvingTests {

    private DelvingTests() {}

    public static void register() {
        SelfTests.register("delving.shapes", Shapes::new);
        SelfTests.register("delving.break", Break::new);
        SelfTests.register("delving.actions", Actions::new);
        SelfTests.register("delving.perf", Perf::new);
    }

    static final int CX = 1820, CZ = 1340;
    static final UUID ME = UUID.fromString("00000000-0000-4000-8000-00000000de16");

    /** A claim stand-in: cancels breaking any of the listed blocks, as ServerUtilities does in claimed land. */
    public static final class Protect {

        final Set<Long> blocks = new HashSet<>();
        int cancelled;

        void add(int x, int y, int z) {
            blocks.add(key(x, y, z));
        }

        @SubscribeEvent
        public void onBreak(BlockEvent.BreakEvent e) {
            if (blocks.contains(key(e.x, e.y, e.z))) {
                e.setCanceled(true);
                cancelled++;
            }
        }
    }

    static long key(int x, int y, int z) {
        return ((long) x & 0x3FFFFFF) << 38 | ((long) y & 0xFFF) << 26 | ((long) z & 0x3FFFFFF);
    }

    /** A test area, a player with a wand and a list of cases run one after another. */
    abstract static class Base extends SelfTestStep {

        WorldServer w;
        int x0, z0, y = 8;
        FakePlayer p;
        Protect protect;

        interface Case {

            void start() throws Exception;

            default void finish() throws Exception {}
        }

        final List<Case> cases = new ArrayList<>();
        int at = -1, waitUntil;

        @Override
        public int timeoutTicks() {
            return 2400;
        }

        @Override
        public void begin() throws Exception {
            w = TestArea.overworld();
            TestArea.keepLoaded(w, CX - 3, CZ - 3, CX + 3, CZ + 3);
            x0 = (CX << 4) + 8;
            z0 = (CZ << 4) + 8;
            clearAll();
            p = FakePlayerFactory.get(w, new GameProfile(ME, "[DelvingTest]"));
            if (p.playerNetServerHandler == null) new net.minecraft.network.NetHandlerPlayServer(
                net.minecraft.server.MinecraftServer.getServer(),
                new net.minecraft.network.NetworkManager(false),
                p);
            p.theItemInWorldManager.setGameType(WorldSettings.GameType.SURVIVAL);
            p.capabilities.isCreativeMode = false;
            p.inventory.clearInventory(null, -1);
            p.setSneaking(false);
            DelvingJobs.reset();
            protect = new Protect();
            MinecraftForge.EVENT_BUS.register(protect);
            cases();
        }

        abstract void cases() throws Exception;

        @Override
        public void tick(int t) throws Exception {
            TestArea.keepLoaded(w, CX - 3, CZ - 3, CX + 3, CZ + 3);
            if (at >= 0 && (DelvingJobs.running(p) || t < waitUntil)) return;
            if (at >= 0) cases.get(at)
                .finish();
            at++;
            if (at >= cases.size()) {
                done();
                return;
            }
            cases.get(at)
                .start();
            waitUntil = t + 2;
        }

        @Override
        public void cleanup() {
            if (protect != null) MinecraftForge.EVENT_BUS.unregister(protect);
            DelvingJobs.reset();
            if (p != null) {
                p.inventory.clearInventory(null, -1);
                p.capabilities.isCreativeMode = false;
                p.setSneaking(false);
            }
            if (w != null) clearAll();
        }

        void clearAll() {
            TestArea.killEntities(w, x0 - 40, 2, z0 - 40, x0 + 40, 80, z0 + 40);
            TestArea.clear(w, x0 - 40, 4, z0 - 40, x0 + 40, 80, z0 + 40);
            TestArea.fill(w, x0 - 40, 3, z0 - 40, x0 + 40, 3, z0 + 40, Blocks.stone, 0);
        }

        /** Clears the area above the floor, items and orbs too, and the claim stand-in. */
        void reset() {
            TestArea.killEntities(w, x0 - 40, 2, z0 - 40, x0 + 40, 80, z0 + 40);
            TestArea.clear(w, x0 - 40, 4, z0 - 40, x0 + 40, 80, z0 + 40);
            protect.blocks.clear();
            p.inventory.clearInventory(null, -1);
            p.setSneaking(false);
        }

        void cube(int xa, int ya, int za, int xb, int yb, int zb, Block b, int meta) {
            TestArea.fill(w, xa, ya, za, xb, yb, zb, b, meta);
        }

        /** The player holds this wand, standing at (x, y, z) facing east (looking at the block 2 east, eye level). */
        ItemStack hold(int age, DelvingShape shape, double charge) {
            ItemStack wand = ItemDelvingWand.of(age);
            ItemDelvingWand.setShape(wand, shape);
            ItemDelvingWand.setCharge(wand, charge);
            p.inventory.mainInventory[0] = wand;
            p.inventory.currentItem = 0;
            return wand;
        }

        void stand(double x, double yy, double z, float yaw, float pitch) {
            p.setPositionAndRotation(x, yy, z, yaw, pitch);
            p.prevRotationYaw = p.rotationYaw = yaw;
            p.prevRotationPitch = p.rotationPitch = pitch;
            p.rotationYawHead = yaw;
        }

        int count(Item item) {
            int n = 0;
            for (ItemStack s : p.inventory.mainInventory) if (s != null && s.getItem() == item) n += s.stackSize;
            return n;
        }

        int countAll() {
            int n = 0;
            for (int i = 1; i < p.inventory.mainInventory.length; i++) {
                ItemStack s = p.inventory.mainInventory[i];
                if (s != null) n += s.stackSize;
            }
            return n;
        }

        int loose() {
            return w
                .getEntitiesWithinAABB(
                    EntityItem.class,
                    AxisAlignedBB.getBoundingBox(x0 - 40, 2, z0 - 40, x0 + 40, 80, z0 + 40))
                .size();
        }

        int orbs() {
            return w
                .getEntitiesWithinAABB(
                    EntityXPOrb.class,
                    AxisAlignedBB.getBoundingBox(x0 - 40, 2, z0 - 40, x0 + 40, 80, z0 + 40))
                .size();
        }

        int blocks(int xa, int ya, int za, int xb, int yb, int zb, Block b) {
            int n = 0;
            for (int x = xa; x <= xb; x++)
                for (int yy = ya; yy <= yb; yy++) for (int z = za; z <= zb; z++) if (w.getBlock(x, yy, z) == b) n++;
            return n;
        }

        /** Breaks (x, y, z) as the player would (the start of a use). */
        boolean breakAt(int x, int yy, int z) {
            return p.theItemInWorldManager.tryHarvestBlock(x, yy, z);
        }
    }

    // ------------------------------------------------------------------------------------------------ shapes

    static final class Shapes extends Base {

        @Override
        void cases() {
            cases.add(this::all);
        }

        static boolean has(List<int[]> l, int x, int y, int z) {
            for (int[] c : l) if (c[0] == x && c[1] == y && c[2] == z) return true;
            return false;
        }

        void all() {
            reset();
            int ox = x0, oy = y + 10, oz = z0;
            // solid stone, 41 x 31 x 41 round the origin
            cube(ox - 20, oy - 10, oz - 20, ox + 20, oy + 20, oz + 20, Blocks.stone, 0);
            int lvl = ItemDelvingWand.harvestLevel(0);

            List<int[]> l = ShapeSearch.find(w, ox, oy, oz, 4, 3, oy, DelvingShape.SINGLE, 16, lvl);
            check(l.size() == 1 && has(l, ox, oy, oz), "Single: the clicked block only");

            l = ShapeSearch.find(w, ox, oy, oz, 4, 3, oy, DelvingShape.LINE, 16, lvl);
            boolean line = l.size() == 16;
            for (int k = 0; k < 16; k++) line &= has(l, ox + k, oy, oz);
            check(line, "Line: 16 blocks straight into the west face (east), the clicked block first");
            l = ShapeSearch.find(w, ox, oy, oz, 1, 3, oy, DelvingShape.LINE, 8, lvl);
            line = l.size() == 8;
            for (int k = 0; k < 8; k++) line &= has(l, ox, oy - k, oz);
            check(line, "Line from the top face runs straight down");

            l = ShapeSearch.find(w, ox, oy, oz, 4, 3, oy, DelvingShape.SMALL_TUNNEL, 16, lvl);
            boolean tun = l.size() == 16;
            for (int k = 0; k < 8; k++) tun &= has(l, ox + k, oy, oz) && has(l, ox + k, oy + 1, oz);
            check(tun, "Small Tunnel at the feet: 1 wide, 2 high (the block and the one above), 8 deep");
            l = ShapeSearch.find(w, ox, oy, oz, 4, 3, oy - 1, DelvingShape.SMALL_TUNNEL, 16, lvl);
            tun = l.size() == 16;
            for (int k = 0; k < 8; k++) tun &= has(l, ox + k, oy, oz) && has(l, ox + k, oy - 1, oz);
            check(tun, "Small Tunnel at head height: the block and the one below it");

            l = ShapeSearch.find(w, ox, oy, oz, 4, 3, oy, DelvingShape.LARGE_TUNNEL, 64, lvl);
            boolean big = l.size() == 64;
            for (int[] c : l)
                big &= c[0] >= ox && c[0] <= ox + 7 && Math.abs(c[1] - oy) <= 1 && Math.abs(c[2] - oz) <= 1;
            for (int k = 0; k < 7; k++)
                for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) big &= has(l, ox + k, oy + a, oz + b);
            check(big, "Large Tunnel: 3x3 round the block, 7 full slices deep and the 8th begun (64 blocks)");

            l = ShapeSearch.find(w, ox, oy, oz, 4, 3, oy, DelvingShape.STAIRS_UP, 18, lvl);
            boolean up = l.size() == 18;
            for (int k = 0; k < 6; k++) for (int h = 0; h < 3; h++) up &= has(l, ox + k, oy + k + h, oz);
            check(up, "Stairs Up: 3 high, a block up each step east");
            l = ShapeSearch.find(w, ox, oy, oz, 4, 3, oy, DelvingShape.STAIRS_DOWN, 18, lvl);
            boolean down = l.size() == 18;
            for (int k = 0; k < 6; k++) for (int h = 0; h < 3; h++) down &= has(l, ox + k, oy - k + h, oz);
            check(down, "Stairs Down: 3 high, a block down each step east");
            l = ShapeSearch.find(w, ox, oy, oz, 4, 0, oy, DelvingShape.STAIRS_UP, 9, lvl);
            check(
                l.size() == 9 && has(l, ox, oy + 1, oz + 1) && has(l, ox, oy + 4, oz + 2),
                "stairs follow the way the player faces (south), not the face hit");

            l = ShapeSearch.find(w, ox, oy, oz, 1, 3, oy, DelvingShape.FLAT_LAYER, 64, lvl);
            boolean flat = l.size() == 49;
            for (int[] c : l) flat &= c[1] == oy && Math.abs(c[0] - ox) <= 3 && Math.abs(c[2] - oz) <= 3;
            check(flat, "Flat Layer: a 7x7 square of the clicked layer at a cap of 64");
            check(
                ShapeSearch.layerSide(16) == 3 && ShapeSearch.layerSide(256) == 15 && ShapeSearch.layerSide(40) == 5,
                "the layer's side: 3 at Steam (16), 5 at MV (40), 15 at UXV (256)");

            l = ShapeSearch.find(w, ox, oy, oz, 4, 3, oy, DelvingShape.VEIN, 16, lvl);
            check(l.size() == 16, "Vein in solid stone stops at the cap (16)");

            // what is never taken, in one line east of a fresh origin
            int lx = ox - 15, ly = oy + 15, lz = oz - 15;
            w.setBlock(lx + 2, ly, lz, Blocks.bedrock, 0, 3);
            w.setBlock(lx + 3, ly, lz, Blocks.chest, 0, 3);
            w.setBlock(lx + 4, ly, lz, Blocks.water, 0, 3);
            w.setBlock(lx + 5, ly, lz, Blocks.obsidian, 0, 3);
            w.setBlock(lx + 6, ly, lz, Blocks.air, 0, 3);
            l = ShapeSearch.find(w, lx, ly, lz, 4, 3, ly, DelvingShape.LINE, 10, 2);
            check(
                l.size() == 5 && has(l, lx + 1, ly, lz)
                    && has(l, lx + 7, ly, lz)
                    && !has(l, lx + 2, ly, lz)
                    && !has(l, lx + 3, ly, lz)
                    && !has(l, lx + 4, ly, lz)
                    && !has(l, lx + 5, ly, lz),
                "a line passes over bedrock, a chest, water, air and obsidian below its harvest level (5 of 10 taken)");
            int need = Blocks.obsidian.getHarvestLevel(0);
            l = ShapeSearch.find(w, lx, ly, lz, 4, 3, ly, DelvingShape.LINE, 10, need);
            List<int[]> l3 = ShapeSearch.find(w, lx, ly, lz, 4, 3, ly, DelvingShape.LINE, 10, need - 1);
            check(
                has(l, lx + 5, ly, lz) && !has(l3, lx + 5, ly, lz),
                "obsidian is taken at its harvest level (" + need + ") and not below it");

            // a GT copper vein of 10, diagonals included; a tin ore touching it and a copper ore apart are left
            int vx = ox + 5, vy = oy - 5, vz = oz + 8;
            cube(vx - 4, vy - 4, vz - 4, vx + 6, vy + 4, vz + 4, Blocks.stone, 0);
            int[][] vein = { { 0, 0, 0 }, { 1, 0, 0 }, { 2, 1, 0 }, { 3, 1, 1 }, { 3, 2, 1 }, { 4, 2, 2 },
                { 1, -1, -1 }, { 0, -1, -2 }, { -1, -2, -2 }, { 2, 0, 1 } };
            boolean placed = true;
            for (int[] v : vein)
                placed &= OreHelper.placeOre(w, vx + v[0], vy + v[1], vz + v[2], Materials.Copper, false, false);
            placed &= OreHelper.placeOre(w, vx - 1, vy, vz, Materials.Tin, false, false);
            placed &= OreHelper.placeOre(w, vx + 6, vy + 3, vz + 3, Materials.Copper, false, false);
            check(placed, "a GT copper vein of 10 with a tin ore beside it and a copper ore apart (test setup)");
            l = ShapeSearch.find(w, vx, vy, vz, 4, 3, vy, DelvingShape.VEIN, 64, 3);
            boolean veinOk = l.size() == 10;
            for (int[] v : vein) veinOk &= has(l, vx + v[0], vy + v[1], vz + v[2]);
            check(
                veinOk && !has(l, vx - 1, vy, vz) && !has(l, vx + 6, vy + 3, vz + 3),
                "Vein takes the 10 copper ores, diagonals too, and not the tin or the copper apart (found " + l.size()
                    + ")");
            check(
                w.getTileEntity(vx, vy, vz) == null
                    || ShapeSearch.isAnyOre(w.getBlock(vx, vy, vz), w.getBlockMetadata(vx, vy, vz)),
                "a GT ore counts as an ore whether or not it has a tile entity");

            // logs: an oak trunk (one of them lying east-west), a spruce log beside it
            int tx = ox - 12, ty = oy + 5, tz = oz + 12;
            TestArea.clear(w, tx - 3, ty - 1, tz - 3, tx + 3, ty + 8, tz + 3);
            for (int i = 0; i < 6; i++) w.setBlock(tx, ty + i, tz, Blocks.log, i == 3 ? 4 : 0, 3);
            w.setBlock(tx + 1, ty + 2, tz, Blocks.log, 1, 3);
            l = ShapeSearch.find(w, tx, ty, tz, 4, 3, ty, DelvingShape.VEIN, 64, 3);
            check(
                l.size() == 6 && !has(l, tx + 1, ty + 2, tz),
                "Vein on a log takes the oak trunk (a sideways oak log too), not the spruce log");

            // mining tunnel: a three-ore iron vein touches the tunnel's wall 3 blocks in
            int mx = ox - 15, my = oy - 8, mz = oz - 5;
            cube(mx - 2, my - 3, mz - 3, mx + 20, my + 4, mz + 3, Blocks.stone, 0);
            OreHelper.placeOre(w, mx + 3, my, mz + 1, Materials.Iron, false, false);
            OreHelper.placeOre(w, mx + 3, my, mz + 2, Materials.Iron, false, false);
            OreHelper.placeOre(w, mx + 4, my + 1, mz + 2, Materials.Iron, false, false);
            l = ShapeSearch.find(w, mx, my, mz, 4, 3, my, DelvingShape.MINING_TUNNEL, 24, 3);
            boolean mine = has(l, mx + 3, my, mz + 1) && has(l, mx + 3, my, mz + 2) && has(l, mx + 4, my + 1, mz + 2);
            int tunnelCells = 0;
            for (int[] c : l) if (c[2] == mz && (c[1] == my || c[1] == my + 1)) tunnelCells++;
            check(
                mine && l.size() == 24 && tunnelCells == 21,
                "Mining Tunnel: the 1x2 tunnel and the iron vein touching its wall (" + l.size()
                    + " blocks, "
                    + tunnelCells
                    + " of them tunnel)");
            l = ShapeSearch.find(w, mx, my, mz, 4, 3, my, DelvingShape.SMALL_TUNNEL, 24, 3);
            check(!has(l, mx + 3, my, mz + 1), "the plain Small Tunnel leaves the vein in the wall");

            // tiers
            StringBuilder tiers = new StringBuilder();
            boolean rising = true;
            for (int t = 0; t < ItemDelvingWand.AGES; t++) {
                tiers.append(ItemDelvingWand.ageName(t))
                    .append(' ')
                    .append(DelvingConfig.cap(t))
                    .append(" blocks, level ")
                    .append(ItemDelvingWand.harvestLevel(t))
                    .append(", speed ")
                    .append(ItemDelvingWand.speed(t))
                    .append(", ")
                    .append(Math.round(DelvingConfig.capacity(t)))
                    .append(" ember; ");
                if (t > 0) rising &= DelvingConfig.cap(t) > DelvingConfig.cap(t - 1)
                    && ItemDelvingWand.harvestLevel(t) >= ItemDelvingWand.harvestLevel(t - 1)
                    && ItemDelvingWand.speed(t) >= ItemDelvingWand.speed(t - 1);
            }
            log("tiers: " + tiers);
            check(
                DelvingConfig.cap(0) == 16 && DelvingConfig.cap(3) == 64 && DelvingConfig.cap(13) == 256,
                "caps: 16 at Steam, 64 at HV, 256 at UXV");
            check(rising, "every tier takes more blocks and digs no worse than the one before");
            check(
                ItemDelvingWand.harvestLevel(0) >= 2 && ItemDelvingWand.harvestLevel(1) >= 3
                    && ItemDelvingWand.harvestLevel(3) <= 4,
                "a Steam wand harvests as iron (bronze), LV at least as steel, HV no more than a GT tool of HV");

            // how long a full search takes (a UXV vein of 256 in stone; a 256-block large tunnel)
            long t0 = System.nanoTime();
            l = ShapeSearch.find(w, ox, oy, oz, 4, 3, oy, DelvingShape.VEIN, 256, 13);
            double veinMs = (System.nanoTime() - t0) / 1e6;
            t0 = System.nanoTime();
            List<int[]> l2 = ShapeSearch.find(w, ox - 18, oy, oz, 4, 3, oy, DelvingShape.LARGE_TUNNEL, 256, 13);
            double tunMs = (System.nanoTime() - t0) / 1e6;
            log(
                String.format(
                    "search: 256-block vein %.2f ms (%d), 256-block large tunnel %.2f ms (%d)",
                    veinMs,
                    l.size(),
                    tunMs,
                    l2.size()));
            check(
                l.size() == 256 && veinMs < 15,
                String.format("a 256-block vein search takes %.2f ms (under 15)", veinMs));
            check(
                l2.size() > 200 && tunMs < 10,
                String.format("a 256-block tunnel search takes %.2f ms (under 10)", tunMs));
        }
    }

    // ------------------------------------------------------------------------------------------------ break

    static final class Break extends Base {

        int bx, by, bz;
        ItemStack wand;
        long startedBefore;

        /** A stone wall east of the player, 40 long, 5 high, 5 wide; the player 2 west of (bx, by, bz). */
        void wall() {
            reset();
            bx = x0 - 20;
            by = y + 1;
            bz = z0;
            cube(bx, y, bz - 2, bx + 39, y + 4, bz + 2, Blocks.stone, 0);
            stand(bx - 1.5, by, bz + 0.5, 270F, 0F); // feet level with the first block
        }

        @Override
        void cases() {
            // the line, broken over ticks
            cases.add(new Case() {

                @Override
                public void start() {
                    wall();
                    wand = hold(0, DelvingShape.LINE, 1000);
                    startedBefore = DelvingJobs.started;
                    check(breakAt(bx, by, bz), "the player breaks the first stone with a Steam wand (Line)");
                    check(DelvingJobs.running(p), "a job starts for the rest of the line");
                }

                @Override
                public void finish() {
                    int gone = 0;
                    for (int k = 0; k < 16; k++) if (w.isAirBlock(bx + k, by, bz)) gone++;
                    check(
                        gone == 16 && !w.isAirBlock(bx + 16, by, bz),
                        "the line took 16 blocks (the Steam cap) and stopped");
                    check(
                        count(Item.getItemFromBlock(Blocks.cobblestone)) == 16 && loose() == 0,
                        "16 cobblestone went into the bag, none on the ground (bag " + count(
                            Item.getItemFromBlock(Blocks.cobblestone)) + ", loose " + loose() + ")");
                    check(
                        Math.abs(ItemDelvingWand.charge(wand) - (1000 - 15 * DelvingConfig.emberPerBlock)) < 1e-6,
                        "the block broken is free and the other 15 cost 60 ember (" + ItemDelvingWand.charge(wand)
                            + " left of 1000)");
                    check(
                        DelvingJobs.mostInATick <= DelvingConfig.blocksPerTick && DelvingJobs.mostInATick > 0,
                        "no more than " + DelvingConfig.blocksPerTick
                            + " blocks a tick (most: "
                            + DelvingJobs.mostInATick
                            + ")");
                }
            });
            // a claimed block and a chest in a small tunnel
            cases.add(new Case() {

                @Override
                public void start() {
                    wall();
                    wand = hold(0, DelvingShape.SMALL_TUNNEL, 1000);
                    protect.add(bx + 2, by, bz);
                    w.setBlock(bx + 3, by + 1, bz, Blocks.chest, 0, 3);
                    breakAt(bx, by, bz);
                }

                @Override
                public void finish() {
                    check(
                        protect.cancelled > 0 && w.getBlock(bx + 2, by, bz) == Blocks.stone,
                        "a claimed block in the tunnel is left");
                    check(w.getBlock(bx + 3, by + 1, bz) == Blocks.chest, "a chest in the tunnel is left");
                    check(
                        w.isAirBlock(bx + 1, by, bz) && w.isAirBlock(bx + 1, by + 1, bz)
                            && w.isAirBlock(bx + 4, by + 1, bz),
                        "the rest of the 1x2 tunnel is dug");
                    protect.blocks.clear();
                }
            });
            // a claimed first block: no use at all
            cases.add(new Case() {

                @Override
                public void start() {
                    wall();
                    wand = hold(0, DelvingShape.LINE, 1000);
                    protect.add(bx, by, bz);
                    startedBefore = DelvingJobs.started;
                    check(!breakAt(bx, by, bz), "a claimed first block is not broken");
                }

                @Override
                public void finish() {
                    check(
                        DelvingJobs.started == startedBefore && w.getBlock(bx + 1, by, bz) == Blocks.stone,
                        "and no job starts from it");
                    protect.blocks.clear();
                }
            });
            // a GT copper vein into the bag, XP from coal ore to the player
            cases.add(new Case() {

                int before;

                @Override
                public void start() {
                    wall();
                    for (int i = 0; i < 8; i++) OreHelper.placeOre(w, bx + i, by, bz, Materials.Copper, false, false);
                    wand = hold(1, DelvingShape.VEIN, 2000);
                    before = countAll();
                    breakAt(bx, by, bz);
                }

                @Override
                public void finish() {
                    int left = 0;
                    for (int i = 0; i < 8; i++) if (!w.isAirBlock(bx + i, by, bz)) left++;
                    check(left == 0, "Vein took all 8 GT copper ores (" + left + " left)");
                    check(
                        countAll() - before >= 8 && loose() == 0,
                        "their drops are in the bag (" + (countAll() - before)
                            + " items), none on the ground ("
                            + loose()
                            + ")");
                }
            });
            cases.add(new Case() {

                int xp;

                @Override
                public void start() {
                    wall();
                    for (int i = 0; i < 12; i++) w.setBlock(bx + i, by, bz, Blocks.coal_ore, 0, 3);
                    wand = hold(0, DelvingShape.VEIN, 1000);
                    p.experienceTotal = 0;
                    p.experience = 0;
                    p.experienceLevel = 0;
                    breakAt(bx, by, bz);
                }

                @Override
                public void finish() {
                    check(
                        blocks(bx, by, bz, bx + 11, by, bz, Blocks.coal_ore) == 0 && count(Items.coal) == 12,
                        "Vein took 12 coal ores, 12 coal in the bag");
                    check(
                        p.experienceTotal > 0 && orbs() == 0,
                        "their XP went to the player (" + p.experienceTotal + "), no orbs left");
                }
            });
            // the Steam cap on a vein in solid stone
            cases.add(new Case() {

                @Override
                public void start() {
                    wall();
                    wand = hold(0, DelvingShape.VEIN, 1000);
                    breakAt(bx, by, bz);
                }

                @Override
                public void finish() {
                    int gone = 0;
                    for (int x = bx; x <= bx + 39; x++) for (int yy = y; yy <= y + 4; yy++)
                        for (int z = bz - 2; z <= bz + 2; z++) if (w.isAirBlock(x, yy, z)) gone++;
                    check(gone == 16, "Vein in the stone wall took the Steam cap, 16 blocks (" + gone + ")");
                }
            });
            // an empty wand digs one block; a shard tops it up; a jar tops it up; a Copper Cell fills it
            cases.add(new Case() {

                @Override
                public void start() {
                    wall();
                    wand = hold(0, DelvingShape.LINE, 0);
                    startedBefore = DelvingJobs.started;
                    breakAt(bx, by, bz);
                }

                @Override
                public void finish() {
                    check(
                        DelvingJobs.started == startedBefore && w.isAirBlock(bx, by, bz)
                            && w.getBlock(bx + 1, by, bz) == Blocks.stone,
                        "an empty wand breaks only the block itself");
                    check(
                        count(Item.getItemFromBlock(Blocks.cobblestone)) == 1,
                        "and gets its cobblestone, as a tool of its tier");
                    check(
                        ((Item) DelvingContent.wand).getHarvestLevel(wand, "pickaxe") == ItemDelvingWand.harvestLevel(0)
                            && ItemDelvingWand.charge(wand) == 0,
                        "an empty wand still harvests at its tier's level, and the block it broke cost nothing");
                }
            });
            cases.add(new Case() {

                @Override
                public void start() {
                    wall();
                    wand = hold(0, DelvingShape.LINE, 0);
                    p.inventory.mainInventory[5] = new ItemStack(Content.shardEmber, 2);
                    breakAt(bx, by, bz);
                }

                @Override
                public void finish() {
                    double expect = 400 - 15 * DelvingConfig.emberPerBlock;
                    check(
                        count(Content.shardEmber) == 1 && Math.abs(ItemDelvingWand.charge(wand) - expect) < 1e-6
                            && w.isAirBlock(bx + 15, by, bz),
                        "an empty wand burns one Ember Shard (400) and digs its line (" + ItemDelvingWand.charge(wand)
                            + " left)");
                }
            });
            cases.add(new Case() {

                @Override
                public void start() {
                    wall();
                    wand = hold(0, DelvingShape.SINGLE, 100);
                    ItemStack jar = new ItemStack(Content.emberJar);
                    ((com.valier.magic.energy.ember.IEmberItem) Content.emberJar).addEmber(jar, 2000, false);
                    p.inventory.mainInventory[6] = jar;
                    ItemDelvingWand.refill(wand, p);
                    check(
                        Math.abs(ItemDelvingWand.charge(wand) - 1000) < 1e-6 && Math.abs(
                            ((com.valier.magic.energy.ember.IEmberItem) Content.emberJar).getEmber(jar) - 1100) < 1e-6,
                        "a Mantle Jar tops the wand up to full (1000) and keeps the rest (1100)");
                    ItemDelvingWand.setCharge(wand, 0);
                    w.setBlock(bx - 3, by, bz + 3, Content.copperCell, 0, 3);
                    com.valier.magic.energy.ember.IEmberStorage cell = (com.valier.magic.energy.ember.IEmberStorage) w
                        .getTileEntity(bx - 3, by, bz + 3);
                    cell.addEmber(5000, false);
                    double before = cell.getEmber();
                    boolean used = DelvingContent.wand
                        .onItemUseFirst(wand, p, w, bx - 3, by, bz + 3, 1, 0.5f, 1f, 0.5f);
                    check(
                        used && before >= 1000
                            && Math.abs(ItemDelvingWand.charge(wand) - 1000) < 1e-6
                            && Math.abs(cell.getEmber() - (before - 1000)) < 1e-6,
                        "right-clicking a Copper Cell fills the wand (1000), as a Mantle Jar fills");
                    // creative pays nothing
                    p.capabilities.isCreativeMode = true;
                    ItemDelvingWand.setShape(wand, DelvingShape.LINE);
                    ItemDelvingWand.setCharge(wand, 500);
                    breakAt(bx, by, bz);
                }

                @Override
                public void finish() {
                    check(
                        Math.abs(ItemDelvingWand.charge(wand) - 500) < 1e-6 && w.isAirBlock(bx + 8, by, bz),
                        "a creative player's line costs no ember");
                    p.capabilities.isCreativeMode = false;
                }
            });
            // one job at a time; putting the wand away ends it
            cases.add(new Case() {

                @Override
                public void start() {
                    wall();
                    wand = hold(13, DelvingShape.LARGE_TUNNEL, 7000);
                    breakAt(bx, by, bz);
                    long n = DelvingJobs.started;
                    breakAt(bx, by, bz + 2); // a wall block outside the 3x3
                    check(DelvingJobs.started == n, "a second break while a job runs starts no second job");
                    p.inventory.currentItem = 3; // an empty hand
                }

                @Override
                public void finish() {
                    int gone = 0;
                    for (int x = bx; x <= bx + 39; x++) for (int yy = y; yy <= y + 4; yy++)
                        for (int z = bz - 2; z <= bz + 2; z++) if (w.isAirBlock(x, yy, z)) gone++;
                    check(
                        !DelvingJobs.running(p) && gone < 200,
                        "putting the wand away ends the job (" + gone + " of 256 dug)");
                    p.inventory.currentItem = 0;
                }
            });
            // items: tier-up, recipes, codex, no sockets
            cases.add(this::items);
        }

        void items() {
            ItemStack old = ItemDelvingWand.of(2);
            ItemDelvingWand.setShape(old, DelvingShape.STAIRS_DOWN);
            ItemDelvingWand.setCharge(old, 1234);
            DelvingContent.UpgradeRecipe up = null;
            int upgrades = 0;
            boolean steam = false;
            for (Object o : CraftingManager.getInstance()
                .getRecipeList()) {
                IRecipe r = (IRecipe) o;
                if (r instanceof DelvingContent.UpgradeRecipe u) {
                    upgrades++;
                    if (u.age == 3) up = u;
                } else if (r.getRecipeOutput() != null && ItemDelvingWand.is(r.getRecipeOutput())
                    && r.getRecipeOutput()
                        .getItemDamage() == 0)
                    steam = true;
            }
            check(
                steam && upgrades == 13,
                "a Steam recipe and 13 tier-ups (LV to UXV) are registered (" + upgrades + ")");
            if (up != null) {
                InventoryCrafting grid = new InventoryCrafting(new Container() {

                    @Override
                    public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer pl) {
                        return true;
                    }
                }, 3, 3);
                grid.setInventorySlotContents(4, old);
                ItemStack out = up.getCraftingResult(grid);
                check(
                    ItemDelvingWand.age(out) == 3 && ItemDelvingWand.shape(out) == DelvingShape.STAIRS_DOWN
                        && Math.abs(ItemDelvingWand.charge(out) - 1234) < 1e-6,
                    "the HV tier-up makes an HV wand that keeps the MV wand's shape and charge");
            }
            ItemStack wandS = ItemDelvingWand.of(5);
            check(
                !SocketHosts.isHostItem(wandS) && !ConfluenceGear.isGear(wandS) && GearMining.radius(wandS) == 0,
                "the wand is no socket host and no Confluence piece: no sockets or infusions, and neither Starbore nor area mining can act through it");
            check(Codex.get("confluence.delving_wand") != null, "the codex has the Delving Wand's entry");
            check(
                ItemDelvingWand.of(0)
                    .getDisplayName()
                    .contains("Steam")
                    && ItemDelvingWand.of(13)
                        .getDisplayName()
                        .contains("UXV"),
                "names carry the tier: " + ItemDelvingWand.of(0)
                    .getDisplayName()
                    + ", "
                    + ItemDelvingWand.of(13)
                        .getDisplayName());
        }
    }

    // ------------------------------------------------------------------------------------------------ actions

    static final class Actions extends Base {

        int fx, fy, fz;
        ItemStack wand;

        boolean rightClick(int x, int yy, int z, int face) {
            PlayerInteractEvent e = ForgeEventFactory
                .onPlayerInteract(p, PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK, x, yy, z, face, w);
            return e.isCanceled();
        }

        @Override
        void cases() {
            cases.add(this::till);
            cases.add(this::harvest);
            cases.add(this::strip);
        }

        void field(Block b, int meta) {
            reset();
            fx = x0 - 10;
            fy = y;
            fz = z0 - 10;
            cube(fx - 3, fy - 1, fz - 3, fx + 7, fy - 1, fz + 7, Blocks.dirt, 0);
            cube(fx, fy, fz, fx + 4, fy, fz + 4, b, meta);
            stand(fx - 1.5, fy + 1, fz + 0.5, 270F, 40F);
        }

        void till() {
            field(Blocks.grass, 0);
            wand = hold(0, DelvingShape.VEIN, 1000);
            protect.add(fx + 1, fy, fz + 1);
            boolean took = rightClick(fx, fy, fz, 1);
            int farm = blocks(fx, fy, fz, fx + 4, fy, fz + 4, Blocks.farmland);
            check(took, "right-clicking grass with the wand is handled by the wand (no other tool handling runs)");
            check(
                !DelvingContent.wand.getToolClasses(wand)
                    .contains("shovel") && ((Item) DelvingContent.wand).getHarvestLevel(wand, "shovel") >= 0
                    && ((Item) DelvingContent.wand).getHarvestLevel(wand, "axe") >= 0,
                "it tells other mods it is a pickaxe, and still harvests as a shovel and an axe");
            check(
                farm == 15,
                "it tills the connected grass to the Steam cap: 16 asked, the claimed block left (" + farm + ")");
            check(w.getBlock(fx + 1, fy, fz + 1) == Blocks.grass, "the claimed block stays grass");
            check(
                Math.abs(ItemDelvingWand.charge(wand) - (1000 - 14 * DelvingConfig.emberPerBlock)) < 1e-6,
                "the clicked block is free; the other 14 tilled cost ember a block (" + ItemDelvingWand.charge(wand)
                    + ")");
            protect.blocks.clear();

            field(Blocks.grass, 0);
            wand = hold(0, DelvingShape.SINGLE, 1000);
            rightClick(fx, fy, fz, 1);
            check(blocks(fx, fy, fz, fx + 4, fy, fz + 4, Blocks.farmland) == 1, "in Single shape it tills one block");

            Block path = DelvingActions.path();
            field(Blocks.grass, 0);
            wand = hold(0, DelvingShape.VEIN, 1000);
            p.setSneaking(true);
            rightClick(fx, fy, fz, 1);
            p.setSneaking(false);
            if (path == null) log("no Et Futurum dirt path here: path check skipped");
            else check(
                blocks(fx, fy, fz, fx + 4, fy, fz + 4, path) == 16,
                "sneak + right-click makes Et Futurum dirt path (" + blocks(fx, fy, fz, fx + 4, fy, fz + 4, path)
                    + " of 16)");
        }

        void harvest() {
            field(Blocks.air, 0);
            cube(fx, fy - 1, fz, fx + 4, fy - 1, fz + 4, Blocks.farmland, 7);
            cube(fx, fy, fz, fx + 4, fy, fz + 4, Blocks.wheat, 7);
            w.setBlock(fx + 4, fy, fz + 4, Blocks.wheat, 3, 3);
            wand = hold(1, DelvingShape.VEIN, 2000);
            p.inventory.mainInventory[8] = new ItemStack(Items.wheat_seeds, 64); // a crop that drops no seed is
                                                                                 // replanted from here
            rightClick(fx, fy, fz, 1);
            int mature = 0, young = 0;
            for (int x = fx; x <= fx + 4; x++) for (int z = fz; z <= fz + 4; z++) {
                if (w.getBlock(x, fy, z) != Blocks.wheat) continue;
                int m = w.getBlockMetadata(x, fy, z);
                if (m == 7) mature++;
                if (m == 0) young++;
            }
            check(
                mature == 0 && young == 24 && w.getBlockMetadata(fx + 4, fy, fz + 4) == 3,
                "24 ripe wheat are harvested and replanted; the unripe one is left (" + young + " replanted)");
            check(
                count(Items.wheat) >= 24 && loose() == 0,
                "the wheat went into the bag (" + count(Items.wheat) + "), none on the ground");
            check(DelvingActions.harvested >= 24, "harvests counted");
        }

        void strip() {
            reset();
            int tx = x0 + 8, ty = y, tz = z0 + 8;
            for (int i = 0; i < 6; i++) w.setBlock(tx, ty + i, tz, Blocks.log, 0, 3);
            w.setBlock(tx + 1, ty + 2, tz, Blocks.log, 4, 3); // oak lying east-west
            w.setBlock(tx - 1, ty + 2, tz, Blocks.log, 1, 3); // spruce
            stand(tx - 1.5, ty, tz + 0.5, 270F, 0F);
            wand = hold(0, DelvingShape.VEIN, 1000);
            Object[] to = DelvingActions.stripped(Blocks.log, 0);
            if (to == null) {
                log("no Et Futurum stripped logs here: strip check skipped");
                return;
            }
            rightClick(tx, ty, tz, 4);
            int done = 0;
            for (int i = 0; i < 6; i++) if (w.getBlock(tx, ty + i, tz) == to[0]) done++;
            check(done == 6, "the oak trunk is stripped (" + done + " of 6)");
            check(
                w.getBlock(tx + 1, ty + 2, tz) == to[0] && (w.getBlockMetadata(tx + 1, ty + 2, tz) & 12) == 4,
                "a sideways oak log is stripped and stays sideways");
            check(w.getBlock(tx - 1, ty + 2, tz) == Blocks.log, "the spruce log beside it is left");
        }
    }

    // ------------------------------------------------------------------------------------------------ perf

    static final class Perf extends Base {

        int bx, by, bz;
        long ticks0;
        ItemStack wand;

        @Override
        void cases() {
            cases.add(new Case() {

                @Override
                public void start() {
                    reset();
                    bx = x0 - 30;
                    by = y + 2;
                    bz = z0;
                    cube(bx, y, bz - 3, bx + 40, y + 6, bz + 3, Blocks.stone, 0);
                    stand(bx - 1.5, y + 1, bz + 0.5, 270F, 0F);
                    wand = hold(13, DelvingShape.LARGE_TUNNEL, 7500);
                    DelvingJobs.reset();
                    ticks0 = w.getTotalWorldTime();
                    breakAt(bx, by, bz);
                }

                @Override
                public void finish() {
                    long ticks = w.getTotalWorldTime() - ticks0;
                    int gone = 0;
                    for (int x = bx; x <= bx + 40; x++) for (int yy = y; yy <= y + 6; yy++)
                        for (int z = bz - 3; z <= bz + 3; z++) if (w.isAirBlock(x, yy, z)) gone++;
                    double avg = DelvingJobs.worked == 0 ? 0 : DelvingJobs.totalMs / DelvingJobs.worked;
                    log(
                        String.format(
                            "perf: 256-block UXV tunnel: %d blocks in %d ticks, slowest tick %.3f ms, average %.3f ms, %d passed over",
                            gone,
                            ticks,
                            DelvingJobs.worstMs,
                            avg,
                            DelvingJobs.passed));
                    check(gone == 256, "the UXV Large Tunnel dug 256 blocks (" + gone + ")");
                    check(
                        ticks >= 256 / DelvingConfig.blocksPerTick,
                        "spread over " + ticks + " ticks (at least " + 256 / DelvingConfig.blocksPerTick + ")");
                    check(
                        DelvingJobs.worstMs < DelvingConfig.budgetMs + 2.0,
                        String.format(
                            "the slowest tick took %.3f ms (budget %.1f ms, +2 ms for the block a tick may start late)",
                            DelvingJobs.worstMs,
                            DelvingConfig.budgetMs));
                    check(count(Item.getItemFromBlock(Blocks.cobblestone)) >= 255, "the cobblestone is in the bag");
                }
            });
        }
    }
}
