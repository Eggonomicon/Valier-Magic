package com.valier.magic.embers.hybrid;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.valier.magic.socket.ISocketable;
import com.valier.magic.sorcery.item.ItemRockCrystal;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Kindled Crystal (LV, both schools): a Sorcery Rock Crystal fired with ember in a Starfire Hearth. It keeps the
 * crystal's own size, purity and cut (same NBT), which become its socket stats: quality 0.5 + size/400, Xp growth 0.75
 * + cut/100, Xp kept on tempering = purity/100. LV tier. Drawn as the rock crystal in ember colours.
 */
public class ItemKindledCrystal extends Item implements ISocketable {

    public static final String ID = "embers.kindled_crystal";

    public ItemKindledCrystal() {
        setUnlocalizedName("valiermagic.kindled_crystal");
        setTextureName("valiermagic:sorcery/rock_crystal");
        setMaxStackSize(16);
    }

    /** What a Kindled Crystal with no rolled properties (from NEI or the creative menu) counts as: the lowest roll. */
    static final ItemRockCrystal.Props PLAIN = new ItemRockCrystal.Props(120, 25, 0);

    static ItemRockCrystal.Props props(ItemStack s) {
        ItemRockCrystal.Props p = ItemRockCrystal.get(s);
        return p != null ? p : PLAIN;
    }

    @Override
    public String socketId(ItemStack stack) {
        return ID;
    }

    /** LV when kindled; the Socketing Table raises it with Socket Frames (NBT "Tier", the crystal stats kept). */
    @Override
    public int gtTier(ItemStack stack) {
        return stack.hasTagCompound() && stack.getTagCompound()
            .hasKey("Tier") ? stack.getTagCompound()
                .getInteger("Tier") : 1;
    }

    @Override
    public ItemStack withTier(ItemStack stack, int tier) {
        ItemStack s = stack.copy();
        s.stackSize = 1;
        if (!s.hasTagCompound()) s.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
        s.getTagCompound()
            .setInteger("Tier", tier);
        return s;
    }

    @Override
    public double quality(ItemStack s) {
        return 0.5 + props(s).size / (double) ItemRockCrystal.MAX_SIZE;
    }

    @Override
    public double growth(ItemStack s) {
        return 0.75 + props(s).cut / 100.0;
    }

    @Override
    public double xpKeptOnTemper(ItemStack s) {
        return props(s).purity / 100.0;
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        return super.getItemStackDisplayName(s) + " (" + com.valier.magic.socket.SocketPower.tierName(gtTier(s)) + ")";
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        ItemRockCrystal.Props pr = props(s);
        lines.add(
            StatCollector
                .translateToLocalFormatted("valiermagic.embers.kindled_crystal.tip", pr.size, pr.purity, pr.cut));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        return 0xFF8A3A;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        itemIcon = reg.registerIcon(getIconString());
    }
}
