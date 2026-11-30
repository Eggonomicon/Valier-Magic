package com.valier.magic.confluence.client;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

import com.valier.magic.client.dev.DevClient;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.RingShape;
import com.valier.magic.confluence.item.ItemHeartstone;
import com.valier.magic.confluence.tile.TileConfluenceStone;
import com.valier.magic.confluence.tile.TilePlinth;
import com.valier.magic.embers.Content;

/**
 * Confluence Circles' dev-client screenshots (dev builds only): ring I with the Fusion sigil and its heartstone, and a
 * Grand Ring with foci on its plinths and a hatch, at night.
 */
public final class ConfluenceDevShots {

    private ConfluenceDevShots() {}

    public static void add() {
        DevClient.add(new Ring("confluence-1-ring1.png", 1, 1, 5, 5, 42f));
        DevClient.add(new Ring("confluence-2-grand-ring.png", 5, 9, 13, 21, 58f));
    }

    static final class Ring implements DevClient.Shot {

        final String file;
        final int ring, tier, back, up;
        final float pitch;

        Ring(String file, int ring, int tier, int back, int up, float pitch) {
            this.file = file;
            this.ring = ring;
            this.tier = tier;
            this.back = back;
            this.up = up;
            this.pitch = pitch;
        }

        @Override
        public String file() {
            return file;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(6000); // daylight, so the inlays read
            int r = RingShape.RADIUS[ring] + 2;
            for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++)
                w.setBlock(x + dx, y - 1, z + dz, (dx + dz & 1) == 0 ? Content.archaicBricks : Content.ashenTile, 0, 3);
            Block star = ConfluenceContent.starInlay();
            ItemStack[] foci = { new ItemStack(Content.crystalEmber), new ItemStack(ConfluenceContent.crystal),
                new ItemStack(ConfluenceContent.focus, 1, 1), new ItemStack(ConfluenceContent.wardFocus) };
            int k = 0;
            for (RingShape.Cell c : RingShape.upTo(ring)) {
                int bx = x + c.dx, bz = z + c.dz;
                switch (c.kind) {
                    case EMBER:
                        w.setBlock(bx, y, bz, ConfluenceContent.emberInlay, c.grade() - 1, 3);
                        break;
                    case STAR:
                        if (star != null) w.setBlock(bx, y, bz, star, c.grade() - 1, 3);
                        break;
                    case PLINTH:
                        w.setBlock(bx, y, bz, ConfluenceContent.plinth, 0, 3);
                        if (w.getTileEntity(bx, y, bz) instanceof TilePlinth pl)
                            pl.setItem(foci[k++ % foci.length].copy());
                        break;
                    default:
                        w.setBlock(bx, y, bz, ConfluenceContent.joint, c.jointMeta(), 3);
                }
            }
            w.setBlock(x, y, z, ConfluenceContent.stone, 0, 3);
            if (w.getTileEntity(x, y, z) instanceof TileConfluenceStone s) {
                s.placedBy(p);
                s.setHeart(((ItemHeartstone) ConfluenceContent.heartstone).ofTier(tier));
                s.setCentre(new ItemStack(ConfluenceContent.sigil, 1, 0));
                s.checkRing();
            }
            if (ring >= 2) w.setBlock(x, y - 1, z, ConfluenceContent.hatch, 0, 3);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + up, z - back + 0.5, 0F, pitch);
            return t >= 120 && mc.theWorld.getBlock(x, y, z) == ConfluenceContent.stone;
        }
    }
}
