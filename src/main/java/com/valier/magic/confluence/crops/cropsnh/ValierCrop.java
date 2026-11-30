package com.valier.magic.confluence.crops.cropsnh;

import java.awt.Color;

import com.gtnewhorizon.cropsnh.crops.abstracts.NHCropCard;

/**
 * A Valier Magic CropsNH crop: CropsNH's own crop base, with Valier Magic's names ({@code valiermagic.crop.<id>}), art
 * ({@code <texture>1..4}), creator, tier and growth time. Loaded only when CropsNH is.
 */
public class ValierCrop extends NHCropCard {

    private final String texture;
    private final int tier, growth;

    /**
     * @param id      CropsNH's id (unique in the pack; Valier Magic's start with "valier")
     * @param texture the icon path before the stage number, e.g. {@code valiermagic:sorcery/crops/petrastra/}
     * @param tier    CropsNH's crop tier (1 to 16; it sets how hard the crop is to breed)
     * @param growth  growth points to mature
     */
    public ValierCrop(String id, int primary, int secondary, String texture, int tier, int growth) {
        super(id, new Color(primary), new Color(secondary));
        this.texture = texture;
        this.tier = tier;
        this.growth = growth;
    }

    @Override
    public String getUnlocalizedName() {
        return "valiermagic.crop." + internalId;
    }

    @Override
    protected String getBaseTexturePath() {
        return texture;
    }

    @Override
    public String getCreator() {
        return "Valier Magic";
    }

    @Override
    public int getTier() {
        return tier;
    }

    @Override
    public int getGrowthDuration() {
        return growth;
    }
}
