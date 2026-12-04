package com.valier.magic.confluence.gear;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.ISpecialArmor;
import net.minecraftforge.common.util.EnumHelper;

import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.socket.ISocketHost;

/**
 * Confluence Plate armour (1.3): four pieces, each one item for every age. A piece's age is its ember core's
 * ({@link ConfluenceGear#coreAge}); an uncored piece counts as LV.
 * <ul>
 * <li><b>Protection</b> (1.7): forged armour's curve by the core's age, 65% at LV to 95% at ZPM and UV and 100% from
 * UHV, as GT's Mechanical Armor frames; from HV a piece needs that age's brace (set at the Dawnstone Anvil), else it
 * gives 95% of the figure. Unblockable damage goes through. Shares: helmet 15%, chestplate 40%, leggings 30%, boots
 * 15%.</li>
 * <li><b>Durability:</b> 33 x 15 x age hits a piece (diamond's factor 33 at LV x 15 ... ).</li>
 * <li><b>Sockets:</b> each piece is a socket host of its age's tier.</li>
 * <li><b>Sets:</b> four pieces of one attunement wake that constellation's {@link ConfluenceGear.SetEffect}; matching
 * cores make it stronger ({@link ConfluenceArmour}).</li>
 * </ul>
 */
public class ItemConfluencePlate extends ItemArmor implements ISpecialArmor, ISocketHost, IConfluenceGear {

    public static final ArmorMaterial MATERIAL = EnumHelper
        .addArmorMaterial("VALIERMAGIC_CONFLUENCE", 33, new int[] { 3, 8, 6, 3 }, 15);
    /** Share of the set's reduction by armour type (0 helmet ... 3 boots). */
    public static final double[] SHARE = { 0.15, 0.40, 0.30, 0.15 };
    public static final String[] NAMES = { "helmet", "chestplate", "leggings", "boots" };

    public ItemConfluencePlate(int type) {
        super(MATERIAL, 0, type);
        setUnlocalizedName("valiermagic.confluence_plate_" + NAMES[type]);
        setTextureName("valiermagic:confluence/confluence_plate_" + NAMES[type]);
        setMaxDamage(durability(13)); // the most any age has; each piece's own is getMaxDamage(stack)
    }

    /** The piece's age (LV = 1): its core's, or LV without one. */
    public static int age(ItemStack s) {
        return Math.max(1, ConfluenceGear.coreAge(s));
    }

    /**
     * A full set's damage reduction at this age, braced (1.7: forged armour's curve, 65% at LV to 100% from UHV; from
     * HV
     * a piece needs that age's brace, else it gives 95% of the figure: {@code ForgeArmourHooks}).
     */
    public static double setReduction(int age) {
        return com.valier.magic.forgecraft.ForgeAges.plateFigure(age, com.valier.magic.forgecraft.ForgeAges.BRACES);
    }

    public static int durability(int age) {
        return 33 * 15 * Math.max(1, age);
    }

    @Override
    public int getMaxDamage(ItemStack s) {
        return durability(age(s));
    }

    @Override
    public boolean isDamageable() {
        return true;
    }

    @Override
    public ArmorProperties getProperties(EntityLivingBase wearer, ItemStack s, DamageSource src, double damage,
        int slot) {
        if (src.isUnblockable() || s.getItemDamage() >= getMaxDamage(s)) return new ArmorProperties(0, 0, 0);
        double ratio = com.valier.magic.forgecraft.ForgeArmourHooks.plateFigure(s) * SHARE[armorType];
        return new ArmorProperties(0, ratio, Integer.MAX_VALUE);
    }

    @Override
    public int getArmorDisplay(EntityPlayer p, ItemStack s, int slot) {
        return (int) Math.round(com.valier.magic.forgecraft.ForgeArmourHooks.plateFigure(s) * SHARE[armorType] * 25);
    }

    @Override
    public void damageArmor(EntityLivingBase wearer, ItemStack s, DamageSource src, int damage, int slot) {
        double f = ConfluenceGear.wearFactor(s); // Reinforced wears less, Eternal never
        if (f <= 0) return;
        double owed = Math.max(1, damage) * f + (s.hasTagCompound() ? s.getTagCompound()
            .getDouble("ValierWear") : 0);
        int whole = (int) Math.floor(owed + 1e-9);
        if (!s.hasTagCompound()) s.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
        s.getTagCompound()
            .setDouble("ValierWear", owed - whole);
        if (whole > 0) s.setItemDamage(Math.min(getMaxDamage(s), s.getItemDamage() + whole));
    }

    @Override
    public int hostTier(ItemStack s) {
        return Math.min(com.valier.magic.socket.SocketPower.MAX_TIER, age(s) - 1 + 2);
    }

    @Override
    public boolean socketsWork(ItemStack s) {
        return s.getItemDamage() < getMaxDamage(s);
    }

    @Override
    public String getArmorTexture(ItemStack s, Entity e, int slot, String type) {
        return "valiermagic:textures/models/armor/confluence/plate_layer_" + (armorType == 2 ? 2 : 1) + ".png";
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        int age = age(s);
        Aspect core = ConfluenceGear.coreAspect(s), att = ConfluenceGear.attunement(s);
        lines.add(
            StatCollector.translateToLocalFormatted(
                "valiermagic.gear.age",
                com.valier.magic.confluence.item.ItemHeartstone.AGES[age - 1].toUpperCase()));
        lines.add(
            core == null ? StatCollector.translateToLocal("valiermagic.gear.core.none")
                : StatCollector.translateToLocalFormatted(
                    "valiermagic.gear.core",
                    StatCollector.translateToLocal("valiermagic.aspect." + core.id)));
        lines.add(
            att == null ? StatCollector.translateToLocal("valiermagic.gear.attune.none")
                : StatCollector.translateToLocalFormatted(
                    "valiermagic.gear.attune",
                    StatCollector.translateToLocal("valiermagic.aspect." + att.id),
                    ConfluenceGear.attunementLevel(s)));
    }
}
