package com.valier.magic.embers.uv;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

import com.valier.magic.compat.ValierTweaks;
import com.valier.magic.config.MagicConfig;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.bridge.TileEmberPrism;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.confluence.ConfluenceTier;
import com.valier.magic.embers.confluence.TileCelestialSocketingAltar;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.embers.hybrid.ItemRune;
import com.valier.magic.embers.hybrid.ItemRuneStencil;
import com.valier.magic.embers.hybrid.ItemSocketFrame;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.embers.hybrid.TileSocketingTable;
import com.valier.magic.embers.item.ItemEmberJar;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.energy.ember.IEmberItem;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketPower;
import com.valier.magic.socket.SocketSet;
import com.valier.magic.socket.SocketSets;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;
import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.test.SelfTests;

import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.interfaces.tileentity.IBasicEnergyContainer;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;

/**
 * The UV age's self-tests.
 * <ul>
 * <li>{@code embers.uv.reactor} (chunk 782, 610): placing the Starfire Reactor builds its ring of eight edges; with
 * ember only, or starlight only, it sends nothing and sleeps; with both for exactly three amps it sends 3 A of UV into
 * a GregTech UV hull on its top, never more EU than the Ember Dynamo and Starlight Generator would make from the same
 * ember and starlight, then stops and sleeps; its edges take ember and an Ember Prism's starlight for it; WAILA lines;
 * a perf line for its neighbour scan.</li>
 * <li>{@code embers.uv.charger} (chunk 784, 610): the Ember Charger Mk II fills a Mantle Jar in its slot and a Valier
 * item pipe takes it out; it fills a Grand Cartridge at no more than its rate; one pass charges every ember item a
 * player carries at once, split evenly; a charging session ends when the player is gone and it sleeps; the Grand
 * Cartridge holds 200 jars and pays for jar effects; WAILA; idle chargers sleep; a perf line for the inventory
 * pass.</li>
 * <li>{@code embers.uv.gear} (chunk 786, 610): the registries (neutronium runes and plates, the tier-8 frame, UV
 * augments, 8 sockets, the four cosmic sets of four); a UV assembler recipe for every UV item and every raised augment;
 * the Rune Scribe cuts a UV Rune of Eclipse from neutronium; the Celestial Socketing Altar raises a socket to UV with
 * the Eventide frame; Eclipse at night and by day; Nadir's fall and void rescue and its rest; each cosmic set's
 * capped bonus and its ember; a four-set active on a host when Sorcery's gems exist; nightfall stacks from kills at
 * night (through the death event), its capped bonus and its decay by day.</li>
 * </ul>
 */
final class UvTests {

    private UvTests() {}

    static void register() {
        SelfTests.register("embers.uv.reactor", Reactor::new);
        SelfTests.register("embers.uv.charger", Charger::new);
        SelfTests.register("embers.uv.gear", Gear::new);
    }

    static List<String> waila(TileBase te) {
        List<String> l = new ArrayList<>();
        EmbersWaila.lines(te, EmbersWaila.data(te), l, true);
        return l;
    }

    static boolean asleep(net.minecraft.world.World w, TileBase te) {
        return te != null && !MagicScheduler.INSTANCE.isScheduled(w, te);
    }

    static boolean hasAssembler(Item item, int meta) {
        for (GTRecipe gr : RecipeMaps.assemblerRecipes.getAllRecipes()) {
            if (gr.mOutputs == null) continue;
            for (ItemStack o : gr.mOutputs)
                if (o != null && o.getItem() == item && (meta < 0 || o.getItemDamage() == meta)) return true;
        }
        return false;
    }

    // ------------------------------------------------------------------------------------------------ reactor
    static final class Reactor extends UvStep {

        TileStarfireReactor a, b, c, d, e;
        TileEntity hull;
        TileEmberPrism prism;

        Reactor() {
            super(782, 610);
        }

        @Override
        public int timeoutTicks() {
            return 300;
        }

        TileStarfireReactor reactor(int x, int z) {
            put(x, 5, z, UvContent.starfireReactor, 0);
            BlockStarfireReactor.placeEdges(w, x, 5, z);
            return tile(x, 5, z, TileStarfireReactor.class);
        }

        @Override
        void setUp() throws Exception {
            double ea = TileStarfireReactor.emberPerAmp(), sa = TileStarfireReactor.starlightPerAmp();
            check(
                ea * EmbersConfig.euPerEmber + sa * SorceryConfig.euPerStarlight >= TileStarfireReactor.VOLTS - 1e-6,
                "an amp of UV costs at least what the Dynamo and the Generator would make it from (" + Math
                    .round(ea) + " ember + " + Math.round(sa) + " starlight for " + TileStarfireReactor.VOLTS + " EU)");

            // the working reactor, with a GregTech UV hull on its top (output facing up, so it takes from below)
            c = reactor(x0, z0);
            int edges = 0;
            for (int[] ed : com.valier.magic.embers.block.BlockEmberBore.EDGES) {
                TileStarfirePort port = tile(x0 + ed[0], 5, z0 + ed[1], TileStarfirePort.class);
                if (port != null && port.centre() == c) edges++;
            }
            check(c != null && edges == 8, "placing the Starfire Reactor builds its 8 edges, each finding the centre");
            FakePlayer p = player("EmbersUv");
            ItemStack hullItem = ItemList.Hull_UV.get(1);
            hullItem.tryPlaceItemIntoWorld(p, w, x0, 5, z0, 1, 0.5f, 1f, 0.5f);
            hull = w.getTileEntity(x0, 6, z0);
            placed.add(new int[] { x0, 6, z0 });
            if (hull instanceof IGregTechTileEntity g) g.setFrontFacing(ForgeDirection.UP);
            check(hull instanceof IGregTechTileEntity, "a GregTech UV hull stands on the reactor");
            // exactly three amps' worth of both, upkeep included
            c.addEmber(3 * (ea + UvConfig.reactorUpkeepEmber) + 1, false);
            c.starlight.addStarlight(3 * (sa + UvConfig.reactorUpkeepStarlight) + 1, false);

            // ember only; starlight only; nothing (idle)
            a = reactor(x0 - 5, z0 - 4);
            a.addEmber(10 * ea, false);
            b = reactor(x0 + 5, z0 - 4);
            b.starlight.addStarlight(10 * sa, false);
            e = reactor(x0 + 5, z0 + 4);

            // edges as inputs: ember through an edge, an Ember Prism's starlight pushed into one
            d = reactor(x0 - 5, z0 + 4);
            TileStarfirePort north = tile(x0 - 5, 5, z0 + 3, TileStarfirePort.class);
            double in = north == null ? 0 : north.addEmber(5000, false);
            check(
                Math.abs(in - 5000) < 1e-6 && Math.abs(d.getEmber() - 5000) < 1e-6,
                "an edge takes ember for the centre");
            put(x0 - 7, 5, z0 + 4, Content.emberPrism, 0);
            prism = tile(x0 - 7, 5, z0 + 4, TileEmberPrism.class);
            prism.addEmber(EmbersConfig.prismEmberCapacity, false);

            // perf: the ring's neighbour scan (30 positions)
            long t0 = System.nanoTime();
            for (int i = 0; i < 1000; i++) d.scan();
            double us = (System.nanoTime() - t0) / 1000.0 / 1000.0;
            check(us < 200, "PERF the Starfire Reactor's neighbour scan costs " + String.format("%.2f", us) + " us");
        }

        @Override
        void step(int t) throws Exception {
            if (t != 80) return;
            check(
                c.ampsOut == 3 && c.euOut == 3 * TileStarfireReactor.VOLTS,
                "with both energies for three amps it sent exactly 3 A of UV (" + c.euOut + " EU)");
            long stored = hull instanceof IBasicEnergyContainer h ? h.getStoredEU() : -1;
            check(stored > 0, "into the UV hull above it (" + stored + " EU stored)");
            double routes = TileStarfireReactor.routesEu(c.emberSpent, c.starlightSpent);
            check(
                routes >= c.euOut,
                "never cheaper: the Dynamo and the Generator would make " + Math.round(routes)
                    + " EU from what it burnt, it made "
                    + c.euOut);
            check(
                c.affordableAmps() == 0 && c.state != 0 && asleep(w, c),
                "then it stopped, with less than an amp left, and sleeps: no meltdown");
            check(
                a.euOut == 0 && a.state == 2 && asleep(w, a),
                "with ember only it sends nothing, says it lacks starlight, and sleeps");
            check(
                b.euOut == 0 && b.state == 1 && asleep(w, b),
                "with starlight only it sends nothing, says it lacks ember, and sleeps");
            check(asleep(w, e), "an idle reactor sleeps");
            check(
                d.starlightPorts() >= 1 && d.getStarlight() > 0,
                "an Ember Prism beside an edge is found (" + d.starlightPorts()
                    + " store) and its starlight reaches the centre ("
                    + TileBase.fmt(d.getStarlight())
                    + ")");
            TileStarfirePort edge = tile(x0 + 1, 5, z0, TileStarfirePort.class);
            check(
                !waila(c).isEmpty() && edge != null && !waila(edge).isEmpty(),
                "WAILA has lines for the reactor and its edges");
            // breaking an edge breaks the whole ring
            w.func_147480_a(x0 - 5, 5, z0 + 3, false);
            check(
                w.getBlock(x0 - 5, 5, z0 + 4) != UvContent.starfireReactor
                    && w.getBlock(x0 - 4, 5, z0 + 4) != UvContent.starfireEdge,
                "breaking an edge breaks the reactor and its other edges");
            done();
        }
    }

    // ------------------------------------------------------------------------------------------------ charger
    static final class Charger extends UvStep {

        TileEmberChargerMk2 charger, session, idle;
        IInventory chest;
        ItemStack cartridge;
        double cartridgeAt;

        Charger() {
            super(784, 610);
        }

        @Override
        public int timeoutTicks() {
            return 300;
        }

        static double ember(ItemStack s) {
            return ((IEmberItem) s.getItem()).getEmber(s);
        }

        @Override
        void setUp() throws Exception {
            ItemEmberJar jarItem = (ItemEmberJar) Content.emberJar;
            ItemGrandCartridge cart = (ItemGrandCartridge) UvContent.grandCartridge;
            check(
                cart.getEmberCapacity(new ItemStack(cart)) >= 100 * EmbersConfig.jarCapacity,
                "a Grand Cartridge holds " + Math.round(UvConfig.cartridgeCapacity) + " ember, 100 jars or more");

            // the charger with a Mantle Jar in its slot, a Valier item pipe on it into a chest
            put(x0, 5, z0, UvContent.emberChargerMk2, 0);
            charger = tile(x0, 5, z0, TileEmberChargerMk2.class);
            charger.addEmber(1_000_000, false);
            charger.setInventorySlotContents(TileEmberChargerMk2.IN, new ItemStack(Content.emberJar));
            if (ValierTweaks.loaded()) {
                TileEntity pipe = ValierTweaks.pipe(w, x0, 6, z0, false, 0, OWNER);
                placed.add(new int[] { x0, 6, z0 });
                put(x0, 7, z0, Blocks.chest, 0);
                chest = (IInventory) w.getTileEntity(x0, 7, z0);
                check(
                    ValierTweaks.face(pipe, ForgeDirection.DOWN, "EXTRACT", null, 0)
                        && ValierTweaks.face(pipe, ForgeDirection.UP, "INSERT", null, 0),
                    "a Valier item pipe joins the Ember Charger Mk II (Pull) and a chest");
            } else log("NOTE Valier Tweaks isn't loaded: the pipe on the charger is not tested");

            // one pass over a player's inventory: two jars and a cartridge, all at once
            FakePlayer p = player("EmbersUvCharge");
            p.inventory.clearInventory(null, -1);
            ItemStack j0 = new ItemStack(Content.emberJar), j1 = new ItemStack(Content.emberJar),
                c0 = new ItemStack(cart);
            jarItem.addEmber(j1, EmbersConfig.jarCapacity - 500, false);
            p.inventory.mainInventory[3] = j0;
            p.inventory.mainInventory[10] = j1;
            p.inventory.mainInventory[20] = c0;
            put(x0 - 5, 5, z0 - 5, UvContent.emberChargerMk2, 0);
            TileEmberChargerMk2 hand = tile(x0 - 5, 5, z0 - 5, TileEmberChargerMk2.class);
            hand.addEmber(100_000, false);
            double budget = 30_000;
            double given = hand.chargeInventory(p, budget);
            double expectCart = budget - EmbersConfig.jarCapacity - 500;
            check(
                hand.lastCount == 3 && Math.abs(given - budget) < 1e-6
                    && Math.abs(ember(j0) - EmbersConfig.jarCapacity) < 1e-6
                    && Math.abs(ember(j1) - EmbersConfig.jarCapacity) < 1e-6
                    && Math.abs(ember(c0) - expectCart) < 1e-6,
                "one pass charged all 3 ember items at once: both jars full, the cartridge " + TileBase.fmt(ember(c0)));
            check(Math.abs(hand.getEmber() - (100_000 - budget)) < 1e-6, "from the charger's store");
            // the cartridge pays for jar effects
            p.inventory.mainInventory[3] = null;
            p.inventory.mainInventory[10] = null;
            boolean paid = EmberItems.take(p, 1000, false);
            check(paid && Math.abs(ember(c0) - (expectCart - 1000)) < 1e-6, "a Grand Cartridge pays for jar effects");
            // perf: a full inventory of mixed items
            for (int i = 0; i < 36; i++) p.inventory.mainInventory[i] = i % 3 == 0 ? new ItemStack(Content.emberJar)
                : new ItemStack(Items.iron_ingot, 16);
            hand.addEmber(1_000_000, false);
            long t0 = System.nanoTime();
            for (int i = 0; i < 1000; i++) hand.chargeInventory(p, 0);
            double us = (System.nanoTime() - t0) / 1000.0 / 1000.0;
            check(us < 50, "PERF a pass over a full inventory costs " + String.format("%.2f", us) + " us");

            // a session for a player who isn't in the world ends, and the charger sleeps
            put(x0 + 5, 5, z0 - 5, UvContent.emberChargerMk2, 0);
            session = tile(x0 + 5, 5, z0 - 5, TileEmberChargerMk2.class);
            session.addEmber(10_000, false);
            p.inventory.clearInventory(null, -1);
            p.inventory.currentItem = 0;
            p.setSneaking(true);
            check(session.use(p), "sneak-right-click with an empty hand starts charging your inventory");
            p.setSneaking(false);
            check(!session.use(p), "without sneaking it doesn't (the hand takes items instead)");

            put(x0 + 5, 5, z0 + 5, UvContent.emberChargerMk2, 0);
            idle = tile(x0 + 5, 5, z0 + 5, TileEmberChargerMk2.class);
        }

        @Override
        void step(int t) throws Exception {
            if (t == 40) {
                ItemStack out = charger.getStackInSlot(TileEmberChargerMk2.OUT);
                int piped = 0;
                if (chest != null) for (int i = 0; i < chest.getSizeInventory(); i++) {
                    ItemStack s = chest.getStackInSlot(i);
                    if (s != null && s.getItem() == Content.emberJar
                        && Math.abs(ember(s) - EmbersConfig.jarCapacity) < 1e-6) piped++;
                }
                boolean full = piped == 1 || out != null && Math.abs(ember(out) - EmbersConfig.jarCapacity) < 1e-6;
                check(charger.filled == 1 && full, "the charger filled the Mantle Jar in its slot and moved it out");
                if (chest != null) check(piped == 1, "and the Valier pipe took the full jar out");
                cartridge = new ItemStack(UvContent.grandCartridge);
                charger.setInventorySlotContents(TileEmberChargerMk2.IN, cartridge);
                cartridgeAt = charger.given;
            }
            if (t == 100) {
                ItemStack in = charger.getStackInSlot(TileEmberChargerMk2.IN);
                double got = in == null ? 0 : ember(in);
                check(
                    got >= UvConfig.chargerRate - 1e-6 && got <= 4 * UvConfig.chargerRate + 1e-6
                        && Math.abs(charger.given - cartridgeAt - got) < 1e-3,
                    "in 3 s it put " + TileBase.fmt(got)
                        + " ember into a Grand Cartridge: no more than "
                        + Math.round(UvConfig.chargerRate)
                        + " a second");
                check(
                    session.chargingPlayer() == null && asleep(w, session),
                    "a session ends without its player, then the charger sleeps");
                check(asleep(w, idle), "an idle charger sleeps");
                check(!waila(charger).isEmpty() && !waila(idle).isEmpty(), "WAILA has lines for the charger");
                done();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ gear
    static final class Gear extends UvStep {

        FakePlayer p;
        TileRuneScribe scribe;
        TileCelestialSocketingAltar altar;
        long savedTime;

        Gear() {
            super(786, 610);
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

        static double jarEmber(ItemStack j) {
            return ((ItemEmberJar) Content.emberJar).getEmber(j);
        }

        @Override
        void setUp() throws Exception {
            p = player("EmbersUvGear");
            p.inventory.clearInventory(null, -1);
            savedTime = w.getWorldTime();

            // registries
            check(
                UvContent.eclipseType.kind == SocketKind.RUNE && SocketTypes.get("embers.rune_eclipse") != null
                    && SocketTypes.get("embers.rune_nadir") != null,
                "the neutronium runes Eclipse and Nadir are registered");
            check(
                ItemAugment.CRAFTED_TIERS >= 9 && ItemRune.maxTier >= 8
                    && ItemSocketFrame.CRAFTED.contains(8)
                    && Integer.valueOf(8)
                        .equals(TileRuneScribe.PLATES.get("plateNeutronium"))
                    && MagicConfig.socketMaxSlots >= 8,
                "augments reach UV, neutronium plates cut UV runes, the tier-8 frame is listed, hosts reach 8 sockets");
            int sets = 0;
            for (SocketSet s : new SocketSet[] { UvContent.umbralHunt, UvContent.eventHorizon, UvContent.stellarForge,
                UvContent.starstride }) {
                int emb = 0, sor = 0;
                for (String id : s.typeIds) {
                    if (id.startsWith("embers.")) emb++;
                    if (id.startsWith("sorcery.gem.")) sor++;
                }
                if (SocketSets.get(s.id) == s && s.typeIds.length == 4 && emb == 2 && sor == 2) sets++;
            }
            check(sets == 4, "four cosmic sets of four are registered, each two Embers socketables and two gems");
            ItemStack rune = ItemRuneStencil.runeOf(new ItemStack(Content.runeStencil, 1, UvContent.stencilEclipse), 8);
            check(
                rune != null && rune.getItem() == UvContent.runeEclipse && rune.getItemDamage() == 8,
                "the Eclipse stencil cuts a UV rune");

            // the UV assembler recipes
            Item[] items = { UvContent.starfireCore, UvContent.grandCartridge,
                Item.getItemFromBlock(UvContent.starfireReactor), Item.getItemFromBlock(UvContent.emberChargerMk2) };
            int found = 0;
            for (Item it : items) if (hasAssembler(it, -1)) found++;
            check(
                found == items.length,
                "a UV assembler recipe for the core, cartridge, reactor and charger (" + found + ")");
            int raised = 0;
            for (Item a : UvRecipes.RAISED) if (hasAssembler(a, 8)) raised++;
            check(
                hasAssembler(Content.socketFrame, 8) && raised == UvRecipes.RAISED.size()
                    && UvRecipes.RAISED.contains(Content.superheater),
                "the Eventide frame and " + raised + " augments raised to UV have UV assembler recipes");

            // the Rune Scribe: neutronium plates and the Eclipse stencil
            put(x0 - 6, 5, z0 - 6, Content.runeScribe, 0);
            scribe = tile(x0 - 6, 5, z0 - 6, TileRuneScribe.class);
            double re = TileRuneScribe.emberCost(8), rs = TileRuneScribe.starlightCost(8);
            check(
                scribe.getEmberCapacity() >= re && scribe.getStarlightStorage(ForgeDirection.UNKNOWN)
                    .getMaxStarlight() >= rs,
                "the Rune Scribe has room for a UV rune's " + Math.round(re)
                    + " ember and "
                    + Math.round(rs)
                    + " starlight");
            scribe.addEmber(re, false);
            scribe.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(rs, false);
            ItemStack neu = GTOreDictUnificator.get(OrePrefixes.plate, Materials.Neutronium, 2);
            check(neu != null && TileRuneScribe.tierOf(neu) == 8, "a GT neutronium plate makes a UV rune");
            scribe.setInventorySlotContents(TileRuneScribe.PLATE, neu);
            scribe.setInventorySlotContents(
                TileRuneScribe.STENCIL,
                new ItemStack(Content.runeStencil, 1, UvContent.stencilEclipse));
            scribe.wake();

            // the Celestial Socketing Altar raises a socket to UV with the Eventide frame
            put(x0 + 6, 5, z0 - 6, ConfluenceTier.celestialAltar, 0);
            altar = tile(x0 + 6, 5, z0 - 6, TileCelestialSocketingAltar.class);
            altar.setInventorySlotContents(TileSocketingTable.HOST, host(new ItemStack(Items.diamond_pickaxe), 2));
            altar.setInventorySlotContents(TileSocketingTable.PART, new ItemStack(Content.socketFrame, 1, 8));
            altar.addEmber(2 * TileSocketingTable.emberCost(8), false);
            altar.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(2 * TileSocketingTable.starlightCost(8), false);
            altar.wake();

            ItemStack sword = host(new ItemStack(Items.diamond_sword), 1);
            double power = SocketPower.power(8, 1, 3); // a UV rune in a diamond host
            EntitySpider spider = new EntitySpider(w);
            spider.setPosition(x0 + 0.5, 5, z0 + 2.5);
            w.spawnEntityInWorld(spider);

            // Rune of Eclipse: night and day
            w.setWorldTime(18000);
            boolean night = UvEffects.isNight(w);
            float atNight = UvContent.ECLIPSE.attack(p, sword, spider, 10, power);
            ItemStack j = jar(1000);
            UvContent.ECLIPSE.tick(p, sword, true, power);
            double paidNight = 1000 - jarEmber(j);
            w.setWorldTime(6000);
            boolean day = UvEffects.isDay(w) && !UvEffects.isNight(w);
            float byDay = UvContent.ECLIPSE.attack(p, sword, spider, 10, power);
            UvContent.ECLIPSE.tick(p, sword, true, power);
            double paidDay = 1000 - paidNight - jarEmber(j);
            check(
                night && day && Math.abs(atNight - 10 * (1 + UvEffects.Eclipse.damage(power))) < 1e-3 && byDay == 10,
                "Eclipse: 10 damage is " + atNight + " at midnight, 10 at noon");
            check(
                Math.abs(paidNight - UvConfig.eclipseSpeedEmber) < 1e-6 && paidDay < 1e-6,
                "its night speed costs " + Math.round(UvConfig.eclipseSpeedEmber) + " ember a second, nothing by day");
            check(
                UvEffects.Eclipse.damage(1e6) == UvConfig.eclipseDamageCap,
                "and its damage is capped at +" + Math.round(UvConfig.eclipseDamageCap * 100) + "%");

            // Rune of Nadir
            check(
                UvContent.NADIR.defend(p, sword, DamageSource.fall, 10, power) == 0
                    && UvContent.NADIR.defend(p, sword, DamageSource.generic, 10, power) == 10,
                "Nadir: no fall damage, other damage as usual");
            UvEffects.Nadir.clear(p);
            UvEffects.Nadir.remember(p, x0, 4, z0);
            p.setPosition(x0 + 0.5, 80, z0 + 0.5);
            check(
                UvContent.NADIR.defend(p, sword, DamageSource.outOfWorld, 10, power) == 10,
                "above the void, void damage (/kill) is not stopped");
            p.setPosition(x0 + 0.5, -20, z0 + 0.5);
            int rescues = UvContent.NADIR.rescues;
            float voidHit = UvContent.NADIR.defend(p, sword, DamageSource.outOfWorld, 4, power);
            check(
                voidHit == 0 && UvContent.NADIR.rescues == rescues + 1
                    && Math.abs(p.posY - 5.05) < 0.01
                    && Math.abs(p.posX - (x0 + 0.5)) < 0.01,
                "in the void it lifted the player back onto the last safe block (y " + String.format("%.2f", p.posY)
                    + ")");
            p.setPosition(x0 + 0.5, -20, z0 + 0.5);
            check(
                UvContent.NADIR.defend(p, sword, DamageSource.outOfWorld, 4, power) == 4
                    && UvEffects.Nadir.restsUntil(p) > w.getTotalWorldTime(),
                "then rests " + UvConfig.nadirCooldown / 20 + " s: a second fall is not caught");
            UvEffects.Nadir.clear(p);
            p.setPosition(x0 + 0.5, 5, z0 + 0.5);

            // cosmic sets, called directly, with and without ember
            p.inventory.mainInventory[8] = null;
            float uNo = UvContent.UMBRAL.attack(p, sword, spider, 10, power);
            j = jar(1000);
            float uYes = UvContent.UMBRAL.attack(p, sword, spider, 10, power);
            check(
                uNo == 10 && Math.abs(uYes - 10 * (1 + UvEffects.UmbralHunt.bonus(power))) < 1e-3
                    && Math.abs(1000 - UvConfig.cosmicEmber - jarEmber(j)) < 1e-6
                    && UvEffects.UmbralHunt.bonus(1e6) == UvConfig.umbralCap,
                "Umbral Hunt: 10 damage is " + uYes + " for " + Math.round(UvConfig.cosmicEmber) + " ember, capped");
            float hz = UvContent.HORIZON.defend(p, sword, DamageSource.causeMobDamage(spider), 10, power);
            check(
                Math.abs(hz - 10 * (1 - UvEffects.EventHorizon.cut(power))) < 1e-3
                    && UvEffects.EventHorizon.cut(1e6) == UvConfig.horizonCap
                    && spider.isPotionActive(net.minecraft.potion.Potion.moveSlowdown),
                "Event Horizon: a 10-damage bite is " + hz + ", capped, and the biter is slowed");
            UvContent.FORGE.fuel.reset(p);
            float slow = UvContent.FORGE.breakSpeed(p, sword, Blocks.stone, 0, 1f, power);
            UvContent.FORGE.tick(p, sword, false, power);
            float fast = UvContent.FORGE.breakSpeed(p, sword, Blocks.stone, 0, 1f, power);
            check(
                slow == 1f && Math.abs(fast - (1 + UvEffects.StellarForge.bonus(power))) < 1e-4
                    && UvEffects.StellarForge.bonus(1e6) == UvConfig.forgeCap,
                "Stellar Forge: mining x" + fast + " once its ember is paid, capped");
            UvContent.STRIDE.fuel.reset(p);
            float fallNo = UvContent.STRIDE.defend(p, sword, DamageSource.fall, 10, power);
            UvContent.STRIDE.tick(p, sword, true, power);
            float fallYes = UvContent.STRIDE.defend(p, sword, DamageSource.fall, 10, power);
            check(
                fallNo == 10 && Math.abs(fallYes - 10 * (1 - UvConfig.strideFallCut)) < 1e-4,
                "Starstride: once its ember is paid, a 10-damage fall is " + fallYes);

            // a cosmic set at work on a host, when Sorcery's gems are in the build
            SocketSet umbral = UvContent.umbralHunt;
            boolean gems = true;
            for (String id : umbral.typeIds) gems &= SocketTypes.get(id) != null;
            if (gems) {
                ItemStack h = host(new ItemStack(Items.diamond_sword), 2);
                SocketHosts.raiseSocket(h, 8);
                SocketHosts.raiseSocket(h, 8);
                temper(h, 2);
                SocketHosts.raiseSocket(h, 8);
                SocketHosts.raiseSocket(h, 8);
                int in = 0;
                for (String id : umbral.typeIds) {
                    SocketType ty = SocketTypes.get(id);
                    if (SocketHosts.insert(h, ty.stack(8, 1, 0))) in++;
                }
                boolean active = false;
                for (SocketHosts.Active act : SocketHosts.effects(h)) active |= act.set == umbral;
                check(in == 4 && active, "Umbral Hunt is active on a four-socket UV host holding its four socketables");
            } else log("NOTE Sorcery's constellation gems aren't registered: a cosmic set on a host is not tested");

            // nightfall: Eventide parts carry it; a forged tool with the trait stacks kills at night
            boolean eventide = false;
            for (ForgedMaterials.MaterialTrait mt : ForgedMaterials.traits("Eventide"))
                eventide |= UvContent.NIGHTFALL_ID.equals(mt.id) && mt.level == UvConfig.nightfallLevel;
            check(
                eventide && ToolTraits.effect(UvContent.NIGHTFALL_ID) == UvContent.NIGHTFALL,
                "Eventide parts carry the nightfall trait (level " + UvConfig.nightfallLevel + ")");
            if (ForgedMaterials.known("Eventide")) {
                ItemStack ev = ForgedTools.make(ToolParts.HEAD_SWORD, "Eventide", "Eventide", "Eventide");
                check(ev != null && UvEvents.hasNightfall(ev), "an Eventide sword has nightfall");
                if (ev != null) check(
                    SocketHosts.maxSlotsEver(ev) == 8,
                    "and can open 8 sockets (" + SocketHosts.maxSlotsEver(ev) + ")");
            } else log("NOTE Eventide has no tool stats in this build: the Eventide sword itself is not tested");
            ItemStack head = ToolParts.make(ToolParts.HEAD_SWORD, "Steel");
            ToolTraits.add(head, UvContent.NIGHTFALL_ID, UvConfig.nightfallLevel);
            ItemStack tool = ForgedTools
                .assemble(head, ToolParts.make(ToolParts.BINDING, "Steel"), ToolParts.make(ToolParts.HANDLE, "Steel"));
            check(tool != null && UvEvents.hasNightfall(tool), "a steel sword with a nightfall head has the trait");
            if (tool != null) {
                p.inventory.mainInventory[0] = tool;
                p.inventory.currentItem = 0;
                w.setWorldTime(18000);
                int stacked = UvEvents.stacked;
                UvEvents.INSTANCE.death(new LivingDeathEvent(spider, DamageSource.causePlayerDamage(p)));
                UvEvents.INSTANCE.death(new LivingDeathEvent(spider, DamageSource.causePlayerDamage(p)));
                int night2 = UvEffects.Nightfall.stacks(tool);
                w.setWorldTime(6000);
                UvEvents.INSTANCE.death(new LivingDeathEvent(spider, DamageSource.causePlayerDamage(p)));
                check(
                    night2 == 2 && UvEffects.Nightfall.stacks(tool) == 2 && UvEvents.stacked == stacked + 2,
                    "nightfall: two kills at night give two stacks, a kill by day none");
                double tp = 0;
                for (com.valier.magic.embers.forged.ToolStats.Active act : ForgedTools.stats(tool).actives)
                    if (UvContent.NIGHTFALL_ID.equals(act.id)) tp = act.power;
                float nf = UvContent.NIGHTFALL.attack(p, tool, spider, 10, tp);
                check(
                    Math.abs(nf - 10 * (1 + UvEffects.Nightfall.bonus(2, tp))) < 1e-3 && nf > 10,
                    "with 2 stacks a 10-damage blow is " + nf);
                long now = w.getTotalWorldTime();
                for (int i = 0; i < 20; i++) UvEffects.Nightfall.kill(tool, true, now);
                check(
                    UvEffects.Nightfall.stacks(tool) == UvConfig.nightfallMaxStacks
                        && UvEffects.Nightfall.bonus(1000, 1e6)
                            <= UvConfig.nightfallMaxStacks * UvConfig.nightfallStackCap + 1e-9,
                    "stacks stop at " + UvConfig.nightfallMaxStacks
                        + " and the bonus at +"
                        + Math.round(UvConfig.nightfallMaxStacks * UvConfig.nightfallStackCap * 100)
                        + "%");
                for (int i = 0; i < UvConfig.nightfallDecaySeconds; i++)
                    UvContent.NIGHTFALL.second(p, tool, true, now + i * 20);
                int afterDay = UvEffects.Nightfall.stacks(tool);
                UvContent.NIGHTFALL.second(p, tool, false, now + 30000);
                check(
                    afterDay == UvConfig.nightfallMaxStacks - 1 && UvEffects.Nightfall.stacks(tool) == 0,
                    "a stack fades every " + UvConfig.nightfallDecaySeconds
                        + " s of daylight in hand, and all after a day unused");
            }
            w.setWorldTime(savedTime);
            p.inventory.clearInventory(null, -1);
            spider.setDead();
        }

        @Override
        void step(int t) {
            if (t != 60) return;
            ItemStack rune = scribe.getStackInSlot(TileRuneScribe.OUT);
            check(
                rune != null && rune.getItem() == UvContent.runeEclipse && rune.getItemDamage() == 8,
                "the Rune Scribe cut a UV Rune of Eclipse from neutronium");
            ItemStack out = altar.getStackInSlot(TileSocketingTable.OUT);
            check(
                altar.raised == 1 && out != null && SocketHosts.highestSocketTier(out) == 8,
                "the Celestial Socketing Altar raised a socket to UV (socket tier IX) with the Eventide frame");
            done();
        }

        @Override
        public void cleanup() {
            if (w != null && savedTime != 0) w.setWorldTime(savedTime);
            super.cleanup();
        }
    }
}
