package com.valier.magic.sorcery.item;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.ValierSorcery;

/**
 * The Resonating Wand. Held, it makes nearby Rock Crystal ores sparkle (found by {@link WandScanner} on the server).
 * Held right-click shows the starlight spread around you: bright motes over good spots for a Luminous Crafting Table,
 * dim ones over poor spots (drawn by the client from the sky seed).
 */
public class ItemResonatingWand extends Item {

    public ItemResonatingWand() {
        setMaxStackSize(1);
        setUnlocalizedName("valiersorcery.resonating_wand");
        setTextureName("valiermagic:sorcery/resonating_wand");
        setCreativeTab(SorceryItems.TAB);
        setFull3D();
    }

    @Override
    public EnumAction getItemUseAction(ItemStack stack) {
        return EnumAction.bow;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World world, EntityPlayer player) {
        player.setItemInUse(stack, getMaxItemUseDuration(stack));
        return stack;
    }

    @Override
    public void onUsingTick(ItemStack stack, EntityPlayer player, int count) {
        if (player.worldObj.isRemote && count % 10 == 0) ValierSorcery.proxy.wandSpread(player);
        if (!player.worldObj.isRemote && count % 20 == 0
            && com.valier.magic.sorcery.sky.Gathering.rate(
                player.worldObj,
                com.valier.magic.sorcery.sky.SkyEvents.seed(player.worldObj),
                (int) Math.floor(player.posX),
                (int) Math.floor(player.posY) + 1,
                (int) Math.floor(player.posZ),
                1) > 0)
            com.valier.magic.codex.Codex.event(player, "sorcery.observed"); // research: watching the night sky
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        lines.add(StatCollector.translateToLocal("valiersorcery.wand.hint1"));
        lines.add(StatCollector.translateToLocal("valiersorcery.wand.hint2"));
    }
}
