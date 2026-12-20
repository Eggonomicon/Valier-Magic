package com.valier.magic.fae.item;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import com.valier.magic.fae.FaeConfig;

/**
 * The Fairy Net: used on a wild fairy, it catches it as its item (an Heir or a Sprite, its genes kept), the same item a
 * Bower breeds and a Fairy Hollow frees. Wears a little each catch ({@code fae.netUses}). The catching is the fae's own
 * ({@code EntityWildFairy.interactFirst}); the net only has to be in hand.
 */
public class ItemFairyNet extends Item {

    public ItemFairyNet() {
        setUnlocalizedName("valiermagic.fairy_net");
        setTextureName("valiermagic:fairy/net");
        setMaxStackSize(1);
        setMaxDamage(Math.max(1, FaeConfig.netUses));
        setFull3D();
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack st, EntityPlayer p, List lines, boolean advanced) {
        lines.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("valiermagic.fairy.tip.net"));
    }
}
