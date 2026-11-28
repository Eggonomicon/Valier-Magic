package com.valier.magic.sorcery.item;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.sky.Discovery;

/**
 * The Looking Glass (MV): held up to the open night sky for two seconds, it finds one of tonight's constellations the
 * player hasn't discovered yet ({@link Discovery#observe}).
 */
public class ItemLookingGlass extends Item {

    public static final int LOOK_TICKS = 40;

    public ItemLookingGlass() {
        setMaxStackSize(1);
        setUnlocalizedName("valiersorcery.looking_glass");
        setTextureName("valiermagic:sorcery/looking_glass");
        setCreativeTab(SorceryItems.TAB);
        setFull3D();
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.bow;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return LOOK_TICKS;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        player.setItemInUse(stack, getMaxItemUseDuration(stack));
        return stack;
    }

    /** Held for the whole look: the sky is read. */
    @Override
    public ItemStack onEaten(ItemStack stack, World world, EntityPlayer player) {
        if (!world.isRemote) Discovery.observe(player);
        return stack;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        lines.add(StatCollector.translateToLocal("valiersorcery.glass.hint"));
    }
}
