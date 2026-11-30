package com.valier.magic.sorcery.crops;

import net.minecraft.item.ItemStack;
import net.minecraftforge.common.BiomeDictionary;

import com.gtnewhorizon.cropsnh.api.CropsNHCrops;
import com.gtnewhorizon.cropsnh.api.CropsNHMutationPools;
import com.valier.magic.confluence.crops.cropsnh.CropsNHBridge;
import com.valier.magic.confluence.crops.cropsnh.ValierCrop;
import com.valier.magic.confluence.crops.cropsnh.ValierOreBerry;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.item.ItemComponent;
import com.valier.magic.sorcery.item.ItemRockCrystal;

/**
 * The three Sorcery crops, registered with CropsNH (only loaded when CropsNH is):
 * <ul>
 * <li><b>Starmetal Oreberry</b> (iron touched by the sky): Iron Oreberry and Shimmerleaf; a Block of Starmetal under
 * it;
 * one Starmetal Oreberry a harvest, which smelts to a Starmetal nugget.</li>
 * <li><b>Aquamarina</b>: Sapphirum and Glowing Coral; a Block of Aquamarine under it; one Aquamarine Sliver (nine make
 * an Aquamarine).</li>
 * <li><b>Petrastra</b>: Diareed and Stone Lily; a Block of Rock Crystal under it; one small Rock Crystal (size 40 of
 * 400, so mining stays better).</li>
 * </ul>
 */
public final class SorceryCropCards {

    /** The crops' ids before CropsNH's {@code cropsnh:} prefix (the full id is what seeds carry). */
    public static final String STARMETAL = "valierStarmetalOreBerry", AQUAMARINA = "valierAquamarina",
        PETRASTRA = "valierPetrastra";
    /** Petrastra's crystal: small, so a mined crystal stays better. */
    public static final int PETRASTRA_SIZE = 40, PETRASTRA_PURITY = 30;

    private SorceryCropCards() {}

    static void register() {
        ValierOreBerry starmetal = new ValierOreBerry(
            "valierStarmetal",
            0x4048BE,
            0x2A3150,
            "valiermagic:sorcery/crops/starmetal_oreberry/",
            6,
            6000);
        starmetal.addDrop(ItemComponent.make(ItemComponent.STARMETAL_OREBERRY, 1), 10000);
        starmetal.addSubSoilRequirement(CropsNHBridge.subSoil("valierStarmetal", null, "blockStarmetal"));
        starmetal.addLikedBiomes(BiomeDictionary.Type.MAGICAL, BiomeDictionary.Type.MOUNTAIN);
        CropsNHBridge.register(starmetal);
        CropsNHBridge
            .pools(starmetal, CropsNHMutationPools.ORE_BERRY, CropsNHMutationPools.METALLIC, CropsNHMutationPools.BLUE);
        CropsNHBridge.breed(starmetal, CropsNHCrops.IronOreBerry, CropsNHCrops.Shimmerleaf);

        ValierCrop aquamarina = new ValierCrop(
            AQUAMARINA,
            0x5AD2BE,
            0x2E7A70,
            "valiermagic:sorcery/crops/aquamarina/",
            4,
            3600);
        aquamarina.addDrop(ItemComponent.make(ItemComponent.AQUAMARINE_SLIVER, 1), 10000);
        aquamarina.addSubSoilRequirement(CropsNHBridge.subSoil("valierAquamarine", null, "blockAquamarine"));
        aquamarina.addLikedBiomes(BiomeDictionary.Type.OCEAN, BiomeDictionary.Type.BEACH);
        CropsNHBridge.register(aquamarina);
        CropsNHBridge.pools(
            aquamarina,
            CropsNHMutationPools.CRYSTALLINE,
            CropsNHMutationPools.WATERY,
            CropsNHMutationPools.BLUE);
        CropsNHBridge.breed(aquamarina, CropsNHCrops.Sapphirum, CropsNHCrops.GlowingCoral);

        ValierCrop petrastra = new ValierCrop(
            PETRASTRA,
            0xE2E8F4,
            0x807C78,
            "valiermagic:sorcery/crops/petrastra/",
            5,
            4800);
        petrastra.addDrop(
            ItemRockCrystal.withProps(
                new ItemStack(SorceryItems.rockCrystal),
                new ItemRockCrystal.Props(PETRASTRA_SIZE, PETRASTRA_PURITY, 0)),
            10000);
        petrastra.addSubSoilRequirement(CropsNHBridge.subSoil("valierRockCrystal", null, "blockRockCrystal"));
        petrastra.addLikedBiomes(BiomeDictionary.Type.MOUNTAIN, BiomeDictionary.Type.HILLS);
        CropsNHBridge.register(petrastra);
        CropsNHBridge.pools(petrastra, CropsNHMutationPools.CRYSTALLINE, CropsNHMutationPools.WHITE);
        CropsNHBridge.breed(petrastra, CropsNHCrops.Diareed, CropsNHCrops.StoneLily);
    }
}
