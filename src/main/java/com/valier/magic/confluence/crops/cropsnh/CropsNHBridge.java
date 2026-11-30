package com.valier.magic.confluence.crops.cropsnh;

import com.gtnewhorizon.cropsnh.api.ICropCard;
import com.gtnewhorizon.cropsnh.farming.mutation.CropMutation;
import com.gtnewhorizon.cropsnh.farming.registries.CropRegistry;
import com.gtnewhorizon.cropsnh.farming.registries.MutationRegistry;
import com.gtnewhorizon.cropsnh.farming.requirements.SubSoilRequirement;
import com.valier.magic.confluence.crops.ConfluenceCrops;

/**
 * The few CropsNH calls Valier Magic's crops need, in one place: register a crop, put it in mutation pools, breed it
 * from two parents, and the block-under rule. Only called from {@link ConfluenceCrops#postInit()} registrations, so
 * only when CropsNH is loaded.
 */
public final class CropsNHBridge {

    private CropsNHBridge() {}

    /** Registers a crop with CropsNH (its numeric id and seed come from CropsNH). */
    public static <T extends ICropCard> T register(T card) {
        try {
            CropRegistry.instance.register(card);
        } catch (Exception e) { // DuplicateCropPlantException: the id is taken
            throw new IllegalStateException("CropsNH crop " + card.getId() + " is already registered", e);
        }
        ConfluenceCrops.registered(card.getId());
        return card;
    }

    /** Puts a crop into CropsNH mutation pools ({@code CropsNHMutationPools}: "blue", "oreBerry", "crystalline"...). */
    public static void pools(ICropCard card, String... pools) {
        MutationRegistry.instance.register(card, pools);
    }

    /** A fixed mutation: {@code a} and {@code b} side by side can breed {@code output}. */
    public static CropMutation breed(ICropCard output, ICropCard a, ICropCard b) {
        CropMutation m = new CropMutation(output, a, b);
        m.register();
        return m;
    }

    /**
     * The block-under rule for a material ("Needs a block of ... under it"): the named sub-soil, matched by ore
     * dictionary name (for example {@code blockStarmetal}), and by GT's ore blocks of the GT material when given. Its
     * description is the lang key {@code cropsnh_growthReq.subSoil.<name>}.
     */
    public static SubSoilRequirement subSoil(String name, gregtech.api.enums.Materials gt, String... oreDict) {
        SubSoilRequirement r = SubSoilRequirement.get(name);
        if (oreDict.length > 0) r.addOreDict(oreDict);
        if (gt != null) r.addMaterial(gt);
        return r;
    }
}
