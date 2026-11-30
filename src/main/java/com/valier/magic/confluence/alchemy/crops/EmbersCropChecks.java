package com.valier.magic.confluence.alchemy.crops;

import java.util.Arrays;
import java.util.function.BiConsumer;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.gtnewhorizon.cropsnh.api.CropsNHCrops;
import com.gtnewhorizon.cropsnh.api.ICropCard;
import com.gtnewhorizon.cropsnh.api.ICropMutation;
import com.gtnewhorizon.cropsnh.api.IGrowthRequirement;
import com.gtnewhorizon.cropsnh.farming.registries.MutationRegistry;
import com.gtnewhorizon.cropsnh.farming.requirements.SubSoilRequirement;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.alchemy.EmbersCrops;
import com.valier.magic.embers.Content;

/** The CropsNH half of {@code confluence.crops} (loaded only with CropsNH): Embers' three crops. */
public final class EmbersCropChecks {

    private EmbersCropChecks() {}

    public static void run(BiConsumer<Boolean, String> check) {
        crop(
            check,
            EmbersCropCards.DAWNSTONE,
            "Dawnstone Oreberry",
            oreBlock("blockDawnstone"),
            CropsNHCrops.CopperOreBerry,
            CropsNHCrops.GoldOreBerry,
            new ItemStack(EmbersCrops.dawnstoneOreberry));
        crop(
            check,
            EmbersCropCards.EMBERINA,
            "Emberina",
            new ItemStack(EmbersCrops.emberCrystalBlock),
            CropsNHCrops.EmberMoss,
            CropsNHCrops.Cinderpearl,
            new ItemStack(Content.shardEmber));
        ICropCard emberina = EmbersCropCards.card(EmbersCropCards.EMBERINA),
            starmetal = EmbersCropCards.card("valierStarmetalOreBerry");
        if (emberina != null && starmetal != null) crop(
            check,
            EmbersCropCards.BLOOM,
            "Quintessence Bloom",
            new ItemStack(ConfluenceContent.cluster),
            emberina,
            starmetal,
            new ItemStack(EmbersCrops.quintessencePetal));
        else check
            .accept(EmbersCropCards.card(EmbersCropCards.BLOOM) != null, "the Quintessence Bloom is a CropsNH crop");
        ICropCard bloom = EmbersCropCards.card(EmbersCropCards.BLOOM);
        boolean sky = false;
        if (bloom != null) for (IGrowthRequirement r : bloom.getGrowthRequirements())
            if (r instanceof EmbersCropCards.OpenSky) sky = true;
        check.accept(sky, "the Quintessence Bloom needs the open sky");
    }

    static void crop(BiConsumer<Boolean, String> check, String id, String name, ItemStack below, ICropCard a,
        ICropCard b, ItemStack drop) {
        ICropCard c = EmbersCropCards.card(id);
        check.accept(c != null, name + " is a CropsNH crop (" + id + ")");
        if (c == null) return;
        String shown = StatCollector.translateToLocal(c.getUnlocalizedName());
        check.accept(name.equals(shown), name + ": its name (" + shown + ")");
        SubSoilRequirement soil = null;
        for (IGrowthRequirement r : c.getGrowthRequirements()) if (r instanceof SubSoilRequirement s) soil = s;
        check.accept(
            soil != null && below != null
                && soil.isValidSubSoil(below)
                && !soil.isValidSubSoil(new ItemStack(Blocks.stone)),
            name + ": needs its block under it (" + (below == null ? "none" : below.getDisplayName()) + "), not stone");
        boolean bred = false;
        for (ICropMutation m : MutationRegistry.instance.getPossibleDeterministicMutations(Arrays.asList(a, b)))
            if (m.getOutput() == c) bred = true;
        check.accept(bred, name + ": bred from " + a.getId() + " and " + b.getId());
        boolean has = false;
        for (ItemStack s : c.getDropTable()
            .keySet()) if (s.isItemEqual(drop)) has = true;
        check.accept(
            has && c.getDropTable()
                .size() == 1,
            name + ": gives " + drop.getDisplayName() + ", and only that");
        check.accept(
            c.getDuplicationCatalysts()
                .isEmpty(),
            name + ": no ore duplication");
    }

    static ItemStack oreBlock(String ore) {
        java.util.List<ItemStack> l = net.minecraftforge.oredict.OreDictionary.getOres(ore);
        return l.isEmpty() ? null : l.get(0);
    }
}
