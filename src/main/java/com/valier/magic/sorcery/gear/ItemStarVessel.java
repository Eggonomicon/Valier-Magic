package com.valier.magic.sorcery.gear;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.sorcery.sky.Gathering;
import com.valier.magic.sorcery.sky.SkyEvents;

/**
 * The Star Vessel (1.3, LV): a crystal flask that holds {@value #CAPACITY} starlight. Carried anywhere in the inventory
 * it fills under the open night sky (as much as a Luminous Crafting Table gathers there), and the star weapons'
 * abilities draw on it ({@link #take}).
 */
public class ItemStarVessel extends Item {

    public static final double CAPACITY = 16000;
    public static final String TAG = "Starlight";

    public ItemStarVessel() {
        setUnlocalizedName("valiermagic.star_vessel");
        setTextureName("valiermagic:sorcery/star_vessel");
        setMaxStackSize(1);
        setCreativeTab(ConfluenceContent.TAB);
    }

    public static double get(ItemStack s) {
        return s != null && s.hasTagCompound() ? s.getTagCompound()
            .getDouble(TAG) : 0;
    }

    public static void set(ItemStack s, double v) {
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        s.getTagCompound()
            .setDouble(TAG, Math.max(0, Math.min(capacity(s), v)));
    }

    /** What it holds: {@value #CAPACITY}, doubled at grade II and again at grade III (two vessels make the next). */
    public static double capacity(ItemStack s) {
        return CAPACITY * (1 << (com.valier.magic.confluence.gear.EmberBaubles.grade(s) - 1));
    }

    /**
     * Takes {@code amount} starlight from the player's Star Vessels (all of them together); with {@code simulate}, only
     * says whether they hold it. Creative players pay nothing.
     */
    public static boolean take(EntityPlayer p, double amount, boolean simulate) {
        if (amount <= 0 || p.capabilities.isCreativeMode) return true;
        double have = 0;
        for (ItemStack s : p.inventory.mainInventory)
            if (s != null && s.getItem() instanceof ItemStarVessel) have += get(s);
        if (have + 1e-9 < amount) return false;
        if (simulate) return true;
        double left = amount;
        for (ItemStack s : p.inventory.mainInventory) {
            if (left <= 0) break;
            if (s == null || !(s.getItem() instanceof ItemStarVessel)) continue;
            double t = Math.min(left, get(s));
            set(s, get(s) - t);
            left -= t;
        }
        return true;
    }

    /**
     * Takes up to {@code max} starlight from the player's Star Vessels; returns what it took (all of it in creative).
     */
    public static double takeUpTo(EntityPlayer p, double max) {
        if (p == null || max <= 0) return 0;
        if (p.capabilities.isCreativeMode) return max;
        double left = max;
        for (ItemStack s : p.inventory.mainInventory) {
            if (left <= 0) break;
            if (s == null || !(s.getItem() instanceof ItemStarVessel)) continue;
            double t = Math.min(left, get(s));
            if (t > 0) set(s, get(s) - t);
            left -= t;
        }
        return max - left;
    }

    @Override
    public void onUpdate(ItemStack s, World w, Entity holder, int slot, boolean held) {
        if (w.isRemote || !(holder instanceof EntityPlayer p) || (p.ticksExisted + slot) % 20 != 0) return;
        if (get(s) >= capacity(s)) return;
        int x = (int) Math.floor(p.posX), y = (int) Math.floor(p.posY + 1), z = (int) Math.floor(p.posZ);
        if (!w.canBlockSeeTheSky(x, y, z)) return;
        double r = Math.max(0, Gathering.rate(w, SkyEvents.seed(w), x, y, z, 20)) * 20;
        if (r > 0) set(s, get(s) + r);
    }

    @Override
    public boolean showDurabilityBar(ItemStack s) {
        return true;
    }

    @Override
    public double getDurabilityForDisplay(ItemStack s) {
        return 1 - get(s) / capacity(s);
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        lines.add(
            StatCollector.translateToLocalFormatted(
                "valiersorcery.star_vessel.holds",
                String.format("%,.0f", get(s)),
                String.format("%,.0f", capacity(s))));
        StarBaubles.gradeLine(s, lines);
    }
}
