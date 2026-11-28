package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.world.BlockEvent;

import com.mojang.authlib.GameProfile;
import com.valier.magic.socket.SocketEffect;
import com.valier.magic.socket.SocketTypes;
import com.valier.magic.sorcery.sky.Constellations;
import com.valier.magic.sorcery.socket.ConstellationGemEffect;
import com.valier.magic.sorcery.socket.ItemConstellationGem;

/**
 * {@code vmagic selftest sorcery.gems}: each constellation gem's effect, called as the socket core calls it, with a
 * real (fake) player at power 4 (a fresh HV gem) unless a chance needs more: armara, discidia, horologium, fornax,
 * mineralis, alcara, evorsio (a real 3 x 3 break with a pickaxe), gelu, vorux, ulteria (and its rest), bootes,
 * pelotrum,
 * and the periodic aevitas, vicio, lucerna.
 */
final class GemEffectTest {

    private GemEffectTest() {}

    static SocketEffect effect(String name) {
        return SocketTypes.get(ItemConstellationGem.socketId(Constellations.byName(name))).effect;
    }

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 90, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
        int x = (cx << 4) + 8, y = 150, z = (cz << 4) + 8;
        for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 14; dz++) for (int yy = y - 1; yy <= y + 4; yy++)
            w.setBlock(x + dx, yy, z + dz, yy == y - 1 ? Blocks.stone : Blocks.air);
        FakePlayer p = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-0000000006e3"), "vsorcery_gemtester"));
        p.setPositionAndRotation(x + 0.5, y, z + 0.5, 0F, 0F);
        // A connection that only queues packets: real block breaks and potion effects send updates to the player.
        new net.minecraft.network.NetHandlerPlayServer(
            net.minecraft.server.MinecraftServer.getServer(),
            new net.minecraft.network.NetworkManager(false),
            p);
        ItemStack host = new ItemStack(Items.diamond_pickaxe);
        p.inventory.mainInventory[p.inventory.currentItem] = host;
        List<net.minecraft.entity.Entity> spawned = new ArrayList<>();
        double pw = 4;
        try {
            check(
                effect("armara").defend(p, host, DamageSource.cactus, 10F, pw) < 9F,
                "armara turns part of a blow aside");
            check(
                Math.abs(effect("discidia").attack(p, host, null, 10F, pw) - 12F) < 1e-4,
                "discidia: 10 damage becomes 12");
            check(
                Math.abs(effect("horologium").breakSpeed(p, host, Blocks.stone, 0, 1F, pw) - 1.32F) < 1e-4,
                "horologium digs 32% faster");

            BlockEvent.HarvestDropsEvent ev = drops(w, x, y, z, Blocks.iron_ore, new ItemStack(Blocks.iron_ore));
            effect("fornax").harvest(p, host, ev, pw);
            check(
                ev.drops.get(0)
                    .getItem() == Items.iron_ingot,
                "fornax smelts the iron ore it mines");
            ev = drops(w, x, y, z, Blocks.iron_ore, new ItemStack(Blocks.iron_ore));
            effect("mineralis").harvest(p, host, ev, 20);
            check(ev.drops.size() == 2, "mineralis: an ore drops twice (a sure chance at power 20)");
            ev = drops(w, x, y, z, Blocks.stone, new ItemStack(Blocks.cobblestone));
            effect("mineralis").harvest(p, host, ev, 20);
            check(ev.drops.size() == 1, "but not stone");
            int orbs = w.getEntitiesWithinAABB(EntityXPOrb.class, box(x, y, z, 3))
                .size();
            effect("alcara").harvest(p, host, drops(w, x, y, z, Blocks.stone, new ItemStack(Blocks.cobblestone)), 20);
            check(
                w.getEntitiesWithinAABB(EntityXPOrb.class, box(x, y, z, 3))
                    .size() > orbs,
                "alcara gives a little extra Xp");

            // Evorsio: a wall of stone south of the player; mining its middle breaks the 3 x 3 face.
            int wz = z + 3;
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = 0; dy <= 2; dy++) w.setBlock(x + dx, y + dy, wz, Blocks.stone);
            w.setBlockToAir(x, y + 1, wz);
            effect("evorsio")
                .harvest(p, host, drops(w, x, y + 1, wz, Blocks.stone, new ItemStack(Blocks.cobblestone)), pw);
            int left = 0;
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = 0; dy <= 2; dy++) if (!w.isAirBlock(x + dx, y + dy, wz)) left++;
            check(left == 0, "evorsio breaks the 3 x 3 face around the mined block (" + left + " left)");

            EntityZombie zombie = new EntityZombie(w);
            zombie.setPosition(x + 2.5, y, z + 0.5);
            w.spawnEntityInWorld(zombie);
            spawned.add(zombie);
            effect("gelu").attack(p, host, zombie, 5F, pw);
            check(zombie.isPotionActive(Potion.moveSlowdown), "gelu slows what it strikes");
            p.setHealth(10F);
            effect("vorux").attack(p, host, zombie, 10F, pw);
            check(
                Math.abs(p.getHealth() - 11.2F) < 1e-3,
                "vorux heals 12% of 10 damage at power 4 (" + p.getHealth() + ")");

            double z0 = p.posZ;
            effect("ulteria").use(p, host, pw);
            check(p.posZ - z0 > 6, String.format("ulteria blinks ahead (%.1f blocks)", p.posZ - z0));
            double z1 = p.posZ;
            effect("ulteria").use(p, host, pw);
            check(p.posZ == z1, "and rests a few seconds before the next");
            p.setPositionAndRotation(x + 0.5, y, z + 0.5, 0F, 0F);

            EntityCow cow = new EntityCow(w);
            cow.setPosition(x + 1.5, y, z - 1.5);
            w.spawnEntityInWorld(cow);
            spawned.add(cow);
            effect("bootes").use(p, host, pw);
            check(cow.isInLove(), "bootes brings nearby animals into love");

            for (int dx = -1; dx <= 1; dx++) {
                w.setBlock(x + dx, y - 1, z - 3, Blocks.farmland, 7, 3);
                w.setBlock(x + dx, y, z - 3, Blocks.wheat, 0, 3);
            }
            effect("pelotrum").use(p, host, pw);
            int grown = 0;
            for (int dx = -1; dx <= 1; dx++) if (w.getBlockMetadata(x + dx, y, z - 3) > 0) grown++;
            check(grown == 3, "pelotrum ripens the crops around (" + grown + " of 3 grew)");

            ConstellationGemEffect aevitas = (ConstellationGemEffect) effect("aevitas");
            p.setHealth(10F);
            aevitas.tick(p, host, false, pw);
            check(p.getHealth() > 10.5F, "aevitas mends wounds each second (" + p.getHealth() + ")");
            ((ConstellationGemEffect) effect("vicio")).tick(p, host, true, pw);
            check(p.isPotionActive(Potion.moveSpeed), "vicio, worn, quickens the feet");
            ((ConstellationGemEffect) effect("lucerna")).tick(p, host, false, pw);
            check(p.isPotionActive(Potion.nightVision), "lucerna gives night vision");
        } finally {
            for (net.minecraft.entity.Entity e : spawned) e.setDead();
            for (Object o : w.getEntitiesWithinAABB(EntityXPOrb.class, box(x, y, z, 6))) ((EntityXPOrb) o).setDead();
            p.clearActivePotions();
            p.playerNetServerHandler = null;
            p.inventory.mainInventory[p.inventory.currentItem] = null;
            for (int dx = -6; dx <= 6; dx++) for (int dz = -6; dz <= 14; dz++)
                for (int yy = y - 1; yy <= y + 4; yy++) w.setBlockToAir(x + dx, yy, z + dz);
        }
    }

    static BlockEvent.HarvestDropsEvent drops(WorldServer w, int x, int y, int z, net.minecraft.block.Block b,
        ItemStack drop) {
        java.util.ArrayList<ItemStack> l = new java.util.ArrayList<>();
        l.add(drop);
        return new BlockEvent.HarvestDropsEvent(x, y, z, w, b, 0, 0, 1F, l, null, false);
    }

    static AxisAlignedBB box(int x, int y, int z, int r) {
        return AxisAlignedBB.getBoundingBox(x - r, y - r, z - r, x + r + 1, y + r + 1, z + r + 1);
    }
}
