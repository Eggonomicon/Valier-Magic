package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.codex.Knowledge;
import com.valier.magic.sorcery.codex.Knowledge.Tier;

/**
 * {@code vsorcery selftest tome}: opening the Astral Tome starts Discovery; chapters open in order and only once; the
 * knowledge is kept in the player's save (it survives writing and reading the player).
 */
final class TomeTest {

    private TomeTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        FakePlayer p = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-0000000070e0"), "vsorcery_reader"));
        Knowledge.reset(p);
        check(Knowledge.tier(p) == -1, "a new player knows nothing");
        ItemStack tome = new ItemStack(SorceryItems.tome);
        SorceryItems.tome.onItemRightClick(tome, w, p);
        check(
            Knowledge.has(p, Tier.DISCOVERY) && !Knowledge.has(p, Tier.BASIC_CRAFT),
            "opening the Astral Tome starts Discovery, nothing more");
        check(!Knowledge.grant(p, Tier.DISCOVERY), "Discovery opens only once");
        check(
            Knowledge.grant(p, Tier.BASIC_CRAFT) && Knowledge.tier(p) == Tier.BASIC_CRAFT.ordinal(),
            "Basic Craft opens after it");
        check(
            !Knowledge.grant(p, Tier.DISCOVERY) && Knowledge.tier(p) == Tier.BASIC_CRAFT.ordinal(),
            "an earlier chapter never lowers it");

        NBTTagCompound save = new NBTTagCompound();
        p.writeToNBT(save);
        FakePlayer q = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-0000000070e1"), "vsorcery_reader2"));
        Knowledge.reset(q);
        q.readFromNBT(save);
        check(Knowledge.tier(q) == Tier.BASIC_CRAFT.ordinal(), "the knowledge is in the player's save");
        Knowledge.reset(p);
        Knowledge.reset(q);
    }
}
