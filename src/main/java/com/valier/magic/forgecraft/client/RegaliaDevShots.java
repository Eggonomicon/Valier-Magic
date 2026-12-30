package com.valier.magic.forgecraft.client;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.entity.EntityOtherPlayerMP;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.mojang.authlib.GameProfile;
import com.valier.magic.client.dev.DevClient;
import com.valier.magic.client.dev.DevShots;
import com.valier.magic.client.regalia.RegaliaFX;
import com.valier.magic.confluence.rite.Workings;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.forgecraft.ForgeAges;
import com.valier.magic.forgecraft.ForgedGear;
import com.valier.magic.forgecraft.ItemArmourCut;
import com.valier.magic.forgecraft.ItemLining;
import com.valier.magic.forgecraft.Regalia;

/** Regalia's dev-client screenshots (1.10; left out of the release jar): the 14 suits worn, their icons, their cues. */
final class RegaliaDevShots {

    private RegaliaDevShots() {}

    static final int[][] GROUPS = { { 0, 1, 2, 3, 4 }, { 5, 6, 7, 8, 9 }, { 10, 11, 12, 13 } };

    static String metal(int age) {
        String m = age == 0 ? "Bronze" : Workings.GT_MAT[age];
        return ForgedMaterials.known(m) ? m : "Steel";
    }

    static ItemStack armour(int piece, int age) {
        ItemStack s = ForgeDevShots.piece(piece, metal(age), "Steel", 2, 4, ItemLining.WOOL);
        if (s != null) ForgedGear.setCut(s, Regalia.FIRST + age);
        return s;
    }

    static ItemStack tool(int kind, int age) {
        String m = metal(age);
        ItemStack s = ForgedTools.make(kind, m, m, "Steel");
        if (s == null) s = ForgedTools.make(kind, "Steel", "Steel", "Steel");
        ForgedTools.tag(s)
            .setInteger(ForgedGear.CUT, Regalia.FIRST + age);
        return s;
    }

    static void add() {
        com.valier.magic.forgecraft.FlightPlayDevShots.add();
        DevClient.add(DevShots.gui("regalia-icons.png", Icons::new, 4));
        for (int g = 0; g < GROUPS.length; g++) {
            suits("regalia-" + (g + 1) + "-front.png", GROUPS[g], 90F, false, 3);
            suits("regalia-" + (g + 1) + "-back.png", GROUPS[g], -90F, false, 0);
            suits("regalia-" + (g + 1) + "-side.png", GROUPS[g], 20F, true, 1);
            suits("regalia-" + (g + 1) + "-cast.png", GROUPS[g], 90F, false, 3 | 16);
        }
    }

    /** {@code held}: the tool kind in hand; +16: each plays the effect of its cast. */
    static void suits(String file, int[] ages, float yaw, boolean walk, int held) {
        DevClient.add(new DevClient.Shot() {

            final List<EntityOtherPlayerMP> players = new ArrayList<>();

            @Override
            public String file() {
                return file;
            }

            @Override
            public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
                w.setWorldTime(6000);
                for (int dz = -7; dz <= 7; dz++)
                    for (int dy = 0; dy < 4; dy++) w.setBlock(x + 9, y + dy, z + dz, Blocks.stonebrick);
            }

            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                if (t == 4 && players.isEmpty()) for (int i = 0; i < ages.length; i++) {
                    EntityOtherPlayerMP p = new EntityOtherPlayerMP(
                        mc.theWorld,
                        new GameProfile(
                            UUID.nameUUIDFromBytes(("regalia" + i).getBytes()),
                            ForgeAges.NAMES[ages[i]] + " " + ForgedGear.CUT_NAMES[Regalia.FIRST + ages[i]]));
                    p.setPosition(x + 4.5, y, z + 0.5 + (i - (ages.length - 1) / 2.0) * 1.45);
                    for (int tp = 0; tp < 4; tp++) p.inventory.armorInventory[3 - tp] = armour(tp, ages[i]);
                    p.inventory.mainInventory[0] = tool(held & 15, ages[i]);
                    mc.theWorld.addEntityToWorld(-7300 - i, p);
                    players.add(p);
                }
                for (int i = 0; i < players.size(); i++) {
                    EntityOtherPlayerMP p = players.get(i);
                    p.rotationYaw = p.prevRotationYaw = yaw;
                    p.renderYawOffset = p.prevRenderYawOffset = yaw;
                    p.rotationYawHead = p.prevRotationYawHead = yaw;
                    p.rotationPitch = p.prevRotationPitch = 0;
                    if (walk) {
                        p.limbSwing = 4.7f;
                        p.limbSwingAmount = p.prevLimbSwingAmount = 0.55f;
                    } else p.limbSwing = p.limbSwingAmount = p.prevLimbSwingAmount = 0;
                    if ((held & 16) != 0 && t % 12 == 0) RegaliaFX.receive(
                        -(ages[i] * 6 + 1),
                        p.getEntityId(),
                        mc.theWorld.provider.dimensionId,
                        p.getUniqueID()
                            .hashCode());
                }
                DevClient.camera(mc, x + 0.7, y + 1.05, z + 0.5, -90F, 0F);
                return t >= 66;
            }

            @Override
            public void after(Minecraft mc) {
                for (int i = 0; i < players.size(); i++) mc.theWorld.removeEntityFromWorld(-7300 - i);
                players.clear();
                DevClient.Shot.super.after(mc);
            }
        });
    }

    /** A row for each age: the card, the four pieces, pickaxe, axe, sword, and the three broken. */
    static final class Icons extends GuiScreen {

        private final RenderItem items = new RenderItem();

        @Override
        public void drawScreen(int mx, int my, float pt) {
            drawRect(0, 0, width, height, 0xFF3A3A44);
            RenderHelper.enableGUIStandardItemLighting();
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            float size = 1.05f;
            GL11.glPushMatrix();
            GL11.glScalef(size, size, 1);
            for (int age = 0; age < ForgeAges.AGES; age++) {
                List<ItemStack> row = new ArrayList<>();
                row.add(ItemArmourCut.of(Regalia.FIRST + age));
                for (int p = 0; p < 4; p++) row.add(armour(p, age));
                for (int broken = 0; broken < 2; broken++) for (int k : new int[] { 0, 1, 3 }) {
                    ItemStack t = tool(k, age);
                    if (broken == 1) ForgedTools.tag(t)
                        .setBoolean(ForgedTools.BROKEN, true);
                    row.add(t);
                }
                int cx = 8 + (age / 7) * 200, cy = 6 + (age % 7) * 30;
                for (int i = 0; i < row.size(); i++) if (row.get(i) != null) items
                    .renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), row.get(i), cx + i * 17, cy);
            }
            GL11.glPopMatrix();
            RenderHelper.disableStandardItemLighting();
        }
    }
}
