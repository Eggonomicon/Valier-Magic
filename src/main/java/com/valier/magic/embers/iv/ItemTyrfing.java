package com.valier.magic.embers.iv;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.net.EmbersNet;
import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.socket.ISocketHost;

/**
 * Tyrfing (IV): a wicked Astralite blade that finds the gaps in armour. Against a creature wearing at least
 * {@code tyrfingArmour} armour points its hit pierces: the armour takes nothing off it and it does
 * {@code tyrfingPerArmour} more per armour point (at most x{@code tyrfingMax}), for {@code tyrfingEmber} ember from
 * your
 * Mantle Jars. Lightly armoured creatures and players take a plain hit. A socket host of IV's tier (5).
 */
public class ItemTyrfing extends ItemSword implements ISocketHost {

    /** Self-tests: piercing hits. */
    public static int pierced;

    public ItemTyrfing(ToolMaterial m) {
        super(m);
        setUnlocalizedName("valiermagic.tyrfing");
        setTextureName("valiermagic:embers/tyrfing");
    }

    /** The damage multiplier against {@code armour} points (1 below the threshold). */
    public static double multiplier(int armour) {
        if (armour < IvConfig.tyrfingArmour) return 1;
        return Math.min(IvConfig.tyrfingMax, 1 + IvConfig.tyrfingPerArmour * armour);
    }

    /**
     * The hit's new damage (server, from {@link IvEvents}, before armour counts): a player's own melee hit with Tyrfing
     * in hand on a well-armoured creature pierces if the jars have the ember: it grows by {@link #multiplier} and by
     * what the creature's armour will take off (a creature's armour keeps (25 - armour) / 25 of a hit), so the armour
     * takes nothing. Anything else is returned unchanged.
     */
    public static float pierce(EntityPlayer p, EntityLivingBase target, DamageSource src, float amount) {
        if (p == null || target == null || target instanceof EntityPlayer || amount <= 0) return amount;
        if (!(src instanceof EntityDamageSource) || src.getEntity() != p || !"player".equals(src.damageType))
            return amount;
        ItemStack held = p.getCurrentEquippedItem();
        if (held == null || !(held.getItem() instanceof ItemTyrfing)) return amount;
        int armour = target.getTotalArmorValue();
        double m = multiplier(armour);
        if (m <= 1 || !EmberItems.take(p, IvConfig.tyrfingEmber, false)) return amount;
        pierced++;
        EmbersNet.fx(target.worldObj, 1, target.posX, target.posY + target.height * 0.6, target.posZ);
        return (float) (amount * m * 25.0 / (25 - Math.min(24, armour)));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        lines.add(
            StatCollector.translateToLocalFormatted(
                "valiermagic.embers.iv.tyrfing.tip",
                IvConfig.tyrfingArmour,
                String.format("%.1f", IvConfig.tyrfingMax),
                Math.round(IvConfig.tyrfingEmber)));
    }

    @Override
    public boolean getIsRepairable(ItemStack tool, ItemStack material) {
        return IvContent.isAstralitePlate(material);
    }

    /** A socket host of IV's tier (5). */
    @Override
    public int hostTier(ItemStack stack) {
        return 5;
    }
}
