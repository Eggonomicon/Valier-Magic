package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Research;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.codex.Knowledge;
import com.valier.magic.sorcery.codex.SorceryResearch;

/**
 * {@code vmagic selftest sorcery.tome}: Valier Sorcery's research on the codex map. The Basics and Sorcery tabs are
 * there; a new player knows only the codex itself; using the Astral Tome unlocks Discovery and nothing more; an old
 * save's Astral Tome chapters become research once (at login); the GregTech ages are gated by circuits.
 */
final class TomeTest {

    private TomeTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        check(
            Codex.getTab(SorceryResearch.BASICS) != null && Codex.getTab(SorceryResearch.SORCERY) != null
                && Codex.inTab(SorceryResearch.SORCERY)
                    .size() >= 15,
            "the Basics and Sorcery tabs are on the map (" + Codex.inTab(SorceryResearch.SORCERY)
                .size() + " Sorcery research)");
        Research table = Codex.get("sorcery.luminous_table");
        check(
            table != null && table.requires()
                .contains("basics.lv"),
            "the Luminous Crafting Table needs the LV age from the Basics tab");

        FakePlayer p = player(w, "5e1f7e57-0000-4000-8000-0000000070e0", "vsorcery_reader");
        Codex.login(p);
        check(
            Codex.knows(p, "basics.codex") && !Codex.knows(p, "sorcery.discovery"),
            "a new player knows only the codex itself");
        SorceryItems.tome.onItemRightClick(new ItemStack(SorceryItems.tome), w, p);
        check(
            Codex.knows(p, "sorcery.discovery") && !Codex.knows(p, "sorcery.resources"),
            "using the Astral Tome unlocks Discovery, nothing more");

        FakePlayer old = player(w, "5e1f7e57-0000-4000-8000-0000000070e1", "vsorcery_reader2");
        Knowledge.grant(old, Knowledge.Tier.DISCOVERY);
        Knowledge.grant(old, Knowledge.Tier.BASIC_CRAFT);
        Codex.login(old);
        check(
            Codex.knows(old, "sorcery.discovery") && Codex.knows(old, "sorcery.basic_craft")
                && Codex.knows(old, "sorcery.luminous_table"),
            "an old save's Astral Tome chapters (Basic Craft) became research at login");
        Codex.revoke(old, "sorcery.basic_craft");
        Codex.login(old);
        check(!Codex.knows(old, "sorcery.basic_craft"), "the old chapters are converted only once");

        check(
            !Codex.knows(p, "basics.lv") && Codex.get("basics.mv") != null
                && Codex.get("basics.mv")
                    .requires()
                    .contains("basics.lv"),
            "the GregTech ages follow each other, LV first");
        clear(p);
        clear(old);
    }

    static FakePlayer player(WorldServer w, String uuid, String name) {
        FakePlayer p = FakePlayerFactory.get(w, new GameProfile(UUID.fromString(uuid), name));
        clear(p);
        return p;
    }

    static void clear(EntityPlayer p) {
        p.getEntityData()
            .removeTag(EntityPlayer.PERSISTED_NBT_TAG);
    }
}
