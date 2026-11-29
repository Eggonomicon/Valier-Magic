package com.valier.magic.embers.uxv;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.EnumHelper;

import com.valier.magic.socket.ISocketHost;
import com.valier.magic.socket.ISocketable;
import com.valier.magic.socket.SocketHosts;

/**
 * The Confluence Ascendant (UXV): the last armour, four pieces of Confluent Magmatter. Each piece is a socket host of
 * the last tier (13) and comes with {@code ascendantSockets} sockets already open at socket tier XIV, one for each
 * family: an augment, a rune and a gem. Worn as four, with every piece holding one of each family, they wake every
 * registered hybrid set ({@link Ascendant}). Protection 4/9/7/4, as Ashen armour's three pieces plus a hood.
 */
public class ItemConfluenceArmor extends ItemArmor implements ISocketHost {

    /** Durability factor 200 (diamond 33); protection 4/9/7/4; enchantability 25. */
    public static final ArmorMaterial MATERIAL = EnumHelper
        .addArmorMaterial("VALIERMAGIC_CONFLUENCE", 200, new int[] { 4, 9, 7, 4 }, 25);
    /** The host tier the pieces say they are (the socket framework counts at most 10). */
    public static final int HOST_TIER = 13;

    public ItemConfluenceArmor(String name, int type) {
        super(MATERIAL, 0, type);
        setUnlocalizedName("valiermagic." + name);
        setTextureName("valiermagic:embers/" + name);
    }

    /** A new piece: heat-bearing, its first sockets open at socket tier XIV. */
    public static ItemStack fresh(Item piece) {
        ItemStack s = new ItemStack(piece);
        prepare(s);
        return s;
    }

    /** Opens a new piece's sockets (nothing if it already takes heat); returns the stack. */
    public static ItemStack prepare(ItemStack s) {
        if (s == null || !(s.getItem() instanceof ItemConfluenceArmor) || !SocketHosts.enableHeat(s)) return s;
        NBTTagCompound t = s.getTagCompound()
            .getCompoundTag(ISocketable.NBT_KEY);
        int n = Math.max(3, Math.min(8, UxvConfig.ascendantSockets));
        t.setInteger(SocketHosts.LEVEL, n);
        int[] tiers = new int[n];
        java.util.Arrays.fill(tiers, UxvContent.TIER);
        t.setIntArray(SocketHosts.TIERS, tiers);
        return s;
    }

    @Override
    public void onCreated(ItemStack s, net.minecraft.world.World w, EntityPlayer p) {
        prepare(s);
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, int slot, String type) {
        return "valiermagic:textures/models/armor/embers/confluence_layer_" + (slot == 2 ? 2 : 1) + ".png";
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        list.add(fresh(item));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        lines.add(
            EnumChatFormatting.LIGHT_PURPLE + StatCollector.translateToLocal("valiermagic.embers.uxv.ascendant.tip"));
        lines.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                Ascendant.families(s) ? "valiermagic.embers.uxv.ascendant.families"
                    : "valiermagic.embers.uxv.ascendant.missing",
                Ascendant.familyNames(s)));
        if (p != null && Ascendant.awake(p)) lines.add(
            EnumChatFormatting.GOLD + StatCollector.translateToLocalFormatted(
                "valiermagic.embers.uxv.ascendant.awake",
                Ascendant.woken(p)
                    .size()));
    }

    @Override
    public int hostTier(ItemStack stack) {
        return HOST_TIER;
    }
}
