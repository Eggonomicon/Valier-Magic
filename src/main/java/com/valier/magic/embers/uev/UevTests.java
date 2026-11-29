package com.valier.magic.embers.uev;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.compat.ValierTweaks;
import com.valier.magic.config.MagicConfig;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.compat.EmbersWaila;
import com.valier.magic.embers.confluence.ConfluenceTier;
import com.valier.magic.embers.confluence.TileCelestialSocketingAltar;
import com.valier.magic.embers.ev.EvContent;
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
import com.valier.magic.embers.luv.ItemForgedAoe;
import com.valier.magic.embers.luv.LuvContent;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.embers.tile.TileEmitter;
import com.valier.magic.embers.uhv.TileEmberSingularity;
import com.valier.magic.embers.uhv.UhvContent;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.socket.SocketEffect;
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
 * The UEV age's self-tests.
 * <ul>
 * <li>{@code embers.uev.heart} (chunk 900, 900): the Heart of the Forge builds its edges over a cradle of nine
 * Starforged Frames, takes Heartfire Catalysts through a Valier item pipe, makes exactly its rate a tick for each
 * catalyst tick (at most its rate a tick, the catalyst shortened for the test), pushes its ember into the Ember
 * Singularity beside it, feeds an emitter on an edge and sends bursts to a linked Singularity, never takes ember in;
 * with a frame gone it stops (and keeps its catalyst) and goes on when the frame is back; perf lines for its frame
 * count
 * and neighbour scan; WAILA lines; idle Hearts sleep.</li>
 * <li>{@code embers.uev.gear} (chunk 902, 900): socket tier XI (the tier-10 frame, its UEV recipe, a socket raised at
 * the Celestial Socketing Altar); every augment raised to UEV and the two UEV augments (Flame Shield pays a capped
 * share of a blow in ember, once a blow; Explosion Charm cuts blasts, capped); the infinity runes (registered, cut at
 * the Rune Scribe from infinity plates; Genesis mends and regrows heat for ember, capped, nothing without ember; Ending
 * executes below its health share, capped); the Genesis Cycle set; the Confluence Crown (a tier-10 host of eight
 * sockets taking augments, runes and gems, waking with four hybrid sets on the other armour for ember and sleeping when
 * a set breaks; stand-in sets when Sorcery's gems are absent).</li>
 * <li>{@code embers.uev.forged} (chunk 904, 900): Starforged Infinity's trait (registered on the material; gives back
 * the speed lost in the air, hits harder, capped), its heads (when the Werkstoff is in the pack); the Grandhammer of
 * the Confluence (a forged hammer with the reach trait on its head, made in a UEV assembler) breaks the outer ring of
 * the 5x5 for ember, through the break event too, never again for the hammer's own 3x3, nothing without ember; perf
 * line for a ring.</li>
 * </ul>
 */
final class UevTests {

    private UevTests() {}

    static void register() {
        SelfTests.register("embers.uev.heart", Heart::new);
        SelfTests.register("embers.uev.gear", Gear::new);
        SelfTests.register("embers.uev.forged", Forged::new);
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

    static ItemStack jar(double ember) {
        return ((ItemStarforgedJar) UevContent.jar).filled(ember);
    }

    static double jarEmber(ItemStack s) {
        return ((ItemStarforgedJar) UevContent.jar).getEmber(s);
    }

    // ------------------------------------------------------------------------------------------------ the Heart
    static final class Heart extends UevStep {

        TileHeartForge heart, fresh;
        TileEmberSingularity a, b;
        TileEmitter emitter;
        IInventory chest;
        int hx, hz, oldTicks;
        long startTick;
        double expectMade;

        Heart() {
            super(900, 900);
        }

        @Override
        public int timeoutTicks() {
            return 600;
        }

        @Override
        void setUp() throws Exception {
            // a short catalyst for the test (restored in cleanup): two catalysts in 80 ticks
            oldTicks = UevConfig.catalystTicks;
            UevConfig.catalystTicks = 40;

            // ---- the Heart on its cradle
            hx = x0 - 4;
            hz = z0 - 4;
            cradle(hx, 5, hz);
            multiblock(hx, 6, hz, UevContent.heart);
            heart = tile(hx, 6, hz, TileHeartForge.class);
            boolean edges = true;
            for (int[] e : com.valier.magic.embers.block.BlockEmberBore.EDGES) {
                TileUevEdge te = tile(hx + e[0], 6, hz + e[1], TileUevEdge.class);
                edges &= te != null && te.centre() == heart;
            }
            check(heart != null && edges, "the Heart of the Forge builds its eight edges, each reaching the centre");
            check(
                heart.frames() == 9 && heart.cradled(),
                "it sits on a cradle of " + heart.frames() + " Starforged Frames");
            check(
                !heart.acceptsEmberFrom(0) && heart.givesEmberTo(0)
                    && heart.isItemValidForSlot(0, new ItemStack(UevContent.catalyst))
                    && !heart.isItemValidForSlot(0, new ItemStack(EvContent.wildfireCore))
                    && heart.addEmber(1000, false) == 0,
                "it burns Heartfire Catalysts only, gives ember and never takes it");
            check(
                heart.getEmberCapacity() >= UevConfig.heartBuffer - 1e-6,
                "it holds " + f(heart.getEmberCapacity()) + " ember");

            // ---- Singularity A beside it (its west edges touch the Heart's east edges)
            multiblock(hx + 3, 6, hz, UhvContent.singularity);
            a = tile(hx + 3, 6, hz, TileEmberSingularity.class);
            check(
                heart.stores()
                    .size() == 1,
                "it sees the Singularity beside it once (three of its edges touch it): " + heart.stores()
                    .size());

            // perf: the frame count and the neighbour scan, caches cleared each time
            long t0 = System.nanoTime();
            for (int i = 0; i < 2000; i++) {
                heart.neighborChanged();
                heart.frames();
                heart.stores();
            }
            double us = (System.nanoTime() - t0) / 1000.0 / 2000.0;
            check(
                us < 150,
                "PERF the Heart's frame count and neighbour scan cost " + String.format("%.2f", us) + " us");
            MagicScheduler.INSTANCE.remove(w, heart); // neighborChanged woke it: start clean below

            // a pipe on an edge reaches the centre: the edge shows the Heart's catalyst slots and rules
            TileUevEdge side = tile(hx + 1, 6, hz, TileUevEdge.class);
            check(
                side != null && side.getSizeInventory() == heart.getSizeInventory()
                    && side.isItemValidForSlot(0, new ItemStack(UevContent.catalyst))
                    && side.getAccessibleSlotsFromSide(2).length == heart.getAccessibleSlotsFromSide(2).length,
                "an edge hands items on to the centre (a pipe on any block of the Heart reaches its catalyst slots)");

            // an emitter on the north edge
            put(hx, 7, hz - 1, Content.emitter, 1);
            emitter = tile(hx, 7, hz - 1, TileEmitter.class);

            // ---- Singularity B, the target of the Heart's bursts
            multiblock(x0 + 4, 6, z0 + 4, UhvContent.singularity);
            b = tile(x0 + 4, 6, z0 + 4, TileEmberSingularity.class);
            check(
                heart.link(x0 + 4, 6, z0 + 4) && !heart.link(hx + 1, 6, hz),
                "the Heart links to B (and not to its own edge)");

            // ---- catalysts: one in, one through a Valier item pipe from a chest above it
            heart.setInventorySlotContents(0, new ItemStack(UevContent.catalyst));
            if (ValierTweaks.loaded()) {
                TileEntity pipe = ValierTweaks.pipe(w, hx, 7, hz, false, 0, OWNER);
                placed.add(new int[] { hx, 7, hz });
                put(hx, 8, hz, Blocks.chest, 0);
                chest = (IInventory) w.getTileEntity(hx, 8, hz);
                chest.setInventorySlotContents(0, new ItemStack(UevContent.catalyst));
                check(
                    ValierTweaks.face(pipe, ForgeDirection.UP, "EXTRACT", null, 0)
                        && ValierTweaks.face(pipe, ForgeDirection.DOWN, "INSERT", null, 0),
                    "a Valier item pipe joins a chest (Pull) and the Heart (Push)");
            } else {
                log("NOTE Valier Tweaks isn't loaded: the pipe into the Heart is not tested");
                heart.setInventorySlotContents(1, new ItemStack(UevContent.catalyst));
            }
            expectMade = 2 * UevConfig.catalystTicks * UevConfig.heartRate;
            startTick = w.getTotalWorldTime();

            // ---- a fresh Heart with no cradle and no catalyst
            multiblock(x0 - 4, 6, z0 + 4, UevContent.heart);
            fresh = tile(x0 - 4, 6, z0 + 4, TileHeartForge.class);
        }

        @Override
        void step(int t) throws Exception {
            if (t == 20) {
                long ticks = w.getTotalWorldTime() - startTick + 1;
                check(
                    heart.made > 0 && heart.made <= UevConfig.heartRate * ticks + 1e-6,
                    "the Heart makes at most " + f(
                        UevConfig.heartRate) + " ember a tick (" + f(heart.made) + " in " + ticks + " ticks)");
            }
            if (t == 200) {
                check(
                    Math.abs(heart.made - expectMade) < 1 && heart.catalysts == 2 && "idle".equals(heart.state()),
                    "two catalysts of " + UevConfig.catalystTicks
                        + " ticks made "
                        + f(heart.made)
                        + " ember ("
                        + f(UevConfig.heartRate)
                        + " a tick), then it idles");
                if (chest != null) check(
                    chest.getStackInSlot(0) == null,
                    "the Valier pipe brought the second catalyst (" + heart.catalysts + " burnt)");
                check(
                    heart.pushed > 0 && near(a.getEmber(), heart.pushed),
                    "it pushed " + f(heart.pushed)
                        + " ember into the Singularity beside it (A holds "
                        + f(a.getEmber())
                        + ")");
                check(emitter.getEmber() > 0, "an emitter on an edge pulled " + f(emitter.getEmber()) + " ember out");
                check(
                    heart.bursts > 0 && b.getEmber() > 0 && b.getEmber() <= heart.bursts * UevConfig.heartBurst + 1e-6,
                    "linked, it sent " + heart.bursts + " bursts; B holds " + f(b.getEmber()));
                check(
                    heart.getEmber() < 1 && !MagicScheduler.INSTANCE.isScheduled(w, heart),
                    "with its ember all out and no catalyst it sleeps");
                // a frame gone: it stops, keeping a new catalyst
                w.setBlockToAir(hx + 1, 5, hz + 1);
                heart.setInventorySlotContents(0, new ItemStack(UevContent.catalyst)); // wakes it
            }
            if (t == 230) {
                check(
                    "cradle".equals(heart.state()) && heart.frames() == 8
                        && heart.catalysts == 2
                        && heart.getStackInSlot(0) != null
                        && !MagicScheduler.INSTANCE.isScheduled(w, heart),
                    "with a frame gone it stops (8 of 9), keeps its catalyst and sleeps");
                w.setBlock(hx + 1, 5, hz + 1, UevContent.frame, 0, 3); // the edge above tells the Heart
            }
            if (t == 330) {
                check(
                    heart.catalysts == 3 && Math.abs(heart.made - 1.5 * expectMade) < 1,
                    "the frame back, it woke and burnt the third catalyst: " + f(heart.made));
                TileBase[] all = { heart, tile(hx + 1, 6, hz + 1, TileUevEdge.class), fresh,
                    tile(x0 - 4, 6, z0 + 5, TileUevEdge.class) };
                boolean lines = true;
                for (TileBase te : all) lines &= te != null && !waila(te).isEmpty();
                check(lines, "WAILA has lines for the Heart, its edge, and a fresh Heart and its edge");
                check(
                    !MagicScheduler.INSTANCE.isScheduled(w, fresh) && "cradle".equals(fresh.state())
                        && !MagicScheduler.INSTANCE.isScheduled(w, b),
                    "idle machines sleep: a fresh Heart with no cradle ("
                        + (waila(fresh).isEmpty() ? "-" : waila(fresh).get(0))
                        + "), and the Singularity that only took bursts");
                done();
            }
        }

        @Override
        public void cleanup() {
            UevConfig.catalystTicks = oldTicks > 0 ? oldTicks : UevConfig.catalystTicks;
            super.cleanup();
        }
    }

    // ------------------------------------------------------------------------------------------------ gear
    static final class Gear extends UevStep {

        FakePlayer p;
        TileCelestialSocketingAltar altar;
        TileRuneScribe scribe;
        boolean scribeTest;

        Gear() {
            super(902, 900);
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
            p = player("EmbersUev");
            int t10 = UevContent.TIER;
            double power = SocketPower.power(t10, 1, 4); // a UEV socketable in a tier-4 host

            frameAndAugments(t10);
            runes(t10, power);
            augmentEffects(power);
            crown(t10);
        }

        void frameAndAugments(int t10) {
            // ---- socket tier XI: the frame, its recipe, raising a socket at the Celestial Socketing Altar
            List<GTRecipe> frame = recipes(Content.socketFrame, t10);
            check(
                ItemSocketFrame.CRAFTED.contains(t10) && !frame.isEmpty() && frame.get(0).mEUt >= UevRecipes.UEV,
                "the tier-10 Socket Frame is listed and made in a UEV assembler (" + frame.size() + " recipe)");
            put(x0 - 6, 5, z0 - 6, ConfluenceTier.celestialAltar, 0);
            altar = tile(x0 - 6, 5, z0 - 6, TileCelestialSocketingAltar.class);
            altar.setInventorySlotContents(TileSocketingTable.HOST, host(new ItemStack(Items.diamond_pickaxe), 2, 0));
            altar.setInventorySlotContents(TileSocketingTable.PART, new ItemStack(Content.socketFrame, 1, t10));
            altar.addEmber(TileSocketingTable.emberCost(t10) * 2, false);
            altar.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(TileSocketingTable.starlightCost(t10) * 2, false);
            altar.wake();

            // ---- every augment raised to UEV, and the two UEV augments
            int augs = 0, withRecipe = 0;
            for (SocketType ty : SocketTypes.all()) {
                if (!(ty.item instanceof ItemAugment ia) || ia.firstTier >= t10) continue;
                augs++;
                if (!recipes(ty.item, t10).isEmpty()) withRecipe++;
                else log("  no UEV assembler recipe for " + ty.id);
            }
            check(
                augs >= 10 && withRecipe == augs && ItemAugment.CRAFTED_TIERS >= t10 + 1,
                "every augment (" + augs + ") has a UEV assembler recipe, 9 to 10");
            check(
                !recipes(UevContent.flameShield, t10).isEmpty() && !recipes(UevContent.explosionCharm, t10).isEmpty()
                    && UevContent.flameShieldType.kind == SocketKind.AUGMENT
                    && ((ItemAugment) UevContent.flameShield).firstTier == t10,
                "the Flame Shield and the Explosion Charm are UEV augments, made in a UEV assembler");
        }

        void runes(int t10, double power) throws Exception {
            SocketType genesis = SocketTypes.get("embers.rune_genesis"), ending = SocketTypes.get("embers.rune_ending");
            check(
                genesis != null && genesis.kind == SocketKind.RUNE
                    && ending != null
                    && ending.kind == SocketKind.RUNE
                    && ItemRune.maxTier >= t10
                    && Integer.valueOf(t10)
                        .equals(TileRuneScribe.PLATES.get("plateInfinity")),
                "the Runes of Genesis and Ending are registered; infinity plates make tier-10 runes");
            ItemStack r10 = ItemRuneStencil
                .runeOf(new ItemStack(Content.runeStencil, 1, UevContent.stencilGenesis), t10);
            check(
                r10 != null && r10.getItem() == UevContent.runeGenesis && r10.getItemDamage() == t10,
                "the Genesis stencil cuts a UEV rune");
            ItemStack plates = GTOreDictUnificator.get(OrePrefixes.plate, Materials.Infinity, 2);
            scribeTest = plates != null && TileRuneScribe.tierOf(plates) == t10;
            put(x0 + 6, 5, z0 - 6, Content.runeScribe, 0);
            scribe = tile(x0 + 6, 5, z0 - 6, TileRuneScribe.class);
            check(
                scribe.getEmberCapacity() >= TileRuneScribe.emberCost(t10)
                    && scribe.getStarlightStorage(ForgeDirection.UNKNOWN)
                        .getMaxStarlight() >= TileRuneScribe.starlightCost(t10),
                "the Rune Scribe holds a tier-10 rune's " + f(TileRuneScribe.emberCost(t10)) + " ember");
            if (scribeTest) {
                scribe.addEmber(TileRuneScribe.emberCost(t10), false);
                scribe.getStarlightStorage(ForgeDirection.UNKNOWN)
                    .addStarlight(TileRuneScribe.starlightCost(t10), false);
                scribe.setInventorySlotContents(TileRuneScribe.PLATE, plates);
                scribe.setInventorySlotContents(
                    TileRuneScribe.STENCIL,
                    new ItemStack(Content.runeStencil, 1, UevContent.stencilEnding));
                scribe.wake();
            } else log("NOTE no GT infinity plate here: the Rune Scribe's tier-10 cut is not run");

            // ---- Genesis: mends and regrows heat for ember, capped
            ItemStack pick = host(new ItemStack(Items.diamond_pickaxe), 1, t10);
            pick.setItemDamage(100);
            boolean in = SocketHosts.insert(pick, genesis.stack(t10, 1, 0));
            double gp = 0;
            for (SocketHosts.Active act : SocketHosts.effects(pick)) if (act.type == genesis) gp = act.power;
            p.inventory.mainInventory[5] = jar(1_000_000);
            int expectFix = Math.min(100, (int) Math.floor(UevEffects.Genesis.repairRate(gp) * 5 + 1e-9));
            int expectHeat = Math.min(
                SocketHosts.heatToTemper(SocketHosts.level(pick)),
                (int) Math.floor(UevEffects.Genesis.heatRate(gp) * 5 + 1e-9));
            int[] got = UevContent.GENESIS.mend(p, pick, gp, 5);
            double paid = 1_000_000 - jarEmber(p.inventory.mainInventory[5]);
            check(
                in && gp > 0
                    && got[0] == expectFix
                    && pick.getItemDamage() == 100 - expectFix
                    && got[1] == expectHeat
                    && SocketHosts.heat(pick) == expectHeat
                    && near(
                        paid,
                        expectFix * UevConfig.genesisEmberPerPoint + expectHeat * UevConfig.genesisEmberPerHeat)
                    && UevEffects.Genesis.repairRate(gp) <= UevConfig.genesisRepairCap + 1e-9,
                "Genesis mended " + got[0]
                    + " durability and regrew "
                    + got[1]
                    + " heat in 5 seconds (at most "
                    + f(UevConfig.genesisRepairCap)
                    + " a second) for "
                    + f(paid)
                    + " ember from a Starforged Jar");
            FakePlayer poor = player("EmbersUevPoor");
            poor.inventory.mainInventory[0] = jar(UevConfig.genesisEmberPerPoint * 3 + 1);
            int[] part = UevContent.GENESIS.mend(poor, pick, gp, 5);
            FakePlayer none = player("EmbersUevNone");
            int[] nothing = UevContent.GENESIS.mend(none, pick, gp, 5);
            check(
                part[0] == 3 && part[1] == 0 && nothing[0] == 0 && nothing[1] == 0,
                "with ember for three points it mends three; with no ember nothing");

            // ---- Ending: a capped execute below its health share
            EntityZombie z = zombie(x0 + 0.5, 5, z0 + 3.5);
            float full = UevEffects.Ending.execute(z, 10f, power);
            z.setHealth((float) (z.getMaxHealth() * UevConfig.endingThreshold * 0.5));
            float low = UevEffects.Ending.execute(z, 10f, power), big = UevEffects.Ending.execute(z, 1000f, power);
            double bonus = UevEffects.Ending.bonus(power);
            check(
                full == 10f && Math.abs(low - 10 * (1 + bonus)) < 1e-3
                    && Math.abs(bonus - UevConfig.endingCap) < 1e-9
                    && Math.abs(big - (1000 + UevConfig.endingMaxExtra)) < 1e-2,
                "Ending: a blow of 10 on a healthy target stays 10; below "
                    + Math.round(UevConfig.endingThreshold * 100)
                    + "% health it lands as "
                    + low
                    + " (capped), and never more than "
                    + f(UevConfig.endingMaxExtra)
                    + " extra");
            z.setDead();
        }

        void augmentEffects(double power) {
            EntityZombie z = zombie(x0 - 3.5, 5, z0 + 3.5);
            ItemStack chest = new ItemStack(Items.diamond_chestplate);
            // Flame Shield: a share in ember, once a blow
            FakePlayer a = player("EmbersUevShield");
            a.inventory.mainInventory[0] = jar(100_000);
            double share = UevEffects.FlameShield.share(power);
            float taken = UevContent.FLAME_SHIELD.defend(a, chest, DamageSource.causeMobDamage(z), 10f, power);
            float again = UevContent.FLAME_SHIELD.defend(a, chest, DamageSource.causeMobDamage(z), 10f, power);
            double paid = 100_000 - jarEmber(a.inventory.mainInventory[0]);
            FakePlayer broke = player("EmbersUevBroke");
            float unpaid = UevContent.FLAME_SHIELD.defend(broke, chest, DamageSource.causeMobDamage(z), 10f, power);
            FakePlayer v = player("EmbersUevVoid");
            v.inventory.mainInventory[0] = jar(100_000);
            float voidHit = UevContent.FLAME_SHIELD.defend(v, chest, DamageSource.outOfWorld, 10f, power);
            check(
                Math.abs(share - UevConfig.flameShieldCap) < 1e-9 && Math.abs(taken - 10 * (1 - share)) < 1e-3
                    && again == 10f
                    && near(paid, 10 * share * UevConfig.flameShieldEmberPerPoint)
                    && unpaid == 10f
                    && voidHit == 10f,
                "Flame Shield: a blow of 10 lands as " + taken
                    + " for "
                    + f(paid)
                    + " ember (capped, once a blow); without ember, or from the void, it lands in full");
            // Explosion Charm
            FakePlayer c = player("EmbersUevCharm");
            float blast = UevContent.CHARM.defend(c, chest, DamageSource.setExplosionSource(null), 10f, power);
            FakePlayer c2 = player("EmbersUevCharm2");
            float melee = UevContent.CHARM.defend(c2, chest, DamageSource.causeMobDamage(z), 10f, power);
            double cut = UevEffects.ExplosionCharm.cut(power);
            check(
                Math.abs(cut - UevConfig.charmCap) < 1e-9 && Math.abs(blast - 10 * (1 - cut)) < 1e-3 && melee == 10f,
                "Explosion Charm: a blast of 10 lands as " + blast + " (capped); a blow, in full");
            z.setDead();
        }

        void crown(int t10) {
            // ---- the Confluence Crown: a tier-10 host of eight sockets, for augments, runes and gems
            ItemStack crown = new ItemStack(UevContent.crown);
            check(
                SocketHosts.isHostItem(crown) && SocketHosts.hostTier(crown) == 10
                    && SocketHosts.maxSlotsEver(crown) == Math.min(MagicConfig.socketMaxSlots, 11),
                "the Confluence Crown is a socket host of tier " + SocketHosts.hostTier(crown)
                    + " ("
                    + SocketHosts.maxSlotsEver(crown)
                    + " sockets)");
            host(crown, 8, t10);
            boolean aug = SocketHosts.insert(crown, new ItemStack(UevContent.flameShield, 1, t10));
            boolean rune = SocketHosts.insert(crown, new ItemStack(UevContent.runeGenesis, 1, t10));
            boolean gems = SocketTypes.get("sorcery.gem.aevitas") != null;
            boolean gem = !gems || SocketHosts.insert(
                crown,
                SocketTypes.get("sorcery.gem.aevitas")
                    .stack(3, 1, 0));
            check(
                SocketHosts.slots(crown) == Math.min(MagicConfig.socketMaxSlots, 11) && aug && rune && gem,
                "tempered, it opens " + SocketHosts.slots(crown)
                    + " sockets and takes an augment, a rune"
                    + (gems ? " and a constellation gem" : " (Sorcery's gems absent)"));
            // the Genesis Cycle in the crown
            SocketSet cycle = SocketSets.get("embers.genesis_cycle");
            boolean members = true;
            for (String id : UevContent.CYCLE_TYPES) members &= SocketTypes.get(id) != null;
            check(
                cycle == UevContent.genesisCycle && cycle.typeIds.length == 5 && UevCrown.isHybrid(cycle),
                "the Genesis Cycle set of five is registered (a hybrid set)");
            if (members) {
                SocketHosts.insert(crown, new ItemStack(UevContent.runeEnding, 1, t10));
                SocketHosts.insert(
                    crown,
                    SocketTypes.get("sorcery.gem.evorsio")
                        .stack(3, 1, 0));
                boolean woke = false;
                double cp = 0;
                for (SocketHosts.Active act : SocketHosts.effects(crown)) if (act.set == cycle) {
                    woke = true;
                    cp = act.power;
                }
                EntityZombie weak = zombie(x0 + 3.5, 5, z0 + 3.5);
                weak.setHealth(2);
                FakePlayer hurt = player("EmbersUevCycle");
                hurt.setHealth(10);
                UevContent.CYCLE.attack(hurt, crown, weak, 5f, cp);
                float healed = hurt.getHealth() - 10;
                check(
                    woke && Math.abs(healed - UevEffects.GenesisCycle.heal(cp)) < 1e-3
                        && UevEffects.GenesisCycle.heal(cp) <= UevConfig.cycleHealCap + 1e-9,
                    "the Genesis Cycle wakes in the crown; a felling blow gives back " + healed + " health (capped)");
                weak.setDead();
            } else log("NOTE Sorcery's gems are missing: the Genesis Cycle is not woken");

            // ---- four hybrid sets on the other armour wake it
            FakePlayer k = player("EmbersUevCrown");
            ItemStack cloak = host(new ItemStack(EvContent.ashenCloak), 4, t10),
                legs = host(new ItemStack(EvContent.ashenLeggings), 4, t10),
                boots = host(new ItemStack(EvContent.ashenBoots), 4, t10);
            if (SocketTypes.get("sorcery.gem.fornax") != null && SocketTypes.get("sorcery.gem.evorsio") != null
                && SocketTypes.get("sorcery.gem.armara") != null
                && SocketTypes.get("sorcery.gem.ulteria") != null) {
                // Forgefire and Starbore on the cloak, Emberward on the leggings, Comet on the boots
                String[][] pieces = {
                    { "embers.superheater", "sorcery.gem.fornax", "embers.blasting_core", "sorcery.gem.evorsio" },
                    { "embers.rune_warding", "sorcery.gem.armara" }, { "embers.caster_orb", "sorcery.gem.ulteria" } };
                ItemStack[] hosts = { cloak, legs, boots };
                for (int i = 0; i < 3; i++) for (String id : pieces[i]) SocketHosts.insert(
                    hosts[i],
                    SocketTypes.get(id)
                        .stack(3, 1, 0));
            } else {
                // Sorcery's gems are absent: four stand-in sets of the UEV socketables, counted as hybrid
                log("NOTE Sorcery's gems are absent: four stand-in sets wake the crown");
                standIns();
                for (SocketType ty : new SocketType[] { UevContent.flameShieldType, UevContent.explosionCharmType,
                    UevContent.genesisType, UevContent.endingType }) SocketHosts.insert(cloak, ty.stack(t10, 1, 0));
            }
            k.inventory.armorInventory[0] = boots;
            k.inventory.armorInventory[1] = legs;
            k.inventory.armorInventory[2] = cloak;
            k.inventory.armorInventory[3] = crown;
            k.inventory.mainInventory[0] = jar(100_000);
            int sets = UevCrown.hybridSets(k)
                .size();
            int woke0 = UevCrown.woke;
            boolean awake = UevCrown.update(k, crown);
            double paid = 100_000 - jarEmber(k.inventory.mainInventory[0]);
            check(
                sets >= UevConfig.crownSets && awake
                    && UevCrown.awake(k)
                    && UevCrown.woke == woke0 + 1
                    && near(paid, UevConfig.crownEmber)
                    && UevCrown.isAwakeTag(crown),
                "with " + sets
                    + " hybrid sets on the other armour the crown wakes, for "
                    + f(paid)
                    + " ember a second");
            EntityZombie z = zombie(x0 - 3.5, 5, z0 - 2.5);
            LivingHurtEvent in = new LivingHurtEvent(k, DamageSource.causeMobDamage(z), 10f);
            UevCrown.EVENTS.hurt(in);
            LivingHurtEvent out = new LivingHurtEvent(z, DamageSource.causePlayerDamage(k), 10f);
            UevCrown.EVENTS.hurt(out);
            check(
                Math.abs(in.ammount - 10 * (1 - UevConfig.crownCut)) < 1e-3
                    && Math.abs(out.ammount - 10 * (1 + UevConfig.crownBoost)) < 1e-3,
                "awake: a blow of 10 taken lands as " + in.ammount + ", one dealt as " + out.ammount + " (capped)");
            z.setDead();
            // sets taken off (the cloak): it sleeps; no ember: it sleeps
            k.inventory.armorInventory[2] = null;
            boolean still = UevCrown.update(k, crown);
            k.inventory.armorInventory[2] = cloak;
            k.inventory.mainInventory[0] = jar(0);
            boolean dry = UevCrown.update(k, crown);
            check(
                (UevCrown.hybridSets(k)
                    .size() >= UevConfig.crownSets) && !still
                    && !dry
                    && !UevCrown.awake(k)
                    && !UevCrown.isAwakeTag(crown),
                "with sets taken off, or the jars dry, it sleeps again");
        }

        /** Four sets of the UEV socketables that count as hybrid (only while Sorcery's gems are absent). */
        static void standIns() {
            if (!UevCrown.TEST_SETS.isEmpty()) return;
            SocketEffect none = new SocketEffect() {};
            String[][] pairs = { { "embers.flame_shield", "embers.explosion_charm" },
                { "embers.rune_genesis", "embers.rune_ending" }, { "embers.flame_shield", "embers.rune_genesis" },
                { "embers.explosion_charm", "embers.rune_ending" } };
            for (int i = 0; i < pairs.length; i++)
                UevCrown.TEST_SETS.add(SocketSets.register(new SocketSet("embers.uev_test_" + i, none, pairs[i])));
        }

        @Override
        void step(int t) {
            if (t != 60) return;
            ItemStack out = altar.getStackInSlot(TileSocketingTable.OUT);
            check(
                altar.raised == 1 && out != null && SocketHosts.highestSocketTier(out) == UevContent.TIER,
                "the Celestial Socketing Altar raised a socket to tier 10 (socket tier XI) with the frame");
            if (scribeTest) {
                ItemStack rune = scribe.getStackInSlot(TileRuneScribe.OUT);
                check(
                    rune != null && rune.getItem() == UevContent.runeEnding && rune.getItemDamage() == UevContent.TIER,
                    "the Rune Scribe cut a UEV Rune of Ending from infinity plates");
            }
            check(!waila(altar).isEmpty() && !waila(scribe).isEmpty(), "WAILA has lines for the altar and the scribe");
            done();
        }
    }

    // ------------------------------------------------------------------------------------------------ forged
    static final class Forged extends UevStep {

        FakePlayer p;

        Forged() {
            super(904, 900);
        }

        @Override
        public int timeoutTicks() {
            return 100;
        }

        void hold(ItemStack s) {
            p.inventory.mainInventory[0] = s;
            p.inventory.currentItem = 0;
        }

        /** A 5x5 stone wall in the x-y plane at z = wz, centred on (x, y). */
        void wall(int x, int y, int wz) {
            for (int dx = -2; dx <= 2; dx++) for (int dy = -2; dy <= 2; dy++) put(x + dx, y + dy, wz, Blocks.stone, 0);
        }

        int stoneLeft(int x, int y, int wz, boolean ring) {
            int n = 0;
            for (int dx = -2; dx <= 2; dx++) for (int dy = -2; dy <= 2; dy++) {
                boolean outer = Math.abs(dx) == 2 || Math.abs(dy) == 2;
                if (outer == ring && w.getBlock(x + dx, y + dy, wz) == Blocks.stone) n++;
            }
            return n;
        }

        @Override
        void setUp() throws Exception {
            p = player("EmbersUevForged");

            // ---- Starforged Infinity's trait
            boolean onMaterial = false;
            for (ForgedMaterials.MaterialTrait mt : ForgedMaterials.traits(UevForged.STARFORGED))
                onMaterial |= UevForged.TRAIT_STARFORGED.equals(mt.id) && mt.level == UevConfig.starforgedLevel;
            check(
                onMaterial && ToolTraits.effect(UevForged.TRAIT_STARFORGED) == UevForged.STARFORGED_TRAIT
                    && ToolTraits.effect(UevForged.TRAIT_REACH) == UevForged.REACH,
                "Starforged Infinity parts carry the starforged trait (level " + UevConfig.starforgedLevel
                    + "); the reach trait is registered");
            double sp = ToolTraits.power(UevConfig.starforgedLevel, 10);
            ItemStack plain = new ItemStack(Items.diamond_pickaxe);
            p.onGround = false;
            float air = UevForged.STARFORGED_TRAIT.breakSpeed(p, plain, Blocks.stone, 0, 2f, sp);
            p.onGround = true;
            float ground = UevForged.STARFORGED_TRAIT.breakSpeed(p, plain, Blocks.stone, 0, 2f, sp);
            EntityZombie z = new EntityZombie(w);
            z.setPosition(x0 + 0.5, 5, z0 - 3.5);
            w.spawnEntityInWorld(z);
            float hit = UevForged.STARFORGED_TRAIT.attack(p, plain, z, 10f, sp);
            double restore = UevEffects.Starforged.restore(sp), dmg = UevEffects.Starforged.damage(sp);
            check(
                Math.abs(air - 2 * restore) < 1e-3 && ground == 2f
                    && restore <= UevConfig.starforgedRestore + 1e-9
                    && Math.abs(hit - 10 * (1 + dmg)) < 1e-3
                    && dmg <= UevConfig.starforgedDamageCap + 1e-9,
                "starforged: in the air it digs x" + String.format("%.1f", restore)
                    + " (the speed lost, given back), on the ground as before; hits "
                    + hit
                    + " of 10 (capped)");
            z.setDead();
            if (ForgedMaterials.known(UevForged.STARFORGED)) {
                ItemStack pick = ForgedTools
                    .make(ToolParts.HEAD_PICKAXE, UevForged.STARFORGED, UevForged.STARFORGED, UevForged.STARFORGED);
                ToolStats st = ForgedTools.stats(pick);
                int heads = 0;
                for (int k : new int[] { 0, 1, 2, 3, ToolParts.HEAD_HAMMER, ToolParts.HEAD_EXCAVATOR })
                    for (GTRecipe r : recipes(ToolParts.item, k)) if (r.mOutputs[0].hasTagCompound()
                        && UevForged.STARFORGED.equals(
                            r.mOutputs[0].getTagCompound()
                                .getString(ToolParts.MATERIAL))
                        && ToolParts.traits(r.mOutputs[0])
                            .tagCount() == 0)
                        heads++;
                check(
                    st != null && st.traits.containsKey(UevForged.TRAIT_STARFORGED) && heads == 6,
                    "a Starforged Infinity pickaxe: harvest level " + (st == null ? -1 : st.harvestLevel)
                        + ", host tier "
                        + (st == null ? -1 : st.hostTier)
                        + "; its six heads in a UEV assembler ("
                        + heads
                        + ")");
            } else log("NOTE Starforged Infinity (Sorcery's Werkstoff) isn't in this pack: its parts are not tested");

            // ---- the Grandhammer of the Confluence
            String m = UevForged.grandMaterial();
            if (m == null || LuvContent.forgedHammer == null) {
                log("NOTE no material with tool stats (or no forged hammer): the Grandhammer is not run");
                return;
            }
            log("Grandhammer material: " + m);
            ItemStack hammer = UevForged.grandhammer(m);
            ToolStats st = ForgedTools.stats(hammer);
            Double reach = st == null ? null : st.traits.get(UevForged.TRAIT_REACH);
            int ring = UevForged.ringOf(hammer);
            check(
                hammer != null && hammer.getItem() == LuvContent.forgedHammer
                    && ForgedTools.kind(hammer) == 4
                    && UevForged.isGrandhammer(hammer)
                    && !UevForged.isGrandhammer(ForgedTools.make(ToolParts.HEAD_HAMMER, m, m, m))
                    && reach != null
                    && ring == UevEffects.Reach.ring(reach)
                    && ring <= UevConfig.grandhammerRing,
                "the Grandhammer is a forged hammer of " + ForgedMaterials.displayName(m)
                    + " with the reach trait on its head: "
                    + ring
                    + " outer-ring blocks a swing (at most "
                    + UevConfig.grandhammerRing
                    + ")");
            boolean recipe = false;
            for (GTRecipe r : recipes(ToolParts.item, ToolParts.HEAD_HAMMER)) {
                NBTTagList tl = ToolParts.traits(r.mOutputs[0]);
                for (int i = 0; i < tl.tagCount(); i++) recipe |= UevForged.TRAIT_REACH.equals(
                    tl.getCompoundTagAt(i)
                        .getString(ToolParts.ID));
            }
            check(recipe, "its head (with the reach trait) is made in a UEV assembler");

            // the outer ring of a 5x5 wall facing north, for ember
            int wz = z0 + 3, wy = 6;
            wall(x0, wy, wz);
            hold(hammer);
            p.inventory.mainInventory[1] = jar(100_000);
            long t0 = System.nanoTime();
            int broke = UevForged.breakRing(hammer, p, x0, wy, wz, 2);
            double us = (System.nanoTime() - t0) / 1000.0;
            double paid = 100_000 - jarEmber(p.inventory.mainInventory[1]);
            check(
                broke == Math.min(16, ring) && stoneLeft(x0, wy, wz, true) == 16 - broke
                    && stoneLeft(x0, wy, wz, false) == 9
                    && near(paid, broke * UevConfig.grandhammerEmber),
                "it broke " + broke
                    + " blocks of the outer ring (the 3x3 left to the hammer) for "
                    + f(paid)
                    + " ember");
            check(
                us < 50_000,
                "PERF a Grandhammer ring (" + broke + " blocks) costs " + String.format("%.0f", us) + " us");

            // a whole swing through the break event and the hammer's own hook: 24 blocks, the ring only once
            for (int dx = -2; dx <= 2; dx++)
                for (int dy = -2; dy <= 2; dy++) w.setBlock(x0 + dx, wy + dy, wz, Blocks.stone, 0, 3);
            p.setPositionAndRotation(x0 + 0.5, 5, z0 + 0.5, 0, 0); // looking south at the wall
            int r0 = UevForged.ringBroken, e0 = ItemForgedAoe.extra;
            MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(x0, wy, wz, w, Blocks.stone, 0, p));
            int byEvent = UevForged.ringBroken - r0;
            ((ItemForgedAoe) LuvContent.forgedHammer).onBlockStartBreak(hammer, x0, wy, wz, p);
            check(
                byEvent == Math.min(16, ring) && UevForged.ringBroken - r0 == byEvent
                    && ItemForgedAoe.extra - e0 == 8
                    && stoneLeft(x0, wy, wz, true) == 16 - byEvent
                    && stoneLeft(x0, wy, wz, false) == 1,
                "a swing: the break event breaks " + byEvent
                    + " of the ring, the hammer its "
                    + (ItemForgedAoe.extra - e0)
                    + " around, and the ring never again for those");
            // sneaking, or no ember: nothing more
            for (int dx = -2; dx <= 2; dx++)
                for (int dy = -2; dy <= 2; dy++) w.setBlock(x0 + dx, wy + dy, wz, Blocks.stone, 0, 3);
            p.inventory.mainInventory[1] = jar(0);
            int dry = UevForged.breakRing(hammer, p, x0, wy, wz, 2);
            check(dry == 0 && stoneLeft(x0, wy, wz, true) == 16, "with the jars dry it breaks no ring");
        }

        @Override
        void step(int t) {
            if (t == 2) done();
        }
    }
}
