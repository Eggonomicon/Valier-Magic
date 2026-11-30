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
 * The summoned bosses' drops ({@code valiermagic:boss_trophy}), one meta per boss. Plain items, tradeable; each is a
 * key ingredient of the next age's heartstone (Embers' recipes) or of a later capstone. Ore dictionary
 * {@code trophy<Name>}.
 */
public class ItemBossTrophy extends Item {

    /** By meta, in boss order HV to UEV. */
    public static final String[] NAMES = { "wardens_heart", "starfallen_crest", "twin_heart", "colossus_gear",
        "dissonant_shard", "starless_core", "aurora_scale", "forge_fathers_hammerhead", "dim_warden_key",
        "last_light" };
    /** Ore dictionary names, by meta. */
    public static final String[] ORES = { "trophyCinderWarden", "trophyStarfallenKnight", "trophyTwinLights",
        "trophyHollowColossus", "trophyDissonant", "trophyStarless", "trophyAuroraSerpent", "trophyForgeFather",
        "trophyDimWarden", "trophyLastLight" };

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public ItemBossTrophy() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(16);
        setUnlocalizedName("valiermagic.boss_trophy");
        setCreativeTab(SorceryItems.TAB);
    }

    static int clamp(int m) {
        return m >= 0 && m < NAMES.length ? m : 0;
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return "item.valiermagic.trophy." + NAMES[clamp(s.getItemDamage())];
    }

    @Override
    public EnumRarity getRarity(ItemStack s) {
        return EnumRarity.epic;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack s, int pass) {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        String key = "item.valiermagic.trophy." + NAMES[clamp(s.getItemDamage())] + ".desc";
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
            icons[i] = reg.registerIcon("valiermagic:sorcery/confluence/trophy_" + NAMES[i]);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int meta) {
        return icons[clamp(meta)];
    }
}
