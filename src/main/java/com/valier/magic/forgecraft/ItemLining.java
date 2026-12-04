package com.valier.magic.forgecraft;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * {@code valiermagic:armour_lining} (damage value = the lining): the inside of a forged armour piece.
 * <ul>
 * <li>Wool (Steam): less knockback.</li>
 * <li>Ashen (EV, Ashen Cloth): less fire damage.</li>
 * <li>Sealed (one GT hazard each, through GT's hazard check: a set is sealed only when all four pieces are): biological
 * (MV), frost and heat (EV), radiological (IV), electrical (LuV).</li>
 * </ul>
 */
public class ItemLining extends Item {

    public static final int WOOL = 0, ASHEN = 1, BIO = 2, FROST = 3, HEAT = 4, RADIO = 5, ELECTRIC = 6, TYPES = 7;
    public static final String[] NAMES = { "wool", "ashen", "bio", "frost", "heat", "radio", "electric" };
    /** The GT hazard each lining seals (its {@code Hazard} name), or null. */
    public static final String[] HAZARD = { null, null, "BIOLOGICAL", "FROST", "HEAT", "RADIOLOGICAL", "ELECTRICAL" };
    /** The age each lining's recipe opens at. */
    public static final int[] AGE = { ForgeAges.STEAM, ForgeAges.EV, ForgeAges.MV, ForgeAges.EV, ForgeAges.EV,
        ForgeAges.IV, ForgeAges.LUV };
    /**
     * The colour each lining gives the worn armour's cloth (1.7.1): crimson wool, ash grey, a sealed sheet's hazard
     * colour. A dye mixed in at a crafting grid overrides it.
     */
    public static final int[] CLOTH = { 0x8E1C26, 0x4C4648, 0x3F6B3B, 0x86AFCB, 0xB5522B, 0xC4A43C, 0x2E2E3E };
    /** The colour a lining tints the armour icon's lining layer. */
    public static final int[] COLOUR = { 0xF2EEE4, 0x5A5450, 0x6FBF4A, 0xA8D8F0, 0xE0642C, 0xE8D040, 0x303034 };

    public static Item item;
    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public ItemLining() {
        setUnlocalizedName("valiermagic.armour_lining");
        setTextureName("valiermagic:forgecraft/lining_wool");
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(16);
    }

    public static ItemStack of(int type) {
        return new ItemStack(item, 1, type);
    }

    /** The lining type of a stack, or -1. */
    public static int type(ItemStack s) {
        if (s == null || item == null || s.getItem() != item) return -1;
        int d = s.getItemDamage();
        return d >= 0 && d < TYPES ? d : -1;
    }

    public static String hazard(int type) {
        return type >= 0 && type < TYPES ? HAZARD[type] : null;
    }

    @Override
    public String getUnlocalizedName(ItemStack s) {
        return "item.valiermagic.armour_lining." + NAMES[Math.max(0, Math.min(TYPES - 1, s.getItemDamage()))];
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        int t = type(s);
        if (t < 0) return;
        lines.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("valiermagic.forge.lining.tip." + NAMES[t]));
        if (HAZARD[t] != null)
            lines.add(EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocal("valiermagic.forge.lining.sealed"));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item i, CreativeTabs tab, List list) {
        for (int t = 0; t < TYPES; t++) list.add(of(t));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        icons = new IIcon[TYPES];
        for (int t = 0; t < TYPES; t++) icons[t] = r.registerIcon("valiermagic:forgecraft/lining_" + NAMES[t]);
        itemIcon = icons[0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamage(int d) {
        return icons[Math.max(0, Math.min(TYPES - 1, d))];
    }
}
