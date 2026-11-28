package com.valier.magic.embers.test;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.bridge.TileEmberPrism;
import com.valier.magic.embers.bridge.TileStarfireHearth;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.compat.EmbersWailaProvider;
import com.valier.magic.embers.hybrid.TileDawnstoneAnvil;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.embers.hybrid.TileSocketingTable;
import com.valier.magic.embers.hybrid.TileStarforge;
import com.valier.magic.embers.tile.TileActivatorBottom;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.embers.tile.TileBore;
import com.valier.magic.embers.tile.TileCopperCell;
import com.valier.magic.embers.tile.TileEmberDynamo;
import com.valier.magic.embers.tile.TileEmberKindler;
import com.valier.magic.embers.tile.TileEmitter;
import com.valier.magic.embers.tile.TileMelterBottom;
import com.valier.magic.embers.tile.TileMelterTop;
import com.valier.magic.embers.tile.TileMixerBottom;
import com.valier.magic.embers.tile.TileReceiver;
import com.valier.magic.embers.tile.TileStampBase;
import com.valier.magic.embers.tile.TileStamper;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.test.SelfTests;

import cpw.mods.fml.common.Loader;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;

/**
 * {@code embers.waila}: what WAILA shows for every Embers block, called the way WAILA calls it (server data while
 * looked at, then the player's lines, more while sneaking), with no WAILA needed. Ember and flows on a cell and a
 * receptor; the Bore's density, depth and fuel; the Activator's burn; an emitter's target and redstone; the Melter's
 * recipe; the Mixer's four tanks; the Stamper's next stamp; the Dynamo's and Kindler's EU/t; the Prism's and Hearth's
 * starlight rates; the next job and its cost on the Socketing Table, Rune Scribe and Starforge; the anvil's next
 * strike; how long a look costs. With WAILA loaded: the provider is registered for them all, and its NBT and body
 * methods give the same lines. Chunk 744, 600.
 */
final class EmbersWailaTests {

    private EmbersWailaTests() {}

    static void register() {
        SelfTests.register("embers.waila", Waila::new);
    }

    /** What WAILA would show: the server's data, then the player's lines. */
    static List<String> lines(TileEntity te, boolean sneaking) {
        NBTTagCompound t = EmbersWaila.data(te);
        List<String> out = new ArrayList<>();
        EmbersWaila.lines(te, t, out, sneaking);
        return out;
    }

    static boolean has(List<String> lines, String text) {
        for (String l : lines) if (l.contains(text)) return true;
        return false;
    }

    static final class Waila extends EmbersStep {

        boolean translated;
        TileCopperCell cell;
        TileReceiver rec;
        TileEmberDynamo dyn;
        TileEmberKindler kin;
        TileEmberPrism prism;
        TileStarfireHearth hearth;
        final List<TileBase> all = new ArrayList<>();
        final List<String> every = new ArrayList<>();

        Waila() {
            super(744, 600);
        }

        @Override
        public int timeoutTicks() {
            return 200;
        }

        <T extends TileBase> T at(int x, int y, int z, Class<T> c) {
            T te = tile(x, y, z, c);
            if (te != null) all.add(te);
            return te;
        }

        void ok(boolean pass, String what) {
            check(pass, what);
        }

        /** A line with {@code text}; without the Valier lang on the server, only that there are lines. */
        void shows(List<String> l, String text, String what) {
            if (translated) check(has(l, text), what + ": " + l);
            else check(!l.isEmpty(), what + " (" + l.size() + " lines, untranslated)");
        }

        List<String> look(TileEntity te, boolean sneaking) {
            List<String> l = lines(te, sneaking);
            every.addAll(l);
            return l;
        }

        @Override
        void setUp() throws Exception {
            translated = !EmbersWaila.tr("hybrid.idle")
                .startsWith("valiermagic.");
            if (!translated) log("the server has no Valier lang loaded: lines are checked by their numbers only");
            FakePlayer p = player("EmbersWaila");

            // ember and flow: a Copper Cell filled now
            put(x0 - 6, 5, z0 - 6, Content.copperCell, 0);
            cell = at(x0 - 6, 5, z0 - 6, TileCopperCell.class);
            cell.addEmber(5000, false);
            NBTTagCompound d = EmbersWaila.data(cell);
            check(
                d != null && d.getDouble("E") == 5000
                    && d.getDouble("EC") == cell.getEmberCapacity()
                    && d.getDouble("In") == 5000,
                "a Copper Cell sends its ember, capacity and the ember that came in this second");
            List<String> l = look(cell, false);
            shows(l, TileBase.fmt(cell.getEmberCapacity()), "and its lines show them");
            check(EmbersWaila.data(w.getTileEntity(x0 - 6, 4, z0 - 6)) == null, "a plain block has no Embers data");
            put(x0 - 5, 5, z0 - 6, Content.emberDial, 5); // on the cell's east face
            List<String> dial = new ArrayList<>();
            EmbersWaila.dialLines(w, x0 - 5, 5, z0 - 6, dial);
            shows(dial, "5000", "an Ember Dial (no tile entity) shows the cell it reads");

            // a receptor that caught a burst
            put(x0 - 4, 5, z0 - 6, Content.receiver, 1);
            rec = at(x0 - 4, 5, z0 - 6, TileReceiver.class);
            rec.receivePacket(100);
            d = EmbersWaila.data(rec);
            check(d.getDouble("In") == 100 && d.getInteger("Caught") == 1, "a receptor counts the burst it caught");
            check(
                look(rec, true).size() > look(rec, false).size(),
                "sneaking shows more (bursts caught, the flow line)");

            // Bore: deep enough, coal in
            put(x0 - 2, 5, z0 - 6, Content.emberBore, 0);
            TileBore bore = at(x0 - 2, 5, z0 - 6, TileBore.class);
            bore.setInventorySlotContents(TileBore.FUEL, new ItemStack(Items.coal, 2));
            d = EmbersWaila.data(bore);
            check(
                d.getBoolean("Deep") && d.getInteger("MaxY") == EmbersConfig.boreMaxY
                    && d.hasKey("Dens")
                    && d.getFloat("Dens") >= 0,
                "the Bore sends its depth check, density (" + d.getFloat("Dens") + ") and fuel");
            l = look(bore, false);
            shows(l, TileBase.pct(d.getFloat("Dens")), "and shows the density");

            // Activator: an Ember Crystal burning
            put(x0, 5, z0 - 6, Content.activator, 0);
            put(x0, 6, z0 - 6, Content.activator, 1);
            TileActivatorBottom act = at(x0, 5, z0 - 6, TileActivatorBottom.class);
            at(x0, 6, z0 - 6, com.valier.magic.embers.tile.TileActivatorTop.class);
            act.setInventorySlotContents(0, new ItemStack(Content.crystalEmber));
            d = EmbersWaila.data(act);
            check(d.hasKey("Burn") && d.getDouble("V") == 2400, "the Activator sends what it burns and its ember");
            shows(look(act, false), "2400", "and shows it");

            // emitter: no target, then a target without redstone
            put(x0 + 2, 5, z0 - 6, Content.emitter, 1);
            TileEmitter em = at(x0 + 2, 5, z0 - 6, TileEmitter.class);
            d = EmbersWaila.data(em);
            check(!d.getBoolean("T") && !d.getBoolean("Pow"), "an unlinked emitter says so");
            em.setTarget(x0 - 4, 5, z0 - 6);
            l = look(em, false);
            shows(l, (x0 - 4) + ", 5, " + (z0 - 6), "a linked one shows its target");
            if (translated) check(has(l, "redstone"), "and that it needs a redstone signal");

            // Melter: a copper ingot in the top
            put(x0 + 4, 4, z0 - 6, Content.melter, 0);
            put(x0 + 4, 5, z0 - 6, Content.melter, 1);
            TileMelterBottom mb = at(x0 + 4, 4, z0 - 6, TileMelterBottom.class);
            TileMelterTop mt = at(x0 + 4, 5, z0 - 6, TileMelterTop.class);
            mt.setInventorySlotContents(0, EmbersSelfTests.gt(OrePrefixes.ingot, Materials.Copper));
            d = EmbersWaila.data(mb);
            check(
                d.hasKey("Melt") && EmbersSelfTests.molten("Copper") != null
                    && EmbersSelfTests.molten("Copper")
                        .getName()
                        .equals(d.getString("F")),
                "the Melter sends its recipe: copper ingot into " + d.getString("F"));
            look(mb, true);
            check(
                EmbersWaila.data(mt)
                    .getTagList("Tanks", 10)
                    .tagCount() == 1,
                "the Melter's top sends its tank");
            look(mt, false);

            // Mixer: four side tanks
            put(x0 + 6, 4, z0 - 6, Content.mixer, 0);
            put(x0 + 6, 5, z0 - 6, Content.mixer, 1);
            TileMixerBottom mix = at(x0 + 6, 4, z0 - 6, TileMixerBottom.class);
            at(x0 + 6, 5, z0 - 6, com.valier.magic.embers.tile.TileMixerTop.class);
            mix.fill(ForgeDirection.NORTH, new FluidStack(EmbersSelfTests.molten("Copper"), 144), true);
            d = EmbersWaila.data(mix);
            check(
                d.getTagList("Tanks", 10)
                    .tagCount() == 4,
                "the Mixer sends its four tanks");
            l = look(mix, true);
            shows(l, "144", "and shows the copper in one");

            // Stamper over a Stamp Base and bin (as embers.stamper)
            put(x0 - 6, 6, z0 + 6, Content.bin, 0);
            put(x0 - 6, 7, z0 + 6, Content.stampBase, 0);
            put(x0 - 6, 9, z0 + 6, Content.stamper, 0); // facing down
            put(x0 - 6, 10, z0 + 6, Blocks.stone, 0);
            TileStamper st = at(x0 - 6, 9, z0 + 6, TileStamper.class);
            TileStampBase base = at(x0 - 6, 7, z0 + 6, TileStampBase.class);
            at(x0 - 6, 6, z0 + 6, com.valier.magic.embers.tile.TileBin.class);
            st.setInventorySlotContents(0, new ItemStack(Content.stampBar));
            base.fill(ForgeDirection.UP, new FluidStack(EmbersSelfTests.molten("Copper"), 144), true);
            d = EmbersWaila.data(st);
            check(
                d.hasKey("Make") && d.getInteger("Left") <= EmbersConfig.stampTime,
                "the Stamper sends its next stamp (" + TileBase.stackName(d.getCompoundTag("Make")) + ") and when");
            l = look(st, false);
            shows(l, TileBase.fmt(EmbersConfig.stamperEmber), "and that it waits for its ember");
            look(base, true);

            // Dynamo -> Kindler, Prism -> Hearth: rates come at the first steps
            put(x0 - 2, 5, z0 + 6, Content.emberDynamo, 0);
            put(x0 - 1, 5, z0 + 6, Content.emberKindler, 0);
            dyn = at(x0 - 2, 5, z0 + 6, TileEmberDynamo.class);
            kin = at(x0 - 1, 5, z0 + 6, TileEmberKindler.class);
            dyn.addEmber(800, false);
            put(x0 + 2, 5, z0 + 6, Content.emberPrism, 0);
            put(x0 + 3, 5, z0 + 6, Content.starfireHearth, 0);
            prism = at(x0 + 2, 5, z0 + 6, TileEmberPrism.class);
            hearth = at(x0 + 3, 5, z0 + 6, TileStarfireHearth.class);
            prism.addEmber(320, false);

            // Socketing Table: a Steam Superheater for a level-1 pick, no ember yet
            put(x0 - 4, 5, z0 + 2, Content.socketingTable, 0);
            TileSocketingTable table = at(x0 - 4, 5, z0 + 2, TileSocketingTable.class);
            ItemStack pick = EmbersMvTests.host(new ItemStack(Items.iron_pickaxe), 1, 0);
            table.setInventorySlotContents(TileSocketingTable.HOST, pick);
            table.setInventorySlotContents(TileSocketingTable.PART, new ItemStack(Content.superheater));
            d = EmbersWaila.data(table);
            NBTTagCompound job = d.getCompoundTag("Job");
            check(
                "socket".equals(job.getString("K")) && job.getDouble("E") == TileSocketingTable.emberCost(0)
                    && job.getDouble("S") == TileSocketingTable.starlightCost(0),
                "the Socketing Table sends its next job (socket the Superheater) and its cost");
            NBTTagCompound host = d.getCompoundTag("Host");
            check(
                host.getInteger("Lv") == 1 && host.getIntArray("Tiers").length == SocketHosts.slots(pick),
                "and the host's level and sockets");
            l = look(table, false);
            shows(l, TileBase.fmt(TileSocketingTable.emberCost(0)), "its lines show the cost");
            if (translated) check(has(l, "Waiting for ember"), "and that it waits for ember");
            check(table.socketed == 0, "looking changed nothing");

            // Rune Scribe: 2 steel plates and a stencil
            put(x0 - 2, 5, z0 + 2, Content.runeScribe, 0);
            TileRuneScribe scribe = at(x0 - 2, 5, z0 + 2, TileRuneScribe.class);
            scribe.setInventorySlotContents(
                TileRuneScribe.PLATE,
                GTOreDictUnificator.get(OrePrefixes.plate, Materials.Steel, 2));
            scribe.setInventorySlotContents(TileRuneScribe.STENCIL, new ItemStack(Content.runeStencil));
            job = EmbersWaila.data(scribe)
                .getCompoundTag("Job");
            check(
                "rune".equals(job.getString("K")) && job.getInteger("T") == 1
                    && job.getDouble("E") == TileRuneScribe.emberCost(1),
                "the Rune Scribe sends the LV rune it would cut and its cost");
            look(scribe, true);

            // Starforge: a level-2 host with full heat
            put(x0, 5, z0 + 2, Content.starforge, 0);
            TileStarforge forge = at(x0, 5, z0 + 2, TileStarforge.class);
            ItemStack lv2 = EmbersMvTests.host(new ItemStack(Items.iron_pickaxe), 2, 0);
            SocketHosts.raiseSocket(lv2, 1);
            SocketHosts.addHeat(lv2, SocketHosts.heatToTemper(2));
            forge.setInventorySlotContents(TileStarforge.HOST, lv2);
            job = EmbersWaila.data(forge)
                .getCompoundTag("Job");
            check(
                "temper".equals(job.getString("K")) && job.getInteger("T") == 3
                    && job.getDouble("E") == TileStarforge.emberCost(2),
                "the Starforge sends its temper to level 3 and its cost");
            look(forge, true);

            // Dawnstone Anvil: prepare, then temper
            put(x0 + 2, 5, z0 + 2, Content.dawnstoneAnvil, 0);
            TileDawnstoneAnvil anvil = at(x0 + 2, 5, z0 + 2, TileDawnstoneAnvil.class);
            anvil.setInventorySlotContents(TileDawnstoneAnvil.HOST, new ItemStack(Items.iron_sword));
            anvil.setInventorySlotContents(TileDawnstoneAnvil.MATERIAL, new ItemStack(Content.ancientMotiveCore));
            check(
                "prepare".equals(
                    EmbersWaila.data(anvil)
                        .getString("Hint")),
                "the anvil says a strike prepares the host");
            look(anvil, false);
            ItemStack sword = new ItemStack(Items.iron_sword);
            SocketHosts.enableHeat(sword);
            SocketHosts.addHeat(sword, SocketHosts.heatToTemper(0));
            anvil.setInventorySlotContents(TileDawnstoneAnvil.HOST, sword);
            anvil.setInventorySlotContents(TileDawnstoneAnvil.MATERIAL, new ItemStack(Content.crystalEmber, 4));
            d = EmbersWaila.data(anvil);
            check(
                "temper".equals(d.getString("Hint")) && d.getInteger("N") == TileDawnstoneAnvil.crystalsToTemper(sword),
                "and then that a strike tempers it for " + d.getInteger("N") + " Ember Crystal(s)");
            look(anvil, true);

            // cost of a look
            long t0 = System.nanoTime();
            for (int i = 0; i < 1000; i++) EmbersWaila.data(table);
            double us = (System.nanoTime() - t0) / 1000.0 / 1000.0;
            check(
                us < 200,
                "PERF a look at the Socketing Table costs " + String.format("%.1f", us) + " us of server time");
        }

        @Override
        void step(int t) {
            if (t != 10) return;
            NBTTagCompound d = EmbersWaila.data(dyn), k = EmbersWaila.data(kin);
            check(
                d.getDouble("EUt") > 0 && k.getDouble("EUt") > 0,
                "the Ember Dynamo shows the EU/t it sends (" + d.getDouble("EUt")
                    + ") and the Kindler what it takes ("
                    + k.getDouble("EUt")
                    + ")");
            shows(look(dyn, true), "EU/t", "in their lines");
            look(kin, true);
            NBTTagCompound pr = EmbersWaila.data(prism), he = EmbersWaila.data(hearth);
            check(
                pr.getDouble("SOut") > 0 && he.getDouble("SIn") > 0,
                "the Ember Prism shows the starlight it sends (" + pr.getDouble("SOut")
                    + "/s) and the Starfire Hearth what it turns into ember ("
                    + he.getDouble("SIn")
                    + "/s)");
            look(prism, true);
            look(hearth, true);

            for (TileBase te : all) look(te, true);
            check(all.size() == 21, all.size() + " Embers blocks looked at (every kind)");
            if (translated)
                check(!has(every, "valiermagic.embers.waila"), "every line is translated (no bare lang keys)");

            if (Loader.isModLoaded("Waila")) Registered.check(this);
            else log("WAILA isn't loaded: registration not checked");
            done();
        }
    }

    /** Only touched when WAILA is loaded. */
    static final class Registered {

        static void check(Waila s) {
            mcp.mobius.waila.api.impl.ModuleRegistrar r = mcp.mobius.waila.api.impl.ModuleRegistrar.instance();
            boolean nbt = true, body = true;
            for (TileBase te : s.all) {
                nbt &= r.hasNBTProviders(te);
                body &= r.hasBodyProviders(te);
            }
            s.ok(
                EmbersWailaProvider.registered && nbt && body,
                "WAILA has the Embers provider for the server data and lines of all " + s.all.size() + " blocks");

            // the provider's own methods, with stand-ins for WAILA's accessor and config
            TileSocketingTable table = null;
            for (TileBase te : s.all) if (te instanceof TileSocketingTable tt) table = tt;
            EmbersWailaProvider p = new EmbersWailaProvider();
            NBTTagCompound tag = p.getNBTData(null, table, new NBTTagCompound(), s.w, 0, 0, 0);
            s.ok(tag.hasKey(EmbersWaila.TAG), "its getNBTData adds the Embers data");
            final TileEntity te = table;
            final NBTTagCompound sent = tag;
            final FakePlayer player = s.player("EmbersWaila");
            mcp.mobius.waila.api.IWailaDataAccessor acc = (mcp.mobius.waila.api.IWailaDataAccessor) Proxy
                .newProxyInstance(
                    Registered.class.getClassLoader(),
                    new Class<?>[] { mcp.mobius.waila.api.IWailaDataAccessor.class },
                    (o, m, a) -> switch (m.getName()) {
                    case "getNBTData" -> sent;
                    case "getTileEntity" -> te;
                    case "getPlayer" -> player;
                    case "getWorld" -> s.w;
                    default -> null;
                    });
            mcp.mobius.waila.api.IWailaConfigHandler on = (mcp.mobius.waila.api.IWailaConfigHandler) Proxy
                .newProxyInstance(
                    Registered.class.getClassLoader(),
                    new Class<?>[] { mcp.mobius.waila.api.IWailaConfigHandler.class },
                    (o, m, a) -> "getConfig".equals(m.getName()) ? Boolean.TRUE : null);
            mcp.mobius.waila.api.IWailaConfigHandler off = (mcp.mobius.waila.api.IWailaConfigHandler) Proxy
                .newProxyInstance(
                    Registered.class.getClassLoader(),
                    new Class<?>[] { mcp.mobius.waila.api.IWailaConfigHandler.class },
                    (o, m, a) -> "getConfig".equals(m.getName()) ? Boolean.FALSE : null);
            List<String> body1 = p.getWailaBody(null, new ArrayList<>(), acc, on);
            s.ok(body1.equals(lines(table, false)), "its getWailaBody gives the same lines (" + body1.size() + ")");
            s.ok(
                p.getWailaBody(null, new ArrayList<>(), acc, off)
                    .isEmpty(),
                "and none when its WAILA option is off");
        }
    }
}
