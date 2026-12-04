package com.valier.magic.forgecraft.client;

import net.minecraft.client.model.ModelBiped;
import net.minecraft.item.ItemStack;

import com.valier.magic.forgecraft.ForgedGear;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The forged-armour models by cut and slot (1.7.1), built the first time a cut is drawn, and their tints set from the
 * piece just before each draw (ArmourLook.tints): metal from the plating, cloth from the lining, trim from the
 * fittings,
 * each unless dyed; detail and glow untinted.
 */
@SideOnly(Side.CLIENT)
public final class ForgeArmourModels {

    private ForgeArmourModels() {}

    private static final ForgeArmourModel[][] MODELS = new ForgeArmourModel[ForgedGear.CUTS][];
    private static final boolean[] FAILED = new boolean[ForgedGear.CUTS];

    /** The model for this piece (its cut and slot), tinted for it; null to fall back to vanilla's. */
    public static ModelBiped get(ItemStack s, int slot) {
        int cut = ForgedGear.cut(s);
        if (FAILED[cut]) return null;
        ForgeArmourModel[] m = MODELS[cut];
        if (m == null) {
            m = ForgeArmourModel.load(ForgedGear.CUT_NAMES[cut]);
            if (m == null) {
                FAILED[cut] = true;
                return null;
            }
            MODELS[cut] = m;
        }
        ForgeArmourModel model = m[Math.max(0, Math.min(3, slot))];
        tint(model.colours, s);
        model.clothSheet = clothSheet(cut, model.sheet, ForgedGear.lining(s));
        return model;
    }

    /** Each cut's cloth sheet per lining, when the art has one (looked up once), else null. */
    private static final net.minecraft.util.ResourceLocation[][] CLOTH = new net.minecraft.util.ResourceLocation[ForgedGear.CUTS][];
    private static final net.minecraft.util.ResourceLocation NONE = new net.minecraft.util.ResourceLocation(
        "valiermagic",
        "none");

    /**
     * The lining's cloth pattern sheet for a cut ({@code <sheet>_cloth_<lining>.png}), or null to use the plain one.
     */
    static net.minecraft.util.ResourceLocation clothSheet(int cut, String sheet, int lining) {
        if (lining < 0 || lining >= com.valier.magic.forgecraft.ItemLining.TYPES) return null;
        if (CLOTH[cut] == null)
            CLOTH[cut] = new net.minecraft.util.ResourceLocation[com.valier.magic.forgecraft.ItemLining.TYPES];
        net.minecraft.util.ResourceLocation r = CLOTH[cut][lining];
        if (r == null) {
            r = new net.minecraft.util.ResourceLocation(
                "valiermagic",
                "textures/models/armor/forgecraft/" + sheet
                    + "_cloth_"
                    + com.valier.magic.forgecraft.ItemLining.NAMES[lining]
                    + ".png");
            try {
                net.minecraft.client.Minecraft.getMinecraft()
                    .getResourceManager()
                    .getResource(r);
            } catch (Exception e) {
                r = NONE; // no pattern sheet for this lining: the plain cloth sheet
            }
            CLOTH[cut][lining] = r;
        }
        return r == NONE ? null : r;
    }

    /** The layer tints for a piece: metal, cloth, trim, detail, glow (its dyes, else its metals and lining). */
    public static void tint(int[] out, ItemStack s) {
        com.valier.magic.forgecraft.ArmourLook.tints(s, out);
    }

    /** Self-check (dev client): {passes, box draws} for a cut's slot as last drawn, or null. */
    public static int[] drawCount(int cut, int slot) {
        ForgeArmourModel[] m = MODELS[cut];
        return m == null ? null : new int[] { m[slot].passes, m[slot].draws };
    }

    /** Self-check: the boxes each cut's slots hold (loading them if needed); null if the cut won't load. */
    public static int[] boxes(int cut) {
        if (MODELS[cut] == null && !FAILED[cut]) MODELS[cut] = ForgeArmourModel.load(ForgedGear.CUT_NAMES[cut]);
        if (MODELS[cut] == null) return null;
        int[] n = new int[4];
        for (int i = 0; i < 4; i++) n[i] = MODELS[cut][i].boxes;
        return n;
    }
}
