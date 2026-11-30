package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.gear.ConfluenceGear;
import com.valier.magic.confluence.gear.Invocation;
import com.valier.magic.sorcery.gear.ItemStarVessel;
import com.valier.magic.sorcery.gear.SorceryGear;
import com.valier.magic.sorcery.gear.StarAbilities;

/**
 * {@code sorcery.gear} (1.3): every star aspect has a set and an ability, and Sorcery's twelve Forms are registered;
 * the
 * Star Vessel holds and gives starlight; abilities take their starlight and do nothing without it; a few abilities,
 * sets and Forms do what they say (Cleave, Second Wind, Mark, Armara, Gelu, Aevitas; Bolt, Burst, Chain, Ward, Beam,
 * Wave, through a Force that only counts).
 */
final class GearTest {

    private GearTest() {}

    /** A Force that only records what it reached. */
    static final class Counting implements Invocation.Force {

        final List<Entity> hits = new ArrayList<>();
        int blocks;

        @Override
        public String id() {
            return "sorcery.test_counting";
        }

        @Override
        public void apply(EntityPlayer caster, Entity target, double power) {
            hits.add(target);
        }

        @Override
        public void applyBlock(EntityPlayer caster, World world, int x, int y, int z, double power) {
            blocks++;
        }

        @Override
        public double ember() {
            return 0;
        }
    }

    static void run() {
        int sets = 0, abilities = 0;
        for (Aspect a : Aspect.values()) if (a.art == Aspect.Art.STAR) {
            if (ConfluenceGear.set(a) != null) sets++;
            if (ConfluenceGear.ability(a) != null) abilities++;
        }
        check(
            sets == 16 && abilities == 16,
            "16 armour sets and 16 weapon abilities (" + sets + ", " + abilities + ")");
        String[] forms = { "bolt", "touch", "beam", "ward", "burst", "mark", "wave", "skyfall", "chain", "snare",
            "orbit", "nova" };
        int f = 0;
        for (String s : forms) if (Invocation.form("sorcery." + s) != null) f++;
        check(f == 12, "Sorcery's 12 gauntlet Forms (" + f + ")");

        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 48, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
        int x = (cx << 4) + 8, y = 200, z = (cz << 4) + 8;
        for (int dx = -10; dx <= 10; dx++) for (int dz = -10; dz <= 10; dz++) {
            w.setBlock(x + dx, y - 1, z + dz, Blocks.stone);
            for (int yy = y; yy < y + 4; yy++) w.setBlockToAir(x + dx, yy, z + dz);
        }
        FakePlayer p = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-000000009ea2"), "vsorcery_gear"));
        new net.minecraft.network.NetHandlerPlayServer(
            net.minecraft.server.MinecraftServer.getServer(),
            new net.minecraft.network.NetworkManager(false),
            p);
        p.setPositionAndRotation(x + 0.5, y, z + 0.5, -90F, 0F); // looking east (+x)
        p.rotationYawHead = -90F;
        List<Entity> spawned = new ArrayList<>();
        ItemStack[] inv = p.inventory.mainInventory.clone();
        try {
            for (int i = 0; i < p.inventory.mainInventory.length; i++) p.inventory.mainInventory[i] = null;
            ItemStack sword = new ItemStack(Items.iron_sword);
            // without a vessel an ability does nothing
            ConfluenceGear.Ability cleave = ConfluenceGear.ability(Aspect.DISCIDIA);
            check(!cleave.use(p, sword, 1), "without starlight an ability does nothing");
            ItemStack vessel = new ItemStack(SorceryGear.starVessel);
            ItemStarVessel.set(vessel, 1000);
            p.inventory.mainInventory[1] = vessel;
            check(ItemStarVessel.take(p, 300, true) && !ItemStarVessel.take(p, 5000, true), "the vessel holds 1,000");

            // Cleave: two zombies ahead, one behind
            EntityZombie a = zombie(w, x + 2.5, y, z + 0.5, spawned), b = zombie(w, x + 2.5, y, z + 1.5, spawned),
                behind = zombie(w, x - 2.5, y, z + 0.5, spawned);
            float ha = a.getHealth(), hb = b.getHealth(), hc = behind.getHealth();
            check(cleave.use(p, sword, 1), "Cleave strikes");
            check(
                a.getHealth() < ha && b.getHealth() < hb && behind.getHealth() == hc,
                "Cleave hits the two ahead, not the one behind");
            check(
                Math.abs(ItemStarVessel.get(vessel) - (1000 - StarAbilities.cost(1))) < 1e-6,
                "it took " + StarAbilities.cost(1) + " starlight from the vessel");

            // Mark (Vorux): the marked zombie takes 25% more
            a.setHealth(a.getMaxHealth());
            check(
                ConfluenceGear.ability(Aspect.VORUX)
                    .use(p, sword, 1),
                "Mark lands on the zombie ahead");
            float before = a.getHealth();
            a.hurtResistantTime = 0;
            a.attackEntityFrom(DamageSource.magic, 4F); // past armour, so the count is exact
            check(Math.abs(before - a.getHealth() - 5F) < 0.01, "the marked zombie took 5 from a 4 hit");

            // Second wind (Aevitas)
            p.setHealth(8F);
            ItemStarVessel.set(vessel, 1000);
            check(
                ConfluenceGear.ability(Aspect.AEVITAS)
                    .use(p, sword, 2) && p.getHealth() >= 17.9F,
                "Second Wind heals (" + p.getHealth() + ")");

            // sets: Armara softens, Gelu slows the attacker, Aevitas heals over time
            float soft = ConfluenceGear.set(Aspect.ARMARA)
                .hurt(p, DamageSource.causeMobDamage(a), 10F, 2);
            check(Math.abs(soft - 8.4F) < 0.01, "Armara set II: 16% softer (" + soft + ")");
            ConfluenceGear.set(Aspect.GELU)
                .hurt(p, DamageSource.causeMobDamage(b), 4F, 2);
            check(b.isPotionActive(Potion.moveSlowdown), "Gelu set: the attacker is slowed");
            p.setHealth(10F);
            p.ticksExisted = 0;
            ConfluenceGear.set(Aspect.AEVITAS)
                .tick(p, 4);
            check(p.getHealth() > 10F, "Aevitas set: it heals over time");

            // Forms, through a Force that only counts
            Counting c = new Counting();
            check(
                Invocation.form("sorcery.bolt")
                    .cast(p, c, 1) == 1 && c.hits.contains(a),
                "Bolt reaches the first zombie ahead");
            c = new Counting();
            Invocation.form("sorcery.burst")
                .cast(p, c, 1);
            check(
                c.hits.size() == 3 && c.blocks == 1,
                "Burst reaches all three within 4 blocks and the ground (" + c.hits.size() + ")");
            c = new Counting();
            Invocation.form("sorcery.ward")
                .cast(p, c, 1);
            check(c.hits.size() == 1 && c.hits.get(0) == p, "Ward reaches only the caster");
            c = new Counting();
            Invocation.form("sorcery.wave")
                .cast(p, c, 1);
            check(c.hits.contains(a) && !c.hits.contains(behind), "Wave reaches ahead, not behind");
            c = new Counting();
            Invocation.form("sorcery.chain")
                .cast(p, c, 1);
            check(
                c.hits.size() == 2 && c.hits.contains(a) && c.hits.contains(b),
                "Chain jumps from the first zombie to the next within 5 blocks, not to one further (" + c.hits.size()
                    + ")");
            c = new Counting();
            Invocation.form("sorcery.beam")
                .cast(p, c, 1);
            check(c.hits.contains(a) && !c.hits.contains(behind), "Beam reaches along the line");

            // baubles
            ItemStack cloak = new ItemStack(com.valier.magic.sorcery.gear.StarBaubles.cloak);
            p.motionY = -1;
            p.onGround = false;
            p.fallDistance = 8;
            cloak.getItem()
                .onUpdate(cloak, w, p, 0, false); // the inventory tick (Baubles' worn tick does the same)
            if (!com.valier.magic.bauble.Trinkets.baubles()) check(
                Math.abs(p.motionY + 0.3) < 1e-6 && p.fallDistance == 0,
                "the Confluence Cloak slows a fall and takes away its damage");
            ItemStack circlet = new ItemStack(com.valier.magic.sorcery.gear.StarBaubles.circlet),
                locket = new ItemStack(com.valier.magic.sorcery.gear.StarBaubles.locket);
            check(wear(p, circlet) && wear(p, locket), "the circlet and the locket can be worn");
            w.playerEntities.add(p);
            try {
                check(
                    com.valier.magic.sorcery.gear.StarBaubles.astrolabeNear(w, x + 4, y, z)
                        && !com.valier.magic.sorcery.gear.StarBaubles.astrolabeNear(w, x + 20, y, z),
                    "machines within 8 blocks of the circlet's wearer see it, not further");
            } finally {
                w.playerEntities.remove(p);
            }
            p.setHealth(4F);
            net.minecraftforge.event.entity.living.LivingHurtEvent killing = new net.minecraftforge.event.entity.living.LivingHurtEvent(
                p,
                DamageSource.causeMobDamage(a),
                10F);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(killing);
            check(killing.isCanceled() && p.getHealth() == 6F, "the Eventide Locket turns a killing blow aside");
            net.minecraftforge.event.entity.living.LivingHurtEvent again = new net.minecraftforge.event.entity.living.LivingHurtEvent(
                p,
                DamageSource.causeMobDamage(a),
                10F);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(again);
            check(!again.isCanceled(), "...but only once a day");
            unwear(p);

            // grades: two of a grade make the next (Embers' GradeRecipe), with bigger effects
            net.minecraft.inventory.InventoryCrafting grid = new net.minecraft.inventory.InventoryCrafting(
                new net.minecraft.inventory.Container() {

                    @Override
                    public boolean canInteractWith(EntityPlayer pl) {
                        return true;
                    }
                },
                3,
                3);
            grid.setInventorySlotContents(0, new ItemStack(SorceryGear.starVessel));
            grid.setInventorySlotContents(1, new ItemStack(SorceryGear.starVessel));
            ItemStack graded = new com.valier.magic.confluence.gear.EmberBaubles.GradeRecipe().getCraftingResult(grid);
            check(
                graded != null && com.valier.magic.confluence.gear.EmberBaubles.grade(graded) == 2
                    && ItemStarVessel.capacity(graded) == 2 * ItemStarVessel.CAPACITY,
                "two Star Vessels make a grade II vessel holding twice as much");
            com.valier.magic.confluence.gear.EmberBaubles.setGrade(locket, 3);
            check(
                com.valier.magic.sorcery.gear.StarBaubles.locketRest(locket) == 12000,
                "a grade III locket rests half a day");
        } finally {
            for (Entity e : spawned) e.setDead();
            System.arraycopy(inv, 0, p.inventory.mainInventory, 0, inv.length);
            p.clearActivePotions();
            p.playerNetServerHandler = null;
        }
    }

    /** Puts a bauble where it counts as worn: a free fitting Baubles slot, else the main inventory. */
    static boolean wear(EntityPlayer p, ItemStack s) {
        if (com.valier.magic.bauble.Trinkets.baubles()) {
            net.minecraft.inventory.IInventory inv = baubles.api.BaublesApi.getBaubles(p);
            if (inv == null) return false;
            for (int i = 0; i < inv.getSizeInventory(); i++)
                if (inv.getStackInSlot(i) == null && inv.isItemValidForSlot(i, s)) {
                    inv.setInventorySlotContents(i, s);
                    return com.valier.magic.bauble.Trinkets.worn(p, s.getItem()) != null;
                }
            return false;
        }
        for (int i = 0; i < p.inventory.mainInventory.length; i++) if (p.inventory.mainInventory[i] == null) {
            p.inventory.mainInventory[i] = s;
            return true;
        }
        return false;
    }

    /** Takes every Valier bauble off again. */
    static void unwear(EntityPlayer p) {
        if (!com.valier.magic.bauble.Trinkets.baubles()) return;
        net.minecraft.inventory.IInventory inv = baubles.api.BaublesApi.getBaubles(p);
        if (inv != null) for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack s = inv.getStackInSlot(i);
            if (s != null && s.getItem() instanceof com.valier.magic.sorcery.gear.ItemStarBauble)
                inv.setInventorySlotContents(i, null);
        }
    }

    static EntityZombie zombie(WorldServer w, double x, int y, double z, List<Entity> spawned) {
        EntityZombie e = new EntityZombie(w);
        e.setPosition(x, y, z);
        w.spawnEntityInWorld(e);
        spawned.add(e);
        return e;
    }
}
