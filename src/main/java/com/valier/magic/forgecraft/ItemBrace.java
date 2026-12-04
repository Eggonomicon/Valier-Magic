package com.valier.magic.forgecraft;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * {@code valiermagic:armour_brace} (damage value = tier - 1: HV, IV, ZPM, UHV): what a forged armour piece's second
 * fold needs from HV, and what a Confluence Plate piece needs from HV for its full figure. Set into the piece at the
 * Dawnstone Anvil. Each costs at least GT's own Mechanical Armor frame of that tier: its recipe is GT's dearest
 * frame's,
 * read from the pack at load (Heavy, Tough, Bulwark, Infinity), with GT frames swapped for braces.
 */
public class ItemBrace extends Item {

    public static final String[] NAMES = { "hv", "iv", "zpm", "uhv" };
    public static Item item;
    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public ItemBrace() {
        setUnlocalizedName("valiermagic.armour_brace");
        setTextureName("valiermagic:forgecraft/brace_hv");
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(16);
    }

    /** A brace of tier 1 (HV) to 4 (UHV). */
    public static ItemStack of(int tier) {
        return new ItemStack(item, 1, Math.max(1, Math.min(ForgeAges.BRACES, tier)) - 1);
    }

    /** The brace tier of a stack (1 HV ... 4 UHV), or 0. */
    public static int tier(ItemStack s) {
        if (s == null || item == null || s.getItem() != item) return 0;
        int d = s.getItemDamage();
        return d >= 0 && d < ForgeAges.BRACES ? d + 1 : 0;
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return "item.valiermagic.armour_brace." + NAMES[Math.max(0, Math.min(NAMES.length - 1, s.getItemDamage()))];
    }

    @Override
    public EnumRarity getRarity(ItemStack s) {
        return tier(s) >= ForgeAges.BRACE_ZPM ? EnumRarity.epic : EnumRarity.rare;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        int t = tier(s);
        if (t <= 0) return;
        int age = ForgeAges.BRACE_AGE[t];
        lines.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                "valiermagic.forge.brace.tip",
                Math.round(ForgeAges.curve(age) * 100),
                ForgeAges.name(age)));
        lines.add(EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocal("valiermagic.forge.brace.tip2"));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item i, CreativeTabs tab, List list) {
        for (int t = 1; t <= ForgeAges.BRACES; t++) list.add(of(t));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        icons = new IIcon[NAMES.length];
        for (int t = 0; t < NAMES.length; t++) icons[t] = r.registerIcon("valiermagic:forgecraft/brace_" + NAMES[t]);
        itemIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int d) {
        return icons[Math.max(0, Math.min(NAMES.length - 1, d))];
    }
}
