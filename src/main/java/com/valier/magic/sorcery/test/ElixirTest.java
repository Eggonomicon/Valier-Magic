package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.UUID;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerUseItemEvent;

import com.mojang.authlib.GameProfile;
import com.valier.magic.boon.Boons;
import com.valier.magic.sorcery.alchemy.StarEffects;

/**
 * {@code sorcery.elixirs} (1.2): every star aspect's elixir effect on a player: the vanilla ones at the right level
 * and time (steady ones stay through milk), the boons, and the boons that act on the server: more from food, attackers
 * slowed, monsters noticing only nearer, animals coming into love, and the reach (with Botania).
 */
final class ElixirTest {

    private ElixirTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 38, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
        int x = (cx << 4) + 8, y = 200, z = (cz << 4) + 8;
        for (int dx = -8; dx <= 8; dx++) for (int dz = -8; dz <= 8; dz++) {
            w.setBlock(x + dx, y - 1, z + dz, net.minecraft.init.Blocks.stone);
            for (int yy = y; yy < y + 4; yy++) w.setBlockToAir(x + dx, yy, z + dz);
        }
        FakePlayer p = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-0000000e11c5"), "vsorcery_elixirs"));
        p.setPosition(x + 0.5, y, z + 0.5); // a fake player has no connection to update
        // A connection that only queues packets: potion effects send updates to the player.
        new net.minecraft.network.NetHandlerPlayServer(
            net.minecraft.server.MinecraftServer.getServer(),
            new net.minecraft.network.NetworkManager(false),
            p);
        p.clearActivePotions();
        Boons.clearAll(p, false);
        java.util.List<net.minecraft.entity.Entity> spawned = new java.util.ArrayList<>();
        try {
            Object[][] vanilla = { { "aevitas", Potion.regeneration, 2 }, { "armara", Potion.resistance, 1 },
                { "discidia", Potion.damageBoost, 2 }, { "evorsio", Potion.digSpeed, 3 },
                { "vicio", Potion.moveSpeed, 1 }, { "fornax", Potion.fireResistance, 1 } };
            for (Object[] v : vanilla) {
                Potion pot = (Potion) v[1];
                int lv = (Integer) v[2];
                StarEffects.apply(p, (String) v[0], lv, 600, false);
                PotionEffect e = p.getActivePotionEffect(pot);
                int want = pot == Potion.fireResistance ? 0 : lv - 1;
                check(
                    e != null && e.getAmplifier() == want && e.getDuration() == 600,
                    v[0] + ": " + pot.getName() + (e == null ? " missing" : " level " + (e.getAmplifier() + 1)));
            }
            p.clearActivePotions();
            StarEffects.apply(p, "aevitas", 1, 600, true);
            p.curePotionEffects(new ItemStack(Items.milk_bucket));
            check(p.isPotionActive(Potion.regeneration), "a steady elixir's effect stays through milk");
            StarEffects.apply(p, "discidia", 1, 600, false);
            p.curePotionEffects(new ItemStack(Items.milk_bucket));
            check(!p.isPotionActive(Potion.damageBoost), "a plain one doesn't");
            p.clearActivePotions();

            String[][] boons = { { "lucerna", StarEffects.FOE_GLOW }, { "mineralis", StarEffects.ORE_SENSE },
                { "horologium", StarEffects.QUICK_RESTS }, { "octans", StarEffects.SWIFT_SWIM },
                { "bootes", StarEffects.HERD_CALM }, { "pelotrum", StarEffects.HEARTY },
                { "gelu", StarEffects.FROST_WARD }, { "ulteria", StarEffects.LONG_REACH },
                { "alcara", StarEffects.QUIET_STEP }, { "vorux", StarEffects.CREATURE_SIGHT } };
            for (String[] b : boons) {
                StarEffects.apply(p, b[0], 1, 600, false);
                check(Boons.level(p, b[1]) == 1, b[0] + ": the boon " + b[1]);
            }
            check(
                p.isPotionActive(Potion.nightVision) && p.isPotionActive(Potion.waterBreathing),
                "lucerna and octans also give night vision and water breathing");
            check(!StarEffects.apply(p, "nonesuch", 1, 600, false), "an unknown aspect does nothing");
            check(
                Math.abs(StarEffects.restFactor(p) - 0.85) < 1e-9,
                "horologium: ability rests 15% shorter at level 1");

            // pelotrum: more from food
            // setFoodLevel is client-only in 1.7.10: through the food stats' own NBT instead
            net.minecraft.nbt.NBTTagCompound food = new net.minecraft.nbt.NBTTagCompound();
            p.getFoodStats()
                .writeNBT(food);
            food.setInteger("foodLevel", 10);
            p.getFoodStats()
                .readNBT(food);
            Boons.give(p, StarEffects.HEARTY, 2, 600, false);
            MinecraftForge.EVENT_BUS.post(new PlayerUseItemEvent.Finish(p, new ItemStack(Items.apple), 32, null));
            check(
                p.getFoodStats()
                    .getFoodLevel() == 12,
                "pelotrum II: 2 more food from eating (" + p.getFoodStats()
                    .getFoodLevel() + ")");

            // gelu: attackers are slowed
            EntityZombie zombie = new EntityZombie(w);
            zombie.setPosition(x + 2.5, y, z + 0.5);
            w.spawnEntityInWorld(zombie);
            spawned.add(zombie);
            MinecraftForge.EVENT_BUS.post(new LivingHurtEvent(p, DamageSource.causeMobDamage(zombie), 1F));
            check(zombie.isPotionActive(Potion.moveSlowdown), "gelu: the zombie that hit the player is slowed");

            // alcara: monsters notice only nearer (8 blocks at level 1)
            zombie.setPosition(x + 12.5, y, z + 0.5);
            zombie.setAttackTarget(p);
            check(zombie.getAttackTarget() == null, "alcara: a zombie 12 blocks away doesn't notice the player");
            zombie.setPosition(x + 4.5, y, z + 0.5);
            zombie.setAttackTarget(p);
            check(zombie.getAttackTarget() == p, "...one 4 blocks away does");

            // bootes: animals near come into love
            for (int i = 0; i < 2; i++) {
                EntityCow cow = new EntityCow(w);
                cow.setPosition(x - 2.5 - i, y, z + 0.5);
                w.spawnEntityInWorld(cow);
                spawned.add(cow);
            }
            check(StarEffects.herdForTests(p) >= 1, "bootes: grown animals near the player come into love");

            // oiled weapons (Embers' framework calls onOiledHit once per hit)
            zombie.setPosition(x + 2.5, y, z + 0.5);
            zombie.clearActivePotions();
            zombie.setHealth(zombie.getMaxHealth());
            float h = zombie.getHealth();
            StarEffects.onOiledHit(p, zombie, "discidia", 3);
            check(
                Math.abs(h - zombie.getHealth() - 3F) < 0.01,
                "oil, discidia III: 3 more damage (" + (h - zombie.getHealth()) + ")");
            StarEffects.onOiledHit(p, zombie, "fornax", 2);
            check(zombie.isBurning(), "oil, fornax: the target burns");
            StarEffects.onOiledHit(p, zombie, "gelu", 1);
            PotionEffect slow = zombie.getActivePotionEffect(Potion.moveSlowdown);
            check(slow != null && slow.getAmplifier() == 1, "oil, gelu: the target is slowed (II)");
            StarEffects.onOiledHit(p, zombie, "vorux", 1);
            check(zombie.isPotionActive(Potion.wither), "oil, vorux: the target withers");
            p.setHealth(10F);
            StarEffects.onOiledHit(p, zombie, "aevitas", 2);
            check(
                Math.abs(p.getHealth() - 11F) < 0.01,
                "oil, aevitas II: the attacker heals a heart (" + p.getHealth() + ")");
            EntityZombie second = new EntityZombie(w);
            second.setPosition(x + 4.5, y, z + 0.5);
            w.spawnEntityInWorld(second);
            spawned.add(second);
            float h2 = second.getHealth();
            StarEffects.onOiledHit(p, zombie, "ulteria", 2);
            check(
                Math.abs(h2 - second.getHealth() - 2F) < 0.01,
                "oil, ulteria II: 2 arcs to the next monster within 3 blocks");
            StarEffects.onOiledHit(p, zombie, "nonesuch", 1);

            // ulteria: reach through Botania
            if (cpw.mods.fml.common.Loader.isModLoaded("Botania")) {
                double before = p.theItemInWorldManager.getBlockReachDistance();
                StarEffects.updateReach(p);
                double with = p.theItemInWorldManager.getBlockReachDistance();
                Boons.clear(p, StarEffects.LONG_REACH);
                StarEffects.updateReach(p);
                check(
                    StarEffects.reachGiven(p) == 0 && with >= before + 2 - 1e-6,
                    String.format("ulteria: reach %.1f with it, given back when it ends", with));
            }
        } finally {
            for (net.minecraft.entity.Entity e : spawned) e.setDead();
            Boons.clearAll(p, false);
            StarEffects.updateReach(p);
            p.clearActivePotions();
            p.playerNetServerHandler = null;
        }
    }
}
