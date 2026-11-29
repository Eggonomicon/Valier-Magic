package com.valier.magic.embers.umv;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.EnumHelper;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Spacetime armour (UMV): helm, coat, greaves and boots of SpaceTime Astralite over Void Ember Cells. Each piece is a
 * socket host of UMV's tier (12), so it opens the most sockets a host can have; worn as the full set with one
 * Spacetime set awake in each piece (Hindsight, Foresight, Interval, Continuum), the four wake a fifth bonus,
 * Worldline ({@link UmvEffects.Worldline}). Its own protection is diamond's: what it gives is its sockets.
 */
public class ItemSpacetimeArmor extends ItemArmor implements com.valier.magic.socket.ISocketHost {

    /** Durability factor 66 (diamond 33); protection 3/8/6/3, diamond's; enchantability 25. */
    public static final ArmorMaterial MATERIAL = EnumHelper
        .addArmorMaterial("VALIERMAGIC_SPACETIME", 66, new int[] { 3, 8, 6, 3 }, 25);
    /** The piece names by armour type (0 helm ... 3 boots). */
    public static final String[] NAMES = { "spacetime_helm", "spacetime_coat", "spacetime_greaves", "spacetime_boots" };

    public ItemSpacetimeArmor(int type) {
        super(MATERIAL, 0, type);
        setUnlocalizedName("valiermagic." + NAMES[type]);
        setTextureName("valiermagic:embers/" + NAMES[type]);
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return "valiermagic:textures/models/armor/embers/spacetime_layer_" + (slot == 2 ? 2 : 1) + ".png";
    }

    /** Repaired in an anvil with SpaceTime Astralite plates (when the Werkstoff is in the pack). */
    @Override
    public boolean getIsRepairable(ItemStack armour, ItemStack material) {
        if (material == null) return false;
        for (int id : OreDictionary.getOreIDs(material))
            if ("plateSpaceTimeAstralite".equals(OreDictionary.getOreName(id))) return true;
        return false;
    }

    /** Is the player wearing all four pieces? */
    public static boolean fullSet(EntityPlayer p) {
        for (ItemStack s : p.inventory.armorInventory)
            if (s == null || !(s.getItem() instanceof ItemSpacetimeArmor)) return false;
        return true;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        lines.add(StatCollector.translateToLocal("valiermagic.embers.umv.armour.tip"));
        lines.add(
            StatCollector.translateToLocalFormatted(
                p != null && UmvEffects.Worldline.active(p) ? "valiermagic.embers.umv.armour.worldline.on"
                    : "valiermagic.embers.umv.armour.worldline",
                Math.round(UmvConfig.worldlineCut * 100),
                UmvConfig.worldlineRegen + 1));
    }

    /** Each piece is a socket host of UMV's tier (12). */
    @Override
    public int hostTier(ItemStack stack) {
        return UmvContent.TIER;
    }
}
