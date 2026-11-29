package com.valier.magic.sorcery.socket;

import java.util.List;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.valier.magic.socket.ISocketable;
import com.valier.magic.socket.SocketPower;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.item.ItemRockCrystal;
import com.valier.magic.sorcery.sky.Constellation;

/**
 * A constellation gem: a Resonant (tier 3) crystal attuned to one constellation at the Attunement Altar, a GEM for
 * equipment sockets with that constellation's effect ({@link ConstellationGemEffect}). One item per constellation
 * ({@code valiermagic:gem_<name>}, socket type {@code sorcery.gem.<name>}); the damage value is its GregTech tier, as
 * for every socketable, so the Socketing Table's frames raise it. Like the Starlit Crystal it keeps the crystal's size
 * (power), cut (growth) and purity (Xp kept on tempering).
 */
public class ItemConstellationGem extends Item implements ISocketable {

    /** Tiers made by its own recipes: HV and EV (Socket Frames tune it higher, see {@link #lastTier()}). */
    public static final int FIRST_TIER = 3, LAST_TIER = 4;
    public final Constellation constellation;

    public ItemConstellationGem(Constellation c) {
        constellation = c;
        setHasSubtypes(true);
        setMaxDamage(0);
        setMaxStackSize(16);
        setUnlocalizedName("valiersorcery.gem_" + c.name);
        setTextureName("valiermagic:sorcery/gem_" + c.name);
        setCreativeTab(SorceryItems.TAB);
    }

    /** The socket type id: {@code sorcery.gem.<constellation>}. */
    public static String socketId(Constellation c) {
        return "sorcery.gem." + c.name;
    }

    @Override
    public String socketId(ItemStack stack) {
        return socketId(constellation);
    }

    /** A gem of {@code tier} carrying {@code props} (may be null). */
    public ItemStack make(int tier, ItemRockCrystal.Props props) {
        ItemStack s = new ItemStack(this, 1, tier);
        return props == null ? s : ItemRockCrystal.withProps(s, props);
    }

    @Override
    public double quality(ItemStack stack) {
        ItemRockCrystal.Props p = ItemRockCrystal.get(stack);
        return p == null ? 1.0 : 0.5 + p.size / 400.0;
    }

    @Override
    public double growth(ItemStack stack) {
        ItemRockCrystal.Props p = ItemRockCrystal.get(stack);
        return p == null ? 1.0 : 0.5 + p.cut / 100.0;
    }

    @Override
    public double xpKeptOnTemper(ItemStack stack) {
        ItemRockCrystal.Props p = ItemRockCrystal.get(stack);
        return p == null ? 1.0 : p.purity / 100.0;
    }

    @Override
    public String getItemStackDisplayName(ItemStack s) {
        return StatCollector.translateToLocalFormatted(
            "item.valiersorcery.constellation_gem.name",
            StatCollector.translateToLocal("valiersorcery.constellation." + constellation.name)) + " ("
            + SocketPower.tierName(s.getItemDamage())
            + ")";
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        lines.add(StatCollector.translateToLocal("valiersorcery.gem." + constellation.name + ".effect"));
        ItemRockCrystal.Props p = ItemRockCrystal.get(stack);
        if (p == null) return;
        lines.add(
            StatCollector.translateToLocalFormatted(
                "valiersorcery.crystal.size",
                p.size,
                p.size > ItemRockCrystal.MAX_SIZE ? ItemRockCrystal.CULTIVATED_MAX : ItemRockCrystal.MAX_SIZE));
        lines.add(StatCollector.translateToLocalFormatted("valiersorcery.crystal.purity", p.purity));
        lines.add(StatCollector.translateToLocalFormatted("valiersorcery.crystal.cut", p.cut));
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
