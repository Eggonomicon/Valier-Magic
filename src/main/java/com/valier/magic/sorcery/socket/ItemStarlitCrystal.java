package com.valier.magic.sorcery.socket;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.valier.magic.socket.ISocketable;
import com.valier.magic.socket.SocketPower;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.item.ItemRockCrystal;

/**
 * The Starlit Crystal: a rock crystal set in Dawnstone at a Luminous Crafting Table, a GEM for equipment sockets
 * ({@link StarlitCrystalEffect}). It keeps the crystal's size, purity and
 * cut: size sets its power (quality), cut how fast it grows, purity how little Xp a tempering costs it. Its damage
 * value is its GregTech tier: made at LV (1), raised a tier at a time in a
 * GregTech assembler (MV with Starmetal, HV with stainless steel). Its grade grows in use (core sockets).
 */
public class ItemStarlitCrystal extends Item implements ISocketable {

    /** Tiers made by its own recipes: LV to EV (Socket Frames tune it higher, see {@link #lastTier()}). */
    public static final int FIRST_TIER = 1, LAST_TIER = 4;

    public ItemStarlitCrystal() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(16);
        setUnlocalizedName("valiersorcery.starlit_crystal");
        setTextureName("valiermagic:sorcery/starlit_crystal");
        setCreativeTab(SorceryItems.TAB);
    }

    @Override
    public String socketId(ItemStack stack) {
        return SorcerySockets.STARLIT;
    }

    /** Power factor from size: 0.5 + size / 400 (a crystal without properties counts as size 200: 1.0). */
    @Override
    public double quality(ItemStack stack) {
        ItemRockCrystal.Props p = ItemRockCrystal.get(stack);
        return p == null ? 1.0 : 0.5 + p.size / 400.0;
    }

    /** Xp factor from cut: 0.5 + cut / 100. */
    @Override
    public double growth(ItemStack stack) {
        ItemRockCrystal.Props p = ItemRockCrystal.get(stack);
        return p == null ? 1.0 : 0.5 + p.cut / 100.0;
    }

    /** Share of a tempering's Xp loss it keeps: purity / 100. */
    @Override
    public double xpKeptOnTemper(ItemStack stack) {
        ItemRockCrystal.Props p = ItemRockCrystal.get(stack);
        return p == null ? 1.0 : p.purity / 100.0;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, net.minecraft.entity.player.EntityPlayer player, List lines,
        boolean advanced) {
        ItemRockCrystal.Props p = ItemRockCrystal.get(stack);
        if (p == null) return;
        lines.add(
            net.minecraft.util.StatCollector.translateToLocalFormatted(
                "valiersorcery.crystal.size",
                p.size,
                p.size > ItemRockCrystal.MAX_SIZE ? ItemRockCrystal.CULTIVATED_MAX : ItemRockCrystal.MAX_SIZE));
        lines.add(net.minecraft.util.StatCollector.translateToLocalFormatted("valiersorcery.crystal.purity", p.purity));
        lines.add(net.minecraft.util.StatCollector.translateToLocalFormatted("valiersorcery.crystal.cut", p.cut));
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        return super.getItemStackDisplayName(s) + " (" + SocketPower.tierName(s.getItemDamage()) + ")";
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int t = FIRST_TIER; t <= lastTier(); t++) list.add(new ItemStack(item, 1, t));
    }

    /**
     * The highest tier shown (creative tab, NEI): its own recipes' {@link #LAST_TIER}, or higher where a Socket Frame
     * can tune it up at the Socketing Table or the Celestial Socketing Altar.
     */
    public static int lastTier() {
        java.util.SortedSet<Integer> frames = com.valier.magic.embers.hybrid.ItemSocketFrame.CRAFTED;
        return Math.max(LAST_TIER, frames.isEmpty() ? 0 : frames.last());
    }
}
