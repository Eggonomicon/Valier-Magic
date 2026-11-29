package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.machine.BlockEndgameMachine;
import com.valier.magic.sorcery.machine.BlockEndgameMachine.ThroneRegistry;

/**
 * The Throne of Stars, one per team (part of {@code sorcery.endgame}). The first Throne, placed by {@code p} at
 * (x + 10, y, z + 10), is already standing. A second for p's team drops back; another player (a team of their own)
 * may raise one; a player put in p's team may not; breaking a Throne frees its team's place; a Throne placed by no
 * player drops back; the registry survives a save.
 */
final class ThroneTeams {

    private ThroneTeams() {}

    static void run(WorldServer w, int x, int y, int z, EntityPlayer p, List<int[]> placed) {
        FakePlayer q = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-0000000071a1"), "vsorcery_rival"));
        FakePlayer r = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-0000000071a2"), "vsorcery_teammate"));
        String pt = BlockEndgameMachine.teamOf(p), qt = BlockEndgameMachine.teamOf(q);
        ThroneRegistry reg = ThroneRegistry.of(w);
        try {
            check(
                pt != null && (pt.startsWith("team:") || pt.equals(
                    "player:" + p.getGameProfile()
                        .getId())),
                "a Throne is kept under its placer's team, or the player themself without one (" + pt + ")");
            check(
                Arrays.equals(reg.get(pt), new int[] { w.provider.dimensionId, x + 10, y, z + 10 }),
                "the first Throne is registered for " + pt);

            place(w, x - 10, y, z - 10, p, placed);
            check(w.isAirBlock(x - 10, y, z - 10), "a second Throne for the same team doesn't stay");

            place(w, x - 10, y, z - 10, q, placed);
            check(
                !w.isAirBlock(x - 10, y, z - 10)
                    && Arrays.equals(reg.get(qt), new int[] { w.provider.dimensionId, x - 10, y, z - 10 }),
                "another team (" + qt + ") raises its own Throne");

            BlockEndgameMachine.TEST_TEAMS.put(
                r.getGameProfile()
                    .getId(),
                pt);
            place(w, x - 14, y, z - 14, r, placed);
            check(w.isAirBlock(x - 14, y, z - 14), "a player in the first team can't raise a second for it");

            NBTTagCompound save = new NBTTagCompound();
            reg.writeToNBT(save);
            ThroneRegistry copy = new ThroneRegistry("copy");
            copy.readFromNBT(save);
            check(
                Arrays.equals(copy.get(pt), reg.get(pt)) && Arrays.equals(copy.get(qt), reg.get(qt)),
                "the registry keeps every team's Throne through a save (" + copy.size() + " kept)");

            w.setBlockToAir(x - 10, y, z - 10);
            check(reg.get(qt) == null, "breaking a Throne frees its team's place");
            place(w, x - 14, y, z - 14, q, placed);
            check(!w.isAirBlock(x - 14, y, z - 14), "then that team may raise one again, elsewhere");

            place(w, x - 18, y, z - 18, null, placed);
            check(w.isAirBlock(x - 18, y, z - 18), "a Throne placed by no player doesn't stay");
        } finally {
            BlockEndgameMachine.TEST_TEAMS.remove(
                r.getGameProfile()
                    .getId());
            reg.forget(qt);
        }
    }

    private static void place(WorldServer w, int x, int y, int z, EntityPlayer by, List<int[]> placed) {
        EndgameTest.put(w, x, y, z, SorceryBlocks.endgame, BlockEndgameMachine.THRONE, placed);
        SorceryBlocks.endgame.onBlockPlacedBy(w, x, y, z, by, null);
    }
}
