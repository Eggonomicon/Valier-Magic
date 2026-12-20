package com.valier.magic.fae.mirror;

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
import forestry.api.apiculture.IAlleleBeeSpecies;
import forestry.api.apiculture.IBee;

/**
 * A mirrored fairy: damage is the caste (0 Sprite, 1 Heir, 2 Sovereign), the NBT is the bee's own. Drawn with the
 * fairies' own body, wing and caste-mark pictures, tinted with the bee species' two colours; the body and wing shape
 * come from the species' UID, so a species always looks the same.
 */
public final class ItemMirrorFairy extends Item {

    private IIcon[] bodies, wings, marks;
    private static final String[] BODIES = { "slender", "stout", "moth" };
    private static final String[] WINGS = { "veined", "eyed", "banded", "tattered" };

    public ItemMirrorFairy() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(1);
        setUnlocalizedName("valiermagic.mirror_fairy");
    }

    @Override
    public int getItemStackLimit(ItemStack s) {
        return s.getItemDamage() == MirrorFairies.SPRITE ? 64 : 1;
    }

    /** Species looked up per tag (drawing asks for it three times a frame; reading a whole bee each time is slow). */
    private static final java.util.Map<net.minecraft.nbt.NBTTagCompound, IAlleleBeeSpecies> SHOWN = new java.util.WeakHashMap<>();

    /** The active species: read straight from the genome's first chromosome, falling back to the whole bee. */
    static IAlleleBeeSpecies species(ItemStack s) {
        if (!MirrorFairies.isMirror(s) || !s.hasTagCompound()) return null;
        net.minecraft.nbt.NBTTagCompound tag = s.getTagCompound();
        IAlleleBeeSpecies sp = SHOWN.get(tag);
        if (sp != null) return sp;
        net.minecraft.nbt.NBTTagList ch = tag.getCompoundTag("Genome")
            .getTagList("Chromosomes", 10);
        for (int i = 0; i < ch.tagCount() && sp == null; i++) {
            net.minecraft.nbt.NBTTagCompound c = ch.getCompoundTagAt(i);
            if (c.getByte("Slot") != 0) continue;
            forestry.api.genetics.IAllele a = forestry.api.genetics.AlleleManager.alleleRegistry
                .getAllele(c.getString("UID0"));
            if (a instanceof IAlleleBeeSpecies) sp = (IAlleleBeeSpecies) a;
        }
        if (sp == null) {
            IBee b = MirrorFairies.bee(s);
            sp = b == null ? null
                : b.getGenome()
                    .getPrimary();
        }
        if (sp != null && SHOWN.size() < 4096) SHOWN.put(tag, sp);
        return sp;
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        IAlleleBeeSpecies sp = species(s);
        String caste = StatCollector.translateToLocal(
            "valiermagic.mirror_fairy.caste." + MirrorFairies.CASTES[Math.max(0, Math.min(2, s.getItemDamage()))]);
        String name = sp == null ? StatCollector.translateToLocal("valiermagic.mirror_fairy.unknown") : sp.getName();
        return StatCollector.translateToLocalFormatted("valiermagic.mirror_fairy.name", name, caste);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List list, boolean adv) {
        IBee b = MirrorFairies.bee(s);
        if (b == null) return;
        list.add(
            EnumChatFormatting.GRAY + StatCollector.translateToLocal(
                "valiermagic.mirror_fairy.tip." + MirrorFairies.CASTES[Math.max(0, Math.min(2, s.getItemDamage()))]));
        if (s.getItemDamage() == MirrorFairies.SOVEREIGN && b.getMaxHealth() > 0) list.add(
            EnumChatFormatting.GRAY + StatCollector
                .translateToLocalFormatted("valiermagic.mirror_fairy.tip.life", b.getHealth(), b.getMaxHealth()));
        b.addTooltip(list);
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (IAlleleBeeSpecies sp : MirrorFairies.species()) {
            ItemStack h = MirrorFairies.pure(sp, MirrorFairies.HEIR);
            if (h != null) list.add(h);
        }
    }

    @Override
    public boolean hasEffect(ItemStack s, int pass) {
        return pass == 0 && s.getItemDamage() == MirrorFairies.SOVEREIGN;
    }

    // ---- drawing: wings (secondary colour), body (primary colour), caste mark
    @Override
    @SideOnly(Side.CLIENT)
    public boolean requiresMultipleRenderPasses() {
        return true;
    }

    @Override
    public int getRenderPasses(int meta) {
        return 3;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister reg) {
        bodies = new IIcon[BODIES.length];
        wings = new IIcon[WINGS.length];
        marks = new IIcon[3];
        for (int i = 0; i < bodies.length; i++) bodies[i] = reg.registerIcon("valiermagic:fairy/body_" + BODIES[i]);
        for (int i = 0; i < wings.length; i++) wings[i] = reg.registerIcon("valiermagic:fairy/wings_" + WINGS[i]);
        for (int i = 0; i < 3; i++) marks[i] = reg.registerIcon("valiermagic:fairy/mark_" + MirrorFairies.CASTES[i]);
        itemIcon = bodies[0];
    }

    private static int shape(IAlleleBeeSpecies sp, int n, int salt) {
        if (sp == null) return 0;
        int h = sp.getUID()
            .hashCode() * 31 + salt;
        return Math.floorMod(h ^ (h >>> 16), n);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack s, int pass) {
        IAlleleBeeSpecies sp = species(s);
        if (pass == 0) return wings[shape(sp, wings.length, 7)];
        if (pass == 1) return bodies[shape(sp, bodies.length, 3)];
        return marks[Math.max(0, Math.min(2, s.getItemDamage()))];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIconFromDamageForRenderPass(int damage, int pass) {
        if (pass == 0) return wings[0];
        if (pass == 1) return bodies[0];
        return marks[Math.max(0, Math.min(2, damage))];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getColorFromItemStack(ItemStack s, int pass) {
        IAlleleBeeSpecies sp = species(s);
        if (sp == null || pass == 2) return 0xFFFFFF;
        return sp.getIconColour(pass == 0 ? 1 : 0) & 0xFFFFFF;
    }
}
