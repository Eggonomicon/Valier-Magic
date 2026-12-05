package com.valier.magic.embers.test;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.block.BlockEmberDial;
import com.valier.magic.embers.entity.EntityAncientGolem;
import com.valier.magic.embers.entity.EntityEmberPacket;
import com.valier.magic.embers.item.ItemTinkerHammer;
import com.valier.magic.embers.recipe.EmberValues;
import com.valier.magic.embers.recipe.MeltingRecipes;
import com.valier.magic.embers.recipe.MixingRecipes;
import com.valier.magic.embers.recipe.StampingRecipes;
import com.valier.magic.embers.tile.TileActivatorBottom;
import com.valier.magic.embers.tile.TileActivatorTop;
import com.valier.magic.embers.tile.TileBin;
import com.valier.magic.embers.tile.TileBore;
import com.valier.magic.embers.tile.TileCopperCell;
import com.valier.magic.embers.tile.TileEmitter;
import com.valier.magic.embers.tile.TileMelterBottom;
import com.valier.magic.embers.tile.TileMelterTop;
import com.valier.magic.embers.tile.TileMixerBottom;
import com.valier.magic.embers.tile.TileMixerTop;
import com.valier.magic.embers.tile.TileReceiver;
import com.valier.magic.embers.tile.TileStampBase;
import com.valier.magic.embers.tile.TileStamper;
import com.valier.magic.embers.world.SmallRuinFeature;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;
import com.valier.magic.worldgen.Feature;
import com.valier.magic.worldgen.StructurePlacer;
import com.valier.magic.worldgen.StructureRecords;

import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;

/**
 * Valier Embers self-test steps, run with {@code /vmagic selftest embers.*} on a test server started with
 * {@code -Dvaliermagic.selftest=true}. Each builds in its own chunk of x 700..760, z 600..660.
 */
public final class EmbersSelfTests {

    private EmbersSelfTests() {}

    public static void register() {
        SelfTests.register("embers.items", Items_::new);
        SelfTests.register("embers.bore", Bore::new);
        SelfTests.register("embers.activator", Activator::new);
        SelfTests.register("embers.transfer", Transfer::new);
        SelfTests.register("embers.melter", Melter::new);
        SelfTests.register("embers.stamper", Stamper::new);
        SelfTests.register("embers.mixer", Mixer::new);
        SelfTests.register("embers.dial", Dial::new);
        SelfTests.register("embers.chain", Chain::new);
        SelfTests.register("embers.ruins", Ruins::new);
        SelfTests.register("embers.golem", Golem::new);
        EmbersIntegrationTests.register();
        EmbersAugmentTests.register();
        EmbersBridgeTests.register();
        EmbersHybridTests.register();
        EmbersMvTests.register();
        EmbersWailaTests.register();
        EmbersHvTests.register();
    }

    static Fluid molten(String metal) {
        return MeltingRecipes.fluidOf(metal);
    }

    static ItemStack gt(OrePrefixes p, Materials m) {
        return GTOreDictUnificator.get(p, m, 1);
    }

    // ------------------------------------------------------------------------------------------------ embers.items
    static final class Items_ extends EmbersStep {

        Items_() {
            super(700, 600);
        }

        @Override
        void setUp() {
            Item[] items = { Content.dustEmber, Content.shardEmber, Content.crystalEmber, Content.blendCaminite,
                Content.brickCaminite, Content.plateCaminite, Content.plateCaminiteRaw, Content.brickArchaic,
                Content.ancientMotiveCore, Content.tinkerHammer, Content.codex, Content.emberDetector, Content.stampBar,
                Content.stampPlate, Content.stampFlat };
            boolean all = true;
            for (Item i : items) all &= i != null && Item.itemRegistry.getNameForObject(i) != null;
            check(all, items.length + " items registered");
            Block[] machines = { Content.emberBore, Content.activator, Content.emitter, Content.receiver,
                Content.copperCell, Content.emberDial, Content.melter, Content.stamper, Content.stampBase, Content.bin,
                Content.mixer, Content.mechCore };
            boolean crafted = true, assembled = true;
            StringBuilder missing = new StringBuilder();
            for (Block b : machines) {
                Item it = Item.getItemFromBlock(b);
                boolean c = false, a = false;
                for (Object o : CraftingManager.getInstance()
                    .getRecipeList()) {
                    ItemStack out = ((IRecipe) o).getRecipeOutput();
                    if (out != null && out.getItem() == it) c = true;
                }
                for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
                    if (r.mOutputs != null && r.mOutputs.length > 0
                        && r.mOutputs[0] != null
                        && r.mOutputs[0].getItem() == it) a = true;
                }
                if (!c) missing.append(" craft:")
                    .append(b.getUnlocalizedName());
                if (!a && b != Content.emberDial && b != Content.bin) missing.append(" asm:")
                    .append(b.getUnlocalizedName());
                crafted &= c;
                assembled &= a || b == Content.emberDial || b == Content.bin;
            }
            check(crafted, "every machine has a crafting recipe" + missing);
            check(assembled, "every big machine has an LV assembler recipe");
            ItemStack brick = FurnaceRecipes.smelting()
                .getSmeltingResult(new ItemStack(Content.blendCaminite));
            check(
                brick != null && brick.getItem() == Content.brickCaminite,
                "caminite blend smelts into a caminite brick");
            check(
                EmberValues.get(new ItemStack(Content.shardEmber)) == 400
                    && EmberValues.get(new ItemStack(Content.crystalEmber)) == 2400,
                "shard 400, crystal 2400 ember");

            check(
                molten("Copper") != null && molten("Gold") != null && molten("Tin") != null && molten("Iron") != null,
                "the Melter knows GregTech's molten copper, gold, tin and iron");
            FluidStack ingot = MeltingRecipes.get(gt(OrePrefixes.ingot, Materials.Copper));
            check(
                ingot != null && ingot.getFluid() == molten("Copper") && ingot.amount == 144,
                "copper ingot -> 144 mB molten copper (" + ingot + ")");
            FluidStack nug = MeltingRecipes.get(gt(OrePrefixes.nugget, Materials.Copper));
            check(nug != null && nug.amount == 16, "copper nugget -> 16 mB");
            List<ItemStack> ores = OreDictionary.getOres("oreCopper");
            int okOres = 0;
            for (ItemStack o : ores) {
                FluidStack f = MeltingRecipes.get(o);
                if (f != null && f.amount == 288) okOres++;
            }
            check(
                !ores.isEmpty() && okOres == ores.size(),
                "every oreCopper item (" + ores.size() + " stone variants) -> 288 mB");
            check(
                MeltingRecipes.get(gt(OrePrefixes.ingot, Materials.Aluminium)) == null
                    && MeltingRecipes.get(gt(OrePrefixes.dust, Materials.Aluminium)) == null,
                "aluminium is refused (GTNH needs the blast furnace)");
            check(MeltingRecipes.get(new ItemStack(Blocks.dirt)) == null, "dirt doesn't melt");

            StampingRecipes.Recipe bar = StampingRecipes
                .find(new ItemStack(Content.stampBar), null, new FluidStack(molten("Copper"), 144));
            check(
                bar != null && bar.fluidAmount == 144
                    && OreDictionary.itemMatches(gt(OrePrefixes.ingot, Materials.Copper), bar.output, false),
                "bar stamp: 144 mB -> GregTech copper ingot");
            check(
                StampingRecipes.find(new ItemStack(Content.stampPlate), null, new FluidStack(molten("Copper"), 144))
                    == null,
                "plate stamp refuses 144 mB");
            StampingRecipes.Recipe plate = StampingRecipes
                .find(new ItemStack(Content.stampPlate), null, new FluidStack(molten("Copper"), 216));
            check(
                plate != null
                    && OreDictionary.itemMatches(gt(OrePrefixes.plate, Materials.Copper), plate.output, false),
                "plate stamp: 216 mB -> GregTech copper plate");
            StampingRecipes.Recipe flat = StampingRecipes
                .find(new ItemStack(Content.stampFlat), new ItemStack(Content.crystalEmber), null);
            check(
                flat != null && flat.output.stackSize == 6 && flat.output.getItem() == Content.shardEmber,
                "flat stamp: crystal -> 6 shards");
            boolean bronze = false, dawn = false;
            for (MixingRecipes.Recipe r : MixingRecipes.all()) {
                if (r.output.getFluid() == molten("Bronze") && r.output.amount == 6) bronze = true;
                if (r.output.getFluid() == molten("Dawnstone")) dawn = true;
            }
            check(bronze, "mixer: bronze at the hand ratio (6 + 2 -> 6)");
            Fluid df = FluidRegistry.getFluid("molten.dawnstone");
            log(
                df == null
                    ? "NOTE molten.dawnstone is not registered yet (the Valier Magic material registrar adds Dawnstone); the Dawnstone recipe waits for it"
                    : "molten.dawnstone exists; Dawnstone mixing " + (dawn ? "is" : "is NOT") + " registered");
            if (df != null) check(dawn, "mixer: Dawnstone recipe registered");
            done();
        }
    }

    // ------------------------------------------------------------------------------------------------ embers.bore
    static final class Bore extends EmbersStep {

        int saveTime, low, high;
        TileBore deep, shallow;

        Bore() {
            super(702, 600);
        }

        @Override
        void setUp() {
            saveTime = EmbersConfig.boreTime;
            EmbersConfig.boreTime = 20;
            EmbersConfig.testDensity = 1f;
            low = 5;
            high = EmbersConfig.boreMaxY + 3;
            check(Content.emberBore.canPlaceBlockAt(w, x0, low, z0), "a bore fits where its 3x3 is free");
            put(x0, low, z0, Content.emberBore, 0);
            BlockEmberBore.placeEdges(w, x0, low, z0);
            put(x0, high, z0 + 4, Content.emberBore, 0);
            BlockEmberBore.placeEdges(w, x0, high, z0 + 4);
            deep = tile(x0, low, z0, TileBore.class);
            shallow = tile(x0, high, z0 + 4, TileBore.class);
            check(deep != null && shallow != null, "bores have their tile entities");
            int edges = 0;
            for (int[] e : BlockEmberBore.EDGES) if (w.getBlock(x0 + e[0], low, z0 + e[1]) == Content.mechEdge) edges++;
            check(edges == 8, "placing a bore puts down its 8 edge blocks");
            w.setBlock(x0 + 2, low, z0, Blocks.stone, 0, 3);
            check(!Content.emberBore.canPlaceBlockAt(w, x0 + 3, low, z0), "no room, no bore");
            w.setBlock(x0 + 2, low, z0, Blocks.air, 0, 3);
            deep.setInventorySlotContents(TileBore.FUEL, new ItemStack(Items.coal, 2));
            shallow.setInventorySlotContents(TileBore.FUEL, new ItemStack(Items.coal, 2));
        }

        @Override
        void step(int t) {
            if (t < 220) return;
            int crystals = 0, shards = 0, grit = 0;
            for (int i = 0; i < 8; i++) {
                ItemStack s = deep.getStackInSlot(i);
                if (s == null) continue;
                if (s.getItem() == Content.crystalEmber) crystals += s.stackSize;
                else if (s.getItem() == Content.shardEmber) shards += s.stackSize;
                else if (s.getItem() == Content.dustEmber) grit += s.stackSize;
            }
            log(
                "deep bore made " + crystals
                    + " crystals, "
                    + shards
                    + " shards, "
                    + grit
                    + " grit in "
                    + t
                    + " ticks ("
                    + deep.digs
                    + " digs)");
            check(
                deep.digs >= 9 && crystals + shards + grit == deep.made,
                "the bore at y " + low + " digs ember every 20 ticks at full density (" + deep.digs + " digs)");
            check(shards > 0, "it makes Ember Shards");
            ItemStack fuel = deep.getStackInSlot(TileBore.FUEL);
            check(fuel != null && fuel.stackSize == 1, "it burnt one coal (1600 burn ticks at 3 a tick)");
            check(
                shallow.digs == 0 && shallow.running,
                "the bore at y " + high + " runs but digs nothing (above y " + EmbersConfig.boreMaxY + ")");
            w.func_147480_a(x0 + 1, low, z0, true); // break an edge
            check(w.getBlock(x0, low, z0) != Content.emberBore, "breaking an edge breaks the bore");
            int left = 0;
            for (int[] e : BlockEmberBore.EDGES) if (w.getBlock(x0 + e[0], low, z0 + e[1]) == Content.mechEdge) left++;
            check(left == 0, "...and all its edges");
            int dropped = 0, bores = 0;
            @SuppressWarnings("unchecked")
            List<EntityItem> items = w.getEntitiesWithinAABB(
                EntityItem.class,
                AxisAlignedBB.getBoundingBox(x0 - 3, low - 2, z0 - 3, x0 + 4, low + 3, z0 + 4));
            for (EntityItem e : items) {
                dropped += e.getEntityItem().stackSize;
                if (e.getEntityItem()
                    .getItem() == Item.getItemFromBlock(Content.emberBore)) bores++;
            }
            check(bores == 1 && dropped >= 1 + deep.made, "it drops itself and its contents (" + dropped + " items)");
            done();
        }

        @Override
        public void cleanup() {
            EmbersConfig.boreTime = saveTime;
            EmbersConfig.testDensity = -1;
            super.cleanup();
        }
    }

    // ------------------------------------------------------------------------------------------------ embers.activator
    static final class Activator extends EmbersStep {

        TileActivatorBottom bottom;
        TileActivatorTop top;
        int phase;

        Activator() {
            super(704, 600);
        }

        @Override
        void setUp() {
            put(x0, 5, z0, Content.activator, 0);
            put(x0, 6, z0, Content.activator, 1);
            bottom = tile(x0, 5, z0, TileActivatorBottom.class);
            top = tile(x0, 6, z0, TileActivatorTop.class);
            check(bottom != null && top != null, "activator bottom and top tile entities");
            check(!bottom.isItemValidForSlot(0, new ItemStack(Content.dustEmber)), "Ember Grit isn't activator fuel");
            bottom.setInventorySlotContents(0, new ItemStack(Content.crystalEmber));
        }

        @Override
        void step(int t) {
            switch (phase) {
                case 0 -> {
                    if (t < EmbersConfig.activatorTime + 5) return;
                    check(
                        top.getEmber() == 2400 && bottom.getStackInSlot(0) == null,
                        "one crystal -> 2400 ember (" + top.getEmber() + ")");
                    bottom.setInventorySlotContents(0, new ItemStack(Content.shardEmber, 2));
                    phase = 1;
                }
                case 1 -> {
                    if (t < 3 * EmbersConfig.activatorTime + 15) return;
                    check(top.getEmber() == 3200, "two shards -> +800 (" + top.getEmber() + ")");
                    top.removeEmber(top.getEmber(), false);
                    top.addEmber(EmbersConfig.activatorCapacity - 100, false);
                    bottom.setInventorySlotContents(0, new ItemStack(Content.crystalEmber));
                    phase = 2;
                }
                case 2 -> {
                    if (t < 4 * EmbersConfig.activatorTime + 30) return;
                    check(
                        bottom.getStackInSlot(0) != null && top.getEmber() == EmbersConfig.activatorCapacity - 100,
                        "a crystal waits while the top has no room for it");
                    done();
                }
                default -> done();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ embers.transfer
    /**
     * 1.7.2: an item's client half of a click on a block, run on this (server) world flagged as a client for the
     * call: true if it passes the click on (onItemUseFirst false, so its packet leaves) and then takes it (onItemUse
     * true, so no use-item packet follows).
     */
    static boolean clientHalf(net.minecraft.item.Item item, ItemStack s, FakePlayer p, int x, int y, int z) {
        net.minecraft.world.World w = p.worldObj;
        boolean was = w.isRemote;
        w.isRemote = true;
        try {
            return !item.onItemUseFirst(s, p, w, x, y, z, 1, 0.5f, 0.5f, 0.5f)
                && item.onItemUse(s, p, w, x, y, z, 1, 0.5f, 0.5f, 0.5f);
        } finally {
            w.isRemote = was;
        }
    }

    /**
     * 1.7.2: every Valier Magic item with its own onItemUseFirst, clicked client-side on these blocks: the ones that
     * return true there (which ends a player's click before it reaches the server).
     */
    static List<String> clickEaters(FakePlayer p, int[][] blocks) {
        List<String> out = new java.util.ArrayList<>();
        net.minecraft.world.World w = p.worldObj;
        for (Object o : net.minecraft.item.Item.itemRegistry) {
            net.minecraft.item.Item item = (net.minecraft.item.Item) o;
            if (!item.getClass()
                .getName()
                .startsWith("com.valier.magic")) continue;
            try {
                if (item.getClass()
                    .getMethod(
                        "onItemUseFirst",
                        ItemStack.class,
                        net.minecraft.entity.player.EntityPlayer.class,
                        net.minecraft.world.World.class,
                        int.class,
                        int.class,
                        int.class,
                        int.class,
                        float.class,
                        float.class,
                        float.class)
                    .getDeclaringClass() == net.minecraft.item.Item.class) continue;
            } catch (NoSuchMethodException e) {
                continue;
            }
            ItemStack s = new ItemStack(item);
            boolean was = w.isRemote;
            w.isRemote = true;
            try {
                for (int[] b : blocks) if (item.onItemUseFirst(s, p, w, b[0], b[1], b[2], 1, 0.5f, 0.5f, 0.5f)) {
                    out.add(item.getUnlocalizedName());
                    break;
                }
            } catch (RuntimeException e) {
                // an item that can't take this stack client-side here: not a click eater
            } finally {
                w.isRemote = was;
            }
        }
        return out;
    }

    static final class Transfer extends EmbersStep {

        TileCopperCell a, b;
        TileEmitter em;
        TileReceiver rec;
        double startA;
        int stopAt, burstsAtStop;

        Transfer() {
            super(706, 600);
        }

        @Override
        void setUp() {
            put(x0 - 5, 5, z0, Content.copperCell, 0);
            put(x0 - 5, 6, z0, Content.emitter, 1); // on top of cell A, pointing up
            put(x0 + 5, 5, z0, Content.copperCell, 0);
            put(x0 + 5, 6, z0, Content.receiver, 1); // on top of cell B
            a = tile(x0 - 5, 5, z0, TileCopperCell.class);
            b = tile(x0 + 5, 5, z0, TileCopperCell.class);
            em = tile(x0 - 5, 6, z0, TileEmitter.class);
            rec = tile(x0 + 5, 6, z0, TileReceiver.class);
            a.addEmber(5000, false);
            startA = a.getEmber();
            FakePlayer p = player("EmbersHammer");
            ItemStack hammer = new ItemStack(Content.tinkerHammer);
            ItemTinkerHammer h = (ItemTinkerHammer) Content.tinkerHammer;
            // 1.7.2: the click as a player makes it. Its client half must pass it on: returning true there ended the
            // click before its packet left (the live bug, where the hammer never linked anything). Its server half
            // goes through ItemInWorldManager, with the interact event, as a real click does.
            check(
                clientHalf(h, hammer, p, x0 + 5, 6, z0) && clientHalf(h, hammer, p, x0 - 5, 6, z0),
                "the hammer's client half passes a click on a receptor or emitter on to the server, then takes it");
            p.inventory.setInventorySlotContents(p.inventory.currentItem, hammer);
            boolean r1 = p.theItemInWorldManager
                .activateBlockOrUseItem(p, w, hammer, x0 + 5, 6, z0, 1, 0.5f, 0.5f, 0.5f);
            boolean r2 = p.theItemInWorldManager
                .activateBlockOrUseItem(p, w, hammer, x0 - 5, 6, z0, 1, 0.5f, 0.5f, 0.5f);
            p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
            check(
                r1 && r2 && em.hasTarget && em.tx == x0 + 5 && em.ty == 6 && em.tz == z0,
                "a player's click with the Tinker's Hammer (receptor, then emitter) links them");
            List<String> eaters = clickEaters(
                p,
                new int[][] { { x0 + 5, 6, z0 }, { x0 - 5, 6, z0 }, { x0 - 5, 5, z0 } });
            check(
                eaters.isEmpty(),
                "no Valier Magic item ends a block click on the client, so every click reaches the server"
                    + (eaters.isEmpty() ? "" : ": " + eaters));
            put(x0 - 6, 6, z0, Blocks.redstone_block, 0);
        }

        @Override
        void step(int t) {
            if (t == 60) {
                // the emitter may have just fired its whole store, so look at what left the cell
                double pulled = startA - a.getEmber();
                check(pulled > 0, "the emitter pulls ember from the cell behind it (" + pulled + " so far)");
            }
            if (t == 300) {
                check(rec.caught >= 5, "the receptor caught bursts (" + rec.caught + ", " + rec.received + " ember)");
                check(b.getEmber() > 0, "the receptor pushed ember into the cell it sits on (" + b.getEmber() + ")");
                double inFlight = 0;
                @SuppressWarnings("unchecked")
                List<EntityEmberPacket> ps = w.getEntitiesWithinAABB(
                    EntityEmberPacket.class,
                    AxisAlignedBB.getBoundingBox(x0 - 8, 0, z0 - 8, x0 + 8, 60, z0 + 8));
                for (EntityEmberPacket p : ps) inFlight += p.value;
                double total = a.getEmber() + em.getEmber() + inFlight + rec.getEmber() + b.getEmber();
                check(
                    Math.abs(total - startA) < 0.001,
                    String.format("no ember lost or made: %.1f -> %.1f", startA, total));
                w.setBlock(x0 - 6, 6, z0, Blocks.air, 0, 3);
                stopAt = t;
                burstsAtStop = em.bursts;
            }
            if (stopAt > 0 && t == stopAt + 60) {
                check(em.bursts == burstsAtStop, "no bursts without a redstone signal");
                done();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ embers.melter
    static final class Melter extends EmbersStep {

        TileMelterBottom bottom;
        TileMelterTop top;
        int phase;

        Melter() {
            super(708, 600);
        }

        @Override
        public int timeoutTicks() {
            return 1200;
        }

        @Override
        void setUp() {
            put(x0, 5, z0, Content.melter, 0);
            put(x0, 6, z0, Content.melter, 1);
            bottom = tile(x0, 5, z0, TileMelterBottom.class);
            top = tile(x0, 6, z0, TileMelterTop.class);
            bottom.addEmber(8000, false);
            List<ItemStack> ores = OreDictionary.getOres("oreCopper");
            ItemStack ore = ores.get(ores.size() > 1 ? 1 : 0)
                .copy(); // not the plain stone one, where there is a choice
            ore.stackSize = 1;
            log("melting " + ore.getDisplayName());
            check(top.insert(ore, new int[] { 0 }, false) == null, "the top takes a GregTech copper ore");
            check(
                top.insert(gt(OrePrefixes.ingot, Materials.Aluminium), new int[] { 0 }, true) != null,
                "...but not aluminium");
        }

        @Override
        void step(int t) {
            switch (phase) {
                case 0 -> {
                    if (t < EmbersConfig.melterTime + 5) return;
                    FluidStack f = top.tank.getFluid();
                    check(
                        f != null && f.getFluid() == molten("Copper") && f.amount == 288,
                        "ore -> 288 mB GregTech molten copper (" + (f == null ? "none"
                            : f.amount + " mB "
                                + f.getFluid()
                                    .getName())
                            + ")");
                    check(
                        Math.abs(bottom.getEmber() - (8000 - EmbersConfig.melterEmberPerTick * EmbersConfig.melterTime))
                            < 0.001,
                        "it used " + EmbersConfig.melterEmberPerTick * EmbersConfig.melterTime
                            + " ember ("
                            + (8000 - bottom.getEmber())
                            + ")");
                    check(top.getStackInSlot(0) == null && bottom.melted == 1, "the ore is gone");
                    top.insert(gt(OrePrefixes.ingot, Materials.Copper), new int[] { 0 }, false);
                    phase = 1;
                }
                case 1 -> {
                    if (t < 2 * EmbersConfig.melterTime + 15) return;
                    check(top.tank.getFluidAmount() == 432, "an ingot adds 144 mB (" + top.tank.getFluidAmount() + ")");
                    FluidStack d = top.drain(ForgeDirection.UP, 1000, true);
                    check(
                        d != null && d.amount == 432 && top.tank.getFluidAmount() == 0,
                        "pipes can drain it from the top");
                    check(
                        top.fill(ForgeDirection.UP, new FluidStack(FluidRegistry.WATER, 100), true) == 0,
                        "nothing can be piped in");
                    EntityItem drop = new EntityItem(w, x0 + 0.5, 7.2, z0 + 0.5, gt(OrePrefixes.ingot, Materials.Tin));
                    drop.motionX = drop.motionY = drop.motionZ = 0; // no random toss off the 1-block top
                    w.spawnEntityInWorld(drop);
                    phase = 2;
                }
                case 2 -> {
                    if (t < 2 * EmbersConfig.melterTime + 60) return;
                    ItemStack in = top.getStackInSlot(0);
                    check(
                        in != null && OreDictionary.itemMatches(gt(OrePrefixes.ingot, Materials.Tin), in, false)
                            || top.tank.getFluidAmount() > 0,
                        "an ingot dropped onto the melter goes in");
                    done();
                }
                default -> done();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ embers.stamper
    static final class Stamper extends EmbersStep {

        TileStamper st;
        TileStampBase base;
        TileBin bin;
        int phase;

        Stamper() {
            super(710, 600);
        }

        @Override
        public int timeoutTicks() {
            return 1400;
        }

        @Override
        void setUp() {
            put(x0, 6, z0, Content.bin, 0);
            put(x0, 7, z0, Content.stampBase, 0);
            put(x0, 9, z0, Content.stamper, 0); // facing down
            put(x0, 10, z0, Blocks.stone, 0);
            st = tile(x0, 9, z0, TileStamper.class);
            base = tile(x0, 7, z0, TileStampBase.class);
            bin = tile(x0, 6, z0, TileBin.class);
            check(st != null && base != null && bin != null, "stamper, stamp base and bin");
            check(
                st.insert(new ItemStack(Items.iron_ingot), new int[] { 0 }, true) != null,
                "the stamper only takes stamps");
            st.setInventorySlotContents(0, new ItemStack(Content.stampBar));
            st.addEmber(8000, false);
            check(
                base.fill(ForgeDirection.UP, new FluidStack(molten("Copper"), 432), true) == 432,
                "the stamp base takes 432 mB molten copper by pipe");
        }

        int count(Materials m, OrePrefixes p) {
            ItemStack s = bin.getStackInSlot(0);
            return s != null && OreDictionary.itemMatches(gt(p, m), s, false) ? s.stackSize : 0;
        }

        @Override
        void step(int t) {
            switch (phase) {
                case 0 -> {
                    if (st.stamped < 3 && t < 400) return;
                    check(
                        count(Materials.Copper, OrePrefixes.ingot) == 3 && base.tank.getFluidAmount() == 0,
                        "bar stamp: 432 mB -> 3 GregTech copper ingots in the bin (" + bin.getStackInSlot(0) + ")");
                    check(
                        Math.abs(st.getEmber() - (8000 - 3 * EmbersConfig.stamperEmber)) < 0.001,
                        "each stamp used " + EmbersConfig.stamperEmber + " ember");
                    bin.setInventorySlotContents(0, null);
                    st.setInventorySlotContents(0, new ItemStack(Content.stampPlate));
                    base.fill(ForgeDirection.UP, new FluidStack(molten("Copper"), 500), true);
                    phase = 1;
                }
                case 1 -> {
                    if (st.stamped < 5 && t < 900) return;
                    if (t < 1000 && st.powered) return;
                    check(
                        count(Materials.Copper, OrePrefixes.plate) == 2 && base.tank.getFluidAmount() == 500 - 2 * 216,
                        "plate stamp: 500 mB -> 2 GregTech copper plates, 68 mB left (" + bin.getStackInSlot(0)
                            + ", "
                            + base.tank.getFluidAmount()
                            + " mB)");
                    bin.setInventorySlotContents(0, null);
                    base.drain(ForgeDirection.UP, 1000, true);
                    st.setInventorySlotContents(0, new ItemStack(Content.stampFlat));
                    base.setInventorySlotContents(0, new ItemStack(Content.crystalEmber));
                    phase = 2;
                }
                case 2 -> {
                    if (st.stamped < 6 && t < 1300) return;
                    ItemStack s = bin.getStackInSlot(0);
                    check(
                        s != null && s.getItem() == Content.shardEmber
                            && s.stackSize == 6
                            && base.getStackInSlot(0) == null,
                        "flat stamp: crystal -> 6 shards (" + s + ")");
                    done();
                }
                default -> done();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ embers.mixer
    static final class Mixer extends EmbersStep {

        TileMixerBottom bottom;
        TileMixerTop top;
        int phase;

        Mixer() {
            super(712, 600);
        }

        @Override
        void setUp() {
            put(x0, 5, z0, Content.mixer, 0);
            put(x0, 6, z0, Content.mixer, 1);
            bottom = tile(x0, 5, z0, TileMixerBottom.class);
            top = tile(x0, 6, z0, TileMixerTop.class);
            top.addEmber(8000, false);
            check(
                bottom.fill(ForgeDirection.NORTH, new FluidStack(molten("Copper"), 600), true) == 600,
                "north tank takes 600 mB copper");
            check(
                bottom.fill(ForgeDirection.SOUTH, new FluidStack(molten("Tin"), 200), true) == 200,
                "south tank takes 200 mB tin");
            check(
                bottom.fill(ForgeDirection.NORTH, new FluidStack(molten("Tin"), 100), true) == 0,
                "a side's tank won't take a second fluid");
        }

        @Override
        void step(int t) {
            switch (phase) {
                case 0 -> {
                    if (t < 120) return;
                    FluidStack out = top.tank.getFluid();
                    check(
                        out != null && out.getFluid() == molten("Bronze") && out.amount == 600,
                        "600 copper + 200 tin -> 600 bronze, the hand-mixing ratio ("
                            + (out == null ? "none" : out.amount)
                            + ")");
                    check(
                        bottom.tanks[0].getFluidAmount() == 0 && bottom.tanks[1].getFluidAmount() == 0,
                        "the inputs are used up");
                    check(
                        Math.abs(top.getEmber() - (8000 - 100 * EmbersConfig.mixerEmberPerTick)) < 0.001,
                        "100 units used " + 100 * EmbersConfig.mixerEmberPerTick + " ember");
                    Fluid dawn = molten("Dawnstone");
                    if (dawn == null) {
                        log(
                            "NOTE Dawnstone mixing not tested: molten.dawnstone isn't registered yet (Valier Magic materials)");
                        done();
                        return;
                    }
                    top.tank.setFluid(null);
                    bottom.fill(ForgeDirection.WEST, new FluidStack(molten("Copper"), 400), true);
                    bottom.fill(ForgeDirection.EAST, new FluidStack(molten("Gold"), 400), true);
                    phase = 1;
                }
                case 1 -> {
                    if (t < 260) return;
                    FluidStack out = top.tank.getFluid();
                    check(
                        out != null && out.getFluid() == molten("Dawnstone") && out.amount == 800,
                        "400 copper + 400 gold -> 800 Dawnstone");
                    done();
                }
                default -> done();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ embers.dial
    static final class Dial extends EmbersStep {

        Dial() {
            super(714, 600);
        }

        @Override
        void setUp() {
            put(x0, 5, z0, Content.copperCell, 0);
            put(x0 + 1, 5, z0, Content.emberDial, 5); // on the cell's east face
            TileCopperCell c = tile(x0, 5, z0, TileCopperCell.class);
            check(BlockEmberDial.target(w, x0 + 1, 5, z0) == c, "the dial reads the cell behind it");
            check(Content.emberDial.getComparatorInputOverride(w, x0 + 1, 5, z0, 5) == 0, "empty cell: comparator 0");
            c.addEmber(12000, false);
            check(Content.emberDial.getComparatorInputOverride(w, x0 + 1, 5, z0, 5) == 8, "half full: comparator 8");
            c.addEmber(12000, false);
            check(Content.emberDial.getComparatorInputOverride(w, x0 + 1, 5, z0, 5) == 15, "full: comparator 15");
            done();
        }
    }

    // ------------------------------------------------------------------------------------------------ embers.chain
    /** Bore -> (hopper) -> Activator -> Emitter -> Receptor -> Melter -> (pipe) -> Stamp Base -> Stamper -> Bin. */
    static final class Chain extends EmbersStep {

        TileBore bore;
        TileActivatorBottom act;
        TileReceiver rec;
        TileMelterBottom melt;
        TileMelterTop meltTop;
        TileStampBase base;
        TileStamper st;
        TileBin bin;
        int saveTime;

        Chain() {
            super(716, 600);
        }

        @Override
        public int timeoutTicks() {
            return 2400;
        }

        @Override
        void setUp() {
            saveTime = EmbersConfig.boreTime;
            EmbersConfig.boreTime = 10;
            EmbersConfig.testDensity = 1f;
            put(x0 - 5, 5, z0 - 4, Content.emberBore, 0);
            BlockEmberBore.placeEdges(w, x0 - 5, 5, z0 - 4);
            bore = tile(x0 - 5, 5, z0 - 4, TileBore.class);
            bore.setInventorySlotContents(TileBore.FUEL, new ItemStack(Items.coal, 8));
            put(x0 - 5, 5, z0, Content.activator, 0);
            put(x0 - 5, 6, z0, Content.activator, 1);
            act = tile(x0 - 5, 5, z0, TileActivatorBottom.class);
            put(x0 - 4, 6, z0, Content.emitter, 5); // on the activator top's east face
            put(x0 - 4, 7, z0, Blocks.redstone_block, 0);
            put(x0 + 4, 5, z0, Content.melter, 0);
            put(x0 + 4, 6, z0, Content.melter, 1);
            put(x0 + 3, 5, z0, Content.receiver, 4); // on the melter bottom's west face
            melt = tile(x0 + 4, 5, z0, TileMelterBottom.class);
            meltTop = tile(x0 + 4, 6, z0, TileMelterTop.class);
            rec = tile(x0 + 3, 5, z0, TileReceiver.class);
            tile(x0 - 4, 6, z0, TileEmitter.class).setTarget(x0 + 3, 5, z0);
            ItemStack ore = OreDictionary.getOres("oreCopper")
                .get(0)
                .copy();
            ore.stackSize = 2;
            meltTop.setInventorySlotContents(0, ore);
            put(x0 + 4, 6, z0 + 4, Content.bin, 0);
            put(x0 + 4, 7, z0 + 4, Content.stampBase, 0);
            put(x0 + 4, 9, z0 + 4, Content.stamper, 0);
            base = tile(x0 + 4, 7, z0 + 4, TileStampBase.class);
            st = tile(x0 + 4, 9, z0 + 4, TileStamper.class);
            bin = tile(x0 + 4, 6, z0 + 4, TileBin.class);
            st.setInventorySlotContents(0, new ItemStack(Content.stampPlate));
            st.addEmber(2000, false);
        }

        @Override
        void step(int t) {
            // hopper: bore output -> activator (shards and crystals)
            for (int i = 0; i < 8; i++) {
                ItemStack s = bore.getStackInSlot(i);
                if (s != null && EmberValues.get(s) > 0 && act.getStackInSlot(0) == null) {
                    act.setInventorySlotContents(0, s.copy());
                    bore.setInventorySlotContents(i, null);
                }
            }
            // pipe: melter top -> stamp base
            FluidStack d = meltTop.drain(ForgeDirection.UP, 50, false);
            if (d != null) base.fill(
                ForgeDirection.UP,
                meltTop.drain(ForgeDirection.UP, base.fill(ForgeDirection.UP, d, false), true),
                true);
            ItemStack out = bin.getStackInSlot(0);
            boolean plates = out != null
                && OreDictionary.itemMatches(gt(OrePrefixes.plate, Materials.Copper), out, false)
                && out.stackSize >= 2;
            if (!plates && t < 2300) return;
            log(
                String.format(
                    "chain after %d ticks: bore %d digs, activator burnt %d, receptor got %.0f ember, melter melted %d, stamper %d, bin %s",
                    t,
                    bore.digs,
                    act.burnt,
                    rec.received,
                    melt.melted,
                    st.stamped,
                    out));
            check(bore.digs > 0 && act.burnt > 0, "the bore's ember was burnt in the activator");
            check(rec.received > 0, "ember flew from the activator's emitter to the melter's receptor");
            check(melt.melted == 2, "the melter melted both ores with that ember");
            check(plates, "and the stamper made 2 copper plates from 576 mB (" + out + ")");
            done();
        }

        @Override
        public void cleanup() {
            EmbersConfig.boreTime = saveTime;
            EmbersConfig.testDensity = -1;
            super.cleanup();
        }
    }

    // ------------------------------------------------------------------------------------------------ embers.ruins
    static final class Ruins extends EmbersStep {

        int bx, by = 10, bz;
        static final String FEATURE = "embers.small_ruin_test";

        Ruins() {
            super(720, 600);
        }

        @Override
        void setUp() {
            // a block of stone with a cave beside the site
            TestArea.fill(w, x0 - 8, 4, z0 - 8, x0 + 7, 24, z0 + 7, Blocks.stone, 0);
            TestArea.fill(w, x0 + 4, 11, z0 - 1, x0 + 6, 13, z0 + 1, Blocks.air, 0);
            bx = x0 - 3;
            bz = z0 - 3;
            StructureRecords.get(w)
                .forget(FEATURE, cx, cz);
            check(
                com.valier.magic.worldgen.Features.get(SmallRuinFeature.ID) != null,
                "Small Ruin feature registered as " + SmallRuinFeature.ID);
            // a torch (player block) within the margin: rejected
            w.setBlock(bx - 2, by + 2, bz + 3, Blocks.torch, 0, 2);
            Feature.Result r = StructurePlacer.place(
                w,
                FEATURE,
                cx,
                cz,
                bx,
                by,
                bz,
                bx + 6,
                by + 5,
                bz + 6,
                true,
                ww -> SmallRuinFeature.build(ww, bx, by, bz));
            check(
                r == Feature.Result.REJECTED && w.getBlock(bx + 3, by + 5, bz + 3) != Content.archaicLight,
                "a torch beside the site stops the ruin");
            w.setBlock(bx - 2, by + 2, bz + 3, Blocks.stone, 0, 2);
            StructureRecords.get(w)
                .forget(FEATURE, cx, cz);
            r = StructurePlacer.place(
                w,
                FEATURE,
                cx,
                cz,
                bx,
                by,
                bz,
                bx + 6,
                by + 5,
                bz + 6,
                true,
                ww -> SmallRuinFeature.build(ww, bx, by, bz));
            check(r == Feature.Result.PLACED, "on clean stone the ruin is placed");
            int archaic = 0;
            for (int x = bx; x <= bx + 6; x++) for (int y = by; y <= by + 5; y++)
                for (int z = bz; z <= bz + 6; z++) if (w.getBlock(x, y, z) == Content.archaicBricks) archaic++;
            check(archaic == 76, "76 archaic bricks, as in Embers' layout (" + archaic + ")");
            check(w.getBlock(bx + 3, by + 5, bz + 3) == Content.archaicLight, "an archaic light on top");
            check(
                w.getBlock(bx + 3, by + 1, bz + 3) == Blocks.air && w.getBlock(bx + 3, by, bz + 3) == Content.ashenTile,
                "an open chamber over an ashen floor");
            @SuppressWarnings("unchecked")
            List<EntityAncientGolem> golems = w.getEntitiesWithinAABB(
                EntityAncientGolem.class,
                AxisAlignedBB.getBoundingBox(bx, by, bz, bx + 7, by + 6, bz + 7));
            check(golems.size() == 1, "one Ancient Golem guards it");
            check(
                StructurePlacer.place(
                    w,
                    FEATURE,
                    cx,
                    cz,
                    bx,
                    by,
                    bz,
                    bx + 6,
                    by + 5,
                    bz + 6,
                    true,
                    ww -> SmallRuinFeature.build(ww, bx, by, bz)) == Feature.Result.NOTHING,
                "never twice");
            // the real feature never loads chunks while looking for a site
            int before = TestArea.loadedChunks(w), candidates = 0;
            SmallRuinFeature f = new SmallRuinFeature();
            for (int x = 0; x < 64; x++) for (int z = 0; z < 64; z++) if (StructurePlacer.isCandidate(
                w,
                SmallRuinFeature.ID,
                1000 + x,
                1000 + z,
                EmbersConfig.ruinRegion,
                1,
                EmbersConfig.ruinChance)) candidates++;
            check(
                candidates >= 10 && candidates <= 36,
                "about one candidate per 8x8 chunks at chance 0.35: " + candidates
                    + " in 64x64 chunks (expect 22 +- 4)");
            Feature.Result fr = f.generate(w, cx + 1, cz, new java.util.Random(1), true);
            check(
                TestArea.loadedChunks(w) == before && fr != Feature.Result.PLACED,
                "the feature itself, on flat land, places nothing and loads nothing (" + fr + ")");
            // real GTNH terrain, 8x8 chunks far from the test areas (generated here if new): how often a candidate
            // chunk finds a site. Valier's own world placed no ruin in 6,825 old chunks with the old one-height search.
            if (w.getWorldInfo()
                .getTerrainType() == net.minecraft.world.WorldType.FLAT) {
                log(
                    "a flat world has no caves: the real-terrain site count needs a generated world (it ran on "
                        + "RWG2_CONTINENTS, Valier's type, on 29 Nov)");
                done();
                return;
            }
            // load (or generate) them for real: a plain getChunkFromChunkCoords hands back an empty stand-in here
            for (int x = -1; x <= 8; x++)
                for (int z = -1; z <= 8; z++) w.theChunkProviderServer.loadChunk(SAMPLE + x, SAMPLE + z);
            int found = 0, foundOld = 0, byCave = 0;
            for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) {
                int[] site = SmallRuinFeature.findSite(w, SAMPLE + x, SAMPLE + z, new java.util.Random(x * 31L + z));
                if (site != null) {
                    found++;
                    if (site[3] == 1) byCave++;
                }
                if (oneHeightSite(w, SAMPLE + x, SAMPLE + z, new java.util.Random(x * 31L + z))) foundOld++;
            }
            // what the ground there is made of, from y 8 to 12 below the surface: stone, air (caves), other
            long stone = 0, air = 0, other = 0, noHeightMap = 0;
            java.util.Map<String, Integer> kinds = new java.util.TreeMap<>();
            for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) {
                net.minecraft.world.chunk.Chunk ch = w.getChunkFromChunkCoords(SAMPLE + x, SAMPLE + z);
                for (int lx = 0; lx < 16; lx += 3) for (int lz = 0; lz < 16; lz += 3) {
                    if (ch.getHeightValue(lx, lz) <= 0) noHeightMap++;
                    int hi = Math.min(SmallRuinFeature.surface(ch, lx, lz) - 12, 60);
                    for (int y = 8; y < hi; y++) {
                        int bx2 = ((SAMPLE + x) << 4) + lx, bz2 = ((SAMPLE + z) << 4) + lz;
                        net.minecraft.block.Block b = w.getBlock(bx2, y, bz2);
                        if (b.getMaterial() == net.minecraft.block.material.Material.air) air++;
                        else if (SmallRuinFeature.isStone(w, bx2, y, bz2)) stone++;
                        else {
                            other++;
                            String n = net.minecraft.block.Block.blockRegistry.getNameForObject(b);
                            kinds.merge(n, 1, Integer::sum);
                        }
                    }
                }
            }
            log(
                "real terrain (" + w.getWorldInfo()
                    .getTerrainType()
                    .getWorldTypeName()
                    + "), columns without a height map "
                    + noHeightMap
                    + "; underground (y 8 to surface-12, every 3rd column): stone "
                    + stone
                    + ", air "
                    + air
                    + ", other "
                    + other
                    + " "
                    + kinds);
            log(
                "real terrain, blocks the natural list calls unnatural: "
                    + com.valier.magic.test.TestArea.unnatural(w, SAMPLE, SAMPLE, 8, 1, 120));
            check(
                found >= 32 && found > foundOld,
                "in real terrain most candidate chunks find a site: " + found
                    + " of 64, "
                    + byCave
                    + " of them beside a cave (the old cave-only, one-height search: "
                    + foundOld
                    + ")");
            done();
        }

        /** Chunk x and z of the real-terrain sample (6,400 blocks out). */
        static final int SAMPLE = 400;

        /** Version 1's search, for comparison: one random height per try. */
        static boolean oneHeightSite(net.minecraft.world.World w, int cx, int cz, java.util.Random rand) {
            for (int attempt = 0; attempt < 12; attempt++) {
                int x = (cx << 4) + 3 + rand.nextInt(10), z = (cz << 4) + 3 + rand.nextInt(10);
                int top = w.getChunkFromChunkCoords(cx, cz)
                    .getHeightValue(x & 15, z & 15);
                if (top < 20) continue;
                int y = 8 + rand.nextInt(Math.max(1, Math.min(top - 12, 60) - 8));
                if (SmallRuinFeature.isStone(w, x, y, z) && SmallRuinFeature.nearCave(w, x, y, z)) return true;
            }
            return false;
        }

        @Override
        public void cleanup() {
            StructureRecords.get(w)
                .forget(FEATURE, cx, cz);
            super.cleanup();
        }
    }

    // ------------------------------------------------------------------------------------------------ embers.golem
    static final class Golem extends EmbersStep {

        Golem() {
            super(722, 600);
        }

        @Override
        void setUp() {
            EntityAncientGolem g = new EntityAncientGolem(w);
            g.setLocationAndAngles(x0 + 0.5, 4, z0 + 0.5, 0, 0);
            w.spawnEntityInWorld(g);
            check(
                g.getMaxHealth() == 40 && g.getEntityAttribute(SharedMonsterAttributes.attackDamage)
                    .getBaseValue() == 6
                    && g.getEntityAttribute(SharedMonsterAttributes.knockbackResistance)
                        .getBaseValue() == 1
                    && g.isImmuneToFire(),
                "golem: 40 health, 6 attack, no knockback, fireproof");
            FakePlayer p = player("GolemSlayer");
            g.attackEntityFrom(DamageSource.causePlayerDamage(p), 1000f);
            check(g.isDead || g.getHealth() <= 0, "it dies");
        }

        @Override
        void step(int t) {
            if (t < 30) return;
            int bricks = 0, cores = 0;
            @SuppressWarnings("unchecked")
            List<EntityItem> items = w.getEntitiesWithinAABB(
                EntityItem.class,
                AxisAlignedBB.getBoundingBox(x0 - 4, 0, z0 - 4, x0 + 5, 12, z0 + 5));
            for (EntityItem e : items) {
                if (e.getEntityItem()
                    .getItem() == Content.brickArchaic) bricks += e.getEntityItem().stackSize;
                if (e.getEntityItem()
                    .getItem() == Content.ancientMotiveCore) cores += e.getEntityItem().stackSize;
            }
            check(bricks >= 4 && bricks <= 11, "it drops 4-11 Archaic Bricks (" + bricks + ")");
            check(cores == 1, "and one Ancient Motive Core");
            done();
        }
    }
}
