package com.valier.magic.embers.hybrid;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.valier.magic.embers.item.ItemSimple;
import com.valier.magic.socket.ISocketable;
import com.valier.magic.socket.SocketPower;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * A rune (RUNE family, both schools), cut from a GregTech plate at the Rune Scribe. Its damage value is its tier, from
 * the plate's material: steel LV (1), aluminium MV (2), stainless steel HV (3), titanium EV (4), tungstensteel IV (5).
 * One item per rune; drawn as an archaic circuit in the rune's colour.
 */
public class ItemRune extends ItemSimple implements ISocketable {

    private final String socketId;
    private final int colour;
    /** The highest rune tier with a plate at the Rune Scribe (later ages raise it). */
    public static int maxTier = 3;

    public ItemRune(String name, String socketId, int colour) {
        super(name, "archaic_circuit");
        this.socketId = socketId;
        this.colour = colour;
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(16);
    }

    @Override
    public String socketId(ItemStack stack) {
        return socketId;
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        return super.getItemStackDisplayName(s) + " (" + SocketPower.tierName(s.getItemDamage()) + ")";
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int t = 1; t <= maxTier; t++) list.add(new ItemStack(item, 1, t));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        return colour;
    }
}
