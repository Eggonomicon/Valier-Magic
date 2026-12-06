package com.valier.magic.material;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.Loader;
import gregtech.api.enums.OrePrefixes;

/**
 * Registers {@link MagicMaterial}s as BartWorks Werkstoffs (BartWorks lives in the GregTech jar) and hands out their
 * parts. BartWorks builds Werkstoffs in its own init, and every part, recipe and fluid in its postInit, so
 * {@link #preInit()} only has to run in some mod's preInit: it creates them at once (ids checked first) or, if
 * BartWorks' classes aren't there, does nothing and every getter returns null.
 * <p>
 * Calls are safe from init on; parts exist from BartWorks' postInit on (use them in postInit or later).
 */
public final class MagicMaterials {

    private MagicMaterials() {}

    public static final Logger LOG = LogManager.getLogger("ValierMagic/Materials");
    private static boolean started;
    private static final Map<MagicMaterial, Object> WERKSTOFFS = new EnumMap<>(MagicMaterial.class);
    /** Why a material isn't there (an id clash, no BartWorks), for the self-test and logs. */
    static final Map<MagicMaterial, String> PROBLEMS = new EnumMap<>(MagicMaterial.class);

    /** Creates the Werkstoffs. Idempotent: the core and a school may both call it. */
    public static synchronized void preInit() {
        if (started) return;
        started = true;
        if (com.valier.magic.test.SelfTests.ENABLED) MaterialSelfTest.register(); // vmagic selftest core.materials
        if (!Loader.isModLoaded("gregtech") && !Loader.isModLoaded("bartworks")) {
            LOG.info("No GregTech/BartWorks: Valier Magic materials are off");
            return;
        }
        try {
            Bw.create(WERKSTOFFS, PROBLEMS);
        } catch (Throwable t) {
            LOG.error("Couldn't register Valier Magic materials", t);
        }
    }

    /** Alloy smelter recipes for Dawnstone taken out by {@link #afterRecipes()} (for the self-test). */
    public static int disabledAlloyRecipes;
    /** Mixer and Plasma Forge recipes added for the age alloys (for the self-test). */
    public static int alloyRecipes;
    private static boolean alloyRecipesAdded;

    /**
     * Run once every mod's recipes exist (FMLLoadCompleteEvent): takes out the alloy smelter recipes BartWorks makes
     * for
     * Dawnstone, so in the Steam Age it only comes from Valier Embers (GT's route is the LV mixer).
     */
    public static synchronized void afterRecipes() {
        if (!alloyRecipesAdded) {
            alloyRecipesAdded = true;
            try {
                alloyRecipes = Bw.addAlloyRecipes(WERKSTOFFS);
                LOG.info("Added {} recipe(s) for the age alloys", alloyRecipes);
            } catch (Throwable t) {
                LOG.error("Couldn't add the age alloys' recipes", t);
            }
        }
        if (!ready(MagicMaterial.DAWNSTONE) || disabledAlloyRecipes > 0) return;
        try {
            disabledAlloyRecipes = Bw.removeAlloySmelting(WERKSTOFFS.get(MagicMaterial.DAWNSTONE));
            LOG.info("Took out {} alloy smelter recipe(s) for Dawnstone", disabledAlloyRecipes);
        } catch (Throwable t) {
            LOG.error("Couldn't take out Dawnstone's alloy smelter recipes", t);
        }
    }

    /** Whether the material was registered (BartWorks present, id free). */
    public static boolean ready(MagicMaterial m) {
        return WERKSTOFFS.containsKey(m);
    }

    /** A part of the material ({@code n} of it), or null if it isn't registered or has no such part. */
    public static ItemStack get(MagicMaterial m, OrePrefixes prefix, int n) {
        Object w = WERKSTOFFS.get(m);
        return w == null ? null : Bw.get(w, prefix, n);
    }

    /** Molten material: 144 mB is one ingot. Null if it isn't registered. */
    public static FluidStack molten(MagicMaterial m, int mB) {
        Object w = WERKSTOFFS.get(m);
        return w == null ? null : Bw.molten(w, mB);
    }

    /**
     * The ore dictionary name of a part, e.g. {@code ingotDawnstone}, {@code plateStarmetal},
     * {@code wireFineStarmetal}.
     */
    public static String ore(MagicMaterial m, OrePrefixes prefix) {
        return prefix.name() + m.oreName();
    }

    /** The Werkstoff object itself (for GT-specific code); null if not registered. */
    public static Object werkstoff(MagicMaterial m) {
        return WERKSTOFFS.get(m);
    }

    public static String problem(MagicMaterial m) {
        return PROBLEMS.get(m);
    }

    /** Only touched with BartWorks' classes present. */
    static final class Bw {

        static void create(Map<MagicMaterial, Object> out, Map<MagicMaterial, String> problems) {
            for (MagicMaterial m : MagicMaterial.values()) {
                bartworks.system.material.Werkstoff taken = null;
                for (bartworks.system.material.Werkstoff w : bartworks.system.material.Werkstoff.werkstoffHashSet) {
                    if (w.getmID() == m.id) taken = w;
                }
                if (taken != null) {
                    String p = "Werkstoff id " + m.id + " is already used by " + taken.getDefaultName();
                    problems.put(m, p);
                    LOG.error("{}: {} not registered", p, m.displayName);
                    continue;
                }
                try {
                    out.put(m, make(m, out));
                    LOG.info("Registered {} as Werkstoff {}", m.displayName, m.id);
                } catch (Throwable t) {
                    problems.put(m, t.toString());
                    LOG.error("Couldn't register " + m.displayName, t);
                }
            }
        }

        @SuppressWarnings("unchecked")
        private static bartworks.system.material.Werkstoff make(MagicMaterial m, Map<MagicMaterial, Object> made) {
            bartworks.system.material.Werkstoff.Stats stats = new bartworks.system.material.Werkstoff.Stats()
                .setMeltingPoint(m.meltingPoint)
                .setBlastFurnace(m.blastFurnace);
            if (m.blastFurnace) stats.setMeltingVoltage(m.blastVoltage);
            bartworks.system.material.Werkstoff.GenerationFeatures gen = new bartworks.system.material.Werkstoff.GenerationFeatures()
                .disable()
                .onlyDust()
                .addMetalItems()
                .addSimpleMetalWorkingItems()
                .addCraftingMetalWorkingItems()
                .addMolten()
                .addMetalCraftingSolidifierRecipes();
            if (m == MagicMaterial.DAWNSTONE) {
                // 1.7.3: circuit 22. Without one, copper and gold made Dawnstone even with GTNH's circuit for Tumbaga
                // (12), Rose Gold (2), Black Steel (14) or Blue Steel (16) in (live: "it prevents tumbaga from being
                // made")
                gen.addMixerRecipes((short) 22);
                return new bartworks.system.material.Werkstoff(
                    m.rgba,
                    m.displayName,
                    stats,
                    bartworks.system.material.Werkstoff.Types.MIXTURE,
                    gen,
                    m.id,
                    gregtech.api.enums.TextureSet.SET_METALLIC,
                    java.util.Collections.emptyList(),
                    org.apache.commons.lang3.tuple.Pair.of(gregtech.api.enums.Materials.Copper, 1),
                    org.apache.commons.lang3.tuple.Pair.of(gregtech.api.enums.Materials.Gold, 1));
            }
            if (m == MagicMaterial.DUSKMETAL) {
                Object dawn = made.get(MagicMaterial.DAWNSTONE), star = made.get(MagicMaterial.STARMETAL);
                if (dawn == null || star == null)
                    throw new IllegalStateException("Duskmetal needs Dawnstone and Starmetal");
                gen.addMixerRecipes((short) 22); // 1.7.3: circuit 22; without it Dawnstone and Starmetal matched inside
                                                 // Sunsteel
                return new bartworks.system.material.Werkstoff(
                    m.rgba,
                    m.displayName,
                    stats,
                    bartworks.system.material.Werkstoff.Types.MIXTURE,
                    gen,
                    m.id,
                    gregtech.api.enums.TextureSet.SET_METALLIC,
                    java.util.Collections.emptyList(),
                    org.apache.commons.lang3.tuple.Pair.of((bartworks.system.material.Werkstoff) dawn, 1),
                    org.apache.commons.lang3.tuple.Pair.of((bartworks.system.material.Werkstoff) star, 1));
            }
            if (m.ageAlloy()) {
                stats.setQualityOverride(m.toolQuality())
                    .setDurOverride(m.toolDurability())
                    .setSpeedOverride(m.toolSpeed());
                gen.addPrefix(OrePrefixes.frameGt)
                    .addPrefix(OrePrefixes.stickLong)
                    .addPrefix(OrePrefixes.toolHeadHammer) // (BartWorks makes no file or drill heads: asking for
                    .addPrefix(OrePrefixes.toolHeadSaw); // them only fills the log; plates and rods make the
                                                         // forged-tool heads)
                java.util.List<org.apache.commons.lang3.tuple.Pair<gregtech.api.interfaces.ISubTagContainer, Integer>> contents = new java.util.ArrayList<>();
                for (String part : m.parts) {
                    String[] nameAmount = part.split(":");
                    Object c = part(nameAmount[0], made);
                    if (c instanceof gregtech.api.interfaces.ISubTagContainer) contents.add(
                        org.apache.commons.lang3.tuple.Pair
                            .of((gregtech.api.interfaces.ISubTagContainer) c, Integer.parseInt(nameAmount[1])));
                }
                return new bartworks.system.material.Werkstoff(
                    m.rgba,
                    m.displayName,
                    stats,
                    bartworks.system.material.Werkstoff.Types.MIXTURE,
                    gen,
                    m.id,
                    gregtech.api.enums.TextureSet.SET_SHINY,
                    java.util.Collections.emptyList(),
                    contents.toArray(new org.apache.commons.lang3.tuple.Pair[0]));
            }
            return new bartworks.system.material.Werkstoff(
                m.rgba,
                m.displayName,
                stats,
                bartworks.system.material.Werkstoff.Types.MATERIAL,
                gen,
                m.id,
                gregtech.api.enums.TextureSet.SET_SHINY,
                java.util.Collections.emptyList());
        }

        /** A part of an age alloy: one of ours (already made) or a GregTech material; null if the pack has neither. */
        static Object part(String name, Map<MagicMaterial, Object> made) {
            MagicMaterial own = MagicMaterial.byName(name);
            if (own != null) return made.get(own);
            gregtech.api.enums.Materials g = gregtech.api.enums.Materials.get(name);
            return g == null || g == gregtech.api.enums.Materials._NULL ? null : g;
        }

        /**
         * Mixer recipes (dusts, at the age's voltage) for the alloys EV to UEV, and Plasma Forge recipes (molten parts
         * to molten alloy, at the age's voltage and heat) for UIV to UXV. The blast furnace and solidifier recipes are
         * BartWorks' own.
         */
        static int addAlloyRecipes(Map<MagicMaterial, Object> made) {
            int n = 0;
            for (MagicMaterial m : MagicMaterial.values()) {
                if (!m.ageAlloy() || !made.containsKey(m)) continue;
                int total = 0;
                java.util.List<ItemStack> dusts = new java.util.ArrayList<>();
                java.util.List<FluidStack> fluids = new java.util.ArrayList<>();
                boolean ok = true;
                for (String part : m.parts) {
                    String[] nameAmount = part.split(":");
                    int amount = Integer.parseInt(nameAmount[1]);
                    total += amount;
                    Object c = part(nameAmount[0], made);
                    if (c == null) {
                        ok = false;
                        break;
                    }
                    ItemStack dust = c instanceof bartworks.system.material.Werkstoff ? get(c, OrePrefixes.dust, amount)
                        : gregtech.api.util.GTOreDictUnificator
                            .get(OrePrefixes.dust, (gregtech.api.enums.Materials) c, amount);
                    FluidStack molten = c instanceof bartworks.system.material.Werkstoff ? molten(c, 144 * amount)
                        : ((gregtech.api.enums.Materials) c).getMolten(144 * amount);
                    dusts.add(dust);
                    fluids.add(molten);
                }
                if (!ok) {
                    LOG.warn("{}: a part isn't in the pack; no recipe", m.displayName);
                    continue;
                }
                Object w = made.get(m);
                if (m.tier <= 10 && !dusts.contains(null)) {
                    // 1.7.3: circuit 20 + the number of dusts. Without one, copper and gold made Dawnstone even with
                    // GTNH's circuit for Tumbaga (12), Rose Gold (2), Black Steel (14) or Blue Steel (16) in; and a
                    // two-dust alloy matched inside a three-dust one (Duskmetal inside Sunsteel). The count keeps
                    // ours apart from each other too.
                    gregtech.api.enums.GTValues.RA.stdBuilder()
                        .itemInputs(dusts.toArray(new ItemStack[0]))
                        .itemOutputs(get(w, OrePrefixes.dust, total))
                        .circuit(Math.min(24, 20 + dusts.size()))
                        .duration(20 * 20 * total)
                        .eut(m.blastVoltage)
                        .addTo(gregtech.api.recipe.RecipeMaps.mixerRecipes);
                    n++;
                }
                if (m.tier >= 11 && !fluids.contains(null) && molten(w, 144) != null) {
                    gregtech.api.enums.GTValues.RA.stdBuilder()
                        .fluidInputs(fluids.toArray(new FluidStack[0]))
                        .fluidOutputs(molten(w, 144 * total))
                        .duration(30 * 20)
                        .eut(m.blastVoltage)
                        .metadata(gregtech.api.util.GTRecipeConstants.COIL_HEAT, m.meltingPoint)
                        .addTo(gregtech.api.recipe.RecipeMaps.plasmaForgeRecipes);
                    n++;
                }
            }
            return n;
        }

        static ItemStack get(Object w, OrePrefixes prefix, int n) {
            bartworks.system.material.Werkstoff k = (bartworks.system.material.Werkstoff) w;
            if (!k.hasItemType(prefix)) return null;
            ItemStack s = k.get(prefix, n);
            return s == null || s.getItem() == null ? null : s;
        }

        static int removeAlloySmelting(Object w) {
            bartworks.system.material.Werkstoff k = (bartworks.system.material.Werkstoff) w;
            OrePrefixes[] forms = { OrePrefixes.ingot, OrePrefixes.dust, OrePrefixes.nugget, OrePrefixes.block };
            java.util.List<gregtech.api.util.GTRecipe> out = new java.util.ArrayList<>();
            for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.alloySmelterRecipes.getAllRecipes()) {
                if (r.mOutputs == null) continue;
                boolean mine = false;
                for (ItemStack o : r.mOutputs) {
                    if (o == null) continue;
                    for (OrePrefixes p : forms) {
                        ItemStack m = k.hasItemType(p) ? k.get(p) : null;
                        mine |= m != null && m.getItem() == o.getItem() && m.getItemDamage() == o.getItemDamage();
                    }
                }
                if (mine) out.add(r);
            }
            if (!out.isEmpty()) gregtech.api.recipe.RecipeMaps.alloySmelterRecipes.getBackend()
                .removeRecipes(out);
            return out.size();
        }

        static FluidStack molten(Object w, int mB) {
            return ((bartworks.system.material.Werkstoff) w).getMolten(mB);
        }
    }
}
