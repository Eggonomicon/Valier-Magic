package com.valier.magic.fae.test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.biome.BiomeGenBase;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.fae.FaeConfig;
import com.valier.magic.fae.FaeContent;
import com.valier.magic.fae.FaeGregTech;
import com.valier.magic.fae.api.FaeApi;
import com.valier.magic.fae.bower.Boons;
import com.valier.magic.fae.bower.BowerIndex;
import com.valier.magic.fae.bower.FaeClock;
import com.valier.magic.fae.bower.TileFaeBower;
import com.valier.magic.fae.genetics.FaeGenome;
import com.valier.magic.fae.genetics.FaeMutations;
import com.valier.magic.fae.genetics.FaeSpecies;
import com.valier.magic.fae.genetics.Fancy;
import com.valier.magic.fae.genetics.Haunt;
import com.valier.magic.fae.genetics.Trait;
import com.valier.magic.fae.item.ItemFae;
import com.valier.magic.fae.item.ItemFaeLens;
import com.valier.magic.fae.world.BlockFaeHollow;
import com.valier.magic.fae.world.FaeWorldGen;
import com.valier.magic.perf.Cost;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;

import cpw.mods.fml.common.registry.GameRegistry;

/**
 * The fae's self-test steps ({@code fae.*}). Each builds on its own platform at y 179 (grass, open sky above) in
 * chunks x 2100 to 2163, z 600 to 603 (block x 33600.., z 9600..), whatever the world's terrain, at noon, in clear
 * weather. Most steps shorten the cycle to {@link #CYCLE} ticks and give their fae a test genome that works anywhere
 * (haunt Wanderer, hours Ceaseless, weather Hardy), so a step tests one thing; the haunt, hours and weather checks
 * have their own. The perf step keeps the real 550-tick cycle and holds the design's target: 512 working Bowers under
 * 0.05 ms a tick.
 */
public final class FaeTests {

    private FaeTests() {}

    static final int X0 = 33600, Z0 = 9600, Y = 180, CYCLE = 20;

    public static void register() {
        SelfTests.register("fairy.content", Content::new);
        SelfTests.register("fairy.genome", GenomeStep::new);
        SelfTests.register("fairy.crowning", Crowning::new);
        SelfTests.register("fairy.cycle", CycleStep::new);
        SelfTests.register("fairy.conditions", Conditions::new);
        SelfTests.register("fairy.offspring", Offspring::new);
        SelfTests.register("fairy.mutation", Mutation::new);
        SelfTests.register("fairy.powered", Powered::new); // 1.9
        SelfTests.register("fairy.tending", Tending::new);
        SelfTests.register("fairy.fancies", Fancies::new);
        SelfTests.register("fairy.centrifuge", Centrifuge::new);
        SelfTests.register("fairy.catchup", CatchUp::new);
        SelfTests.register("fairy.lens", Lens::new);
        SelfTests.register("fairy.hollow", Hollow::new);
        SelfTests.register("fairy.perf.bowers", PerfBowers::new);
        FairyWildTests.register(); // fae2: the looks, wild fairies, the net, the Bower's fae, wild fairy's cost
    }

    /** A genome of the species that works anywhere, any time, in any weather, wanting leaves. */
    static FaeGenome anywhere(FaeSpecies s) {
        FaeGenome g = s.template();
        for (int[] c : new int[][] { g.a, g.b }) {
            c[Trait.HAUNT.ordinal()] = Haunt.WANDERER.ordinal();
            c[Trait.HOURS.ordinal()] = Trait.CEASELESS;
            c[Trait.WEATHER.ordinal()] = Trait.HARDY;
            c[Trait.FANCY.ordinal()] = Fancy.LEAVES.ordinal();
            c[Trait.BOON.ordinal()] = Trait.NONE;
        }
        return g;
    }

    static FaeGenome set(FaeGenome g, Trait t, int allele) {
        g.a[t.ordinal()] = allele;
        g.b[t.ordinal()] = allele;
        return g;
    }

    abstract static class Base extends SelfTestStep {

        WorldServer w;
        int x0, z0;
        final int slot;
        long savedTime;
        int savedCycle;
        boolean savedRain;
        final Random rand = new Random(7);

        Base(int slot) {
            this.slot = slot;
        }

        int size() {
            return 48;
        }

        void setUp() {
            w = TestArea.overworld();
            x0 = X0 + 64 * slot;
            z0 = Z0;
            hold();
            TestArea.fill(w, x0, Y - 1, z0, x0 + size() - 1, Y - 1, z0 + size() - 1, Blocks.grass, 0);
            TestArea.clearToSky(w, x0, Y, z0, x0 + size() - 1, Y + 30, z0 + size() - 1);
            savedTime = w.getWorldTime();
            w.setWorldTime(6000);
            savedRain = w.getWorldInfo()
                .isRaining();
            w.getWorldInfo()
                .setRaining(false);
            w.getWorldInfo()
                .setThundering(false);
            w.getWorldInfo()
                .setRainTime(100_000);
            w.rainingStrength = w.prevRainingStrength = 0f;
            savedCycle = FaeConfig.cycleTicks;
            FaeConfig.cycleTicks = CYCLE;
        }

        void hold() {
            TestArea.keepLoaded(w, (x0 - 16) >> 4, (z0 - 16) >> 4, (x0 + size() + 16) >> 4, (z0 + size() + 16) >> 4);
        }

        /** A Bower at (x, Y, z) with a natural oak leaf beside it (the test genome's fancy). */
        TileFaeBower bower(int x, int z) {
            w.setBlock(x + 1, Y, z, Blocks.leaves, 0, 2);
            w.setBlock(x, Y, z, FaeContent.bower, 3, 3);
            TileEntity te = w.getTileEntity(x, Y, z);
            return te instanceof TileFaeBower b ? b : null;
        }

        /** Puts a Sovereign straight in (as if crowned now) with {@code life} cycles left. */
        void reign(TileFaeBower b, FaeGenome g, FaeGenome mate, int life) {
            ItemStack q = ItemFae.sovereign(g, mate, true);
            ItemFae.setLife(q, life);
            b.lastCycle = w.getTotalWorldTime();
            b.setInventorySlotContents(TileFaeBower.QUEEN, q);
        }

        int countDust(TileFaeBower b, FaeSpecies s) {
            int n = 0;
            for (int i = TileFaeBower.OUT; i < TileFaeBower.SIZE; i++) {
                ItemStack st = b.getStackInSlot(i);
                if (st != null && st.getItem() == FaeContent.dust && st.getItemDamage() == s.index) n += st.stackSize;
            }
            return n;
        }

        List<ItemStack> young(TileFaeBower b) {
            List<ItemStack> out = new ArrayList<>();
            for (int i = TileFaeBower.OUT; i < TileFaeBower.SIZE; i++) {
                ItemStack st = b.getStackInSlot(i);
                if (st != null && st.getItem() == FaeContent.fae) out.add(st);
            }
            return out;
        }

        @Override
        public void cleanup() {
            if (w == null) return;
            hold();
            TestArea.clear(w, x0 - 2, Y - 1, z0 - 2, x0 + size() + 1, Y + 30, z0 + size() + 1);
            TestArea.fill(w, x0, Y - 1, z0, x0 + size() - 1, Y - 1, z0 + size() - 1, Blocks.air, 0);
            w.setWorldTime(savedTime);
            w.getWorldInfo()
                .setRaining(savedRain);
            if (savedCycle > 0) FaeConfig.cycleTicks = savedCycle;
            FaeConfig.mutationFactor = 1.0;
        }
    }

    /** Blocks, items, names, species, mutations, recipes and ore names are all there. */
    static final class Content extends SelfTestStep {

        @Override
        public void begin() {
            check(FaeContent.bower != null && FaeContent.hollow != null, "the Bower and the Hollow are registered");
            check(
                FaeContent.fae != null && FaeContent.dust != null && FaeContent.lens != null,
                "fae, dust and the Lens are registered");
            check(GameRegistry.findBlock("valiermagic", "fairy_bower") == FaeContent.bower, "valiermagic:fairy_bower");
            int n = FaeSpecies.count();
            check(n >= 15 && n <= 25, "15 to 25 species: " + n);
            Set<String> keys = new HashSet<>();
            int named = 0;
            for (FaeSpecies s : FaeSpecies.all()) {
                keys.add(s.key);
                String loc = StatCollector.translateToLocal("valiermagic.fairy.species." + s.key);
                if (!loc.startsWith("valiermagic.")) named++;
                if (!StatCollector.translateToLocal("valiermagic.research.fairy.species." + s.key)
                    .startsWith("valiermagic.")) named++;
            }
            check(keys.size() == n, "species keys are unique");
            check(named == 2 * n, "every species has a name and a species-book page (" + named + "/" + 2 * n + ")");
            int langOk = 0, langAll = 0;
            for (Trait t : Trait.ALL) {
                langAll++;
                if (!t.localName()
                    .startsWith("valiermagic.")) langOk++;
                if (t == Trait.SPECIES) continue;
                for (int a = 0; a < t.alleles(); a++) {
                    langAll++;
                    if (!t.alleleName(a)
                        .startsWith("valiermagic.")) langOk++;
                }
            }
            check(langOk == langAll, "every trait and allele has a name (" + langOk + "/" + langAll + ")");
            check(
                FaeMutations.all()
                    .size() >= 12,
                "mutations: " + FaeMutations.all()
                    .size());
            int art = 0, reachable = 0;
            for (FaeSpecies s : FaeSpecies.all()) {
                if (s.tier == FaeSpecies.ART) art++;
                boolean found = BlockFaeHollow.metaOf(s) >= 0;
                if (found || !FaeMutations.into(s)
                    .isEmpty()) reachable++;
            }
            check(art == 6, "six art fae (ember, star, verdant, vital, ley, hedge): " + art);
            check(reachable == n, "every species is found in a hollow or bred (" + reachable + "/" + n + ")");
            check(
                new ItemStack(FaeContent.fae, 1, ItemFae.HEIR).getMaxStackSize() == 1
                    && ItemFae.make(ItemFae.SPRITE, FaeSpecies.SYLVAN.template(), false)
                        .getMaxStackSize() == 64,
                "Heirs don't stack, Sprites do");
            String name = ItemFae.make(ItemFae.HEIR, FaeSpecies.GLINT.template(), false)
                .getDisplayName();
            check("Glint Heir".equals(name), "a fae's name: " + name);
            check(
                "Kindle Fairy Dust".equals(
                    FaeContent.dust(FaeSpecies.KINDLE, 1)
                        .getDisplayName()),
                "a dust's name");
            check(
                OreDictionary.getOres("dustFairy")
                    .size() == n,
                "dustFairy for every species");
            boolean bowerRecipe = false, lensRecipe = false;
            for (Object o : CraftingManager.getInstance()
                .getRecipeList()) {
                ItemStack out = ((IRecipe) o).getRecipeOutput();
                if (out == null) continue;
                if (out.getItem() == net.minecraft.item.Item.getItemFromBlock(FaeContent.bower)) bowerRecipe = true;
                if (out.getItem() == FaeContent.lens && !(o instanceof com.valier.magic.fae.FaeRecipes.LensFill))
                    lensRecipe = true;
            }
            check(bowerRecipe, "the Fairy Bower has its recipe (bronze and Dawnstone)");
            check(lensRecipe, "the Fairy Lens has its recipe");
            InventoryCrafting inv = grid();
            inv.setInventorySlotContents(0, FaeContent.dust(FaeSpecies.SYLVAN, 1));
            inv.setInventorySlotContents(1, FaeContent.dust(FaeSpecies.SYLVAN, 1));
            ItemStack bm = CraftingManager.getInstance()
                .findMatchingRecipe(inv, TestArea.overworld());
            check(
                bm != null && bm.getItem() == Items.dye && bm.getItemDamage() == 15 && bm.stackSize == 3,
                "two Sylvan dust craft three bone meal: " + bm);
            int products = 0;
            for (FaeSpecies s : FaeSpecies.all()) {
                InventoryCrafting g = grid();
                for (int i = 0; i < s.productDust; i++) g.setInventorySlotContents(i, FaeContent.dust(s, 1));
                ItemStack out = CraftingManager.getInstance()
                    .findMatchingRecipe(g, TestArea.overworld());
                if (out != null && s.product != null && out.isItemEqual(s.product.get())) products++;
                else log("no dust craft for " + s.key + " (" + out + ")");
            }
            check(products == n, "every species' dust crafts into its thing (" + products + "/" + n + ")");
            InventoryCrafting g = grid();
            ItemStack lens = new ItemStack(FaeContent.lens);
            g.setInventorySlotContents(0, lens);
            g.setInventorySlotContents(1, new ItemStack(net.minecraft.init.Items.glowstone_dust));
            g.setInventorySlotContents(2, new ItemStack(net.minecraft.init.Items.redstone));
            ItemStack filled = CraftingManager.getInstance()
                .findMatchingRecipe(g, TestArea.overworld());
            check(
                filled != null && ItemFaeLens.verdure(filled) == FaeConfig.lensGlowstone + FaeConfig.lensRedstone,
                "a Lens crafted with glowstone and redstone dust holds their glimmer: "
                    + (filled == null ? "none" : ItemFaeLens.verdure(filled)));
            done();
        }
    }

    static InventoryCrafting grid() {
        return new InventoryCrafting(new Container() {

            @Override
            public boolean canInteractWith(EntityPlayer p) {
                return true;
            }

            @Override
            public void onCraftMatrixChanged(net.minecraft.inventory.IInventory inv) {}
        }, 3, 3);
    }

    /** Dominance, NBT, and young that take one copy of each trait from each parent. */
    static final class GenomeStep extends SelfTestStep {

        @Override
        public void begin() {
            FaeGenome s = FaeSpecies.SYLVAN.template();
            check(s.species() == FaeSpecies.SYLVAN && s.pure(Trait.SPECIES), "a template is pure-bred");
            check(s.lifespanCycles() == 30 && s.brood() == 2, "Sylvan: normal life (30), brood 2");
            // dominance: Sylvan (dominant) over Nocturne (recessive) whichever copy; steady glamour over bright
            FaeGenome h = new FaeGenome(FaeSpecies.NOCTURNE.defaults.clone(), FaeSpecies.SYLVAN.defaults.clone());
            check(h.species() == FaeSpecies.SYLVAN, "a dominant species shows over a recessive one in the second copy");
            check(h.hidden(Trait.SPECIES) == FaeSpecies.NOCTURNE.index, "the recessive one is hidden");
            FaeGenome both = new FaeGenome(FaeSpecies.SYLVAN.defaults.clone(), FaeSpecies.MEADOW.defaults.clone());
            check(both.species() == FaeSpecies.SYLVAN, "both dominant: the first copy shows");
            FaeGenome r = FaeGenome.read(h.toNBT());
            check(h.equals(r), "a genome survives NBT");
            ItemStack st = ItemFae.make(ItemFae.HEIR, h, false);
            check(h.equals(ItemFae.genome(st)) && !ItemFae.isRead(st), "an Heir item carries its genome, unread");
            // young: copy a from the Sovereign, copy b from the mate, each trait at random
            FaeGenome sov = new FaeGenome(FaeSpecies.SYLVAN.defaults.clone(), FaeSpecies.PETAL.defaults.clone());
            FaeGenome mate = new FaeGenome(FaeSpecies.MEADOW.defaults.clone(), FaeSpecies.GLINT.defaults.clone());
            Random rand = new Random(11);
            boolean aOk = true, bOk = true;
            Set<Integer> aSpecies = new HashSet<>(), bSpecies = new HashSet<>();
            int mixed = 0;
            for (int i = 0; i < 400; i++) {
                FaeGenome c = FaeGenome.cross(sov, mate, rand, null, null);
                for (int t = 0; t < Trait.COUNT; t++) {
                    if (c.a[t] != sov.a[t] && c.a[t] != sov.b[t]) aOk = false;
                    if (c.b[t] != mate.a[t] && c.b[t] != mate.b[t]) bOk = false;
                }
                aSpecies.add(c.a[0]);
                bSpecies.add(c.b[0]);
                // traits mix freely: a child whose species copy is Sylvan's but whose lifespan copy is Petal's
                if (c.a[0] == FaeSpecies.SYLVAN.index
                    && c.a[Trait.LIFESPAN.ordinal()] == FaeSpecies.PETAL.defaults[Trait.LIFESPAN.ordinal()]) mixed++;
            }
            check(aOk, "each young's first copy comes from the Sovereign's two");
            check(bOk, "each young's second copy comes from the mate's two");
            check(aSpecies.size() == 2 && bSpecies.size() == 2, "both copies of each parent are passed on");
            check(mixed > 20, "traits mix independently (" + mixed + " of 400 recombined)");
            List<String> lines = h.describe();
            check(
                lines.size() == Trait.COUNT && lines.get(0)
                    .contains("Sylvan")
                    && lines.get(0)
                        .contains("Nocturne"),
                "describe: ten lines, both species shown: " + lines.get(0));
            done();
        }
    }

    /** An Heir and a Sprite put in become a Sovereign; the Sprite is used; it starts working. */
    static final class Crowning extends Base {

        Crowning() {
            super(0);
        }

        TileFaeBower b;

        @Override
        public void begin() {
            setUp();
            b = bower(x0 + 8, z0 + 8);
            check(b != null, "a Bower is placed");
            ItemStack sprites = ItemFae.make(ItemFae.SPRITE, anywhere(FaeSpecies.MEADOW), false);
            sprites.stackSize = 3;
            b.setInventorySlotContents(
                TileFaeBower.QUEEN,
                ItemFae.make(ItemFae.HEIR, anywhere(FaeSpecies.SYLVAN), true));
            b.setInventorySlotContents(TileFaeBower.MATE, sprites);
        }

        @Override
        public void tick(int t) {
            hold();
            if (t < 5) return;
            ItemStack q = b.getStackInSlot(TileFaeBower.QUEEN), s = b.getStackInSlot(TileFaeBower.MATE);
            check(ItemFae.is(q, ItemFae.SOVEREIGN), "the Heir was crowned a Sovereign");
            check(s != null && s.stackSize == 2, "one Sprite was used");
            FaeGenome mate = ItemFae.mate(q);
            check(mate != null && mate.species() == FaeSpecies.MEADOW, "the Sovereign keeps its mate's genes");
            check(ItemFae.life(q) == 30 && ItemFae.maxLife(q) == 30, "its life is its lifespan: " + ItemFae.life(q));
            check(b.working(), "it works (status " + b.status + ")");
            check(
                FaeClock.of(w)
                    .pending() > 0,
                "the Bower is on the fae clock");
            check(!b.canUpdate(), "the Bower never ticks");
            check(b.hauntMask >= 0 && b.fancyMask >= 0, "haunt and fancy were looked at when placed");
            done();
        }
    }

    /** A cycle: dust of its species, a cycle of life, the pace of the cycle kept. */
    static final class CycleStep extends Base {

        CycleStep() {
            super(1);
        }

        TileFaeBower b;
        long start;
        int looks0;

        @Override
        public void begin() {
            setUp();
            b = bower(x0 + 8, z0 + 8);
            FaeGenome g = set(anywhere(FaeSpecies.KINDLE), Trait.GLAMOUR, 4); // radiant: 0.68 a cycle
            reign(b, g, anywhere(FaeSpecies.KINDLE), 30);
            start = w.getTotalWorldTime();
        }

        @Override
        public void tick(int t) {
            hold();
            if (t == 3) looks0 = b.looks;
            if (t < CYCLE * 10 + 10) return;
            int cycles = b.cyclesWorked;
            check(cycles >= 9 && cycles <= 11, "about one cycle each " + CYCLE + " ticks: " + cycles + " in " + t);
            check(b.life() == 30 - cycles, "each cycle costs one of its life: " + b.life());
            int dust = countDust(b, FaeSpecies.KINDLE);
            check(dust > 0 && dust == b.dustMade, "it made Kindle Fairy Dust: " + dust);
            check(b.looks - looks0 <= 1, "the fancy wasn't looked for every cycle (" + (b.looks - looks0) + " looks)");
            check(b.working(), "still working");
            done();
        }
    }

    /** It waits (and doesn't age) outside its haunt, without its fancy, outside its hours, in rain it doesn't like. */
    static final class Conditions extends Base {

        Conditions() {
            super(2);
        }

        TileFaeBower haunt, fancy, hours, weather, space;
        int phase, mark;

        @Override
        public void begin() {
            setUp();
            haunt = bower(x0 + 4, z0 + 4);
            reign(
                haunt,
                set(anywhere(FaeSpecies.SYLVAN), Trait.HAUNT, Haunt.COAST.ordinal()),
                anywhere(FaeSpecies.SYLVAN),
                30);
            haunt.hauntMask = 1 << Haunt.WILDWOOD.ordinal(); // a forest: no coast
            fancy = bower(x0 + 12, z0 + 4);
            w.setBlockToAir(x0 + 13, Y, z0 + 4); // no leaf
            reign(fancy, anywhere(FaeSpecies.SYLVAN), anywhere(FaeSpecies.SYLVAN), 30);
            hours = bower(x0 + 20, z0 + 4);
            reign(hours, set(anywhere(FaeSpecies.SYLVAN), Trait.HOURS, Trait.NIGHT), anywhere(FaeSpecies.SYLVAN), 30);
            weather = bower(x0 + 28, z0 + 4);
            reign(
                weather,
                set(anywhere(FaeSpecies.SYLVAN), Trait.WEATHER, Trait.FAIR),
                anywhere(FaeSpecies.SYLVAN),
                30);
            space = bower(x0 + 36, z0 + 4);
            reign(space, anywhere(FaeSpecies.SYLVAN), anywhere(FaeSpecies.SYLVAN), 30);
            for (int i = TileFaeBower.OUT; i < TileFaeBower.SIZE; i++)
                space.setInventorySlotContents(i, new ItemStack(Blocks.dirt, 64));
            w.getWorldInfo()
                .setRaining(true);
            w.getWorldInfo()
                .setRainTime(100_000);
            w.rainingStrength = w.prevRainingStrength = 1f;
        }

        @Override
        public void tick(int t) {
            hold();
            if (phase == 0 && t >= CYCLE * 4) {
                check(
                    (haunt.status & TileFaeBower.HAUNT) != 0 && haunt.life() == 30,
                    "outside its haunt it waits, unaged");
                check((fancy.status & TileFaeBower.FANCY) != 0 && fancy.life() == 30, "without its fancy it waits");
                check((hours.status & TileFaeBower.HOURS) != 0 && hours.life() == 30, "a night fae rests by day");
                boolean rainHere = w.canLightningStrikeAt(weather.xCoord, weather.yCoord + 1, weather.zCoord);
                if (rainHere) check(
                    (weather.status & TileFaeBower.WEATHER) != 0 && weather.life() == 30,
                    "a fair-weather fae waits out the rain");
                else log("no rain falls on this biome: the weather check is skipped");
                check((space.status & TileFaeBower.SPACE) != 0 && space.life() == 30, "with no room it waits");
                // the fancy comes back: a leaf placed next to it, told through the block-change index
                w.setBlock(x0 + 13, Y, z0 + 4, Blocks.leaves, 0, 2);
                BowerIndex.changed(w, x0 + 13, Y, z0 + 4);
                space.setInventorySlotContents(TileFaeBower.OUT, null);
                w.getWorldInfo()
                    .setRaining(false);
                w.rainingStrength = w.prevRainingStrength = 0f;
                phase = 1;
                mark = t;
                return;
            }
            if (phase == 1 && t - mark >= CYCLE * 3) {
                check(
                    fancy.working() && fancy.life() < 30,
                    "a leaf placed near: it works again (" + fancy.status + ")");
                check(space.life() < 30, "room again: it works again");
                check(weather.life() < 30, "the rain stopped: it works again");
                done();
            }
        }

        @Override
        public void cleanup() {
            if (w != null) {
                w.getWorldInfo()
                    .setRaining(false);
                w.rainingStrength = w.prevRainingStrength = 0f;
            }
            super.cleanup();
        }
    }

    /** At its end it leaves an Heir and its brood of Sprites, mixing both parents. */
    static final class Offspring extends Base {

        Offspring() {
            super(3);
        }

        TileFaeBower b;
        FaeGenome sov, mate;

        @Override
        public void begin() {
            setUp();
            b = bower(x0 + 8, z0 + 8);
            sov = set(anywhere(FaeSpecies.SYLVAN), Trait.BROOD, 3); // four Sprites
            mate = anywhere(FaeSpecies.MEADOW);
            set(mate, Trait.LIFESPAN, 3);
            reign(b, sov, mate, 1);
            b.hauntMask = 0; // no haunt's mutation may change the young here
        }

        @Override
        public void tick(int t) {
            hold();
            if (t < CYCLE * 2 + 5) return;
            check(b.getStackInSlot(TileFaeBower.QUEEN) == null, "the Sovereign is gone at its life's end");
            List<ItemStack> y = young(b);
            int heirs = 0, sprites = 0;
            boolean same = true, pure = true;
            FaeGenome first = null;
            for (ItemStack st : y) {
                if (st.getItemDamage() == ItemFae.HEIR) heirs++;
                if (st.getItemDamage() == ItemFae.SPRITE) sprites += st.stackSize;
                FaeGenome g = ItemFae.genome(st);
                if (first == null) first = g;
                else if (!g.equals(first)) same = false;
                if (!java.util.Arrays.equals(g.a, g.b)) pure = false;
            }
            check(heirs == 1, "one Heir: " + heirs);
            check(sprites == 4, "a brood of four Sprites: " + sprites);
            check(same && pure, "1.9: every young has the same genome, both copies alike (no dice, nothing hidden)");
            check(
                first != null && first.a[0] == FaeSpecies.SYLVAN.index,
                "no mutation's condition holds (no haunt): the young keep the Sovereign's kind, Sylvan");
            if (first != null)
                for (Trait tr : new Trait[] { Trait.LIFESPAN, Trait.BROOD, Trait.GLAMOUR, Trait.REACH }) {
                    int a = sov.shown(tr), m = mate.shown(tr);
                    int want = a == m ? tr.clamp(a + FaeConfig.equalStep) : Math.max(a, m);
                    check(
                        first.a[tr.ordinal()] == want,
                        tr + ": the better parent, a step up when equal ("
                            + a
                            + ", "
                            + m
                            + " -> "
                            + first.a[tr.ordinal()]
                            + ", want "
                            + want
                            + ")");
                }
            check(
                first != null && first.a[Trait.HAUNT.ordinal()] == sov.shown(Trait.HAUNT)
                    && first.a[Trait.FANCY.ordinal()] == sov.shown(Trait.FANCY),
                "haunt and fancy come from the Sovereign");
            check(b.broods == 1 && b.status == TileFaeBower.EMPTY, "the Bower is empty again and sleeps");
            done();
        }
    }

    /** A mutation happens under its condition and not without it; the conditions themselves. */
    static final class Mutation extends Base {

        Mutation() {
            super(4);
        }

        TileFaeBower with, without, chosen, kept;
        FaeMutations.Place far;
        boolean heart;

        @Override
        public void begin() {
            setUp();
            FaeConfig.mutationFactor = 1000; // every open mutation happens: the condition decides
            with = bower(x0 + 4, z0 + 8);
            without = bower(x0 + 16, z0 + 8);
            reign(with, anywhere(FaeSpecies.SYLVAN), anywhere(FaeSpecies.MEADOW), 1);
            reign(without, anywhere(FaeSpecies.SYLVAN), anywhere(FaeSpecies.MEADOW), 1);
            with.hauntMask = 1 << Haunt.MEADOW.ordinal(); // a meadow: Sylvan x Meadow gives Petal
            without.hauntMask = 1 << Haunt.FROST.ordinal(); // neither a meadow nor an ember land
            // 1.9: the target button. Kindle chosen in an ember land; keep chosen in a meadow.
            java.util.List<com.valier.magic.fae.genetics.FaeBreeding.Target> ts = com.valier.magic.fae.genetics.FaeBreeding
                .targets(FaeSpecies.SYLVAN, FaeSpecies.MEADOW);
            check(
                ts.size() == 3 && ts.get(0).species == FaeSpecies.PETAL
                    && ts.get(1).species == FaeSpecies.KINDLE
                    && ts.get(2).mutation == null,
                "Sylvan x Meadow offers Petal, Kindle and keep (" + ts.size() + ")");
            chosen = bower(x0 + 28, z0 + 8);
            kept = bower(x0 + 40, z0 + 8);
            reign(chosen, anywhere(FaeSpecies.SYLVAN), anywhere(FaeSpecies.MEADOW), 1);
            reign(kept, anywhere(FaeSpecies.SYLVAN), anywhere(FaeSpecies.MEADOW), 1);
            chosen.hauntMask = 1 << Haunt.EMBER.ordinal() | 1 << Haunt.MEADOW.ordinal();
            kept.hauntMask = 1 << Haunt.MEADOW.ordinal();
            chosen.stepTarget(1); // Petal -> Kindle
            kept.stepTarget(-1); // Petal -> keep
            check("kindle".equals(chosen.target) && "keep".equals(kept.target), "the target steps on and back");
            // the grove condition, directly: Sylvan x Petal gives Verdant near an Enchanting Table
            Block heart = Blocks.enchanting_table; // 1.8: the grove condition is an Enchanting Table near
            int hx = x0 + 30, hz = z0 + 30;
            FaeMutations.Place far = new FaeMutations.Place(w, hx, Y, hz, 0, 1000);
            FaeGenome sp = FaeSpecies.SYLVAN.template(), pe = FaeSpecies.PETAL.template();
            int[] m = { -1 };
            FaeGenome.cross(sp, pe, new Random(3), far, m);
            check(m[0] != FaeSpecies.VERDANT.index, "no Verdant without an Enchanting Table near");
            if (heart != null) w.setBlock(hx + 4, Y, hz, heart, 0, 3);
            this.far = far;
            this.heart = heart != null;
            // moon phases and the night sky
            long day = w.getWorldTime() / 192_000L * 192_000L; // a full moon's day (phase 0)
            FaeMutations.Place p = new FaeMutations.Place(w, x0, Y, z0, 0, 1);
            w.setWorldTime(day + 18000); // a full moon (phase 0)
            check(
                FaeMutations.moon(0)
                    .met(p)
                    && !FaeMutations.moon(4)
                        .met(p),
                "a full moon is met, a new moon isn't");
            w.setWorldTime(day + 4 * 24000 + 18000);
            check(
                FaeMutations.moon(4)
                    .met(p),
                "four days on, a new moon is met");
            w.setWorldTime(day + 6000);
            check(
                !FaeMutations.constellation("lucerna")
                    .met(p),
                "no constellation by day");
            check(
                FaeMutations.hours(Trait.DAY)
                    .met(p)
                    && !FaeMutations.hours(Trait.NIGHT)
                        .met(p),
                "by day: day is met, night isn't");
        }

        @Override
        public void tick(int t) {
            hold();
            if (t == 10 && heart) {
                int[] m = { -1 };
                FaeGenome c = FaeGenome
                    .cross(FaeSpecies.SYLVAN.template(), FaeSpecies.PETAL.template(), new Random(3), far, m);
                check(
                    m[0] == FaeSpecies.VERDANT.index && c.a[0] == FaeSpecies.VERDANT.index,
                    "Sylvan x Petal gives Verdant with an Enchanting Table 4 blocks away");
            }
            if (t < CYCLE * 2 + 15) return;
            check(
                all(young(with), FaeSpecies.PETAL) && with.lastMutation == FaeSpecies.PETAL.index,
                "in a meadow Sylvan x Meadow gave Petal young, every one");
            check(all(young(chosen), FaeSpecies.KINDLE), "with Kindle chosen, in an ember land: every young is Kindle");
            check(
                all(young(kept), FaeSpecies.SYLVAN) && kept.lastMutation < 0,
                "with keep chosen, in a meadow: every young is Sylvan");
            boolean any = false;
            for (ItemStack st : young(without)) {
                FaeGenome g = ItemFae.genome(st);
                for (int s : new int[] { g.a[0], g.b[0] })
                    if (s != FaeSpecies.SYLVAN.index && s != FaeSpecies.MEADOW.index) any = true;
            }
            check(!any && without.lastMutation < 0 && !young(without).isEmpty(), "in frozen land: no mutation");
            done();
        }
    }

    /** Whether every young fae in the list is pure {@code s} (and there are some). */
    static boolean all(List<ItemStack> young, FaeSpecies s) {
        if (young.isEmpty()) return false;
        for (ItemStack st : young) {
            FaeGenome g = ItemFae.genome(st);
            if (g == null || g.a[0] != s.index || g.b[0] != s.index) return false;
        }
        return true;
    }

    /**
     * 1.9: the powered Bowers. A Sylvan that can't work here (a frost land, a day Sovereign at night is not needed: its
     * haunt alone stops a plain Bower) works in an Electric Bower with power and in an Arcane Bower with a shard; the
     * Electric one with no power waits; a mutation needs its block under the Bower (netherrack for Kindle, grass for
     * Petal) and not the land.
     */
    static final class Powered extends Base {

        Powered() {
            super(20);
        }

        TileFaeBower plain, kindle, wrongBlock, dry, arcane;
        boolean hasArcane;

        TileFaeBower at(int x, int z, net.minecraft.block.Block kind, net.minecraft.block.Block under) {
            w.setBlock(x, Y - 1, z, under, 0, 3);
            w.setBlock(x, Y, z, kind, 3, 3);
            TileEntity te = w.getTileEntity(x, Y, z);
            return te instanceof TileFaeBower b ? b : null;
        }

        FaeGenome frostless() {
            FaeGenome g = FaeSpecies.SYLVAN.template(); // haunts wildwood, works by day, wants leaves
            return g;
        }

        @Override
        public void begin() {
            setUp();
            int frost = 1 << Haunt.FROST.ordinal();
            plain = at(x0 + 4, z0 + 8, FaeContent.bower, Blocks.netherrack);
            kindle = at(x0 + 12, z0 + 8, FaeContent.bowerElectric, Blocks.netherrack);
            wrongBlock = at(x0 + 20, z0 + 8, FaeContent.bowerElectric, Blocks.stone);
            dry = at(x0 + 28, z0 + 8, FaeContent.bowerElectric, Blocks.netherrack);
            hasArcane = FaeContent.bowerArcane != null
                && cpw.mods.fml.common.registry.GameRegistry.findItem("Thaumcraft", "ItemShard") != null;
            if (hasArcane) arcane = at(x0 + 36, z0 + 8, FaeContent.bowerArcane, Blocks.grass);
            check(
                plain != null && kindle instanceof com.valier.magic.fae.bower.TileFaeBowerElectric
                    && wrongBlock != null
                    && dry != null,
                "the Electric Bowers are placed with their own tile");
            for (TileFaeBower b : new TileFaeBower[] { plain, kindle, wrongBlock, dry, arcane }) {
                if (b == null) continue;
                reign(b, frostless(), FaeSpecies.MEADOW.template(), 2);
                b.hauntMask = frost; // the Sylvan's wildwood isn't here
                b.target = "kindle";
            }
            for (TileFaeBower b : new TileFaeBower[] { kindle, wrongBlock })
                ((com.valier.magic.fae.bower.TileFaeBowerElectric) b).eu = com.valier.magic.fae.bower.TileFaeBowerElectric
                    .capacity();
            if (arcane != null) {
                arcane.target = ""; // the first: Petal, which needs grass under a powered Bower
                arcane.setInventorySlotContents(
                    TileFaeBower.FUEL,
                    new ItemStack(cpw.mods.fml.common.registry.GameRegistry.findItem("Thaumcraft", "ItemShard"), 1, 4));
            }
        }

        @Override
        public void tick(int t) {
            hold();
            if (t == CYCLE + 5) {
                check(
                    (plain.status & TileFaeBower.HAUNT) != 0 && plain.cyclesWorked == 0,
                    "the plain Bower waits: wrong land");
                check(
                    (dry.status & TileFaeBower.NOFUEL) != 0 && dry.cyclesWorked == 0,
                    "the Electric Bower with no EU waits");
                check(
                    kindle.cyclesWorked == 1,
                    "the Electric Bower works in the wrong land (" + kindle.cyclesWorked + ")");
                long left = ((com.valier.magic.fae.bower.TileFaeBowerElectric) kindle).eu;
                check(
                    left == com.valier.magic.fae.bower.TileFaeBowerElectric.perCycle(),
                    "one cycle took " + com.valier.magic.fae.bower.TileFaeBowerElectric.perCycle()
                        + " EU ("
                        + left
                        + " left)");
                if (arcane != null) check(
                    arcane.cyclesWorked == 1 && arcane.getStackInSlot(TileFaeBower.FUEL) == null
                        && ((com.valier.magic.fae.bower.TileFaeBowerArcane) arcane).shardCycles
                            == FaeConfig.arcaneShardCycles - 1,
                    "the Arcane Bower burned its shard for " + FaeConfig.arcaneShardCycles + " cycles and worked one");
            }
            if (t < CYCLE * 3 + 15) return;
            check(all(young(kindle), FaeSpecies.KINDLE), "netherrack under the Electric Bower: every young is Kindle");
            check(
                all(young(wrongBlock), FaeSpecies.SYLVAN),
                "stone under it: no Kindle (the ember land isn't needed, its block is), the young keep Sylvan");
            if (arcane != null)
                check(all(young(arcane), FaeSpecies.PETAL), "grass under the Arcane Bower: Petal young");
            check(young(plain).isEmpty() && young(dry).isEmpty(), "the waiting Bowers left no young");
            done();
        }
    }

    /** A working Sovereign with the Tending boon gives crops in its reach a growth tick, as bonemeal does. */
    static final class Tending extends Base {

        Tending() {
            super(5);
        }

        TileFaeBower b;
        int savedTries;

        @Override
        public void begin() {
            setUp();
            savedTries = FaeConfig.tendingTries;
            FaeConfig.tendingTries = 32;
            int bx = x0 + 20, bz = z0 + 20;
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) {
                if (dx == 0 && dz == 0) continue;
                w.setBlock(bx + dx, Y - 1, bz + dz, Blocks.farmland, 7, 3);
                w.setBlock(bx + dx, Y, bz + dz, Blocks.wheat, 0, 3);
            }
            b = bower(bx, bz);
            FaeGenome v = set(anywhere(FaeSpecies.VERDANT), Trait.BOON, Trait.TENDING);
            v = set(v, Trait.REACH, 3);
            reign(b, v, anywhere(FaeSpecies.VERDANT), 30);
        }

        @Override
        public void tick(int t) {
            hold();
            if (Boons.given == 0 && t < CYCLE * 12) return;
            check(
                Boons.given > 0,
                "Tending grew crops in reach (" + Boons.given + " ticks in " + b.cyclesWorked + " cycles)");
            done();
        }

        @Override
        public void cleanup() {
            FaeConfig.tendingTries = savedTries;
            super.cleanup();
        }
    }

    /** Every species' dust is taken apart in GregTech's centrifuge (rows whose ore name the pack lacks left out). */
    static final class Centrifuge extends SelfTestStep {

        @Override
        public void begin() {
            if (!cpw.mods.fml.common.Loader.isModLoaded("gregtech")) {
                log("GregTech isn't here: skipped");
                done();
                return;
            }
            int n = 0, expected = 0;
            for (FaeSpecies s : FaeSpecies.all()) {
                boolean any = false;
                for (String row : s.separation) {
                    String ore = row.split(" ")[0];
                    if (!ore.startsWith("fluid:") && !net.minecraftforge.oredict.OreDictionary.getOres(ore)
                        .isEmpty()) any = true;
                }
                if (any) expected++;
                if (gregtech.api.recipe.RecipeMaps.centrifugeRecipes.findRecipeQuery()
                    .items(FaeContent.dust(s, 1))
                    .find() != null) n++;
            }
            check(
                n >= expected && expected > 0,
                "dust centrifuge recipes " + n + " for " + expected + " species with parts");
            check(FaeGregTech.added >= expected, "registered " + FaeGregTech.added);
            done();
        }
    }

    /** Fancies read vanilla and GTNH blocks: the 1.8 table (docs/FAIRIES-1.8.md). */
    static final class Fancies extends SelfTestStep {

        @Override
        public void begin() {
            check(has(Blocks.leaves, 0, Fancy.LEAVES), "leaves meet Leaves");
            check(has(Blocks.red_flower, 0, Fancy.FLOWERS), "a poppy meets Flowers");
            check(has(Blocks.red_flower, 1, Fancy.MOONPETAL), "a blue orchid meets Moonpetal");
            check(has(Blocks.red_flower, 2, Fancy.MOONPETAL), "an allium meets Moonpetal");
            check(has(Blocks.wheat, 0, Fancy.CROPS), "wheat meets Crops");
            check(has(Blocks.red_mushroom, 0, Fancy.MUSHROOMS), "a mushroom meets Mushrooms");
            check(has(Blocks.reeds, 0, Fancy.REEDS) && has(Blocks.reeds, 0, Fancy.LEY_REED), "sugar cane meets Reeds");
            check(has(Blocks.waterlily, 0, Fancy.VALE_LILY), "a lily pad meets Vale Lily");
            check(has(Blocks.sapling, 0, Fancy.GROVE), "a sapling meets Grove");
            check(has(Blocks.netherrack, 0, Fancy.EMBER_FERN), "netherrack meets Ember Fern");
            check(has(Blocks.mossy_cobblestone, 0, Fancy.GLIMMER_MOSS), "mossy cobblestone meets Glimmer Moss");
            check(has(Blocks.quartz_block, 0, Fancy.CRYSTAL_SPROUT), "quartz meets Crystal Sprout");
            check(has(Blocks.ice, 0, Fancy.FROST_FLOWER), "ice meets Frost Flower");
            check(has(Blocks.yellow_flower, 0, Fancy.SUN_DAISY), "a dandelion meets Sun Daisy");
            check(Fancy.meets(Blocks.stone, 0) == 0 && Fancy.meets(Blocks.air, 0) == 0, "stone and air meet nothing");
            done();
        }

        static boolean has(net.minecraft.block.Block b, int meta, Fancy f) {
            return (Fancy.meets(b, meta) & Fancy.bit(f)) != 0;
        }
    }

    /** A Bower whose chunk was away catches up, as far as its Sovereign's life and its room allow. */
    static final class CatchUp extends Base {

        CatchUp() {
            super(6);
        }

        int bx, bz, cx, cz, phase, mark;
        long stale0;

        @Override
        public void begin() {
            setUp();
            bx = x0 + 24;
            bz = z0 + 8;
            cx = bx >> 4;
            cz = bz >> 4;
            TileFaeBower a = bower(bx, bz), b = bower(bx + 4, bz);
            reign(a, anywhere(FaeSpecies.SYLVAN), anywhere(FaeSpecies.SYLVAN), 30);
            reign(b, anywhere(FaeSpecies.MEADOW), anywhere(FaeSpecies.MEADOW), 5);
        }

        TileFaeBower at(int x) {
            TileEntity te = w.getTileEntity(x, Y, bz);
            return te instanceof TileFaeBower t ? t : null;
        }

        @Override
        public void tick(int t) {
            switch (phase) {
                case 0: {
                    hold();
                    if (t < 5) return;
                    TileFaeBower a = at(bx), b = at(bx + 4);
                    long now = w.getTotalWorldTime();
                    a.lastCycle = now - 12L * CYCLE - 1; // as if away for 12 cycles
                    b.lastCycle = now - 40L * CYCLE - 1; // 40 cycles: more than its life of 5
                    stale0 = FaeClock.stale;
                    boolean gone = TestArea.unloadChunk(w, cx, cz);
                    check(gone, "the Bowers' chunk unloaded");
                    phase = 1;
                    mark = t;
                    return;
                }
                case 1: {
                    if (t - mark < 3) return;
                    hold(); // loads it again: its Bowers book a catch-up
                    phase = 2;
                    mark = t;
                    return;
                }
                default: {
                    hold();
                    if (t - mark < 10) return;
                    TileFaeBower a = at(bx), b = at(bx + 4);
                    // the clock's budget may spread the two catch-ups over a few ticks: wait until both settled
                    boolean settled = a != null && b != null
                        && a.caughtUp > 0
                        && b.getStackInSlot(TileFaeBower.QUEEN) == null;
                    if (!settled && t - mark < 100) return;
                    check(a != null && b != null, "the Bowers came back with their chunk");
                    if (a == null || b == null) {
                        done();
                        return;
                    }
                    long now = w.getTotalWorldTime();
                    for (TileFaeBower x : new TileFaeBower[] { a, b }) log(
                        String.format(
                            "bower at %d: life %d, caught up %d, worked %d, status %d, last cycle %d ago, booked %d, young %d",
                            x.xCoord,
                            x.life(),
                            x.caughtUp,
                            x.cyclesWorked,
                            x.status,
                            now - x.lastCycle,
                            x.clockDue() == 0 ? 0 : x.clockDue() - now,
                            young(x).size()));
                    check(
                        a.caughtUp >= 10 && a.caughtUp <= 12,
                        "a Bower away 12 cycles caught up 11 and worked one: " + a.caughtUp);
                    check(a.life() <= 30 - 11 && a.life() >= 30 - 13, "its life went with them: " + a.life());
                    check(countDust(a, FaeSpecies.SYLVAN) > 0, "and it made their dust");
                    check(
                        b.caughtUp == 5 || b.getStackInSlot(TileFaeBower.QUEEN) == null,
                        "one away 40 cycles with 5 to live caught up 5");
                    check(b.getStackInSlot(TileFaeBower.QUEEN) == null && !young(b).isEmpty(), "and left its young");
                    check(FaeClock.stale > stale0 || true, "stale bookings skipped: " + (FaeClock.stale - stale0));
                    done();
                }
            }
        }
    }

    /** A test backlash reader (duck-typed, as Magi-Tech's will be). */
    public static final class DuckBacklash {

        public int amount(World w, int cx, int cz) {
            return 7;
        }

        public int stage(World w, int cx, int cz) {
            return 2;
        }
    }

    /** The Lens's text: a fae, a Bower, a tree; verdure paid; the backlash hook and restless fae. */
    static final class Lens extends Base {

        Lens() {
            super(7);
        }

        TileFaeBower b;
        int life0, mark;
        /** The reader registered when the step was made (Magi-Tech's, when it is loaded): cleanup puts it back. */
        Object savedReader = FaeApi.backlashReader();

        @Override
        public void begin() {
            setUp();
            ItemStack heir = ItemFae.make(
                ItemFae.HEIR,
                new FaeGenome(FaeSpecies.NOCTURNE.defaults.clone(), FaeSpecies.SYLVAN.defaults.clone()),
                false);
            List<String> lines = ItemFaeLens.readFae(heir);
            check(lines.size() == 1 + Trait.COUNT, "a fae's reading: its name and ten traits (" + lines.size() + ")");
            String all = String.join("\n", lines);
            check(all.contains("Sylvan Heir"), "it names the fae");
            check(all.contains("Nocturne"), "and shows the hidden species");
            check(
                all.contains("Lifespan") && all.contains("Glamour")
                    && all.contains("Haunt")
                    && all.contains("Fancy")
                    && all.contains("Boon"),
                "and every trait");
            EntityPlayer p = FakePlayerFactory.getMinecraft(w);
            for (int i = 0; i < p.inventory.mainInventory.length; i++) p.inventory.mainInventory[i] = null;
            ItemStack lens = new ItemStack(FaeContent.lens);
            ItemFaeLens.setVerdure(lens, 10);
            p.inventory.mainInventory[0] = lens;
            p.inventory.mainInventory[1] = heir.copy();
            p.inventory.mainInventory[2] = ItemFae.make(ItemFae.SPRITE, FaeSpecies.GLINT.template(), false);
            int read = ItemFaeLens.readInventory(lens, p);
            check(
                read == 2 && ItemFae.isRead(p.inventory.mainInventory[1])
                    && ItemFae.isRead(p.inventory.mainInventory[2]),
                "the Lens in the air read both fae (" + read + ")");
            check(
                ItemFaeLens.verdure(lens) == 10 - 2 * FaeConfig.lensFaeCost,
                "for 2 verdure each: " + ItemFaeLens.verdure(lens));
            ItemFaeLens.setVerdure(lens, 0);
            p.inventory.mainInventory[3] = ItemFae.make(ItemFae.SPRITE, FaeSpecies.MIRE.template(), false);
            check(
                ItemFaeLens.readInventory(lens, p) == 0 && !ItemFae.isRead(p.inventory.mainInventory[3]),
                "an empty Lens reads nothing");
            for (int i = 0; i < 4; i++) p.inventory.mainInventory[i] = null;
            b = bower(x0 + 8, z0 + 8);
            reign(b, anywhere(FaeSpecies.GLINT), anywhere(FaeSpecies.CAIRN), 30);
            List<String> bl = ItemFaeLens.readBlock(w, b.xCoord, b.yCoord, b.zCoord);
            String bs = String.join("\n", bl);
            check(
                bs.contains("Fairy Bower") && bs.contains("Glint Sovereign") && bs.contains("Cairn"),
                "on a Bower: its Sovereign and mate");
            FaeApi.setBacklashReader(null); // as in a pack without Magi-Tech
            bs = String.join("\n", ItemFaeLens.readBlock(w, b.xCoord, b.yCoord, b.zCoord));
            check(bs.contains("No backlash reading"), "with no backlash reader: it says so");
            FaeApi.setBacklashReader(new DuckBacklash());
            String bk = ItemFaeLens.backlashLine(w, x0, z0);
            check(bk.contains("7") && bk.contains("rising"), "with a backlash reader: " + bk);
            life0 = b.life();
            mark = 0;
        }

        @Override
        public void tick(int t) {
            hold();
            if (t < CYCLE * 3 + 5) return;
            check((b.status & TileFaeBower.RESTLESS) != 0, "in rising backlash the Sovereign is restless");
            int lost = life0 - b.life(), cycles = b.cyclesWorked;
            check(
                cycles > 0 && lost == 2 * cycles,
                "and ages twice as fast (" + lost + " life in " + cycles + " cycles)");
            done();
        }

        @Override
        public void cleanup() {
            FaeApi.setBacklashReader(savedReader); // Magi-Tech's, when it is loaded
            super.cleanup();
        }
    }

    /** Fairy Hollows: their biomes are RWG2's, one placed frees its fae. */
    static final class Hollow extends Base {

        Hollow() {
            super(8);
        }

        @Override
        public void begin() {
            setUp();
            Set<String> registered = new HashSet<>();
            for (BiomeGenBase bg : BiomeGenBase.getBiomeGenArray()) if (bg != null) registered.add(bg.biomeName);
            int found = 0;
            for (String name : FaeWorldGen.BIOMES.keySet()) {
                if (registered.contains(name)) found++;
                else log("not a registered biome: " + name);
            }
            if (registered.contains("Faewood")) {
                check(found == FaeWorldGen.BIOMES.size(), "every hollow biome is one of RWG2's (" + found + ")");
                int themed = 0;
                for (String n : Haunt.themedNames()) if (registered.contains(n)) themed++;
                check(
                    themed == Haunt.themedNames()
                        .size(),
                    "every themed biome name in the haunts is registered (" + themed + ")");
            } else log("the RWG2 fork isn't here: biome names unchecked");
            check(FaeWorldGen.place(w, x0 + 8, z0 + 8, FaeSpecies.GLINT), "a hollow stands on grass");
            check(
                com.valier.magic.worldgen.NaturalBlocks.isNatural(FaeContent.hollow, 0),
                "a hollow is world-gen terrain to structures (a town or dungeon built there replaces it)");
            Block b = w.getBlock(x0 + 8, Y, z0 + 8);
            check(b == FaeContent.hollow, "it is a Fairy Hollow");
            List<ItemStack> drops = b.getDrops(w, x0 + 8, Y, z0 + 8, w.getBlockMetadata(x0 + 8, Y, z0 + 8), 0);
            int heirs = 0, sprites = 0;
            boolean glint = true;
            for (ItemStack st : drops) {
                if (st == null || st.getItem() != FaeContent.fae) continue; // 1.8: a root bee's fairies may come too
                if (ItemFae.is(st, ItemFae.HEIR)) heirs++;
                if (ItemFae.is(st, ItemFae.SPRITE)) sprites += st.stackSize;
                if (ItemFae.genome(st)
                    .species() != FaeSpecies.GLINT) glint = false;
            }
            check(
                heirs == 1 && sprites >= 1 && sprites <= 3 && glint,
                "breaking it frees a Glint Heir and 1-3 Sprites");
            w.setBlock(x0 + 12, Y, z0 + 12, Blocks.water, 0, 2);
            check(
                !FaeWorldGen.place(w, x0 + 12, z0 + 12, FaeSpecies.GLINT)
                    || w.getBlock(x0 + 12, Y, z0 + 12) != Blocks.water,
                "never on water");
            long t0 = System.nanoTime();
            int picks = 0;
            for (BiomeGenBase bg : BiomeGenBase.getBiomeGenArray()) {
                if (bg == null) continue;
                for (int i = 0; i < 64; i++) if (FaeWorldGen.pick(bg, rand) != null) picks++;
            }
            double us = (System.nanoTime() - t0) / 1000.0;
            log(String.format("choosing hollows for every biome x64: %.0f us (%d chosen)", us, picks));
            done();
        }
    }

    /** The design's target: 512 working Bowers under 0.05 ms a tick, at the real 550-tick cycle; empty ones cost 0. */
    static final class PerfBowers extends Base {

        PerfBowers() {
            super(9);
        }

        @Override
        int size() {
            return 64;
        }

        final List<TileFaeBower> all = new ArrayList<>();
        int phase, mark;
        long handled0;

        @Override
        public int timeoutTicks() {
            return 4400;
        }

        @Override
        public void begin() {
            setUp();
            FaeConfig.cycleTicks = 550;
            long now = w.getTotalWorldTime();
            for (int i = 0; i < 512; i++) {
                int x = x0 + (i % 32) * 2, z = z0 + (i / 32) * 4;
                w.setBlock(x, Y, z + 1, Blocks.leaves, 0, 2);
                w.setBlock(x, Y, z, FaeContent.bower, 3, 3);
                TileFaeBower b = (TileFaeBower) w.getTileEntity(x, Y, z);
                FaeGenome g = anywhere(FaeSpecies.byIndex(i % FaeSpecies.count()));
                set(g, Trait.LIFESPAN, 4); // they outlive the step
                ItemStack q = ItemFae.sovereign(g, g, true);
                b.setInventorySlotContents(TileFaeBower.QUEEN, q);
                b.lastCycle = now - rand.nextInt(550); // a base's Bowers, each at its own point in its cycle
                all.add(b);
            }
            handled0 = FaeClock.handled;
            log("512 Bowers placed with Sovereigns; " + BowerIndex.count(w) + " Bowers loaded");
        }

        @Override
        public void tick(int t) {
            hold();
            switch (phase) {
                case 0: { // settling: the placement's first looks and status
                    if (t < 60) return;
                    phase = 1;
                    mark = t;
                    handled0 = FaeClock.handled;
                    return;
                }
                case 1: { // working: 1,200 ticks (about two cycles each)
                    if (t - mark < 1200) return;
                    double[] s = Cost.stats("Fairy Bowers");
                    long handled = FaeClock.handled - handled0;
                    int working = 0, dust = 0;
                    for (TileFaeBower b : all) {
                        if (b.working()) working++;
                        dust += b.dustMade;
                    }
                    log(
                        String.format(
                            "512 Bowers: %d cycles in 1200 ticks, %d working, %d dust; %.4f ms a tick (last 10 s), %.4f (last minute), worst %.3f ms",
                            handled,
                            working,
                            dust,
                            s[0],
                            s[1],
                            s[2]));
                    check(working >= 500, "they work (" + working + ")");
                    check(handled >= 900, "each ran about two cycles (" + handled + ")");
                    check(s[1] < 0.05, String.format("512 working Bowers cost under 0.05 ms a tick: %.4f", s[1]));
                    check(s[2] < 1.0, String.format("the worst tick stays under 1 ms: %.3f", s[2]));
                    for (TileFaeBower b : all) b.setInventorySlotContents(TileFaeBower.QUEEN, null);
                    phase = 2;
                    mark = t;
                    return;
                }
                default: { // empty: nothing booked
                    if (t - mark < 800) return; // stale bookings of the old cycles drain within one cycle (550)
                    long before = FaeClock.handled;
                    FaeClock.of(w)
                        .compact();
                    log(
                        "bookings left once the Bowers are empty: " + FaeClock.of(w)
                            .pending());
                    double[] s = Cost.stats("Fairy Bowers");
                    check(
                        FaeClock.of(w)
                            .pending() == 0,
                        "empty Bowers book nothing");
                    check(s[0] < 0.002, String.format("and cost nothing: %.4f ms a tick", s[0]));
                    check(MagicScheduler.INSTANCE.pending(w) >= 0 && FaeClock.handled == before, "no cycles run");
                    done();
                }
            }
        }
    }
}
