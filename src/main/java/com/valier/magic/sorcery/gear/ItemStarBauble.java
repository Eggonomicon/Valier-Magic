package com.valier.magic.sorcery.gear;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.valier.magic.confluence.ConfluenceContent;

import cpw.mods.fml.common.Optional;

/**
 * A star bauble (1.3): a Baubles Expanded bauble of one slot type when Baubles is loaded (its interface is optional,
 * so the item loads without it), worn from the inventory otherwise ({@link com.valier.magic.bauble.Trinkets}).
 * Subclasses do their work in {@link #wornTick}, on both sides, once a tick while worn.
 */
@Optional.Interface(iface = "baubles.api.expanded.IBaubleExpanded", modid = "Baubles")
public abstract class ItemStarBauble extends Item implements baubles.api.expanded.IBaubleExpanded {

    private final String slot;

    protected ItemStarBauble(String name, String slot) {
        this.slot = slot;
        setUnlocalizedName("valiermagic." + name);
        setTextureName("valiermagic:sorcery/" + name);
        setMaxStackSize(1);
        setCreativeTab(ConfluenceContent.TAB);
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack s, EntityPlayer p, java.util.List lines, boolean adv) {
        StarBaubles.gradeLine(s, lines);
    }

    /** Once a tick while worn (both sides). */
    protected abstract void wornTick(ItemStack s, EntityPlayer p);

    @Override
    public void onUpdate(ItemStack s, net.minecraft.world.World w, net.minecraft.entity.Entity holder, int slot,
        boolean held) {
        // without Baubles the inventory is where it is worn
        if (!com.valier.magic.bauble.Trinkets.baubles() && holder instanceof EntityPlayer p) wornTick(s, p);
    }

    @Override
    @Optional.Method(modid = "Baubles")
    public String[] getBaubleTypes(ItemStack s) {
        return new String[] { slot };
    }

    @Override
    @Optional.Method(modid = "Baubles")
    public baubles.api.BaubleType getBaubleType(ItemStack s) {
        // Baubles Expanded reads getBaubleTypes; the legacy type only for code that asks the old way
        return "amulet".equals(slot) ? baubles.api.BaubleType.AMULET
            : "belt".equals(slot) ? baubles.api.BaubleType.BELT : baubles.api.BaubleType.UNIVERSAL;
    }

    @Override
    @Optional.Method(modid = "Baubles")
    public void onWornTick(ItemStack s, EntityLivingBase e) {
        if (e instanceof EntityPlayer p) wornTick(s, p);
    }

    @Override
    @Optional.Method(modid = "Baubles")
    public void onEquipped(ItemStack s, EntityLivingBase e) {}

    @Override
    @Optional.Method(modid = "Baubles")
    public void onUnequipped(ItemStack s, EntityLivingBase e) {}

    @Override
    @Optional.Method(modid = "Baubles")
    public boolean canEquip(ItemStack s, EntityLivingBase e) {
        return true;
    }

    @Override
    @Optional.Method(modid = "Baubles")
    public boolean canUnequip(ItemStack s, EntityLivingBase e) {
        return true;
    }
}
