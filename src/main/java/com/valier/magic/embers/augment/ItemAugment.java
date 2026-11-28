package com.valier.magic.embers.augment;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.valier.magic.embers.item.ItemSimple;
import com.valier.magic.socket.ISocketable;
import com.valier.magic.socket.SocketPower;

/**
 * An Embers augment, socketed into a heat-bearing tool, weapon or armour piece. The damage value is its GregTech tier:
 * made at Steam (0) by hand, raised a tier at a time in a GregTech assembler at the next voltage. Its grade grows with
 * the host's use (NBT, see {@code SocketHosts}).
 */
public class ItemAugment extends ItemSimple implements ISocketable {

    /** Tiers shown in the creative tab and NEI: the ones with a recipe so far. */
    public static int CRAFTED_TIERS = 4; // later ages raise it

    private final String socketId;
    /** The lowest tier made (HV augments start at HV). */
    public final int firstTier;

    public ItemAugment(String name, String socketId) {
        this(name, socketId, 0);
    }

    public ItemAugment(String name, String socketId, int firstTier) {
        super(name);
        this.socketId = socketId;
        this.firstTier = firstTier;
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
        for (int t = firstTier; t < CRAFTED_TIERS; t++) list.add(new ItemStack(item, 1, t));
    }
}
