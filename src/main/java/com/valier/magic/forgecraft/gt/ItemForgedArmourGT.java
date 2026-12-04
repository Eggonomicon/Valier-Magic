package com.valier.magic.forgecraft.gt;

import net.minecraft.item.ItemStack;

import com.valier.magic.forgecraft.ItemForgedArmour;

import gregtech.api.hazards.Hazard;
import gregtech.api.hazards.IHazardProtector;

/**
 * Forged armour with GregTech: a piece whose lining is sealed answers GT's hazard check for that one hazard. GT asks
 * all
 * four armour slots ({@code HazardProtection.isWearingFullHazmatAgainst}), so a set is sealed only when every piece is.
 * Nothing is mixed into GT.
 */
public class ItemForgedArmourGT extends ItemForgedArmour implements IHazardProtector {

    public ItemForgedArmourGT(int type) {
        super(type);
    }

    @Override
    public boolean protectsAgainst(ItemStack s, Hazard hazard) {
        String h = sealedHazard(s);
        return h != null && hazard != null && h.equals(hazard.name());
    }
}
