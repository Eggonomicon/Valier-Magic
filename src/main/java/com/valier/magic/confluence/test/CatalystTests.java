package com.valier.magic.confluence.test;

import java.util.Arrays;
import java.util.UUID;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.confluence.Catalysts;
import com.valier.magic.confluence.alchemy.Infusions;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;

/**
 * 1.5's hooks for Sorcery: {@code confluence.catalysts}. A catalyst counts only from its age, the lowest factor wins,
 * and a source of extra self-infusion slots raises a player's limit. The test catalyst is a stick with a test tag, so
 * nothing else in the run sees it.
 */
public final class CatalystTests {

    private CatalystTests() {}

    static final UUID ASCENDED = UUID.fromString("00000000-0000-4000-8000-0000000a7601");
    static boolean registered;

    public static void register() {
        SelfTests.register("confluence.catalysts", Main::new);
    }

    static ItemStack tagged(String tag) {
        ItemStack s = new ItemStack(Items.stick);
        NBTTagCompound t = new NBTTagCompound();
        t.setBoolean(tag, true);
        s.setTagCompound(t);
        return s;
    }

    static boolean has(ItemStack s, String tag) {
        return s.hasTagCompound() && s.getTagCompound()
            .getBoolean(tag);
    }

    static final class Main extends SelfTestStep {

        @Override
        public void begin() {
            if (!registered) {
                registered = true;
                Catalysts.register(s -> has(s, "ValierTestCatalyst"), 0.75);
                Catalysts.register(s -> has(s, "ValierTestCatalystStrong"), 0.5, 8);
                Infusions.registerExtraSlots(p -> ASCENDED.equals(p.getUniqueID()) ? 2 : 0);
            }
            ItemStack c = tagged("ValierTestCatalyst"), strong = tagged("ValierTestCatalystStrong"),
                plain = new ItemStack(Items.stick);
            check(Catalysts.is(c) && !Catalysts.is(plain), "a registered catalyst is known, a plain stick isn't");
            check(
                Catalysts.best(Arrays.asList(c, plain), 4) == 1 && Catalysts.best(Arrays.asList(c, plain), 5) == 0.75,
                "a catalyst from IV counts from IV");
            check(Catalysts.best(Arrays.asList(c, strong), 8) == 0.5, "the lowest factor wins");
            FakePlayer up = FakePlayerFactory.get(TestArea.overworld(), new GameProfile(ASCENDED, "[Ascended]"));
            FakePlayer plainP = FakePlayerFactory.get(
                TestArea.overworld(),
                new GameProfile(UUID.fromString("00000000-0000-4000-8000-0000000a7602"), "[Plain]"));
            check(
                Infusions.extraSlots(up) == 2 && Infusions.extraSlots(plainP) == 0,
                "a source of extra self-infusion slots gives two to its player only");
            done();
        }

        @Override
        public void tick(int t) {}
    }
}
