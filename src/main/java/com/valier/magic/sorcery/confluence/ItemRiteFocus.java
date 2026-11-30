package com.valier.magic.sorcery.confluence;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;

import com.valier.magic.sorcery.SorceryItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The foci of Sorcery's rites ({@code valiermagic:rite_focus}, one meta each): the Callings' foci, laid on the
 * Confluence Stone and its plinths to summon a boss (the HV and UEV Callings use Embers' Motive Cores instead), and the
 * sky rites' centres. A Working or Calling uses its centre and foci up; a Vigil keeps them.
 */
public class ItemRiteFocus extends Item {

    /** By meta: 0-6 the Callings' foci, 7-14 the sky rites' centres. Never reorder (metas are saved in worlds). */
    public static final String[] NAMES = { "celestial_focus", "ember_focus", "star_focus", "broken_automaton_core",
        "unbalanced_focus", "starmetal_lens_focus", "aurora_focus", "clearsky_focus", "weather_clear_focus",
        "weather_rain_focus", "weather_storm_focus", "dawn_focus", "dusk_focus", "skyward_focus", "vigil_focus",
        "timeless_focus" };

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public ItemRiteFocus() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(16);
        setUnlocalizedName("valiermagic.rite_focus");
        setCreativeTab(SorceryItems.TAB);
    }

    public static int meta(String name) {
        for (int i = 0; i < NAMES.length; i++) if (NAMES[i].equals(name)) return i;
        return -1;
    }

    static int clamp(int m) {
        return m >= 0 && m < NAMES.length ? m : 0;
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return "item.valiermagic.focus." + NAMES[clamp(s.getItemDamage())];
    }

    @Override
    public EnumRarity getRarity(ItemStack s) {
        return EnumRarity.rare;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        String key = "item.valiermagic.focus." + NAMES[clamp(s.getItemDamage())] + ".desc";
        if (StatCollector.canTranslate(key)) lines.add("§7" + StatCollector.translateToLocal(key));
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < NAMES.length; i++) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        icons = new IIcon[NAMES.length];
        for (int i = 0; i < NAMES.length; i++)
            icons[i] = reg.registerIcon("valiermagic:sorcery/confluence/focus_" + NAMES[i]);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int meta) {
        return icons[clamp(meta)];
    }
}
