package com.valier.magic.embers.ev;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.item.ItemSimple;

/**
 * Ember Crystal Cluster (EV, from the Exchange Tablet): the seed an Ember Injector grows Ember Crystals from. Each
 * crystal grown wears it by one; after {@code clusterUses} it is spent. Can't be repaired.
 */
public class ItemCrystalCluster extends ItemSimple {

    public ItemCrystalCluster() {
        super("ember_crystal_cluster");
        setMaxStackSize(1);
        setMaxDamage(EvConfig.clusterUses);
        setNoRepair();
    }

    /** Crystals it can still grow. */
    public static int usesLeft(ItemStack s) {
        return Math.max(0, s.getMaxDamage() - s.getItemDamage());
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        lines.add(StatCollector.translateToLocalFormatted("valiermagic.embers.ev.cluster.tip", usesLeft(s)));
    }
}
