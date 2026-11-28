package com.valier.magic.sorcery.socket;

import net.minecraft.item.ItemStack;

import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.ValierSorcery;

/**
 * Valier Sorcery's socketables on the core socket framework. So far the Starlit Crystal (GEM); constellation-attuned
 * gems follow with the Attunement Altar.
 */
public final class SorcerySockets {

    private SorcerySockets() {}

    public static final String STARLIT = "sorcery.starlit_crystal";
    public static SocketType starlit;

    /** preInit, after Sorcery's items exist. */
    public static void register() {
        starlit = SocketTypes
            .register(new SocketType(STARLIT, SocketKind.GEM, SorceryItems.starlitCrystal, new StarlitCrystalEffect()));
        for (com.valier.magic.sorcery.sky.Constellation c : com.valier.magic.sorcery.sky.Constellations.ALL)
            SocketTypes.register(
                new SocketType(
                    ItemConstellationGem.socketId(c),
                    SocketKind.GEM,
                    SorceryItems.gems[c.index],
                    new ConstellationGemEffect(c)));
        ValierSorcery.LOG.info("Sorcery socketables registered: {} and 16 constellation gems", STARLIT);
    }

    public static ItemStack crystal(int tier) {
        return new ItemStack(SorceryItems.starlitCrystal, 1, tier);
    }

    /**
     * GregTech assembler recipes that raise a Starlit Crystal one tier at the next voltage: MV with Starmetal plates
     * (Sorcery's metal) and a good circuit, HV with stainless steel plates and an advanced circuit. postInit.
     */
    public static void gregTechRecipes() {
        Gt.add(1, "plateStarmetal", "circuitGood", 120, 15);
        Gt.add(2, "plateStainlessSteel", "circuitAdvanced", 480, 20);
    }

    static final class Gt {

        static void add(int from, String plates, String circuit, int eut, int seconds) {
            if (net.minecraftforge.oredict.OreDictionary.getOres(plates)
                .isEmpty()
                || net.minecraftforge.oredict.OreDictionary.getOres(circuit)
                    .isEmpty()) {
                ValierSorcery.LOG
                    .warn("No {} or {}: Starlit Crystal tier {} -> {} recipe skipped", plates, circuit, from, from + 1);
                return;
            }
            ItemStack plate = net.minecraftforge.oredict.OreDictionary.getOres(plates)
                .get(0)
                .copy();
            plate.stackSize = 4;
            ItemStack chip = net.minecraftforge.oredict.OreDictionary.getOres(circuit)
                .get(0)
                .copy();
            chip.stackSize = 1;
            gregtech.api.enums.GTValues.RA.stdBuilder()
                .itemInputs(crystal(from), plate, chip)
                .itemOutputs(crystal(from + 1))
                .duration(seconds * 20)
                .eut(eut)
                .addTo(gregtech.api.recipe.RecipeMaps.assemblerRecipes);
        }
    }
}
