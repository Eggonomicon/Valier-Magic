package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.UUID;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import com.mojang.authlib.GameProfile;
import com.valier.magic.codex.Codex;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.perk.PlayerAttunement;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Constellations;
import com.valier.magic.sorcery.sky.Discovery;

/**
 * {@code vmagic selftest sorcery.zpm}: player attunement. Under the open night sky the Astral Sigil attunes a player to
 * a great constellation they know (not one they don't, not by day); levels come from points and cap at 10; the perks
 * work through the real events: armara takes less damage, discidia deals more, evorsio digs faster, vicio moves faster;
 * a new constellation starts over; the attunement is kept in the player's save.
 */
final class ZpmTest {

    private ZpmTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 114, cz = SelfTest.CZ;
        SelfTest.load(w, cx, cz, cx, cz);
        int x = (cx << 4) + 8, y = 200, z = (cz << 4) + 8;
        long time = w.getWorldTime(), base = (time / 24000L) * 24000L;
        FakePlayer p = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-000000002e7a"), "vsorcery_attuned"));
        p.getEntityData()
            .removeTag(EntityPlayer.PERSISTED_NBT_TAG);
        p.setPosition(x + 0.5, y, z + 0.5);
        try {
            for (int yy = y - 1; yy < 256; yy++) w.setBlockToAir(x, yy, z);
            SkyTest.clearWeather(w);
            w.setWorldTime(base + 18000);
            ItemStack sigil = new ItemStack(SorceryItems.astralSigil);
            SorceryItems.astralSigil.onItemRightClick(sigil, w, p);
            check(PlayerAttunement.of(p) == null, "a player who knows no great constellation can't attune");
            Codex.force(p, "sorcery.looking_glass");
            for (Constellation c : Constellations.ALL) if (c.kind == Constellation.Kind.MAJOR) Discovery.discover(p, c);
            w.setWorldTime(base + 6000);
            SorceryItems.astralSigil.onItemRightClick(sigil, w, p);
            check(PlayerAttunement.of(p) == null, "nor by day");
            w.setWorldTime(base + 18000);
            SorceryItems.astralSigil.onItemRightClick(sigil, w, p);
            Constellation first = PlayerAttunement.of(p);
            check(
                first != null && first.kind == Constellation.Kind.MAJOR && PlayerAttunement.level(p) == 1,
                "at night the Sigil attunes the player to a great constellation, level 1 ("
                    + (first == null ? "none" : first.name)
                    + ")");
            PlayerAttunement.addPoints(p, 100000);
            check(PlayerAttunement.level(p) == PlayerAttunement.MAX_LEVEL, "levels grow with points and stop at 10");

            Constellation armara = Constellations.byName("armara"), discidia = Constellations.byName("discidia"),
                evorsio = Constellations.byName("evorsio"), vicio = Constellations.byName("vicio");
            // the baseline first, and 20 damage: something later in the pack rounds hurt damage down to whole points
            // (10 x 0.75 = 7.5 came out 7.0), so the quarter is measured on a whole 15 against the unattuned baseline
            LivingHurtEvent plain = new LivingHurtEvent(p, DamageSource.generic, 20F);
            MinecraftForge.EVENT_BUS.post(plain);
            PlayerAttunement.attune(p, armara);
            check(PlayerAttunement.level(p) == 1, "a new constellation starts over at level 1");
            PlayerAttunement.addPoints(p, 100000);
            LivingHurtEvent hurt = new LivingHurtEvent(p, DamageSource.generic, 20F);
            MinecraftForge.EVENT_BUS.post(hurt);
            check(
                Math.abs(hurt.ammount - 0.75F * plain.ammount) < 1e-3,
                "Armara at level 10: a quarter less damage taken (" + plain.ammount + " -> " + hurt.ammount + ")");
            PlayerAttunement.attune(p, discidia);
            PlayerAttunement.addPoints(p, 100000);
            net.minecraft.entity.monster.EntityZombie zombie = new net.minecraft.entity.monster.EntityZombie(w);
            LivingHurtEvent hit = new LivingHurtEvent(zombie, DamageSource.causePlayerDamage(p), 10F);
            MinecraftForge.EVENT_BUS.post(hit);
            check(
                Math.abs(hit.ammount - 13F) < 1e-3,
                "Discidia at level 10: 10 damage dealt becomes 13 (" + hit.ammount + ")");
            PlayerAttunement.attune(p, evorsio);
            PlayerAttunement.addPoints(p, 100000);
            PlayerEvent.BreakSpeed dig = new PlayerEvent.BreakSpeed(p, Blocks.stone, 0, 1F, x, y - 1, z);
            MinecraftForge.EVENT_BUS.post(dig);
            check(Math.abs(dig.newSpeed - 1.5F) < 1e-3, "Evorsio at level 10: digs 50% faster (" + dig.newSpeed + ")");
            double walk = p.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .getAttributeValue();
            PlayerAttunement.attune(p, vicio);
            PlayerAttunement.addPoints(p, 100000);
            double fast = p.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                .getAttributeValue();
            check(fast > walk * 1.15, String.format("Vicio at level 10: moves faster (%.3f -> %.3f)", walk, fast));
            PlayerAttunement.attune(p, armara);
            check(
                Math.abs(
                    p.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
                        .getAttributeValue() - walk)
                    < 1e-6,
                "and the speed goes when the attunement changes");

            net.minecraft.nbt.NBTTagCompound save = new net.minecraft.nbt.NBTTagCompound();
            p.writeToNBT(save);
            FakePlayer q = FakePlayerFactory
                .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-000000002e7b"), "vsorcery_attuned2"));
            q.getEntityData()
                .removeTag(EntityPlayer.PERSISTED_NBT_TAG);
            q.readFromNBT((net.minecraft.nbt.NBTTagCompound) save.copy());
            check(PlayerAttunement.of(q) == armara, "the attunement is in the player's save");
            q.getEntityData()
                .removeTag(EntityPlayer.PERSISTED_NBT_TAG);
        } finally {
            PlayerAttunement.clear(p);
            p.getEntityData()
                .removeTag(EntityPlayer.PERSISTED_NBT_TAG);
            w.setWorldTime(time);
        }
    }
}
