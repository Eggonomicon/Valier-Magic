package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.sorcery.automata.LanternWork;
import com.valier.magic.sorcery.automata.SorceryAutomata;
import com.valier.magic.sorcery.automata.StarJobs;

/**
 * {@code sorcery.spirits} (1.4): the star-led spirits' jobs through a stand-in lantern (a buffer and a box; Embers'
 * Spirit Lantern drives the same jobs). Harvester reaps and replants and does nothing unpaid; Grower grows; Gatherer
 * picks up items and gathers experience into one orb; Sorter sorts by what a chest holds; Herder shears and breeds;
 * Lamplighter lights dark floors, spaced; Warden strikes monsters, never pigs or tame wolves. Then what idle lanterns
 * cost.
 */
final class SpiritsTest {

    private SpiritsTest() {}

    /** A stand-in Spirit Lantern: a position, an age and a buffer. */
    static final class TestLantern implements LanternWork {

        final World w;
        final int x, y, z;
        int age = 3, radius = 5;
        double ember, star;
        int quint;
        final net.minecraft.nbt.NBTTagCompound data = new net.minecraft.nbt.NBTTagCompound();
        final EntityPlayer actor;

        TestLantern(World w, int x, int y, int z, EntityPlayer actor) {
            this.w = w;
            this.x = x;
            this.y = y;
            this.z = z;
            this.actor = actor;
        }

        void fill() {
            ember = star = 1e6;
            quint = 1_000_000;
        }

        @Override
        public World world() {
            return w;
        }

        @Override
        public int x() {
            return x;
        }

        @Override
        public int y() {
            return y;
        }

        @Override
        public int z() {
            return z;
        }

        @Override
        public int radius() {
            return radius;
        }

        @Override
        public int age() {
            return age;
        }

        @Override
        public EntityPlayer actor() {
            return actor;
        }

        @Override
        public boolean take(double e, double s, int q, boolean simulate) {
            if (ember + 1e-9 < e || star + 1e-9 < s || quint < q) return false;
            if (!simulate) {
                ember -= e;
                star -= s;
                quint -= q;
            }
            return true;
        }

        @Override
        public Object key() {
            return this;
        }

        @Override
        public net.minecraft.nbt.NBTTagCompound data() {
            return data;
        }

        @Override
        public List<net.minecraft.tileentity.TileEntity> nextTiles() {
            // the stand-in sees all of its box at once
            List<net.minecraft.tileentity.TileEntity> out = new ArrayList<>();
            for (Object o : w.loadedTileEntityList) {
                net.minecraft.tileentity.TileEntity t = (net.minecraft.tileentity.TileEntity) o;
                if (Math.abs(t.xCoord - x) <= radius && Math.abs(t.zCoord - z) <= radius
                    && Math.abs(t.yCoord - y) <= radius) out.add(t);
            }
            return out;
        }
    }

    static int count(IInventory i, Item item) {
        int n = 0;
        for (int k = 0; k < i.getSizeInventory(); k++) {
            ItemStack s = i.getStackInSlot(k);
            if (s != null && s.getItem() == item) n += s.stackSize;
        }
        return n;
    }

    static void clear(IInventory i) {
        for (int k = 0; k < i.getSizeInventory(); k++) i.setInventorySlotContents(k, null);
    }

    static void run() {
        check(StarJobs.ALL.size() == 7, "seven star-led spirit jobs (" + StarJobs.ALL.size() + ")");
        // the automaton anima: blank, attuned to a kind, then kindled
        ItemStack blank = new ItemStack(SorceryAutomata.automatonAnima);
        ItemStack armara = com.valier.magic.sorcery.automata.ItemAutomatonAnima.withKind(blank, "armara");
        check(
            com.valier.magic.sorcery.machine.TileAttunementAltar.attunable(blank)
                && !com.valier.magic.sorcery.machine.TileAttunementAltar.attunable(armara),
            "the altar takes a blank automaton anima, not an attuned one");
        com.valier.magic.sorcery.automata.ItemAutomatonAnima.setKindled(armara);
        check(
            "armara".equals(com.valier.magic.sorcery.automata.ItemAutomatonAnima.kind(armara))
                && com.valier.magic.sorcery.automata.ItemAutomatonAnima.isKindled(armara)
                && !com.valier.magic.sorcery.automata.ItemAutomatonAnima.isKindled(blank),
            "an attuned anima keeps its kind and takes the kindling");
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 134, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
        int x = (cx << 4) + 8, y = 200, z = (cz << 4) + 8;
        for (int dx = -12; dx <= 12; dx++) for (int dz = -12; dz <= 12; dz++) {
            w.setBlock(x + dx, y - 1, z + dz, Blocks.stone);
            for (int yy = y; yy < y + 8; yy++) w.setBlockToAir(x + dx, yy, z + dz);
        }
        FakePlayer p = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-000000009ea3"), "vsorcery_spirits"));
        TestLantern l = new TestLantern(w, x, y, z, p);
        // the source under the lantern, an output beside it
        w.setBlock(x, y - 1, z, Blocks.chest);
        w.setBlock(x + 1, y, z, Blocks.chest);
        IInventory src = (IInventory) w.getTileEntity(x, y - 1, z), out = (IInventory) w.getTileEntity(x + 1, y, z);
        List<Entity> spawned = new ArrayList<>();
        try {
            // Harvester: ripe wheat; nothing unpaid, then reaped and replanted
            w.setBlock(x + 3, y - 1, z + 2, Blocks.farmland, 7, 3);
            w.setBlock(x + 3, y, z + 2, Blocks.wheat, 7, 3);
            for (int i = 0; i < 8; i++) StarJobs.HARVESTER.work(l, i);
            check(w.getBlockMetadata(x + 3, y, z + 2) == 7, "an unpaid Harvester leaves the wheat (no buffer)");
            l.fill();
            for (int i = 0; i < 8 && w.getBlockMetadata(x + 3, y, z + 2) == 7; i++) StarJobs.HARVESTER.work(l, i);
            check(
                w.getBlock(x + 3, y, z + 2) == Blocks.wheat && w.getBlockMetadata(x + 3, y, z + 2) == 0,
                "the Harvester reaps the ripe wheat and replants it");
            check(count(out, Items.wheat) >= 1 && count(src, Items.wheat) == 0, "the wheat goes beside the lantern");
            check(l.star < 1e6 && l.quint == 1_000_000, "the harvest took starlight (no Quintessence below EV)");

            // Grower: young wheat under a light grows
            w.setBlock(x - 3, y - 1, z - 2, Blocks.farmland, 7, 3);
            w.setBlock(x - 3, y, z - 2, Blocks.wheat, 0, 3);
            w.setBlock(x - 3, y + 2, z - 2, Blocks.glowstone);
            for (int i = 0; i < 400 && w.getBlockMetadata(x - 3, y, z - 2) == 0; i++) StarJobs.GROWER.work(l, i);
            check(w.getBlockMetadata(x - 3, y, z - 2) > 0, "the Grower makes young wheat grow");

            // Gatherer: an item into the chest, two orbs into one
            clear(out);
            EntityItem item = new EntityItem(w, x + 2.5, y + 0.2, z + 1.5, new ItemStack(Blocks.cobblestone, 5));
            item.delayBeforeCanPickup = 0;
            w.spawnEntityInWorld(item);
            spawned.add(item);
            EntityXPOrb o1 = new EntityXPOrb(w, x - 2.5, y + 0.2, z + 1.5, 3),
                o2 = new EntityXPOrb(w, x - 1.5, y + 0.2, z - 2.5, 4);
            w.spawnEntityInWorld(o1);
            w.spawnEntityInWorld(o2);
            spawned.add(o1);
            spawned.add(o2);
            StarJobs.GATHERER.work(l, 0);
            check(
                item.isDead && count(out, Item.getItemFromBlock(Blocks.cobblestone)) == 5,
                "the Gatherer picks up items");
            EntityXPOrb kept = o1.isDead ? o2 : o1;
            check(
                o1.isDead != o2.isDead && kept.xpValue == 7 && kept.getDistanceSq(x + 0.5, y + 1.2, z + 0.5) < 1,
                "the Gatherer gathers experience into one orb on the lantern");

            // Sorter: dirt to the chest that holds dirt; cobblestone stays
            clear(out);
            clear(src);
            w.setBlock(x + 4, y, z - 4, Blocks.chest);
            w.setBlock(x - 4, y, z + 4, Blocks.chest);
            IInventory dirtChest = (IInventory) w.getTileEntity(x + 4, y, z - 4),
                empty = (IInventory) w.getTileEntity(x - 4, y, z + 4);
            dirtChest.setInventorySlotContents(0, new ItemStack(Blocks.dirt, 1));
            src.setInventorySlotContents(0, new ItemStack(Blocks.dirt, 10));
            src.setInventorySlotContents(1, new ItemStack(Blocks.cobblestone, 5));
            for (int i = 0; i < 12 && count(src, Item.getItemFromBlock(Blocks.dirt)) > 0; i++)
                StarJobs.SORTER.work(l, i);
            check(
                count(dirtChest, Item.getItemFromBlock(Blocks.dirt)) == 11
                    && count(src, Item.getItemFromBlock(Blocks.cobblestone)) == 5
                    && count(empty, Item.getItemFromBlock(Blocks.cobblestone)) == 0,
                "the Sorter puts dirt in the chest that holds dirt, and nothing where nothing is marked");

            // Herder: a sheep shorn, two cows bred on wheat from the source
            clear(src);
            clear(out);
            src.setInventorySlotContents(0, new ItemStack(Items.wheat, 4));
            EntityCow c1 = new EntityCow(w), c2 = new EntityCow(w);
            c1.setPosition(x + 2.5, y, z - 2.5);
            c2.setPosition(x + 3.5, y, z - 2.5);
            EntitySheep sheep = new EntitySheep(w);
            sheep.setPosition(x - 2.5, y, z + 3.5);
            for (Entity e : new Entity[] { c1, c2, sheep }) {
                w.spawnEntityInWorld(e);
                spawned.add(e);
            }
            StarJobs.HERDER.work(l, 0);
            check(
                sheep.getSheared() && count(out, Item.getItemFromBlock(Blocks.wool)) >= 1,
                "the Herder shears the sheep");
            check(c1.isInLove() && c2.isInLove() && count(src, Items.wheat) == 2, "the Herder feeds two cows to breed");

            // Lamplighter: motes on dark floor, apart, none by the glowstone
            for (int i = 0; i < 20; i++) StarJobs.LAMPLIGHTER.work(l, i);
            List<int[]> motes = new ArrayList<>();
            for (int dx = -5; dx <= 5; dx++) for (int dz = -5; dz <= 5; dz++)
                for (int dy = -5; dy <= 5; dy++) if (w.getBlock(x + dx, y + dy, z + dz) == SorceryAutomata.starlitMote)
                    motes.add(new int[] { x + dx, y + dy, z + dz });
            boolean apart = true;
            for (int[] a : motes) for (int[] b : motes)
                if (a != b && Math.abs(a[0] - b[0]) <= 3 && Math.abs(a[2] - b[2]) <= 3 && Math.abs(a[1] - b[1]) <= 2)
                    apart = false;
            check(
                !motes.isEmpty() && apart,
                "the Lamplighter leaves motes on the dark floor, apart (" + motes.size() + ")");
            check(
                w.getBlock(x - 3, y, z - 2) != SorceryAutomata.starlitMote
                    && w.getBlock(x - 2, y, z - 2) != SorceryAutomata.starlitMote,
                "none where the glowstone already lights the floor");
            check(SorceryAutomata.starlitMote.isReplaceable(w, x, y, z), "a mote is replaceable");

            // Warden: the zombie, not the pig or the tame wolf
            l.age = 5;
            EntityZombie zombie = new EntityZombie(w);
            zombie.setPosition(x + 2.5, y, z + 2.5);
            EntityPig pig = new EntityPig(w);
            pig.setPosition(x + 2.5, y, z - 3.5);
            EntityWolf wolf = new EntityWolf(w);
            wolf.setPosition(x - 2.5, y, z + 2.5);
            wolf.setTamed(true);
            wolf.func_152115_b(
                p.getUniqueID()
                    .toString());
            for (Entity e : new Entity[] { zombie, pig, wolf }) {
                w.spawnEntityInWorld(e);
                spawned.add(e);
            }
            float hz = zombie.getHealth(), hp = pig.getHealth(), hw = wolf.getHealth();
            l.data.setDouble("SorceryQuint", 0.9); // the next action owes a whole mB
            int q = l.quint;
            StarJobs.WARDEN.work(l, 0);
            check(zombie.getHealth() < hz, "the Warden strikes the zombie");
            check(pig.getHealth() == hp && wolf.getHealth() == hw, "...never the pig or the tame wolf");
            check(l.quint < q, "an IV lantern spends a little Quintessence");

            // a real Spirit Lantern (Embers'): Pelotrum and Iron bind the Harvester, which reaps for its ember
            com.valier.magic.confluence.alchemy.Aspect pel = com.valier.magic.confluence.alchemy.Aspect.PELOTRUM,
                iron = com.valier.magic.confluence.alchemy.Aspect.IRON;
            check(
                com.valier.magic.confluence.automata.Automata.job(pel, iron) != null
                    && "sorcery.harvester".equals(
                        com.valier.magic.confluence.automata.Automata.job(pel, iron)
                            .id())
                    && com.valier.magic.confluence.automata.Automata
                        .kind(com.valier.magic.confluence.alchemy.Aspect.ULTERIA) != null,
                "Sorcery's spirits and kinds are on the Automata registries");
            clear(out);
            w.setBlock(x, y, z, Blocks.air);
            w.setBlock(x, y, z, com.valier.magic.confluence.automata.AutomataContent.lantern, 1, 3); // HV
            com.valier.magic.confluence.automata.TileSpiritLantern real = (com.valier.magic.confluence.automata.TileSpiritLantern) w
                .getTileEntity(x, y, z);
            real.owner = p.getUniqueID();
            real.insertSalt(com.valier.magic.confluence.athanor.AthanorRecipesEmbers.salt(pel, 1));
            real.insertSalt(com.valier.magic.confluence.athanor.AthanorRecipesEmbers.salt(iron, 1));
            String why = real.bind();
            check(
                why == null && "sorcery.harvester".equals(
                    real.job()
                        .id()),
                "a real lantern binds the Harvester (" + why + ")");
            real.addEmber(10_000, false);
            real.starlight.addStarlight(10_000, false);
            w.setBlock(x - 2, y - 1, z + 4, Blocks.farmland, 7, 3);
            w.setBlock(x - 2, y, z + 4, Blocks.wheat, 7, 3);
            for (int i = 0; i < 80 && w.getBlockMetadata(x - 2, y, z + 4) == 7; i++) real.job()
                .work(real, i);
            check(
                w.getBlockMetadata(x - 2, y, z + 4) == 0 && count(out, Items.wheat) >= 1 && real.getEmber() < 10_000,
                "...and it reaps and replants, for the lantern's ember");
            w.setBlock(x, y, z, Blocks.air);

            // idle lanterns: what a walk that finds nothing costs
            l.age = 9;
            l.radius = 65;
            for (int dx = -12; dx <= 12; dx++) for (int dz = -12; dz <= 12; dz++)
                for (int yy = y; yy < y + 8; yy++) w.setBlockToAir(x + dx, yy, z + dz);
            for (int i = 0; i < 200; i++) StarJobs.GROWER.work(l, i);
            long t0 = System.nanoTime();
            int n = 2000;
            int interval = 0;
            for (int i = 0; i < n; i++) interval = StarJobs.GROWER.work(l, i);
            double ms = (System.nanoTime() - t0) / 1e6 / n;
            double perTick = 256 * ms / interval;
            SelfTest.log(String.format("idle Grower walk: %.4f ms a call, every %d ticks", ms, interval));
            check(perTick < 0.2, String.format("256 idle UHV lanterns cost %.3f ms a tick (under 0.2)", perTick));
        } finally {
            for (Entity e : spawned) e.setDead();
            for (int dx = -12; dx <= 12; dx++) for (int dz = -12; dz <= 12; dz++) {
                for (int yy = y - 1; yy < y + 8; yy++) {
                    if (w.getTileEntity(x + dx, yy, z + dz) instanceof IInventory i) clear(i);
                    w.setBlockToAir(x + dx, yy, z + dz);
                }
            }
        }
    }
}
