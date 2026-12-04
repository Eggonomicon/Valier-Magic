package com.valier.magic.forgecraft.gt;

import java.util.UUID;

import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.FluidStack;

import com.mojang.authlib.GameProfile;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.forgecraft.ForgeAges;
import com.valier.magic.forgecraft.ForgedGear;
import com.valier.magic.forgecraft.ItemBrace;
import com.valier.magic.forgecraft.ItemLining;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;

import gregtech.api.hazards.Hazard;
import gregtech.api.hazards.HazardProtection;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

/**
 * {@code forge.gt} (1.7): Forgecraft against GregTech in the pack. Each brace's recipe holds every input of the GT
 * frame it copies (frames swapped for braces), at that frame's voltage and time or more; the UHV brace takes 96 ZPM
 * braces where the Infinity frame takes 32 of each ZPM frame. Sealed linings answer GT's own hazard check, and only for
 * a full set. Linings, cores and patterns have recipes.
 */
public final class GtForgeTests {

    private GtForgeTests() {}

    public static void register() {
        SelfTests.register("forge.gt", Step::new);
    }

    /** How many of a stack's kind a recipe takes (brace items by tier; others by GT's stack match). */
    static int amount(ItemStack[] in, ItemStack want) {
        int n = 0;
        for (ItemStack s : in) if (s != null && GTUtility.areStacksEqual(s, want, true)) n += s.stackSize;
        return n;
    }

    static final class Step extends SelfTestStep {

        @Override
        public void begin() {
            for (int t = 1; t <= ForgeAges.BRACES; t++) {
                GTRecipe f = GtForge.FRAME[t], b = GtForge.BRACE[t];
                check(
                    f != null && b != null,
                    "the " + ItemBrace.NAMES[t - 1].toUpperCase()
                        + " brace has a recipe, copied from GT's "
                        + GtForge.COPY[t]);
                if (f == null || b == null) continue;
                boolean holds = true;
                for (ItemStack s : f.mInputs) {
                    if (s == null || GTUtility.isAnyIntegratedCircuit(s)) continue;
                    int frameTier = GtForge.braceFor(s);
                    ItemStack want = frameTier > 0 ? ItemBrace.of(frameTier) : s;
                    int need = frameTier > 0 ? countFrames(f.mInputs, frameTier) : amount(f.mInputs, s);
                    if (amount(b.mInputs, want) < need) holds = false;
                }
                boolean fluids = true;
                if (f.mFluidInputs != null) for (FluidStack x : f.mFluidInputs) {
                    if (x == null) continue;
                    boolean found = false;
                    for (FluidStack y : b.mFluidInputs)
                        if (y != null && y.isFluidEqual(x) && y.amount >= x.amount) found = true;
                    fluids &= found;
                }
                check(
                    holds && fluids && b.mEUt >= f.mEUt && b.mDuration >= f.mDuration,
                    "it costs at least GT's frame: every input (" + b.mInputs.length
                        + " stacks), fluids, "
                        + b.mEUt
                        + " EU/t, "
                        + b.mDuration
                        + " ticks");
            }
            GTRecipe uhv = GtForge.BRACE[4];
            check(
                uhv != null && amount(uhv.mInputs, ItemBrace.of(3)) == 96,
                "the UHV brace takes 96 ZPM braces, as the Infinity frame takes 32 of each ZPM frame");
            check(
                GtForge.liningRecipes == 5 && GtForge.partRecipes > 40 && GtForge.forgeRecipes >= 10,
                "sealed linings, parts, cores and patterns have recipes (" + GtForge.partRecipes + " parts)");
            // GT's own hazard check: a set sealed against biological hazards, and one piece short
            FakePlayer p = FakePlayerFactory.get(
                TestArea.overworld(),
                new GameProfile(UUID.fromString("00000000-0000-4000-8000-00000000f018"), "[ForgeGT]"));
            for (int t = 0; t < 4; t++) p.inventory.armorInventory[3 - t] = ForgedGear.armour(
                ToolParts.make(ToolParts.PLATING_HELMET + t, "Steel"),
                ItemLining.of(ItemLining.BIO),
                ToolParts.make(ToolParts.FITTINGS, "Steel"));
            check(
                HazardProtection.isWearingFullBioHazmat(p) && !HazardProtection.isWearingFullRadioHazmat(p),
                "four biologically sealed pieces pass GT's biohazard check, and only that one");
            p.inventory.armorInventory[0] = ForgedGear.armour(
                ToolParts.make(ToolParts.PLATING_BOOTS, "Steel"),
                ItemLining.of(ItemLining.WOOL),
                ToolParts.make(ToolParts.FITTINGS, "Steel"));
            check(
                !HazardProtection.isWearingFullHazmatAgainst(p, Hazard.BIOLOGICAL),
                "with wool-lined boots the set is not sealed");
            for (int t = 0; t < 4; t++) p.inventory.armorInventory[t] = null;
            check(
                GtForge.traitMetals > 20 && GtForge.traitsGiven >= GtForge.traitMetals,
                "GT metals given traits from their data (" + GtForge.traitMetals + ")");
            done();
        }

        /** How many GT frames of a brace tier a frame recipe takes. */
        static int countFrames(ItemStack[] in, int tier) {
            int n = 0;
            for (ItemStack s : in) if (s != null && GtForge.braceFor(s) == tier) n += s.stackSize;
            return n;
        }
    }
}
