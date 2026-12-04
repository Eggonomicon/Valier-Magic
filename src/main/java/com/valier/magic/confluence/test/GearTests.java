package com.valier.magic.confluence.test;

import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.confluence.Teams;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.gear.ConfluenceArmour;
import com.valier.magic.confluence.gear.ConfluenceForces;
import com.valier.magic.confluence.gear.ConfluenceGear;
import com.valier.magic.confluence.gear.ConfluenceWeapons;
import com.valier.magic.confluence.gear.GearContent;
import com.valier.magic.confluence.gear.GearRecipes;
import com.valier.magic.confluence.gear.Homeward;
import com.valier.magic.confluence.gear.Invocation;
import com.valier.magic.confluence.gear.InvocationItems;
import com.valier.magic.confluence.gear.ItemConfluenceGauntlet;
import com.valier.magic.confluence.gear.ItemConfluencePlate;
import com.valier.magic.embers.Content;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;

/**
 * Combined gear's self-test (1.3, Embers' part), {@code confluence.gear}: Plate armour (protection and durability by
 * age, sets and their level), Reinforced and Eternal on a piece, the weapons' damage and the glaive's sweep, the
 * Gauntlet (slots by age, a cast with a test Form, ember from a Mantle Jar, the rest), the Forces' team and PvP rules,
 * Homeward's Waymarks, the 104 gear recipes and the glyph chain.
 */
public final class GearTests {

    private GearTests() {}

    public static void register() {
        SelfTests.register("confluence.gear", Main::new);
    }

    /** A test Form: hits the entity in front of the caster that the test names. */
    static final class TestTouch implements Invocation.Form {

        static Entity target;

        @Override
        public String id() {
            return "confluence.test_touch";
        }

        @Override
        public int cast(EntityPlayer caster, Invocation.Force force, double power) {
            if (target == null) return 0;
            force.apply(caster, target, power);
            return 1;
        }
    }

    static final class Main extends SelfTestStep {

        static final UUID ME = UUID.fromString("00000000-0000-4000-8000-0000000ea301"),
            MATE = UUID.fromString("00000000-0000-4000-8000-0000000ea302");
        WorldServer w;
        int x0, z0, y = 4;

        FakePlayer player(String name, UUID id) {
            FakePlayer p = FakePlayerFactory.get(w, new GameProfile(id, "[" + name + "]"));
            if (p.playerNetServerHandler == null) new net.minecraft.network.NetHandlerPlayServer(
                net.minecraft.server.MinecraftServer.getServer(),
                new net.minecraft.network.NetworkManager(false),
                p);
            p.inventory.clearInventory(null, -1);
            return p;
        }

        static ItemStack piece(net.minecraft.item.Item i, int age, Aspect core, Aspect star) {
            ItemStack s = new ItemStack(i);
            ConfluenceGear.setCore(s, age, core);
            if (star != null) ConfluenceGear.setAttunement(s, star, 1);
            return s;
        }

        @Override
        public void begin() {
            w = TestArea.overworld();
            x0 = (1580 << 4) + 8;
            z0 = (1300 << 4) + 8;
            TestArea.keepLoaded(w, 1579, 1299, 1581, 1301);
            TestArea.clear(w, x0 - 6, y, z0 - 6, x0 + 6, y + 4, z0 + 6);
            TestArea.fill(w, x0 - 6, y - 1, z0 - 6, x0 + 6, y - 1, z0 + 6, Blocks.stone, 0);
            Teams.TEST_TEAMS.put(ME, "test:gear");
            Teams.TEST_TEAMS.put(MATE, "test:gear");
            FakePlayer me = player("Gear", ME), mate = player("GearMate", MATE);
            me.setPosition(x0 + 0.5, y, z0 + 0.5);

            // armour
            check(
                Math.abs(ItemConfluencePlate.setReduction(1) - 0.65) < 1e-9
                    && Math.abs(ItemConfluencePlate.setReduction(7) - 0.95) < 1e-9
                    && Math.abs(ItemConfluencePlate.setReduction(13) - 1.0) < 1e-9,
                "1.7: a braced Plate set takes off 65% at LV, 95% at ZPM, 100% at UXV (forged armour's curve)");
            ItemStack helm = piece(GearContent.helmet, 4, Aspect.IRON, Aspect.ARMARA);
            check(
                helm.getMaxDamage() == ItemConfluencePlate.durability(4) && ConfluenceGear.isGear(helm),
                "a piece's durability is its age's, and it is Confluence gear");
            me.inventory.armorInventory[3] = helm;
            me.inventory.armorInventory[2] = piece(GearContent.chestplate, 4, Aspect.IRON, Aspect.ARMARA);
            me.inventory.armorInventory[1] = piece(GearContent.leggings, 4, Aspect.IRON, Aspect.ARMARA);
            me.inventory.armorInventory[0] = piece(GearContent.boots, 5, Aspect.IRON, Aspect.ARMARA);
            ConfluenceArmour.Worn worn = ConfluenceArmour.worn(me);
            check(
                worn != null && worn.star == Aspect.ARMARA && worn.level == 1 + 4 / 3,
                "four Armara pieces wake the Armara set at level 2 (lowest age 4, cores of two ages)");
            me.inventory.armorInventory[0] = piece(GearContent.boots, 4, Aspect.IRON, Aspect.ARMARA);
            check(ConfluenceArmour.worn(me).level == 3, "cores all of one age add a level");
            me.inventory.armorInventory[0] = piece(GearContent.boots, 4, Aspect.IRON, Aspect.VICIO);
            check(ConfluenceArmour.worn(me) == null, "a piece of another attunement breaks the set");
            for (int i = 0; i < 4; i++) me.inventory.armorInventory[i] = null;

            // Reinforced and Eternal
            ItemStack r = helm.copy();
            for (int l = 1; l <= 3; l++) r = ConfluenceGear.withReinforcement(r, l);
            check(r != null && ConfluenceGear.reinforcement(r) == 3, "a piece takes Reinforced I to III in order");
            check(ConfluenceGear.withReinforcement(helm, 2) == null, "never a level out of order");
            ItemStack eternal = ConfluenceGear.withEternal(r);
            check(
                eternal != null && ConfluenceGear.isEternal(eternal)
                    && ConfluenceGear.wearFactor(eternal) == 0
                    && ConfluenceGear.withEternal(helm) == null,
                "Eternal from Reinforced III only; it never wears");
            int before = eternal.getItemDamage();
            ((ItemConfluencePlate) GearContent.helmet).damageArmor(me, eternal, DamageSource.generic, 50, 3);
            check(eternal.getItemDamage() == before, "an Eternal piece takes no wear");

            // weapons
            ItemStack blade = piece(GearContent.blade, 6, Aspect.LEAD, null);
            check(
                Math.abs(((ConfluenceWeapons.Blade) GearContent.blade).damage(blade) - (5 + 1.25 * 6)) < 1e-9,
                "a LuV blade deals 12.5");
            ItemStack glaive = piece(GearContent.glaive, 6, Aspect.LEAD, null);
            EntityZombie a = zombie(x0 + 2.5, z0 + 0.5), b = zombie(x0 + 3.5, z0 + 0.5);
            mate.setPosition(x0 + 2.5, y, z0 + 1.5); // beside the target too
            float hb = b.getHealth(), hm = mate.getHealth();
            long sw0 = ConfluenceWeapons.sweeps;
            ((ConfluenceWeapons.Blade) GearContent.glaive).hitEntity(glaive, a, me);
            check(ConfluenceWeapons.sweeps > sw0 && b.getHealth() < hb, "the glaive sweeps the foe beside its target");
            check(!ConfluenceForces.mayHarm(me, mate) && mate.getHealth() == hm, "a sweep never touches the team");
            EntityZombie c = zombie(x0 + 2.5, z0 + 2.5);

            // the Gauntlet
            ItemStack g = piece(GearContent.gauntlet, 1, Aspect.DAWNSTONE, null);
            check(
                ItemConfluenceGauntlet.slots(1) == 1 && ItemConfluenceGauntlet.slots(6) == 6,
                "one plate at LV, six from LuV");
            if (Invocation.form("confluence.test_touch") == null) Invocation.registerForm(new TestTouch());
            check(ItemConfluenceGauntlet.insert(g, "confluence.test_touch", "confluence.flame"), "a plate goes in");
            check(
                !ItemConfluenceGauntlet.insert(g, "confluence.test_touch", "confluence.heat"),
                "an LV gauntlet holds one");
            ItemStack jar = new ItemStack(Content.emberJar);
            ((com.valier.magic.energy.ember.IEmberItem) Content.emberJar).addEmber(jar, 10_000, false);
            me.inventory.setInventorySlotContents(5, jar);
            TestTouch.target = c;
            float hc = c.getHealth();
            int hits = ItemConfluenceGauntlet.cast(me, g);
            check(hits == 1 && c.getHealth() < hc && c.isBurning(), "Flame by touch burns a zombie");
            check(ItemConfluenceGauntlet.cast(me, g) == 0, "then it rests a second");
            ItemStack g2 = piece(GearContent.gauntlet, 1, Aspect.DAWNSTONE, null);
            ItemConfluenceGauntlet.insert(g2, "confluence.test_touch", "confluence.flame");
            TestTouch.target = mate;
            int teamHits = ItemConfluenceGauntlet.cast(me, g2);
            check(!mate.isBurning(), "Flame never burns the caster's team (" + teamHits + ")");
            ItemStack g3 = piece(GearContent.gauntlet, 1, Aspect.SILVER, null);
            ItemConfluenceGauntlet.insert(g3, "confluence.test_touch", "confluence.mending");
            mate.setHealth(10);
            ItemConfluenceGauntlet.cast(me, g3);
            check(mate.getHealth() > 10, "Mending heals a teammate");
            TestTouch.target = null;

            // Homeward
            Homeward.bind(me, 0, 10, 64, 20, Homeward.slots(4));
            Homeward.bind(me, 0, 30, 64, 40, Homeward.slots(4));
            check(
                Homeward.of(me)
                    .size() == 1 && Homeward.nearest(me)[1] == 30,
                "an EV Waymark replaces the last");
            Homeward.bind(me, 0, 10, 64, 20, Homeward.slots(8));
            check(
                Homeward.of(me)
                    .size() == 2 && Homeward.nearest(me)[1] == 10,
                "from UV, four, the newest first");

            // recipes and the plate chain
            int core = 0;
            for (Object o : CraftingManager.getInstance()
                .getRecipeList()) if (o instanceof GearRecipes.CoreRecipe) core++;
            check(core == 104, "104 gear recipes (" + core + ")");
            ItemStack st = InvocationItems.stencilOf("sorcery.bolt", "confluence.flame");
            check(
                "sorcery.bolt".equals(
                    st.getTagCompound()
                        .getString(ItemConfluenceGauntlet.FORM))
                    && Invocation.force("confluence.flame") != null,
                "a stencil names its Form and Force; the 14 Forces are registered (" + Invocation.forces()
                    .size() + ")");
            check(
                Invocation.forces()
                    .size() >= 14,
                "14 Forces");
            // ember baubles
            ItemStack vessel = new ItemStack(com.valier.magic.sorcery.gear.SorceryGear.starVessel);
            me.inventory.setInventorySlotContents(6, vessel);
            double sl = com.valier.magic.confluence.gear.EmberBaubles.Signet.balance(me);
            check(
                sl > 0 && com.valier.magic.sorcery.gear.ItemStarVessel.get(me.inventory.getStackInSlot(6)) > 0,
                "the Signet turns Mantle Jar ember into starlight in a low Star Vessel (" + sl + ")");
            ItemStack amp = new ItemStack(com.valier.magic.confluence.alchemy.AlchemyContent.ampoule);
            ((com.valier.magic.confluence.alchemy.ItemAmpoule) com.valier.magic.confluence.alchemy.AlchemyContent.ampoule)
                .fill(
                    amp,
                    new net.minecraftforge.fluids.FluidStack(
                        com.valier.magic.confluence.alchemy.Essences.get(Aspect.AEVITAS, Aspect.IRON),
                        1000),
                    true);
            me.inventory.setInventorySlotContents(7, amp);
            ItemStack belt = new ItemStack(com.valier.magic.confluence.gear.EmberBaubles.orrery);
            me.setHealth(me.getMaxHealth());
            check(
                com.valier.magic.confluence.gear.EmberBaubles.Orrery.atNeed(me, belt) == null,
                "the Orrery Belt drinks nothing while all is well");
            me.setHealth(4);
            check(
                com.valier.magic.confluence.gear.EmberBaubles.Orrery.atNeed(me, belt) == Aspect.AEVITAS
                    && com.valier.magic.confluence.gear.EmberBaubles.Orrery.atNeed(me, belt) == null,
                "below half health it drinks Aevitas once, then rests");
            check(
                Math.abs(com.valier.magic.confluence.gear.EmberBaubles.castCost(me, 100) - 100) < 1e-9,
                "no Kindled Charm worn, no discount");
            ItemStack rc = new ItemStack(com.valier.magic.confluence.gear.EmberBaubles.runeCharm);
            ItemStack rune = new ItemStack(Content.runeWarding);
            check(
                com.valier.magic.confluence.gear.EmberBaubles.RuneCharm.insert(rc, rune)
                    && !com.valier.magic.confluence.gear.EmberBaubles.RuneCharm.insert(rc, rune),
                "a grade-1 Rune Charm holds one rune");
            check(
                !com.valier.magic.confluence.gear.EmberBaubles.RuneCharm.insert(
                    new ItemStack(com.valier.magic.confluence.gear.EmberBaubles.runeCharm),
                    new ItemStack(Content.emberJar)),
                "only runes go in");
            net.minecraft.inventory.InventoryCrafting grid = new net.minecraft.inventory.InventoryCrafting(
                new net.minecraft.inventory.Container() {

                    @Override
                    public boolean canInteractWith(EntityPlayer pl) {
                        return true;
                    }
                },
                3,
                3);
            grid.setInventorySlotContents(0, new ItemStack(com.valier.magic.confluence.gear.EmberBaubles.signet));
            grid.setInventorySlotContents(1, new ItemStack(com.valier.magic.confluence.gear.EmberBaubles.signet));
            ItemStack g2s = new com.valier.magic.confluence.gear.EmberBaubles.GradeRecipe().getCraftingResult(grid);
            check(
                g2s != null && com.valier.magic.confluence.gear.EmberBaubles.grade(g2s) == 2,
                "two Signets make a grade-2 Signet");
            for (Entity e : new Entity[] { a, b, c }) e.setDead();
            Teams.TEST_TEAMS.remove(ME);
            Teams.TEST_TEAMS.remove(MATE);
            done();
        }

        EntityZombie zombie(double x, double z) {
            EntityZombie e = new EntityZombie(w);
            e.setPosition(x, y, z);
            w.spawnEntityInWorld(e);
            return e;
        }

        @Override
        public void cleanup() {
            TestTouch.target = null;
            if (w != null) TestArea.killEntities(w, x0 - 6, y - 1, z0 - 6, x0 + 6, y + 4, z0 + 6);
        }
    }
}
