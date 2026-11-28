package com.valier.magic.sorcery.socket;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.valier.magic.socket.ISocketable;
import com.valier.magic.socket.SocketPower;
import com.valier.magic.sorcery.SorceryItems;

/**
 * The Starlit Crystal: a rock crystal set in Dawnstone at a Luminous Crafting Table, a GEM for equipment sockets
 * ({@link StarlitCrystalEffect}). Its damage value is its GregTech tier: made at LV (1), raised a tier at a time in a
 * GregTech assembler (MV with Starmetal, HV with stainless steel). Its grade grows in use (core sockets).
 */
public class ItemStarlitCrystal extends Item implements ISocketable {

    /** Tiers with a recipe so far (shown in the creative tab and NEI): LV, MV, HV. */
    public static final int FIRST_TIER = 1, LAST_TIER = 3;

    public ItemStarlitCrystal() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(16);
        setUnlocalizedName("valiersorcery.starlit_crystal");
        setTextureName("valiermagic:sorcery/starlit_crystal");
        setCreativeTab(SorceryItems.TAB);
    }

    @Override
    public String socketId(ItemStack stack) {
        return SorcerySockets.STARLIT;
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        return super.getItemStackDisplayName(s) + " (" + SocketPower.tierName(s.getItemDamage()) + ")";
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int t = FIRST_TIER; t <= LAST_TIER; t++) list.add(new ItemStack(item, 1, t));
    }
}
