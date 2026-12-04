package com.valier.magic.forgecraft;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.ISpecialArmor;
import net.minecraftforge.common.util.EnumHelper;

import com.google.common.collect.HashMultimap;
import com.google.common.collect.Multimap;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.socket.ISocketHost;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Forged armour ({@code valiermagic:forged_<helmet|chestplate|leggings|boots>}, 1.7): a plating, a lining and fittings
 * ({@link ForgedGear}).
 * <ul>
 * <li><b>Protection:</b> a full set takes off the figure for its plating's age and folds ({@link ForgeAges#figure}),
 * shared helmet 15%, chestplate 40%, leggings 30%, boots 15%, so all four pieces are needed for the whole of it. It
 * reports its figure through Forge's {@code ISpecialArmor}, as GT's Mechanical Armor does, past vanilla's 80%. Damage
 * that bypasses armour still hurts. No enchanting, and no trait, mark, socket or lining adds protection.</li>
 * <li><b>Wear:</b> its own uses ({@link PieceStats}); broken, it protects nothing until repaired with plates.</li>
 * <li><b>Sockets:</b> a socket host of its parts' tier.</li>
 * <li><b>Look:</b> four tinted icon layers (plating, fittings, lining, shine; each but the shine dyeable, see
 * {@link ArmourLook}); worn, the cut's 3D model.</li>
 * </ul>
 * GregTech's hazard check is answered by {@code forgecraft.gt.ItemForgedArmourGT}, the class registered with GT
 * present.
 */
public class ItemForgedArmour extends ItemArmor implements ISpecialArmor, ISocketHost, ForgedGear.IForgedPiece {

    public static final ArmorMaterial MATERIAL = EnumHelper
        .addArmorMaterial("VALIERMAGIC_FORGED", 33, new int[] { 3, 8, 6, 3 }, 0);
    /** Each piece's share of a set's protection (helmet, chestplate, leggings, boots). */
    public static final double[] SHARE = { 0.15, 0.40, 0.30, 0.15 };
    /** Attribute modifier ids per piece: knockback (wool, Dense, Unshaken) and speed (Light, Sprinter). */
    private static final UUID[] KNOCKBACK = { UUID.fromString("6c1b9a52-3f0e-4c41-9b0e-1a7f4c0d7101"),
        UUID.fromString("6c1b9a52-3f0e-4c41-9b0e-1a7f4c0d7102"),
        UUID.fromString("6c1b9a52-3f0e-4c41-9b0e-1a7f4c0d7103"),
        UUID.fromString("6c1b9a52-3f0e-4c41-9b0e-1a7f4c0d7104") },
        SPEED = { UUID.fromString("6c1b9a52-3f0e-4c41-9b0e-1a7f4c0d7201"),
            UUID.fromString("6c1b9a52-3f0e-4c41-9b0e-1a7f4c0d7202"),
            UUID.fromString("6c1b9a52-3f0e-4c41-9b0e-1a7f4c0d7203"),
            UUID.fromString("6c1b9a52-3f0e-4c41-9b0e-1a7f4c0d7204") };

    public ItemForgedArmour(int type) {
        super(MATERIAL, 0, type);
        setUnlocalizedName("valiermagic.forged_" + ForgedGear.NAMES[type]);
        setTextureName("valiermagic:forgecraft/armour_" + ForgedGear.NAMES[type] + "_plate");
        setMaxDamage(0); // wear is kept in our own NBT
        setMaxStackSize(1);
    }

    @Override
    public int piece() {
        return armorType;
    }

    // ---- protection

    @Override
    public ArmorProperties getProperties(EntityLivingBase wearer, ItemStack s, DamageSource src, double damage,
        int slot) {
        if (src.isUnblockable()) return new ArmorProperties(0, 0, 0);
        double f = ForgedGear.figure(s);
        if (f <= 0) return new ArmorProperties(0, 0, 0);
        return new ArmorProperties(0, f * SHARE[armorType], Integer.MAX_VALUE);
    }

    @Override
    public int getArmorDisplay(EntityPlayer p, ItemStack s, int slot) {
        return (int) Math.round(ForgedGear.figure(s) * SHARE[armorType] * 25);
    }

    @Override
    public void damageArmor(EntityLivingBase wearer, ItemStack s, DamageSource src, int damage, int slot) {
        ForgedGear.use(s, Math.max(1, damage), wearer);
    }

    @Override
    public boolean isDamageable() {
        return false;
    }

    @Override
    public int getItemEnchantability() {
        return 0;
    }

    @Override
    public boolean isBookEnchantable(ItemStack s, ItemStack book) {
        return false;
    }

    @Override
    public boolean getIsRepairable(ItemStack a, ItemStack b) {
        return false;
    }

    // ---- sockets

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

    // ---- what a lining, Dense, Light and the marks do while worn: attributes (applied when the piece is put on)

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public Multimap getAttributeModifiers(ItemStack s) {
        Multimap m = HashMultimap.create();
        if (ForgedGear.isBroken(s)) return m;
        double kb = ForgedGear.lining(s) == ItemLining.WOOL ? 0.1 : 0;
        double speed = 0;
        PieceStats st = ForgedGear.stats(s);
        if (st != null) {
            Double dense = st.traits.get(MetalTraits.DENSE), light = st.traits.get(MetalTraits.LIGHT);
            if (dense != null) kb += MetalTraits.denseKnockback(dense);
            if (light != null) speed += MetalTraits.lightSpeed(light);
        }
        kb += Mastery.armourKnockback(s);
        speed += Mastery.armourSpeed(s);
        if (kb > 0) m.put(
            SharedMonsterAttributes.knockbackResistance.getAttributeUnlocalizedName(),
            new AttributeModifier(KNOCKBACK[armorType], "Forged armour", Math.min(0.25, kb), 0));
        if (speed > 0) m.put(
            SharedMonsterAttributes.movementSpeed.getAttributeUnlocalizedName(),
            new AttributeModifier(SPEED[armorType], "Forged armour", Math.min(0.05, speed), 1));
        return m;
    }

    // ---- wear shown as a bar

    @Override
    public boolean showDurabilityBar(ItemStack s) {
        return ForgedGear.tag(s) != null && (ForgedGear.damage(s) > 0 || ForgedGear.isBroken(s));
    }

    @Override
    public double getDurabilityForDisplay(ItemStack s) {
        if (ForgedGear.isBroken(s)) return 1.0;
        return ForgedGear.damage(s) / (double) Math.max(1, ForgedGear.maxUses(s));
    }

    // ---- names and tooltip

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        PieceStats st = ForgedGear.stats(s);
        if (st == null) return super.getItemStackDisplayName(s);
        String name = StatCollector
            .translateToLocalFormatted(getUnlocalizedName() + ".of", ForgedMaterials.displayName(st.face));
        if (ForgedGear.isEternal(s))
            name = StatCollector.translateToLocalFormatted("valiermagic.embers.forged.unbreakable_name", name);
        if (Mastery.isMasterwork(s))
            name = StatCollector.translateToLocalFormatted("valiermagic.forge.masterwork_name", name);
        return ForgedGear.isBroken(s)
            ? StatCollector.translateToLocalFormatted("valiermagic.embers.forged.broken_name", name)
            : name;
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
        Tooltips.cores(st, lines);
        int lining = ForgedGear.lining(s);
        if (lining >= 0) lines.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                "valiermagic.forge.armour.lining",
                StatCollector
                    .translateToLocal("item.valiermagic.armour_lining." + ItemLining.NAMES[lining] + ".name")));
        double f = ForgedGear.figure(s);
        lines.add(
            EnumChatFormatting.AQUA + StatCollector.translateToLocalFormatted(
                "valiermagic.forge.armour.figure",
                Math.round(ForgeAges.figure(st.age, st.grade, ForgedGear.brace(s)) * 100),
                ForgeAges.name(st.age),
                Math.round(f * SHARE[armorType] * 1000) / 10.0));
        int need = ForgeAges.braceNeeded(st.age), brace = ForgedGear.brace(s);
        if (brace > 0) lines.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                "valiermagic.forge.armour.brace",
                StatCollector
                    .translateToLocal("item.valiermagic.armour_brace." + ItemBrace.NAMES[brace - 1] + ".name")));
        else if (need > 0 && st.grade >= 2) lines.add(
            EnumChatFormatting.YELLOW + StatCollector.translateToLocalFormatted(
                "valiermagic.forge.armour.needs_brace",
                StatCollector
                    .translateToLocal("item.valiermagic.armour_brace." + ItemBrace.NAMES[need - 1] + ".name")));
        lines.add(
            EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocalFormatted(
                "valiermagic.forge.armour.cut",
                StatCollector.translateToLocal(
                    "item.valiermagic.armour_cut." + ForgedGear.CUT_NAMES[ForgedGear.cut(s)] + ".name")));
        if (ArmourLook.isDyed(s)) { // 1.7.1: which parts are dyed (a cauldron washes them)
            StringBuilder b = new StringBuilder();
            for (int c = 0; c < ArmourLook.DYES; c++) if (ArmourLook.dye(s, c) >= 0) {
                if (b.length() > 0) b.append(", ");
                b.append(StatCollector.translateToLocal("valiermagic.forge.armour.dye." + ArmourLook.DYE_NAMES[c]));
            }
            lines.add(
                EnumChatFormatting.DARK_GRAY
                    + StatCollector.translateToLocalFormatted("valiermagic.forge.armour.dyed", b.toString()));
        }
        Tooltips.wear(s, st, lines);
        Tooltips.traits(st, lines, s);
        Mastery.tooltip(s, lines);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (String m : ForgeContent.SAMPLE_METALS) {
            ItemStack a = ForgedGear.sample(armorType, m, m);
            if (a != null) list.add(a);
        }
    }

    // ---- the look: plating, fittings, lining, shine (each tinted but the shine); worn, a tinted plate with trims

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

    /** Each cut's four icon layers (1.7.1: the art's per-cut icons where it has them, else the plain ones). */
    @SideOnly(Side.CLIENT)
    private IIcon[][] cutLayers;

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        String n = "valiermagic:forgecraft/armour_" + ForgedGear.NAMES[armorType] + "_";
        String[] parts = { "plate", "fittings", "lining", "shine" };
        layers = new IIcon[4];
        for (int i = 0; i < 4; i++) layers[i] = r.registerIcon(n + parts[i]);
        cutLayers = new IIcon[ForgedGear.CUTS][];
        for (int c = 0; c < ForgedGear.CUTS; c++) {
            String cn = n + ForgedGear.CUT_NAMES[c] + "_";
            if (!iconExists(cn.substring("valiermagic:".length()) + "plate")) {
                cutLayers[c] = layers;
                continue;
            }
            cutLayers[c] = new IIcon[4];
            for (int i = 0; i < 4; i++) cutLayers[c][i] = r.registerIcon(cn + parts[i]);
        }
        itemIcon = layers[0];
    }

    @SideOnly(Side.CLIENT)
    private static boolean iconExists(String path) {
        try {
            net.minecraft.client.Minecraft.getMinecraft()
                .getResourceManager()
                .getResource(new net.minecraft.util.ResourceLocation("valiermagic", "textures/items/" + path + ".png"));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int meta, int pass) {
        return layers[Math.max(0, Math.min(3, pass))];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack s, int pass) {
        IIcon[] l = cutLayers == null ? layers : cutLayers[ForgedGear.cut(s)];
        return l[Math.max(0, Math.min(3, pass))];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        if (pass == 3) return 0xFFFFFF;
        PieceStats st = ForgedGear.stats(s);
        int c, dye = ArmourLook
            .dye(s, pass == 0 ? ArmourLook.DYE_BASE : pass == 1 ? ArmourLook.DYE_TRIM : ArmourLook.DYE_CLOTH);
        if (dye >= 0) c = pass == 2 ? dye : ArmourLook.lift(dye); // 1.7.1: a dyed plate, trim or cloth
        else if (pass == 2) {
            int l = ForgedGear.lining(s);
            c = l >= 0 ? ItemLining.COLOUR[l] : 0x808080;
        } else if (st == null) c = 0xFFFFFF;
        else c = ForgedMaterials.renderColour(pass == 0 || st.second == null ? st.face : st.second);
        return ForgedGear.isBroken(s) ? (c >> 1) & 0x7F7F7F : c;
    }

    /**
     * Worn (1.7.1): no vanilla tint, because the cut's 3D model tints its own layers (metal, cloth, trim). Returning -1
     * also skips vanilla's second, overlay pass.
     */
    @Override
    public int getColor(ItemStack s) {
        return -1;
    }

    /** Worn (1.7.1): the piece's cut as a 3D model (Knight plate or Robed), tinted for this piece. */
    @Override
    @SideOnly(Side.CLIENT)
    public net.minecraft.client.model.ModelBiped getArmorModel(EntityLivingBase e, ItemStack s, int slot) {
        return com.valier.magic.forgecraft.client.ForgeArmourModels.get(s, armorType);
    }

    @Override
    public boolean hasColor(ItemStack s) {
        return true;
    }

    @Override
    public void removeColor(ItemStack s) {} // vanilla's leather washing; forged armour washes in ForgeEvents (1.7.1)

    @Override
    public void func_82813_b(ItemStack s, int colour) {} // vanilla's leather dyeing; forged armour's is RecipeForgeDye

    @Override
    public String getArmorTexture(ItemStack s, Entity e, int slot, String type) {
        return "valiermagic:textures/models/armor/forgecraft/forged_layer_" + (armorType == 2 ? 2 : 1)
            + ("overlay".equals(type) ? "_overlay" : "")
            + ".png";
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean hasEffect(ItemStack s, int pass) {
        return pass == 0 && ForgedGear.isEternal(s);
    }

    /** The GT hazard the piece's lining seals out ({@code Hazard} name), or null; GT's check needs all four pieces. */
    public String sealedHazard(ItemStack s) {
        return ForgedGear.isBroken(s) ? null : ItemLining.hazard(ForgedGear.lining(s));
    }

    /** The traits that run for this piece, for the events (empty while broken). */
    static Map<String, Double> traits(ItemStack s) {
        PieceStats st = ForgedGear.stats(s);
        return st == null || ForgedGear.isBroken(s) ? java.util.Collections.emptyMap() : st.traits;
    }

    static String traitName(String id) {
        return ToolTraits.name(id);
    }
}
