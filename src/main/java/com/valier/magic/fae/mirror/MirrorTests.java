package com.valier.magic.fae.mirror;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;

import com.valier.magic.fae.FaeContent;
import com.valier.magic.fae.bower.TileFaeBower;
import com.valier.magic.fae.genetics.FaeSpecies;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;

import forestry.api.apiculture.BeeManager;
import forestry.api.apiculture.EnumBeeType;
import forestry.api.apiculture.IAlleleBeeSpecies;
import forestry.api.apiculture.IBee;
import forestry.api.genetics.IAllele;

/**
 * The mirror's self-tests ({@code fairy.mirror.*}): every bee species of every mod has its fairy, and each one makes
 * its bee's products through a Fairy Bower; glamouring keeps the bee whole; a real Bower pairs, works, ages and leaves
 * young on its clock; Forestry's mutations happen in a Bower; and the cost of a mirrored cycle.
 */
public final class MirrorTests {

    private MirrorTests() {}

    static final int X0 = 41600, Z0 = 9600, Y = 180;

    public static void register() {
        SelfTests.register("fairy.mirror.registry", Registry::new);
        SelfTests.register("fairy.mirror.glamour", Glamour::new);
        SelfTests.register("fairy.mirror.produce", Produce::new);
        SelfTests.register("fairy.mirror.bower", BowerRun::new);
        SelfTests.register("fairy.mirror.mutation", Mutation::new);
        SelfTests.register("fairy.mirror.breed", Breed::new); // 1.9: no dice
        SelfTests.register("fairy.mirror.perf", Perf::new);
    }

    static IAlleleBeeSpecies byUid(String uid) {
        for (IAlleleBeeSpecies s : MirrorFairies.species()) if (s.getUID()
            .equals(uid)) return s;
        return null;
    }

    static ItemStack beeStack(String uid, EnumBeeType t) {
        IAllele[] tpl = BeeManager.beeRoot.getTemplate(uid);
        if (tpl == null) return null;
        IBee b = BeeManager.beeRoot.templateAsIndividual(tpl);
        if (t == EnumBeeType.QUEEN) b.mate(BeeManager.beeRoot.templateAsIndividual(tpl));
        return BeeManager.beeRoot.getMemberStack(b, t.ordinal());
    }

    /** A test area with a Bower and flowers of every common kind round it. */
    abstract static class Base extends SelfTestStep {

        WorldServer w;
        int x0, z0;
        final int slot;
        long savedTime;
        double savedProd, savedLife, savedMut;
        int savedCycle;

        Base(int slot) {
            this.slot = slot;
        }

        void setUp() {
            w = TestArea.overworld();
            x0 = X0 + 64 * slot;
            z0 = Z0;
            hold();
            TestArea.fill(w, x0, Y - 1, z0, x0 + 31, Y - 1, z0 + 31, Blocks.grass, 0);
            TestArea.clearToSky(w, x0, Y, z0, x0 + 31, Y + 20, z0 + 31);
            savedTime = w.getWorldTime();
            w.setWorldTime(6000);
            w.getWorldInfo()
                .setRaining(false);
            w.getWorldInfo()
                .setThundering(false);
            w.rainingStrength = w.prevRainingStrength = 0f;
            savedProd = MirrorConfig.production;
            savedLife = MirrorConfig.lifespan;
            savedMut = MirrorConfig.mutation;
            savedCycle = MirrorConfig.cycleTicks;
            forcePlains();
        }

        /** The area's chunks as plains (temperate, normal humidity), whatever biome the test place has. */
        final java.util.Map<Long, Integer> savedBiomes = new java.util.HashMap<>();

        void forcePlains() {
            int id = net.minecraft.world.biome.BiomeGenBase.plains.biomeID;
            for (int x = x0 - 16; x <= x0 + 48; x++) for (int z = z0 - 16; z <= z0 + 48; z++) {
                long key = ((long) x << 32) ^ (z & 0xffffffffL);
                if (!savedBiomes.containsKey(key)) savedBiomes.put(key, w.getBiomeGenForCoords(x, z).biomeID);
                com.valier.magic.confluence.rite.WorldRites.BiomeShaping
                    .setBiome(w.getChunkFromBlockCoords(x, z), (z & 15) << 4 | (x & 15), id);
            }
        }

        void restoreBiomes() {
            for (java.util.Map.Entry<Long, Integer> e : savedBiomes.entrySet()) {
                int x = (int) (e.getKey() >> 32), z = (int) (long) e.getKey();
                com.valier.magic.confluence.rite.WorldRites.BiomeShaping
                    .setBiome(w.getChunkFromBlockCoords(x, z), (z & 15) << 4 | (x & 15), e.getValue());
            }
            savedBiomes.clear();
        }

        void hold() {
            TestArea.keepLoaded(w, (x0 - 16) >> 4, (z0 - 16) >> 4, (x0 + 48) >> 4, (z0 + 48) >> 4);
        }

        TileFaeBower bower(int x, int z) {
            w.setBlock(x, Y, z, FaeContent.bower, 3, 3);
            TileEntity te = w.getTileEntity(x, Y, z);
            if (te instanceof TileFaeBower b) b.setInventorySlotContents(TileFaeBower.FUEL, new ItemStack(com.valier.magic.embers.Content.shardEmber, 32));
            return te instanceof TileFaeBower b ? b : null;
        }

        @Override
        public void cleanup() {
            MirrorConfig.production = savedProd;
            MirrorConfig.lifespan = savedLife;
            MirrorConfig.mutation = savedMut;
            if (savedCycle > 0) MirrorConfig.cycleTicks = savedCycle;
            if (w == null) return;
            hold();
            restoreBiomes();
            TestArea.clear(w, x0 - 2, Y - 1, z0 - 2, x0 + 33, Y + 20, z0 + 33);
            TestArea.fill(w, x0, Y - 1, z0, x0 + 31, Y - 1, z0 + 31, Blocks.air, 0);
            w.setWorldTime(savedTime);
        }
    }

    /** Every bee species of every bee mod has a fairy; each converts to its bee and back with its genes whole. */
    static final class Registry extends SelfTestStep {

        @Override
        public void begin() {
            List<IAlleleBeeSpecies> all = MirrorFairies.species();
            Set<String> mods = new HashSet<>();
            int bees = 0, made = 0, round = 0;
            List<String> bad = new ArrayList<>();
            for (IAllele a : forestry.api.genetics.AlleleManager.alleleRegistry.getRegisteredAlleles()
                .values()) if (a instanceof IAlleleBeeSpecies) bees++;
            for (IAlleleBeeSpecies s : all) {
                String uid = s.getUID();
                mods.add(uid.contains(".") ? uid.substring(0, uid.indexOf('.')) : uid);
                ItemStack h = MirrorFairies.pure(s, MirrorFairies.HEIR);
                if (h == null) {
                    if (bad.size() < 10) bad.add(uid);
                    continue;
                }
                made++;
                ItemStack bee = MirrorFairies.toBee(h);
                ItemStack back = MirrorFairies.fromBee(bee);
                IBee b0 = MirrorFairies.bee(h), b1 = MirrorFairies.bee(back);
                if (bee != null && BeeManager.beeRoot.getType(bee) == EnumBeeType.PRINCESS
                    && b0 != null
                    && b1 != null
                    && b0.isGeneticEqual(b1)
                    && b1.getGenome()
                        .getPrimary() == s)
                    round++;
                else if (bad.size() < 10) bad.add(uid + " (round trip)");
            }
            log(
                "bee species registered " + bees
                    + ", mirrored "
                    + all.size()
                    + ", roots "
                    + MirrorFairies.rootUids()
                        .size()
                    + ", from "
                    + mods);
            check(all.size() >= 100, "the pack's bees are mirrored: " + all.size());
            check(
                all.size() == bees - MirrorConfig.blacklist.length || all.size() == bees,
                "every bee species, no gaps");
            for (String m : new String[] { "forestry", "magicbees", "gregtech", "extrabees" })
                check(mods.contains(m), "bees of " + m + " are mirrored");
            check(made == all.size(), "every species has a pure-bred fairy: " + made + "/" + all.size() + " " + bad);
            check(round == made, "every fairy is its bee, both ways: " + round + "/" + made + " " + bad);
            check(
                MirrorFairies.item != null
                    && MirrorFairies.item.getItemStackLimit(new ItemStack(MirrorFairies.item, 1, 0)) == 64,
                "Sprites stack to 64");
            Set<Integer> looks = new HashSet<>();
            boolean lookOk = true;
            for (IAlleleBeeSpecies sp : all) {
                int li = MirrorFairies.lookIndex(sp);
                if (li < 0 || li >= FaeSpecies.count()) lookOk = false;
                looks.add(li);
            }
            check(lookOk, "every bee fairy has one of the fairies' own looks");
            check(looks.size() >= 8, "bee fairies fly in many looks round a Bower: " + looks.size());
            ItemStack forest = MirrorFairies.pure(byUid("forestry.speciesForest"), MirrorFairies.SOVEREIGN);
            check(
                forest != null && forest.getDisplayName()
                    .contains("Forest"),
                "names read as the bee's: " + (forest == null ? "-" : forest.getDisplayName()));
            done();
        }
    }

    /** Any bee and one Fairy Dust make the fairy of that very bee. */
    static final class Glamour extends SelfTestStep {

        @Override
        public void begin() {
            GlamourRecipe r = new GlamourRecipe();
            InventoryCrafting inv = new InventoryCrafting(new Container() {

                @Override
                public boolean canInteractWith(EntityPlayer p) {
                    return true;
                }
            }, 3, 3);
            String[] uids = { "forestry.speciesForest", "forestry.speciesMeadows", "gregtech.bee.speciesCopper" };
            EnumBeeType[] types = { EnumBeeType.PRINCESS, EnumBeeType.DRONE, EnumBeeType.QUEEN };
            int tried = 0;
            for (String uid : uids) {
                for (EnumBeeType t : types) {
                    ItemStack bee = beeStack(uid, t);
                    if (bee == null) continue;
                    tried++;
                    inv.setInventorySlotContents(0, bee);
                    inv.setInventorySlotContents(4, FaeContent.dust(FaeSpecies.SYLVAN, 1));
                    check(r.matches(inv, null), "a " + uid + " " + t + " and Fairy Dust match");
                    ItemStack f = r.getCraftingResult(inv);
                    int want = MirrorFairies.casteOf(t);
                    check(
                        MirrorFairies.isMirror(f) && f.getItemDamage() == want,
                        "it makes the " + MirrorFairies.CASTES[want]);
                    IBee b0 = BeeManager.beeRoot.getMember(bee), b1 = MirrorFairies.bee(f);
                    check(b0 != null && b1 != null && b0.isGeneticEqual(b1), "every gene kept");
                    if (t == EnumBeeType.QUEEN) check(b1 != null && b1.getMate() != null, "a queen keeps her mate");
                    inv.setInventorySlotContents(0, null);
                    inv.setInventorySlotContents(4, null);
                }
            }
            check(tried >= 6, "glamour tried on " + tried + " bees");
            inv.setInventorySlotContents(0, beeStack("forestry.speciesForest", EnumBeeType.DRONE));
            check(!r.matches(inv, null), "a bee alone does not match");
            inv.setInventorySlotContents(1, beeStack("forestry.speciesForest", EnumBeeType.DRONE));
            inv.setInventorySlotContents(4, FaeContent.dust(FaeSpecies.SYLVAN, 1));
            check(!r.matches(inv, null), "two bees do not match");
            done();
        }
    }

    /**
     * Every mirrored species, in a real Bower's housing, makes its bee's products: the bee's own produceStacks, rolled
     * with production raised, until each species with products has given at least one (the resources check).
     */
    static final class Produce extends Base {

        Produce() {
            super(0);
        }

        @Override
        public int timeoutTicks() {
            return 6000;
        }

        @Override
        public void begin() {
            setUp();
            TileFaeBower b = bower(x0 + 8, z0 + 8);
            check(b != null, "a Bower is placed");
            BowerHousing h = new BowerHousing(b);
            MirrorConfig.production = 50;
            int withProducts = 0, gave = 0;
            Set<String> kinds = new HashSet<>();
            List<String> miss = new ArrayList<>();
            for (IAlleleBeeSpecies sp : MirrorFairies.species()) {
                Map<ItemStack, Float> p = sp.getProductChances(), q = sp.getSpecialtyChances();
                if ((p == null || p.isEmpty()) && (q == null || q.isEmpty())) continue;
                if (p == null || p.isEmpty()) continue; // specialty-only species need their bee content (jubilant)
                withProducts++;
                IAllele[] tpl = BeeManager.beeRoot.getTemplate(sp.getUID());
                if (tpl == null) {
                    miss.add(sp.getUID() + " (no template)");
                    continue;
                }
                IBee queen = BeeManager.beeRoot.templateAsIndividual(tpl);
                queen.mate(BeeManager.beeRoot.templateAsIndividual(tpl));
                boolean got = false;
                for (int i = 0; i < 40 && !got; i++) {
                    ItemStack[] made = queen.produceStacks(h);
                    if (made != null) for (ItemStack s : made) if (s != null && s.stackSize > 0) {
                        got = true;
                        kinds.add(net.minecraft.item.Item.getIdFromItem(s.getItem()) + ":" + s.getItemDamage());
                    }
                }
                if (got) gave++;
                else if (miss.size() < 25) miss.add(sp.getUID());
            }
            log("products from " + gave + "/" + withProducts + " species, " + kinds.size() + " kinds of item");
            if (!miss.isEmpty()) log("no products: " + miss);
            check(withProducts >= 100, "species with products: " + withProducts);
            check(gave == withProducts, "every bee's products come out of a Bower: " + gave + "/" + withProducts);
            check(kinds.size() >= 100, "many kinds of product: " + kinds.size());
            done();
        }
    }

    /** A real Bower on its clock: pairs Heir and Sprite, works, ages, dies and leaves an Heir and Sprites. */
    static final class BowerRun extends Base {

        BowerRun() {
            super(1);
        }

        TileFaeBower b;
        boolean crowned;
        int sawProducts;

        @Override
        public void begin() {
            setUp();
            MirrorConfig.cycleTicks = 20;
            MirrorConfig.production = 20;
            MirrorConfig.lifespan = 0.15; // a few cycles of life (enough for a product roll to land)
            b = bower(x0 + 8, z0 + 8);
            check(b != null, "a Bower is placed");
            IAlleleBeeSpecies forest = byUid("forestry.speciesForest");
            check(forest != null, "the Forest bee is mirrored");
            ItemStack sprites = MirrorFairies.pure(forest, MirrorFairies.SPRITE);
            sprites.stackSize = 3;
            b.setInventorySlotContents(TileFaeBower.QUEEN, MirrorFairies.pure(forest, MirrorFairies.HEIR));
            b.setInventorySlotContents(TileFaeBower.MATE, sprites);
            check(!b.canUpdate(), "the Bower never ticks");
        }

        @Override
        public int timeoutTicks() {
            return 2400;
        }

        @Override
        public void tick(int t) {
            hold();
            ItemStack q = b.getStackInSlot(TileFaeBower.QUEEN);
            if (!crowned && q != null && q.getItemDamage() == MirrorFairies.SOVEREIGN) {
                crowned = true;
                ItemStack s = b.getStackInSlot(TileFaeBower.MATE);
                check(s != null && s.stackSize == 2, "one Sprite was used to crown the Heir");
                IBee bee = MirrorFairies.bee(q);
                check(bee != null && bee.getMate() != null, "the Sovereign is a mated queen");
            }
            int heirs = 0, products = 0;
            for (int i = TileFaeBower.OUT; i < TileFaeBower.OUT_END; i++) {
                ItemStack o = b.getStackInSlot(i);
                if (o == null) continue;
                if (MirrorFairies.isMirror(o) && o.getItemDamage() == MirrorFairies.HEIR) heirs++;
                else if (!MirrorFairies.isMirror(o)) products += o.stackSize;
            }
            sawProducts = Math.max(sawProducts, products);
            if (crowned && heirs > 0) {
                check(
                    sawProducts > 0 || b.mirrorState().productsMade > 0,
                    "it made its bee's products: " + sawProducts + " seen, " + b.mirrorState().productsMade + " made");
                check(
                    b.mirrorState().cyclesWorked > 0,
                    "it worked " + b.mirrorState().cyclesWorked + " cycles on the clock");
                check(b.getStackInSlot(TileFaeBower.QUEEN) == null, "the Sovereign's life ended and its slot is empty");
                boolean sprite = false;
                for (int i = TileFaeBower.OUT; i < TileFaeBower.OUT_END; i++) {
                    ItemStack o = b.getStackInSlot(i);
                    if (MirrorFairies.isMirror(o) && o.getItemDamage() == MirrorFairies.SPRITE) sprite = true;
                }
                check(sprite, "it left Sprites too");
                done();
                return;
            }
            if (t == 2000) {
                check(crowned, "the Heir was crowned");
                check(false, "the Sovereign left young within 2000 ticks (error '" + b.mirrorState().error + "')");
                done();
            }
        }
    }

    /** Forestry's own mutation (Forest + Meadows -> Common) happens through a Bower's housing. */
    static final class Mutation extends Base {

        Mutation() {
            super(2);
        }

        @Override
        public void begin() {
            setUp();
            TileFaeBower b = bower(x0 + 8, z0 + 8);
            for (String choice : new String[] { "forestry.speciesCommon", "keep" }) {
                b.target = choice;
                b.setInventorySlotContents(TileFaeBower.QUEEN, MirrorFairies.pure(
                    byUid("forestry.speciesForest"), MirrorFairies.HEIR));
                b.setInventorySlotContents(TileFaeBower.MATE, MirrorFairies.pure(
                    byUid("forestry.speciesMeadows"), MirrorFairies.SPRITE));
                check(MirrorLogic.cycle(b), "crowns without flowers");
                int worked = 0;
                String wanted = choice.equals("keep") ? "forestry.speciesForest" : choice;
                int heirs = 0, sprites = 0;
                while (b.getStackInSlot(TileFaeBower.QUEEN) != null && ++worked <= 200) {
                    MirrorLogic.cycle(b);
                    for (int slot = TileFaeBower.OUT; slot < TileFaeBower.OUT_END; slot++) {
                        ItemStack stack = b.getStackInSlot(slot);
                        if (MirrorFairies.isMirror(stack)) {
                            check(MirrorFairies.bee(stack).getGenome().getPrimary().getUID().equals(wanted),
                                "all mirrored young match " + wanted);
                            if (stack.getItemDamage() == MirrorFairies.HEIR) heirs++;
                            else sprites += stack.stackSize;
                        }
                        if (stack != null) b.setInventorySlotContents(slot, null);
                    }
                }
                check(heirs == 1 && sprites > 0, "one brood without retries for " + wanted);
            }
            done();
        }
    }

    /** 1.9: bee fairies bred with no dice (MirrorBreed): the targets, the species, the traits. */
    static final class Breed extends Base {

        Breed() {
            super(4);
        }

        @Override
        public void begin() {
            IAllele[] forest = BeeManager.beeRoot.getTemplate("forestry.speciesForest"),
                meadows = BeeManager.beeRoot.getTemplate("forestry.speciesMeadows");
            check(forest != null && meadows != null, "Forest and Meadows bees exist");
            if (forest == null || meadows == null) {
                done();
                return;
            }
            forestry.api.apiculture.IBeeGenome f = BeeManager.beeRoot.templateAsGenome(forest),
                m = BeeManager.beeRoot.templateAsGenome(meadows);
            java.util.List<MirrorBreed.Target> ts = MirrorBreed.targets(f.getPrimary(), m.getPrimary());
            boolean common = false;
            for (MirrorBreed.Target t : ts) common |= t.species.getUID()
                .equals("forestry.speciesCommon");
            check(
                common && ts.get(ts.size() - 1).mutation == null,
                "Forest x Meadows offers Common, and keep last (" + ts.size() + " choices)");
            forestry.api.apiculture.IBeeGenome same = MirrorBreed.young(f, f, null);
            check(same.getPrimary() == f.getPrimary(), "Forest x Forest: Forest young");
            forestry.api.genetics.IChromosomeType speed = forestry.api.apiculture.EnumBeeChromosome.SPEED;
            double before = MirrorBreed.value(f.getActiveAllele(speed)),
                after = MirrorBreed.value(same.getActiveAllele(speed));
            check(after > before, "equal parents: speed one step up (" + before + " -> " + after + ")");
            check(same.getActiveAllele(speed) == same.getInactiveAllele(speed), "both copies alike: nothing hidden");
            MirrorBreed.Target c = null;
            for (MirrorBreed.Target t : ts) if (t.mutation != null) c = t;
            if (c != null) {
                forestry.api.apiculture.IBeeGenome y = MirrorBreed.young(f, m, c.species);
                check(y.getPrimary() == c.species, "a chosen mutation gives its species (" + c.species.getName() + ")");
            }
            done();
        }
    }

    /** The cost of a mirrored work cycle, on 64 working Bowers, and what that is a tick at Forestry's pace. */
    static final class Perf extends Base {

        Perf() {
            super(3);
        }

        @Override
        public void begin() {
            setUp();
            MirrorConfig.lifespan = 1000; // they never die during the timing
            IAlleleBeeSpecies forest = byUid("forestry.speciesForest");
            List<TileFaeBower> bowers = new ArrayList<>();
            for (int i = 0; i < 64; i++) {
                TileFaeBower b = bower(x0 + 2 + (i % 8) * 3, z0 + 2 + (i / 8) * 3);
                if (b == null) continue;
                b.setInventorySlotContents(TileFaeBower.QUEEN, MirrorFairies.pure(forest, MirrorFairies.SOVEREIGN));
                bowers.add(b);
            }
            for (TileFaeBower b : bowers) MirrorLogic.cycle(b); // warm up (flower search)
            for (TileFaeBower b : bowers)
                for (int i = TileFaeBower.OUT; i < TileFaeBower.OUT_END; i++) b.setInventorySlotContents(i, null);
            int rounds = 20;
            long t0 = System.nanoTime();
            for (int r = 0; r < rounds; r++) for (TileFaeBower b : bowers) {
                MirrorLogic.cycle(b);
                for (int i = TileFaeBower.OUT; i < TileFaeBower.OUT_END; i++) b.setInventorySlotContents(i, null);
            }
            double perCycleMs = (System.nanoTime() - t0) / 1e6 / (rounds * Math.max(1, bowers.size()));
            double perTick64 = perCycleMs * bowers.size() / Math.max(1, savedCycle);
            log(
                String.format(
                    "a mirrored cycle costs %.4f ms; 64 Bowers at %d ticks a cycle: %.4f ms a tick",
                    perCycleMs,
                    savedCycle,
                    perTick64));
            check(perCycleMs < 0.25, String.format("a cycle under 0.25 ms: %.4f", perCycleMs));
            check(perTick64 < 0.05, String.format("64 Bowers under 0.05 ms a tick: %.4f", perTick64));
            done();
        }
    }
}
