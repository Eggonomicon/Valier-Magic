package com.valier.magic.embers.uhv;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import com.valier.magic.compat.ValierTweaks;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.confluence.BlockAstralForge;
import com.valier.magic.embers.confluence.ConfluenceTier;
import com.valier.magic.embers.confluence.TileAstralForge;
import com.valier.magic.embers.confluence.TileCelestialSocketingAltar;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolStats;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.embers.hv.HvContent;
import com.valier.magic.embers.hybrid.ItemRune;
import com.valier.magic.embers.hybrid.ItemRuneStencil;
import com.valier.magic.embers.hybrid.ItemSocketFrame;
import com.valier.magic.embers.hybrid.TileDawnstoneAnvil;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.embers.hybrid.TileSocketingTable;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.embers.tile.TileEmitter;
import com.valier.magic.embers.tile.TileReceiver;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.socket.SocketCooldowns;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketPower;
import com.valier.magic.socket.SocketSet;
import com.valier.magic.socket.SocketSets;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;
import com.valier.magic.test.SelfTests;

import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;

/**
 * The UHV age's self-tests.
 * <ul>
 * <li>{@code embers.uhv.machines} (chunk 792, 610): the Ember Singularity builds its edges, holds a billion ember and
 * keeps 900 million through NBT and in its item, caps what goes in and out each second, takes ember from a receptor on
 * an edge, gives it to an emitter on another, takes a relay-sized packet on an edge, and linked and powered sends its
 * bursts to a second Singularity, with perf lines for the store and edge calls; the Dawn Reactor Mk II on a Singularity
 * takes Wildfire Cores through a Valier item pipe, makes exactly 256 ember for each starlight of coolant (at most its
 * rate a tick), pushes it into the Singularity under it, stops without coolant and goes on when starlight comes, never
 * takes ember in, with a perf line for its neighbour scan; WAILA lines; idle machines sleep.</li>
 * <li>{@code embers.uhv.gear} (chunk 794, 610): the four constellation sets of five are registered and one wakes in a
 * five-socket host; each set effect is capped; the tier-9 Socket Frame is listed, has a UHV assembler recipe and
 * raises a socket to tier 9 at the Celestial Socketing Altar; every augment has a UHV recipe; the cosmic runes are
 * registered, cut at the Rune Scribe from cosmic neutronium (when the plate exists), Aeon halves a Resonating Bell's
 * cooldown (and no more), Hollow gets through armour and absorption, capped.</li>
 * <li>{@code embers.uhv.forged} (chunk 796, 610): the starlight core is a registered part kind with its trait; it is
 * fitted into a forged tool at the Dawnstone Anvil, does nothing empty, is refilled at an Astral Forge (by an edge)
 * and at a Celestial Socketing Altar (through the right-click event), then speeds mining and hits for its starlight,
 * drained per block and hit, and comes back out with its charge; Cosmic Sunsteel's trait and heads (when the Werkstoff
 * is in the pack).</li>
 * </ul>
 */
final class UhvTests {

    private UhvTests() {}

    static void register() {
        SelfTests.register("embers.uhv.machines", Machines::new);
        SelfTests.register("embers.uhv.gear", Gear::new);
        SelfTests.register("embers.uhv.forged", Forged::new);
    }

    static List<String> waila(TileBase te) {
        List<String> l = new ArrayList<>();
        EmbersWaila.lines(te, EmbersWaila.data(te), l, true);
        return l;
    }

    static String f(double v) {
        return TileBase.fmt(v);
    }

    static boolean near(double a, double b) {
        return Math.abs(a - b) <= 1e-6 * Math.max(1, Math.abs(b));
    }

    /** UHV assembler recipes with this output (item and damage). */
    static List<GTRecipe> recipes(Item item, int damage) {
        List<GTRecipe> l = new ArrayList<>();
        for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
            if (r.mOutputs == null) continue;
            for (ItemStack o : r.mOutputs) if (o != null && o.getItem() == item && o.getItemDamage() == damage) {
                l.add(r);
                break;
            }
        }
        return l;
    }

    // ------------------------------------------------------------------------------------------------ machines
    static final class Machines extends UhvStep {

        TileEmberSingularity a, b, d, fresh;
        TileDawnReactorMk2 reactor, freshReactor;
        TileReceiver receptor;
        TileEmitter emitter;
        IInventory chest;
        double receptorStart, startD;
        int ax, az, bx, bz;
        long startTick;

        Machines() {
            super(792, 610);
        }

        @Override
        public int timeoutTicks() {
            return 600;
        }

        @Override
        void setUp() throws Exception {
            // ---- Singularity A: edges, capacity, a large store, the per-second cap, NBT and its item
            ax = x0 - 5;
            az = z0 - 5;
            multiblock(ax, 5, az, UhvContent.singularity);
            a = tile(ax, 5, az, TileEmberSingularity.class);
            boolean edges = true;
            for (int[] e : com.valier.magic.embers.block.BlockEmberBore.EDGES) {
                TileUhvEdge te = tile(ax + e[0], 5, az + e[1], TileUhvEdge.class);
                edges &= te != null && te.centre() == a;
            }
            check(a != null && edges, "the Ember Singularity builds its eight edges, each reaching the centre");
            check(
                near(a.getEmberCapacity(), UhvConfig.singularityCapacity) && a.getEmberCapacity() >= 1e9,
                "it holds " + f(a.getEmberCapacity()) + " ember");
            a.setEmber(9e8);
            double in = a.addEmber(1e9, false), out = a.removeEmber(1e9, false), again = a.addEmber(1e9, false);
            check(
                near(a.getEmber(), 9e8) && near(in, UhvConfig.singularityRate)
                    && near(out, UhvConfig.singularityRate)
                    && again == 0,
                "it stores 900,000,000 and takes and gives " + f(UhvConfig.singularityRate)
                    + " a second each way, no more ("
                    + f(in)
                    + " in, "
                    + f(out)
                    + " out, then "
                    + f(again)
                    + ")");
            NBTTagCompound tag = new NBTTagCompound();
            a.writeToNBT(tag);
            TileEmberSingularity copy = new TileEmberSingularity();
            copy.readFromNBT(tag);
            NBTTagCompound kept = a.keep();
            check(
                near(copy.getEmber(), 9e8) && kept != null && near(kept.getDouble("Ember"), 9e8),
                "and keeps its ember through saving and in its item when broken");

            // perf: store calls, and the same through an edge
            TileUhvEdge north = tile(ax, 5, az - 1, TileUhvEdge.class);
            long t0 = System.nanoTime();
            for (int i = 0; i < 100000; i++) {
                a.addEmber(1, true);
                a.removeEmber(1, true);
            }
            double us = (System.nanoTime() - t0) / 1000.0 / 200000.0;
            t0 = System.nanoTime();
            for (int i = 0; i < 100000; i++) north.addEmber(1, true);
            double ue = (System.nanoTime() - t0) / 1000.0 / 100000.0;
            check(
                us < 2 && ue < 5,
                "PERF a Singularity ember call costs " + String.format("%.3f", us)
                    + " us, through an edge "
                    + String.format("%.3f", ue)
                    + " us");

            // a receptor on the north edge, an emitter on the south edge
            put(ax, 6, az - 1, Content.receiver, 1);
            receptor = tile(ax, 6, az - 1, TileReceiver.class);
            receptor.addEmber(1000, false);
            receptorStart = receptor.getEmber();
            put(ax, 6, az + 1, Content.emitter, 1);
            emitter = tile(ax, 6, az + 1, TileEmitter.class);

            // ---- Singularity B, the target of A's bursts; a redstone block powers A
            bx = x0 - 5;
            bz = z0 + 4;
            multiblock(bx, 5, bz, UhvContent.singularity);
            b = tile(bx, 5, bz, TileEmberSingularity.class);
            check(a.link(bx, 5, bz) && !a.link(ax + 1, 5, az), "A links to B (and not to its own edge)");
            put(ax, 6, az, Blocks.redstone_block, 0);

            // ---- Dawn Reactor Mk II on Singularity D, fed by a Valier item pipe from a chest above it
            int rx = x0 + 4, rz = z0 - 5;
            multiblock(rx, 5, rz, UhvContent.singularity);
            d = tile(rx, 5, rz, TileEmberSingularity.class);
            multiblock(rx, 6, rz, UhvContent.reactor);
            reactor = tile(rx, 6, rz, TileDawnReactorMk2.class);
            check(
                reactor != null && !reactor.acceptsEmberFrom(0)
                    && reactor.givesEmberTo(0)
                    && reactor.isItemValidForSlot(0, new ItemStack(EvContent.wildfireCore))
                    && reactor.isItemValidForSlot(0, new ItemStack(EvContent.crystalCluster))
                    && !reactor.isItemValidForSlot(0, new ItemStack(Content.crystalEmber)),
                "the Dawn Reactor Mk II burns Wildfire Cores and clusters, gives ember and never takes it");
            check(
                reactor.stores()
                    .size() == 1,
                "it sees the Singularity under it once (its nine blocks touch the centre and edges): "
                    + reactor.stores()
                        .size());
            t0 = System.nanoTime();
            for (int i = 0; i < 2000; i++) {
                reactor.neighborChanged();
                reactor.stores();
            }
            us = (System.nanoTime() - t0) / 1000.0 / 2000.0;
            check(us < 100, "PERF the reactor's neighbour scan costs " + String.format("%.2f", us) + " us");
            MagicScheduler.INSTANCE.remove(w, reactor); // neighborChanged woke it: start clean below
            reactor.setInventorySlotContents(0, new ItemStack(EvContent.wildfireCore));
            if (ValierTweaks.loaded()) {
                TileEntity pipe = ValierTweaks.pipe(w, rx, 7, rz, false, 0, OWNER);
                placed.add(new int[] { rx, 7, rz });
                put(rx, 8, rz, Blocks.chest, 0);
                chest = (IInventory) w.getTileEntity(rx, 8, rz);
                chest.setInventorySlotContents(0, new ItemStack(EvContent.wildfireCore));
                check(
                    ValierTweaks.face(pipe, ForgeDirection.UP, "EXTRACT", null, 0)
                        && ValierTweaks.face(pipe, ForgeDirection.DOWN, "INSERT", null, 0),
                    "a Valier item pipe joins a chest (Pull) and the reactor (Push)");
            } else {
                log("NOTE Valier Tweaks isn't loaded: the pipe into the reactor is not tested");
                reactor.setInventorySlotContents(1, new ItemStack(EvContent.wildfireCore));
            }
            // coolant for one and a half cores
            reactor.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(1.5 * UhvConfig.coreEmber / UhvConfig.emberPerStarlight, false);
            startD = d.getEmber();
            startTick = w.getTotalWorldTime();

            // ---- a fresh idle Singularity and reactor
            multiblock(x0 + 4, 5, z0 + 4, UhvContent.singularity);
            fresh = tile(x0 + 4, 5, z0 + 4, TileEmberSingularity.class);
            multiblock(x0, 5, z0 + 5, UhvContent.reactor);
            freshReactor = tile(x0, 5, z0 + 5, TileDawnReactorMk2.class);
        }

        @Override
        void step(int t) throws Exception {
            if (t == 20) {
                long ticks = w.getTotalWorldTime() - startTick + 1;
                check(
                    reactor.made > 0 && reactor.made <= UhvConfig.coreRate * ticks + 1e-6,
                    "the reactor burns at most " + f(
                        UhvConfig.coreRate) + " ember a tick (" + f(reactor.made) + " in " + ticks + " ticks)");
            }
            if (t == 30) {
                // a relay-sized packet on an edge (a new second: A took its fill in setUp's)
                double got = tile(ax - 1, 5, az, TileUhvEdge.class).receivePacket(UhvConfig.singularityBurst);
                check(near(got, UhvConfig.singularityBurst), "a packet of " + f(got) + " ember lands on an edge");
            }
            if (t == 120) {
                check(receptor.getEmber() < receptorStart, "a receptor on an edge pushed ember into the Singularity");
                check(emitter.getEmber() > 0, "an emitter on an edge pulled " + f(emitter.getEmber()) + " ember out");
                check(
                    a.bursts > 0 && b.getEmber() > 0 && b.getEmber() <= a.bursts * UhvConfig.singularityBurst + 1e-6,
                    "linked and powered, A sent " + a.bursts + " bursts; B holds " + f(b.getEmber()));
            }
            if (t == 200) {
                double expect = 1.5 * UhvConfig.coreEmber;
                check(
                    Math.abs(reactor.made - expect) < 1 && "cooling".equals(reactor.state()),
                    "with coolant for one and a half cores the reactor made " + f(reactor.made)
                        + " ember (256 a starlight), then stopped to cool");
                check(
                    Math.abs(d.getEmber() - startD - reactor.made) < 1 && reactor.getEmber() < 1,
                    "and pushed all of it into the Singularity under it (" + f(d.getEmber() - startD) + ")");
                if (chest != null) check(
                    reactor.fuels == 2 && chest.getStackInSlot(0) == null,
                    "the Valier pipe brought the second Wildfire Core (" + reactor.fuels + " burnt)");
                check(!MagicScheduler.INSTANCE.isScheduled(w, reactor), "without a coolant source it sleeps");
                reactor.getStarlightStorage(ForgeDirection.UNKNOWN)
                    .addStarlight(UhvConfig.coreEmber / UhvConfig.emberPerStarlight, false); // wakes it
            }
            if (t == 260) {
                check(
                    Math.abs(reactor.made - 2 * UhvConfig.coreEmber) < 1 && "idle".equals(reactor.state()),
                    "starlight woke it and it burnt the rest of the core: " + f(reactor.made));
                TileBase[] all = { a, tile(ax + 1, 5, az + 1, TileUhvEdge.class), reactor,
                    tile(x0 + 4 - 1, 6, z0 - 5, TileUhvEdge.class), fresh, freshReactor };
                boolean lines = true;
                for (TileBase te : all) lines &= te != null && !waila(te).isEmpty();
                check(lines, "WAILA has lines for the Singularity, its edge, the reactor and its edge");
                check(
                    !MagicScheduler.INSTANCE.isScheduled(w, fresh) && !MagicScheduler.INSTANCE.isScheduled(w, b)
                        && !MagicScheduler.INSTANCE.isScheduled(w, d)
                        && !MagicScheduler.INSTANCE.isScheduled(w, freshReactor)
                        && !MagicScheduler.INSTANCE.isScheduled(w, reactor),
                    "idle machines sleep: a fresh Singularity, the two that only took ember, and both reactors");
                done();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ gear
    static final class Gear extends UhvStep {

        FakePlayer p;
        TileCelestialSocketingAltar altar;
        TileRuneScribe scribe;
        ItemStack bellHost;
        boolean scribeTest;

        Gear() {
            super(794, 610);
        }

        @Override
        public int timeoutTicks() {
            return 200;
        }

        EntityZombie zombie(double x, double y, double z) {
            EntityZombie e = new EntityZombie(w);
            e.setPosition(x, y, z);
            w.spawnEntityInWorld(e);
            return e;
        }

        @Override
        void setUp() throws Exception {
            p = player("EmbersUhv");
            p.inventory.clearInventory(null, -1);
            p.setPositionAndRotation(x0 + 0.5, 5, z0 + 0.5, 0, 0);
            int t9 = UhvContent.TIER;
            double power = SocketPower.power(t9, 1, 4); // a UHV socketable in a tier-4 host

            // ---- the constellation sets
            SocketSet[] sets = { UhvContent.supernova, UhvContent.eventHorizon, UhvContent.meridian,
                UhvContent.aurora };
            int ok = 0, missing = 0;
            for (SocketSet s : sets) {
                if (SocketSets.get(s.id) == s && s.typeIds.length == 5) ok++;
                for (String id : s.typeIds) if (SocketTypes.get(id) == null) {
                    missing++;
                    log("  set " + s.id + ": member " + id + " is not registered (Sorcery's gems)");
                }
            }
            check(ok == 4, "four constellation sets of five are registered (" + ok + ")");
            if (missing == 0) {
                ItemStack ray = host(new ItemStack(EvContent.blazingRay), 5, t9);
                boolean all = SocketHosts.slots(ray) == 5;
                for (String id : UhvContent.SET_TYPES[0]) all &= SocketHosts.insert(
                    ray,
                    SocketTypes.get(id)
                        .stack(t9, 1, 0));
                boolean woke = false;
                for (SocketHosts.Active act : SocketHosts.effects(ray)) woke |= act.set == UhvContent.supernova;
                check(all && woke, "Supernova wakes in a five-socket Blazing Ray holding its five members");
            } else log("NOTE " + missing + " set members are missing: no set is woken in a host");

            // set effects, capped at UHV power
            EntityZombie target = zombie(x0 + 0.5, 5, z0 + 3.5);
            List<EntityZombie> crowd = new ArrayList<>();
            for (int i = 0; i < 8; i++) crowd.add(zombie(x0 - 1.5 + (i % 4), 5, z0 + 2.5 + (i / 4) * 2));
            ItemStack sword = new ItemStack(Items.diamond_sword);
            int before = UhvContent.SUPERNOVA.splashed;
            float hit = UhvContent.SUPERNOVA.attack(p, sword, target, 10f, power);
            int splashed = UhvContent.SUPERNOVA.splashed - before;
            float hit2 = UhvContent.SUPERNOVA.attack(p, sword, target, 10f, power);
            check(
                Math.abs(hit - 10 * (1 + UhvConfig.supernovaCap)) < 1e-3 && hit2 == hit
                    && splashed == Math.min(8, UhvConfig.supernovaTargets)
                    && UhvContent.SUPERNOVA.splashed - before == splashed,
                "Supernova: a blow of 10 lands as " + hit
                    + " (capped) and bursts over "
                    + splashed
                    + " of 8 monsters, then waits its cooldown");
            float taken = UhvContent.EVENT_HORIZON.defend(p, sword, DamageSource.causeMobDamage(target), 10f, power);
            check(
                Math.abs(taken - 10 * (1 - UhvConfig.horizonCap)) < 1e-3 && target.isPotionActive(Potion.moveSlowdown),
                "Event Horizon: a blow of 10 lands as " + taken + " (capped) and the attacker is slowed");
            float dig = UhvContent.MERIDIAN.breakSpeed(p, sword, Blocks.stone, 0, 10f, power);
            float fall = UhvContent.AURORA.defend(p, sword, DamageSource.fall, 10f, power);
            check(
                Math.abs(dig - 10 * (1 + UhvConfig.meridianCap)) < 1e-3
                    && Math.abs(fall - 10 * (1 - UhvConfig.auroraFallCut)) < 1e-3,
                "Meridian digs x" + dig / 10 + " (capped); Aurora cuts a fall of 10 to " + fall);
            for (EntityZombie z : crowd) z.setDead();

            // ---- socket tier X: the frame, its recipe, raising a socket at the Celestial Socketing Altar
            List<GTRecipe> frame = recipes(Content.socketFrame, t9);
            check(
                ItemSocketFrame.CRAFTED.contains(t9) && !frame.isEmpty() && frame.get(0).mEUt >= UhvRecipes.UHV,
                "the tier-9 Socket Frame is listed and made in a UHV assembler (" + frame.size() + " recipe)");
            put(x0 - 6, 5, z0 - 6, ConfluenceTier.celestialAltar, 0);
            altar = tile(x0 - 6, 5, z0 - 6, TileCelestialSocketingAltar.class);
            altar.setInventorySlotContents(TileSocketingTable.HOST, host(new ItemStack(Items.diamond_pickaxe), 2, 0));
            altar.setInventorySlotContents(TileSocketingTable.PART, new ItemStack(Content.socketFrame, 1, t9));
            altar.addEmber(TileSocketingTable.emberCost(t9) * 2, false);
            altar.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(TileSocketingTable.starlightCost(t9) * 2, false);
            altar.wake();

            // ---- every augment raised to UHV
            int augs = 0, withRecipe = 0;
            for (SocketType ty : SocketTypes.all()) {
                if (!(ty.item instanceof ItemAugment ia) || ia.firstTier >= t9) continue;
                augs++;
                if (!recipes(ty.item, t9).isEmpty()) withRecipe++;
                else log("  no UHV assembler recipe for " + ty.id);
            }
            check(
                augs >= 10 && withRecipe == augs && ItemAugment.CRAFTED_TIERS >= t9 + 1,
                "every augment (" + augs + ") has a UHV assembler recipe, 8 to 9");

            // ---- cosmic runes
            SocketType aeon = SocketTypes.get("embers.rune_aeon"), hollow = SocketTypes.get("embers.rune_hollow");
            check(
                aeon != null && aeon.kind == SocketKind.RUNE
                    && hollow != null
                    && hollow.kind == SocketKind.RUNE
                    && ItemRune.maxTier >= t9
                    && Integer.valueOf(t9)
                        .equals(TileRuneScribe.PLATES.get("plateCosmicNeutronium")),
                "the Runes of Aeon and Hollow are registered; cosmic neutronium makes tier-9 runes");
            ItemStack r9 = ItemRuneStencil.runeOf(new ItemStack(Content.runeStencil, 1, UhvContent.stencilAeon), t9);
            check(
                r9 != null && r9.getItem() == UhvContent.runeAeon && r9.getItemDamage() == t9,
                "the Aeon stencil cuts a UHV rune");
            ItemStack plates = GTOreDictUnificator.get(OrePrefixes.plate, Materials.CosmicNeutronium, 2);
            scribeTest = plates != null && TileRuneScribe.tierOf(plates) == t9;
            put(x0 + 6, 5, z0 - 6, Content.runeScribe, 0);
            scribe = tile(x0 + 6, 5, z0 - 6, TileRuneScribe.class);
            check(
                scribe.getEmberCapacity() >= TileRuneScribe.emberCost(t9)
                    && scribe.getStarlightStorage(ForgeDirection.UNKNOWN)
                        .getMaxStarlight() >= TileRuneScribe.starlightCost(t9),
                "the Rune Scribe holds a tier-9 rune's " + f(TileRuneScribe.emberCost(t9)) + " ember");
            if (scribeTest) {
                scribe.addEmber(TileRuneScribe.emberCost(t9), false);
                scribe.getStarlightStorage(ForgeDirection.UNKNOWN)
                    .addStarlight(TileRuneScribe.starlightCost(t9), false);
                scribe.setInventorySlotContents(TileRuneScribe.PLATE, plates);
                scribe.setInventorySlotContents(
                    TileRuneScribe.STENCIL,
                    new ItemStack(Content.runeStencil, 1, UhvContent.stencilHollow));
                scribe.wake();
            } else log("NOTE no GT cosmic neutronium plate here: the Rune Scribe's tier-9 cut is not run");

            // Aeon: the host's cooldowns halved, no more
            ItemStack aeonHost = host(new ItemStack(Items.diamond_pickaxe), 2, t9);
            boolean inA = SocketHosts.insert(aeonHost, aeon.stack(t9, 1, 0));
            double factor = SocketCooldowns.factor(aeonHost);
            ItemStack twoAeon = host(new ItemStack(Items.diamond_pickaxe), 2, t9);
            SocketHosts.insert(twoAeon, aeon.stack(t9, 5, 9999));
            SocketHosts.insert(twoAeon, aeon.stack(t9, 5, 9999));
            check(
                inA && Math.abs(factor - UhvConfig.aeonMin) < 1e-9
                    && SocketCooldowns.scaled(aeonHost, 60) == 30
                    && SocketCooldowns.scaled(new ItemStack(Items.diamond_pickaxe), 60) == 60
                    && SocketCooldowns.factor(twoAeon) >= SocketCooldowns.minFactor - 1e-9,
                "Aeon halves the host's cooldowns (60 -> " + SocketCooldowns.scaled(aeonHost, 60)
                    + "), and two Aeons no further");
            // end to end: a Resonating Bell with Aeon rings again after 30 ticks, not 60
            bellHost = host(new ItemStack(Items.diamond_pickaxe), 2, t9);
            SocketHosts.insert(bellHost, new ItemStack(Content.resonatingBell, 1, t9));
            SocketHosts.insert(bellHost, aeon.stack(t9, 1, 0));
            HvContent.BELL.lastCount = -1;
            HvContent.BELL.use(p, bellHost, power);
            check(HvContent.BELL.lastCount >= 0, "the Resonating Bell rings");
            HvContent.BELL.lastCount = -1;

            // Hollow: through armour and absorption, capped
            double share = UhvEffects.Hollow.share(power);
            EntityZombie armoured = zombie(x0 - 3.5, 5, z0 - 3.5);
            armoured.setCurrentItemOrArmor(1, new ItemStack(Items.iron_boots));
            armoured.setCurrentItemOrArmor(2, new ItemStack(Items.iron_leggings));
            armoured.setCurrentItemOrArmor(3, new ItemStack(Items.iron_chestplate));
            armoured.setCurrentItemOrArmor(4, new ItemStack(Items.iron_helmet));
            float pierced = UhvContent.HOLLOW.attack(p, sword, armoured, 4f, power);
            double armour = armoured.getTotalArmorValue();
            double expect = Math
                .min(4 * UhvConfig.hollowMaxMult, 4 * (25 - (1 - share) * armour) / 25.0 / ((25 - armour) / 25.0));
            EntityZombie shielded = zombie(x0 + 3.5, 5, z0 - 3.5);
            shielded.setAbsorptionAmount(10);
            float absorbed = UhvContent.HOLLOW.attack(p, sword, shielded, 4f, power);
            double a2 = Math.min(24, shielded.getTotalArmorValue()), want = 4 * (25 - (1 - share) * a2) / 25.0;
            want += share * Math.min(10, want); // half of the 10 absorption hearts don't count either
            double expectAbs = want / ((25 - a2) / 25.0);
            check(
                Math.abs(share - UhvConfig.hollowCap) < 1e-9 && Math.abs(pierced - expect) < 1e-3
                    && pierced > 4
                    && pierced <= 4 * UhvConfig.hollowMaxMult + 1e-3,
                "Hollow ignores " + Math.round(share * 100)
                    + "% of armour: a blow of 4 on "
                    + (int) armour
                    + " armour lands as "
                    + pierced
                    + " (at most x"
                    + UhvConfig.hollowMaxMult
                    + ")");
            check(
                Math.abs(absorbed - Math.min(4 * UhvConfig.hollowMaxMult, expectAbs)) < 1e-3 && absorbed > 4,
                "and of absorption: a blow of 4 on 10 absorption lands as " + absorbed);
            armoured.setDead();
            shielded.setDead();
            target.setDead();
        }

        @Override
        void step(int t) {
            if (t == 35) {
                // 35 ticks after the first ring: past the Aeon cooldown (30), short of the plain one (60)
                HvContent.BELL.use(p, bellHost, SocketPower.power(UhvContent.TIER, 1, 3));
                check(
                    HvContent.BELL.lastCount >= 0,
                    "with Aeon the Bell rings again 35 ticks later (its plain wait: 60)");
            }
            if (t != 60) return;
            ItemStack out = altar.getStackInSlot(TileSocketingTable.OUT);
            check(
                altar.raised == 1 && out != null && SocketHosts.highestSocketTier(out) == UhvContent.TIER,
                "the Celestial Socketing Altar raised a socket to tier 9 (socket tier X) with the frame");
            if (scribeTest) {
                ItemStack rune = scribe.getStackInSlot(TileRuneScribe.OUT);
                check(
                    rune != null && rune.getItem() == UhvContent.runeHollow && rune.getItemDamage() == UhvContent.TIER,
                    "the Rune Scribe cut a UHV Rune of Hollow from cosmic neutronium");
            }
            check(!waila(altar).isEmpty() && !waila(scribe).isEmpty(), "WAILA has lines for the altar and the scribe");
            p.inventory.clearInventory(null, -1);
            done();
        }
    }

    // ------------------------------------------------------------------------------------------------ forged
    static final class Forged extends UhvStep {

        FakePlayer p;

        Forged() {
            super(796, 610);
        }

        @Override
        public int timeoutTicks() {
            return 100;
        }

        @Override
        void setUp() throws Exception {
            p = player("EmbersUhvForged");
            p.inventory.clearInventory(null, -1);
            p.setPositionAndRotation(x0 + 0.5, 5, z0 + 0.5, 0, 0);
            ToolParts.Core core = ToolParts.core(UhvForged.CORE_STARLIGHT);
            check(
                core != null && "core_starlight".equals(ToolParts.kindName(UhvForged.CORE_STARLIGHT))
                    && ToolTraits.effect(UhvForged.TRAIT_CORE) == UhvForged.CORE
                    && ToolTraits.effect(UhvForged.TRAIT_COSMIC) == UhvForged.COSMIC_TRAIT,
                "the starlight core is a registered part kind (" + UhvForged.CORE_STARLIGHT + ") with its trait");
            boolean cosmicTrait = false;
            for (ForgedMaterials.MaterialTrait mt : ForgedMaterials.traits(UhvForged.COSMIC))
                cosmicTrait |= UhvForged.TRAIT_COSMIC.equals(mt.id);
            check(cosmicTrait, "Cosmic Sunsteel parts carry the cosmic trait");
            String m = UhvForged.coreMaterial();
            if (m == null) {
                log("NOTE no material with tool stats for the starlight core here: the core is not run");
                done();
                return;
            }
            ItemStack fresh = UhvForged.core(m, 0);
            check(
                ToolParts.kind(fresh) == UhvForged.CORE_STARLIGHT && UhvForged.charge(fresh) == 0,
                "a starlight core of " + ForgedMaterials.displayName(m) + " (empty)");

            // a forged tool, the core fitted at the Dawnstone Anvil
            String head = ForgedMaterials.known("Titanium") ? "Titanium" : "Steel";
            ItemStack tool = ForgedTools.make(ToolParts.HEAD_PICKAXE, head, head, head);
            put(x0, 5, z0 + 4, Content.dawnstoneAnvil, 0);
            TileDawnstoneAnvil anvil = tile(x0, 5, z0 + 4, TileDawnstoneAnvil.class);
            anvil.setInventorySlotContents(TileDawnstoneAnvil.HOST, tool);
            boolean takes = anvil.isItemValidForSlot(TileDawnstoneAnvil.MATERIAL, fresh);
            anvil.setInventorySlotContents(TileDawnstoneAnvil.MATERIAL, fresh);
            p.inventory.mainInventory[0] = new ItemStack(Content.tinkerHammer);
            p.inventory.currentItem = 0;
            boolean struck = anvil.strike(p);
            tool = anvil.getStackInSlot(TileDawnstoneAnvil.HOST);
            ToolStats st = ForgedTools.stats(tool);
            check(
                takes && struck
                    && UhvForged.hasCore(tool)
                    && anvil.getStackInSlot(TileDawnstoneAnvil.MATERIAL) == null
                    && st != null
                    && st.traits.containsKey(UhvForged.TRAIT_CORE)
                    && ForgedTools.parts(tool)
                        .tagCount() == 4,
                "one strike fits the core into a forged " + ForgedMaterials.displayName(head)
                    + " pickaxe (its next part after head, binding and handle)");
            double power = st.traits.get(UhvForged.TRAIT_CORE);
            check(
                UhvForged.CORE.breakSpeed(p, tool, Blocks.stone, 0, 10f, power) == 10f,
                "empty, the core does nothing");

            // refilled at an Astral Forge, clicked on an edge
            int fx = x0 - 4, fz = z0 - 4;
            put(fx, 5, fz, ConfluenceTier.astralForge, 0);
            BlockAstralForge.placeEdges(w, fx, 5, fz);
            for (int[] e : com.valier.magic.embers.block.BlockEmberBore.EDGES)
                placed.add(new int[] { fx + e[0], 5, fz + e[1] });
            TileAstralForge forge = tile(fx, 5, fz, TileAstralForge.class);
            double forgeHeld = forge.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(1600, false);
            p.inventory.mainInventory[0] = tool;
            double moved = UhvForged.refill(p, w, fx + 1, 5, fz);
            check(
                forgeHeld > 0 && near(moved, forgeHeld)
                    && near(UhvForged.charge(tool), forgeHeld)
                    && forge.getStarlight() < 1e-9,
                "an Astral Forge (clicked on an edge) gives the core its " + f(moved) + " starlight");
            // and a Celestial Socketing Altar, through the right-click event (which then does nothing else)
            put(x0 + 4, 5, z0 - 4, ConfluenceTier.celestialAltar, 0);
            TileCelestialSocketingAltar altar = tile(x0 + 4, 5, z0 - 4, TileCelestialSocketingAltar.class);
            altar.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(3200, false);
            PlayerInteractEvent ev = new PlayerInteractEvent(
                p,
                PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK,
                x0 + 4,
                5,
                z0 - 4,
                1,
                w);
            UhvForged.EVENTS.interact(ev);
            check(
                ev.isCanceled() && near(UhvForged.charge(tool), UhvConfig.coreCapacity)
                    && altar.getStackInSlot(TileSocketingTable.HOST) == null,
                "a Celestial Socketing Altar fills it to " + f(UhvForged.charge(tool))
                    + " (the click takes the tool in no slot)");

            // charged: faster and harder, for starlight
            float dig = UhvForged.CORE.breakSpeed(p, tool, Blocks.stone, 0, 10f, power);
            double sp = UhvEffects.StarlightCore.speed(power);
            UhvForged.CORE.harvest(p, tool, null, power);
            double afterBlock = UhvForged.charge(tool);
            EntityZombie z = new EntityZombie(w);
            z.setPosition(x0 + 0.5, 5, z0 + 2.5);
            w.spawnEntityInWorld(z);
            float hit = UhvForged.CORE.attack(p, tool, z, 10f, power);
            double afterHit = UhvForged.charge(tool);
            check(
                Math.abs(dig - 10 * (1 + sp)) < 1e-3 && sp <= UhvConfig.coreSpeedCap + 1e-9
                    && near(afterBlock, UhvConfig.coreCapacity - UhvConfig.coreDrainBlock),
                "charged, it digs x" + String.format("%.2f", 1 + sp)
                    + " (at most x"
                    + (1 + UhvConfig.coreSpeedCap)
                    + ") for "
                    + f(UhvConfig.coreDrainBlock)
                    + " starlight a block");
            check(
                Math.abs(hit - 10 * (1 + UhvEffects.StarlightCore.damage(power))) < 1e-3
                    && near(afterHit, afterBlock - UhvConfig.coreDrainHit),
                "and hits for " + hit + " of 10, " + f(UhvConfig.coreDrainHit) + " starlight a hit");
            p.inventory.mainInventory[0] = tool;
            p.inventory.currentItem = 0;
            PlayerEvent.BreakSpeed bs = new PlayerEvent.BreakSpeed(p, Blocks.stone, 0, 10f, x0, 4, z0);
            MinecraftForge.EVENT_BUS.post(bs);
            check(bs.newSpeed > 10f, "through the Forge event too (mining speed 10 -> " + bs.newSpeed + ")");
            z.setDead();

            // out again, with its charge
            double charge = UhvForged.charge(tool);
            ItemStack old = ForgedTools.swap(tool, UhvForged.core(m, 0));
            check(
                old != null && ToolParts.kind(old) == UhvForged.CORE_STARLIGHT
                    && near(UhvForged.charge(old), charge)
                    && UhvForged.charge(tool) == 0,
                "swapped out, the core keeps its " + f(charge) + " starlight");
            List<String> tip = new ArrayList<>();
            UhvForged.CORE.tooltip(old, power, tip);
            check(!tip.isEmpty(), "the core's tooltip: " + (tip.isEmpty() ? "-" : tip.get(0)));

            // Cosmic Sunsteel
            if (ForgedMaterials.known(UhvForged.COSMIC)) {
                ItemStack cosmic = ForgedTools
                    .make(ToolParts.HEAD_PICKAXE, UhvForged.COSMIC, UhvForged.COSMIC, UhvForged.COSMIC);
                ToolStats cs = ForgedTools.stats(cosmic);
                Double cp = cs == null ? null : cs.traits.get(UhvForged.TRAIT_COSMIC);
                check(
                    cs != null && cp != null
                        && UhvEffects.Cosmic.mining(cp) <= UhvConfig.cosmicMiningCap + 1e-9
                        && cs.harvestLevel >= 9,
                    "a Cosmic Sunsteel pickaxe: harvest level " + (cs == null ? -1 : cs.harvestLevel)
                        + ", host tier "
                        + (cs == null ? -1 : cs.hostTier)
                        + ", cosmic power "
                        + (cp == null ? "-" : f(cp))
                        + " (capped at +"
                        + Math.round(UhvConfig.cosmicMiningCap * 100)
                        + "%)");
                int heads = 0;
                for (int k = 0; k <= ToolParts.HEAD_SWORD; k++) for (GTRecipe r : recipes(ToolParts.item, k))
                    if (r.mOutputs[0].hasTagCompound() && UhvForged.COSMIC.equals(
                        r.mOutputs[0].getTagCompound()
                            .getString(ToolParts.MATERIAL)))
                        heads++;
                check(heads == 4, "Cosmic Sunsteel heads in a UHV assembler (" + heads + " of 4)");
            } else log("NOTE Cosmic Sunsteel (Sorcery's Werkstoff) isn't in this pack: its parts are not tested");
            p.inventory.clearInventory(null, -1);
            done();
        }

        static Map<String, Double> traits(ItemStack tool) {
            ToolStats st = ForgedTools.stats(tool);
            return st == null ? java.util.Collections.emptyMap() : st.traits;
        }
    }
}
