package com.valier.magic.embers.hybrid;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.valier.magic.embers.item.ItemSimple;
import com.valier.magic.socket.SocketPower;

/**
 * Socket Frame: raises one socket of a host to the frame's GregTech tier (its damage value) at the Socketing Table.
 * Batch 1 makes the LV frame ("Fitted"); later ages add their own, each from that age's GT parts.
 */
public class ItemSocketFrame extends ItemSimple {

    /** Tiers with a recipe so far. */
    public static final java.util.SortedSet<Integer> CRAFTED = new java.util.TreeSet<>(
        java.util.Arrays.asList(1, 2, 3));

    public ItemSocketFrame() {
        super("socket_frame", "aspectus_dawnstone");
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(16);
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        return super.getItemStackDisplayName(s) + " (" + SocketPower.tierName(s.getItemDamage()) + ")";
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int t : CRAFTED) list.add(new ItemStack(item, 1, t));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, net.minecraft.entity.player.EntityPlayer p, List lines, boolean adv) {
        lines.add(
            net.minecraft.util.StatCollector.translateToLocalFormatted(
                "valiermagic.embers.socket_frame.tip",
                SocketPower.tierName(s.getItemDamage())));
    }
}
