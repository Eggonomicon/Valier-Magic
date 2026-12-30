package com.valier.magic.forgecraft.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

import com.valier.magic.client.dev.DevClient;
import com.valier.magic.client.dev.DevShots;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.athanor.AthanorShape;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.forgecraft.ForgeAges;
import com.valier.magic.forgecraft.ForgeContent;
import com.valier.magic.forgecraft.ForgedGear;
import com.valier.magic.forgecraft.ItemBrace;
import com.valier.magic.forgecraft.ItemForgedAmmo;
import com.valier.magic.forgecraft.ItemLining;
import com.valier.magic.forgecraft.Mastery;

/**
 * Forgecraft's dev-client screenshots (1.7; left out of the release jar): forged armour worn by mobs in four metals
 * (the worn tint and brass trims), a shield and a bow in hand, the Grand Forge built with its hatches, tooltips, the
 * Forgecraft creative tab. (A brace's NEI page needs the GTNH core mod's frame recipes, which the dev client lacks.)
 */
public final class ForgeDevShots {

    private ForgeDevShots() {}

    public static ItemStack piece(int p, String face, String other, int grade, int brace, int lining) {
        ItemStack f = ToolParts.make(ForgedGear.faceKind(p), face);
        f.getTagCompound()
            .setInteger(ToolParts.GRADE, grade);
        ItemStack s;
        if (ForgedGear.isArmourPiece(p)) {
            s = ForgedGear.armour(f, ItemLining.of(lining), ToolParts.make(ToolParts.FITTINGS, other));
            if (s != null && brace > 0) ForgedGear.tag(s)
                .setInteger(ForgedGear.BRACE, brace);
        } else s = ForgedGear.sample(p, face, other);
        return s;
    }

    /**
     * 1.7.1: the four colourways of the cut screenshots (crimson and gold, navy and copper, black and silver, moss and
     * bronze; the copper is Dawnstone, as copper has no forged fittings): {plating, fittings, lining, dye (or -1)}.
     */
    static final Object[][] OUTFITS = { { "Steel", "Gold", ItemLining.WOOL, 0x8E1C26 },
        { "Steel", "Dawnstone", ItemLining.WOOL, 0x1E2B4F }, { "Iron", "Silver", ItemLining.WOOL, 0x1C1A1E },
        { "Iron", "Bronze", ItemLining.WOOL, 0x4B5B2C } };

    static ItemStack outfit(int type, Object[] o, int cut) {
        boolean known = com.valier.magic.embers.forged.ForgedMaterials.known((String) o[1]);
        if (!known) DevClient.log("armour171: no forged fittings of " + o[1] + ", Bronze instead");
        String fit = known ? (String) o[1] : "Bronze";
        ItemStack s = piece(type, (String) o[0], fit, 2, 4, (Integer) o[2]);
        if (s == null) return null;
        ForgedGear.setCut(s, cut);
        if ((Integer) o[3] >= 0) ForgedGear.setCloth(s, (Integer) o[3]);
        if (o.length > 4) { // a plate and a trim dye (vanilla dye indexes, or -1)
            int[] dc = net.minecraft.item.ItemDye.field_150922_c;
            if ((Integer) o[4] >= 0) com.valier.magic.forgecraft.ArmourLook
                .setDye(s, com.valier.magic.forgecraft.ArmourLook.DYE_BASE, dc[(Integer) o[4]]);
            if ((Integer) o[5] >= 0) com.valier.magic.forgecraft.ArmourLook
                .setDye(s, com.valier.magic.forgecraft.ArmourLook.DYE_TRIM, dc[(Integer) o[5]]);
        }
        return s;
    }

    /**
     * 1.7.1: dye combinations, {plating, fittings, lining, cloth dye, plate dye, trim dye} (dye indexes: 0 black, 1
     * red,
     * 2 green, 3 brown, 4 blue, 5 purple, 6 cyan, 7 light grey, 11 yellow, 12 light blue, 14 orange, 15 white).
     */
    static final Object[][] DYE_OUTFITS = {
        { "Steel", "Gold", ItemLining.WOOL, net.minecraft.item.ItemDye.field_150922_c[15], 4, 11 },
        { "Steel", "Gold", ItemLining.WOOL, net.minecraft.item.ItemDye.field_150922_c[0], 1, 0 },
        { "Steel", "Gold", ItemLining.WOOL, net.minecraft.item.ItemDye.field_150922_c[3], 2, 14 },
        { "Steel", "Gold", ItemLining.WOOL, net.minecraft.item.ItemDye.field_150922_c[5], 7, 1 },
        { "Steel", "Gold", ItemLining.WOOL, net.minecraft.item.ItemDye.field_150922_c[6], 0, 12 } };

    /** 1.7.1: one set per lining (steel plate, gold fittings, the lining's own colour and pattern). */
    static final Object[][] LINING_OUTFITS = new Object[ItemLining.TYPES][];

    static {
        for (int i = 0; i < ItemLining.TYPES; i++) LINING_OUTFITS[i] = new Object[] { "Steel", "Gold", i, -1 };
    }

    /**
     * 1.7.1: every cut on four players (client-side stand-ins in the Steve skin), front, side, back and walking, and
     * the
     * Knight and Robed cuts in each lining, for the user's look at the models before the final art.
     */
    static void armour171() {
        String[] views = { "1-front", "2-side", "3-back", "4-walking" };
        float[] yaws = { 90F, 0F, -90F, 55F };
        for (int c = 0; c < ForgedGear.CUTS; c++) for (int v = 0; v < views.length; v++) armourShot(
            "armour171-" + ForgedGear.CUT_NAMES[c] + "-" + views[v] + ".png",
            OUTFITS,
            c,
            yaws[v],
            v == 3,
            1.7,
            0.9);
        for (int c : new int[] { ForgedGear.CUT_KNIGHT, ForgedGear.CUT_ROBED }) armourShot(
            "armour171-linings-" + ForgedGear.CUT_NAMES[c] + ".png",
            LINING_OUTFITS,
            c,
            90F,
            false,
            1.25,
            -0.9);
        for (int c = 0; c < ForgedGear.CUTS; c++)
            armourShot("armour171-dyes-" + ForgedGear.CUT_NAMES[c] + ".png", DYE_OUTFITS, c, 90F, false, 1.4, -0.2);
    }

    /** Players in a row facing {@code yaw}, each dressed in one outfit of the cut; the camera {@code camX} east. */
    static void armourShot(String file, Object[][] outfits, int cut, float yaw, boolean walk, double spacing,
        double camX) {
        DevClient.add(new DevClient.Shot() {

            final java.util.List<net.minecraft.client.entity.EntityOtherPlayerMP> players = new java.util.ArrayList<>();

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
                if (t == 4 && players.isEmpty()) for (int i = 0; i < outfits.length; i++) {
                    net.minecraft.client.entity.EntityOtherPlayerMP p = new net.minecraft.client.entity.EntityOtherPlayerMP(
                        mc.theWorld,
                        new com.mojang.authlib.GameProfile(
                            java.util.UUID.nameUUIDFromBytes(("armour171" + i).getBytes()),
                            (String) outfits[i][0]));
                    p.setPosition(x + 4.5, y, z + 0.5 + (i - (outfits.length - 1) / 2.0) * spacing);
                    for (int tp = 0; tp < 4; tp++) p.inventory.armorInventory[3 - tp] = outfit(tp, outfits[i], cut);
                    mc.theWorld.addEntityToWorld(-7100 - i, p);
                    players.add(p);
                }
                for (net.minecraft.client.entity.EntityOtherPlayerMP p : players) {
                    p.rotationYaw = p.prevRotationYaw = yaw;
                    p.renderYawOffset = p.prevRenderYawOffset = yaw;
                    p.rotationYawHead = p.prevRotationYawHead = yaw;
                    p.rotationPitch = p.prevRotationPitch = 0;
                    if (walk) { // mid-stride
                        p.limbSwing = 4.7f; // the stride's widest point, at a walk
                        p.limbSwingAmount = p.prevLimbSwingAmount = 0.55f;
                    } else p.limbSwing = p.limbSwingAmount = p.prevLimbSwingAmount = 0;
                }
                DevClient.camera(mc, x + camX, y + 1.05, z + 0.5, -90F, 0F);
                return t >= 70;
            }

            @Override
            public void after(Minecraft mc) {
                if (file.endsWith("-1-front.png")) { // the passes and box draws each piece took
                    StringBuilder b = new StringBuilder();
                    for (int slot = 0; slot < 4; slot++) {
                        int[] dc = ForgeArmourModels.drawCount(cut, slot);
                        b.append(slot == 0 ? "" : ", ")
                            .append(dc == null ? "-" : dc[0] + " passes " + dc[1] + " draws");
                    }
                    DevClient.log("armour171 " + ForgedGear.CUT_NAMES[cut] + " per piece: " + b);
                }
                for (int i = 0; i < players.size(); i++) mc.theWorld.removeEntityFromWorld(-7100 - i);
                players.clear();
                DevClient.Shot.super.after(mc);
            }
        });
    }

    static void dress(EntityLiving e, String metal, String fittings, int lining) {
        for (int t = 0; t < 4; t++) e.setCurrentItemOrArmor(4 - t, piece(t, metal, fittings, 2, 4, lining));
        e.func_110163_bv(); // stays
        e.getEntityAttribute(SharedMonsterAttributes.movementSpeed)
            .setBaseValue(0);
    }

    public static void add() {
        RegaliaDevShots.add();
        armour171();
        DevClient.add(new DevClient.Shot() {

            @Override
            public String file() {
                return "wiki-forge-1-armour.png";
            }

            @Override
            public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
                w.setWorldTime(6000);
                for (int dz = -5; dz <= 5; dz++)
                    for (int dy = 0; dy < 4; dy++) w.setBlock(x + 9, y + dy, z + dz, Blocks.stonebrick);
                String[][] sets = { { "Bronze", "Bronze", "0" }, { "Steel", "Brass", "2" },
                    { "Titanium", "Steel", "3" }, { "Gold", "Silver", "6" } };
                for (int i = 0; i < sets.length; i++) {
                    EntityZombie zb = new EntityZombie(w);
                    zb.setLocationAndAngles(x + 6.5, y, z - 3.5 + 2.4 * i, 90F, 0F);
                    zb.rotationYawHead = 90F;
                    dress(zb, sets[i][0], sets[i][1], Integer.parseInt(sets[i][2]));
                    if (i == 1) zb.setCurrentItemOrArmor(0, ForgedGear.sample(ForgedGear.SHIELD, "Steel", "Steel"));
                    if (i == 2) zb.setCurrentItemOrArmor(
                        0,
                        ForgedTools.make(ToolParts.HEAD_FELLING, "Titanium", "Steel", "Steel"));
                    w.spawnEntityInWorld(zb);
                }
                EntitySkeleton sk = new EntitySkeleton(w);
                sk.setLocationAndAngles(x + 4.5, y, z + 4.5, 120F, 0F);
                dress(sk, "StainlessSteel", "Steel", 0);
                sk.setCurrentItemOrArmor(0, ForgedGear.sample(ForgedGear.BOW, "StainlessSteel", "Steel"));
                w.spawnEntityInWorld(sk);
            }

            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                DevClient.camera(mc, x + 0.5, y + 1.9, z + 0.5, -90F, 10F);
                return t >= 80;
            }
        });
        DevClient.add(new DevClient.Shot() {

            @Override
            public String file() {
                return "wiki-forge-2-grand-forge.png";
            }

            @Override
            public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
                w.setWorldTime(6000);
                int cx = x + 4, cz = z;
                // facing west (4): the forge lies east of its controller, which looks at the camera
                w.setBlock(cx, y, cz, ForgeContent.forgeController, 4, 3);
                int n = 0;
                for (AthanorShape.Cell c : AthanorShape.cells(false)) {
                    int[] o = AthanorShape.offset(c, 4);
                    int bx = cx + o[0], by = y + o[1], bz = cz + o[2];
                    if (c.part == AthanorShape.Part.AIR) w.setBlock(bx, by, bz, ForgeContent.forgeCore, 2, 3);
                    else if (c.u == 0 && c.b == 0 && n < 2)
                        w.setBlock(bx, by, bz, AthanorContent.hatch, new int[] { 0, 1 }[n++], 3);
                    else if (c.u == 1 && c.b == 0 && c.r == 1) w.setBlock(bx, by, bz, AthanorContent.hatch, 4, 3);
                    else w.setBlock(bx, by, bz, ForgeContent.forgeCasing, 0, 3);
                }
            }

            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                DevClient.camera(mc, x + 0.5, y + 2.6, z - 2.5, -60F, 22F);
                return t >= 60;
            }
        });
        DevClient.add(DevShots.tooltip("wiki-item-forged_chestplate.png", () -> {
            ItemStack s = piece(ForgedGear.CHEST, "StainlessSteel", "Steel", 2, ForgeAges.BRACE_HV, ItemLining.BIO);
            Mastery.add(s, 140);
            return s;
        }));
        DevClient.add(
            DevShots.tooltip("wiki-item-forged_shield.png", () -> piece(ForgedGear.SHIELD, "Steel", "Steel", 1, 0, 0)));
        DevClient.add(
            DevShots.tooltip("wiki-item-forged_bow.png", () -> piece(ForgedGear.BOW, "Aluminium", "Steel", 0, 0, 0)));
        DevClient.add(DevShots.tooltip("wiki-item-forged_crossbow.png", () -> {
            ItemStack s = piece(ForgedGear.CROSSBOW, "StainlessSteel", "Steel", 0, 0, 0);
            if (s != null) ForgedGear.tag(s)
                .setTag(
                    ForgedGear.LOADED,
                    ItemForgedAmmo.of(ItemForgedAmmo.BOLT, "Steel", 1)
                        .writeToNBT(new net.minecraft.nbt.NBTTagCompound()));
            return s;
        }));
        DevClient.add(
            DevShots.tooltip(
                "wiki-item-forged_felling_axe.png",
                () -> ForgedTools.make(ToolParts.HEAD_FELLING, "Steel", "Steel", "Steel")));
        DevClient.add(DevShots.tooltip("wiki-item-armour_brace.png", () -> ItemBrace.of(ForgeAges.BRACE_UHV)));
        DevClient.add(new DevClient.Shot() {

            @Override
            public String file() {
                return "wiki-forge-3-creative-tab.png";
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
                if (t == 2) DevClient.creativeTab(mc, ForgeContent.TAB);
                if (t == 6) DevClient.mouse(mc, 2, 2);
                return t >= 20;
            }
        });
    }
}
