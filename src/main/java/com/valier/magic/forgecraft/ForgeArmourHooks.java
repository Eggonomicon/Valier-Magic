package com.valier.magic.forgecraft;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.valier.magic.confluence.gear.ItemConfluencePlate;

/**
 * The Confluence Plate on forged armour's curve (1.7, the user's answers A and D): each Plate piece takes the curve's
 * figure for its core's age, 65% at LV up to 100% from UHV, and from HV needs the same brace as forged armour (NBT
 * {@code ValierBrace}, set at the Dawnstone Anvil); without it, 95% of the figure.
 */
public final class ForgeArmourHooks {

    private ForgeArmourHooks() {}

    public static final String PLATE_BRACE = "ValierBrace";

    public static int plateBrace(ItemStack s) {
        return s != null && s.hasTagCompound() ? s.getTagCompound()
            .getInteger(PLATE_BRACE) : 0;
    }

    public static void setPlateBrace(ItemStack s, int tier) {
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        s.getTagCompound()
            .setInteger(PLATE_BRACE, Math.max(0, Math.min(ForgeAges.BRACES, tier)));
    }

    /** A Plate piece's set figure: the curve at its age, 95% of it from HV without the brace. */
    public static double plateFigure(ItemStack s) {
        return ForgeAges.plateFigure(ItemConfluencePlate.age(s), plateBrace(s));
    }
}
