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

    static ItemRockCrystal.Props props(ItemStack s) {
        return ItemRockCrystal.get(s);
    }

    @Override
    public String socketId(ItemStack stack) {
        return ID;
    }

    @Override
    public int gtTier(ItemStack stack) {
        return 1;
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
