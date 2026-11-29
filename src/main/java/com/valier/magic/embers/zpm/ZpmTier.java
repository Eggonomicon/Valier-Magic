package com.valier.magic.embers.zpm;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;

import com.valier.magic.embers.EmbersTier;

import cpw.mods.fml.common.FMLCommonHandler;

/**
 * The ZPM age of Valier Embers (the Embers half; Sorcery builds its own):
 * <ul>
 * <li>the <b>Ember Infusion Matrix</b>, the top of Embers' alchemy: a 3x3 multiblock that infuses forged parts, ember
 * cores and cored tools with traits in batches, for Aspect Ash and ember ({@link TileInfusionMatrix},
 * {@link InfusionRecipes});</li>
 * <li><b>starlit circuit parts</b> (Capacitor, Lattice, Resonator), forged in the Astral Forge from ZPM circuits, Nova
 * alloy and liquid starlight, used only in Valier Magic's ZPM machine recipes;</li>
 * <li>the tier-7 <b>Socket Frame</b> (socket tier VIII), every augment raised to ZPM, the <b>naquadah runes</b> (Storm,
 * Stillwater);</li>
 * <li>forged tools: <b>Nova alloy</b> heads and trait, and the <b>ember core</b>, a fourth part with a trait slot
 * ({@code ToolParts.CORE}, an additive extension of the forged API).</li>
 * </ul>
 * Own files: lang {@code embers_zpm.lang}, config {@code embers.zpm}, self-tests {@code embers.zpm.*}, research on the
 * Ember tab (columns 48 to 52), NEI pages for the Matrix and the Astral Forge. Loaded by {@link EmbersTier#loaded()}.
 */
public class ZpmTier implements EmbersTier {

    public ZpmTier() {}

    @Override
    public void register(Configuration config) {
        ZpmConfig.load(config);
        ZpmContent.register();
        MinecraftForge.EVENT_BUS.register(ZpmEvents.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(ZpmEvents.INSTANCE);
    }

    @Override
    public void postInit() {
        ZpmRecipes.register();
        ZpmResearch.register();
    }

    @Override
    public void selfTests() {
        ZpmTests.register();
    }

    @Override
    public void nei() {
        com.valier.magic.embers.nei.ZpmNeiHandlers.register();
    }

    @Override
    public void devShots() {
        com.valier.magic.embers.zpm.client.ZpmDevShots.add();
    }
}
