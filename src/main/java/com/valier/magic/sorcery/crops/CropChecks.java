package com.valier.magic.sorcery.crops;

import java.util.Arrays;
import java.util.function.BiConsumer;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

import com.gtnewhorizon.cropsnh.api.CropsNHCrops;
import com.gtnewhorizon.cropsnh.api.ICropCard;
import com.gtnewhorizon.cropsnh.api.ICropMutation;
import com.gtnewhorizon.cropsnh.api.IGrowthRequirement;
import com.gtnewhorizon.cropsnh.farming.registries.CropRegistry;
import com.gtnewhorizon.cropsnh.farming.registries.MutationRegistry;
import com.gtnewhorizon.cropsnh.farming.requirements.SubSoilRequirement;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.block.BlockCrystalStorage;
import com.valier.magic.sorcery.item.ItemComponent;
import com.valier.magic.sorcery.item.ItemRockCrystal;

/** The CropsNH half of {@code sorcery.crops} (only loaded when CropsNH is). */
final class CropChecks {

    private CropChecks() {}

    static void run(BiConsumer<Boolean, String> check) {
        crop(
            check,
            SorceryCropCards.STARMETAL,
            "Starmetal Oreberry",
            oreBlock("blockStarmetal"),
            CropsNHCrops.IronOreBerry,
            CropsNHCrops.Shimmerleaf,
            ItemComponent.make(ItemComponent.STARMETAL_OREBERRY, 1));
        crop(
            check,
            SorceryCropCards.AQUAMARINA,
            "Aquamarina",
            new ItemStack(SorceryBlocks.crystalStorage, 1, BlockCrystalStorage.AQUAMARINE),
            CropsNHCrops.Sapphirum,
            CropsNHCrops.GlowingCoral,
            ItemComponent.make(ItemComponent.AQUAMARINE_SLIVER, 1));
        crop(
            check,
            SorceryCropCards.PETRASTRA,
            "Petrastra",
            new ItemStack(SorceryBlocks.crystalStorage, 1, BlockCrystalStorage.ROCK_CRYSTAL),
            CropsNHCrops.Diareed,
            CropsNHCrops.StoneLily,
            null);
        ICropCard p = card(SorceryCropCards.PETRASTRA);
        ItemStack crystal = p == null || p.getDropTable()
            .isEmpty() ? null
                : p.getDropTable()
                    .keySet()
                    .iterator()
                    .next();
        ItemRockCrystal.Props props = ItemRockCrystal.get(crystal);
        check.accept(
            props != null && props.size == SorceryCropCards.PETRASTRA_SIZE && props.size <= 50,
            "Petrastra gives a small Rock Crystal (size " + (props == null ? "?" : props.size) + " of 400)");
    }

    static void crop(BiConsumer<Boolean, String> check, String id, String name, ItemStack below, ICropCard a,
        ICropCard b, ItemStack drop) {
        ICropCard c = card(id);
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
        if (drop != null) {
            boolean has = false;
            for (ItemStack s : c.getDropTable()
                .keySet()) if (s.isItemEqual(drop)) has = true;
            check.accept(
                has && c.getDropTable()
                    .size() == 1,
                name + ": gives " + drop.getDisplayName() + ", and only that");
        }
        check.accept(
            c.getDuplicationCatalysts()
                .isEmpty(),
            name + ": no ore duplication");
    }

    /** CropsNH's crop with this id ({@code NHCropCard} prefixes {@code cropsnh:}). */
    static ICropCard card(String id) {
        ICropCard c = CropRegistry.instance.get(id);
        return c != null ? c : CropRegistry.instance.get("cropsnh:" + id);
    }

    static ItemStack oreBlock(String ore) {
        java.util.List<ItemStack> l = net.minecraftforge.oredict.OreDictionary.getOres(ore);
        return l.isEmpty() ? null : l.get(0);
    }
}
