package com.valier.magic.embers.iv;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.living.EnderTeleportEvent;

import com.valier.magic.compat.ValierTweaks;
import com.valier.magic.config.MagicConfig;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.confluence.ConfluenceTier;
import com.valier.magic.embers.confluence.TileCelestialSocketingAltar;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.embers.hv.TileEmberSiphon;
import com.valier.magic.embers.hybrid.ItemRune;
import com.valier.magic.embers.hybrid.ItemRuneStencil;
import com.valier.magic.embers.hybrid.ItemSocketFrame;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.embers.hybrid.TileSocketingTable;
import com.valier.magic.embers.item.ItemEmberJar;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketPower;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;
import com.valier.magic.worldgen.Feature;
import com.valier.magic.worldgen.Features;
import com.valier.magic.worldgen.StructureGuard;
import com.valier.magic.worldgen.StructurePlacer;
import com.valier.magic.worldgen.StructureRecords;

import cpw.mods.fml.common.Loader;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.tileentity.IBasicEnergyContainer;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;

/**
 * The IV age's self-tests.
 * <ul>
 * <li>{@code embers.iv.machines} (chunk 752, 612): the Ember Turbine builds its edges, sends IV power into a GregTech
 * IV hull below it for exactly its ember and stays within its amps, powers a Valier Grid Plug of IV, and loses on a
 * round trip; an Archaic Geyser feeds
 * a Geyser Tap at its rate, the tap sends bursts to a second turbine and an Ember Siphon on its side fills a Mantle
 * Jar;
 * the Beam Cannon kills a zombie for its ember, never a fake player, a pig or a named zombie, and changes no block; the
 * Celestial Socketing Altar raises a socket with an Astral (tier-5) frame and a Valier item pipe takes the host out;
 * WAILA lines; idle machines sleep; a perf line for the cannon's targeting scan; breaking an edge takes the turbine
 * apart.</li>
 * <li>{@code embers.iv.gear} (chunk 755, 612): the IV socketables and every IV assembler recipe (the frame, each
 * augment raised to IV); the Rune Scribe cuts an IV Rune of Sight from tungstensteel; the runes called directly (Sight
 * reveals an invisible zombie and gives a fake player no potion; Anchoring stops knockback and teleports but not the
 * player's own pearl, and comes off); the Grandhammer's area strike; Tyrfing pierces a diamond-armoured zombie and not
 * a
 * bare one or a player; the astral trait under the open sky and under a roof, and Astralite heads.</li>
 * <li>{@code embers.iv.geysers} (chunk 758, 612): the feature is registered for the Nether only; candidates per region;
 * a geyser is built on clean netherrack with its ring and strength, never twice; a torch, a chest, a lived-in chunk or
 * a
 * claim nearby stops it; the site search finds a netherrack floor, reads only its own chunk and has a perf line; on
 * flat land the feature places and loads nothing.</li>
 * </ul>
 */
final class IvTests {

    private IvTests() {}

    static void register() {
        SelfTests.register("embers.iv.machines", Machines::new);
        SelfTests.register("embers.iv.gear", Gear::new);
        SelfTests.register("embers.iv.geysers", Geysers::new);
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

    static boolean assembles(Item item, int damage) {
        for (GTRecipe gr : RecipeMaps.assemblerRecipes.getAllRecipes()) {
            if (gr.mOutputs == null) continue;
            for (ItemStack o : gr.mOutputs)
                if (o != null && o.getItem() == item && o.getItemDamage() == damage) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------------ machines
    static final class Machines extends IvStep {

        TileEmberTurbine turbine, turbine2;
        TileEntity hull;
        long hullBefore;
        double turbineStart;
        TileArchaicGeyser geyser;
        TileGeyserTap tap;
        TileEmberSiphon siphon;
        TileBeamCannon cannon;
        EntityZombie zombie, named;
        EntityPig pig;
        FakePlayer bystander;
        int blocksBefore;
        TileCelestialSocketingAltar altar;
        TileEmberTurbine gridTurbine;
        IInventory altarChest;
        final List<TileBase> fresh = new ArrayList<>();

        Machines() {
            super(752, 612);
        }

        @Override
        public int timeoutTicks() {
            return 400;
        }

        int blocks() {
            int n = 0;
            for (int x = x0 + 1; x <= x0 + 7; x++)
                for (int y = 4; y <= 8; y++) for (int z = z0 - 8; z <= z0 - 4; z++) if (!w.isAirBlock(x, y, z)) n++;
            return n;
        }

        @Override
        void setUp() throws Exception {
            FakePlayer p = player("EmbersIv");

            // Ember Turbine over a GregTech IV hull
            put(x0 - 4, 4, z0 - 4, Blocks.stone, 0);
            ItemList.Hull_IV.get(1)
                .tryPlaceItemIntoWorld(p, w, x0 - 4, 4, z0 - 4, 1, 0.5f, 1f, 0.5f);
            hull = w.getTileEntity(x0 - 4, 5, z0 - 4);
            placed.add(new int[] { x0 - 4, 5, z0 - 4 });
            if (hull instanceof IGregTechTileEntity g) g.setFrontFacing(ForgeDirection.EAST);
            hullBefore = hull instanceof IBasicEnergyContainer c ? c.getStoredEU() : 0;
            put(x0 - 4, 6, z0 - 4, IvContent.emberTurbine, 0);
            BlockEmberTurbine.placeEdges(w, x0 - 4, 6, z0 - 4);
            int edges = 0;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                placed.add(new int[] { x0 - 4 + dx, 6, z0 - 4 + dz });
                if (w.getBlock(x0 - 4 + dx, 6, z0 - 4 + dz) == IvContent.turbineEdge) edges++;
            }
            check(edges == 8, "the Ember Turbine builds its 8 edge blocks");
            turbine = tile(x0 - 4, 6, z0 - 4, TileEmberTurbine.class);
            turbineStart = 5 * TileEmberTurbine.emberPerAmp() + 100; // five amps and a little over
            turbine.addEmber(turbineStart, false);
            check(
                IvConfig.turbineEuPerEmber < EmbersConfig.euPerEmberIn
                    && IvConfig.turbineEuPerEmber > EmbersConfig.euPerEmber,
                "the turbine makes more EU from an ember than the dynamo (" + IvConfig.turbineEuPerEmber
                    + " vs "
                    + EmbersConfig.euPerEmber
                    + ") and less than the Kindler takes for one ("
                    + EmbersConfig.euPerEmberIn
                    + "): no loop gains");

            // an Archaic Geyser with a Geyser Tap on it, linked to a second turbine; an Ember Siphon on the tap's side
            ArchaicGeyserFeature.build(w, x0 + 4, 5, z0 + 4, 1.5);
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) placed.add(new int[] { x0 + 4 + dx, 5, z0 + 4 + dz });
            geyser = tile(x0 + 4, 5, z0 + 4, TileArchaicGeyser.class);
            check(
                geyser != null && Math.abs(geyser.rate() - 1.5 * IvConfig.geyserEmber) < 1e-6,
                "an Archaic Geyser of strength 1.5 gives " + (geyser == null ? 0 : Math.round(geyser.rate()))
                    + " ember a second");
            put(x0 + 4, 6, z0 + 4, IvContent.geyserTap, 0);
            tap = tile(x0 + 4, 6, z0 + 4, TileGeyserTap.class);
            put(x0 - 4, 6, z0 + 4, IvContent.emberTurbine, 0);
            BlockEmberTurbine.placeEdges(w, x0 - 4, 6, z0 + 4);
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) placed.add(new int[] { x0 - 4 + dx, 6, z0 + 4 + dz });
            turbine2 = tile(x0 - 4, 6, z0 + 4, TileEmberTurbine.class);
            check(
                tap.link(x0 - 4, 6, z0 + 4) && !tap.link(x0 + 4, 6, z0 + 4),
                "the tap links to the turbine, not itself");
            put(x0 + 5, 6, z0 + 4, Content.emberSiphon, 0);
            siphon = tile(x0 + 5, 6, z0 + 4, TileEmberSiphon.class);
            siphon.setInventorySlotContents(0, new ItemStack(Content.emberJar));
            siphon.wake();
            tap.wake();

            // the Beam Cannon facing east; nearer than the zombie: a fake player, a pig and a named zombie. A stone
            // roof over the lane, so the zombies never burn in daylight (that would count as harm)
            TestArea.fill(w, x0 - 4, 9, z0 - 9, x0 + 9, 9, z0 - 3, Blocks.stone, 0);
            put(x0 + 1, 5, z0 - 6, IvContent.beamCannon, 5 ^ 1);
            cannon = tile(x0 + 1, 5, z0 - 6, TileBeamCannon.class);
            int[] f = cannon.facing();
            check(f[0] == 1 && f[1] == 0 && f[2] == 0, "a Beam Cannon set on its west face points east");
            bystander = player("EmbersIvBystander");
            bystander.setPositionAndRotation(x0 + 3.5, 4, z0 - 5.5, 0, 0);
            bystander.setHealth(bystander.getMaxHealth());
            pig = new EntityPig(w);
            pig.setPosition(x0 + 3.5, 4, z0 - 6.5);
            w.spawnEntityInWorld(pig);
            named = new EntityZombie(w);
            named.setPosition(x0 + 4.5, 4, z0 - 5.5);
            named.setCustomNameTag("Pet");
            w.spawnEntityInWorld(named);
            zombie = new EntityZombie(w);
            zombie.setPosition(x0 + 6.5, 4, z0 - 6.5);
            w.spawnEntityInWorld(zombie);
            zombie.setHealth(Math.min(zombie.getMaxHealth(), (float) (IvConfig.cannonDamage - 1)));
            check(
                !TileBeamCannon.shootable(bystander) && !TileBeamCannon.shootable(pig)
                    && !TileBeamCannon.shootable(named)
                    && TileBeamCannon.shootable(zombie),
                "the cannon may shoot a zombie, never a player, a pig or a named zombie");
            EntityZombie behind = new EntityZombie(w);
            behind.setPosition(x0 - 2.5, 4, z0 - 6.5);
            w.spawnEntityInWorld(behind);
            check(cannon.findTarget() == zombie, "it aims at the zombie in front of it, not the one behind it");
            // perf: the targeting scan with six creatures about
            long t0 = System.nanoTime();
            for (int i = 0; i < 1000; i++) cannon.findTarget();
            double us = (System.nanoTime() - t0) / 1000.0 / 1000.0;
            check(us < 200, "PERF a Beam Cannon's targeting scan costs " + String.format("%.2f", us) + " us");
            behind.setDead();
            blocksBefore = blocks();
            cannon.addEmber(IvConfig.cannonEmber * 3, false); // wakes it

            // the Astral (tier-5) frame at the Celestial Socketing Altar, a Valier item pipe taking the host out
            put(x0 - 7, 5, z0 - 7, ConfluenceTier.celestialAltar, 0);
            altar = tile(x0 - 7, 5, z0 - 7, TileCelestialSocketingAltar.class);
            altar.setInventorySlotContents(TileSocketingTable.HOST, host(new ItemStack(Items.diamond_pickaxe), 2));
            altar.setInventorySlotContents(TileSocketingTable.PART, new ItemStack(Content.socketFrame, 1, 5));
            altar.addEmber(64000, false);
            altar.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(3200, false);
            if (ValierTweaks.loaded()) {
                TileEntity pipe = ValierTweaks.pipe(w, x0 - 7, 6, z0 - 7, false, 0, OWNER);
                placed.add(new int[] { x0 - 7, 6, z0 - 7 });
                put(x0 - 7, 7, z0 - 7, Blocks.chest, 0);
                altarChest = (IInventory) w.getTileEntity(x0 - 7, 7, z0 - 7);
                check(
                    ValierTweaks.face(pipe, ForgeDirection.DOWN, "EXTRACT", null, 0)
                        && ValierTweaks.face(pipe, ForgeDirection.UP, "INSERT", null, 0),
                    "a Valier item pipe joins the Celestial Socketing Altar (Pull) and a chest");
            } else log("NOTE Valier Tweaks isn't loaded: the pipe on the altar is not tested");
            altar.wake();

            // a Valier Grid Plug of IV under a third turbine takes its power
            if (ValierTweaks.loaded()) {
                put(x0 - 6, 6, z0, IvContent.emberTurbine, 0);
                BlockEmberTurbine.placeEdges(w, x0 - 6, 6, z0);
                for (int dx = -1; dx <= 1; dx++)
                    for (int dz = -1; dz <= 1; dz++) placed.add(new int[] { x0 - 6 + dx, 6, z0 + dz });
                gridTurbine = tile(x0 - 6, 6, z0, TileEmberTurbine.class);
                ValierTweaks.grid(w, x0 - 6, 5, z0, "grid_plug", 4, OWNER, "vm-embers-iv");
                placed.add(new int[] { x0 - 6, 5, z0 });
                ValierTweaks.grid(w, x0 - 2, 5, z0, "grid_point", 4, OWNER, "vm-embers-iv");
                placed.add(new int[] { x0 - 2, 5, z0 });
                gridTurbine.addEmber(2 * TileEmberTurbine.emberPerAmp(), false);
            } else log("NOTE Valier Tweaks isn't loaded: the turbine on a Grid Plug is not tested");

            // a fresh idle set of the new machines, to check they sleep
            put(x0 + 2, 5, z0 + 7, IvContent.geyserTap, 0);
            put(x0 + 4, 5, z0 + 7, IvContent.beamCannon, 0);
            put(x0 + 6, 5, z0 + 7, IvContent.archaicGeyser, 0);
            put(x0 + 1, 5, z0, IvContent.emberTurbine, 0);
            BlockEmberTurbine.placeEdges(w, x0 + 1, 5, z0);
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) placed.add(new int[] { x0 + 1 + dx, 5, z0 + dz });
            int[][] idle = { { x0 + 2, z0 + 7 }, { x0 + 4, z0 + 7 }, { x0 + 6, z0 + 7 }, { x0 + 1, z0 } };
            for (int[] c : idle) fresh.add(tile(c[0], 5, c[1], TileBase.class));
        }

        @Override
        void step(int t) throws Exception {
            if (t == 40) {
                check(
                    zombie.isDead || zombie.getHealth() <= 0,
                    "the Beam Cannon killed the zombie (" + cannon.shots + " shot)");
                check(
                    // GTNH's Special Mobs may swap the spawned zombie for a variant (a Fire Zombie): any zombie
                    // that isn't the named one counts
                    cannon.shots >= 1 && cannon.lastTarget instanceof EntityZombie
                        && cannon.lastTarget != named
                        && Math.abs(cannon.getEmber() - IvConfig.cannonEmber * (3 - cannon.shots)) < 1e-6,
                    "for " + Math.round(IvConfig.cannonEmber)
                        + " ember a shot ("
                        + cannon.shots
                        + " shots, "
                        + Math.round(cannon.getEmber())
                        + " ember left of "
                        + Math.round(IvConfig.cannonEmber * 3)
                        + ", last target "
                        + (cannon.lastTarget == null ? "none" : cannon.lastTarget.getCommandSenderName())
                        + ")");
                check(
                    bystander.getHealth() >= bystander.getMaxHealth() && pig.getHealth() >= pig.getMaxHealth()
                        && named.getHealth() >= named.getMaxHealth(),
                    "the fake player, the pig and the named zombie in front of it are unharmed ("
                        + bystander.getHealth()
                        + "/"
                        + bystander.getMaxHealth()
                        + ", "
                        + pig.getHealth()
                        + "/"
                        + pig.getMaxHealth()
                        + ", "
                        + named.getHealth()
                        + "/"
                        + named.getMaxHealth()
                        + ")");
                check(blocks() == blocksBefore, "and no block changed");
            }
            if (t == 60) {
                long stored = hull instanceof IBasicEnergyContainer c ? c.getStoredEU() : -1;
                if (hull instanceof IGregTechTileEntity) {
                    // a GT IV hull holds only a couple of amps, so it may take fewer than the five the ember pays for
                    check(
                        stored - hullBefore == turbine.euOut && turbine.ampsOut >= 1
                            && turbine.ampsOut <= 5
                            && turbine.euOut == (long) turbine.ampsOut * IvConfig.IV_VOLTS,
                        "the turbine sent " + turbine.ampsOut
                            + " whole amps of IV into the GregTech IV hull below it ("
                            + (stored - hullBefore)
                            + " EU, as much as the hull holds)");
                    check(
                        Math.abs(turbine.getEmber() - (turbineStart - turbine.ampsOut * TileEmberTurbine.emberPerAmp()))
                            < 1e-6 && (turbine.ampsOut < 5 || turbine.getEmber() < TileEmberTurbine.emberPerAmp()),
                        "for " + Math.round(TileEmberTurbine.emberPerAmp())
                            + " ember an amp; the rest waits for a whole amp and room in the hull");
                } else log("NOTE no GregTech IV hull could be placed: the turbine's output is not tested");
                check(
                    turbine.euOut <= 60L * IvConfig.IV_VOLTS * IvConfig.turbineAmps,
                    "at most " + IvConfig.turbineAmps + " A of 8192 V a tick");
                if (gridTurbine != null) check(
                    gridTurbine.euOut >= IvConfig.IV_VOLTS,
                    "a Valier Grid Plug of IV takes the turbine's power (" + gridTurbine.euOut + " EU)");
            }
            if (t == 101) {
                double rate = geyser.rate();
                check(
                    tap.drawn >= rate * (t - 30) / 20.0 && tap.drawn <= rate * (t + 2) / 20.0,
                    "the Geyser Tap drew " + Math
                        .round(tap.drawn) + " ember in " + t + " ticks (" + Math.round(rate) + " a second)");
                check(
                    tap.bursts >= 2 && turbine2.getEmber() > 0 && turbine2.euOut == 0,
                    "it sent " + tap.bursts
                        + " bursts to the second turbine ("
                        + Math.round(turbine2.getEmber())
                        + " ember), which has nothing below to power");
                ItemStack jar = siphon.getStackInSlot(0);
                double inJar = jar == null ? 0 : ((ItemEmberJar) Content.emberJar).getEmber(jar);
                check(
                    inJar > 0,
                    "an Ember Siphon beside the tap fills a Mantle Jar from it (" + Math.round(inJar) + ")");
                ItemStack out = altar.getStackInSlot(TileSocketingTable.OUT);
                if (out == null && altarChest != null) for (int i = 0; i < altarChest.getSizeInventory(); i++)
                    if (altarChest.getStackInSlot(i) != null) out = altarChest.getStackInSlot(i);
                check(
                    altar.raised == 1 && out != null && SocketHosts.highestSocketTier(out) == 5,
                    "the Celestial Socketing Altar raised a socket to tier 5 (VI) with an Astral Frame");
                if (altarChest != null)
                    check(count(altarChest, Items.diamond_pickaxe) == 1, "and the Valier pipe took the host out");
                TileBase[] all = { turbine, turbine2, geyser, tap, cannon };
                boolean lines = true;
                for (TileBase te : all) lines &= te != null && !waila(te).isEmpty();
                check(lines, "WAILA has lines for the Ember Turbine, Archaic Geyser, Geyser Tap and Beam Cannon");
                long work = 0;
                for (TileBase te : fresh) work += te != null && MagicScheduler.INSTANCE.isScheduled(w, te) ? 1 : 0;
                check(work == 0 && fresh.size() == 4, "idle new machines sleep (" + work + " awake)");
                // breaking an edge takes the turbine apart
                w.func_147480_a(x0 - 3, 6, z0 - 4, false);
                check(
                    w.getBlock(x0 - 4, 6, z0 - 4) != IvContent.emberTurbine
                        && w.getBlock(x0 - 5, 6, z0 - 5) != IvContent.turbineEdge,
                    "breaking an edge takes the whole Ember Turbine apart");
                done();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ gear
    static final class Gear extends IvStep {

        FakePlayer p;
        TileRuneScribe scribe;

        Gear() {
            super(755, 612);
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

        EntityZombie zombie(double x, double z, boolean armour) {
            EntityZombie zb = new EntityZombie(w);
            zb.setPosition(x, 4, z);
            w.spawnEntityInWorld(zb);
            for (int i = 1; i <= 4; i++) zb.setCurrentItemOrArmor(i, null);
            if (armour) {
                zb.setCurrentItemOrArmor(1, new ItemStack(Items.diamond_boots));
                zb.setCurrentItemOrArmor(2, new ItemStack(Items.diamond_leggings));
                zb.setCurrentItemOrArmor(3, new ItemStack(Items.diamond_chestplate));
                zb.setCurrentItemOrArmor(4, new ItemStack(Items.diamond_helmet));
            }
            zb.setHealth(zb.getMaxHealth());
            return zb;
        }

        void aim(double x, double y, double z) {
            p.setPositionAndRotation(x, y, z, 0, 0); // looking south (+z), level
            p.prevPosX = x;
            p.prevPosY = y;
            p.prevPosZ = z;
        }

        @Override
        void setUp() throws Exception {
            p = player("EmbersIvGear");
            p.inventory.clearInventory(null, -1);

            // registries and recipes
            int ok = 0;
            for (String id : new String[] { "embers.rune_sight", "embers.rune_anchoring" }) {
                SocketType ty = SocketTypes.get(id);
                if (ty != null && ty.kind == SocketKind.RUNE) ok++;
            }
            check(ok == 2, "the two tungstensteel runes are registered (" + ok + ")");
            check(
                ItemAugment.CRAFTED_TIERS >= 6 && ItemRune.maxTier >= 5 && ItemSocketFrame.CRAFTED.contains(5),
                "augments reach IV, runes tungstensteel, and the tier-5 Socket Frame is listed");
            ItemStack rune = ItemRuneStencil.runeOf(new ItemStack(Content.runeStencil, 1, IvContent.stencilSight), 5);
            check(
                rune != null && rune.getItem() == IvContent.runeSight && rune.getItemDamage() == 5,
                "the Sight stencil cuts an IV rune");
            int found = 0;
            Item[] augs = IvRecipes.augments();
            for (Item a : augs) {
                if (assembles(a, 5)) found++;
                else log("  no IV assembler recipe for " + new ItemStack(a, 1, 5).getDisplayName());
            }
            check(found == augs.length, "an IV assembler recipe raises each of the " + augs.length + " augments to IV");
            check(
                assembles(Content.socketFrame, 5) && assembles(IvContent.astraliteRotor, 0),
                "IV assembler recipes for the Astral Frame and the Astralite Turbine Rotor");

            // Rune Scribe: tungstensteel plates and the Sight stencil
            put(x0 - 6, 5, z0 - 6, Content.runeScribe, 0);
            scribe = tile(x0 - 6, 5, z0 - 6, TileRuneScribe.class);
            scribe.addEmber(8000, false);
            scribe.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(400, false);
            ItemStack tsPlate = GTOreDictUnificator.get(OrePrefixes.plate, Materials.TungstenSteel, 2);
            check(tsPlate != null && TileRuneScribe.tierOf(tsPlate) == 5, "a GT tungstensteel plate makes an IV rune");
            scribe.setInventorySlotContents(TileRuneScribe.PLATE, tsPlate);
            scribe.setInventorySlotContents(
                TileRuneScribe.STENCIL,
                new ItemStack(Content.runeStencil, 1, IvContent.stencilSight));
            scribe.wake();

            ItemStack host = host(new ItemStack(Items.diamond_sword), 1);
            double power = SocketPower.power(5, 1, 3); // an IV rune in a diamond host

            // Rune of Sight: an invisible zombie is shown; a fake player gets no potion
            aim(x0 + 0.5, 5, z0 + 0.5);
            EntityZombie ghost = zombie(x0 + 3.5, z0 + 0.5, false);
            ghost.addPotionEffect(new PotionEffect(Potion.invisibility.id, 1200));
            ghost.setInvisible(true);
            int rev = IvContent.SIGHT.revealed;
            IvContent.SIGHT.tick(p, host, true, power);
            check(
                IvContent.SIGHT.revealed == rev + 1 && !ghost.isInvisible()
                    && !ghost.isPotionActive(Potion.invisibility),
                "the Rune of Sight shows an invisible zombie (radius " + Math.round(IvEffects.Sight.radius(power))
                    + ")");
            check(!p.isPotionActive(Potion.nightVision), "and puts no potion on a fake player");
            ghost.setDead();

            // Rune of Anchoring
            net.minecraft.entity.ai.attributes.IAttributeInstance kb = p
                .getEntityAttribute(net.minecraft.entity.SharedMonsterAttributes.knockbackResistance);
            IvContent.ANCHORING.tick(p, host, true, power);
            check(
                kb.getModifier(IvEffects.Anchoring.MODIFIER) != null && kb.getAttributeValue() >= 1 - 1e-6,
                "Anchoring: no knockback (resistance " + kb.getAttributeValue() + ")");
            int stopped = IvEvents.INSTANCE.stopped;
            boolean blocked = MinecraftForge.EVENT_BUS.post(new EnderTeleportEvent(p, x0 + 6.5, 5, z0 + 6.5, 5f));
            check(blocked && IvEvents.INSTANCE.stopped == stopped + 1, "an anchored player isn't teleported");
            EntityEnderPearl pearl = new EntityEnderPearl(w, p);
            pearl.setPosition(x0 + 6.5, 5, z0 + 6.5);
            w.spawnEntityInWorld(pearl);
            boolean own = MinecraftForge.EVENT_BUS.post(new EnderTeleportEvent(p, x0 + 6.5, 5, z0 + 6.5, 5f));
            pearl.setDead();
            check(!own, "but the player's own ender pearl still works");
            IvEvents.expire(w.getTotalWorldTime() + 100);
            boolean free = !MinecraftForge.EVENT_BUS.post(new EnderTeleportEvent(p, x0 + 6.5, 5, z0 + 6.5, 5f));
            check(
                kb.getModifier(IvEffects.Anchoring.MODIFIER) == null && free,
                "and it all comes off when no tick renews it (the rune taken off)");

            // Grandhammer: a hit on a golem strikes the three around it
            ItemGrandhammer hammerItem = (ItemGrandhammer) IvContent.grandhammer;
            ItemStack hammer = new ItemStack(IvContent.grandhammer);
            check(
                SocketHosts.isHostItem(hammer) && SocketHosts.hostTier(hammer) == 5,
                "the Grandhammer is a socket host of tier 5");
            p.inventory.mainInventory[0] = hammer;
            p.inventory.currentItem = 0;
            aim(x0 + 0.5, 5, z0 - 6.5);
            EntityIronGolem target = golem(x0 + 0.5, 4, z0 + 2.5);
            EntityIronGolem[] around = { golem(x0 - 0.5, 4, z0 + 2.5), golem(x0 + 1.5, 4, z0 + 3.5),
                golem(x0 + 0.5, 4, z0 + 1.5) };
            EntityIronGolem far = golem(x0 + 4.5, 4, z0 + 2.5);
            ItemStack j = jar(1000);
            int n = hammerItem.strike(p, target);
            int hurt = 0;
            for (EntityIronGolem g : around) if (g.getHealth() < g.getMaxHealth() && g.motionZ > 0) hurt++;
            check(
                n == 3 && hurt == 3
                    && far.getHealth() >= far.getMaxHealth()
                    && Math.abs(jarEmber(j) - (1000 - IvConfig.hammerEmber)) < 1e-6,
                "the Grandhammer's strike hit and threw back the 3 golems around its target, not one 4 blocks off, for "
                    + Math.round(IvConfig.hammerEmber)
                    + " ember");
            p.inventory.mainInventory[8] = null;
            check(hammerItem.strike(p, target) == -1, "with empty jars there is no strike");
            target.setDead();
            far.setDead();
            for (EntityIronGolem g : around) g.setDead();

            // Tyrfing: pierces a diamond-armoured zombie, not a bare one, not a player
            ItemStack tyr = new ItemStack(IvContent.tyrfing);
            check(SocketHosts.isHostItem(tyr) && SocketHosts.hostTier(tyr) == 5, "Tyrfing is a socket host of tier 5");
            EntityZombie armoured = zombie(x0 - 4.5, z0 + 4.5, true), armoured2 = zombie(x0 - 2.5, z0 + 4.5, true),
                bare = zombie(x0 + 2.5, z0 + 4.5, false);
            check(armoured.getTotalArmorValue() == 20, "a zombie in diamond armour has 20 armour points");
            j = jar(1000);
            p.inventory.mainInventory[0] = tyr;
            float before = armoured.getHealth();
            armoured.attackEntityFrom(DamageSource.causePlayerDamage(p), 6);
            float tyrLoss = before - armoured.getHealth();
            p.inventory.mainInventory[0] = new ItemStack(Items.diamond_sword);
            before = armoured2.getHealth();
            armoured2.attackEntityFrom(DamageSource.causePlayerDamage(p), 6);
            float swordLoss = before - armoured2.getHealth();
            double expect = 6 * ItemTyrfing.multiplier(20);
            check(
                Math.abs(tyrLoss - expect) < 0.5 && swordLoss < 2
                    && Math.abs(jarEmber(j) - (1000 - IvConfig.tyrfingEmber)) < 1e-6,
                "Tyrfing's hit went through the diamond armour for " + tyrLoss
                    + " (another blade: "
                    + swordLoss
                    + "), for "
                    + Math.round(IvConfig.tyrfingEmber)
                    + " ember");
            p.inventory.mainInventory[0] = tyr;
            before = bare.getHealth();
            // a 1.7.10 zombie has 2 armour points of its own: the plain hit loses its share to them
            double plain = 6 * (25 - Math.min(24, bare.getTotalArmorValue())) / 25.0;
            bare.attackEntityFrom(DamageSource.causePlayerDamage(p), 6);
            check(
                Math.abs(before - bare.getHealth() - plain) < 1e-3
                    && Math.abs(jarEmber(j) - (1000 - IvConfig.tyrfingEmber)) < 1e-6,
                "a bare zombie takes a plain hit and no ember");
            FakePlayer other = player("EmbersIvOther");
            check(ItemTyrfing.pierce(p, other, DamageSource.causePlayerDamage(p), 6) == 6, "it never pierces a player");
            armoured.setDead();
            armoured2.setDead();
            bare.setDead();
            p.inventory.clearInventory(null, -1);

            // the astral trait: Astralite parts, under the open sky and under a roof
            check(
                ToolTraits.effect(IvEffects.ASTRAL) == IvContent.ASTRAL,
                "the astral trait is registered with the forged tools");
            boolean listed = false;
            for (ForgedMaterials.MaterialTrait mt : ForgedMaterials.traits(IvContent.ASTRALITE))
                listed |= IvEffects.ASTRAL.equals(mt.id) && mt.level == 6;
            check(listed, "every Astralite part is astral (level 6)");
            double tp = ToolTraits.power(6, 5);
            aim(x0 + 0.5, 5, z0 - 3.5);
            float open = IvContent.ASTRAL.breakSpeed(p, null, Blocks.stone, 0, 10f, tp);
            put(x0, 9, z0 - 4, Blocks.stone, 0);
            float roofed = IvContent.ASTRAL.breakSpeed(p, null, Blocks.stone, 0, 10f, tp);
            check(
                open > 10f && open <= 10f * (1 + IvConfig.astralMining) + 1e-3 && roofed == 10f,
                "astral: faster under the open sky (" + open
                    + ", capped at +"
                    + Math.round(100 * IvConfig.astralMining)
                    + "%), not under a roof");
            if (IvContent.astraliteParts()) {
                int heads = 0;
                for (GTRecipe gr : RecipeMaps.assemblerRecipes.getAllRecipes())
                    if (gr.mOutputs != null) for (ItemStack o : gr.mOutputs)
                        if (ToolParts.isPartItem(o) && ToolParts.kind(o) <= ToolParts.HEAD_SWORD // 1.7: not
                                                                                                 // Forgecraft's parts
                            && IvContent.ASTRALITE.equals(ToolParts.material(o))) heads++;
                check(heads == 4, "an IV assembler makes the four Astralite heads (" + heads + ")");
            } else log("NOTE Astralite (with tool stats) isn't in this build: its forged heads are not tested");
        }

        @Override
        void step(int t) {
            if (t != 40) return;
            ItemStack rune = scribe.getStackInSlot(TileRuneScribe.OUT);
            check(
                rune != null && rune.getItem() == IvContent.runeSight && rune.getItemDamage() == 5,
                "the Rune Scribe cut an IV Rune of Sight from tungstensteel");
            done();
        }
    }

    // ------------------------------------------------------------------------------------------------ geysers
    static final class Geysers extends IvStep {

        static final String FEATURE = "embers.archaic_geyser_test";
        int gx, gy = 10, gz;

        Geysers() {
            super(758, 612);
        }

        Feature.Result place() {
            return StructurePlacer.place(
                w,
                FEATURE,
                cx,
                cz,
                gx - 1,
                gy,
                gz - 1,
                gx + 1,
                gy + 2,
                gz + 1,
                true,
                ww -> ArchaicGeyserFeature.build(ww, gx, gy, gz, 1.25));
        }

        /** Chunk x and z of the real-Nether sample (3,200 blocks out in the Nether). */
        static final int SAMPLE = 400;

        @Override
        void setUp() throws Exception {
            Feature f = Features.get(ArchaicGeyserFeature.ID);
            check(f != null, "the Archaic Geyser feature is registered as " + ArchaicGeyserFeature.ID);
            check(f != null && !f.allowedIn(w), "it never generates in the Overworld");
            net.minecraft.world.WorldServer nether = net.minecraftforge.common.DimensionManager.getWorld(-1);
            if (nether != null) check(f != null && f.allowedIn(nether), "it generates in the Nether");
            int candidates = 0;
            for (int x = 0; x < 60; x++) for (int z = 0; z < 60; z++) if (StructurePlacer.isCandidate(
                w,
                ArchaicGeyserFeature.ID,
                1000 + x,
                1000 + z,
                IvConfig.geyserRegion,
                1,
                IvConfig.geyserChance)) candidates++;
            double expect = 3600.0 / (IvConfig.geyserRegion * IvConfig.geyserRegion) * IvConfig.geyserChance;
            check(
                candidates >= expect * 0.6 && candidates <= expect * 1.4,
                "about one candidate per " + IvConfig.geyserRegion
                    + "x"
                    + IvConfig.geyserRegion
                    + " chunks at chance "
                    + IvConfig.geyserChance
                    + ": "
                    + candidates
                    + " in 60x60 (expect "
                    + Math.round(expect)
                    + ")");

            // a netherrack floor with room above; the chunks around have no time lived in them
            TestArea.fill(w, x0 - 8, 4, z0 - 8, x0 + 7, gy, z0 + 7, Blocks.netherrack, 0);
            gx = x0;
            gz = z0;
            for (int x = cx - 1; x <= cx + 1; x++)
                for (int z = cz - 1; z <= cz + 1; z++) w.getChunkFromChunkCoords(x, z).inhabitedTime = 0;
            StructureRecords.get(w)
                .forget(FEATURE, cx, cz);

            // the site search finds the floor, reads only this chunk, and has a perf line
            int loaded = TestArea.loadedChunks(w);
            int[] site = ArchaicGeyserFeature.findSite(w, cx, cz, new Random(7), 4, 30);
            check(
                site != null && site[1] == gy && site[0] >> 4 == cx && site[2] >> 4 == cz,
                "the site search finds the netherrack floor at y " + gy + " in its own chunk");
            check(
                ArchaicGeyserFeature.findSite(w, cx + 1, cz, new Random(7), 4, 30) == null,
                "and nothing on the grass next to it");
            long t0 = System.nanoTime();
            for (int i = 0; i < 200; i++) ArchaicGeyserFeature.findSite(w, cx + 1, cz, new Random(i), 4, 110);
            double us = (System.nanoTime() - t0) / 1000.0 / 200.0;
            check(
                us < 2000,
                "PERF a geyser site search with nothing to find costs " + String.format("%.1f", us) + " us");
            check(TestArea.loadedChunks(w) == loaded, "it loaded no chunk");

            // real Nether terrain, 8x8 chunks far out (generated here if new): how often a candidate chunk finds a
            // site,
            // and whether the guard lets it be (on land nobody has touched, only what the guard calls unnatural stops
            // it)
            if (nether != null) {
                for (int x = -1; x <= 8; x++)
                    for (int z = -1; z <= 8; z++) nether.theChunkProviderServer.loadChunk(SAMPLE + x, SAMPLE + z);
                int found = 0, pass = 0;
                java.util.Map<String, Integer> why = new java.util.TreeMap<>();
                for (int x = 0; x < 8; x++) for (int z = 0; z < 8; z++) {
                    int[] at = ArchaicGeyserFeature.findSite(
                        nether,
                        SAMPLE + x,
                        SAMPLE + z,
                        new Random(x * 31L + z),
                        IvConfig.geyserMinY,
                        IvConfig.geyserMaxY);
                    if (at == null) continue;
                    found++;
                    StructureGuard.Result gr = StructureGuard
                        .check(nether, at[0] - 1, at[1], at[2] - 1, at[0] + 1, at[1] + 2, at[2] + 1, true);
                    if (gr.verdict == StructureGuard.Verdict.OK) pass++;
                    else why.merge(String.valueOf(gr), 1, Integer::sum);
                }
                log(
                    "real Nether terrain, blocks the natural list calls unnatural: "
                        + com.valier.magic.test.TestArea.unnatural(nether, SAMPLE, SAMPLE, 8, 0, 127));
                check(
                    found >= 32 && pass >= found * 3 / 4,
                    "in real Nether terrain most candidate chunks find a geyser site: " + found
                        + " of 64, and the guard lets "
                        + pass
                        + " of them be "
                        + why);
            }

            // guards: a torch in the margin, a chest, a lived-in chunk; then clean
            int m = MagicConfig.structureMargin;
            w.setBlock(gx + m, gy + 1, gz, Blocks.torch, 0, 2);
            Feature.Result r = place();
            check(
                r == Feature.Result.REJECTED && w.getBlock(gx, gy, gz) != IvContent.archaicGeyser,
                "a torch beside the site stops the geyser");
            w.setBlock(gx + m, gy + 1, gz, Blocks.air, 0, 2);
            StructureRecords.get(w)
                .forget(FEATURE, cx, cz);
            w.setBlock(gx - 2, gy, gz + 1, Blocks.chest, 0, 2);
            StructureGuard.Result g = StructureGuard.check(w, gx - 1, gy, gz - 1, gx + 1, gy + 2, gz + 1, true);
            check(g.verdict == StructureGuard.Verdict.REJECT, "a chest beside the site stops it (" + g + ")");
            w.setBlock(gx - 2, gy, gz + 1, Blocks.netherrack, 0, 2);
            Chunk c = w.getChunkFromChunkCoords(cx + 1, cz);
            c.inhabitedTime = MagicConfig.structureMaxInhabitedTicks + 100;
            g = StructureGuard.check(w, gx - 1, gy, gz - 1, gx + 1, gy + 2, gz + 1, true);
            check(
                g.verdict == StructureGuard.Verdict.REJECT && g.reason.contains("players spent"),
                "so does a chunk players have spent time in (" + g + ")");
            c.inhabitedTime = 0;
            if (Loader.isModLoaded("serverutilities")) Su.claims(this);
            else log("NOTE ServerUtilities isn't loaded: the claim guard is not tested");

            r = place();
            check(r == Feature.Result.PLACED, "on clean netherrack the geyser is placed");
            int ring = 0;
            for (int dx = -1; dx <= 1; dx++)
                for (int dz = -1; dz <= 1; dz++) if (w.getBlock(gx + dx, gy, gz + dz) == Content.archaicBricks) ring++;
            TileArchaicGeyser gt = tile(gx, gy, gz, TileArchaicGeyser.class);
            check(
                ring == 8 && gt != null && Math.abs(gt.strength - 1.25) < 1e-9,
                "an Archaic Geyser of strength 1.25 in a ring of 8 archaic bricks");
            double s = ArchaicGeyserFeature.strength(new Random(3));
            check(s >= 1 && s <= IvConfig.geyserMaxStrength, "a rolled strength is 1 to " + IvConfig.geyserMaxStrength);
            check(place() == Feature.Result.NOTHING, "never twice");
            check(
                w.getBlock(gx, gy, gz)
                    .getItemDropped(0, w.rand, 0) == null,
                "a broken geyser drops nothing");

            // the real feature on flat land: nothing, and no chunk loaded
            loaded = TestArea.loadedChunks(w);
            Feature.Result fr = new ArchaicGeyserFeature().generate(w, cx + 1, cz, new Random(1), true);
            check(
                TestArea.loadedChunks(w) == loaded && fr != Feature.Result.PLACED,
                "the feature itself, on grass, places nothing and loads nothing (" + fr + ")");
            done();
        }

        @Override
        public void cleanup() {
            if (w != null) StructureRecords.get(w)
                .forget(FEATURE, cx, cz);
            super.cleanup();
        }

        /** Real ServerUtilities claims, by team vmagictest (as the core guard test). */
        static final class Su {

            static void claims(Geysers s) {
                if (!serverutils.data.ClaimedChunks.isActive()) {
                    SelfTests.log("NOTE ServerUtilities chunk claiming is off: the claim guard is not tested");
                    return;
                }
                serverutils.lib.data.ForgeTeam team = serverutils.lib.data.Universe.get()
                    .getTeam("vmagictest");
                if (team == null || !team.isValid()) {
                    SelfTests.log("NOTE no team vmagictest: the claim guard is not tested");
                    return;
                }
                serverutils.lib.math.ChunkDimPos pos = new serverutils.lib.math.ChunkDimPos(
                    s.cx + MagicConfig.structureClaimRadius,
                    s.cz,
                    0);
                serverutils.data.ClaimedChunks.instance.addChunk(
                    new serverutils.data.ClaimedChunk(pos, serverutils.data.ServerUtilitiesTeamData.get(team)));
                serverutils.data.ClaimedChunks.instance.processQueue();
                try {
                    final boolean[] built = { false };
                    Feature.Result r = StructurePlacer.place(
                        s.w,
                        FEATURE,
                        s.cx,
                        s.cz,
                        s.gx - 1,
                        s.gy,
                        s.gz - 1,
                        s.gx + 1,
                        s.gy + 2,
                        s.gz + 1,
                        true,
                        ww -> built[0] = true);
                    SelfTests.check(
                        r == Feature.Result.REJECTED && !built[0],
                        "a claim " + MagicConfig.structureClaimRadius + " chunks away stops the geyser");
                } finally {
                    serverutils.data.ClaimedChunks.instance.removeChunk(pos);
                    serverutils.data.ClaimedChunks.instance.processQueue();
                    StructureRecords.get(s.w)
                        .forget(FEATURE, s.cx, s.cz);
                }
            }
        }
    }
}
