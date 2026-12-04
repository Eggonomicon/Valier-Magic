package com.valier.magic.forgecraft;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.socket.ISocketHost;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Forged Shield ({@code valiermagic:forged_shield}, Steam): a plate, a rim (a GT ring) and a grip (a GT rod). Held
 * up (use), it takes its share of blows from the front ({@link ForgeAges#shieldShare}: half with bronze up to nine
 * tenths), paid in wear: a use for each point of damage it takes. Vanilla already halves a blocked blow; the shield
 * adds
 * the rest of its share ({@link ForgeEvents}).
 */
public class ItemForgedShield extends Item implements ISocketHost, ForgedGear.IForgedPiece {

    public ItemForgedShield() {
        setUnlocalizedName("valiermagic.forged_shield");
        setTextureName("valiermagic:forgecraft/shield_plate");
        setMaxStackSize(1);
        setMaxDamage(0);
        setFull3D();
    }

    @Override
    public int piece() {
        return ForgedGear.SHIELD;
    }

    /** The shield's share of a frontal blow (0 broken). */
    public static double share(ItemStack s) {
        PieceStats st = ForgedGear.stats(s);
        if (st == null || ForgedGear.isBroken(s)) return 0;
        return ForgeAges.shieldShare(st.age, st.grade);
    }

    @Override
    public EnumAction getItemUseAction(ItemStack s) {
        return EnumAction.block;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack s) {
        return 72000;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (!ForgedGear.isBroken(s)) p.setItemInUse(s, getMaxItemUseDuration(s));
        return s;
    }

    private static final java.util.UUID UNSHAKEN = java.util.UUID.fromString("6c1b9a52-3f0e-4c41-9b0e-1a7f4c0d7301");

    /** In hand, the Unshaken mark steadies its bearer (less knockback). */
    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public com.google.common.collect.Multimap getAttributeModifiers(ItemStack s) {
        com.google.common.collect.Multimap m = com.google.common.collect.HashMultimap.create();
        double kb = Mastery.unshaken(Mastery.power(s, Mastery.UNSHAKEN));
        if (kb > 0) m.put(
            net.minecraft.entity.SharedMonsterAttributes.knockbackResistance.getAttributeUnlocalizedName(),
            new net.minecraft.entity.ai.attributes.AttributeModifier(UNSHAKEN, "Forged shield", kb, 0));
        return m;
    }

    @Override
    public int getItemEnchantability() {
        return 0;
    }

    @Override
    public int hostTier(ItemStack s) {
        PieceStats st = ForgedGear.stats(s);
        if (st == null) return 0;
        return Math.min(10, st.hostTier + (st.traits.containsKey(MetalTraits.THAUMIUM) ? 1 : 0));
    }

    @Override
    public boolean socketsWork(ItemStack s) {
        return !ForgedGear.isBroken(s);
    }

    @Override
    public boolean showDurabilityBar(ItemStack s) {
        return ForgedGear.tag(s) != null && (ForgedGear.damage(s) > 0 || ForgedGear.isBroken(s));
    }

    @Override
    public double getDurabilityForDisplay(ItemStack s) {
        if (ForgedGear.isBroken(s)) return 1.0;
        return ForgedGear.damage(s) / (double) Math.max(1, ForgedGear.maxUses(s));
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        return Pieces.name(s, getUnlocalizedName());
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        PieceStats st = ForgedGear.stats(s);
        if (st == null) {
            lines.add(EnumChatFormatting.RED + StatCollector.translateToLocal("valiermagic.embers.forged.unknown"));
            return;
        }
        Tooltips.parts(st, lines);
        lines.add(
            EnumChatFormatting.AQUA + StatCollector.translateToLocalFormatted(
                "valiermagic.forge.shield.share",
                Math.round(ForgeAges.shieldShare(st.age, st.grade) * 100),
                ForgeAges.name(st.age)));
        Tooltips.wear(s, st, lines);
        Tooltips.traits(st, lines, s);
        Mastery.tooltip(s, lines);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (String m : ForgeContent.SAMPLE_METALS) {
            ItemStack a = ForgedGear.sample(ForgedGear.SHIELD, m, m);
            if (a != null) list.add(a);
        }
    }

    // ---- the look: plate, rim, grip (tinted), shine

    @SideOnly(Side.CLIENT)
    private IIcon[] layers;

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderPasses(int meta) {
        return 4;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        String n = "valiermagic:forgecraft/shield_";
        layers = new IIcon[] { r.registerIcon(n + "grip"), r.registerIcon(n + "plate"), r.registerIcon(n + "rim"),
            r.registerIcon(n + "shine") };
        itemIcon = layers[1];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack s, int pass) {
        return layers[Math.max(0, Math.min(3, pass))];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int meta, int pass) {
        return layers[Math.max(0, Math.min(3, pass))];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        if (pass == 3) return 0xFFFFFF;
        PieceStats st = ForgedGear.stats(s);
        if (st == null) return 0xFFFFFF;
        String m = pass == 0 ? st.third : pass == 1 ? st.face : st.second;
        int c = m == null ? 0x966C3E : ForgedMaterials.renderColour(m);
        return ForgedGear.isBroken(s) ? (c >> 1) & 0x7F7F7F : c;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack s, int pass) {
        return pass == 1 && ForgedGear.isEternal(s);
    }
}
