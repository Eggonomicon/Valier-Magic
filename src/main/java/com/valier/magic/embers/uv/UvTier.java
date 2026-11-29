package com.valier.magic.embers.uv;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;

import com.valier.magic.embers.EmbersTier;

/**
 * The UV age of Valier Embers (both arts where they meet):
 * <ul>
 * <li><b>Starfire Reactor</b>, a 3x3 multiblock that fuses ember and starlight into GregTech power at UV, never
 * cheaper than the Ember Dynamo and Starlight Generator together, and stopping (no meltdown) when either runs
 * out;</li>
 * <li><b>cosmic sets</b> of four (two Embers socketables, two constellation gems) for the four-socket hosts of
 * UV;</li>
 * <li><b>socket tier IX</b>: the Eventide Socket Frame (tier 8), up to 8 sockets a host; every augment raised to
 * UV;</li>
 * <li><b>neutronium runes</b>: Eclipse (stronger at night) and Nadir (no falls, one rescue from the void);</li>
 * <li><b>Ember Charger Mk II</b>, which charges every ember item a player carries at once, and the <b>Grand
 * Cartridge</b>;</li>
 * <li><b>Eventide forged parts</b> with the nightfall trait (stronger with each kill at night).</li>
 * </ul>
 * Its own files: lang {@code embers_uv.lang}, config {@code embers.uv}, self-tests {@code embers.uv.*}, research on
 * the Ember tab (columns 56-60), NEI pages and a dev-client shot. Loaded by {@link EmbersTier#loaded()}.
 */
public class UvTier implements EmbersTier {

    public UvTier() {}

    @Override
    public void register(Configuration config) {
        UvConfig.load(config);
        UvContent.register();
        MinecraftForge.EVENT_BUS.register(UvEvents.INSTANCE);
    }

    @Override
    public void init() {
        UvRecipes.crafting();
    }

    @Override
    public void postInit() {
        UvRecipes.machines();
        UvResearch.register();
    }

    @Override
    public void selfTests() {
        UvTests.register();
    }

    @Override
    public void nei() {
        com.valier.magic.embers.nei.UvNeiHandlers.register();
    }

    @Override
    public void devShots() {
        com.valier.magic.embers.uv.client.UvDevShots.add();
    }
}
