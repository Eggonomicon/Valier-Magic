package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.machine.GatewayRegistry;
import com.valier.magic.sorcery.machine.TileAstralGateway;

/**
 * {@code vmagic selftest sorcery.uv}: the Astral Gateway. Two gateways of one owner tuned to the same constellation
 * link (found through the world's gateway list, so the far one may be unloaded); its owner steps from one to the other
 * under the open sky for 2,000 starlight; another player can't; a gateway tuned differently, or of another owner, isn't
 * in the ring; without starlight, under a roof or with the far side blocked it refuses; breaking one takes it out.
 */
final class GatewayTest {

    private GatewayTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 118, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 6, cz + 1);
        int x = (cx << 4) + 8, y = 190, z = (cz << 4) + 8, far = x + 90;
        List<int[]> placed = new ArrayList<>();
        FakePlayer owner = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-000000006a7e"), "vsorcery_traveller"));
        FakePlayer other = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-000000006a7f"), "vsorcery_stranger"));
        try {
            for (int[] at : new int[][] { { x, z }, { far, z }, { x + 4, z } })
                for (int yy = y; yy < 256; yy++) w.setBlockToAir(at[0], yy, at[1]);
            TileAstralGateway a = gate(w, x, y, z, placed), b = gate(w, far, y, z, placed),
                c = gate(w, x + 4, y, z, placed);
            a.setOwner(owner);
            b.setOwner(owner);
            c.setOwner(other);
            a.tune(3);
            b.tune(3);
            c.tune(3);
            check(
                a.ring()
                    .size() == 2
                    && GatewayRegistry.of(w)
                        .ring(
                            owner.getGameProfile()
                                .getId(),
                            3)
                        .size() == 2,
                "two of one owner's gateways tuned to the same constellation link; another owner's doesn't");
            a.starlight.setStarlight(10000);
            check(a.jump(other) == 2, "another player can't step through");
            owner.setPosition(x + 0.5, y + 1, z + 0.5);
            check(
                a.jump(owner) == 0 && Math.abs(owner.posX - (far + 0.5)) < 1e-6
                    && Math.abs(owner.posY - (y + 1.05)) < 1e-6,
                "its owner steps to the far gateway, 90 blocks away");
            check(
                Math.abs(a.starlight.getStarlight() - (10000 - TileAstralGateway.JUMP_COST)) < 1e-6,
                "for 2,000 starlight");
            b.starlight.setStarlight(0);
            check(b.jump(owner) == 3, "without starlight it refuses");
            b.starlight.setStarlight(10000);
            w.setBlock(x, y + 1, z, Blocks.stone);
            check(b.jump(owner) == 5, "with the far side blocked it refuses");
            w.setBlockToAir(x, y + 1, z);
            w.setBlock(far, y + 4, z, Blocks.stone);
            check(b.jump(owner) == 4, "under a roof it doesn't open");
            w.setBlockToAir(far, y + 4, z);
            b.tune(5);
            check(
                a.ring()
                    .size() == 1 && a.jump(owner) == 1,
                "tuned to another constellation, the far gateway leaves the ring");
            b.tune(3);
            w.setBlockToAir(far, y, z);
            check(
                a.ring()
                    .size() == 1,
                "breaking a gateway takes it out of the list");
            // The Gate of Worlds (UEV): its ring spans dimensions.
            w.setBlock(x + 8, y, z, SorceryBlocks.astralGateway, 1, 3);
            placed.add(new int[] { x + 8, y, z });
            w.setBlock(x + 12, y, z, SorceryBlocks.astralGateway, 1, 3);
            placed.add(new int[] { x + 12, y, z });
            com.valier.magic.sorcery.machine.TileWorldGate g1 = (com.valier.magic.sorcery.machine.TileWorldGate) w
                .getTileEntity(x + 8, y, z),
                g2 = (com.valier.magic.sorcery.machine.TileWorldGate) w.getTileEntity(x + 12, y, z);
            g1.setOwner(owner);
            g2.setOwner(owner);
            g1.tune(7);
            g2.tune(7);
            com.valier.magic.sorcery.machine.WorldGateRegistry.of(w)
                .put(
                    -1,
                    10,
                    64,
                    10,
                    owner.getGameProfile()
                        .getId(),
                    7); // a gate of this owner in the Nether
            check(
                g1.linkedCount() == 3,
                "Gates of Worlds of one owner link across dimensions (" + g1.linkedCount()
                    + " in the ring, one in the Nether)");
            check(a.linkedCount() == 1, "and they are not in the Astral Gateways' ring");
            com.valier.magic.sorcery.machine.WorldGateRegistry.of(w)
                .remove(-1, 10, 64, 10);
            double full = g1.starlight.getMaxStarlight(); // 16,000: two trips
            g1.starlight.setStarlight(full);
            owner.setPosition(x + 8.5, y + 1, z + 0.5);
            check(g1.jump(owner) == 0 && Math.abs(owner.posX - (x + 12.5)) < 1e-6, "its owner steps to the next gate");
            check(
                Math.abs(
                    g1.starlight.getStarlight()
                        - (full - com.valier.magic.sorcery.machine.TileWorldGate.WORLD_JUMP_COST))
                    < 1e-6,
                "for 8,000 starlight (" + (int) (full - g1.starlight.getStarlight()) + ")");
        } finally {
            for (int[] p : placed) com.valier.magic.sorcery.machine.WorldGateRegistry.of(w)
                .remove(0, p[0], p[1], p[2]);
            for (int[] p : placed) w.setBlockToAir(p[0], p[1], p[2]);
            for (int[] p : placed) GatewayRegistry.of(w)
                .remove(p[0], p[1], p[2]);
        }
    }

    static TileAstralGateway gate(WorldServer w, int x, int y, int z, List<int[]> placed) {
        w.setBlock(x, y, z, SorceryBlocks.astralGateway);
        placed.add(new int[] { x, y, z });
        return (TileAstralGateway) w.getTileEntity(x, y, z);
    }
}
