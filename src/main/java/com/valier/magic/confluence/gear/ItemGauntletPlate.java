package com.valier.magic.confluence.gear;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

/**
 * A gauntlet plate (1.3): one star Form and one ember Force, cut at the Rune Scribe. Use it from the hotbar to set it
 * into the Confluence Gauntlet in the slot to its right. NBT {@code Form, Force}.
 */
public class ItemGauntletPlate extends Item {

    public ItemGauntletPlate() {
        setUnlocalizedName("valiermagic.gauntlet_plate");
        setTextureName("valiermagic:confluence/gauntlet_plate");
        setMaxStackSize(16);
    }

    public static ItemStack of(Item plate, String form, String force) {
        ItemStack s = new ItemStack(plate);
        NBTTagCompound t = new NBTTagCompound();
        t.setString(ItemConfluenceGauntlet.FORM, form);
        t.setString(ItemConfluenceGauntlet.FORCE, force);
        s.setTagCompound(t);
        return s;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (w.isRemote || !s.hasTagCompound()) return s;
        ItemStack g = p.inventory.getStackInSlot((p.inventory.currentItem + 1) % 9);
        if (g == null || !(g.getItem() instanceof ItemConfluenceGauntlet)) {
            p.addChatMessage(new ChatComponentTranslation("valiermagic.gauntlet.nogauntlet"));
            return s;
        }
        if (ItemConfluenceGauntlet.insert(
            g,
            s.getTagCompound()
                .getString(ItemConfluenceGauntlet.FORM),
            s.getTagCompound()
                .getString(ItemConfluenceGauntlet.FORCE))) {
            s.stackSize--;
            p.addChatMessage(new ChatComponentTranslation("valiermagic.gauntlet.inserted"));
        } else p.addChatMessage(new ChatComponentTranslation("valiermagic.gauntlet.full"));
        return s;
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        if (!s.hasTagCompound()) return super.getItemStackDisplayName(s);
        return StatCollector.translateToLocalFormatted(
            "valiermagic.gauntlet_plate.named",
            ItemConfluenceGauntlet.name(
                s.getTagCompound()
                    .getString(ItemConfluenceGauntlet.FORM)),
            ItemConfluenceGauntlet.name(
                s.getTagCompound()
                    .getString(ItemConfluenceGauntlet.FORCE)));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        lines.add(StatCollector.translateToLocal("valiermagic.gauntlet_plate.tip"));
    }
}
