package com.valier.magic.confluence.test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.mojang.authlib.GameProfile;
import com.valier.magic.confluence.Teams;
import com.valier.magic.confluence.alchemy.AlchemyContent;
import com.valier.magic.confluence.alchemy.AlchemyTiles;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.alchemy.EmberDistillation;
import com.valier.magic.confluence.alchemy.Essences;
import com.valier.magic.confluence.alchemy.IStarEffects;
import com.valier.magic.confluence.alchemy.ItemAmpoule;
import com.valier.magic.confluence.alchemy.Oils;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.athanor.AthanorRecipe;
import com.valier.magic.confluence.athanor.AthanorRecipes;
import com.valier.magic.confluence.athanor.AthanorRecipesEmbers;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;

/**
 * The elixirs' self-test (1.2), {@code confluence.elixirs}, at chunk 1540, 1300: the 80 essences and their modifiers,
 * the Ampoule (fills with essence only, drinks and splashes a dose, team only), the Conjoining Vessel (a brew; a brew
 * whose ember runs out spoils into Muddied Essence), the Vapour Censer (team only, nothing spent with nobody near),
 * weapon oils (64 hits, the on-hit hook) and the essence and oil Conjunction recipes. A recording {@link IStarEffects}
 * stands in for Sorcery's while it runs.
 */
public final class ElixirTests {

    private ElixirTests() {}

    public static void register() {
        SelfTests.register("confluence.elixirs", Main::new);
        SelfTests.register("confluence.distillation", Distil::new);
        SelfTests.register("confluence.crops", Crops::new);
    }

    /** Embers' crops: the blocks and produce always; the CropsNH cards when CropsNH is in the pack. */
    static final class Crops extends SelfTestStep {

        @Override
        public void begin() {
            check(
                OreDictionary.getOres("blockEmberCrystal")
                    .size() > 0
                    && OreDictionary.getOres("blockQuintessence")
                        .size() > 0,
                "the Block of Ember Crystal and the Quintessence Cluster are blockEmberCrystal and blockQuintessence");
            check(
                net.minecraft.item.crafting.FurnaceRecipes.smelting()
                    .getSmeltingResult(new ItemStack(com.valier.magic.confluence.alchemy.EmbersCrops.dawnstoneOreberry))
                    != null,
                "a Dawnstone Oreberry smelts");
            if (!com.valier.magic.confluence.crops.ConfluenceCrops.available()) {
                log("no CropsNH: the crop cards are skipped");
                done();
                return;
            }
            // a lambda: the checks class touches CropsNH, so it loads only here
            Runnable r = () -> com.valier.magic.confluence.alchemy.crops.EmbersCropChecks
                .run((ok, what) -> check(ok, what));
            r.run();
            done();
        }
    }

    /**
     * GT distillation, ember side: the five fluids, the extractor, tower and distillery recipes, the fraction
     * Calcinations, the Elixir and Oil Base Conjunctions, and a Conjoining Vessel brewing 1,000 mB from Elixir Base.
     */
    static final class Distil extends SelfTestStep {

        WorldServer w;
        int x0, z0, y = 4;
        AlchemyTiles.Vessel v;
        Essences.Essence ess;

        @Override
        public void begin() {
            w = TestArea.overworld();
            x0 = (1560 << 4) + 8;
            z0 = (1320 << 4) + 8;
            TestArea.keepLoaded(w, 1559, 1319, 1561, 1321);
            TestArea.clear(w, x0 - 4, y, z0 - 4, x0 + 4, y + 3, z0 + 4);
            String[] ids = { "liquid_ember", "fraction_bright", "fraction_ashen", "elixir_base", "oil_base" };
            int found = 0;
            for (String id : ids) if (FluidRegistry.getFluid(id) != null) found++;
            check(found == 5, "the five ember-side fluids are registered (" + found + ")");
            check(
                has(gregtech.api.recipe.RecipeMaps.distillationTowerRecipes, "liquid_ember")
                    && has(gregtech.api.recipe.RecipeMaps.distilleryRecipes, "liquid_ember"),
                "Liquid Ember distils in the tower and the distillery");
            check(
                AthanorRecipes.get("confluence.calcine.iron.fraction") != null
                    && AthanorRecipes.get("confluence.calcine.iron.fraction").outputs.get(0).stackSize == 4,
                "a dust and 250 mB of Bright Fraction calcine into four iron salts");
            AthanorRecipe base = AthanorRecipes.get("confluence.essence.aevitas.iron.base");
            check(
                base != null && base.fluidOutputs.get(0).amount == 2000,
                "Elixir Base doubles an essence Conjunction");
            AthanorRecipe oil = AthanorRecipes.get("confluence.oil.aevitas.iron.base");
            check(oil != null && oil.outputs.get(0).stackSize == 8, "Oil Base doubles the oils");
            boolean sorcery = FluidRegistry.getFluid("dawnfraction") != null;
            if (sorcery) check(
                has(gregtech.api.recipe.RecipeMaps.multiblockChemicalReactorRecipes, "elixir_base"),
                "the LCR makes Elixir Base from a star fraction and Glycerol");
            else log("no star fractions in this build: the LCR recipes are left out");
            // a Vessel on Elixir Base
            ess = Essences.get(Aspect.AEVITAS, Aspect.IRON);
            w.setBlock(x0, y, z0, AlchemyContent.vessel, 0, 3);
            v = (AlchemyTiles.Vessel) w.getTileEntity(x0, y, z0);
            check(
                v.fill(ForgeDirection.UP, new FluidStack(EmberDistillation.elixirBase, 1000), true) == 1000,
                "the Vessel takes Elixir Base");
            v.setInventorySlotContents(0, AthanorRecipesEmbers.salt(Aspect.AEVITAS, 1));
            v.setInventorySlotContents(1, AthanorRecipesEmbers.salt(Aspect.IRON, 1));
            v.addEmber(4000, false);
            v.wake();
        }

        static boolean has(gregtech.api.recipe.RecipeMap<?> map, String fluidOut) {
            for (gregtech.api.util.GTRecipe r : map.getAllRecipes()) {
                if (r.mFluidOutputs != null) for (FluidStack f : r.mFluidOutputs) if (f != null && f.getFluid() != null
                    && fluidOut.equals(
                        f.getFluid()
                            .getName()))
                    return true;
                if (r.mFluidInputs != null) for (FluidStack f : r.mFluidInputs) if (f != null && f.getFluid() != null
                    && fluidOut.equals(
                        f.getFluid()
                            .getName())
                    && "liquid_ember".equals(fluidOut)) return true;
            }
            return false;
        }

        @Override
        public void tick(int t) {
            TestArea.keepLoaded(w, 1559, 1319, 1561, 1321);
            if (t == 240) {
                check(
                    v.out.getFluidAmount() == 1000 && v.out.getFluid()
                        .getFluid() == ess,
                    "the Vessel brews 1,000 mB from Elixir Base (" + v.out.getFluidAmount() + ")");
                done();
            }
        }

        @Override
        public void cleanup() {
            if (w != null) TestArea.clear(w, x0 - 4, y, z0 - 4, x0 + 4, y + 3, z0 + 4);
        }

        @Override
        public int timeoutTicks() {
            return 400;
        }
    }

    /** Records what the framework asked for. */
    static final class Recorder implements IStarEffects {

        final List<String> calls = new ArrayList<>();

        @Override
        public void apply(EntityPlayer p, Aspect star, int level, int ticks, boolean steady) {
            calls.add(p.getCommandSenderName() + "|" + star.id + "|" + level + "|" + ticks + "|" + steady);
        }

        @Override
        public void onOiledHit(EntityPlayer attacker, EntityLivingBase target, Aspect star, int level) {
            calls.add("hit|" + star.id + "|" + level);
        }

        int count(String prefix) {
            int n = 0;
            for (String c : calls) if (c.startsWith(prefix)) n++;
            return n;
        }
    }

    static final class Main extends SelfTestStep {

        static final UUID OWNER = UUID.fromString("7a1e0000-0000-4000-8000-0000000e1101"),
            MATE = UUID.fromString("7a1e0000-0000-4000-8000-0000000e1102"),
            STRANGER = UUID.fromString("7a1e0000-0000-4000-8000-0000000e1103");
        WorldServer w;
        int x0, z0, y = 4;
        final Recorder rec = new Recorder();
        IStarEffects was;
        AlchemyTiles.Vessel v;
        Essences.Essence aevIron;
        long brews0, mud0;
        FakePlayer owner, mate, stranger;
        AlchemyTiles.Censer timed;
        long pulses0;

        @Override
        public void begin() throws Exception {
            w = TestArea.overworld();
            x0 = (1540 << 4) + 8;
            z0 = (1300 << 4) + 8;
            keep();
            TestArea.clear(w, x0 - 12, y, z0 - 12, x0 + 12, y + 6, z0 + 12);
            TestArea.fill(w, x0 - 12, y - 1, z0 - 12, x0 + 12, y - 1, z0 + 12, Blocks.stone, 0);
            was = Essences.starEffects();
            Essences.setStarEffects(rec);
            Teams.TEST_TEAMS.put(OWNER, "test:elixir");
            Teams.TEST_TEAMS.put(MATE, "test:elixir");
            Teams.TEST_TEAMS.put(STRANGER, "test:other");
            owner = player("Alchemist", OWNER);
            mate = player("Mate", MATE);
            stranger = player("Stranger", STRANGER);

            // the essences
            check(
                Essences.all()
                    .size() == 80,
                "80 essences (" + Essences.all()
                    .size() + ")");
            aevIron = Essences.get(Aspect.AEVITAS, Aspect.IRON);
            check(aevIron != null && "essence_aevitas_iron".equals(aevIron.getName()), "essence_aevitas_iron exists");
            check(
                FluidRegistry.getFluid("essence_vorux_dawnstone") instanceof Essences.Essence,
                "every pair is a registered fluid");
            Essences.Essence silver = Essences.get(Aspect.AEVITAS, Aspect.SILVER),
                dawn = Essences.get(Aspect.AEVITAS, Aspect.DAWNSTONE);
            check(
                Essences.ticks(aevIron, 3600) == 7200 && Essences.level(aevIron) == 1,
                "Iron: twice as long, level 1");
            check(Essences.level(silver) == 2 && Essences.ticks(silver, 3600) == 3600, "Silver: one level stronger");
            check(
                Essences.level(dawn) == 2 && Essences.ticks(dawn, 3600) == 1800,
                "Dawnstone: half as long, one level stronger");

            // the Ampoule
            ItemStack amp = new ItemStack(AlchemyContent.ampoule);
            ItemAmpoule ia = (ItemAmpoule) AlchemyContent.ampoule;
            check(ia.fill(amp, new FluidStack(FluidRegistry.WATER, 1000), true) == 0, "an Ampoule refuses water");
            check(ia.fill(amp, new FluidStack(aevIron, 1000), true) == 1000, "an Ampoule takes 1,000 mB of essence");
            owner.setPosition(x0 + 0.5, y, z0 + 0.5);
            mate.setPosition(x0 + 2.5, y, z0 + 0.5);
            stranger.setPosition(x0 + 0.5, y, z0 + 2.5);
            rec.calls.clear();
            ia.onEaten(amp, w, owner);
            check(
                rec.calls.size() == 1 && rec.calls.get(0)
                    .equals(owner.getCommandSenderName() + "|aevitas|1|7200|false"),
                "drinking gives the drinker one dose (" + rec.calls + ")");
            check(ia.getFluid(amp).amount == 750, "a dose is 250 mB");
            int n = Essences.dose(owner, aevIron, 1800, true, java.util.Arrays.asList(owner, mate, stranger));
            check(
                n == 2 && rec.count(mate.getCommandSenderName()) == 1,
                "a splash reaches the team nearby (" + n + ")");
            check(rec.count(stranger.getCommandSenderName()) == 0, "... never another team");
            Essences.Essence lead = Essences.get(Aspect.AEVITAS, Aspect.LEAD);
            rec.calls.clear();
            Essences.dose(owner, lead, 3600, false, null);
            check(
                rec.calls.get(0)
                    .endsWith("|true"),
                "Lead: steady");

            // the Conjoining Vessel
            w.setBlock(x0 + 4, y, z0, AlchemyContent.vessel, 0, 3);
            v = (AlchemyTiles.Vessel) w.getTileEntity(x0 + 4, y, z0);
            v.owner = OWNER;
            check(v.fill(ForgeDirection.UP, new FluidStack(aevIron, 100), true) == 0, "the Vessel takes only water");
            v.fill(ForgeDirection.UP, new FluidStack(FluidRegistry.WATER, 2000), true);
            check(
                !v.isItemValidForSlot(0, AthanorRecipesEmbers.salt(Aspect.IRON, 1)),
                "the star slot refuses an ember salt");
            v.setInventorySlotContents(0, AthanorRecipesEmbers.salt(Aspect.AEVITAS, 2));
            v.setInventorySlotContents(1, AthanorRecipesEmbers.salt(Aspect.IRON, 2));
            v.addEmber(4000, false);
            brews0 = AlchemyTiles.brews;
            mud0 = AlchemyTiles.spoils;
            v.wake();
        }

        FakePlayer player(String name, UUID id) {
            FakePlayer p = FakePlayerFactory.get(w, new GameProfile(id, "[" + name + "]"));
            if (p.playerNetServerHandler == null) new net.minecraft.network.NetHandlerPlayServer(
                net.minecraft.server.MinecraftServer.getServer(),
                new net.minecraft.network.NetworkManager(false),
                p);
            p.inventory.clearInventory(null, -1);
            return p;
        }

        void keep() {
            TestArea.keepLoaded(w, 1538, 1298, 1542, 1302);
        }

        @Override
        public void tick(int t) throws Exception {
            keep();
            if (t == 240) {
                check(AlchemyTiles.brews == brews0 + 1, "the Vessel brews once in 10 s");
                check(
                    v.out.getFluidAmount() == 500 && v.out.getFluid()
                        .getFluid() == aevIron,
                    "... 500 mB of Aevitas-Iron essence (" + v.out.getFluidAmount() + ")");
                check(v.water.getFluidAmount() <= 1000, "... from 1,000 mB of water");
                // the second brew started; cut its ember
                check(v.brewing == aevIron, "the next brew starts by itself");
                v.removeEmber(v.getEmber(), false);
            }
            if (t == 300) {
                check(AlchemyTiles.spoils == mud0 + 1, "a brew without ember spoils");
                check(
                    v.out.getFluidAmount() == 500 && v.out.getFluid()
                        .getFluid() == aevIron,
                    "... and waits, since the essence is still in the output (" + v.out.getFluidAmount() + ")");
                // empty the output into an Ampoule by hand, then the spoilt batch comes out
                ItemStack amp = new ItemStack(AlchemyContent.ampoule);
                owner.inventory.setInventorySlotContents(0, amp);
                owner.inventory.currentItem = 0;
                AlchemyContent.vessel.onBlockActivated(w, x0 + 4, y, z0, owner, 1, 0.5f, 1f, 0.5f);
                check(
                    ((ItemAmpoule) AlchemyContent.ampoule).getFluid(owner.inventory.getStackInSlot(0)).amount == 500,
                    "right-clicking with an Ampoule fills it from the Vessel");
                v.wake();
            }
            if (timed != null && t > 330 && t <= 330 + 200) {
                timed.fill(ForgeDirection.UP, new FluidStack(aevIron, 5), true); // a pipe topping it up
                timed.addEmber(10, false); // and ember arriving
                if (t == 330 + 200) {
                    long n = timed.made;
                    check(n == 1, "a fed Censer pulses once in 10 s, not every tick (" + n + " pulses)");
                    AlchemyTiles.Censer.testPlayers = null;
                    done();
                }
            }
            if (t == 330) {
                check(
                    v.out.getFluidAmount() == 500 && v.out.getFluid()
                        .getFluid() == AthanorContent.muddied,
                    "... then the spoilt batch is 500 mB of Muddied Essence");
                censerAndOils();
                // a Censer left to its own timing, fed every tick
                w.setBlock(x0 - 8, y, z0, AlchemyContent.censer, 0, 3);
                timed = (AlchemyTiles.Censer) w.getTileEntity(x0 - 8, y, z0);
                timed.owner = OWNER;
                mate.setPosition(x0 - 7.5, y, z0 + 0.5);
                AlchemyTiles.Censer.testPlayers = java.util.Arrays.asList(mate);
                pulses0 = AlchemyTiles.pulses;
                timed.fill(ForgeDirection.UP, new FluidStack(aevIron, 2000), true);
                timed.addEmber(5000, false);
            }
        }

        void censerAndOils() {
            // the Vapour Censer
            w.setBlock(x0 - 4, y, z0, AlchemyContent.censer, 0, 3);
            AlchemyTiles.Censer c = (AlchemyTiles.Censer) w.getTileEntity(x0 - 4, y, z0);
            c.owner = OWNER;
            check(
                c.fill(ForgeDirection.UP, new FluidStack(FluidRegistry.WATER, 100), true) == 0,
                "the Censer refuses water");
            Essences.Essence copper = Essences.get(Aspect.LUCERNA, Aspect.COPPER);
            c.fill(ForgeDirection.UP, new FluidStack(aevIron, 1000), true);
            c.addEmber(1000, false);
            rec.calls.clear();
            owner.setPosition(x0 + 20.5, y, z0 + 0.5); // out of reach
            mate.setPosition(x0 - 2.5, y, z0 + 0.5);
            stranger.setPosition(x0 - 4.5, y, z0 + 1.5);
            boolean p = c.pulse(c.essence(), java.util.Arrays.asList(owner, mate, stranger));
            check(
                p && rec.calls.size() == 1 && rec.count(mate.getCommandSenderName()) == 1,
                "a pulse reaches the team within 8 blocks (" + rec.calls + ")");
            check(
                rec.calls.get(0)
                    .endsWith("|1800|false"),
                "... for 45 s, twice with Iron");
            check(c.tank.getFluidAmount() == 950 && Math.abs(c.getEmber() - 900) < 1e-6, "... for 50 mB and 100 ember");
            mate.setPosition(x0 + 30.5, y, z0);
            rec.calls.clear();
            check(
                !c.pulse(c.essence(), java.util.Arrays.asList(owner, mate, stranger)) && rec.calls.isEmpty()
                    && c.tank.getFluidAmount() == 950,
                "nobody of the team near, nothing spent");
            check(c.fill(ForgeDirection.UP, new FluidStack(copper, 100), true) == 0, "it holds one essence at a time");
            // oils
            ItemStack sword = new ItemStack(Items.iron_sword);
            check(
                Oils.apply(sword, Aspect.LUCERNA, 2) && Oils.hitsLeft(sword) == Oils.HITS,
                "an oil gives a weapon 64 hits");
            check(!Oils.apply(new ItemStack(Items.iron_sword), Aspect.IRON, 1), "only star aspects make oils");
            owner.setPosition(x0 + 0.5, y, z0 + 0.5);
            owner.inventory.setInventorySlotContents(0, sword);
            owner.inventory.currentItem = 0;
            EntityPig z = new EntityPig(w);
            z.setPosition(x0 + 1.5, y, z0 + 0.5);
            w.spawnEntityInWorld(z);
            rec.calls.clear();
            z.attackEntityFrom(DamageSource.causePlayerDamage(owner), 1f);
            check(rec.count("hit|lucerna|2") == 1, "an oiled hit calls the star's on-hit effect");
            check(Oils.hitsLeft(owner.getHeldItem()) == Oils.HITS - 1, "... and uses one hit");
            z.setDead();
            // the recipes
            AthanorRecipe r = AthanorRecipes.get("confluence.essence.vorux.silver"),
                o = AthanorRecipes.get("confluence.oil.aevitas.iron");
            check(
                r != null && r.minCoil == 3 && r.fluidOutputs.get(0).amount == 1000 && r.quintessence == 25,
                "an essence Conjunction: 1,000 mB, coil of the star's age, 25 mB Quintessence");
            check(
                o != null && o.outputs.get(0).stackSize == 4
                    && o.outputs.get(0)
                        .getItem() == AlchemyContent.oil,
                "an oil Conjunction: four oils");
            int es = 0;
            for (AthanorRecipe x : AthanorRecipes.all())
                if (x.id.startsWith("confluence.essence.") && !x.id.endsWith(".base")) es++;
            check(es == 80, "80 essence recipes (" + es + ")");
            if (cpw.mods.fml.common.Loader.isModLoaded("Thaumcraft")) check(
                com.valier.magic.confluence.compat.ThaumcraftAspects
                    .has(com.valier.magic.confluence.ConfluenceContent.aspectSalt, Aspect.VORUX.ordinal())
                    && com.valier.magic.confluence.compat.ThaumcraftAspects.has(AlchemyContent.ampoule, 0)
                    && com.valier.magic.confluence.compat.ThaumcraftAspects.has(AthanorContent.anima, 0),
                "Thaumcraft sees aspects on the salts, the Ampoule and Anima");
        }

        @Override
        public void cleanup() {
            AlchemyTiles.Censer.testPlayers = null;
            Essences.setStarEffects(was);
            Teams.TEST_TEAMS.remove(OWNER);
            Teams.TEST_TEAMS.remove(MATE);
            Teams.TEST_TEAMS.remove(STRANGER);
            if (w != null) TestArea.clear(w, x0 - 12, y, z0 - 12, x0 + 12, y + 6, z0 + 12);
        }

        @Override
        public int timeoutTicks() {
            return 800;
        }
    }
}
