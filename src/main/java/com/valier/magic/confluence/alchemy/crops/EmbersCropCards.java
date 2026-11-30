package com.valier.magic.confluence.alchemy.crops;

import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.common.BiomeDictionary;

import org.apache.commons.lang3.tuple.Pair;

import com.gtnewhorizon.cropsnh.api.CropsNHCrops;
import com.gtnewhorizon.cropsnh.api.CropsNHMutationPools;
import com.gtnewhorizon.cropsnh.api.ICropStickTile;
import com.gtnewhorizon.cropsnh.api.IMachineGrowthRequirement;
import com.gtnewhorizon.cropsnh.api.ISeedData;
import com.gtnewhorizon.cropsnh.api.IWorldGrowthRequirement;
import com.valier.magic.confluence.alchemy.EmbersCrops;
import com.valier.magic.confluence.crops.cropsnh.CropsNHBridge;
import com.valier.magic.confluence.crops.cropsnh.ValierCrop;
import com.valier.magic.confluence.crops.cropsnh.ValierOreBerry;
import com.valier.magic.embers.Content;

import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

/**
 * Embers' three CropsNH crops (1.2; this class loads only when CropsNH is):
 * <ul>
 * <li><b>Dawnstone Oreberry</b>: Copper Oreberry and Gold Oreberry; a block of Dawnstone under it; one Dawnstone
 * Oreberry a harvest, which smelts into a Dawnstone nugget.</li>
 * <li><b>Emberina</b>: Ember Moss and Cinderpearl; a Block of Ember Crystal under it; one Ember Shard a harvest.</li>
 * <li><b>Quintessence Bloom</b> (both arts): Emberina and the Starmetal Oreberry; a Quintessence Cluster under it and
 * the
 * open sky above (GT crop machines grow it anyway); a Quintessence Petal (16 mB) a harvest.</li>
 * </ul>
 */
public final class EmbersCropCards {

    public static final String DAWNSTONE = "valierDawnstoneOreBerry", EMBERINA = "valierEmberina",
        BLOOM = "valierQuintessenceBloom";

    private EmbersCropCards() {}

    /** The Quintessence Bloom's sky rule: the block above the crop sees the sky. */
    static final class OpenSky implements IWorldGrowthRequirement, IMachineGrowthRequirement {

        @Override
        public boolean canGrow(World w, ICropStickTile te, int x, int y, int z) {
            return w.canBlockSeeTheSky(x, y + 1, z);
        }

        @Override
        public boolean onlyPreventsHarvest() {
            return false;
        }

        @Override
        public boolean canGrow(ISeedData seed, IGregTechTileEntity machine, ItemStack[] inputs) {
            return true;
        }

        @Override
        public Pair<String, String[]> getUnlocalizedDescription() {
            return Pair.of("valiermagic.crop.need.sky", new String[0]);
        }
    }

    /** CropsNH's crop with this id ({@code NHCropCard} prefixes {@code cropsnh:}). */
    public static com.gtnewhorizon.cropsnh.api.ICropCard card(String id) {
        com.gtnewhorizon.cropsnh.api.ICropCard c = com.gtnewhorizon.cropsnh.farming.registries.CropRegistry.instance
            .get(id);
        return c != null ? c : com.gtnewhorizon.cropsnh.farming.registries.CropRegistry.instance.get("cropsnh:" + id);
    }

    public static void register() {
        ValierOreBerry dawn = new ValierOreBerry(
            "valierDawnstone",
            0xE89040,
            0x6A4020,
            "valiermagic:confluence/crops/dawnstone_oreberry/",
            5,
            6000);
        dawn.addDrop(new ItemStack(EmbersCrops.dawnstoneOreberry), 10000);
        dawn.addSubSoilRequirement(CropsNHBridge.subSoil("valierDawnstone", null, "blockDawnstone"));
        dawn.addLikedBiomes(BiomeDictionary.Type.HOT, BiomeDictionary.Type.MOUNTAIN);
        CropsNHBridge.register(dawn);
        CropsNHBridge
            .pools(dawn, CropsNHMutationPools.ORE_BERRY, CropsNHMutationPools.METALLIC, CropsNHMutationPools.ORANGE);
        CropsNHBridge.breed(dawn, CropsNHCrops.CopperOreBerry, CropsNHCrops.GoldOreBerry);

        ValierCrop emberina = new ValierCrop(
            EMBERINA,
            0xF06020,
            0x802010,
            "valiermagic:confluence/crops/emberina/",
            5,
            4800);
        emberina.addDrop(new ItemStack(Content.shardEmber), 10000);
        emberina.addSubSoilRequirement(CropsNHBridge.subSoil("valierEmberCrystal", null, "blockEmberCrystal"));
        emberina.addLikedBiomes(BiomeDictionary.Type.HOT, BiomeDictionary.Type.NETHER);
        CropsNHBridge.register(emberina);
        CropsNHBridge
            .pools(emberina, CropsNHMutationPools.FIERY, CropsNHMutationPools.FLOWER, CropsNHMutationPools.RED);
        CropsNHBridge.breed(emberina, CropsNHCrops.EmberMoss, CropsNHCrops.Cinderpearl);

        ValierCrop bloom = new ValierCrop(
            BLOOM,
            0xF0C850,
            0x80B0F0,
            "valiermagic:confluence/crops/quintessence_bloom/",
            8,
            9000);
        bloom.addDrop(new ItemStack(EmbersCrops.quintessencePetal), 10000);
        bloom.addSubSoilRequirement(CropsNHBridge.subSoil("valierQuintessence", null, "blockQuintessence"));
        bloom.addGrowthRequirement(new OpenSky());
        bloom.addLikedBiomes(BiomeDictionary.Type.MAGICAL, BiomeDictionary.Type.PLAINS);
        CropsNHBridge.register(bloom);
        CropsNHBridge
            .pools(bloom, CropsNHMutationPools.SHINY, CropsNHMutationPools.EMISSIVE, CropsNHMutationPools.YELLOW);
        com.gtnewhorizon.cropsnh.api.ICropCard starmetal = card("valierStarmetalOreBerry");
        if (starmetal != null) CropsNHBridge.breed(bloom, emberina, starmetal);
    }
}
