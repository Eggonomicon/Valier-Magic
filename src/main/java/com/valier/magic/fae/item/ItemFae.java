package com.valier.magic.fae.item;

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

import com.valier.magic.fae.FaeContent;
import com.valier.magic.fae.genetics.FaeGenome;
import com.valier.magic.fae.genetics.FaeSpecies;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * A fae (the design: "no fae in the world: fae are items"). The damage value is the caste: a {@link #SOVEREIGN} (the
 * reigning fae, crowned in a Bower), an {@link #HEIR} (a Sovereign to be) or a {@link #SPRITE} (the mate a Sovereign is
 * crowned with). The genes are in NBT ({@link FaeGenome#TAG}); a Sovereign also keeps its mate's genes and its life.
 * Until a Fairy Lens reads it ({@code Read}) only its species shows.
 * <p>
 * Drawn in three passes from shared drawings (the design's "one fae drawn per body type, tinted, with wing patterns"):
 * the species' wing pattern tinted its wing colour, its body type tinted its body colour, and the caste's untinted mark
 * (a crown, a circlet, or none) on top. Sprites stack; Heirs and Sovereigns don't.
 */
public class ItemFae extends Item {

    public static final int SOVEREIGN = 0, HEIR = 1, SPRITE = 2;
    public static final String[] CASTES = { "sovereign", "heir", "sprite" };

    @SideOnly(Side.CLIENT)
    IIcon[] bodies, wings, marks;

    public ItemFae() {
        setUnlocalizedName("valiermagic.fairy");
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(64);
    }

    // ---- making and reading stacks
    public static ItemStack make(int caste, FaeGenome g, boolean read) {
        ItemStack st = new ItemStack(FaeContent.fae, 1, caste);
        NBTTagCompound t = new NBTTagCompound();
        g.write(t);
        if (read) t.setBoolean("Read", true);
        st.setTagCompound(t);
        return st;
    }

    /** A Sovereign crowned from an Heir of genome {@code g} and a Sprite of genome {@code mate}. */
    public static ItemStack sovereign(FaeGenome g, FaeGenome mate, boolean read) {
        ItemStack st = make(SOVEREIGN, g, read);
        NBTTagCompound m = new NBTTagCompound();
        mate.write(m);
        st.getTagCompound()
            .setTag("Mate", m);
        int life = g.lifespanCycles();
        st.getTagCompound()
            .setInteger("Life", life);
        st.getTagCompound()
            .setInteger("MaxLife", life);
        return st;
    }

    public static boolean is(ItemStack st, int caste) {
        return st != null && st.getItem() == FaeContent.fae && st.getItemDamage() == caste;
    }

    public static FaeGenome genome(ItemStack st) {
        if (st == null || st.getItem() != FaeContent.fae) return null;
        FaeGenome g = FaeGenome.read(st.getTagCompound());
        return g != null ? g : FaeSpecies.SYLVAN.template();
    }

    public static FaeGenome mate(ItemStack st) {
        if (st == null || !st.hasTagCompound()) return null;
        return FaeGenome.read(
            st.getTagCompound()
                .getCompoundTag("Mate"));
    }

    public static int life(ItemStack st) {
        return st != null && st.hasTagCompound() ? st.getTagCompound()
            .getInteger("Life") : 0;
    }

    public static int maxLife(ItemStack st) {
        return st != null && st.hasTagCompound() ? st.getTagCompound()
            .getInteger("MaxLife") : 0;
    }

    public static void setLife(ItemStack st, int life) {
        if (st != null && st.hasTagCompound()) st.getTagCompound()
            .setInteger("Life", life);
    }

    public static boolean isRead(ItemStack st) {
        return st != null && st.hasTagCompound()
            && st.getTagCompound()
                .getBoolean("Read");
    }

    public static void setRead(ItemStack st) {
        if (st == null) return;
        if (!st.hasTagCompound()) st.setTagCompound(new NBTTagCompound());
        st.getTagCompound()
            .setBoolean("Read", true);
    }

    @Override
    public int getItemStackLimit(ItemStack st) {
        return st != null && st.getItemDamage() == SPRITE ? 64 : 1;
    }

    @Override
    public String getUnlocalizedName(ItemStack st) {
        return "item.valiermagic.fairy." + CASTES[Math.max(0, Math.min(2, st.getItemDamage()))];
    }

    @Override
    public String getItemStackDisplayName(ItemStack st) {
        FaeGenome g = genome(st);
        return StatCollector.translateToLocalFormatted(
            getUnlocalizedName(st) + ".name",
            g.species()
                .localName());
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack st, EntityPlayer p, List lines, boolean advanced) {
        FaeGenome g = genome(st);
        if (st.getItemDamage() == SOVEREIGN) lines.add(
            EnumChatFormatting.GRAY + StatCollector
                .translateToLocalFormatted("valiermagic.fairy.tip.life", life(st), Math.max(1, maxLife(st))));
        if (!isRead(st)) {
            lines.add(EnumChatFormatting.DARK_GRAY + StatCollector.translateToLocal("valiermagic.fairy.tip.unread"));
            return;
        }
        lines.addAll(g.describe());
        if (st.getItemDamage() == SOVEREIGN) {
            FaeGenome m = mate(st);
            if (m != null) lines.add(
                EnumChatFormatting.DARK_GRAY
                    + StatCollector.translateToLocalFormatted("valiermagic.fairy.tip.mate", m.speciesPair()));
        }
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    @SideOnly(Side.CLIENT)
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (FaeSpecies s : FaeSpecies.all()) {
            list.add(make(HEIR, s.template(), true));
            list.add(make(SPRITE, s.template(), true));
        }
    }

    // ---- drawing: wings (tinted), body (tinted), caste mark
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
        bodies = new IIcon[FaeSpecies.BODIES.length];
        wings = new IIcon[FaeSpecies.WINGS.length];
        marks = new IIcon[CASTES.length];
        for (int i = 0; i < bodies.length; i++)
            bodies[i] = reg.registerIcon("valiermagic:fairy/body_" + FaeSpecies.BODIES[i]);
        for (int i = 0; i < wings.length; i++)
            wings[i] = reg.registerIcon("valiermagic:fairy/wings_" + FaeSpecies.WINGS[i]);
        for (int i = 0; i < marks.length; i++) marks[i] = reg.registerIcon("valiermagic:fairy/mark_" + CASTES[i]);
        itemIcon = bodies[0];
    }

    @SideOnly(Side.CLIENT)
    FaeSpecies shownSpecies(ItemStack st) {
        FaeGenome g = genome(st);
        return g == null ? FaeSpecies.SYLVAN : g.species();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(ItemStack st, int pass) {
        FaeSpecies s = shownSpecies(st);
        if (pass == 0) return wings[Math.max(0, Math.min(wings.length - 1, s.wings))];
        if (pass == 1) return bodies[Math.max(0, Math.min(bodies.length - 1, s.body))];
        return marks[Math.max(0, Math.min(2, st.getItemDamage()))];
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
    public int getColorFromItemStack(ItemStack st, int pass) {
        FaeSpecies s = shownSpecies(st);
        return pass == 0 ? FaeSpecies.lighten(s.wingColor, 1.4)
            : pass == 1 ? FaeSpecies.lighten(s.bodyColor, 1.5) : 0xFFFFFF;
    }
}
