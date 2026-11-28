package com.valier.magic.embers.test;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.hv.BlockInfernoForge;
import com.valier.magic.embers.hv.HvContent;
import com.valier.magic.embers.hv.HvEffects;
import com.valier.magic.embers.hv.TileEmberRelay;
import com.valier.magic.embers.hv.TileEmberSiphon;
import com.valier.magic.embers.hv.TileGeoSeparator;
import com.valier.magic.embers.hv.TileHeatCoil;
import com.valier.magic.embers.hv.TileInfernoForge;
import com.valier.magic.embers.hybrid.TileSocketingTable;
import com.valier.magic.embers.item.ItemEmberJar;
import com.valier.magic.embers.item.ItemTinkerHammer;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.embers.tile.TileCopperCell;
import com.valier.magic.embers.tile.TileEmitter;
import com.valier.magic.embers.tile.TileMelterBottom;
import com.valier.magic.embers.tile.TileMelterTop;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketSets;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;
import com.valier.magic.worldgen.OreHelper;

import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;

/**
 * {@code embers.hv}: batch 3 (HV), the Embers half.
 * <ul>
 * <li>A Resonant (tier-3) Socket Frame raises a socket to HV at the Socketing Table.</li>
 * <li>The Inferno Forge builds its edges, refuses a level-3 host, tempers a level-4 tungstensteel hammer to 5 for its
 * ember and Ember Crystals, and comes apart when an edge is broken.</li>
 * <li>An emitter feeds an Ember Relay, which feeds a Beam Splitter, which feeds two cells; the Tinker's Hammer links
 * relays (and remembers one when sneaking).</li>
 * <li>The Heat Coil smelts with ember; the Ember Siphon fills a Mantle Jar from a cell; the Geologic Separator catches
 * a copper ore's byproduct from a Melter.</li>
 * <li>The HV augments, the stainless runes and Starbore's vein mining work; the five hybrid sets are registered.</li>
 * <li>WAILA lines for every new block; idle machines sleep.</li>
 * </ul>
 * Chunk 746, 600.
 */
final class EmbersHvTests {

    private EmbersHvTests() {}

    static void register() {
        SelfTests.register("embers.hv", Hv::new);
    }

    static final class Hv extends EmbersStep {

        FakePlayer p;
        TileSocketingTable table;
        TileInfernoForge forge;
        boolean forgeTest;
        TileEmitter emitter;
        TileEmberRelay relay, splitter;
        TileCopperCell cellB, cellC;
        TileHeatCoil coil;
        net.minecraft.inventory.IInventory coilChest;
        TileEmberSiphon siphon;
        TileCopperCell siphonCell;
        TileMelterBottom melter;
        TileGeoSeparator separator;
        boolean separatorTest;
        final List<TileBase> fresh = new ArrayList<>();

        Hv() {
            super(746, 600);
        }

        @Override
        public int timeoutTicks() {
            return 600;
        }

        @Override
        void setUp() throws Exception {
            p = player("EmbersHv");
            // block breaking as a player sends packets: give the test player a connection that goes nowhere
            if (p.playerNetServerHandler == null) new net.minecraft.network.NetHandlerPlayServer(
                net.minecraft.server.MinecraftServer.getServer(),
                new net.minecraft.network.NetworkManager(false),
                p);

            // Resonant Socket Frame at the Socketing Table
            put(x0 - 6, 5, z0 - 6, Content.socketingTable, 0);
            table = tile(x0 - 6, 5, z0 - 6, TileSocketingTable.class);
            ItemStack pick = EmbersMvTests.host(new ItemStack(Items.diamond_pickaxe), 2, 0);
            table.setInventorySlotContents(TileSocketingTable.HOST, pick);
            table.setInventorySlotContents(TileSocketingTable.PART, new ItemStack(Content.socketFrame, 1, 3));
            table.addEmber(8000, false);
            table.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(400, false);
            table.wake();

            // Inferno Forge
            put(x0, 5, z0 - 4, Content.infernoForge, 0);
            BlockInfernoForge.placeEdges(w, x0, 5, z0 - 4);
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) placed.add(new int[] { x0 + dx, 5, z0 - 4 + dz });
            int edges = 0;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
                if (w.getBlock(x0 + dx, 5, z0 - 4 + dz) == Content.infernoEdge) edges++;
            check(edges == 8, "the Inferno Forge builds its 8 edge blocks");
            forge = tile(x0, 5, z0 - 4, TileInfernoForge.class);
            ItemStack lv3 = EmbersMvTests.host(new ItemStack(Items.diamond_pickaxe), 2, 0);
            SocketHosts.raiseSocket(lv3, 2);
            SocketHosts.addHeat(lv3, SocketHosts.heatToTemper(2));
            SocketHosts.temper(lv3);
            SocketHosts.addHeat(lv3, SocketHosts.heatToTemper(3));
            forge.setInventorySlotContents(TileInfernoForge.HOST, lv3);
            check("level".equals(forge.state()), "it refuses a level-3 host (the Starforge's work)");
            forge.setInventorySlotContents(TileInfernoForge.HOST, null);
            ItemStack ts;
            try {
                ts = TestArea.gtTool("HARDHAMMER", Materials.TungstenSteel); // GT tools: host tier from the head
                                                                             // material
            } catch (IllegalStateException e) {
                ts = new ItemStack(Items.diamond_pickaxe);
            }
            int ht = SocketHosts.hostTier(ts);
            if (ht >= 4) {
                SocketHosts.enableHeat(ts);
                for (int lv = 0; lv < 2; lv++) {
                    SocketHosts.addHeat(ts, SocketHosts.heatToTemper(lv));
                    SocketHosts.temper(ts);
                }
                SocketHosts.raiseSocket(ts, 3);
                for (int lv = 2; lv < 4; lv++) {
                    SocketHosts.addHeat(ts, SocketHosts.heatToTemper(lv));
                    SocketHosts.temper(ts);
                }
                SocketHosts.addHeat(ts, SocketHosts.heatToTemper(4));
                forgeTest = SocketHosts.level(ts) == 4 && SocketHosts.canTemper(ts);
                check(
                    forgeTest,
                    "a tungstensteel hammer (host tier " + ht + ") at level 4 with an HV socket and full heat");
                forge.setInventorySlotContents(TileInfernoForge.HOST, ts);
                forge.setInventorySlotContents(TileInfernoForge.CRYSTALS, new ItemStack(Content.crystalEmber, 5));
                forge.addEmber(EmbersConfig.infernoCapacity, false);
                forge.wake();
            } else log("NOTE the tungstensteel hammer has host tier " + ht + ": the level 4 -> 5 temper is not tested");

            // emitter -> relay -> splitter -> two cells
            put(x0 - 6, 5, z0 + 4, Content.copperCell, 0);
            put(x0 - 6, 6, z0 + 4, Content.emitter, 1);
            put(x0 - 7, 6, z0 + 4, Blocks.redstone_block, 0);
            tile(x0 - 6, 5, z0 + 4, TileCopperCell.class).addEmber(20000, false);
            emitter = tile(x0 - 6, 6, z0 + 4, TileEmitter.class);
            put(x0 - 2, 6, z0 + 4, Content.emberRelay, 0);
            relay = tile(x0 - 2, 6, z0 + 4, TileEmberRelay.class);
            put(x0 + 2, 6, z0 + 4, Content.beamSplitter, 0);
            splitter = tile(x0 + 2, 6, z0 + 4, TileEmberRelay.class);
            put(x0 + 5, 5, z0 + 2, Content.copperCell, 0);
            put(x0 + 5, 6, z0 + 2, Content.receiver, 1);
            put(x0 + 5, 5, z0 + 6, Content.copperCell, 0);
            put(x0 + 5, 6, z0 + 6, Content.receiver, 1);
            cellB = tile(x0 + 5, 5, z0 + 2, TileCopperCell.class);
            cellC = tile(x0 + 5, 5, z0 + 6, TileCopperCell.class);
            check(splitter.isSplitter() && !relay.isSplitter(), "a relay and a beam splitter");
            // the hammer: remember the relay, link the emitter to it
            ItemStack hammer = new ItemStack(Content.tinkerHammer);
            ItemTinkerHammer h = (ItemTinkerHammer) Content.tinkerHammer;
            h.onItemUseFirst(hammer, p, w, x0 - 2, 6, z0 + 4, 1, 0.5f, 0.5f, 0.5f); // no target yet: remembered
            h.onItemUseFirst(hammer, p, w, x0 - 6, 6, z0 + 4, 1, 0.5f, 0.5f, 0.5f); // the emitter: linked
            check(
                emitter.hasTarget && emitter.tx == x0 - 2 && emitter.tz == z0 + 4,
                "the hammer remembers a relay and aims an emitter at it");
            // remember the splitter, then link the relay to it (not sneaking: a remembered target links)
            p.setSneaking(true);
            h.onItemUseFirst(hammer, p, w, x0 + 2, 6, z0 + 4, 1, 0.5f, 0.5f, 0.5f);
            p.setSneaking(false);
            h.onItemUseFirst(hammer, p, w, x0 - 2, 6, z0 + 4, 1, 0.5f, 0.5f, 0.5f);
            check(
                relay.targets[0] != null && relay.targets[0][0] == x0 + 2,
                "sneaking remembers the splitter; the relay is then linked to it");
            splitter.link(x0 + 5, 6, z0 + 2);
            splitter.link(x0 + 5, 6, z0 + 6);
            check(splitter.targets[0] != null && splitter.targets[1] != null, "the splitter takes two targets");

            // Heat Coil
            put(x0 + 6, 5, z0 - 6, Content.heatCoil, 0);
            coil = tile(x0 + 6, 5, z0 - 6, TileHeatCoil.class);
            check(
                coil.isItemValidForSlot(TileHeatCoil.IN, new ItemStack(Blocks.cobblestone)),
                "the Heat Coil takes cobblestone");
            check(!coil.isItemValidForSlot(TileHeatCoil.IN, new ItemStack(Items.stick)), "but not a stick");
            coil.setInventorySlotContents(TileHeatCoil.IN, new ItemStack(Blocks.cobblestone, 4));
            coil.addEmber(8000, false);
            coil.wake();
            // a Valier item pipe takes the Heat Coil's output into a chest
            if (com.valier.magic.compat.ValierTweaks.loaded()) {
                net.minecraft.tileentity.TileEntity pipe = com.valier.magic.compat.ValierTweaks
                    .pipe(w, x0 + 6, 6, z0 - 6, false, 0, EmbersIntegrationTests.OWNER);
                placed.add(new int[] { x0 + 6, 6, z0 - 6 });
                put(x0 + 6, 7, z0 - 6, Blocks.chest, 0);
                coilChest = (net.minecraft.inventory.IInventory) w.getTileEntity(x0 + 6, 7, z0 - 6);
                check(
                    com.valier.magic.compat.ValierTweaks.face(pipe, ForgeDirection.DOWN, "EXTRACT", null, 0)
                        && com.valier.magic.compat.ValierTweaks.face(pipe, ForgeDirection.UP, "INSERT", null, 0),
                    "a Valier item pipe joins the Heat Coil (Pull) and a chest");
            }

            // Ember Siphon: a cell beside it, a jar in it
            put(x0 + 3, 5, z0 - 6, Content.copperCell, 0);
            put(x0 + 3, 6, z0 - 6, Content.emberSiphon, 0);
            siphonCell = tile(x0 + 3, 5, z0 - 6, TileCopperCell.class);
            siphonCell.addEmber(5000, false);
            siphon = tile(x0 + 3, 6, z0 - 6, TileEmberSiphon.class);
            siphon.setInventorySlotContents(0, new ItemStack(Content.emberJar));
            siphon.wake();

            // Melter with a Geologic Separator beside its top
            put(x0 + 6, 4, z0, Content.melter, 0);
            put(x0 + 6, 5, z0, Content.melter, 1);
            put(x0 + 7, 5, z0, Content.geoSeparator, 0);
            melter = tile(x0 + 6, 4, z0, TileMelterBottom.class);
            TileMelterTop top = tile(x0 + 6, 5, z0, TileMelterTop.class);
            separator = tile(x0 + 7, 5, z0, TileGeoSeparator.class);
            ItemStack ore = GTOreDictUnificator.get(OrePrefixes.ore, Materials.Copper, 1);
            separatorTest = TileGeoSeparator.byproduct(ore, 16) != null;
            if (separatorTest) {
                log(
                    "copper ore's melting byproduct: " + TileGeoSeparator.byproduct(ore, 16)
                        .getLocalizedName());
                melter.addEmber(2000, false);
                top.insert(ore, new int[] { 0 }, false);
                melter.wake();
            } else log("NOTE copper ore has no molten byproduct here: the separator is not tested");

            // augments and runes, called directly
            ItemStack host = EmbersMvTests.host(new ItemStack(Items.iron_sword), 1, 0);
            HvEffects.Tracking tr = new HvEffects.Tracking();
            net.minecraft.entity.passive.EntityPig pig = new net.minecraft.entity.passive.EntityPig(w);
            pig.setPosition(x0 + 0.5, 6, z0 + 0.5);
            float d1 = tr.attack(p, host, pig, 10, 2), d2 = tr.attack(p, host, pig, 10, 2);
            check(d1 == 10 && d2 > d1, "Tracking: the second hit on the same creature does more (" + d2 + ")");
            HvEffects.WindingGears gears = new HvEffects.WindingGears();
            check(gears.defend(p, host, DamageSource.fall, 10, 2) < 10, "Winding Gears cut fall damage");
            check(gears.defend(p, host, DamageSource.generic, 10, 2) == 10, "and nothing else");
            gears.tick(p, host, true, 3); // a fake player has no connection, so no potion; it must not fail
            ItemStack jar = new ItemStack(Content.emberJar);
            ((ItemEmberJar) Content.emberJar).addEmber(jar, 1000, false);
            p.inventory.mainInventory[1] = jar;
            int dashes = HvContent.ROCKET.dashes;
            HvContent.ROCKET.use(p, host, 1);
            check(
                HvContent.ROCKET.dashes == dashes + 1
                    && Math.abs(((ItemEmberJar) Content.emberJar).getEmber(jar) - (1000 - EmbersConfig.rocketEmber))
                        < 1e-6,
                "the Rocket Booster dashes for " + EmbersConfig.rocketEmber + " ember from a jar");
            p.inventory.mainInventory[1] = null;

            // Starbore: three copper ores in a stone block; breaking one breaks the ones touching it
            for (int dx = -1; dx <= 3; dx++) for (int dy = 0; dy <= 2; dy++)
                for (int dz = -1; dz <= 1; dz++) put(x0 - 3 + dx, 20 + dy, z0 + dz, Blocks.stone, 0);
            boolean ores = OreHelper.placeOre(w, x0 - 3, 21, z0, Materials.Copper, false, false)
                && OreHelper.placeOre(w, x0 - 2, 21, z0, Materials.Copper, false, false)
                && OreHelper.placeOre(w, x0 - 1, 21, z0, Materials.Copper, false, false);
            check(ores, "three GregTech copper ores placed in stone");
            p.setPosition(x0 - 2.5, 23, z0 + 0.5);
            p.inventory.currentItem = 0;
            p.inventory.mainInventory[0] = new ItemStack(Items.diamond_pickaxe);
            w.setBlockToAir(x0 - 3, 21, z0); // the broken ore
            ArrayList<ItemStack> drops = new ArrayList<>();
            drops.add(ore.copy());
            int veined = HvContent.STARBORE.veined;
            HvContent.STARBORE.harvest(
                p,
                p.inventory.mainInventory[0],
                new BlockEvent.HarvestDropsEvent(x0 - 3, 21, z0, w, Blocks.stone, 0, 0, 1f, drops, p, false),
                1);
            check(
                HvContent.STARBORE.veined == veined + 2 && w.isAirBlock(x0 - 2, 21, z0) && w.isAirBlock(x0 - 1, 21, z0),
                "Starbore: breaking a copper ore breaks the two touching it (" + (HvContent.STARBORE.veined - veined)
                    + ")");
            check(!w.isAirBlock(x0 - 2, 21, z0 + 1), "and not the stone around them");
            p.inventory.mainInventory[0] = null;
            // the Resonating Bell rings (and counts what's left nearby)
            HvContent.BELL.use(p, host, 1);
            check(
                HvContent.BELL.lastCount >= 0,
                "the Resonating Bell rings (" + HvContent.BELL.lastCount + " ores nearby)");

            // sets
            String[] sets = { "embers.forgefire", "embers.starbore", "embers.emberward", "embers.comet",
                "embers.kindled_growth" };
            int found = 0;
            for (String id : sets) if (SocketSets.get(id) != null) found++;
            check(found == 5, "the five hybrid sets are registered (" + found + ")");

            // a fresh idle set of the new machines, to check they sleep
            put(x0 - 6, 5, z0, Content.heatCoil, 0);
            put(x0 - 4, 5, z0, Content.emberSiphon, 0);
            put(x0 - 2, 5, z0, Content.emberRelay, 0);
            fresh.add(tile(x0 - 6, 5, z0, TileBase.class));
            fresh.add(tile(x0 - 4, 5, z0, TileBase.class));
            fresh.add(tile(x0 - 2, 5, z0, TileBase.class));
        }

        @Override
        void step(int t) {
            if (t == 60) {
                ItemStack out = table.getStackInSlot(TileSocketingTable.OUT);
                check(
                    table.raised == 1 && out != null && SocketHosts.highestSocketTier(out) == 3,
                    "a Resonant Socket Frame raised a socket to HV");
            }
            if (t == EmbersConfig.infernoTime + 60) {
                if (forgeTest) {
                    ItemStack out = forge.getStackInSlot(TileInfernoForge.OUT);
                    check(
                        forge.tempered == 1 && out != null && SocketHosts.level(out) == 5,
                        "the Inferno Forge tempered the hammer to level 5");
                    check(
                        forge.getStackInSlot(TileInfernoForge.CRYSTALS) == null
                            && Math.abs(EmbersConfig.infernoCapacity - forge.getEmber() - TileInfernoForge.emberCost(4))
                                < 1e-6,
                        "for 5 Ember Crystals and " + TileInfernoForge.emberCost(4) + " ember");
                }
                int stone = 0;
                ItemStack co = coil.getStackInSlot(TileHeatCoil.OUT);
                if (co != null && co.getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.stone))
                    stone += co.stackSize;
                int piped = 0;
                if (coilChest != null) for (int i = 0; i < coilChest.getSizeInventory(); i++) {
                    ItemStack c = coilChest.getStackInSlot(i);
                    if (c != null && c.getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.stone))
                        piped += c.stackSize;
                }
                check(coil.smelted == 4 && stone + piped == 4, "the Heat Coil smelted 4 cobblestone into stone");
                if (coilChest != null) check(piped == 4, "and the Valier pipe took all of it out (" + piped + ")");
                check(
                    Math.abs(8000 - coil.getEmber() - 4 * EmbersConfig.heatCoilEmber) < 1e-6,
                    "for " + EmbersConfig.heatCoilEmber + " ember each");
                ItemStack jar = siphon.getStackInSlot(0);
                double inJar = jar == null ? 0 : ((ItemEmberJar) Content.emberJar).getEmber(jar);
                check(
                    inJar >= EmbersConfig.jarCapacity - 1e-6 && Math.abs(siphonCell.getEmber() - (5000 - inJar)) < 1e-6,
                    "the Ember Siphon filled a Mantle Jar from the cell (" + inJar + ")");
                if (separatorTest) check(
                    melter.melted == 1 && separator.caught == 1
                        && separator.tank.getFluidAmount() == EmbersConfig.separatorAmount,
                    "the Geologic Separator caught " + EmbersConfig.separatorAmount + " mB of copper ore's byproduct");
                check(
                    relay.sent > 0 && splitter.sent >= 2 && cellB.getEmber() > 0 && cellC.getEmber() > 0,
                    "emitter -> relay -> splitter -> both cells (" + Math.round(cellB.getEmber())
                        + ", "
                        + Math.round(cellC.getEmber())
                        + " ember)");
                // WAILA lines for each new block
                TileBase[] all = { forge, coil, siphon, separator, relay, splitter };
                boolean lines = true;
                for (TileBase te : all) {
                    List<String> l = new ArrayList<>();
                    EmbersWaila.lines(te, EmbersWaila.data(te), l, true);
                    lines &= !l.isEmpty();
                }
                check(lines, "WAILA has lines for the Inferno Forge, Heat Coil, Siphon, Separator, Relay and Splitter");
                long work = 0;
                for (TileBase te : fresh)
                    work += com.valier.magic.perf.MagicScheduler.INSTANCE.isScheduled(w, te) ? 1 : 0;
                check(work == 0, "idle new machines sleep");
                // breaking an edge takes the forge apart
                w.func_147480_a(x0 + 1, 5, z0 - 4, false);
                check(
                    w.getBlock(x0, 5, z0 - 4) != Content.infernoForge
                        && w.getBlock(x0 - 1, 5, z0 - 5) != Content.infernoEdge,
                    "breaking an edge takes the whole Inferno Forge apart");
                done();
            }
        }
    }
}
