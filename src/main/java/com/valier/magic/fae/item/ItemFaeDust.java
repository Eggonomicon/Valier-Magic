package com.valier.magic.fae.item;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;

import com.valier.magic.fae.genetics.FaeSpecies;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Fairy Dust, one per species (the damage value is the species' index): what a working Sovereign gives each cycle. One
 * grey drawing tinted by the species' glow colour, with an untinted glint on top. Ore names {@code dustFae} for all and
 * {@code dustFae<Species>} for each. Phase 2 uses it in a simple craft per species (FaeRecipes); Magi-Tech's
 * Separation seal will turn it into Materia's metals, essences and sap ({@code FaeApi.separation}).
 */
public class ItemFaeDust extends Item {

    @SideOnly(Side.CLIENT)
    IIcon glint;

    public ItemFaeDust() {
        setUnlocalizedName("valiermagic.fairy_dust");
        setHasSubtypes(true);
        setMaxDamage(0);
    }

    @Override
    public String getUnlocalizedName(ItemStack st) {
        return "item.valiermagic.fairy_dust";
    }

    @Override
    public String getItemStackDisplayName(ItemStack st) {
        return StatCollector.translateToLocalFormatted(
            "item.valiermagic.fairy_dust.of",
            FaeSpecies.byIndex(st.getItemDamage())
                .localName());
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack st, EntityPlayer p, List lines, boolean advanced) {
        FaeSpecies s = FaeSpecies.byIndex(st.getItemDamage());
        if (s.product != null) lines.add(
            EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocalFormatted(
                "valiermagic.fairy.tip.dust_craft",
                s.productDust,
                s.product.get()
                    .getDisplayName()));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (FaeSpecies s : FaeSpecies.all()) list.add(new ItemStack(item, 1, s.index));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    public int getRenderPasses(int meta) {
        return 2;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        itemIcon = reg.registerIcon("valiermagic:fairy/dust");
        glint = reg.registerIcon("valiermagic:fairy/dust_glint");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int damage, int pass) {
        return pass == 0 ? itemIcon : glint;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack st, int pass) {
        return pass == 0 ? FaeSpecies.byIndex(st.getItemDamage()).glowColor : 0xFFFFFF;
    }
}
