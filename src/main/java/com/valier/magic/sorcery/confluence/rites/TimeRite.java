package com.valier.magic.sorcery.confluence.rites;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import com.valier.magic.confluence.ICircle;
import com.valier.magic.confluence.RiteInfo;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.sorcery.confluence.sky.SkyRites;

/**
 * Dawncall and Duskcall (IV, ring III, Workings): after 20 seconds the dimension's time moves forward to the next dawn
 * or dusk (never back, so nothing that counts days breaks). Server rules ({@link SkyRites}): open sky, the time switch
 * on, the dimension's 30-minute cooldown over.
 */
final class TimeRite extends SorceryRite {

    final boolean dawn;

    TimeRite(boolean dawn) {
        super(dawn ? "sorcery.dawncall" : "sorcery.duskcall", RiteKind.WORKING, 5, 3);
        this.dawn = dawn;
    }

    ItemStack centreFocus() {
        return focus(dawn ? "dawn_focus" : "dusk_focus");
    }

    @Override
    public boolean matches(ItemStack centre, List<ItemStack> foci) {
        return same(centre, centreFocus()) && plinthsEmpty(foci);
    }

    @Override
    public double ember(ICircle c) {
        return workingEmber(tier);
    }

    @Override
    public double starlight(ICircle c) {
        return workingEmber(tier) / 16;
    }

    @Override
    public int quintessence(ICircle c) {
        return workingQuint(tier);
    }

    @Override
    public String blocked(ICircle c, EntityPlayer starter) {
        if (!c.skyAbove()) return (dawn ? "Dawncall" : "Duskcall") + " needs open sky above the stone";
        return SkyRites.timeBlocked(c.world());
    }

    @Override
    public int ticks() {
        return workTicks();
    }

    @Override
    public void begin(ICircle c) {}

    @Override
    public void finish(ICircle c) {
        if (SkyRites.timeBlocked(c.world()) != null) return; // another circle moved it first: nothing (mild)
        SkyRites.callTime(c.world(), dawn, who(c));
    }

    @Override
    public RiteInfo info() {
        return RiteInfo.of(centreFocus())
            .withConditions("valiermagic.rite.timecall.conditions");
    }
}
