package com.valier.magic.embers.uxv;

import net.minecraftforge.common.config.Configuration;

import com.valier.magic.embers.EmbersTier;

/**
 * The UXV age of Valier Embers (GT tier 13), the last tier and the endgame: the Eternal Forge (the last ember source,
 * no fuel, holding the Eternal Store), the Stellar Hearth (ember and starlight into UXV power), the Confluence
 * Ascendant (four socket hosts that wake every hybrid set), socket tier XIV (the tier-13 Socket Frame), the runes of
 * Nova, Hearth and Eternity, every augment raised to UXV, and for forged tools Starmatter Eventide and Confluent
 * Magmatter parts, the confluence core and the Last Hammer. Loaded by {@link EmbersTier#loaded()}.
 * <p>
 * Its own files: lang {@code embers_uxv.lang}, config {@code embers.uxv}, self-tests {@code embers.uxv.*}, research on
 * the Ember tab (columns 96 to 104, with Ascension, the capstone), the NEI page of the Stellar Hearth and the Eternal
 * Forge, the dev shot {@code embers-uxv-1-scene.png}.
 */
public class UxvTier implements EmbersTier {

    public UxvTier() {}

    @Override
    public void register(Configuration config) {
        UxvConfig.load(config);
        UxvContent.register();
    }

    @Override
    public void postInit() {
        UxvRecipes.register();
        UxvResearch.register();
    }

    @Override
    public void selfTests() {
        UxvTests.register();
    }

    @Override
    public void nei() {
        com.valier.magic.embers.nei.UxvNeiHandlers.register();
    }

    @Override
    public void devShots() {
        com.valier.magic.embers.uxv.client.UxvDevShots.add();
    }
}
