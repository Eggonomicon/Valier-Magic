package com.valier.magic.confluence.alchemy;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.EnumAction;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.ItemFluidContainer;

/**
 * The Confluence Ampoule: a refillable Emberglass flask of one essence, 1,000 mB (four doses). A GT canner, a tank or a
 * pipe fills it, since it's a Forge fluid container. Drink it for a dose; sneak-use to splash a dose over your team
 * nearby.
 */
public class ItemAmpoule extends ItemFluidContainer {

    public ItemAmpoule() {
        super(0, 1000);
        setUnlocalizedName("valiermagic.confluence_ampoule");
        setTextureName("valiermagic:confluence/confluence_ampoule");
        setMaxStackSize(1);
    }

    @Override
    public int fill(ItemStack container, FluidStack resource, boolean doFill) {
        if (Essences.of(resource) == null) return 0; // essences only
        return super.fill(container, resource, doFill);
    }

    @Override
    public EnumAction getItemUseAction(ItemStack s) {
        return EnumAction.drink;
    }

    @Override
    public int getMaxItemUseDuration(ItemStack s) {
        return 32;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        FluidStack f = getFluid(s);
        if (f == null || f.amount < Essences.DOSE) return s;
        if (p.isSneaking()) {
            if (!w.isRemote) {
                Essences.Essence e = Essences.of(f);
                if (e != null && Essences.dose(p, e, Essences.BASE_TICKS / 2, true) > 0) {
                    drain(s, Essences.DOSE, true);
                    w.playSoundAtEntity(p, "game.potion.smash", 0.8f, 1f);
                }
            }
            return s;
        }
        p.setItemInUse(s, getMaxItemUseDuration(s));
        return s;
    }

    @Override
    public ItemStack onEaten(ItemStack s, World w, EntityPlayer p) {
        FluidStack f = getFluid(s);
        Essences.Essence e = Essences.of(f);
        if (!w.isRemote && e != null && f.amount >= Essences.DOSE) {
            Essences.dose(p, e, Essences.BASE_TICKS, false);
            drain(s, Essences.DOSE, true);
        }
        return s;
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        FluidStack f = getFluid(s);
        if (f == null || f.amount <= 0) {
            lines.add(StatCollector.translateToLocal("valiermagic.ampoule.empty"));
            return;
        }
        lines.add(f.getLocalizedName() + ": " + f.amount + " / 1000 mB");
        lines.add(StatCollector.translateToLocalFormatted("valiermagic.ampoule.doses", f.amount / Essences.DOSE));
    }
}
