package com.valier.magic.embers.ev;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.EnumHelper;

/**
 * Ashen armour (EV): the cloak, leggings and boots, woven of Ashen Cloth on Sunsteel. Each piece is a socket host
 * (armour total 24: host tier 4); worn as the full set of three, fire and lava cannot hurt you and you don't burn
 * ({@link EvEvents}). Diamond's protection over three pieces.
 */
public class ItemAshenArmor extends ItemArmor implements com.valier.magic.socket.ISocketHost {

    /** Durability factor 40 (diamond 33); protection 4/9/7/4 (helmet slot unused: no ashen hood). */
    public static final ArmorMaterial MATERIAL = EnumHelper
        .addArmorMaterial("VALIERMAGIC_ASHEN", 40, new int[] { 4, 9, 7, 4 }, 15);

    public ItemAshenArmor(String name, int type) {
        super(MATERIAL, 0, type);
        setUnlocalizedName("valiermagic." + name);
        setTextureName("valiermagic:embers/" + name);
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return "valiermagic:textures/models/armor/embers/ashen_layer_" + (slot == 2 ? 2 : 1) + ".png";
    }

    /** Is the player wearing all three pieces (boots, leggings, cloak)? */
    public static boolean fullSet(EntityPlayer p) {
        ItemStack[] a = p.inventory.armorInventory;
        return a[0] != null && a[0].getItem() instanceof ItemAshenArmor
            && a[1] != null
            && a[1].getItem() instanceof ItemAshenArmor
            && a[2] != null
            && a[2].getItem() instanceof ItemAshenArmor;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        lines.add(StatCollector.translateToLocal("valiermagic.embers.ev.ashen.tip"));
    }

    /** Each piece is a socket host of EV's tier (4). */
    @Override
    public int hostTier(net.minecraft.item.ItemStack stack) {
        return 4;
    }
}
