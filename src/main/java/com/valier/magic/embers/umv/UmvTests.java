package com.valier.magic.embers.umv;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import com.valier.magic.compat.ValierTweaks;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.block.BlockEmberBore;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.confluence.ConfluenceTier;
import com.valier.magic.embers.confluence.TileCelestialSocketingAltar;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolStats;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.embers.hybrid.ItemRune;
import com.valier.magic.embers.hybrid.ItemRuneStencil;
import com.valier.magic.embers.hybrid.ItemSocketFrame;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.embers.hybrid.TileSocketingTable;
import com.valier.magic.embers.iv.IvConfig;
import com.valier.magic.embers.recipe.EmberValues;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.embers.uhv.BlockUhvCore;
import com.valier.magic.embers.uhv.TileEmberSingularity;
import com.valier.magic.embers.uhv.UhvConfig;
import com.valier.magic.embers.uhv.UhvContent;
import com.valier.magic.energy.ember.IEmberItem;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketPower;
import com.valier.magic.socket.SocketSet;
import com.valier.magic.socket.SocketSets;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;
import com.valier.magic.test.SelfTests;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;

/**
 * The UMV age's self-tests.
 * <ul>
 * <li>{@code embers.umv} (chunk 942, 902): the Rift Bore at y 150 (far above the Ember Bore's limit) builds its edges;
 * takes UMV power through an edge, digs on its clock for exactly its EU a dig, brings exactly its ember a dig, pushes
 * it
 * into a Singularity under it (no faster than the Singularity takes it) and condenses a Void Ember Cell every few
 * digs, which a Valier item pipe carries into a chest; a second bore runs on a Spacetime Catalyst without EU, fills its
 * store and sleeps, and wakes when ember is taken out; a bore without power sleeps; ember from the rift costs more EU
 * than the Ember Turbine makes back; a perf line for its neighbour scan and its edges; WAILA lines.</li>
 * <li>{@code embers.umv.gear} (chunk 946, 902): the Spacetime armour is a host of tier 12; the four Spacetime sets of
 * five are registered, each wakes in its piece, and the four worn together wake Worldline (a blow cut once,
 * Regeneration), which sleeps again when one set is gone; each set effect is capped; the tier-12 Socket Frame is
 * listed, has a UMV assembler recipe and raises a socket to tier 12 at the Celestial Socketing Altar; every augment
 * has a UMV recipe; the spacetime runes are registered and cut at the Rune Scribe from spacetime plates (when the plate
 * exists); the Rune of Before winds a death back to the health of seconds before (capped) once, then cools down; the
 * Rune of After echoes a capped share of a blow a moment later, once.</li>
 * <li>{@code embers.umv.forged} (chunk 950, 902): SpaceTime Astralite carries the starborn trait; a forged tool with
 * starborn is faster under the stars, capped, also through the Forge event; SpaceTime Astralite tools and heads (when
 * the Werkstoff is in the pack).</li>
 * </ul>
 */
final class UmvTests {

    private UmvTests() {}

    static void register() {
        SelfTests.register("embers.umv", Bore::new);
        SelfTests.register("embers.umv.gear", Gear::new);
        SelfTests.register("embers.umv.forged", Forged::new);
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

    /** Assembler recipes with this output (item and damage). */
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

    static int count(IInventory inv, Item item) {
        int n = 0;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s != null && s.getItem() == item) n += s.stackSize;
        }
        return n;
    }

    // ------------------------------------------------------------------------------------------------ the Rift Bore
    static final class Bore extends UmvStep {

        static final int Y = 150;
        TileRiftBore a, b, c;
        TileRiftEdge aEdge;
        TileEmberSingularity s;
        IInventory chest;
        double startS;
        long startTick;
        int ax, az, bx, bz;

        Bore() {
            super(942, 902);
        }

        @Override
        public int timeoutTicks() {
            return 400;
        }

        @Override
        void setUp() throws Exception {
            // ---- bore A, high up, on a Singularity
            ax = x0 - 4;
            az = z0 - 4;
            put(ax, Y - 1, az, UhvContent.singularity, 0);
            ((BlockUhvCore) UhvContent.singularity).placeEdges(w, ax, Y - 1, az);
            for (int[] e : BlockEmberBore.EDGES) placed.add(new int[] { ax + e[0], Y - 1, az + e[1] });
            s = tile(ax, Y - 1, az, TileEmberSingularity.class);
            bore(ax, Y, az);
            a = tile(ax, Y, az, TileRiftBore.class);
            boolean edges = true;
            for (int[] e : BlockEmberBore.EDGES) {
                TileRiftEdge te = tile(ax + e[0], Y, az + e[1], TileRiftEdge.class);
                edges &= te != null && te.centre() == a;
            }
            check(a != null && s != null && edges, "the Rift Bore builds its eight edges, each reaching the centre");
            check(
                Y > EmbersConfig.boreMaxY + 100 && a.canPay() == false && !a.acceptsEmberFrom(0) && a.givesEmberTo(0),
                "it stands at y " + Y
                    + " (the Ember Bore digs only at y "
                    + EmbersConfig.boreMaxY
                    + " or below), gives ember and never takes it");
            check(
                UmvConfig.riftEuPerEmber > IvConfig.turbineEuPerEmber
                    && UmvConfig.riftEuPerEmber > EmbersConfig.euPerEmber,
                "rift ember costs " + f(UmvConfig.riftEuPerEmber)
                    + " EU an ember, more than the Ember Turbine makes back ("
                    + f(IvConfig.turbineEuPerEmber)
                    + "): no free power");
            check(
                Math.abs(EmberValues.get(new ItemStack(UmvContent.voidCell)) - UmvConfig.voidCellEmber) < 1e-6
                    && UmvConfig.voidCellEmber <= EmbersConfig.activatorCapacity,
                "a Void Ember Cell gives " + f(UmvConfig.voidCellEmber) + " ember in an Activator (it fits its store)");

            // perf: the neighbour scan, and the ember calls through an edge
            aEdge = tile(ax, Y, az - 1, TileRiftEdge.class);
            long t0 = System.nanoTime();
            for (int i = 0; i < 2000; i++) {
                a.neighborChanged();
                a.stores();
            }
            double us = (System.nanoTime() - t0) / 1000.0 / 2000.0;
            t0 = System.nanoTime();
            for (int i = 0; i < 100000; i++) aEdge.getEmber();
            double ue = (System.nanoTime() - t0) / 1000.0 / 100000.0;
            check(
                us < 100 && ue < 5,
                "PERF the Rift Bore's neighbour scan costs " + String.format("%.2f", us)
                    + " us, an ember call through an edge "
                    + String.format("%.3f", ue)
                    + " us");
            check(
                a.stores()
                    .size() == 1,
                "it sees the Singularity under it once (its nine blocks touch the centre and edges): " + a.stores()
                    .size());

            // a Valier item pipe on its output: Pull from the bore, Push into a chest
            if (ValierTweaks.loaded()) {
                TileEntity pipe = ValierTweaks.pipe(w, ax, Y + 1, az, false, 0, OWNER);
                placed.add(new int[] { ax, Y + 1, az });
                put(ax, Y + 2, az, Blocks.chest, 0);
                chest = (IInventory) w.getTileEntity(ax, Y + 2, az);
                check(
                    ValierTweaks.face(pipe, ForgeDirection.DOWN, "EXTRACT", null, 0)
                        && ValierTweaks.face(pipe, ForgeDirection.UP, "INSERT", null, 0),
                    "a Valier item pipe joins the Rift Bore (Pull) and a chest (Push)");
            } else log("NOTE Valier Tweaks isn't loaded: the pipe out of the bore is not tested");
            startS = s.getEmber();
            startTick = w.getTotalWorldTime();

            // ---- bore B, on a Spacetime Catalyst, alone (nothing takes its ember)
            bx = x0 + 4;
            bz = z0 - 4;
            bore(bx, Y, bz);
            b = tile(bx, Y, bz, TileRiftBore.class);
            check(
                b.isItemValidForSlot(TileRiftBore.CATALYST, new ItemStack(UmvContent.catalyst))
                    && !b.isItemValidForSlot(TileRiftBore.CATALYST, new ItemStack(Content.crystalEmber))
                    && !b.isItemValidForSlot(0, new ItemStack(UmvContent.catalyst)),
                "the catalyst slot takes Spacetime Catalysts only");
            b.setInventorySlotContents(TileRiftBore.CATALYST, new ItemStack(UmvContent.catalyst));

            // ---- bore C, idle: no power, no catalyst
            bore(x0 + 4, Y, z0 + 4);
            c = tile(x0 + 4, Y, z0 + 4, TileRiftBore.class);
        }

        @Override
        void step(int t) throws Exception {
            if (t <= 100) {
                // a UMV cable on the bore's north edge: two amps a tick offered, taken while its buffer has room
                aEdge.injectEnergyUnits(ForgeDirection.UP, GTValues.V[UmvContent.TIER], 2);
            }
            if (t == 5) check(
                !MagicScheduler.INSTANCE.isScheduled(w, c) && "power".equals(c.state()),
                "a Rift Bore without power or a catalyst sleeps (" + c.state() + ")");
            if (t == 100) {
                long per = UmvConfig.euPerDig();
                check(
                    a.digs >= 3 && a.euSpent == a.digs * per
                        && a.getEu() == a.euIn - a.euSpent
                        && near(a.made, a.digs * UmvConfig.riftEmberPerDig),
                    "on UMV power it dug " + a.digs
                        + " times in 100 ticks, each for exactly "
                        + f(per)
                        + " EU and "
                        + f(UmvConfig.riftEmberPerDig)
                        + " ember ("
                        + f(a.euIn)
                        + " EU taken through an edge)");
                check(
                    a.euIn <= 100L * UmvConfig.riftAmps * GTValues.V[UmvContent.TIER]
                        && a.getEu() <= TileRiftBore.euCapacity(),
                    "it takes at most " + UmvConfig.riftAmps + " amps a tick, and only what its buffer holds");
            }
            if (t == 220) {
                double seconds = (w.getTotalWorldTime() - startTick) / 20.0;
                check(
                    Math.abs(a.getEmber() + a.pushed - a.made) < 1 && Math.abs(s.getEmber() - startS - a.pushed) < 1
                        && a.pushed > 0,
                    "its ember went into the Singularity under it (" + f(a.pushed)
                        + ") or waits in its store ("
                        + f(a.getEmber())
                        + ")");
                check(
                    a.pushed <= (seconds + 2) * UhvConfig.singularityRate + 1,
                    "no faster than the Singularity takes it (" + f(a.pushed) + " in " + f(seconds) + " s)");
                int expect = a.digs / Math.max(1, UmvConfig.riftCellEvery);
                check(
                    a.cells == expect && a.cellsLost == 0 && expect >= 1,
                    "it condensed a Void Ember Cell every " + UmvConfig.riftCellEvery + " digs (" + a.cells + ")");
                if (chest != null) check(
                    count(chest, UmvContent.voidCell) >= 1
                        && count(a, UmvContent.voidCell) + count(chest, UmvContent.voidCell) <= a.cells,
                    "the Valier pipe carried " + count(chest, UmvContent.voidCell) + " cells into the chest");
                // B: the catalyst paid; its store filled after four digs and it sleeps
                int full = (int) Math.floor(UmvConfig.riftBuffer / UmvConfig.riftEmberPerDig + 1e-9);
                check(
                    b.digs == full && b.euSpent == 0
                        && b.catalystLeft() == UmvConfig.catalystDigs - full
                        && b.getStackInSlot(TileRiftBore.CATALYST) == null
                        && "full".equals(b.state()),
                    "on a Spacetime Catalyst (no EU) a bore dug " + b.digs
                        + " times until its store was full ("
                        + b.catalystLeft()
                        + " digs left in the catalyst)");
                check(
                    !MagicScheduler.INSTANCE.isScheduled(w, b),
                    "full, with nothing beside it to take the ember, it sleeps");
                double took = tile(bx + 1, Y, bz, TileRiftEdge.class).removeEmber(UmvConfig.riftEmberPerDig, false);
                check(
                    near(took, UmvConfig.riftEmberPerDig) && MagicScheduler.INSTANCE.isScheduled(w, b),
                    "ember taken out through an edge wakes it");
                NBTTagCompound tag = new NBTTagCompound();
                a.writeToNBT(tag);
                TileRiftBore copy = new TileRiftBore();
                copy.readFromNBT(tag);
                check(
                    copy.getEu() == a.getEu() && copy.digs == a.digs && near(copy.getEmber(), a.getEmber()),
                    "it keeps its EU, ember and digs through saving");
            }
            if (t == 260) {
                int full = (int) Math.floor(UmvConfig.riftBuffer / UmvConfig.riftEmberPerDig + 1e-9);
                check(
                    b.digs == full + 1 && b.catalystLeft() == UmvConfig.catalystDigs - full - 1,
                    "room again, it dug once more on the catalyst (" + b.digs + " digs)");
                TileBase[] all = { a, aEdge, b, tile(bx - 1, Y, bz + 1, TileRiftEdge.class), c };
                boolean lines = true;
                for (TileBase te : all) lines &= te != null && !waila(te).isEmpty();
                check(lines, "WAILA has lines for the bores and their edges: " + waila(a).get(0));
            }
            if (t == 260 + 3 * Math.max(20, UmvConfig.riftDigTicks)) { // past its working light, whose end is one more call
                check(
                    !MagicScheduler.INSTANCE.isScheduled(w, c) && !MagicScheduler.INSTANCE.isScheduled(w, b),
                    "idle bores sleep: the one without power, and the full one");
                done();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ gear
    static final class Gear extends UmvStep {

        FakePlayer p, q;
        TileCelestialSocketingAltar altar;
        TileRuneScribe scribe;
        boolean scribeTest;
        EntityCow cow;
        int echoedBefore;
        double echoBefore, healedBefore, echo;

        Gear() {
            super(946, 902);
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

        void undress(FakePlayer f) {
            f.inventory.clearInventory(null, -1);
            for (int i = 0; i < 4; i++) f.inventory.armorInventory[i] = null;
            f.clearActivePotions();
            f.setHealth(f.getMaxHealth());
        }

        @Override
        void setUp() throws Exception {
            p = player("EmbersUmv");
            undress(p);
            p.setPositionAndRotation(x0 + 0.5, 5, z0 + 0.5, 0, 0);
            UmvEffects.Worldline.reset(p);
            int t12 = UmvContent.TIER;
            double power = SocketPower.power(t12, 1, 4); // a UMV socketable in a tier-4 host

            // ---- the Spacetime armour: hosts of tier 12
            boolean hosts = true;
            for (Item it : UmvContent.ARMOUR) {
                ItemStack s = new ItemStack(it);
                hosts &= SocketHosts.isHostItem(s) && SocketHosts.hostTier(s) == t12
                    && SocketHosts.maxSlotsEver(s) >= 5;
            }
            check(hosts, "the four Spacetime pieces are socket hosts of tier 12, with room for a set of five");

            // ---- the four Spacetime sets
            SocketSet[] sets = UmvContent.sets();
            int ok = 0, missing = 0;
            for (SocketSet st : sets) {
                if (st != null && SocketSets.get(st.id) == st && st.typeIds.length == 5) ok++;
                if (st != null) for (String id : st.typeIds) if (SocketTypes.get(id) == null) {
                    missing++;
                    log("  set " + st.id + ": member " + id + " is not registered (Sorcery's gems)");
                }
            }
            check(ok == 4, "four Spacetime sets of five are registered (" + ok + ")");
            if (missing == 0) {
                ItemStack[] pieces = new ItemStack[4];
                int woke = 0;
                for (int t = 0; t < 4; t++) {
                    pieces[t] = host(new ItemStack(UmvContent.ARMOUR[t]), 5, t12);
                    boolean all = SocketHosts.slots(pieces[t]) == 5;
                    for (String id : UmvContent.SET_TYPES[t]) all &= SocketHosts.insert(
                        pieces[t],
                        SocketTypes.get(id)
                            .stack(t12, 1, 0));
                    for (SocketHosts.Active act : SocketHosts.effects(pieces[t])) if (all && act.set == sets[t]) woke++;
                    p.inventory.armorInventory[3 - t] = pieces[t];
                }
                check(woke == 4, "each Spacetime piece wakes its own set (" + woke + " of 4)");
                check(
                    UmvEffects.Worldline.awake(p) == 15 && UmvEffects.Worldline.active(p),
                    "worn together, the four sets wake the fifth: Worldline");
                LivingHurtEvent hurt = new LivingHurtEvent(p, DamageSource.generic, 10f);
                UmvEvents.INSTANCE.hurt(hurt);
                check(
                    Math.abs(hurt.ammount - 10 * (1 - UmvConfig.worldlineCut)) < 1e-3,
                    "Worldline cuts a blow of 10 to " + hurt.ammount + " (once, not once a piece)");
                boolean pulsed = UmvEffects.Worldline.pulse(p);
                check(
                    pulsed && p.isPotionActive(Potion.regeneration) && !UmvEffects.Worldline.pulse(p),
                    "and gives Regeneration, once a second at most");
                ItemStack greaves = p.inventory.armorInventory[1];
                p.inventory.armorInventory[1] = host(new ItemStack(UmvContent.ARMOUR[2]), 1, t12);
                LivingHurtEvent hurt2 = new LivingHurtEvent(p, DamageSource.generic, 10f);
                UmvEvents.INSTANCE.hurt(hurt2);
                check(
                    !UmvEffects.Worldline.active(p) && UmvEffects.Worldline.awake(p) == 15 - 4 && hurt2.ammount == 10f,
                    "one set gone, Worldline sleeps (a blow of 10 stays 10)");
                p.inventory.armorInventory[1] = greaves;
            } else log("NOTE " + missing + " set members are missing: no set is woken in a host");
            for (int i = 0; i < 4; i++) p.inventory.armorInventory[i] = null;
            p.clearActivePotions();

            // ---- each set effect, capped at UMV power
            ItemStack plate = new ItemStack(UmvContent.ARMOUR[1]);
            p.setHealth(10);
            healedBefore = UmvContent.HINDSIGHT.healed;
            float h = UmvContent.HINDSIGHT.defend(p, plate, DamageSource.generic, 10f, power);
            check(
                h == 10f && near(UmvEffects.Hindsight.share(power), UmvConfig.hindsightCap),
                "Hindsight lets the blow land, and will undo " + Math.round(UmvConfig.hindsightCap * 100) + "% of it");
            EntityZombie attacker = zombie(x0 + 2.5, 5, z0 + 0.5);
            double reflectedBefore = UmvContent.FORESIGHT.reflected;
            float fs = UmvContent.FORESIGHT.defend(p, plate, DamageSource.causeMobDamage(attacker), 10f, power);
            UmvContent.FORESIGHT.tick(p, plate, true, power);
            check(
                fs == 10f && near(UmvContent.FORESIGHT.reflected - reflectedBefore, 10 * UmvConfig.foresightCap)
                    && p.isPotionActive(Potion.nightVision),
                "Foresight sends " + f(UmvContent.FORESIGHT.reflected - reflectedBefore)
                    + " of a blow of 10 back (capped) and gives night vision");
            attacker.setDead();
            int starved = UmvContent.INTERVAL.starved, paid = UmvContent.INTERVAL.paid;
            UmvContent.INTERVAL.tick(p, plate, true, power);
            boolean noEmber = UmvContent.INTERVAL.starved == starved + 1 && !p.isPotionActive(Potion.moveSpeed);
            ItemStack jar = new ItemStack(Content.emberJar);
            ((IEmberItem) jar.getItem()).addEmber(jar, 1000, false);
            double jarBefore = ((IEmberItem) jar.getItem()).getEmber(jar);
            p.inventory.mainInventory[0] = jar;
            UmvContent.INTERVAL.tick(p, plate, true, power);
            double spent = jarBefore - ((IEmberItem) jar.getItem()).getEmber(jar);
            check(
                noEmber && UmvContent.INTERVAL.paid == paid + 1
                    && near(spent, UmvConfig.intervalEmber)
                    && p.isPotionActive(Potion.moveSpeed)
                    && p.isPotionActive(Potion.digSpeed)
                    && p.getActivePotionEffect(Potion.moveSpeed)
                        .getAmplifier() == UmvConfig.intervalSpeed,
                "Interval: nothing without ember; with a jar, Speed " + (UmvConfig.intervalSpeed + 1)
                    + " and Haste for "
                    + f(spent)
                    + " ember a second");
            p.inventory.mainInventory[0] = null;
            p.addPotionEffect(new PotionEffect(Potion.wither.id, 200, 1));
            p.addPotionEffect(new PotionEffect(Potion.poison.id, 200, 1));
            UmvContent.CONTINUUM.tick(p, plate, true, power);
            float fire = UmvContent.CONTINUUM.defend(p, plate, DamageSource.inFire, 10f, power);
            check(
                !p.isPotionActive(Potion.wither) && !p.isPotionActive(Potion.poison)
                    && Math.abs(fire - 10 * (1 - UmvConfig.continuumFireCut)) < 1e-3,
                "Continuum clears Wither and Poison and cuts fire of 10 to " + fire);
            p.clearActivePotions();

            // ---- socket tier XIII: the frame, its recipe, raising a socket at the Celestial Socketing Altar
            List<GTRecipe> frame = recipes(Content.socketFrame, t12);
            check(
                ItemSocketFrame.CRAFTED.contains(t12) && !frame.isEmpty() && frame.get(0).mEUt >= UmvRecipes.UMV,
                "the tier-12 Socket Frame is listed and made in a UMV assembler (" + frame.size() + " recipe)");
            put(x0 - 6, 5, z0 - 6, ConfluenceTier.celestialAltar, 0);
            altar = tile(x0 - 6, 5, z0 - 6, TileCelestialSocketingAltar.class);
            double cost = TileSocketingTable.emberCost(t12) * 2, sl = TileSocketingTable.starlightCost(t12) * 2;
            check(
                altar.getEmberCapacity() >= cost && altar.getStarlightStorage(ForgeDirection.UNKNOWN)
                    .getMaxStarlight() >= sl,
                "the Celestial Socketing Altar holds a tier-12 raise's " + f(cost)
                    + " ember and "
                    + f(sl)
                    + " starlight");
            altar.setInventorySlotContents(TileSocketingTable.HOST, host(new ItemStack(Items.diamond_pickaxe), 2, 0));
            altar.setInventorySlotContents(TileSocketingTable.PART, new ItemStack(Content.socketFrame, 1, t12));
            altar.addEmber(cost, false);
            altar.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(sl, false);
            altar.wake();

            // ---- every augment raised to UMV
            int augs = 0, withRecipe = 0;
            for (SocketType ty : SocketTypes.all()) {
                if (!(ty.item instanceof ItemAugment ia) || ia.firstTier >= t12) continue;
                augs++;
                if (!recipes(ty.item, t12).isEmpty()) withRecipe++;
                else log("  no UMV assembler recipe for " + ty.id);
            }
            check(
                augs >= 10 && withRecipe == augs && ItemAugment.CRAFTED_TIERS >= t12 + 1,
                "every augment (" + augs + ") has a UMV assembler recipe, 11 to 12");

            // ---- spacetime runes
            SocketType before = SocketTypes.get("embers.rune_before"), after = SocketTypes.get("embers.rune_after");
            check(
                before != null && before.kind == SocketKind.RUNE
                    && after != null
                    && after.kind == SocketKind.RUNE
                    && ItemRune.maxTier >= t12
                    && Integer.valueOf(t12)
                        .equals(TileRuneScribe.PLATES.get(UmvContent.SPACETIME_PLATE)),
                "the Runes of Before and After are registered; spacetime plates make tier-12 runes");
            ItemStack r12 = ItemRuneStencil
                .runeOf(new ItemStack(Content.runeStencil, 1, UmvContent.stencilBefore), t12);
            check(
                r12 != null && r12.getItem() == UmvContent.runeBefore && r12.getItemDamage() == t12,
                "the Before stencil cuts a UMV rune");
            ItemStack plates = GTOreDictUnificator.get(OrePrefixes.plate, Materials.SpaceTime, 2);
            scribeTest = plates != null && TileRuneScribe.tierOf(plates) == t12;
            put(x0 + 6, 5, z0 - 6, Content.runeScribe, 0);
            scribe = tile(x0 + 6, 5, z0 - 6, TileRuneScribe.class);
            check(
                scribe.getEmberCapacity() >= TileRuneScribe.emberCost(t12)
                    && scribe.getStarlightStorage(ForgeDirection.UNKNOWN)
                        .getMaxStarlight() >= TileRuneScribe.starlightCost(t12),
                "the Rune Scribe holds a tier-12 rune's " + f(TileRuneScribe.emberCost(t12)) + " ember");
            if (scribeTest) {
                scribe.addEmber(TileRuneScribe.emberCost(t12), false);
                scribe.getStarlightStorage(ForgeDirection.UNKNOWN)
                    .addStarlight(TileRuneScribe.starlightCost(t12), false);
                scribe.setInventorySlotContents(TileRuneScribe.PLATE, plates);
                scribe.setInventorySlotContents(
                    TileRuneScribe.STENCIL,
                    new ItemStack(Content.runeStencil, 1, UmvContent.stencilAfter));
                scribe.wake();
            } else log("NOTE no GT spacetime plate here: the Rune Scribe's tier-12 cut is not run");

            // ---- the Rune of Before: a capped rewind, once, then a cooldown
            q = player("EmbersUmvBefore");
            undress(q);
            q.setPositionAndRotation(x0 - 2.5, 5, z0 + 0.5, 0, 0);
            UmvEffects.Before.clear(q);
            UmvContent.BEFORE.forget(q);
            ItemStack coat = host(new ItemStack(UmvContent.ARMOUR[1]), 2, t12);
            boolean in = SocketHosts.insert(coat, before.stack(t12, 1, 0));
            q.inventory.armorInventory[2] = coat;
            q.setHealth(q.getMaxHealth());
            SocketHosts.Active act = null;
            for (SocketHosts.Active x : SocketHosts.effects(coat)) if (x.type == before) act = x;
            if (act != null) UmvContent.BEFORE.tick(q, coat, true, act.power); // the health of "seconds ago"
            check(
                in && act != null && UmvContent.BEFORE.recalled(q) == q.getMaxHealth(),
                "a worn Rune of Before notes the wearer's health (" + UmvContent.BEFORE.recalled(q) + ")");

            // ---- the Rune of After: a capped echo, a moment later
            cow = new EntityCow(w);
            cow.setPosition(x0 + 3.5, 5, z0 + 3.5);
            w.spawnEntityInWorld(cow);
            cow.setHealth(cow.getMaxHealth());
            echoedBefore = UmvContent.AFTER.echoed;
            echoBefore = UmvContent.AFTER.echoDamage;
            ItemStack sword = new ItemStack(Items.diamond_sword);
            float hit = UmvContent.AFTER.attack(p, sword, cow, 10f, power);
            echo = 10 * UmvEffects.After.share(power);
            check(
                hit == 10f && near(UmvEffects.After.share(power), UmvConfig.afterCap) && UmvEvents.pending() >= 1,
                "the Rune of After lets a blow of 10 land and keeps an echo of " + f(echo) + " (capped)");
        }

        @Override
        void step(int t) {
            if (t == 3) {
                // a few seconds on, the wearer is low; then a blow would kill
                q.setHealth(3);
                UmvContent.BEFORE.record(q);
                double expect = Math.min(q.getMaxHealth(), q.getMaxHealth() * UmvConfig.beforeCap);
                int rewinds = UmvContent.BEFORE.rewinds;
                LivingDeathEvent death = new LivingDeathEvent(q, DamageSource.generic);
                UmvEvents.INSTANCE.onDeath(death);
                check(
                    death.isCanceled() && Math.abs(q.getHealth() - expect) < 1e-3
                        && UmvContent.BEFORE.rewinds == rewinds + 1,
                    "a death is wound back to the health of " + UmvConfig.beforeSeconds
                        + " seconds before, capped at "
                        + Math.round(UmvConfig.beforeCap * 100)
                        + "%: "
                        + q.getHealth());
                q.setHealth(1);
                LivingDeathEvent again = new LivingDeathEvent(q, DamageSource.generic);
                UmvEvents.INSTANCE.onDeath(again);
                check(
                    !again.isCanceled() && q.getHealth() == 1
                        && UmvEffects.Before.readyAt(q) >= w.getTotalWorldTime() + UmvConfig.beforeCooldown - 2,
                    "then it cools down: the next death stands (ready again in " + UmvConfig.beforeCooldown / 20
                        + " s)");
                UmvEffects.Before.clear(q);
                undress(q);
            }
            if (t == UmvConfig.afterDelay + 4) {
                double lost = cow.getMaxHealth() - cow.getHealth();
                check(
                    UmvContent.AFTER.echoed == echoedBefore + 1 && near(UmvContent.AFTER.echoDamage - echoBefore, echo)
                        && lost > 0
                        && lost <= echo + 1e-3,
                    "a moment later the echo lands: the cow lost " + f(lost) + " of " + f(echo));
            }
            if (t == UmvConfig.hindsightDelay + 5) {
                check(
                    near(UmvContent.HINDSIGHT.healed - healedBefore, 10 * UmvConfig.hindsightCap),
                    "Hindsight healed " + f(UmvContent.HINDSIGHT.healed - healedBefore) + " of the blow back");
                check(UmvContent.AFTER.echoed == echoedBefore + 1, "the echo never echoes itself");
            }
            if (t != 70) return;
            ItemStack out = altar.getStackInSlot(TileSocketingTable.OUT);
            check(
                altar.raised == 1 && out != null && SocketHosts.highestSocketTier(out) == UmvContent.TIER,
                "the Celestial Socketing Altar raised a socket to tier 12 (socket tier XIII) with the frame");
            if (scribeTest) {
                ItemStack rune = scribe.getStackInSlot(TileRuneScribe.OUT);
                check(
                    rune != null && rune.getItem() == UmvContent.runeAfter && rune.getItemDamage() == UmvContent.TIER,
                    "the Rune Scribe cut a UMV Rune of After from spacetime plates");
            }
            check(!waila(altar).isEmpty() && !waila(scribe).isEmpty(), "WAILA has lines for the altar and the scribe");
            if (cow != null) cow.setDead();
            undress(p);
            done();
        }
    }

    // ------------------------------------------------------------------------------------------------ forged
    static final class Forged extends UmvStep {

        FakePlayer p;

        Forged() {
            super(950, 902);
        }

        @Override
        public int timeoutTicks() {
            return 100;
        }

        @Override
        void setUp() throws Exception {
            p = player("EmbersUmvForged");
            p.inventory.clearInventory(null, -1);
            p.setPositionAndRotation(x0 + 0.5, 5, z0 + 0.5, 0, 0);
            check(
                ToolTraits.effect(UmvForged.TRAIT) == UmvForged.STARBORN,
                "the starborn trait is registered (" + ToolTraits.name(UmvForged.TRAIT) + ")");
            boolean carries = false;
            for (ForgedMaterials.MaterialTrait mt : ForgedMaterials.traits(UmvForged.MATERIAL))
                carries |= UmvForged.TRAIT.equals(mt.id) && mt.level == UmvConfig.starbornLevel;
            check(carries, "SpaceTime Astralite parts carry starborn at level " + UmvConfig.starbornLevel);
            check(
                near(UmvEffects.Starborn.mining(1e9), UmvConfig.starbornCap) && UmvEffects.Starborn.mining(0) == 0,
                "starborn is capped at +" + Math.round(UmvConfig.starbornCap * 100) + "% mining speed");

            // a forged tool with starborn on its head (etched, as Sorcery's infusion or a rune would add it)
            String m = ForgedMaterials.known("Titanium") ? "Titanium" : "Steel";
            ItemStack head = ToolParts.make(ToolParts.HEAD_PICKAXE, m);
            boolean etched = ToolTraits.add(head, UmvForged.TRAIT, UmvConfig.starbornLevel);
            ItemStack tool = ForgedTools
                .assemble(head, ToolParts.make(ToolParts.BINDING, m), ToolParts.make(ToolParts.HANDLE, m));
            ToolStats st = tool == null ? null : ForgedTools.stats(tool);
            Double power = st == null ? null : st.traits.get(UmvForged.TRAIT);
            check(
                etched && power != null,
                "a forged " + ForgedMaterials.displayName(m)
                    + " pickaxe with starborn on its head (power "
                    + (power == null ? "-" : f(power))
                    + ")");
            if (power == null) {
                done();
                return;
            }
            double sky = UmvEffects.Starborn.sky(p);
            float dig = UmvForged.STARBORN.breakSpeed(p, tool, Blocks.stone, 0, 10f, power);
            double expect = sky <= 0 ? 10 : 10 * (1 + UmvEffects.Starborn.mining(power) * sky);
            check(
                Math.abs(dig - expect) < 1e-3 && dig <= 10 * (1 + UmvConfig.starbornCap) + 1e-3,
                "under this sky (" + f(sky)
                    + ") it digs at "
                    + dig
                    + " for 10 (at most "
                    + 10 * (1 + UmvConfig.starbornCap)
                    + ")");
            p.inventory.mainInventory[0] = tool;
            p.inventory.currentItem = 0;
            PlayerEvent.BreakSpeed bs = new PlayerEvent.BreakSpeed(p, Blocks.stone, 0, 10f, x0, 4, z0);
            MinecraftForge.EVENT_BUS.post(bs);
            check(
                sky > 0 ? bs.newSpeed > 10f : bs.newSpeed == 10f,
                "through the Forge event too (mining speed 10 -> " + bs.newSpeed + ")");
            List<String> tip = new ArrayList<>();
            UmvForged.STARBORN.tooltip(tool, power, tip);
            check(!tip.isEmpty(), "its tooltip: " + (tip.isEmpty() ? "-" : tip.get(0)));

            // SpaceTime Astralite itself
            if (UmvForged.known()) {
                ItemStack sta = ForgedTools
                    .make(ToolParts.HEAD_PICKAXE, UmvForged.MATERIAL, UmvForged.MATERIAL, UmvForged.MATERIAL);
                ToolStats ss = sta == null ? null : ForgedTools.stats(sta);
                Double sp = ss == null ? null : ss.traits.get(UmvForged.TRAIT);
                check(
                    ss != null && sp != null && UmvEffects.Starborn.mining(sp) <= UmvConfig.starbornCap + 1e-9,
                    "a SpaceTime Astralite pickaxe: harvest level " + (ss == null ? -1 : ss.harvestLevel)
                        + ", host tier "
                        + (ss == null ? -1 : ss.hostTier)
                        + ", starborn power "
                        + (sp == null ? "-" : f(sp)));
                int heads = 0;
                for (int k : new int[] { 0, 1, 2, 3, ToolParts.HEAD_HAMMER, ToolParts.HEAD_EXCAVATOR })
                    for (GTRecipe r : recipes(ToolParts.item, k))
                        if (r.mOutputs[0].hasTagCompound() && UmvForged.MATERIAL.equals(
                            r.mOutputs[0].getTagCompound()
                                .getString(ToolParts.MATERIAL))
                            && r.mEUt >= UmvRecipes.UMV) heads++;
                check(heads == 6, "SpaceTime Astralite heads in a UMV assembler (" + heads + " of 6)");
            } else log("NOTE SpaceTime Astralite (Sorcery's Werkstoff) isn't in this pack: its parts are not tested");
            p.inventory.clearInventory(null, -1);
            done();
        }
    }
}
