package com.valier.magic.embers.zpm;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.oredict.OreDictionary;

import com.mojang.authlib.GameProfile;
import com.valier.magic.compat.ValierTweaks;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.confluence.BlockAstralForge;
import com.valier.magic.embers.confluence.ConfluenceTier;
import com.valier.magic.embers.confluence.TileAstralForge;
import com.valier.magic.embers.confluence.TileCelestialSocketingAltar;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.ev.ItemAspectAsh;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolStats;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.embers.forged.TraitEffects;
import com.valier.magic.embers.hybrid.ItemRune;
import com.valier.magic.embers.hybrid.ItemRuneStencil;
import com.valier.magic.embers.hybrid.ItemSocketFrame;
import com.valier.magic.embers.hybrid.TileDawnstoneAnvil;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.embers.hybrid.TileSocketingTable;
import com.valier.magic.embers.item.ItemEmberJar;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketPower;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;

/**
 * The ZPM age's self-tests (the Embers test area, chunks 772..780 x 610..620).
 * <ul>
 * <li>{@code embers.zpm.matrix} (chunk 772, 610): the Ember Infusion Matrix builds its edges; a batch of four steel
 * pickaxe heads (of five) takes a ZPM Rune of Storm as a level-8 trait for one rune, exactly its ash (8 lead, 8
 * silver) and 4 x 21,475 ember, and a Valier item pipe takes the heads out; a second Matrix infuses a cored forged
 * pickaxe's ember core with Dawnstone's kindling (level 3); refusals (a stick, an uncored tool, a part already holding
 * the trait, too little ash); the level cap; NBT; WAILA lines; an idle Matrix sleeps; a perf line for its planning
 * (which reads its accelerators).</li>
 * <li>{@code embers.zpm.gear} (chunk 774, 610): the naquadah runes, stencils, Rune Scribe plate and registries; the
 * ZPM assembler recipes (frame, every augment to ZPM, Matrix, ember core); the Astral Forge forges two Starlit
 * Capacitors for their ember and starlight; the Rune Scribe cuts a ZPM Rune of Storm from naquadah (its store now holds
 * that); the tier-7 frame raises a socket to ZPM at the Celestial Socketing Altar; Storm arcs to one other monster for
 * jar ember, is capped and waits its cooldown, with a perf line; Stillwater gives air, lifts the under-water digging
 * slowdowns (worn) and slows sinking; the ember core goes into a forged pickaxe at the Dawnstone Anvil (used up,
 * nothing comes back) and swaps (the old one does), its trait at full strength, the host tier unchanged; Nova alloy
 * as a forged material and the Nova trait's ember-fed edge.</li>
 * </ul>
 */
final class ZpmTests {

    private ZpmTests() {}

    static void register() {
        SelfTests.register("embers.zpm.matrix", Matrix::new);
        SelfTests.register("embers.zpm.gear", Gear::new);
    }

    static final UUID OWNER = UUID.fromString("00000000-0000-4000-8000-0000000e5e47");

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

    /** A ZPM-age forged pickaxe of steel parts, with an ember core of {@code core} if not null. */
    static ItemStack pick(String core) {
        ItemStack t = ForgedTools.make(ToolParts.HEAD_PICKAXE, "Steel", "Steel", "Steel");
        if (t != null && core != null) ForgedTools.swap(t, ToolParts.make(ToolParts.CORE, core));
        return t;
    }

    /** Base: builds in its own chunk of the Embers test area, keeps it loaded, clears it at the end. */
    abstract static class Step extends SelfTestStep {

        WorldServer w;
        final int cx, cz;
        int x0, z0;
        final List<int[]> placed = new ArrayList<>();

        Step(int chunkX, int chunkZ) {
            cx = chunkX;
            cz = chunkZ;
        }

        @Override
        public final void begin() throws Exception {
            w = TestArea.overworld();
            TestArea.keepLoaded(w, cx - 2, cz - 2, cx + 2, cz + 2);
            x0 = (cx << 4) + 8;
            z0 = (cz << 4) + 8;
            TestArea.clear(w, x0 - 8, 4, z0 - 8, x0 + 7, 40, z0 + 7);
            setUp();
        }

        abstract void setUp() throws Exception;

        @Override
        public void tick(int t) throws Exception {
            TestArea.keepLoaded(w, cx - 2, cz - 2, cx + 2, cz + 2);
            step(t);
        }

        void step(int t) throws Exception {}

        void put(int x, int y, int z, Block b, int meta) {
            w.setBlock(x, y, z, b, meta, 3);
            placed.add(new int[] { x, y, z });
        }

        /** A Matrix with its edges; returns its tile entity. */
        TileInfusionMatrix matrix(int x, int y, int z) {
            put(x, y, z, ZpmContent.infusionMatrix, 0);
            BlockInfusionMatrix.placeEdges(w, x, y, z);
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) placed.add(new int[] { x + dx, y, z + dz });
            return tile(x, y, z, TileInfusionMatrix.class);
        }

        @SuppressWarnings("unchecked")
        <T extends TileEntity> T tile(int x, int y, int z, Class<T> c) {
            TileEntity te = w.getTileEntity(x, y, z);
            return c.isInstance(te) ? (T) te : null;
        }

        FakePlayer player(String name) {
            FakePlayer p = FakePlayerFactory
                .get(w, new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), "[" + name + "]"));
            if (p.playerNetServerHandler == null) new net.minecraft.network.NetHandlerPlayServer(
                net.minecraft.server.MinecraftServer.getServer(),
                new net.minecraft.network.NetworkManager(false),
                p);
            return p;
        }

        /** A host that takes heat, tempered {@code levels} times. */
        static ItemStack host(ItemStack s, int levels) {
            SocketHosts.enableHeat(s);
            for (int lv = 0; lv < levels; lv++) {
                SocketHosts.addHeat(s, SocketHosts.heatToTemper(lv));
                SocketHosts.temper(s);
            }
            return s;
        }

        @Override
        public void cleanup() {
            if (w == null) return;
            for (int[] p : placed) {
                TileEntity te = w.getTileEntity(p[0], p[1], p[2]);
                if (te instanceof IInventory inv)
                    for (int i = 0; i < inv.getSizeInventory(); i++) inv.setInventorySlotContents(i, null);
            }
            TestArea.fill(w, x0 - 8, 4, z0 - 8, x0 + 7, 40, z0 + 7, Blocks.air, 0);
            TestArea.killEntities(w, x0 - 8, 0, z0 - 8, x0 + 7, 60, z0 + 7);
        }
    }

    // ------------------------------------------------------------------------------------------------ the Matrix
    static final class Matrix extends Step {

        TileInfusionMatrix a, b, idle;
        IInventory chest;
        ItemStack cored;
        boolean kindling;
        double expected;

        Matrix() {
            super(772, 610);
        }

        @Override
        public int timeoutTicks() {
            return ZpmConfig.matrixTime + 200;
        }

        @Override
        void setUp() throws Exception {
            check(
                InfusionRecipes.all()
                    .size() >= 1 && ZpmRecipes.infusions
                        == InfusionRecipes.all()
                            .size(),
                "the Matrix knows " + ZpmRecipes.infusions + " infusions (runes and the material plates in this pack)");

            // Matrix A: five steel pickaxe heads, a ZPM Rune of Storm, 10 lead and 8 silver ash, a pipe below
            a = matrix(x0 - 4, 6, z0 - 4);
            int edges = 0;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++)
                if (w.getBlock(x0 - 4 + dx, 6, z0 - 4 + dz) == ZpmContent.infusionEdge) edges++;
            check(edges == 8 && a != null, "the Ember Infusion Matrix builds its 8 edge blocks");
            ItemStack heads = ToolParts.make(ToolParts.HEAD_PICKAXE, "Steel");
            heads.stackSize = 5;
            check(a.isItemValidForSlot(TileInfusionMatrix.HOST, heads), "it takes forged parts as hosts");
            check(
                !a.isItemValidForSlot(TileInfusionMatrix.CATALYST, new ItemStack(Items.stick))
                    && !a.isItemValidForSlot(TileInfusionMatrix.HOST, new ItemStack(Items.diamond_pickaxe))
                    && !a.isItemValidForSlot(TileInfusionMatrix.HOST, pick(null)),
                "a stick is no catalyst; a diamond pickaxe and a forged tool without an ember core are no hosts");
            a.setInventorySlotContents(TileInfusionMatrix.HOST, heads);
            a.setInventorySlotContents(TileInfusionMatrix.CATALYST, new ItemStack(ZpmContent.runeStorm, 1, 7));
            a.setInventorySlotContents(
                TileInfusionMatrix.ASH0,
                new ItemStack(EvContent.aspectAsh, 10, ItemAspectAsh.LEAD));
            a.setInventorySlotContents(
                TileInfusionMatrix.ASH1,
                new ItemStack(EvContent.aspectAsh, 3, ItemAspectAsh.SILVER));
            TileInfusionMatrix.Plan small = a.plan();
            check(
                small != null && small.count == 1,
                "with 3 silver ash (2 an item) it would infuse only one head (" + (small == null ? 0 : small.count)
                    + ")");
            a.setInventorySlotContents(
                TileInfusionMatrix.ASH1,
                new ItemStack(EvContent.aspectAsh, 8, ItemAspectAsh.SILVER));
            TileInfusionMatrix.Plan pl = a.plan();
            check(
                pl != null && pl.count == ZpmConfig.matrixParallel
                    && pl.level == Math.min(8, ZpmConfig.matrixMaxLevel)
                    && "embers.rune_storm".equals(pl.trait),
                "a ZPM Rune of Storm: a batch of " + (pl == null ? 0 : pl.count)
                    + " heads with Storm at level "
                    + (pl == null ? 0 : pl.level));
            expected = pl == null ? 0 : pl.ember;
            a.addEmber(ZpmConfig.matrixCapacity, false);
            if (ValierTweaks.loaded()) {
                TileEntity pipe = ValierTweaks.pipe(w, x0 - 4, 5, z0 - 4, false, 0, OWNER);
                placed.add(new int[] { x0 - 4, 5, z0 - 4 });
                put(x0 - 4, 4, z0 - 4, Blocks.chest, 0);
                chest = (IInventory) w.getTileEntity(x0 - 4, 4, z0 - 4);
                check(
                    ValierTweaks.face(pipe, ForgeDirection.UP, "EXTRACT", null, 0)
                        && ValierTweaks.face(pipe, ForgeDirection.DOWN, "INSERT", null, 0),
                    "a Valier item pipe joins the Matrix (Pull, from below) and a chest");
            } else log("NOTE Valier Tweaks isn't loaded: the pipe on the Matrix is not tested");
            a.wake();

            // refusals and the cap, without the world
            ItemStack has = ToolTraits.with(ToolParts.make(ToolParts.HEAD_AXE, "Steel"), "embers.rune_storm", 8);
            check(
                has != null && TileInfusionMatrix.infused(has, "embers.rune_storm", 8) == null
                    && TileInfusionMatrix.infused(has, "embers.rune_storm", 9) != null,
                "a part already holding Storm at level 8 takes it again only higher");
            ItemStack big = new ItemStack(ZpmContent.runeStorm, 1, 13);
            InfusionRecipes.Infusion ri = InfusionRecipes.find(big);
            check(
                ri != null && ri.levelFor(big) == ZpmConfig.matrixMaxLevel,
                "a UXV rune still infuses at most level " + ZpmConfig.matrixMaxLevel);

            // Matrix B: a cored forged pickaxe with Dawnstone's kindling (or a Rune of Stillwater without Dawnstone)
            b = matrix(x0 + 3, 6, z0 + 3);
            String core = ZpmContent.coreMaterial();
            cored = pick(core);
            check(
                cored != null && ForgedTools.core(cored) != null
                    && b.isItemValidForSlot(TileInfusionMatrix.HOST, cored),
                "a forged pickaxe with an ember core (" + core + ") is a host");
            b.setInventorySlotContents(TileInfusionMatrix.HOST, cored);
            List<ItemStack> dawn = OreDictionary.getOres("plateDawnstone");
            kindling = !dawn.isEmpty() && InfusionRecipes.find(dawn.get(0)) != null;
            if (kindling) {
                ItemStack d = dawn.get(0)
                    .copy();
                d.stackSize = 1;
                b.setInventorySlotContents(TileInfusionMatrix.CATALYST, d);
                b.setInventorySlotContents(
                    TileInfusionMatrix.ASH0,
                    new ItemStack(EvContent.aspectAsh, 2, ItemAspectAsh.COPPER));
                b.setInventorySlotContents(
                    TileInfusionMatrix.ASH1,
                    new ItemStack(EvContent.aspectAsh, 1, ItemAspectAsh.DAWNSTONE));
                check("ash".equals(b.state()), "with 1 Dawnstone ash of 2 it waits for ash");
                b.setInventorySlotContents(
                    TileInfusionMatrix.ASH1,
                    new ItemStack(EvContent.aspectAsh, 2, ItemAspectAsh.DAWNSTONE));
            } else {
                log("NOTE no Dawnstone plate: the cored tool takes a Rune of Stillwater instead");
                b.setInventorySlotContents(TileInfusionMatrix.CATALYST, new ItemStack(ZpmContent.runeStillwater, 1, 7));
                b.setInventorySlotContents(
                    TileInfusionMatrix.ASH0,
                    new ItemStack(EvContent.aspectAsh, 2, ItemAspectAsh.LEAD));
                b.setInventorySlotContents(
                    TileInfusionMatrix.ASH1,
                    new ItemStack(EvContent.aspectAsh, 2, ItemAspectAsh.SILVER));
            }
            check(
                b.state()
                    .isEmpty(),
                "the cored pickaxe can be infused (" + b.state() + ")");
            b.addEmber(ZpmConfig.matrixCapacity, false);
            b.wake();

            // NBT keeps the slots
            NBTTagCompound tag = new NBTTagCompound();
            a.writeToNBT(tag);
            TileInfusionMatrix copy = new TileInfusionMatrix();
            copy.readFromNBT(tag);
            check(
                copy.getStackInSlot(TileInfusionMatrix.HOST) != null
                    && copy.getStackInSlot(TileInfusionMatrix.HOST).stackSize == 5
                    && Math.abs(copy.getEmber() - a.getEmber()) < 1e-6,
                "the Matrix keeps its items and ember through saving");

            // perf: planning a batch (it reads its slots and its accelerators)
            long t0 = System.nanoTime();
            for (int i = 0; i < 2000; i++) {
                a.plan();
                com.valier.magic.embers.tile.Accelerators.time(a, ZpmConfig.matrixTime);
            }
            double us = (System.nanoTime() - t0) / 1000.0 / 2000.0;
            check(
                us < 50,
                "PERF the Matrix plans a batch and reads its accelerators in " + String.format("%.2f", us) + " us");

            // an idle Matrix
            idle = matrix(x0 - 4, 6, z0 + 4);
        }

        @Override
        void step(int t) throws Exception {
            if (t != ZpmConfig.matrixTime + 120) return;
            int out = count(chest, ToolParts.item);
            ItemStack left = a.getStackInSlot(TileInfusionMatrix.OUT);
            if (left != null) out += left.stackSize;
            ItemStack sample = left != null ? left : chest == null ? null : first(chest, ToolParts.item);
            check(
                a.batches == 1 && a.infused == ZpmConfig.matrixParallel && out == ZpmConfig.matrixParallel,
                "the Matrix infused a batch of " + out + " heads");
            check(
                sample != null
                    && ToolTraits.level(sample, "embers.rune_storm") == Math.min(8, ZpmConfig.matrixMaxLevel),
                "with Storm at level 8");
            ItemStack lead = a.getStackInSlot(TileInfusionMatrix.ASH0),
                host = a.getStackInSlot(TileInfusionMatrix.HOST);
            check(
                lead != null && lead.stackSize == 2
                    && a.getStackInSlot(TileInfusionMatrix.ASH1) == null
                    && a.getStackInSlot(TileInfusionMatrix.CATALYST) == null
                    && host != null
                    && host.stackSize == 1,
                "for exactly 8 lead and 8 silver ash and one rune; the fifth head waits for another catalyst");
            check(
                Math.abs(ZpmConfig.matrixCapacity - a.getEmber() - expected) < 1e-3,
                "and " + TileBase.fmt(expected)
                    + " ember ("
                    + TileBase.fmt(ZpmConfig.matrixCapacity - a.getEmber())
                    + ")");
            if (chest != null) check(count(chest, ToolParts.item) >= 1, "the Valier pipe took the heads out");
            ItemStack tool = b.getStackInSlot(TileInfusionMatrix.OUT);
            String trait = kindling ? TraitEffects.KINDLING : "embers.rune_stillwater";
            int want = kindling ? 3 : Math.min(8, ZpmConfig.matrixMaxLevel);
            ToolStats st = tool == null ? null : ForgedTools.stats(tool);
            check(
                b.batches == 1 && tool != null
                    && ToolTraits.level(ForgedTools.core(tool), trait) == want
                    && st != null
                    && st.traits.containsKey(trait),
                "the second Matrix infused the pickaxe's ember core with " + trait + " at level " + want);
            boolean lines = !waila(a).isEmpty() && !waila(b).isEmpty() && !waila(idle).isEmpty();
            check(lines, "WAILA has lines for the working, done and idle Matrix");
            check(!MagicScheduler.INSTANCE.isScheduled(w, idle), "an idle Matrix sleeps");
            check(!MagicScheduler.INSTANCE.isScheduled(w, b), "and so does one whose batch is done");
            done();
        }

        static ItemStack first(IInventory inv, Item item) {
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack s = inv.getStackInSlot(i);
                if (s != null && s.getItem() == item) return s;
            }
            return null;
        }
    }

    // ------------------------------------------------------------------------------------------------ gear
    static final class Gear extends Step {

        FakePlayer p;
        TileAstralForge forge;
        TileRuneScribe scribe;
        TileCelestialSocketingAltar altar;
        boolean forgeTest;
        double forgeLight;
        EntitySpider spider;
        int arcsBefore;

        Gear() {
            super(774, 610);
        }

        @Override
        public int timeoutTicks() {
            return ZpmConfig.starlitTicks + 160;
        }

        ItemStack jar(double ember) {
            ItemStack j = new ItemStack(Content.emberJar);
            ((ItemEmberJar) Content.emberJar).addEmber(j, ember, false);
            p.inventory.mainInventory[8] = j;
            return j;
        }

        double jarEmber() {
            ItemStack j = p.inventory.mainInventory[8];
            return j == null ? 0 : ((ItemEmberJar) Content.emberJar).getEmber(j);
        }

        boolean zpmRecipe(Item item, int damage) {
            for (GTRecipe gr : RecipeMaps.assemblerRecipes.getAllRecipes()) {
                if (gr.mOutputs == null || gr.mEUt < 100000) continue;
                for (ItemStack o : gr.mOutputs)
                    if (o != null && o.getItem() == item && o.getItemDamage() == damage) return true;
            }
            return false;
        }

        @Override
        void setUp() throws Exception {
            p = player("EmbersZpm");
            p.inventory.clearInventory(null, -1);

            // registries
            check(
                ZpmContent.stormType.kind == SocketKind.RUNE && ZpmContent.stillwaterType.kind == SocketKind.RUNE,
                "the Runes of Storm and Stillwater are registered");
            check(
                ItemAugment.CRAFTED_TIERS >= 8 && ItemRune.maxTier >= 7 && ItemSocketFrame.CRAFTED.contains(7),
                "augments reach ZPM, runes naquadah, and the tier-7 Socket Frame is listed");
            ItemStack rs = ItemRuneStencil.runeOf(new ItemStack(Content.runeStencil, 1, ZpmContent.stencilStorm), 7),
                rw = ItemRuneStencil.runeOf(new ItemStack(Content.runeStencil, 1, ZpmContent.stencilStillwater), 7);
            check(
                rs != null && rs.getItem() == ZpmContent.runeStorm
                    && rw != null
                    && rw.getItem() == ZpmContent.runeStillwater
                    && rw.getItemDamage() == 7,
                "the naquadah stencils cut ZPM runes");

            // the ZPM assembler recipes
            int augs = 0, found = 0;
            for (Object o : Item.itemRegistry) if (o instanceof ItemAugment au && au.firstTier <= 6) {
                augs++;
                if (zpmRecipe(au, 7)) found++;
                else log("  no ZPM assembler recipe for " + new ItemStack(au, 1, 7).getDisplayName());
            }
            check(
                augs > 0 && found == augs && ZpmRecipes.augmentRaises == augs,
                "every augment (" + augs + ") is raised to ZPM in a ZPM assembler");
            check(
                zpmRecipe(Content.socketFrame, 7) && zpmRecipe(Item.getItemFromBlock(ZpmContent.infusionMatrix), 0)
                    && (ZpmContent.coreMaterial() == null || zpmRecipe(ZpmContent.emberCore, 0)),
                "ZPM assembler recipes for the tier-7 frame, the Matrix and the ember core");

            // the Astral Forge: starlit parts
            int starlit = 0;
            for (TileAstralForge.Recipe r : TileAstralForge.RECIPES)
                if (r.output.getItem() == ZpmContent.starlitPart) starlit++;
            check(
                starlit == 3 && ZpmRecipes.starlitRecipes == 3,
                "the Astral Forge has the three starlit parts (liquid starlight: " + ZpmRecipes.liquidStarlight + ")");
            put(x0 + 4, 5, z0 + 4, ConfluenceTier.astralForge, 0);
            BlockAstralForge.placeEdges(w, x0 + 4, 5, z0 + 4);
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) placed.add(new int[] { x0 + 4 + dx, 5, z0 + 4 + dz });
            forge = tile(x0 + 4, 5, z0 + 4, TileAstralForge.class);
            List<ItemStack> circuits = OreDictionary.getOres(ZpmRecipes.zpmCircuit()),
                plates = OreDictionary.getOres(ZpmRecipes.nova("plate"));
            forgeTest = !circuits.isEmpty() && !plates.isEmpty() && forge != null;
            if (forgeTest) {
                ItemStack c = circuits.get(0)
                    .copy(),
                    pl = plates.get(0)
                        .copy();
                c.stackSize = 1;
                if (c.getItemDamage() == OreDictionary.WILDCARD_VALUE) c.setItemDamage(0);
                pl.stackSize = 2;
                forge.setInventorySlotContents(TileAstralForge.IN0, c);
                forge.setInventorySlotContents(TileAstralForge.IN1, pl);
                if (ZpmRecipes.liquidStarlight) forge.setInventorySlotContents(
                    TileAstralForge.IN2,
                    new ItemStack(
                        GameRegistry.findItem(com.valier.magic.embers.EmbersModule.DOMAIN, "starlight_bucket")));
                TileAstralForge.Recipe r = forge.recipe();
                check(
                    r != null && r.output.getItem() == ZpmContent.starlitPart
                        && r.output.getItemDamage() == ItemStarlitPart.CAPACITOR,
                    "a ZPM circuit, 2 " + ZpmRecipes.nova("plate") + " and liquid starlight make Starlit Capacitors");
                forgeLight = r == null ? 0 : r.starlight;
                forge.addEmber(ZpmConfig.starlitEmber, false);
                forge.getStarlightStorage(ForgeDirection.UNKNOWN)
                    .addStarlight(forgeLight, false);
                forge.wake();
            } else log("NOTE no ZPM circuit or Nova/naquadah plate: the starlit forge run is not tested");

            // the Rune Scribe cuts a ZPM Rune of Storm from naquadah plates
            put(x0 - 6, 5, z0 - 6, Content.runeScribe, 0);
            scribe = tile(x0 - 6, 5, z0 - 6, TileRuneScribe.class);
            ItemStack naq = GTOreDictUnificator.get(OrePrefixes.plate, Materials.Naquadah, 2);
            check(naq != null && TileRuneScribe.tierOf(naq) == 7, "a GT naquadah plate makes a ZPM rune");
            check(
                scribe.getEmberCapacity() + 1e-6 >= TileRuneScribe.emberCost(7),
                "the Rune Scribe's store holds a ZPM rune's " + TileBase.fmt(TileRuneScribe.emberCost(7)) + " ember");
            scribe.addEmber(TileRuneScribe.emberCost(7), false);
            scribe.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(TileRuneScribe.starlightCost(7), false);
            scribe.setInventorySlotContents(TileRuneScribe.PLATE, naq);
            scribe.setInventorySlotContents(
                TileRuneScribe.STENCIL,
                new ItemStack(Content.runeStencil, 1, ZpmContent.stencilStorm));
            scribe.wake();

            // the tier-7 Socket Frame at the Celestial Socketing Altar
            put(x0, 5, z0 - 6, ConfluenceTier.celestialAltar, 0);
            altar = tile(x0, 5, z0 - 6, TileCelestialSocketingAltar.class);
            altar.setInventorySlotContents(TileSocketingTable.HOST, host(new ItemStack(Items.diamond_pickaxe), 2));
            altar.setInventorySlotContents(TileSocketingTable.PART, new ItemStack(Content.socketFrame, 1, 7));
            altar.addEmber(64000, false);
            altar.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(3200, false);
            altar.wake();

            storm();
            stillwater();
            core();
            nova();
        }

        void storm() {
            ItemStack sword = host(new ItemStack(Items.diamond_sword), 1);
            double power = SocketPower.power(7, 1, 3);
            p.setPosition(x0 + 0.5, 5, z0 + 0.5);
            EntityZombie hit = new EntityZombie(w);
            hit.setPosition(x0 + 2.5, 5, z0 + 0.5);
            w.spawnEntityInWorld(hit);
            spider = new EntitySpider(w);
            spider.setPosition(x0 + 4.5, 5, z0 + 0.5);
            w.spawnEntityInWorld(spider);
            jar(1000);
            float before = spider.getHealth();
            int arcs = ZpmContent.STORM.arcs;
            ZpmContent.STORM.attack(p, sword, hit, 6f, power);
            check(
                ZpmContent.STORM.arcs == arcs + 1 && spider.getHealth() < before
                    && Math.abs(1000 - jarEmber() - ZpmConfig.stormEmber) < 1e-6,
                "a Storm hit arcs to the spider beside the zombie (" + (before - spider.getHealth())
                    + " damage) for "
                    + Math.round(ZpmConfig.stormEmber)
                    + " jar ember");
            ZpmContent.STORM.attack(p, sword, hit, 6f, power);
            check(ZpmContent.STORM.arcs == arcs + 1, "the next hit within the cooldown makes no arc");
            check(
                ZpmEffects.Storm.damage(1e6) <= ZpmConfig.stormMaxDamage
                    && ZpmEffects.Storm.radius(1e6) <= ZpmConfig.stormMaxRadius,
                "an arc is capped at " + ZpmConfig.stormMaxDamage
                    + " damage and "
                    + ZpmConfig.stormMaxRadius
                    + " blocks");
            for (int i = 0; i < 10; i++) {
                EntitySpider s = new EntitySpider(w);
                s.setPosition(x0 + 1.5 + (i % 5), 5, z0 - 1.5 - (i / 5));
                w.spawnEntityInWorld(s);
            }
            long t0 = System.nanoTime();
            for (int i = 0; i < 200; i++) ZpmEffects.Storm.target(w, hit, ZpmEffects.Storm.radius(power));
            double us = (System.nanoTime() - t0) / 1000.0 / 200.0;
            check(
                us < 200,
                "PERF a Storm arc's search with 11 monsters near costs " + String.format("%.1f", us) + " us");
            arcsBefore = ZpmContent.STORM.arcs;
            hit.setDead();
        }

        void stillwater() {
            // a glass basin of water, two deep, the player in it
            int bx = x0 - 3, bz = z0 + 3;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int y = 4; y <= 7; y++) {
                boolean wall = dx != 0 || dz != 0 || y == 4;
                put(bx + dx, y, bz + dz, wall ? Blocks.glass : Blocks.water, 0);
            }
            p.setPosition(bx + 0.5, 5, bz + 0.5);
            p.handleWaterMovement();
            p.onGround = false;
            check(ZpmEffects.Stillwater.underWater(p) && p.isInWater(), "the player is under water");
            ItemStack helm = host(new ItemStack(Items.diamond_helmet), 1);
            SocketHosts.raiseSocket(helm, 7);
            boolean in = SocketHosts.insert(helm, new ItemStack(ZpmContent.runeStillwater, 1, 7));
            p.inventory.armorInventory[3] = helm;
            check(in && ZpmEvents.hasStillwater(p), "a ZPM Rune of Stillwater socketed into a worn helmet");
            p.setAir(40);
            ZpmContent.STILLWATER.tick(p, helm, true, SocketPower.power(7, 1, 3));
            check(p.getAir() == 300, "Stillwater gives breath under water");
            PlayerEvent.BreakSpeed e = new PlayerEvent.BreakSpeed(p, Blocks.stone, 0, 1f, bx, 4, bz);
            ZpmEvents.INSTANCE.breakSpeed(e);
            check(
                Math.abs(e.newSpeed - 25f) < 1e-4,
                "worn, it lifts both under-water digging slowdowns (x" + e.newSpeed + ", swimming, no Aqua Affinity)");
            p.motionY = -0.3;
            check(
                ZpmEvents.slowSink(p) && Math.abs(p.motionY + ZpmConfig.stillwaterSink) < 1e-9,
                "and slows sinking to " + ZpmConfig.stillwaterSink + " a tick");
            p.inventory.armorInventory[3] = null;
            PlayerEvent.BreakSpeed plain = new PlayerEvent.BreakSpeed(p, Blocks.stone, 0, 1f, bx, 4, bz);
            ZpmEvents.INSTANCE.breakSpeed(plain);
            check(Math.abs(plain.newSpeed - 1f) < 1e-6, "without it, nothing changes");
            p.setPosition(x0 + 0.5, 5, z0 + 0.5);
            p.handleWaterMovement();
        }

        void core() {
            String mat = ZpmContent.coreMaterial();
            if (mat == null) {
                log("NOTE no ember core material with tool stats: the ember core is not tested");
                return;
            }
            ItemStack core = ToolParts.make(ToolParts.CORE, mat);
            check(
                ToolParts.kind(core) == ToolParts.CORE && mat.equals(ToolParts.material(core))
                    && ToolTraits.maxTraits(ToolParts.CORE) == 1,
                "an ember core of " + mat + " is a forged part (kind " + ToolParts.CORE + ", one trait slot)");
            put(x0 - 6, 5, z0, Content.dawnstoneAnvil, 0);
            TileDawnstoneAnvil anvil = tile(x0 - 6, 5, z0, TileDawnstoneAnvil.class);
            ItemStack tool = pick(null);
            int hostTier = ForgedTools.stats(tool).hostTier;
            anvil.setInventorySlotContents(TileDawnstoneAnvil.HOST, tool);
            anvil.setInventorySlotContents(TileDawnstoneAnvil.MATERIAL, core);
            p.inventory.mainInventory[0] = new ItemStack(Content.tinkerHammer);
            p.inventory.currentItem = 0;
            boolean struck = anvil.use(p);
            tool = anvil.getStackInSlot(TileDawnstoneAnvil.HOST);
            int back = 0;
            for (ItemStack s : p.inventory.mainInventory) if (ToolParts.isCoreItem(s)) back++;
            check(
                struck && ForgedTools.core(tool) != null
                    && anvil.getStackInSlot(TileDawnstoneAnvil.MATERIAL) == null
                    && back == 0,
                "one strike sets the ember core into a forged pickaxe; it is used up and nothing comes back");
            ToolStats st = ForgedTools.stats(tool);
            check(
                st != null && mat.equals(st.core) && st.hostTier == hostTier,
                "the tool shows its core and keeps host tier " + hostTier);
            // a second core with Storm swaps in: the first comes back
            ItemStack core2 = ToolTraits.with(ToolParts.make(ToolParts.CORE, mat), "embers.rune_storm", 8);
            anvil.setInventorySlotContents(TileDawnstoneAnvil.MATERIAL, core2);
            anvil.use(p);
            tool = anvil.getStackInSlot(TileDawnstoneAnvil.HOST);
            back = 0;
            for (ItemStack s : p.inventory.mainInventory) if (ToolParts.isCoreItem(s)) back++;
            st = ForgedTools.stats(tool);
            double full = ToolTraits.power(8, st.hostTier);
            Double storm = st.traits.get("embers.rune_storm");
            check(
                back == 1 && storm != null && Math.abs(storm - full) < 1e-9,
                "a second core (Storm 8) swaps in, the first comes back; Storm runs at full strength ("
                    + String.format("%.1f", full)
                    + ")");
            if (ZpmContent.NOVA.equals(mat)) {
                Double nova = st.traits.get(ZpmContent.NOVA_TRAIT);
                check(
                    nova != null && Math.abs(nova - 0.5 * ToolTraits.power(8, st.hostTier)) < 1e-9,
                    "a Nova alloy core gives Nova at half strength");
            }
            p.inventory.mainInventory[0] = null;
        }

        void nova() {
            if (ForgedMaterials.known(ZpmContent.NOVA)) {
                ForgedMaterials.Stats s = ForgedMaterials.stats(ZpmContent.NOVA),
                    sun = ForgedMaterials.stats("Sunsteel");
                int sunQuality = sun == null ? 4 : sun.quality;
                int heads = 0;
                for (GTRecipe gr : RecipeMaps.assemblerRecipes.getAllRecipes()) {
                    if (gr.mOutputs == null) continue;
                    for (ItemStack o : gr.mOutputs)
                        if (ToolParts.isPartItem(o) && ToolParts.kind(o) <= ToolParts.HEAD_SWORD // 1.7: not
                                                                                                 // Forgecraft's parts
                            && ZpmContent.NOVA.equals(ToolParts.material(o))) heads++;
                }
                check(
                    s.quality > sunQuality && heads == 4,
                    "Nova alloy is a forged material (quality " + s.quality
                        + ", above Sunsteel's "
                        + sunQuality
                        + ") with 4 ZPM assembler heads");
                boolean has = false;
                for (ForgedMaterials.MaterialTrait mt : ForgedMaterials.traits(ZpmContent.NOVA))
                    has |= ZpmContent.NOVA_TRAIT.equals(mt.id) && mt.level == 8;
                check(has, "Nova alloy parts carry the Nova trait at level 8");
            } else log("NOTE Nova alloy isn't in this build: its forged heads are not tested");
            // the Nova trait itself: faster for jar ember, nothing without
            ItemStack tool = pick(null);
            double power = ToolTraits.power(8, 7);
            jar(100);
            ZpmContent.NOVA_EFFECT.forget(p);
            float fast = ZpmContent.NOVA_EFFECT.breakSpeed(p, tool, Blocks.stone, 0, 10f, power);
            int paid = ZpmContent.NOVA_EFFECT.paid;
            ZpmContent.NOVA_EFFECT.harvest(p, tool, null, power);
            check(
                fast > 10f && fast <= 10f * (1 + ZpmConfig.novaMining) + 1e-4
                    && ZpmContent.NOVA_EFFECT.paid == paid + 1
                    && Math.abs(100 - jarEmber() - ZpmConfig.novaEmber) < 1e-6,
                "Nova: x" + String.format("%.2f", fast / 10f)
                    + " mining (capped), "
                    + Math.round(ZpmConfig.novaEmber)
                    + " jar ember a block");
            p.inventory.mainInventory[8] = null;
            ZpmContent.NOVA_EFFECT.forget(p);
            check(
                ZpmContent.NOVA_EFFECT.breakSpeed(p, tool, Blocks.stone, 0, 10f, power) == 10f,
                "without ember it does nothing");
        }

        @Override
        void step(int t) throws Exception {
            if (t == 20) {
                // no ember now: no arc, even after the cooldown
                p.inventory.mainInventory[8] = null;
                EntityZombie hit = new EntityZombie(w);
                hit.setPosition(spider.posX - 2, spider.posY, spider.posZ);
                w.spawnEntityInWorld(hit);
                ZpmContent.STORM
                    .attack(p, host(new ItemStack(Items.diamond_sword), 1), hit, 6f, SocketPower.power(7, 1, 3));
                check(ZpmContent.STORM.arcs == arcsBefore, "without jar ember Storm makes no arc");
                hit.setDead();
            }
            if (t == 40) {
                ItemStack rune = scribe.getStackInSlot(TileRuneScribe.OUT);
                check(
                    scribe.cut == 1 && rune != null
                        && rune.getItem() == ZpmContent.runeStorm
                        && rune.getItemDamage() == 7,
                    "the Rune Scribe cut a ZPM Rune of Storm from naquadah");
                ItemStack out = altar.getStackInSlot(TileSocketingTable.OUT);
                check(
                    altar.raised == 1 && out != null && SocketHosts.highestSocketTier(out) == 7,
                    "the tier-7 Socket Frame raised a socket to ZPM (socket tier VIII)");
                check(!waila(scribe).isEmpty() && !waila(altar).isEmpty(), "WAILA lines for the scribe and the altar");
            }
            if (t == ZpmConfig.starlitTicks + 100) {
                if (forgeTest) {
                    ItemStack out = forge.getStackInSlot(TileAstralForge.OUT);
                    check(
                        forge.made == 1 && out != null && out.getItem() == ZpmContent.starlitPart && out.stackSize == 2,
                        "the Astral Forge forged two Starlit Capacitors");
                    check(
                        forge.getEmber() < 1e-6 && forge.getStarlight() < 1e-6,
                        "for " + Math.round(ZpmConfig.starlitEmber)
                            + " ember and "
                            + Math.round(forgeLight)
                            + " starlight");
                    check(!waila(forge).isEmpty(), "WAILA lines for the forge");
                }
                done();
            }
        }
    }
}
