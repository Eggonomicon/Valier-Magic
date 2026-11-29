package com.valier.magic.embers.umv;

import net.minecraftforge.common.config.Configuration;

import com.valier.magic.embers.EmbersTier;

/**
 * The UMV age of Valier Embers (GT tier 12): the Rift Bore (ember from the void between dimensions, at any height in
 * any dimension, for EU or a Spacetime Catalyst), socket tier XIII (the tier-12 Socket Frame), the spacetime runes
 * (Before, After), the Spacetime armour whose four sets wake a fifth bonus (the set of sets, Worldline), every augment
 * raised to UMV, and for forged tools SpaceTime Astralite parts with the starborn trait. Loaded by
 * {@link EmbersTier#loaded()}.
 * <p>
 * Its own files: lang {@code embers_umv.lang}, config {@code embers.umv}, self-tests {@code embers.umv},
 * {@code embers.umv.gear} and {@code embers.umv.forged}, research on the Ember tab (columns 88 to 92), the NEI page of
 * the Rift Bore, the dev shot {@code embers-umv-1-scene.png}.
 */
public class UmvTier implements EmbersTier {

    public UmvTier() {}

    @Override
    public void register(Configuration config) {
        UmvConfig.load(config);
        UmvContent.register();
    }

    @Override
    public void postInit() {
        UmvRecipes.register();
        UmvResearch.register();
    }

    @Override
    public void selfTests() {
        UmvTests.register();
    }

    @Override
    public void nei() {
        com.valier.magic.embers.nei.UmvNeiHandlers.register();
    }

    @Override
    public void devShots() {
        com.valier.magic.embers.umv.client.UmvDevShots.add();
    }
}
