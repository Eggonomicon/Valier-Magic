package com.valier.magic.embers.uv;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.item.ItemSimple;
import com.valier.magic.energy.ember.IEmberItem;
import com.valier.magic.energy.ember.IEmberStorage;

/**
 * Grand Cartridge (UV): a Mantle Jar grown huge, {@code grandCartridgeCapacity} ember (200 jars' worth by default).
 * Everything that draws ember from jars in the inventory draws from it too; it fills at the Ember Charger Mk II, or by
 * right-clicking a block that gives ember, as a jar does.
 */
public class ItemGrandCartridge extends ItemSimple implements IEmberItem {

    public ItemGrandCartridge() {
        super("grand_cartridge", "ember_cartridge");
        setMaxStackSize(1);
    }

    @Override
    public double getEmber(ItemStack s) {
        return s.hasTagCompound() ? s.getTagCompound()
            .getDouble("Ember") : 0;
    }

    @Override
    public double getEmberCapacity(ItemStack s) {
        return UvConfig.cartridgeCapacity;
    }

    private static void set(ItemStack s, double v) {
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        s.getTagCompound()
            .setDouble("Ember", v);
    }

    @Override
    public double addEmber(ItemStack s, double amount, boolean simulate) {
        double ok = Math.max(0, Math.min(amount, getEmberCapacity(s) - getEmber(s)));
        if (!simulate && ok > 0) set(s, getEmber(s) + ok);
        return ok;
    }

    @Override
    public double removeEmber(ItemStack s, double amount, boolean simulate) {
        double ok = Math.max(0, Math.min(amount, getEmber(s)));
        if (!simulate && ok > 0) set(s, getEmber(s) - ok);
        return ok;
    }

    /**
     * The click's client half on a block this item works on (1.7.2): taken here, after its packet has gone to the
     * server (which does the work in onItemUseFirst), so no second use-item packet follows.
     */
    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer p, World w, int x, int y, int z, int side, float hx,
        float hy, float hz) {
        return w.isRemote && (w.getTileEntity(x, y, z) instanceof com.valier.magic.energy.ember.IEmberStorage src
            && src.givesEmberTo(side));
    }

    @Override
    public boolean onItemUseFirst(ItemStack stack, EntityPlayer p, World w, int x, int y, int z, int side, float hx,
        float hy, float hz) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof IEmberStorage src) || !src.givesEmberTo(side)) return false;
        if (w.isRemote) return false; // 1.7.2: true here ended the click before the server heard of it
        double want = addEmber(stack, Double.MAX_VALUE, true);
        double got = src.removeEmber(want, false);
        addEmber(stack, got, false);
        p.addChatComponentMessage(
            new ChatComponentTranslation(
                "valiermagic.embers.uv.cartridge.filled",
                Math.round(got),
                Math.round(getEmber(stack))));
        return true;
    }

    @Override
    public boolean showDurabilityBar(ItemStack s) {
        return true;
    }

    @Override
    public double getDurabilityForDisplay(ItemStack s) {
        return 1 - getEmber(s) / getEmberCapacity(s);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        lines.add(
            StatCollector.translateToLocalFormatted(
                "valiermagic.embers.jar.tip",
                Math.round(getEmber(s)),
                Math.round(getEmberCapacity(s))));
        lines.add(
            StatCollector.translateToLocalFormatted(
                "valiermagic.embers.uv.cartridge.tip",
                Math.round(getEmberCapacity(s) / Math.max(1, EmbersConfig.jarCapacity))));
    }
}
