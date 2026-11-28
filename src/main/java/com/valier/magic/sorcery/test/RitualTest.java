package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;
import static com.valier.magic.sorcery.test.SelfTest.log;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;

import com.mojang.authlib.GameProfile;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.machine.TileRitualPedestal;
import com.valier.magic.sorcery.sky.Constellations;

import cpw.mods.fml.common.eventhandler.Event;

/**
 * {@code vmagic selftest sorcery.rituals}: the Ritual Pedestal under the night sky. Growth (aevitas) grows wheat;
 * harvest (pelotrum) reaps ripe wheat into a chest beside it and sows again; the furnace (fornax) smelts iron ore lying
 * near; the drain (vorux) hurts a zombie; the lantern (lucerna) denies a hostile spawn inside its reach and not
 * outside;
 * the quarry (evorsio) breaks the stone below into the chest, only for an owner; ember doubles the reach; without
 * starlight it rests. 64 working pedestals cost little.
 */
final class RitualTest {

    private RitualTest() {}

    static TileRitualPedestal pedestal;

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 94, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 3, cz - 2, cx + 3, cz + 2);
        int x = (cx << 4) + 8, y = 150, z = (cz << 4) + 8;
        long time = w.getWorldTime(), base = (time / 24000L) * 24000L;
        FakePlayer owner = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-0000000071a1"), "vsorcery_ritualist"));
        List<net.minecraft.entity.Entity> spawned = new ArrayList<>();
        List<TileRitualPedestal> many = new ArrayList<>();
        try {
            for (int dx = -14; dx <= 14; dx++) for (int dz = -14; dz <= 14; dz++) {
                for (int yy = y - 5; yy < y; yy++) w.setBlock(x + dx, yy, z + dz, Blocks.stone);
                for (int yy = y; yy <= y + 6; yy++) w.setBlockToAir(x + dx, yy, z + dz);
            }
            SkyTest.clearWeather(w);
            w.setWorldTime(base + 18000);
            w.setBlock(x, y, z, SorceryBlocks.ritualPedestal);
            w.setBlock(x + 1, y, z, Blocks.chest);
            TileRitualPedestal p = (TileRitualPedestal) w.getTileEntity(x, y, z);
            TileEntityChest chest = (TileEntityChest) w.getTileEntity(x + 1, y, z);
            pedestal = p;

            // Growth.
            w.setBlock(x + 3, y - 1, z, Blocks.farmland, 7, 3);
            w.setBlock(x + 3, y, z, Blocks.wheat, 0, 3);
            set(p, "aevitas", owner);
            for (int i = 0; i < 40 && w.getBlockMetadata(x + 3, y, z) == 0; i++) run(p);
            check(
                w.getBlockMetadata(x + 3, y, z) > 0,
                "Growth (aevitas) grows the wheat (age " + w.getBlockMetadata(x + 3, y, z) + ")");
            check(p.radius() == 6, "a fresh HV gem reaches 6 blocks");
            p.addEmber(4000, false);
            check(p.radius() == 12, "fed ember, it reaches 12");
            p.ember.setEmber(0);

            // Harvest.
            w.setBlockMetadataWithNotify(x + 3, y, z, 7, 3);
            set(p, "pelotrum", owner);
            run(p);
            check(
                w.getBlockMetadata(x + 3, y, z) == 0 && count(chest, Items.wheat) > 0,
                "Harvest (pelotrum) reaps the ripe wheat into the chest and sows again");

            // Furnace.
            EntityItem ore = new EntityItem(w, x - 2.5, y + 0.2, z + 0.5, new ItemStack(Blocks.iron_ore, 3));
            w.spawnEntityInWorld(ore);
            spawned.add(ore);
            set(p, "fornax", owner);
            run(p);
            check(
                ore.getEntityItem()
                    .getItem() == Items.iron_ingot && ore.getEntityItem().stackSize == 3,
                "the Furnace (fornax) smelts 3 iron ore lying near");

            // Drain.
            EntityZombie zombie = new EntityZombie(w);
            zombie.setPosition(x + 0.5, y, z + 3.5);
            w.spawnEntityInWorld(zombie);
            spawned.add(zombie);
            float hp = zombie.getHealth();
            set(p, "vorux", owner);
            run(p);
            check(
                zombie.getHealth() < hp,
                "the Drain (vorux) hurts a zombie (" + hp + " -> " + zombie.getHealth() + ")");

            // Lantern.
            set(p, "lucerna", owner);
            run(p);
            EntityZombie near = new EntityZombie(w), far = new EntityZombie(w);
            LivingSpawnEvent.CheckSpawn in = new LivingSpawnEvent.CheckSpawn(near, w, x + 2.5F, y, z + 2.5F),
                out = new LivingSpawnEvent.CheckSpawn(far, w, x + 40.5F, y, z + 0.5F);
            MinecraftForge.EVENT_BUS.post(in);
            MinecraftForge.EVENT_BUS.post(out);
            check(
                in.getResult() == Event.Result.DENY && out.getResult() != Event.Result.DENY,
                "the Lantern (lucerna) stops hostile spawns in its reach, not outside");

            // Quarry: only with an owner; the stone below goes into the chest.
            set(p, "evorsio", null);
            p.owner = null;
            run(p);
            check(p.lastDone == 0, "a quarry without an owner breaks nothing");
            set(p, "evorsio", owner);
            int before = count(chest, Item(Blocks.cobblestone));
            for (int i = 0; i < 12; i++) run(p);
            int dug = count(chest, Item(Blocks.cobblestone)) - before;
            check(
                dug >= 12 && w.isAirBlock(x - 3, y - 1, z - 3),
                "the Quarry (evorsio) breaks the stone below into the chest (" + dug + " cobblestone)");

            // EV rituals: only from a tier-4 gem.
            w.setBlock(x - 4, y, z + 4, Blocks.flowing_water, 3, 2);
            setTier(p, "octans", owner, 3);
            run(p);
            check(
                w.getBlockMetadata(x - 4, y, z + 4) != 0 || w.getBlock(x - 4, y, z + 4) != Blocks.water,
                "an HV Octans gem has no ritual");
            setTier(p, "octans", owner, 4);
            for (int i = 0; i < 80
                && !(w.getBlock(x - 4, y, z + 4) == Blocks.water && w.getBlockMetadata(x - 4, y, z + 4) == 0); i++)
                run(p);
            check(
                w.getBlock(x - 4, y, z + 4) == Blocks.water && w.getBlockMetadata(x - 4, y, z + 4) == 0,
                "an EV Octans gem: Tides stills the flowing water");
            w.setBlock(x + 4, y - 1, z - 4, Blocks.water, 0, 2);
            setTier(p, "gelu", owner, 4);
            for (int i = 0; i < 80 && w.getBlock(x + 4, y - 1, z - 4) != Blocks.ice; i++) run(p);
            check(w.getBlock(x + 4, y - 1, z - 4) == Blocks.ice, "Frost (Gelu, EV) freezes open water");
            net.minecraft.entity.passive.EntityCow c1 = new net.minecraft.entity.passive.EntityCow(w),
                c2 = new net.minecraft.entity.passive.EntityCow(w);
            c1.setPosition(x + 2.5, y, z - 2.5);
            c2.setPosition(x + 3.5, y, z - 2.5);
            w.spawnEntityInWorld(c1);
            w.spawnEntityInWorld(c2);
            spawned.add(c1);
            spawned.add(c2);
            setTier(p, "bootes", owner, 4);
            run(p);
            check(c1.isInLove() && c2.isInLove(), "the Herd (Bootes, EV) brings the cows together");

            // Starfall (UHV): ore falls into the chest.
            int oresBefore = 0;
            for (int i = 0; i < chest.getSizeInventory(); i++)
                if (chest.getStackInSlot(i) != null && isOre(chest.getStackInSlot(i)))
                    oresBefore += chest.getStackInSlot(i).stackSize;
            setTier(p, "mineralis", owner, 4);
            run(p);
            check(p.lastDone == 0, "an EV Mineralis gem calls no starfall");
            setTier(p, "mineralis", owner, 9);
            run(p);
            int ores = 0;
            for (int i = 0; i < chest.getSizeInventory(); i++)
                if (chest.getStackInSlot(i) != null && isOre(chest.getStackInSlot(i)))
                    ores += chest.getStackInSlot(i).stackSize;
            check(
                ores - oresBefore == 3,
                "a UHV Mineralis gem: Starfall drops 3 ores of the late ages into the chest (" + (ores - oresBefore)
                    + ")");

            // Rest without starlight.
            w.setWorldTime(base + 6000);
            p.starlight.setStarlight(0);
            set(p, "aevitas", owner);
            p.starlight.setStarlight(0);
            p.work(w.getTotalWorldTime());
            check(!p.active, "by day with no starlight left, it rests");
            w.setWorldTime(base + 18000);

            // Perf: 64 pedestals growing.
            for (int i = 0; i < 64; i++) {
                int px = x - 12 + (i % 8) * 3, pz = z - 12 + (i / 8) * 3;
                if (Math.abs(px - x) <= 1 && Math.abs(pz - z) <= 1) continue;
                w.setBlock(px, y + 3, pz, SorceryBlocks.ritualPedestal);
                TileRitualPedestal m = (TileRitualPedestal) w.getTileEntity(px, y + 3, pz);
                set(m, "aevitas", owner);
                many.add(m);
            }
            long t0 = System.nanoTime();
            for (int round = 0; round < 20; round++) for (TileRitualPedestal m : many) {
                m.starlight.setStarlight(100);
                m.work(w.getTotalWorldTime());
            }
            double perCall = (System.nanoTime() - t0) / 1e6 / (20.0 * many.size());
            double perTick = perCall * many.size() / 20;
            log(String.format("%d pedestals: %.4f ms a call, about %.4f ms a tick", many.size(), perCall, perTick));
            check(
                perTick < 0.5,
                String.format("%d working pedestals cost %.3f ms a tick (under 0.5)", many.size(), perTick));
        } finally {
            for (net.minecraft.entity.Entity e : spawned) e.setDead();
            for (TileRitualPedestal m : many) m.setGem(null, null);
            if (pedestal != null) pedestal.setGem(null, null);
            TileEntityChest chest = w.getTileEntity(x + 1, y, z) instanceof TileEntityChest
                ? (TileEntityChest) w.getTileEntity(x + 1, y, z)
                : null;
            if (chest != null)
                for (int i = 0; i < chest.getSizeInventory(); i++) chest.setInventorySlotContents(i, null);
            for (int dx = -14; dx <= 14; dx++) for (int dz = -14; dz <= 14; dz++)
                for (int yy = y - 5; yy <= y + 6; yy++) w.setBlockToAir(x + dx, yy, z + dz);
            for (Object o : w.getEntitiesWithinAABB(
                EntityItem.class,
                net.minecraft.util.AxisAlignedBB.getBoundingBox(x - 16, y - 6, z - 16, x + 16, y + 8, z + 16)))
                ((EntityItem) o).setDead();
            w.setWorldTime(time);
            pedestal = null;
        }
    }

    static net.minecraft.item.Item Item(net.minecraft.block.Block b) {
        return net.minecraft.item.Item.getItemFromBlock(b);
    }

    static boolean isOre(ItemStack s) {
        for (int id : net.minecraftforge.oredict.OreDictionary.getOreIDs(s))
            if (net.minecraftforge.oredict.OreDictionary.getOreName(id)
                .startsWith("ore")) return true;
        return false;
    }

    static void setTier(TileRitualPedestal p, String constellation, net.minecraft.entity.player.EntityPlayer owner,
        int tier) {
        p.setGem(new ItemStack(SorceryItems.gems[Constellations.byName(constellation).index], 1, tier), owner);
        p.starlight.setStarlight(p.starlight.getMaxStarlight());
    }

    static void set(TileRitualPedestal p, String constellation, net.minecraft.entity.player.EntityPlayer owner) {
        p.setGem(new ItemStack(SorceryItems.gems[Constellations.byName(constellation).index], 1, 3), owner);
        p.starlight.setStarlight(p.starlight.getMaxStarlight());
    }

    static void run(TileRitualPedestal p) {
        p.starlight.setStarlight(p.starlight.getMaxStarlight());
        p.work(
            p.getWorldObj()
                .getTotalWorldTime());
    }

    static int count(TileEntityChest c, net.minecraft.item.Item item) {
        int n = 0;
        for (int i = 0; i < c.getSizeInventory(); i++) {
            ItemStack s = c.getStackInSlot(i);
            if (s != null && s.getItem() == item) n += s.stackSize;
        }
        return n;
    }
}
