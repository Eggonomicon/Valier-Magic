package com.valier.magic.embers.confluence.client;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.confluence.ConfluenceTier;

/**
 * The Confluence dev-client screenshot: the Astral Forge and the Celestial Socketing Altar on a brick floor. Dev client
 * only: the release jar leaves this class out.
 */
public final class ConfluenceDevShots {

    private ConfluenceDevShots() {}

    public static void add() {
        com.valier.magic.client.dev.DevClient.add(new com.valier.magic.client.dev.DevClient.Shot() {

            @Override
            public String file() {
                return "embers-ev-2-confluence.png";
            }

            @Override
            public void build(net.minecraft.world.WorldServer w, net.minecraft.entity.player.EntityPlayerMP p, int x,
                int y, int z) {
                w.setWorldTime(6000);
                for (int dx = -4; dx <= 4; dx++) for (int dz = -2; dz <= 4; dz++) w.setBlock(
                    x + dx,
                    y - 1,
                    z + dz,
                    (dx + dz & 1) == 0 ? Content.archaicBricks : Content.caminiteBricks,
                    0,
                    3);
                w.setBlock(x - 1, y, z + 2, ConfluenceTier.astralForge, 0, 3);
                com.valier.magic.embers.confluence.BlockAstralForge.placeEdges(w, x - 1, y, z + 2);
                w.setBlock(x + 3, y, z + 1, ConfluenceTier.celestialAltar, 0, 3);
                w.setBlock(x + 3, y, z + 3, Content.socketingTable, 0, 3);
            }

            @Override
            public boolean client(net.minecraft.client.Minecraft mc, int t, int x, int y, int z) {
                com.valier.magic.client.dev.DevClient.camera(mc, x + 1.0, y + 3.0, z - 3.5, 0F, 28F);
                return t >= 120 && mc.theWorld.getBlock(x - 1, y, z + 2) == ConfluenceTier.astralForge || t >= 300;
            }
        });
    }
}
