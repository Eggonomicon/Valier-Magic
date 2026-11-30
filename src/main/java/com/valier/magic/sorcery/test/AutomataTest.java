package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.sorcery.automata.AutomatonWork;
import com.valier.magic.sorcery.automata.StarCompanion;
import com.valier.magic.sorcery.automata.StarKinds;

/**
 * {@code sorcery.automata} (1.4): the star-led automaton kinds through a stand-in automaton (an iron golem body that
 * steps straight to where it is sent; Embers' automaton drives the same kinds). The Armara worker fights monsters in
 * its
 * workplace only and never pigs; the guardian draws a monster off its owner; the striker strikes, the archer shoots
 * arrows nobody can pick up; the mender heals; the Aevitas worker plants its Dock's seeds and reaps ripe wheat into the
 * Dock; nothing happens unpaid. And the 16 companion boons.
 */
final class AutomataTest {

    private AutomataTest() {}

    static final class TestAutomaton implements AutomatonWork {

        final EntityCreature body;
        EntityPlayer owner;
        final EntityPlayer actor;
        int[] workplace;
        int age = 4;
        double ember, star;
        IInventory store;
        int moves;

        TestAutomaton(EntityCreature body, EntityPlayer actor) {
            this.body = body;
            this.actor = actor;
        }

        @Override
        public net.minecraft.entity.EntityLiving body() {
            return body;
        }

        @Override
        public EntityPlayer owner() {
            return owner;
        }

        @Override
        public EntityPlayer actor() {
            return actor;
        }

        @Override
        public int[] workplace() {
            return workplace;
        }

        @Override
        public int age() {
            return age;
        }

        @Override
        public boolean take(double e, double s, boolean simulate) {
            if (ember + 1e-9 < e || star + 1e-9 < s) return false;
            if (!simulate) {
                ember -= e;
                star -= s;
            }
            return true;
        }

        @Override
        public IInventory store() {
            return store;
        }

        @Override
        public boolean moveTo(double x, double y, double z) {
            moves++;
            body.setPosition(x, y, z); // the stand-in steps straight there
            return true;
        }

        @Override
        public Object key() {
            return this;
        }
    }

    static EntityZombie zombie(WorldServer w, double x, double y, double z, List<Entity> spawned) {
        EntityZombie e = new EntityZombie(w);
        e.setPosition(x, y, z);
        w.spawnEntityInWorld(e);
        spawned.add(e);
        return e;
    }

    static void run() {
        com.valier.magic.confluence.automata.IAutomatonKind armara = com.valier.magic.confluence.automata.Automata
            .kind(com.valier.magic.confluence.alchemy.Aspect.ARMARA),
            discidia = com.valier.magic.confluence.automata.Automata
                .kind(com.valier.magic.confluence.alchemy.Aspect.DISCIDIA);
        check(
            armara != null && armara.worker()
                && armara.escort()
                && discidia != null
                && discidia.escort()
                && !discidia.worker(),
            "Armara works or escorts; Discidia only escorts");
        check(com.valier.magic.confluence.automata.Companions.boon != null, "the companion's boon hook is Sorcery's");
        check(
            com.valier.magic.confluence.automata.Roster.ownerStarlight != null,
            "escorts draw starlight from their owner's Star Vessels");
        int boons = 0;
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 138, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
        int x = (cx << 4) + 8, y = 200, z = (cz << 4) + 8;
        for (int dx = -14; dx <= 14; dx++) for (int dz = -14; dz <= 14; dz++) {
            w.setBlock(x + dx, y - 1, z + dz, Blocks.stone);
            for (int yy = y; yy < y + 5; yy++) w.setBlockToAir(x + dx, yy, z + dz);
        }
        FakePlayer p = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-000000009ea4"), "vsorcery_automata"));
        new net.minecraft.network.NetHandlerPlayServer(
            net.minecraft.server.MinecraftServer.getServer(),
            new net.minecraft.network.NetworkManager(false),
            p);
        p.setPosition(x + 0.5, y, z + 0.5);
        List<Entity> spawned = new ArrayList<>();
        EntityIronGolem golem = new EntityIronGolem(w);
        golem.setPosition(x + 0.5, y, z + 0.5);
        w.spawnEntityInWorld(golem);
        spawned.add(golem);
        TestAutomaton a = new TestAutomaton(golem, p);
        long now = 1000;
        try {
            // the companion's boons: every star aspect gives one
            for (String s : com.valier.magic.sorcery.alchemy.StarEffects.ASPECTS)
                if (StarCompanion.boon(p, s, 1)) boons++;
            check(boons == 16, "all 16 star aspects give a companion boon (" + boons + ")");
            check(
                StarCompanion.level("armara", 9) == 2 && StarCompanion.level("lucerna", 9) == 3
                    && StarCompanion.level("lucerna", 1) == 1,
                "companion boons grow with the companion; resistance stops at 2");

            // Armara worker: unpaid, nothing; then the zombie in the workplace, never the pig or one outside
            a.workplace = new int[] { x - 4, y - 1, z - 4, x + 4, y + 3, z + 4 };
            EntityZombie in = zombie(w, x + 2.5, y, z + 0.5, spawned), out = zombie(w, x + 9.5, y, z + 0.5, spawned);
            EntityPig pig = new EntityPig(w);
            pig.setPosition(x - 1.5, y, z + 0.5);
            w.spawnEntityInWorld(pig);
            spawned.add(pig);
            float hin = in.getHealth(), hout = out.getHealth(), hpig = pig.getHealth();
            StarKinds.tick("armara", a, now);
            StarKinds.tick("armara", a, now + 1);
            check(in.getHealth() == hin, "an unpaid automaton does nothing");
            a.ember = a.star = 1e6;
            for (int i = 0; i < 4; i++) StarKinds.tick("armara", a, now += 25);
            check(in.getHealth() < hin, "the Armara worker fights the zombie in its workplace");
            check(out.getHealth() == hout && pig.getHealth() == hpig, "...never one outside it, or the pig");

            // escorts: guardian, striker, archer, mender
            in.setDead();
            out.setDead();
            pig.setDead();
            a.workplace = null;
            a.owner = p;
            golem.setPosition(x + 0.5, y, z + 1.5);
            EntityZombie after = zombie(w, x - 2.5, y, z - 2.5, spawned);
            after.setAttackTarget(p);
            StarKinds.tick("armara", a, now += 25);
            check(after.getAttackTarget() == golem, "the guardian turns a zombie off its owner onto itself");
            float ha = after.getHealth();
            for (int i = 0; i < 4; i++) StarKinds.tick("discidia", a, now += 25);
            check(after.getHealth() < ha, "the striker strikes a monster near its owner");
            golem.setPosition(x + 0.5, y, z + 3.5);
            AxisAlignedBB area = AxisAlignedBB.getBoundingBox(x - 14, y - 2, z - 14, x + 14, y + 6, z + 14);
            int before = w.getEntitiesWithinAABB(EntityArrow.class, area)
                .size();
            StarKinds.tick("ulteria", a, now += 40);
            List<?> arrows = w.getEntitiesWithinAABB(EntityArrow.class, area);
            boolean noPickup = true;
            for (Object o : arrows) {
                spawned.add((Entity) o);
                if (((EntityArrow) o).canBePickedUp != 0) noPickup = false;
            }
            check(arrows.size() > before && noPickup, "the archer shoots, and its arrows can't be picked up");
            p.setHealth(10);
            StarKinds.tick("aevitas", a, now += 50);
            check(p.getHealth() > 10, "the mender heals its owner");

            // Aevitas worker: plants the Dock's seeds, reaps ripe wheat into the Dock
            a.owner = null;
            a.workplace = new int[] { x - 4, y - 1, z - 4, x + 4, y + 1, z + 4 };
            for (Entity e : spawned) if (e != golem) e.setDead();
            w.setBlock(x + 6, y, z + 6, Blocks.chest);
            IInventory dock = (IInventory) w.getTileEntity(x + 6, y, z + 6);
            a.store = dock;
            dock.setInventorySlotContents(0, new ItemStack(Items.wheat_seeds, 4));
            w.setBlock(x + 2, y - 1, z + 3, Blocks.farmland, 7, 3);
            w.setBlock(x - 3, y - 1, z - 1, Blocks.farmland, 7, 3);
            w.setBlock(x - 3, y, z - 1, Blocks.wheat, 7, 3);
            for (int i = 0; i < 40
                && (w.getBlock(x + 2, y, z + 3) != Blocks.wheat || w.getBlockMetadata(x - 3, y, z - 1) == 7); i++)
                StarKinds.tick("aevitas", a, now += 10);
            check(w.getBlock(x + 2, y, z + 3) == Blocks.wheat, "the Aevitas worker plants a seed on empty farmland");
            check(
                w.getBlockMetadata(x - 3, y, z - 1) == 0 && SpiritsTest.count(dock, Items.wheat) >= 1,
                "...and reaps ripe wheat into its Dock, replanting it");
            check(a.moves > 0, "it walks to its work");
        } finally {
            for (Entity e : spawned) e.setDead();
            for (int dx = -14; dx <= 14; dx++) for (int dz = -14; dz <= 14; dz++) {
                for (int yy = y - 1; yy < y + 5; yy++) {
                    if (w.getTileEntity(x + dx, yy, z + dz) instanceof IInventory i) SpiritsTest.clear(i);
                    w.setBlockToAir(x + dx, yy, z + dz);
                }
            }
            p.setHealth(p.getMaxHealth());
            p.clearActivePotions();
            p.playerNetServerHandler = null;
        }
    }
}
