package com.valier.magic.confluence.crops.cropsnh;

import java.awt.Color;

import com.gtnewhorizon.cropsnh.crops.abstracts.CropOreBerry;

/**
 * A Valier Magic oreberry: CropsNH's oreberry base (stone soil, the oreberry seed shape), with Valier Magic's names,
 * art, creator, tier and growth time. Its id is {@code <material>OreBerry}. Loaded only when CropsNH is.
 */
public class ValierOreBerry extends CropOreBerry {

    private final String texture;
    private final int tier, growth;

    public ValierOreBerry(String material, int primary, int secondary, String texture, int tier, int growth) {
        super(material, new Color(primary), new Color(secondary));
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
