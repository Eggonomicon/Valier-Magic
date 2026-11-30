package com.valier.magic.sorcery.fluid;

import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.magic.sorcery.item.ItemComponent;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The fractions of liquid starlight (1.2, the GT route of the alchemy loop): GT's Distillation Tower splits liquid
 * starlight in bulk into the Dawn Fraction (the five major constellations), the Dusk Fraction (the weak seven) and,
 * from
 * EV, the Midnight Fraction (the minor four), with a little Stardust; the Distillery gives one fraction at a time. Only
 * magic goes further: the Star Retort and the Athanor turn a fraction into one constellation's salt while it is in the
 * sky. Fluids without blocks; GT cells, tanks, pipes and AE2 carry them.
 */
public final class StarFractions {

    private StarFractions() {}

    public static Fluid dawn, dusk, midnight;

    public static void register() {
        dawn = fluid("dawnfraction", 0xF6D58A);
        dusk = fluid("duskfraction", 0x8A7BE0);
        midnight = fluid("midnightfraction", 0x2A2F6E);
        if (cpw.mods.fml.common.FMLCommonHandler.instance()
            .getSide()
            .isClient()) MinecraftForge.EVENT_BUS.register(new Icons());
    }

    static Fluid fluid(String name, int colour) {
        Fluid f = new Fluid(name).setLuminosity(10)
            .setDensity(900)
            .setViscosity(800)
            .setTemperature(280)
            .setUnlocalizedName("valiersorcery." + name);
        if (!FluidRegistry.registerFluid(f)) f = FluidRegistry.getFluid(name);
        return f;
    }

    public static FluidStack stack(Fluid f, int mB) {
        return new FluidStack(f, mB);
    }

    /** The GT recipes (postInit). Numbers are tunable; every step loses some starlight, so nothing loops. */
    public static void recipes() {
        if (!Loader.isModLoaded("gregtech")) return;
        ItemStack dust = ItemComponent.make(ItemComponent.STARDUST, 1);
        gregtech.api.enums.GTValues.RA.stdBuilder()
            .itemInputs(gregtech.api.util.GTUtility.getIntegratedCircuit(1))
            .fluidInputs(SorceryFluids.stack(1000))
            .fluidOutputs(stack(dawn, 450), stack(dusk, 300))
            .itemOutputs(dust)
            .duration(200)
            .eut(gregtech.api.enums.TierEU.RECIPE_HV)
            .addTo(gregtech.api.recipe.RecipeMaps.distillationTowerRecipes);
        gregtech.api.enums.GTValues.RA.stdBuilder()
            .itemInputs(gregtech.api.util.GTUtility.getIntegratedCircuit(2))
            .fluidInputs(SorceryFluids.stack(1000))
            .fluidOutputs(stack(dawn, 400), stack(dusk, 300), stack(midnight, 100))
            .itemOutputs(dust)
            .duration(240)
            .eut(gregtech.api.enums.TierEU.RECIPE_EV)
            .addTo(gregtech.api.recipe.RecipeMaps.distillationTowerRecipes);
        distillery(1, dawn, 300, gregtech.api.enums.TierEU.RECIPE_MV);
        distillery(2, dusk, 200, gregtech.api.enums.TierEU.RECIPE_MV);
        distillery(3, midnight, 60, gregtech.api.enums.TierEU.RECIPE_EV);
    }

    static void distillery(int circuit, Fluid out, int mB, long eut) {
        gregtech.api.enums.GTValues.RA.stdBuilder()
            .itemInputs(gregtech.api.util.GTUtility.getIntegratedCircuit(circuit))
            .fluidInputs(SorceryFluids.stack(1000))
            .fluidOutputs(stack(out, mB))
            .duration(160)
            .eut(eut)
            .addTo(gregtech.api.recipe.RecipeMaps.distilleryRecipes);
    }

    /** Client: the fractions' still and flowing icons (they have no blocks). */
    public static final class Icons {

        @SubscribeEvent
        @SideOnly(Side.CLIENT)
        public void stitch(TextureStitchEvent.Pre e) {
            if (e.map.getTextureType() != 0) return;
            for (Fluid f : new Fluid[] { dawn, dusk, midnight }) {
                net.minecraft.util.IIcon still = e.map.registerIcon("valiermagic:sorcery/" + f.getName() + "_still"),
                    flow = e.map.registerIcon("valiermagic:sorcery/" + f.getName() + "_flow");
                f.setIcons(still, flow);
            }
        }
    }
}
