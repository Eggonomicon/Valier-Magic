package com.valier.magic.confluence.delving.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.WorldServer;

import com.valier.magic.client.dev.DevClient;
import com.valier.magic.client.dev.DevShots;
import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Research;
import com.valier.magic.confluence.delving.DelvingShape;
import com.valier.magic.confluence.delving.ItemDelvingWand;
import com.valier.magic.worldgen.OreHelper;

import gregtech.api.enums.Materials;

/**
 * The Delving Wand's dev-client screenshots (1.6; left out of the release jar): the outline and the label by the hotbar
 * on a GT copper vein seen through stone, a Large Tunnel, Stairs Down and a Mining Tunnel just chosen with the wheel;
 * the tooltip, the tier-up's NEI page and the codex entry.
 */
public final class DelvingDevShots {

    private DelvingDevShots() {}

    public static void add() {
        DevClient.add(new Scene("wiki-delving-1-vein.png", DelvingShape.VEIN, 3) {

            @Override
            void blocks(WorldServer w, int x, int y, int z) {
                wall(w, x, y, z);
                // a copper vein running back into the wall from its face, one ore showing
                int[][] vein = { { 0, 1, 0 }, { 1, 1, 0 }, { 2, 2, 1 }, { 3, 2, 1 }, { 3, 3, 2 }, { 2, 0, -1 },
                    { 3, 0, -2 }, { 4, 1, -2 }, { 1, 2, 1 } };
                for (int[] v : vein)
                    OreHelper.placeOre(w, x + 3 + v[0], y + v[1], z + v[2], Materials.Copper, false, false);
            }
        });
        DevClient.add(new Scene("wiki-delving-2-large-tunnel.png", DelvingShape.LARGE_TUNNEL, 3) {

            @Override
            void blocks(WorldServer w, int x, int y, int z) {
                wall(w, x, y, z);
            }
        });
        DevClient.add(new Scene("wiki-delving-3-stairs-down.png", DelvingShape.STAIRS_DOWN, 1) {

            @Override
            void blocks(WorldServer w, int x, int y, int z) {
                // a stone hill the player stands on; the stairs go down into it
                for (int dx = -2; dx <= 12; dx++) for (int dz = -4; dz <= 4; dz++)
                    for (int dy = 0; dy <= 9; dy++) w.setBlock(x + dx, y + dy, z + dz, Blocks.stone, 0, 3);
            }

            @Override
            int[] target(int x, int y, int z) {
                return new int[] { x + 2, y + 9, z };
            }

            @Override
            void aim(Minecraft mc, int x, int y, int z) {
                look(mc, x + 0.3, y + 11.9, z - 2.2, x + 2.5, y + 9.98, z + 0.5); // from above and to the side
            }
        });
        DevClient.add(new Scene("wiki-delving-4-mining-tunnel.png", DelvingShape.LARGE_TUNNEL, 2) {

            @Override
            void blocks(WorldServer w, int x, int y, int z) {
                wall(w, x, y, z);
                OreHelper.placeOre(w, x + 6, y, z + 1, Materials.Iron, false, false);
                OreHelper.placeOre(w, x + 6, y + 1, z + 2, Materials.Iron, false, false);
                OreHelper.placeOre(w, x + 7, y + 1, z + 2, Materials.Iron, false, false);
                OreHelper.placeOre(w, x + 9, y + 2, z - 1, Materials.Tin, false, false);
            }

            @Override
            int[] target(int x, int y, int z) {
                return new int[] { x + 3, y, z };
            }

            @Override
            boolean ready(Minecraft mc, int t, ItemStack held) {
                // the wheel turns once: Large Tunnel to Mining Tunnel, and the chosen shape flashes by the crosshair
                if (t == 70) DelvingClient.INSTANCE.step(held, 1);
                return t >= 84 && ItemDelvingWand.shape(held) == DelvingShape.MINING_TUNNEL;
            }
        });
        DevClient.add(DevShots.tooltip("wiki-item-delving_wand_3.png", () -> {
            ItemStack s = ItemDelvingWand.of(3);
            ItemDelvingWand.setShape(s, DelvingShape.VEIN);
            ItemDelvingWand.setCharge(s, 1840);
            return s;
        }));
        DevClient.add(new DevClient.Shot() {

            @Override
            public String file() {
                return "wiki-delving-6-nei-tier-up.png";
            }

            @Override
            public boolean needsScene() {
                return false;
            }

            @Override
            public boolean hideGui() {
                return false;
            }

            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                if (t == 2) DevClient.creativeTab(mc, com.valier.magic.confluence.ConfluenceContent.TAB);
                if (t == 6) {
                    try {
                        codechicken.nei.recipe.GuiCraftingRecipe.openRecipeGui("item", ItemDelvingWand.of(1));
                    } catch (Throwable e) {
                        DevClient.log("delving NEI page: " + e);
                    }
                }
                if (t == 8) DevClient.mouse(mc, 2, 2);
                return t >= 20;
            }
        });
        // the codex entry is registered in postInit, after these shots are added: look it up when the shot runs
        DevClient.add(new DevClient.Shot() {

            DevClient.Shot page;

            @Override
            public String file() {
                return "wiki-codex-page-confluence.delving_wand.png";
            }

            @Override
            public boolean needsScene() {
                return false;
            }

            @Override
            public boolean savesItself() {
                return true; // every spread, as DevShots.codexPage saves them
            }

            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                if (page == null) {
                    Research r = Codex.get("confluence.delving_wand");
                    if (r == null) {
                        DevClient.log("FAIL delving: no codex entry for the shot");
                        return true;
                    }
                    page = DevShots.codexPage(file(), r);
                }
                return page.client(mc, t, x, y, z);
            }

            @Override
            public void after(Minecraft mc) {
                if (page != null) page.after(mc);
                else DevClient.Shot.super.after(mc);
            }
        });
    }

    /** The camera's eyes at (ex, ey, ez), looking at (tx, ty, tz). */
    static void look(Minecraft mc, double ex, double ey, double ez, double tx, double ty, double tz) {
        double dx = tx - ex, dy = ty - ey, dz = tz - ez;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz)));
        // the client player's posY is its eyes: put them at ey whatever camera() takes eyeY to mean
        DevClient.camera(mc, ex, ey, ez, yaw, pitch);
        double off = mc.thePlayer.posY - ey;
        if (Math.abs(off) > 0.01) DevClient.camera(mc, ex, ey - off, ez, yaw, pitch);
    }

    /** A stone wall east of the player, 9 long, 5 high, 9 wide. */
    static void wall(WorldServer w, int x, int y, int z) {
        for (int dx = 3; dx <= 11; dx++) for (int dy = 0; dy <= 4; dy++)
            for (int dz = -4; dz <= 4; dz++) w.setBlock(x + dx, y + dy, z + dz, Blocks.stone, 0, 3);
    }

    /** The player at the scene with a wand of this shape and tier in the first slot, HUD on, aimed at a block. */
    abstract static class Scene implements DevClient.Shot {

        final String file;
        final DelvingShape shape;
        final int age;

        Scene(String file, DelvingShape shape, int age) {
            this.file = file;
            this.shape = shape;
            this.age = age;
        }

        @Override
        public String file() {
            return file;
        }

        @Override
        public boolean hideGui() {
            return false;
        }

        abstract void blocks(WorldServer w, int x, int y, int z);

        /** The block looked at: the wall's face at head height, 3 east of the player. */
        int[] target(int x, int y, int z) {
            return new int[] { x + 3, y + 1, z };
        }

        /** From a little up and to the side, so the outline shows in depth. */
        void aim(Minecraft mc, int x, int y, int z) {
            int[] at = target(x, y, z);
            look(mc, x + 0.5, y + 2.3, z - 1.2, at[0] + 0.02, at[1] + 0.5, at[2] + 0.5);
        }

        boolean ready(Minecraft mc, int t, ItemStack held) {
            return t >= 80;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
            w.setWorldTime(6000);
            blocks(w, x, y, z);
            ItemStack wand = ItemDelvingWand.of(age);
            ItemDelvingWand.setShape(wand, shape);
            ItemDelvingWand.setCharge(wand, ItemDelvingWand.capacity(wand) * 0.8);
            player.inventory.setInventorySlotContents(0, wand);
            player.inventory.currentItem = 0;
            player.inventoryContainer.detectAndSendChanges();
        }

        static boolean tintsLogged;

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            if (!tintsLogged) { // once, in game: every tier's alloy and the colour its head takes
                tintsLogged = true;
                StringBuilder tints = new StringBuilder("delving tints:");
                for (int a = 0; a < ItemDelvingWand.AGES; a++) tints.append(
                    String.format(
                        " %s %s #%06X",
                        ItemDelvingWand.ageName(a),
                        ItemDelvingWand.alloy(a),
                        ItemDelvingWand.tint(a)));
                DevClient.log(tints.toString());
            }
            mc.thePlayer.inventory.currentItem = 0;
            aim(mc, x, y, z);
            ItemStack held = mc.thePlayer.getHeldItem();
            int[] at = target(x, y, z);
            MovingObjectPosition m = mc.objectMouseOver;
            boolean aimed = m != null && m.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
                && m.blockX == at[0]
                && m.blockY == at[1]
                && m.blockZ == at[2];
            boolean wand = ItemDelvingWand.is(held);
            if (t % 40 == 0) DevClient.log(
                file + " t="
                    + t
                    + ": wand held "
                    + wand
                    + ", aimed "
                    + aimed
                    + (m == null ? "" : " (at " + m.blockX + "," + m.blockY + "," + m.blockZ + ")")
                    + ", outline "
                    + DelvingClient.lastCount
                    + " blocks, searches "
                    + DelvingClient.searches);
            return wand && aimed && DelvingClient.lastCount > 1 && ready(mc, t, held) || t >= 320;
        }
    }
}
