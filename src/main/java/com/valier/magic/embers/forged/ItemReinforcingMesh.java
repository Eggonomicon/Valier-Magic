package com.valier.magic.embers.forged;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Reinforcing Mesh I, II and III (damage value = the Reinforced level it gives; made in GregTech assemblers at MV, HV
 * and EV): at the Dawnstone Anvil with a forged tool, one strike of the Tinker's Hammer raises the tool one Reinforced
 * level ({@link ForgedAnvil}). The last step, Eternal (unbreakable), is Valier Sorcery's, at UV.
 */
public class ItemReinforcingMesh extends Item {

    /** Tints per level (aluminium, stainless and starmetal, titanium and sunsteel). */
    private static final int[] COLOURS = { 0xFFFFFF, 0xB8C8E0, 0x9AB0FF, 0xE0B070 };

    public ItemReinforcingMesh() {
        setUnlocalizedName("valiermagic.reinforcing_mesh");
        setTextureName("valiermagic:embers/ashen_cloth");
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(16);
    }

    /** The Reinforced level a mesh gives (1-3), or 0 if it isn't one. */
    public static int level(ItemStack s) {
        if (s == null || !(s.getItem() instanceof ItemReinforcingMesh)) return 0;
        int d = s.getItemDamage();
        return d >= 1 && d <= ForgedTools.MAX_REINFORCED ? d : 0;
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        int l = Math.max(1, Math.min(ForgedTools.MAX_REINFORCED, s.getItemDamage()));
        return StatCollector.translateToLocalFormatted("item.valiermagic.reinforcing_mesh.of", roman(l));
    }

    static String roman(int level) {
        return switch (level) {
            case 1 -> "I";
            case 2 -> "II";
            default -> "III";
        };
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        int l = Math.max(1, Math.min(ForgedTools.MAX_REINFORCED, s.getItemDamage()));
        lines.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                "item.valiermagic.reinforcing_mesh.tip",
                roman(l),
                Math.round((1 - ForgedTools.wearFactor(l)) * 100)));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int l = 1; l <= ForgedTools.MAX_REINFORCED; l++) list.add(new ItemStack(item, 1, l));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        return COLOURS[Math.max(0, Math.min(COLOURS.length - 1, s.getItemDamage()))];
    }
}
