package com.valier.magic.embers.uhv;

import net.minecraftforge.common.config.Configuration;

import com.valier.magic.embers.EmbersTier;

/**
 * The UHV age of Valier Embers (GT tier 9): the Ember Singularity (a billion ember in one store), the second Dawn
 * Reactor (the late ember source, starlight-cooled), socket tier X (the tier-9 Socket Frame), the cosmic runes (Aeon,
 * Hollow), four constellation sets of five across both arts, every augment raised to UHV, and for forged tools Cosmic
 * Sunsteel parts and the fifth part, the starlight core. Loaded by {@link EmbersTier#loaded()}.
 * <p>
 * Its own files: lang {@code embers_uhv.lang}, config {@code embers.uhv}, self-tests {@code embers.uhv.*}, research on
 * the Ember tab (columns 64 to 68), the NEI page of the reactor's fuels, the dev shot {@code embers-uhv-1-scene.png}.
 */
public class UhvTier implements EmbersTier {

    public UhvTier() {}

    @Override
    public void register(Configuration config) {
        UhvConfig.load(config);
        UhvContent.register();
    }

    @Override
    public void postInit() {
        UhvRecipes.register();
        UhvResearch.register();
    }

    @Override
    public void selfTests() {
        UhvTests.register();
    }

    @Override
    public void nei() {
        com.valier.magic.embers.nei.UhvNeiHandlers.register();
    }

    @Override
    public void devShots() {
        com.valier.magic.embers.uhv.client.UhvDevShots.add();
    }
}
