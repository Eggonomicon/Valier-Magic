package com.valier.magic.confluence.item;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.valier.magic.confluence.RingShape;

/**
 * The circle's heartstones, one per GT age (meta 0 LV ... 12 UXV): set in a Confluence Stone, it sets the highest rite
 * the circle runs, up to what its ring allows, and strengthens every rite below it by 1.6x a tier.
 */
public class ItemHeartstone extends ItemMeta {

    public static final String[] AGES = { "lv", "mv", "hv", "ev", "iv", "luv", "zpm", "uv", "uhv", "uev", "uiv", "umv",
        "uxv" };

    public ItemHeartstone() {
        super("heartstone", "heartstone_", AGES);
        setMaxStackSize(16);
    }

    /** The heartstone of GT age t (LV = 1). */
    public ItemStack ofTier(int t) {
        return stack(t - 1, 1);
    }

    public static int ringFor(int tier) {
        for (int r = 1; r <= RingShape.MAX_RING; r++) if (RingShape.MAX_TIER[r] >= tier) return r;
        return RingShape.MAX_RING;
    }

    @Override
    public EnumRarity getRarity(ItemStack s) {
        int t = s.getItemDamage() + 1;
        return t >= 9 ? EnumRarity.epic : t >= 5 ? EnumRarity.rare : t >= 3 ? EnumRarity.uncommon : EnumRarity.common;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        int t = s.getItemDamage() + 1;
        lines.add(
            StatCollector.translateToLocalFormatted(
                "valiermagic.confluence.heartstone.tip",
                StatCollector.translateToLocal("valiermagic.confluence.ring." + ringFor(t))));
    }
}
