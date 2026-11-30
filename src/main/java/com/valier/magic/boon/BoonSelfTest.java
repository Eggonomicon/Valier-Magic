package com.valier.magic.boon;

import java.util.UUID;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.player.PlayerUseItemEvent;

import com.mojang.authlib.GameProfile;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;

/**
 * {@code core.boons}: giving a boon (a stronger one replaces, the same level keeps the longer time, a weaker one is
 * ignored, the level is capped), the countdown, running out, milk (steady boons stay), saving with the player, and that
 * a fake player's data is all it touches.
 */
final class BoonSelfTest extends SelfTestStep {

    static final String A = "core.test_boon_a", B = "core.test_boon_b";

    static void register() {
        if (!SelfTests.ENABLED) return;
        SelfTests.register("core.boons", BoonSelfTest::new);
    }

    FakePlayer p;

    @Override
    public void begin() throws Exception {
        WorldServer w = DimensionManager.getWorld(0);
        p = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-0000000b0045"), "vmagic_boons"));
        p.getEntityData()
            .removeTag(Boons.TAG);
        Boons.forget(p);
        Boons.register(new BoonType(A, "test", 0xFFFFFF, 3));
        Boons.register(new BoonType(B, "test", 0xFFFFFF, 1));

        Boons.give(p, A, 1, 200, false);
        check(Boons.level(p, A) == 1 && Boons.ticksLeft(p, A) == 200, "a boon, level 1 for 200 ticks");
        Boons.give(p, A, 1, 100, false);
        check(Boons.ticksLeft(p, A) == 200, "the same level for less time keeps the longer time");
        Boons.give(p, A, 1, 400, false);
        check(Boons.ticksLeft(p, A) == 400, "the same level for longer takes the longer time");
        Boons.give(p, A, 2, 60, false);
        check(Boons.level(p, A) == 2 && Boons.ticksLeft(p, A) == 60, "a stronger one replaces it");
        Boons.give(p, A, 1, 9999, false);
        check(Boons.level(p, A) == 2 && Boons.ticksLeft(p, A) == 60, "a weaker one is ignored");
        Boons.give(p, A, 9, 60, false);
        check(Boons.level(p, A) == 3, "the level is capped at the boon's highest (" + Boons.level(p, A) + ")");
        Boons.give(p, "core.no_such_boon", 1, 100, false);
        check(Boons.level(p, "core.no_such_boon") == 0, "an unknown boon is never given");

        Boons.give(p, B, 1, 1000, true);
        Boons.forget(p); // read back from the player's data, as after a relog
        check(
            Boons.level(p, A) == 3 && Boons.level(p, B) == 1 && Boons.ticksLeft(p, B) == 1000,
            "both are saved in the player's data");

        Boons.tick(p, 40);
        check(Boons.ticksLeft(p, B) == 960 && Boons.level(p, A) == 3, "counted down by 40 ticks");
        Boons.tick(p, 20);
        check(Boons.level(p, A) == 0 && Boons.level(p, B) == 1, "the 60-tick boon ran out; the other goes on");

        Boons.give(p, A, 1, 500, false);
        MinecraftForge.EVENT_BUS.post(new PlayerUseItemEvent.Finish(p, new ItemStack(Items.milk_bucket), 32, null));
        check(Boons.level(p, A) == 0 && Boons.level(p, B) == 1, "milk clears a boon, but not a steady one");
        Boons.clearAll(p, false);
        check(
            Boons.all(p)
                .isEmpty()
                && !p.getEntityData()
                    .hasKey(Boons.TAG),
            "cleared, nothing is left in the player's data");
        done();
    }

    @Override
    public void cleanup() {
        if (p != null) {
            p.getEntityData()
                .removeTag(Boons.TAG);
            Boons.forget(p);
        }
        Boons.TYPES.remove(A);
        Boons.TYPES.remove(B);
    }
}
