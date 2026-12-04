package com.valier.magic.forgecraft;

import java.util.List;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IIcon;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.forged.ForgedMaterials;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * {@code valiermagic:forged_ammo}: forged arrows (damage value 0, a GT arrowhead on a shaft, for the Forged Bow) and
 * bolts (1, a GT bolt on a short shaft, for the Forged Crossbow). NBT {@code Material}: the head's metal, whose GT tool
 * quality sets the damage. They stack to 64 by metal, and a shot one comes back as itself.
 */
public class ItemForgedAmmo extends Item {

    public static final int ARROW = 0, BOLT = 1;
    public static final String MATERIAL = "Material";
    public static Item item;
    @SideOnly(Side.CLIENT)
    private IIcon[][] layers;

    public ItemForgedAmmo() {
        setUnlocalizedName("valiermagic.forged_ammo");
        setTextureName("valiermagic:forgecraft/arrow_shaft");
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(64);
    }

    public static ItemStack of(int kind, String metal, int n) {
        ItemStack s = new ItemStack(item, n, kind);
        NBTTagCompound t = new NBTTagCompound();
        t.setString(MATERIAL, metal);
        s.setTagCompound(t);
        return s;
    }

    public static boolean is(ItemStack s, int kind) {
        return s != null && item != null && s.getItem() == item && s.getItemDamage() == kind && metal(s) != null;
    }

    public static String metal(ItemStack s) {
        if (s == null || !s.hasTagCompound()) return null;
        String m = s.getTagCompound()
            .getString(MATERIAL);
        return ForgedMaterials.known(m) ? m : null;
    }

    /** The base damage a shot deals at full speed's multiplier 1 (as an arrow's 2.0): from the head's tool quality. */
    public static double damage(int kind, String metal) {
        ForgedMaterials.Stats st = ForgedMaterials.stats(metal);
        int q = st == null ? 1 : st.quality;
        return kind == BOLT ? 3.0 + 0.3 * q : 2.0 + 0.25 * q;
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        String m = metal(s);
        return StatCollector.translateToLocalFormatted(
            "item.valiermagic.forged_ammo." + (s.getItemDamage() == BOLT ? "bolt" : "arrow") + ".of",
            m == null ? "?" : ForgedMaterials.displayName(m));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        String m = metal(s);
        if (m == null) return;
        lines.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocalFormatted(
                "valiermagic.forge.ammo.tip",
                String.format("%.2f", damage(s.getItemDamage(), m))));
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item i, CreativeTabs tab, List list) {
        for (String m : ForgeContent.SAMPLE_METALS) if (ForgedMaterials.known(m)) {
            list.add(of(ARROW, m, 1));
            list.add(of(BOLT, m, 1));
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderPasses(int meta) {
        return 2;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r) {
        String n = "valiermagic:forgecraft/";
        layers = new IIcon[][] { { r.registerIcon(n + "arrow_shaft"), r.registerIcon(n + "arrow_head") },
            { r.registerIcon(n + "bolt_shaft"), r.registerIcon(n + "bolt_head") } };
        itemIcon = layers[0][0];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int meta, int pass) {
        return layers[meta == BOLT ? 1 : 0][Math.max(0, Math.min(1, pass))];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        if (pass == 0) return 0xFFFFFF;
        String m = metal(s);
        return m == null ? 0xFFFFFF : ForgedMaterials.renderColour(m);
    }
}
