package com.valier.magic.embers.ev;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.compat.ValierTweaks;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.hv.TileHeatCoil;
import com.valier.magic.embers.hybrid.ItemRune;
import com.valier.magic.embers.hybrid.ItemRuneStencil;
import com.valier.magic.embers.hybrid.ItemSocketFrame;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.embers.hybrid.TileSocketingTable;
import com.valier.magic.embers.item.ItemEmberJar;
import com.valier.magic.embers.recipe.EmberValues;
import com.valier.magic.embers.tile.Accelerators;
import com.valier.magic.embers.tile.TileActivatorBottom;
import com.valier.magic.embers.tile.TileActivatorTop;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.embers.tile.TileMelterBottom;
import com.valier.magic.embers.tile.TileMelterTop;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;
import com.valier.magic.test.SelfTests;

import cpw.mods.fml.common.gameevent.TickEvent;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;

/**
 * The EV age's self-tests.
 * <ul>
 * <li>{@code embers.ev.machines} (chunk 748, 610): the Celestial Socket Frame raises a socket to EV; the Exchange
 * Tablet refuses ash of an aspect its recipe doesn't use, then makes an Ancient Motive Core for exactly its ash and
 * ember; the Ember Injector grows an Ember Crystal for its ember, wearing the cluster, and a Valier item pipe takes the
 * crystal out; the Crystal Cell grows with crystals, holds over a million ember, keeps it through NBT and keeps its
 * crystals when broken; the Wildfire Core burns in the Activator; accelerators (a Combustion Chamber and a Catalytic
 * Plug) make a Heat Coil and a Melter faster for the same ember per item and the fuel they burn, reach the Stamper and
 * the Mixer, are capped, and the chamber leaves GregTech ash; WAILA lines; idle machines sleep; perf lines for the
 * accelerator scan and the tablet's pedestal scan.</li>
 * <li>{@code embers.ev.gear} (chunk 750, 610): the EV socketables are registered and every EV assembler recipe
 * exists; the Rune Scribe cuts an EV Rune of Flight Step from titanium; each augment and rune called directly
 * (Eldritch Insignia pushes monsters and is capped, with a perf line; Intelligent Apparatus adds Xp to a block and a
 * kill; the Focal Lens beam hits; Shifting Scales absorb and grow back; Flight Step stops fall damage and steps;
 * Stillness gives knockback resistance and cuts hunger, and comes off); the Ashen set's fire immunity; the Blazing Ray
 * (with a Focal Lens) and the Cinder Staff hit for their jar ember.</li>
 * </ul>
 */
final class EvTests {

    private EvTests() {}

    static void register() {
        SelfTests.register("embers.ev.machines", Machines::new);
        SelfTests.register("embers.ev.gear", Gear::new);
    }

    static List<String> waila(TileBase te) {
        List<String> l = new ArrayList<>();
        EmbersWaila.lines(te, EmbersWaila.data(te), l, true);
        return l;
    }

    static int count(IInventory inv, Item item) {
        int n = 0;
        if (inv != null) for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s != null && s.getItem() == item) n += s.stackSize;
        }
        return n;
    }

    // ------------------------------------------------------------------------------------------------ machines
    static final class Machines extends EvStep {

        TileSocketingTable table;
        TileExchangeTablet tablet;
        TileAlchemyPedestal pIron, pCopper, pDawn, pSilver;
        TileEmberInjector injector;
        IInventory injectorChest;
        TileCrystalCell cell;
        TileActivatorBottom act;
        TileActivatorTop actTop;
        TileHeatCoil fastCoil, slowCoil;
        TileAccelerator chamber, plug;
        TileMelterBottom melter;
        boolean melterTest;
        final List<TileBase> fresh = new ArrayList<>();

        Machines() {
            super(748, 610);
        }

        @Override
        public int timeoutTicks() {
            return 700;
        }

        @Override
        void setUp() throws Exception {
            // Celestial Socket Frame at the Socketing Table
            put(x0 - 7, 5, z0 - 7, Content.socketingTable, 0);
            table = tile(x0 - 7, 5, z0 - 7, TileSocketingTable.class);
            table.setInventorySlotContents(TileSocketingTable.HOST, host(new ItemStack(Items.diamond_pickaxe), 2));
            table.setInventorySlotContents(TileSocketingTable.PART, new ItemStack(Content.socketFrame, 1, 4));
            table.addEmber(8000, false);
            table.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(400, false);
            table.wake();

            // Exchange Tablet with four pedestals: iron 10, copper 4, Dawnstone 4, and silver, which stops it
            put(x0, 5, z0 - 4, EvContent.exchangeTablet, 0);
            tablet = tile(x0, 5, z0 - 4, TileExchangeTablet.class);
            int[][] at = { { -2, 0 }, { 2, 0 }, { 0, -2 }, { 0, 2 } };
            TileAlchemyPedestal[] ps = new TileAlchemyPedestal[4];
            for (int i = 0; i < 4; i++) {
                put(x0 + at[i][0], 5, z0 - 4 + at[i][1], EvContent.alchemyPedestal, 0);
                ps[i] = tile(x0 + at[i][0], 5, z0 - 4 + at[i][1], TileAlchemyPedestal.class);
            }
            pIron = ps[0];
            pCopper = ps[1];
            pDawn = ps[2];
            pSilver = ps[3];
            pIron.setInventorySlotContents(0, new ItemStack(EvContent.aspectAsh, 10, ItemAspectAsh.IRON));
            pCopper.setInventorySlotContents(0, new ItemStack(EvContent.aspectAsh, 4, ItemAspectAsh.COPPER));
            pDawn.setInventorySlotContents(0, new ItemStack(EvContent.aspectAsh, 4, ItemAspectAsh.DAWNSTONE));
            pSilver.setInventorySlotContents(0, new ItemStack(EvContent.aspectAsh, 2, ItemAspectAsh.SILVER));
            tablet.setInventorySlotContents(TileExchangeTablet.CENTER, new ItemStack(Content.crystalEmber));
            tablet.addEmber(EvConfig.tabletCapacity, false);
            check(
                tablet.pedestals()
                    .size() == 4,
                "the Exchange Tablet sees its four pedestals");
            check(tablet.job() == null, "silver ash stops a transmutation that doesn't use silver");
            pSilver.setInventorySlotContents(0, null); // wakes the tablet
            ExchangeRecipes.Recipe r = tablet.job();
            check(
                r != null && r.output.getItem() == Content.ancientMotiveCore,
                "without it, an Ember Crystal and iron, copper and Dawnstone ash make an Ancient Motive Core");
            check(
                !tablet.isItemValidForSlot(TileExchangeTablet.CENTER, new ItemStack(Items.stick)),
                "a stick is no centre");

            // Ember Injector, a Valier item pipe on it into a chest
            put(x0 + 5, 5, z0 - 4, EvContent.emberInjector, 0);
            injector = tile(x0 + 5, 5, z0 - 4, TileEmberInjector.class);
            injector.setInventorySlotContents(TileEmberInjector.CLUSTER, new ItemStack(EvContent.crystalCluster));
            injector.addEmber(EvConfig.injectorEmber, false); // ember for exactly one crystal
            if (ValierTweaks.loaded()) {
                net.minecraft.tileentity.TileEntity pipe = ValierTweaks.pipe(w, x0 + 5, 6, z0 - 4, false, 0, OWNER);
                placed.add(new int[] { x0 + 5, 6, z0 - 4 });
                put(x0 + 5, 7, z0 - 4, Blocks.chest, 0);
                injectorChest = (IInventory) w.getTileEntity(x0 + 5, 7, z0 - 4);
                check(
                    ValierTweaks.face(pipe, ForgeDirection.DOWN, "EXTRACT", null, 0)
                        && ValierTweaks.face(pipe, ForgeDirection.UP, "INSERT", null, 0),
                    "a Valier item pipe joins the Ember Injector (Pull) and a chest");
            } else log("NOTE Valier Tweaks isn't loaded: the pipe on the Ember Injector is not tested");

            // Crystal Cell
            put(x0 - 5, 5, z0 + 2, EvContent.crystalCell, 0);
            cell = tile(x0 - 5, 5, z0 + 2, TileCrystalCell.class);
            check(
                Math.abs(cell.getEmberCapacity() - EvConfig.cellBase) < 1e-6,
                "a fresh Crystal Cell holds " + TileBase.fmt(EvConfig.cellBase) + " ember");
            cell.setInventorySlotContents(0, new ItemStack(Content.crystalEmber, 3));

            // the Wildfire Core in the Activator
            check(
                Math.abs(EmberValues.get(new ItemStack(EvContent.wildfireCore)) - EvConfig.wildfireEmber) < 1e-6,
                "a Wildfire Core is worth " + Math.round(EvConfig.wildfireEmber) + " ember in the Activator");
            put(x0 - 2, 5, z0 + 6, Content.activator, 0);
            put(x0 - 2, 6, z0 + 6, Content.activator, 1);
            act = tile(x0 - 2, 5, z0 + 6, TileActivatorBottom.class);
            actTop = tile(x0 - 2, 6, z0 + 6, TileActivatorTop.class);
            act.setInventorySlotContents(0, new ItemStack(EvContent.wildfireCore));

            // accelerators: a Heat Coil with a Combustion Chamber and a Catalytic Plug, beside a plain one
            put(x0 + 3, 5, z0 + 2, Content.heatCoil, 0);
            put(x0 + 4, 5, z0 + 2, EvContent.combustionChamber, 0);
            put(x0 + 3, 6, z0 + 2, EvContent.catalyticPlug, 1);
            put(x0 + 6, 5, z0 + 5, Content.heatCoil, 0);
            fastCoil = tile(x0 + 3, 5, z0 + 2, TileHeatCoil.class);
            slowCoil = tile(x0 + 6, 5, z0 + 5, TileHeatCoil.class);
            chamber = tile(x0 + 4, 5, z0 + 2, TileAccelerator.class);
            plug = tile(x0 + 3, 6, z0 + 2, TileAccelerator.class);
            check(chamber.kind() == 0 && plug.kind() == 1, "a Combustion Chamber and a Catalytic Plug");
            check(
                chamber.isItemValidForSlot(TileAccelerator.FUEL, new ItemStack(Items.coal))
                    && !plug.isItemValidForSlot(TileAccelerator.FUEL, new ItemStack(Items.coal))
                    && plug.isItemValidForSlot(TileAccelerator.FUEL, new ItemStack(Items.redstone)),
                "the chamber burns coal, the plug takes redstone");
            check(Accelerators.speed(fastCoil) == 1, "with nothing in them they give no speed");
            chamber.setInventorySlotContents(TileAccelerator.FUEL, new ItemStack(Items.coal, 4));
            plug.setInventorySlotContents(TileAccelerator.FUEL, new ItemStack(Items.redstone, 8));
            double sp = Accelerators.speed(fastCoil);
            check(
                Math.abs(sp - EvConfig.accelCap) < 1e-9 && EvConfig.combustionSpeed * EvConfig.catalyticSpeed > sp,
                "both together are capped at x" + EvConfig.accelCap + " (" + sp + ")");
            for (TileHeatCoil c : new TileHeatCoil[] { fastCoil, slowCoil }) {
                c.setInventorySlotContents(TileHeatCoil.IN, new ItemStack(Blocks.cobblestone, 4));
                c.addEmber(8000, false);
                c.wake();
            }
            // a Melter with a chamber beside its bottom
            ItemStack ingot = new ItemStack(Items.iron_ingot);
            melterTest = com.valier.magic.embers.recipe.MeltingRecipes.get(ingot) != null;
            put(x0 - 6, 4, z0 - 2, Content.melter, 0);
            put(x0 - 6, 5, z0 - 2, Content.melter, 1);
            put(x0 - 7, 4, z0 - 2, EvContent.combustionChamber, 0);
            melter = tile(x0 - 6, 4, z0 - 2, TileMelterBottom.class);
            TileAccelerator mc = tile(x0 - 7, 4, z0 - 2, TileAccelerator.class);
            mc.setInventorySlotContents(TileAccelerator.FUEL, new ItemStack(Items.coal, 2));
            int mt = Accelerators.time(melter, EmbersConfig.melterTime);
            check(
                mt == (int) Math.ceil(EmbersConfig.melterTime / EvConfig.combustionSpeed),
                "a Combustion Chamber cuts the Melter's " + EmbersConfig.melterTime + " ticks to " + mt);
            if (melterTest) {
                melter.addEmber(2000, false);
                tile(x0 - 6, 5, z0 - 2, TileMelterTop.class).insert(ingot, new int[] { 0 }, false);
                melter.wake();
            } else log("NOTE an iron ingot doesn't melt here: the accelerated Melter is not run");
            // the Stamper and the Mixer read their accelerators too
            put(x0 - 2, 5, z0 - 7, Content.stamper, 2);
            put(x0 - 1, 5, z0 - 7, EvContent.combustionChamber, 0);
            tile(x0 - 1, 5, z0 - 7, TileAccelerator.class)
                .setInventorySlotContents(TileAccelerator.FUEL, new ItemStack(Items.coal));
            int st = Accelerators.time(w.getTileEntity(x0 - 2, 5, z0 - 7), EmbersConfig.stampTime);
            put(x0 + 3, 5, z0 - 7, Content.mixer, 0);
            put(x0 + 3, 6, z0 - 7, Content.mixer, 1);
            put(x0 + 4, 5, z0 - 7, EvContent.catalyticPlug, 4);
            tile(x0 + 4, 5, z0 - 7, TileAccelerator.class)
                .setInventorySlotContents(TileAccelerator.FUEL, new ItemStack(Items.glowstone_dust));
            double ms = Accelerators.speed(w.getTileEntity(x0 + 3, 5, z0 - 7));
            check(
                st < EmbersConfig.stampTime && Math.abs(ms - EvConfig.catalyticSpeed) < 1e-9,
                "a chamber speeds the Stamper (" + st + " ticks a stamp) and a plug the Mixer (x" + ms + ")");
            // ash from the chamber: 8 coal is 12800 furnace ticks
            put(x0 + 7, 5, z0 - 1, EvContent.combustionChamber, 0);
            TileAccelerator ashChamber = tile(x0 + 7, 5, z0 - 1, TileAccelerator.class);
            ashChamber.setInventorySlotContents(TileAccelerator.FUEL, new ItemStack(Items.coal, 8));
            ashChamber.boost((int) (8 * 1600 / EvConfig.combustionFuelDivisor), false);
            ItemStack ash = ashChamber.getStackInSlot(TileAccelerator.ASH);
            check(
                ashChamber.getStackInSlot(TileAccelerator.FUEL) == null && ash != null
                    && ash.stackSize == 8 * 1600 / EvConfig.ashPerBurn
                    && ashChamber.boost(1, true) == 1,
                "8 coal burnt for 8 x 400 machine ticks leave " + (ash == null ? 0 : ash.stackSize)
                    + " GregTech ash, and then it gives no speed");

            // perf: the accelerator scan (two accelerators) and the tablet's pedestal scan
            long t0 = System.nanoTime();
            for (int i = 0; i < 10000; i++) Accelerators.speed(fastCoil);
            double us = (System.nanoTime() - t0) / 1000.0 / 10000.0;
            check(us < 20, "PERF a machine's accelerator scan costs " + String.format("%.2f", us) + " us");
            t0 = System.nanoTime();
            for (int i = 0; i < 1000; i++) tablet.pedestals();
            us = (System.nanoTime() - t0) / 1000.0 / 1000.0;
            check(us < 100, "PERF the Exchange Tablet's pedestal scan costs " + String.format("%.2f", us) + " us");

            // a fresh idle set of the new machines, to check they sleep
            put(x0 - 7, 5, z0 + 6, EvContent.exchangeTablet, 0);
            put(x0 - 7, 5, z0 + 4, EvContent.alchemyPedestal, 0);
            put(x0 + 1, 5, z0 + 6, EvContent.crystalCell, 0);
            put(x0 + 3, 5, z0 + 6, EvContent.emberInjector, 0);
            put(x0 + 1, 5, z0 + 4, EvContent.combustionChamber, 0);
            put(x0 - 4, 5, z0 + 6, EvContent.catalyticPlug, 1);
            int[][] idle = { { x0 - 7, z0 + 6 }, { x0 - 7, z0 + 4 }, { x0 + 1, z0 + 6 }, { x0 + 3, z0 + 6 },
                { x0 + 1, z0 + 4 }, { x0 - 4, z0 + 6 } };
            for (int[] c : idle) fresh.add(tile(c[0], 5, c[1], TileBase.class));
        }

        @Override
        void step(int t) throws Exception {
            if (t == 5) {
                check(
                    cell.crystals() == 3 && Math.abs(cell.getEmberCapacity() - TileCrystalCell.capacityFor(3)) < 1e-6
                        && cell.getStackInSlot(0) == null,
                    "the Crystal Cell took 3 Ember Crystals: " + TileBase.fmt(cell.getEmberCapacity()) + " ember");
                double big = EvConfig.cellBase + EvConfig.cellPerCrystal;
                double in = cell.addEmber(big, false);
                check(Math.abs(in - big) < 1e-6, "it takes " + TileBase.fmt(big) + " ember at once");
                NBTTagCompound tag = new NBTTagCompound();
                cell.writeToNBT(tag);
                TileCrystalCell copy = new TileCrystalCell();
                copy.readFromNBT(tag);
                check(
                    copy.crystals() == 3 && Math.abs(copy.getEmber() - big) < 1e-6,
                    "and keeps its size and ember through saving");
            }
            if (t == 60) {
                ItemStack out = table.getStackInSlot(TileSocketingTable.OUT);
                check(
                    table.raised == 1 && out != null && SocketHosts.highestSocketTier(out) == 4,
                    "a Celestial Socket Frame raised a socket to EV (socket tier V)");
                check(
                    Math.abs(actTop.getEmber() - EvConfig.wildfireEmber) < 1e-6 && act.burnt == 1,
                    "the Activator burnt the Wildfire Core for " + TileBase.fmt(actTop.getEmber()) + " ember");
                // the cell keeps its crystals when broken
                int cxp = cell.xCoord, cyp = cell.yCoord, czp = cell.zCoord;
                w.func_147480_a(cxp, cyp, czp, true);
                int kept = -1;
                @SuppressWarnings("unchecked")
                List<EntityItem> items = w.getEntitiesWithinAABB(
                    EntityItem.class,
                    AxisAlignedBB.getBoundingBox(cxp - 2, cyp - 2, czp - 2, cxp + 3, cyp + 3, czp + 3));
                for (EntityItem e : items) {
                    ItemStack s = e.getEntityItem();
                    if (s != null && s.getItem() == Item.getItemFromBlock(EvContent.crystalCell) && s.hasTagCompound())
                        kept = s.getTagCompound()
                            .getInteger("Crystals");
                }
                check(kept == 3, "a broken Crystal Cell drops itself with its 3 crystals (" + kept + ")");
            }
            if (t == 130) {
                check(
                    fastCoil.smelted == 4 && slowCoil.smelted < 4,
                    "the accelerated Heat Coil smelted 4 cobblestone in 130 ticks, the plain one " + slowCoil.smelted);
                check(
                    Math.abs(8000 - fastCoil.getEmber() - 4 * EmbersConfig.heatCoilEmber) < 1e-6,
                    "for the same " + EmbersConfig.heatCoilEmber + " ember an item");
                ItemStack coal = chamber.getStackInSlot(TileAccelerator.FUEL),
                    red = plug.getStackInSlot(TileAccelerator.FUEL);
                check(
                    coal != null && coal.stackSize < 4 && red != null && red.stackSize < 8,
                    "the chamber burnt coal and the plug redstone for it (" + (coal == null ? 0 : coal.stackSize)
                        + " coal, "
                        + (red == null ? 0 : red.stackSize)
                        + " redstone left)");
            }
            if (t == 175 && melterTest) check(
                melter.melted == 1,
                "the accelerated Melter melted an iron ingot within 175 ticks (plain: " + EmbersConfig.melterTime
                    + ")");
            if (t == 260) {
                check(
                    tablet.made == 1 && tablet.getStackInSlot(TileExchangeTablet.OUT) != null
                        && tablet.getStackInSlot(TileExchangeTablet.OUT)
                            .getItem() == Content.ancientMotiveCore,
                    "the Exchange Tablet made an Ancient Motive Core");
                check(
                    pIron.amount() == 2 && pCopper.amount() == 0
                        && pDawn.amount() == 0
                        && tablet.getStackInSlot(TileExchangeTablet.CENTER) == null
                        && Math.abs(EvConfig.tabletCapacity - tablet.getEmber() - 6000) < 1e-6,
                    "for exactly 8 iron, 4 copper and 4 Dawnstone ash (2 iron left), the crystal and 6000 ember");
            }
            if (t == EvConfig.injectorTime + 60) {
                int grown = count(injectorChest, Content.crystalEmber);
                ItemStack out = injector.getStackInSlot(TileEmberInjector.OUT);
                if (out != null) grown += out.stackSize;
                ItemStack cl = injector.getStackInSlot(TileEmberInjector.CLUSTER);
                check(
                    injector.grown == 1 && grown == 1 && cl != null && cl.getItemDamage() == 1,
                    "the Ember Injector grew an Ember Crystal and wore its cluster by one");
                check(injector.getEmber() < 1e-6, "for all of its " + Math.round(EvConfig.injectorEmber) + " ember");
                if (injectorChest != null)
                    check(count(injectorChest, Content.crystalEmber) == 1, "and the Valier pipe took the crystal out");
                TileBase[] all = { tablet, pIron, injector, chamber, plug, tile(x0 + 1, 5, z0 + 6, TileBase.class) };
                boolean lines = true;
                for (TileBase te : all) lines &= te != null && !waila(te).isEmpty();
                check(
                    lines,
                    "WAILA has lines for the Exchange Tablet, pedestal, Injector, chamber, plug and Crystal Cell");
                long work = 0;
                for (TileBase te : fresh) work += te != null && MagicScheduler.INSTANCE.isScheduled(w, te) ? 1 : 0;
                check(work == 0, "idle new machines sleep");
                done();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ gear
    static final class Gear extends EvStep {

        FakePlayer p;
        TileRuneScribe scribe;

        Gear() {
            super(750, 610);
        }

        @Override
        public int timeoutTicks() {
            return 200;
        }

        ItemStack jar(double ember) {
            ItemStack j = new ItemStack(Content.emberJar);
            ((ItemEmberJar) Content.emberJar).addEmber(j, ember, false);
            p.inventory.mainInventory[8] = j;
            return j;
        }

        double jarEmber(ItemStack j) {
            return ((ItemEmberJar) Content.emberJar).getEmber(j);
        }

        EntityIronGolem golem(double x, double y, double z) {
            EntityIronGolem g = new EntityIronGolem(w);
            g.setPosition(x, y, z);
            w.spawnEntityInWorld(g);
            return g;
        }

        void aim(double x, double y, double z) {
            p.setPositionAndRotation(x, y, z, 0, 0); // looking south (+z), level
            p.prevPosX = x;
            p.prevPosY = y;
            p.prevPosZ = z;
        }

        @Override
        void setUp() throws Exception {
            p = player("EmbersEv");
            p.inventory.clearInventory(null, -1);

            // registries
            String[] ids = { "embers.eldritch_insignia", "embers.intelligent_apparatus", "embers.focal_lens",
                "embers.shifting_scales", "embers.rune_flight_step", "embers.rune_stillness" };
            int ok = 0;
            for (String id : ids) {
                SocketType ty = SocketTypes.get(id);
                if (ty != null && ty.kind == (id.contains("rune") ? SocketKind.RUNE : SocketKind.AUGMENT)) ok++;
            }
            check(ok == 6, "the four EV augments and two titanium runes are registered (" + ok + ")");
            check(
                ItemAugment.CRAFTED_TIERS >= 5 && ItemRune.maxTier >= 4 && ItemSocketFrame.CRAFTED.contains(4),
                "augments reach EV, runes titanium, and the tier-4 Socket Frame is listed");
            ItemStack rune = ItemRuneStencil
                .runeOf(new ItemStack(Content.runeStencil, 1, EvContent.stencilFlightStep), 4);
            check(
                rune != null && rune.getItem() == EvContent.runeFlightStep && rune.getItemDamage() == 4,
                "the Flight Step stencil cuts an EV rune");
            // the EV assembler recipes
            Item[] augs = { Content.superheater, Content.blastingCore, Content.casterOrb, Content.resonatingBell,
                Content.windingGears, Content.rocketBooster, EvContent.eldritchInsignia, EvContent.intelligentApparatus,
                EvContent.focalLens, EvContent.shiftingScales, Content.socketFrame };
            int found = 0;
            for (Item a : augs) {
                boolean has = false;
                for (GTRecipe gr : RecipeMaps.assemblerRecipes.getAllRecipes()) {
                    if (gr.mOutputs == null) continue;
                    for (ItemStack o : gr.mOutputs)
                        if (o != null && o.getItem() == a && o.getItemDamage() == 4) has = true;
                    if (has) break;
                }
                if (has) found++;
                else log("  no EV assembler recipe for " + new ItemStack(a, 1, 4).getDisplayName());
            }
            check(found == augs.length, "an EV assembler recipe for each EV augment and the frame (" + found + ")");

            // Rune Scribe: titanium plates and the Flight Step stencil
            put(x0 - 6, 5, z0 - 6, Content.runeScribe, 0);
            scribe = tile(x0 - 6, 5, z0 - 6, TileRuneScribe.class);
            scribe.addEmber(8000, false);
            scribe.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(400, false);
            ItemStack ti = GTOreDictUnificator.get(OrePrefixes.plate, Materials.Titanium, 2);
            check(ti != null && TileRuneScribe.tierOf(ti) == 4, "a GT titanium plate makes an EV rune");
            scribe.setInventorySlotContents(TileRuneScribe.PLATE, ti);
            scribe.setInventorySlotContents(
                TileRuneScribe.STENCIL,
                new ItemStack(Content.runeStencil, 1, EvContent.stencilFlightStep));
            scribe.wake();

            ItemStack host = host(new ItemStack(Items.diamond_sword), 1);
            double power = com.valier.magic.socket.SocketPower.power(4, 1, 3); // an EV augment in a diamond host

            // Eldritch Insignia: three spiders around the player are pushed away
            aim(x0 + 0.5, 5, z0 + 0.5);
            List<EntitySpider> spiders = new ArrayList<>();
            double[][] around = { { 3, 0 }, { -3, 0 }, { 0, 3 } };
            for (double[] a : around) {
                EntitySpider s = new EntitySpider(w);
                s.setPosition(x0 + 0.5 + a[0], 5, z0 + 0.5 + a[1]);
                w.spawnEntityInWorld(s);
                spiders.add(s);
            }
            int before = EvContent.INSIGNIA.repelled;
            EvContent.INSIGNIA.tick(p, host, true, power);
            boolean away = true;
            for (EntitySpider s : spiders) away &= s.motionX * (s.posX - p.posX) + s.motionZ * (s.posZ - p.posZ) > 0;
            check(
                EvContent.INSIGNIA.repelled - before == 3 && away,
                "the Eldritch Insignia pushed three spiders away (radius "
                    + String.format("%.1f", EvEffects.EldritchInsignia.radius(power))
                    + ")");
            for (int i = 0; i < 12; i++) {
                EntitySpider s = new EntitySpider(w);
                s.setPosition(x0 + 0.5 + (i % 4) - 1.5, 5, z0 + 0.5 + (i / 4) - 1);
                w.spawnEntityInWorld(s);
                spiders.add(s);
            }
            before = EvContent.INSIGNIA.repelled;
            EvContent.INSIGNIA.tick(p, host, true, power);
            check(
                EvContent.INSIGNIA.repelled - before == EvConfig.insigniaMobs,
                "with 15 near it pushes only " + EvConfig.insigniaMobs + " a second");
            long t0 = System.nanoTime();
            for (int i = 0; i < 100; i++) EvContent.INSIGNIA.tick(p, host, true, power);
            double us = (System.nanoTime() - t0) / 1000.0 / 100.0;
            check(
                us < 300,
                "PERF an Eldritch Insignia second with 15 monsters near costs " + String.format("%.1f", us) + " us");

            // Intelligent Apparatus: a block and a kill with it in hand give more Xp
            ItemStack pick = host(new ItemStack(Items.diamond_pickaxe), 1);
            SocketHosts.raiseSocket(pick, 4);
            boolean in = SocketHosts.insert(pick, new ItemStack(EvContent.intelligentApparatus, 1, 4));
            p.inventory.mainInventory[0] = pick;
            p.inventory.currentItem = 0;
            BlockEvent.BreakEvent be = new BlockEvent.BreakEvent(x0, 4, z0, w, Blocks.stone, 0, p);
            be.setExpToDrop(10);
            EvEvents.INSTANCE.onBreak(be);
            int xp = be.getExpToDrop();
            int kill = EvEvents.killBonus(p, spiders.get(0));
            @SuppressWarnings("unchecked")
            List<EntityXPOrb> orbs = w.getEntitiesWithinAABB(
                EntityXPOrb.class,
                AxisAlignedBB.getBoundingBox(x0 - 8, 0, z0 - 8, x0 + 8, 30, z0 + 8));
            check(
                in && xp > 10 && kill > 0 && !orbs.isEmpty(),
                "the Intelligent Apparatus: a block's 10 Xp became " + xp + ", a spider gave " + kill + " more");
            p.inventory.mainInventory[0] = new ItemStack(Items.diamond_pickaxe);
            BlockEvent.BreakEvent be2 = new BlockEvent.BreakEvent(x0, 4, z0, w, Blocks.stone, 0, p);
            be2.setExpToDrop(10);
            EvEvents.INSTANCE.onBreak(be2);
            check(be2.getExpToDrop() == 10, "and nothing without it");
            p.inventory.mainInventory[0] = null;
            for (EntitySpider s : spiders) s.setDead();

            // Focal Lens: a beam at a golem 6 blocks ahead, for jar ember
            aim(x0 + 0.5, 5, z0 - 6.5);
            EntityIronGolem g1 = golem(x0 + 0.5, 5, z0 + 0.5);
            ItemStack j = jar(1000);
            float hp = g1.getHealth();
            int hits = EvContent.FOCAL.hits;
            EvContent.FOCAL.use(p, host, power);
            check(
                EvContent.FOCAL.hits == hits + 1 && g1.getHealth() < hp
                    && Math.abs(jarEmber(j) - (1000 - EvConfig.focalEmber)) < 1e-6,
                "the Focal Lens beam hit a golem 7 blocks away for " + (hp - g1.getHealth())
                    + ", "
                    + Math.round(EvConfig.focalEmber)
                    + " ember");
            g1.setDead();

            // Shifting Scales
            double max = EvEffects.ShiftingScales.max(power);
            EvContent.SCALES.reset(p); // the fake player outlives a run
            float hit = (float) (max * 0.6); // two hits overflow the shield by 0.2 x max
            float d1 = EvContent.SCALES.defend(p, host, DamageSource.generic, hit, power);
            float d2 = EvContent.SCALES.defend(p, host, DamageSource.generic, hit, power);
            check(
                d1 == 0 && Math.abs(d2 - (2 * hit - max)) < 1e-3,
                "Shifting Scales took the first " + String.format("%.1f", max) + " damage");
            long now = w.getTotalWorldTime();
            EvContent.SCALES.recharge(p, power, now);
            double s0 = EvContent.SCALES.shield(p);
            EvContent.SCALES.recharge(p, power, now + 100);
            check(s0 < 1e-6 && EvContent.SCALES.shield(p) > 0, "and grow back four seconds after the last hit");

            // Rune of Flight Step
            check(
                EvContent.FLIGHT.defend(p, host, DamageSource.fall, 10, power) == 0
                    && EvContent.FLIGHT.defend(p, host, DamageSource.generic, 10, power) == 10,
                "Flight Step: no fall damage, other damage as usual");
            p.onGround = false;
            p.fallDistance = 4;
            int steps = EvContent.FLIGHT.steps;
            EvContent.FLIGHT.tick(p, host, true, power);
            boolean stepped = EvContent.FLIGHT.steps == steps + 1 && p.motionY > 0 && p.fallDistance == 0;
            p.fallDistance = 4;
            EvContent.FLIGHT.tick(p, host, true, power);
            check(
                stepped && EvContent.FLIGHT.steps == steps + 1,
                "an air step lifts a falling player, then waits " + EvConfig.flightCooldown + " ticks");
            p.fallDistance = 0;
            p.motionY = 0;
            p.onGround = true;

            // Rune of Stillness
            net.minecraft.entity.ai.attributes.IAttributeInstance kb = p
                .getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.knockbackResistance);
            EvContent.STILLNESS.tick(p, host, true, power);
            p.getFoodStats()
                .addExhaustion(2f);
            float ex0 = EvEffects.Stillness.exhaustion(p.getFoodStats());
            EvContent.STILLNESS.tick(p, host, true, power);
            float ex1 = EvEffects.Stillness.exhaustion(p.getFoodStats());
            check(
                kb.getModifier(EvEffects.Stillness.MODIFIER) != null && kb.getAttributeValue() > 0,
                "Stillness: standing still gives knockback resistance (" + kb.getAttributeValue() + ")");
            if (ex0 >= 0) check(ex1 < ex0, "and cuts hunger (" + ex0 + " -> " + ex1 + ")");
            else log("NOTE FoodStats has no exhaustion field here: the hunger cut is not checked");
            aim(x0 + 2.5, 5, z0 - 6.5);
            EvContent.STILLNESS.tick(p, host, true, power);
            check(kb.getModifier(EvEffects.Stillness.MODIFIER) == null, "moving takes it off");
            EvContent.STILLNESS.tick(p, host, true, power);
            EvContent.STILLNESS.tick(p, host, true, power);
            boolean on = kb.getModifier(EvEffects.Stillness.MODIFIER) != null;
            EvEvents.expire(w.getTotalWorldTime() + 100);
            check(
                on && kb.getModifier(EvEffects.Stillness.MODIFIER) == null,
                "and it comes off when no tick renews it (the rune taken off)");

            // Ashen armour
            ItemStack cloak = new ItemStack(EvContent.ashenCloak), legs = new ItemStack(EvContent.ashenLeggings),
                boots = new ItemStack(EvContent.ashenBoots);
            check(
                SocketHosts.isHostItem(cloak) && SocketHosts.hostTier(cloak) == 4
                    && SocketHosts.isHostItem(boots)
                    && SocketHosts.hostTier(legs) == 4,
                "each Ashen piece is a socket host of tier 4");
            p.inventory.armorInventory[0] = boots;
            p.inventory.armorInventory[1] = legs;
            p.inventory.armorInventory[2] = cloak;
            boolean set = EvEvents.fireImmune(p, DamageSource.inFire) && EvEvents.fireImmune(p, DamageSource.lava)
                && !EvEvents.fireImmune(p, DamageSource.generic);
            boolean cancelled = MinecraftForge.EVENT_BUS.post(new LivingAttackEvent(p, DamageSource.lava, 4));
            p.setFire(5);
            p.ticksExisted = Math.floorMod(10 - p.getEntityId(), 20);
            EvEvents.INSTANCE.playerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, p));
            boolean out = !p.isBurning();
            check(set && cancelled && out, "the full Ashen set: fire and lava can't hurt you, and you don't burn");
            p.inventory.armorInventory[0] = null;
            check(!EvEvents.fireImmune(p, DamageSource.inFire), "two pieces aren't enough");
            p.inventory.armorInventory[1] = null;
            p.inventory.armorInventory[2] = null;

            // Blazing Ray, with a Focal Lens socketed
            ItemBlazingRay rayItem = (ItemBlazingRay) EvContent.blazingRay;
            ItemStack ray = new ItemStack(EvContent.blazingRay);
            check(SocketHosts.isHostItem(ray) && SocketHosts.hostTier(ray) == 4, "the Blazing Ray is a host of tier 4");
            double plain = ItemBlazingRay.range(ray);
            host(ray, 1);
            SocketHosts.raiseSocket(ray, 4);
            SocketHosts.insert(ray, new ItemStack(EvContent.focalLens, 1, 4));
            check(
                Math.abs(plain - EvConfig.rayRange) < 1e-6 && ItemBlazingRay.range(ray) > plain,
                "a socketed Focal Lens lengthens its beam (" + Math.round(plain)
                    + " -> "
                    + Math.round(ItemBlazingRay.range(ray))
                    + " blocks)");
            p.inventory.mainInventory[0] = ray;
            p.inventory.currentItem = 0;
            aim(x0 + 0.5, 5, z0 - 6.5);
            EntityIronGolem g2 = golem(x0 + 0.5, 5, z0 + 2.5);
            j = jar(1000);
            hp = g2.getHealth();
            boolean fired = rayItem.fire(p, ray);
            boolean again = rayItem.fire(p, ray);
            check(
                fired && !again && g2.getHealth() < hp && Math.abs(jarEmber(j) - (1000 - EvConfig.rayEmber)) < 1e-6,
                "the Blazing Ray hit a golem 9 blocks away for " + (hp - g2.getHealth())
                    + " and "
                    + Math.round(EvConfig.rayEmber)
                    + " ember, then cooled down");
            g2.setDead();

            // Cinder Staff: three golems in one blast
            ItemCinderStaff staffItem = (ItemCinderStaff) EvContent.cinderStaff;
            ItemStack staff = new ItemStack(EvContent.cinderStaff);
            p.inventory.mainInventory[0] = staff;
            EntityIronGolem[] gs = { golem(x0 + 0.5, 5, z0 + 3.5), golem(x0 - 1.5, 5, z0 + 3.5),
                golem(x0 + 2.5, 5, z0 + 3.5) };
            j = jar(1000);
            int blastHits = staffItem.hits;
            boolean thrown = staffItem.blast(p, staff, 1.0);
            int hurt = 0;
            for (EntityIronGolem g : gs) if (g.getHealth() < g.getMaxHealth()) hurt++;
            check(
                thrown && hurt == 3
                    && staffItem.hits - blastHits == 3
                    && Math.abs(jarEmber(j) - (1000 - EvConfig.staffEmber)) < 1e-6,
                "a full Cinder Staff blast hit " + hurt + " golems for " + Math.round(EvConfig.staffEmber) + " ember");
            check(!staffItem.blast(p, staff, 0.1), "a short charge throws nothing");
            for (EntityIronGolem g : gs) g.setDead();
            p.inventory.clearInventory(null, -1);
        }

        @Override
        void step(int t) {
            if (t != 40) return;
            ItemStack rune = scribe.getStackInSlot(TileRuneScribe.OUT);
            check(
                rune != null && rune.getItem() == EvContent.runeFlightStep && rune.getItemDamage() == 4,
                "the Rune Scribe cut an EV Rune of Flight Step from titanium");
            done();
        }
    }
}
