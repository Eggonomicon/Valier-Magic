package com.valier.magic.material;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;

import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;

/**
 * {@code vmagic selftest core.materials}: Dawnstone and Starmetal are registered at their own Werkstoff ids (nothing
 * else uses 31740..31765); every GT part and the molten fluid exist and carry ore dictionary names; GT processes them
 * (macerator, bender, lathe, wiremill, fluid solidifier); Dawnstone comes from the LV mixer (copper + gold) and has no
 * alloy smelter route; Starmetal needs the electric blast furnace (MV) and doesn't smelt in a furnace.
 */
public final class MaterialSelfTest extends SelfTestStep {

    static final OrePrefixes[] PARTS = { OrePrefixes.dust, OrePrefixes.dustSmall, OrePrefixes.dustTiny,
        OrePrefixes.ingot, OrePrefixes.nugget, OrePrefixes.block, OrePrefixes.plate, OrePrefixes.stick,
        OrePrefixes.stickLong, OrePrefixes.bolt, OrePrefixes.screw, OrePrefixes.ring, OrePrefixes.gearGt,
        OrePrefixes.gearGtSmall, OrePrefixes.wireFine, OrePrefixes.foil };

    public static void register() {
        SelfTests.register("core.materials", MaterialSelfTest::new);
    }

    @Override
    public void begin() {
        try {
            run();
        } finally {
            done();
        }
    }

    private void run() {
        for (MagicMaterial m : MagicMaterial.values()) {
            check(
                MagicMaterials.ready(m),
                m.displayName + " is registered"
                    + (MagicMaterials.problem(m) == null ? "" : " (" + MagicMaterials.problem(m) + ")"));
        }
        // Werkstoff ids near ours, to see the range is really free.
        Map<Integer, String> near = new TreeMap<>();
        for (bartworks.system.material.Werkstoff w : bartworks.system.material.Werkstoff.werkstoffHashSet) {
            int id = w.getmID();
            if (id >= 31600 && id < 31900) near.put(id, w.getDefaultName());
        }
        log("Werkstoff ids 31600..31899 in use: " + near);
        boolean others = false;
        for (Map.Entry<Integer, String> e : near.entrySet()) {
            boolean ours = false;
            for (MagicMaterial m : MagicMaterial.values())
                ours |= m.id == e.getKey() && m.displayName.equals(e.getValue());
            if (e.getKey() >= 31740 && e.getKey() <= 31765 && !ours) others = true;
        }
        check(!others, "nothing else uses Valier Magic's Werkstoff ids 31740..31765");
        log("highest Werkstoff id in the pack: " + maxId());
        ageAlloys();

        for (MagicMaterial m : MagicMaterial.values()) {
            if (!MagicMaterials.ready(m)) continue;
            List<String> missing = new ArrayList<>(), noOre = new ArrayList<>();
            for (OrePrefixes p : PARTS) {
                ItemStack s = MagicMaterials.get(m, p, 1);
                if (s == null) {
                    missing.add(p.name());
                    continue;
                }
                if (!hasOre(MagicMaterials.ore(m, p), s)) noOre.add(MagicMaterials.ore(m, p));
            }
            check(
                missing.isEmpty(),
                m.displayName + ": all "
                    + PARTS.length
                    + " GT parts exist"
                    + (missing.isEmpty() ? "" : " (missing " + missing + ")"));
            check(
                noOre.isEmpty(),
                m.displayName + ": each part carries its ore dictionary name"
                    + (noOre.isEmpty() ? "" : " (missing " + noOre + ")"));
            FluidStack f = MagicMaterials.molten(m, 144);
            check(
                f != null && f.getFluid() != null && f.amount == 144,
                m.displayName + ": molten fluid ("
                    + (f == null ? "none"
                        : f.getFluid()
                            .getName())
                    + ")");
            ItemStack ingot = MagicMaterials.get(m, OrePrefixes.ingot, 1),
                dust = MagicMaterials.get(m, OrePrefixes.dust, 1), plate = MagicMaterials.get(m, OrePrefixes.plate, 1),
                rod = MagicMaterials.get(m, OrePrefixes.stick, 1),
                fine = MagicMaterials.get(m, OrePrefixes.wireFine, 1);
            check(
                has(RecipeMaps.maceratorRecipes, ingot, dust),
                m.displayName + ": macerator turns the ingot into dust");
            check(has(RecipeMaps.benderRecipes, ingot, plate), m.displayName + ": bender makes plates");
            check(
                has(RecipeMaps.latheRecipes, ingot, rod) || has(RecipeMaps.latheRecipes, null, rod),
                m.displayName + ": lathe makes rods");
            check(has(RecipeMaps.wiremillRecipes, null, fine), m.displayName + ": wiremill makes fine wire");
            check(
                hasFluidIn(RecipeMaps.fluidSolidifierRecipes, f, plate),
                m.displayName + ": fluid solidifier casts plates from molten metal");
        }

        if (MagicMaterials.ready(MagicMaterial.DAWNSTONE)) {
            ItemStack dust = MagicMaterials.get(MagicMaterial.DAWNSTONE, OrePrefixes.dust, 1);
            GTRecipe mix = find(RecipeMaps.mixerRecipes, null, dust);
            log("Dawnstone mixer: " + describe(mix));
            check(
                mix != null && mix.mEUt <= 30 && mix.mOutputs[0].stackSize == 2,
                "Dawnstone: the mixer makes 2 dust from copper and gold at LV or below");
            // 1.7.3: the real lookup, as a mixer does it (live: Dawnstone kept Tumbaga from being made)
            ItemStack cu = gregtech.api.util.GTOreDictUnificator
                .get(OrePrefixes.dust, gregtech.api.enums.Materials.Copper, 1),
                au = gregtech.api.util.GTOreDictUnificator.get(OrePrefixes.dust, gregtech.api.enums.Materials.Gold, 1);
            GTRecipe at22 = RecipeMaps.mixerRecipes.findRecipeQuery()
                .items(cu, au, gregtech.api.util.GTUtility.getIntegratedCircuit(22))
                .voltage(30)
                .find(),
                bare = RecipeMaps.mixerRecipes.findRecipeQuery()
                    .items(cu, au)
                    .voltage(30)
                    .find();
            check(
                makes(at22, dust) && !makes(bare, dust) && mix != null && circuitOf(mix) == 22,
                "Dawnstone: the mixer finds it from copper and gold with circuit 22 only (with 22: " + describe(at22)
                    + "; with none: "
                    + describe(bare)
                    + ")");
            GTRecipe tumbaga = null;
            for (GTRecipe r : RecipeMaps.mixerRecipes.getAllRecipes()) {
                if (r.mOutputs.length > 0 && r.mOutputs[0] != null && oreNamed(r.mOutputs[0], "dustTumbaga")) {
                    tumbaga = r;
                    break;
                }
            }
            if (tumbaga == null) log("Tumbaga isn't in the mixer here: its lookup isn't checked");
            else {
                ItemStack[] in = java.util.Arrays.stream(tumbaga.mInputs)
                    .filter(x -> x != null)
                    .toArray(ItemStack[]::new);
                GTRecipe got = RecipeMaps.mixerRecipes.findRecipeQuery()
                    .items(in)
                    .voltage(Integer.MAX_VALUE)
                    .find();
                check(
                    got == tumbaga,
                    "Tumbaga: its own inputs and circuit " + circuitOf(tumbaga)
                        + " find Tumbaga, not Dawnstone ("
                        + describe(got)
                        + ")");
            }
            check(
                MagicMaterials.disabledAlloyRecipes > 0,
                "Dawnstone: BartWorks' alloy smelter recipe was taken out (" + MagicMaterials.disabledAlloyRecipes
                    + ")");
            check(
                find(
                    RecipeMaps.alloySmelterRecipes,
                    null,
                    MagicMaterials.get(MagicMaterial.DAWNSTONE, OrePrefixes.ingot, 1)) == null,
                "Dawnstone: no alloy smelter route (the Steam Age keeps it Embers-only)");
        }
        if (MagicMaterials.ready(MagicMaterial.DUSKMETAL)) {
            GTRecipe mix = find(
                RecipeMaps.mixerRecipes,
                null,
                MagicMaterials.get(MagicMaterial.DUSKMETAL, OrePrefixes.dust, 1));
            log("Duskmetal mixer: " + describe(mix));
            check(
                mix != null && find(
                    RecipeMaps.mixerRecipes,
                    MagicMaterials.get(MagicMaterial.STARMETAL, OrePrefixes.dust, 1),
                    MagicMaterials.get(MagicMaterial.DUSKMETAL, OrePrefixes.dust, 1)) != null,
                "Duskmetal: the mixer makes it from Dawnstone and Starmetal dust");
        }
        if (MagicMaterials.ready(MagicMaterial.STARMETAL)) {
            ItemStack dust = MagicMaterials.get(MagicMaterial.STARMETAL, OrePrefixes.dust, 1);
            GTRecipe ebf = null;
            for (GTRecipe r : RecipeMaps.blastFurnaceRecipes.getAllRecipes())
                if (r.mInputs.length > 0 && same(r.mInputs[0], dust)) ebf = r;
            log("Starmetal blast furnace: " + describe(ebf));
            check(ebf != null && ebf.mEUt >= 120, "Starmetal: the electric blast furnace makes it, at MV");
            ItemStack smelted = FurnaceRecipes.smelting()
                .getSmeltingResult(dust);
            check(smelted == null, "Starmetal: its dust doesn't smelt in a furnace");
        }
    }

    static boolean hasOre(String name, ItemStack s) {
        for (ItemStack o : OreDictionary.getOres(name)) if (same(o, s)) return true;
        return false;
    }

    static boolean same(ItemStack a, ItemStack b) {
        return a != null && b != null
            && a.getItem() == b.getItem()
            && (a.getItemDamage() == b.getItemDamage() || a.getItemDamage() == OreDictionary.WILDCARD_VALUE);
    }

    static GTRecipe find(RecipeMap<?> map, ItemStack in, ItemStack out) {
        if (out == null) return null;
        for (GTRecipe r : map.getAllRecipes()) {
            if (r.mOutputs == null) continue;
            boolean outOk = false;
            for (ItemStack o : r.mOutputs) outOk |= same(o, out);
            if (!outOk) continue;
            if (in == null) return r;
            if (r.mInputs != null) for (ItemStack i : r.mInputs) if (same(i, in)) return r;
        }
        return null;
    }

    static boolean has(RecipeMap<?> map, ItemStack in, ItemStack out) {
        return find(map, in, out) != null;
    }

    static boolean hasFluidIn(RecipeMap<?> map, FluidStack f, ItemStack out) {
        if (f == null || out == null) return false;
        for (GTRecipe r : map.getAllRecipes()) {
            if (r.mOutputs == null || r.mFluidInputs == null) continue;
            boolean o = false, i = false;
            for (ItemStack x : r.mOutputs) o |= same(x, out);
            for (FluidStack x : r.mFluidInputs) i |= x != null && x.getFluid() == f.getFluid();
            if (o && i) return true;
        }
        return false;
    }

    /** The per-age alloys: tool quality and durability rise each age; each has molten metal and its own recipe. */
    private void ageAlloys() {
        int lastQuality = 0, lastDur = 0, lastTier = 0, rising = 0, alloys = 0, molten = 0;
        for (MagicMaterial m : MagicMaterial.values()) {
            if (!m.ageAlloy() || !MagicMaterials.ready(m)) continue;
            alloys++;
            bartworks.system.material.Werkstoff w = (bartworks.system.material.Werkstoff) MagicMaterials.werkstoff(m);
            int q = w.getStats()
                .getQualityOverride(), d = m.toolDurability();
            // two alloys of the same age (UXV has Starmatter Eventide and Confluent Magmatter) share its stats
            if (q >= lastQuality && (d > lastDur || m.tier == lastTier && d == lastDur)) rising++;
            else log(
                "  " + m.displayName
                    + ": quality "
                    + q
                    + " after "
                    + lastQuality
                    + ", durability "
                    + d
                    + " after "
                    + lastDur);
            lastQuality = q;
            lastDur = d;
            lastTier = m.tier;
            if (MagicMaterials.molten(m, 144) != null) molten++;
            else log("  " + m.displayName + " has no molten fluid");
            for (String prefix : new String[] { "plate", "stick", "ring", "ingot" })
                if (net.minecraftforge.oredict.OreDictionary.getOres(prefix + m.oreName())
                    .isEmpty()) log("  no " + prefix + m.oreName());
        }
        check(
            alloys == 11,
            "all 11 age alloys (EV Sunsteel ... UXV Confluent Magmatter) are registered (" + alloys + ")");
        check(rising == alloys, "their tool quality and durability rise age by age");
        check(molten == alloys, "each has a molten fluid");
        boolean parts = true;
        for (MagicMaterial m : MagicMaterial.values())
            if (m.ageAlloy()) for (String prefix : new String[] { "plate", "stick", "ring", "ingot" })
                parts &= !net.minecraftforge.oredict.OreDictionary.getOres(prefix + m.oreName())
                    .isEmpty();
        check(parts, "each has plate, stick, ring and ingot ore names (plateSunsteel ... ingotConfluentMagmatter)");
        log("age alloy recipes added (mixer EV-UEV, Plasma Forge UIV-UXV): " + MagicMaterials.alloyRecipes);
        check(
            MagicMaterials.alloyRecipes >= 7,
            "the alloys have their mixer and Plasma Forge recipes (" + MagicMaterials.alloyRecipes + ")");
    }

    static int maxId() {
        int max = 0;
        for (bartworks.system.material.Werkstoff w : bartworks.system.material.Werkstoff.werkstoffHashSet)
            max = Math.max(max, w.getmID());
        return max;
    }

    static String describe(GTRecipe r) {
        if (r == null) return "none";
        StringBuilder s = new StringBuilder();
        for (ItemStack i : r.mInputs) if (i != null) s.append(i.stackSize)
            .append('x')
            .append(i.getDisplayName())
            .append(' ');
        s.append("-> ");
        for (ItemStack o : r.mOutputs) if (o != null) s.append(o.stackSize)
            .append('x')
            .append(o.getDisplayName())
            .append(' ');
        return s.append("at ")
            .append(r.mEUt)
            .append(" EU/t for ")
            .append(r.mDuration)
            .append(" ticks")
            .toString();
    }

    /** The recipe's programmed circuit, or -1. */
    static int circuitOf(GTRecipe r) {
        if (r != null) for (ItemStack x : r.mInputs)
            if (x != null && gregtech.api.util.GTUtility.isAnyIntegratedCircuit(x)) return x.getItemDamage();
        return -1;
    }

    static boolean makes(GTRecipe r, ItemStack out) {
        return r != null && r.mOutputs.length > 0
            && r.mOutputs[0] != null
            && out != null
            && r.mOutputs[0].getItem() == out.getItem()
            && r.mOutputs[0].getItemDamage() == out.getItemDamage();
    }

    static boolean oreNamed(ItemStack s, String name) {
        for (int id : net.minecraftforge.oredict.OreDictionary.getOreIDs(s))
            if (name.equals(net.minecraftforge.oredict.OreDictionary.getOreName(id))) return true;
        return false;
    }
}
