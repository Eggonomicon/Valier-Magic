package com.valier.magic.test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleSupplier;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTank;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.confluence.ConfluenceRites;
import com.valier.magic.confluence.IRite;
import com.valier.magic.confluence.RiteInfo;
import com.valier.magic.confluence.alchemy.Infusions;
import com.valier.magic.confluence.athanor.AthanorMode;
import com.valier.magic.confluence.athanor.AthanorRecipe;
import com.valier.magic.confluence.athanor.AthanorRecipes;
import com.valier.magic.confluence.quintessence.Quintessence;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.confluence.TileAstralForge;
import com.valier.magic.embers.ev.ExchangeRecipes;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.embers.recipe.EmberValues;
import com.valier.magic.embers.recipe.MeltingRecipes;
import com.valier.magic.embers.recipe.MixingRecipes;
import com.valier.magic.embers.recipe.StampingRecipes;
import com.valier.magic.embers.zpm.InfusionRecipes;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;
import com.valier.magic.sorcery.altar.AltarRecipe;
import com.valier.magic.sorcery.altar.AltarRecipes;
import com.valier.magic.sorcery.altar.EternalCraft;

/**
 * Recipe conflicts inside Valier Magic's own machine registries (GregTech maps and crafting are
 * {@link RecipeConflictsTest}'s). A conflict: two recipes of one registry where the inputs of one also select the
 * other, so the registry's own lookup picks the wrong one, and the outputs differ. Same inputs and same outputs is a
 * duplicate: listed in {@link #duplicates}, not a failure.
 * <p>
 * Where the machine's lookup can be called without a world it is used as it is: each recipe's own inputs (an ore name
 * as its first ore dictionary item, any-meta as meta 0) are fed to it and it must return that recipe or one with the
 * same outputs. Where it needs a formed machine (the Athanor) the same rule is applied to the definitions, and where
 * one realisation of an ore name can't show an overlap (the altars, the Astral Forge) the definitions are compared
 * too: two inputs overlap if one item fills both (ore names, any-meta, NBT where the machine reads it).
 * <ul>
 * <li>Athanor: {@link AthanorRecipes}, TileAthanor.tryStart's first-fit rule per mode.</li>
 * <li>Confluence rites: {@link ConfluenceRites#match}, each rite's NEI inputs ({@link IRite#info}).</li>
 * <li>Infusions (gear and self): {@link Infusions#match}.</li>
 * <li>Luminous Table and the Starlight and Celestial altars: {@link AltarRecipes#find}, plus the Celestial Altar's
 * Eternal step ({@link EternalCraft#matches}), which it tries first.</li>
 * <li>Astral Forge: {@link TileAstralForge#RECIPES} with Recipe.match, as TileAstralForge.recipe().</li>
 * <li>Exchange Tablet: {@link ExchangeRecipes#find}. Infusion Matrix: {@link InfusionRecipes#find}.</li>
 * <li>Mixer: {@link MixingRecipes#find}. Melter: {@link MeltingRecipes#get}. Stamper: {@link StampingRecipes#find}'s
 * metal by fluid and its extra stamps. Ember Activator: {@link EmberValues#get}. Rune Scribe:
 * {@link TileRuneScribe#tierOf}.</li>
 * </ul>
 */
public final class OwnRecipeConflicts {

    private OwnRecipeConflicts() {}

    /** Every registry checked, with how many recipes it holds: "Athanor: 42 recipes", ... (for the log). */
    public static List<String> checked = new ArrayList<>();
    /** Duplicates (same inputs, same outputs): listed, not failures. */
    public static List<String> duplicates = new ArrayList<>();

    /** Conflicts: one line each, naming the registry, both recipes (inputs -> outputs, readable) and why. */
    public static List<String> scan() {
        checked.clear();
        duplicates.clear();
        List<String> conflicts = new ArrayList<>();
        run("Athanor", conflicts, OwnRecipeConflicts::athanor);
        run("Confluence rites", conflicts, OwnRecipeConflicts::rites);
        run("Infusions", conflicts, OwnRecipeConflicts::infusions);
        run("Luminous Table / altars", conflicts, OwnRecipeConflicts::altar);
        run("Astral Forge", conflicts, OwnRecipeConflicts::astralForge);
        run("Exchange Tablet", conflicts, OwnRecipeConflicts::exchange);
        run("Infusion Matrix", conflicts, OwnRecipeConflicts::matrix);
        run("Mixer", conflicts, OwnRecipeConflicts::mixer);
        run("Melter", conflicts, OwnRecipeConflicts::melter);
        run("Stamper", conflicts, OwnRecipeConflicts::stamper);
        run("Ember Activator", conflicts, OwnRecipeConflicts::emberValues);
        run("Rune Scribe", conflicts, OwnRecipeConflicts::runeScribe);
        return conflicts;
    }

    private interface Check {

        /** Checks one registry into the sink; returns its "checked" line (how many recipes, which lookup). */
        String run(Sink k) throws Exception;
    }

    /** One registry's findings; a pair of recipes is reported once. */
    private static final class Sink {

        final String registry;
        final List<String> conflicts = new ArrayList<>();
        final Set<String> pairs = new HashSet<>();

        Sink(String registry) {
            this.registry = registry;
        }

        private boolean first(String a, String b) {
            return pairs.add(a.compareTo(b) < 0 ? a + "\n" + b : b + "\n" + a);
        }

        void conflict(String a, String b, String text) {
            if (first(a, b)) conflicts.add(registry + ": " + text);
        }

        void duplicate(String a, String b, String text) {
            if (first(a, b)) duplicates.add(registry + ": " + text);
        }
    }

    private static void run(String name, List<String> conflicts, Check c) {
        Sink k = new Sink(name);
        try {
            checked.add(name + ": " + c.run(k));
        } catch (Throwable t) {
            checked.add(name + ": could not check (" + t + ")");
        }
        conflicts.addAll(k.conflicts); // what it found before a failure still counts
    }

    // ---------------------------------------------------------------------------------------------------- Athanor

    /**
     * TileAthanor.tryStart walks {@link AthanorRecipes#of} in registration order and starts the first recipe whose
     * inputs its buses and hatches hold for one run (coil and condition allowing). That needs a formed multiblock, so
     * the same rule is applied to the definitions: TileConfluenceHatch.matches per ingredient (ore names, any-meta,
     * NBT when the recipe names one), fluids by isFluidEqual, Quintessence as a fluid. An earlier recipe that fits a
     * later one's inputs shadows it: at once (one run's inputs), or when more than one run's inputs are loaded (every
     * kind it needs is there, not enough of it for one run).
     */
    private static String athanor(Sink k) {
        Overlap ov = new Overlap(true);
        int n = 0;
        for (AthanorMode m : AthanorMode.values()) {
            List<AthanorRecipe> l = AthanorRecipes.of(m);
            n += l.size();
            int size = l.size();
            int[][] in = new int[size][], count = new int[size][];
            List<List<FluidStack>> fl = new ArrayList<>();
            String[] inKey = new String[size], outKey = new String[size];
            for (int i = 0; i < size; i++) {
                AthanorRecipe r = l.get(i);
                in[i] = new int[r.inputs.size()];
                count[i] = new int[r.inputs.size()];
                List<String> keys = new ArrayList<>();
                for (int a = 0; a < r.inputs.size(); a++) {
                    AthanorRecipe.Ingredient g = r.inputs.get(a);
                    in[i][a] = ov.id(g.item);
                    count[i][a] = g.count;
                    keys.add(key(g.item, true) + "x" + g.count);
                }
                List<FluidStack> f = athanorFluids(r);
                for (FluidStack s : f) keys.add(fluidKey(s));
                fl.add(f);
                inKey[i] = sorted(keys);
                outKey[i] = outputKey(r.outputs, r.fluidOutputs);
            }
            for (int j = 1; j < size; j++) for (int i = 0; i < j; i++) {
                boolean once = athanorFits(in[i], count[i], fl.get(i), in[j], count[j], fl.get(j), ov, true);
                if (!once && !athanorFits(in[i], count[i], fl.get(i), in[j], count[j], fl.get(j), ov, false)) continue;
                AthanorRecipe a = l.get(i), b = l.get(j);
                if (outKey[i].equals(outKey[j])) {
                    if (inKey[i].equals(inKey[j]))
                        k.duplicate(a.id, b.id, describe(a) + " is registered again as " + describe(b));
                    continue; // same outputs: whichever runs, the player gets the same
                }
                int coil = Math.max(a.minCoil, b.minCoil);
                k.conflict(
                    a.id,
                    b.id,
                    describe(b) + " is shadowed by the earlier "
                        + describe(a)
                        + " ("
                        + (once ? "one run's inputs start the earlier one"
                            : "with more than one run's inputs loaded, the earlier one starts first")
                        + (coil > b.minCoil ? ", from coil " + coil : "")
                        + (a.condition != null ? ", while its condition holds" : "")
                        + ")");
            }
        }
        return n + " recipes in " + AthanorMode.values().length + " modes (TileAthanor.tryStart's first-fit rule)";
    }

    /** A recipe's fluid inputs as the Athanor draws them: its own plus its Quintessence. */
    private static List<FluidStack> athanorFluids(AthanorRecipe r) {
        List<FluidStack> l = new ArrayList<>();
        for (FluidStack f : r.fluidInputs) if (f != null && f.getFluid() != null) l.add(f);
        if (r.quintessence > 0 && Quintessence.fluid != null) l.add(Quintessence.stack(r.quintessence));
        return l;
    }

    /**
     * Whether recipe q starts with recipe r's inputs in the buses: one run's worth of each ({@code exact}), or any
     * amount (only the kinds). A count of 0 is a kept catalyst: one must be there.
     */
    private static boolean athanorFits(int[] qIn, int[] qN, List<FluidStack> qF, int[] rIn, int[] rN,
        List<FluidStack> rF, Overlap ov, boolean exact) {
        for (int a = 0; a < qIn.length; a++) {
            long have = 0;
            for (int b = 0; b < rIn.length; b++) if (ov.test(qIn[a], rIn[b])) have += Math.max(1, rN[b]);
            if (have <= 0 || exact && have < qN[a]) return false;
        }
        for (FluidStack f : qF) {
            long have = 0;
            for (FluidStack g : rF) if (g.isFluidEqual(f)) have += g.amount;
            if (have <= 0 || exact && have < Math.max(1, f.amount)) return false;
        }
        return true;
    }

    private static String describe(AthanorRecipe r) {
        List<String> in = new ArrayList<>();
        for (AthanorRecipe.Ingredient g : r.inputs) in.add(thing(g.item, g.count) + (g.count <= 0 ? " (kept)" : ""));
        for (FluidStack f : r.fluidInputs) in.add(fluid(f));
        if (r.quintessence > 0) in.add(r.quintessence + " mB Quintessence");
        List<String> out = new ArrayList<>();
        for (ItemStack s : r.outputs) out.add(stack(s));
        for (FluidStack f : r.fluidOutputs) out.add(fluid(f));
        return r.id + " [" + r.mode + ", coil " + r.minCoil + "] (" + join(in) + " -> " + join(out) + ")";
    }

    // ---------------------------------------------------------------------------------------------------- rites

    /**
     * The Confluence Stone asks {@link ConfluenceRites#match} (rites in registration order, the first match wins) with
     * the stone's item and the plinths' items. Each rite's NEI inputs ({@link IRite#info}) are fed to it; a rite those
     * inputs don't select (a sample that needs more than NEI shows) can't be verified this way and is listed in the
     * checked line. Two rites are the same only with the same non-empty outputs: a Vigil or Binding is its effect.
     */
    private static String rites(Sink k) {
        List<IRite> all = ConfluenceRites.all();
        List<String> unverified = new ArrayList<>();
        for (IRite r : all) {
            RiteInfo info = info(r);
            if (info == null) {
                unverified.add(r.id() + " (no NEI info)");
                continue;
            }
            ItemStack centre = info.centre == null ? null : realize(info.centre, 1);
            boolean ok = info.centre == null || centre != null;
            List<ItemStack> foci = new ArrayList<>();
            for (Object o : info.foci) {
                ItemStack s = o == null ? null : realize(o, 1);
                if (o != null && s == null) ok = false;
                foci.add(s);
            }
            if (!ok) {
                unverified.add(r.id() + " (an input with no item)");
                continue;
            }
            IRite got;
            try {
                got = ConfluenceRites.match(centre, foci);
            } catch (Throwable t) {
                unverified.add(r.id() + " (match threw " + t + ")");
                continue;
            }
            if (got == null) {
                unverified.add(r.id());
                continue;
            }
            if (got == r) continue;
            RiteInfo gi = info(got);
            String out = riteOutputs(info), gout = gi == null ? "" : riteOutputs(gi);
            if (!out.isEmpty() && out.equals(gout)) {
                if (gi != null && riteInputs(info).equals(riteInputs(gi)))
                    k.duplicate(got.id(), r.id(), describe(r, info) + " has the same inputs as " + describe(got, gi));
                continue;
            }
            k.conflict(
                got.id(),
                r.id(),
                "the inputs of " + describe(r, info)
                    + " select the earlier rite "
                    + describe(got, gi)
                    + " (ConfluenceRites.match takes the first)");
        }
        return all.size() + " rites (ConfluenceRites.match with each rite's NEI inputs)"
            + (unverified.isEmpty() ? ""
                : "; " + unverified.size()
                    + " not selected by their own NEI inputs, so not verified: "
                    + join(unverified));
    }

    private static RiteInfo info(IRite r) {
        try {
            return r.info();
        } catch (Throwable t) {
            return null;
        }
    }

    private static String riteOutputs(RiteInfo i) {
        List<FluidStack> f = new ArrayList<>();
        if (i.fluidOutput != null) f.add(i.fluidOutput);
        return outputKey(i.outputs, f);
    }

    private static String riteInputs(RiteInfo i) {
        List<String> l = new ArrayList<>();
        for (Object o : i.foci) if (o != null) l.add(key(o, false));
        return key(i.centre, false) + "|" + sorted(l);
    }

    private static String describe(IRite r, RiteInfo i) {
        if (i == null) return r.id();
        List<String> foci = new ArrayList<>();
        for (Object o : i.foci) if (o != null) foci.add(thing(o, 1));
        List<String> out = new ArrayList<>();
        for (ItemStack s : i.outputs) out.add(stack(s));
        if (i.fluidOutput != null) out.add(fluid(i.fluidOutput));
        return r.id() + " ("
            + (i.centre == null ? "nothing" : thing(i.centre, 1))
            + " on the stone"
            + (foci.isEmpty() ? "" : ", " + join(foci) + " on the plinths")
            + (out.isEmpty() ? "" : " -> " + join(out))
            + ")";
    }

    // ---------------------------------------------------------------------------------------------------- infusions

    /** A circle's Infusion Working picks its infusion with {@link Infusions#match} from the two salts. */
    private static String infusions(Sink k) {
        List<Infusions.Infusion> all = Infusions.all();
        List<String> unverified = new ArrayList<>();
        for (Infusions.Infusion i : all) {
            Infusions.Infusion got = Infusions.match(i.salts(), i.self);
            if (got == null) unverified.add(i.id);
            else if (got != i) k.conflict(
                got.id,
                i.id,
                describe(i) + ": its salts pick the earlier " + describe(got) + " (Infusions.match takes the first)");
        }
        return all.size() + " gear and self infusions (Infusions.match)"
            + (unverified.isEmpty() ? "" : "; not picked by their own salts: " + join(unverified));
    }

    private static String describe(Infusions.Infusion i) {
        return (i.self ? "self-infusion " : "gear infusion ") + i.id + " (" + i.a.id + " + " + i.b.id + " salts)";
    }

    // ---------------------------------------------------------------------------------------------------- altars

    /**
     * The Luminous Table and the Starlight and Celestial altars ask {@link AltarRecipes#find} (first match among the
     * recipes of their tier or below; exact 3x3 grids, NBT ignored). Each recipe's own grid goes to it at the highest
     * tier; the Celestial Altar tries its Eternal step ({@link EternalCraft#matches}) before any recipe, so that must
     * not take a recipe's grid. Then the grids are compared cell by cell: two grids some items fill both are one grid
     * to the lookup, which takes the earlier recipe (on altars of both recipes' tiers).
     */
    private static String altar(Sink k) {
        List<AltarRecipe> all = AltarRecipes.all();
        Overlap ov = new Overlap(false);
        int size = all.size();
        int[][] cells = new int[size][9];
        String[] outKey = new String[size], inKey = new String[size];
        List<String> unverified = new ArrayList<>();
        for (int j = 0; j < size; j++) {
            AltarRecipe r = all.get(j);
            StringBuilder ik = new StringBuilder();
            ItemStack[] grid = new ItemStack[9];
            boolean ok = true;
            for (int c = 0; c < 9; c++) {
                Object w = r.cell(c);
                cells[j][c] = w == null ? -1 : ov.id(w);
                ik.append(key(w, false))
                    .append(';');
                if (w == null) continue;
                grid[c] = realize(w, 1);
                if (grid[c] == null) ok = false;
            }
            inKey[j] = ik.toString();
            outKey[j] = outputKey(Collections.singletonList(r.output()), null);
            if (!ok) {
                unverified.add(r.id + " (a cell with no item)");
                continue;
            }
            AltarRecipe got = AltarRecipes.find(grid, Integer.MAX_VALUE);
            if (got == null) unverified.add(r.id + " (its own grid matches nothing)");
            else if (got != r && !outputKey(Collections.singletonList(got.output()), null).equals(outKey[j]))
                k.conflict(
                    got.id,
                    r.id,
                    describe(r) + ": its grid crafts the earlier "
                        + describe(got)
                        + " (AltarRecipes.find takes the first)");
            boolean eternal;
            try {
                eternal = r.tier <= 3 && EternalCraft.matches(grid);
            } catch (Throwable t) {
                eternal = false;
            }
            if (eternal) k.conflict(
                "eternal",
                r.id,
                describe(r) + ": the Celestial Altar's Eternal step takes its grid first (EternalCraft.matches)");
        }
        for (int j = 1; j < size; j++) for (int i = 0; i < j; i++) {
            boolean overlap = true;
            for (int c = 0; c < 9 && overlap; c++) {
                int x = cells[i][c], y = cells[j][c];
                overlap = x < 0 || y < 0 ? x == y : ov.test(x, y); // an empty cell only fits an empty cell
            }
            if (!overlap) continue;
            AltarRecipe a = all.get(i), b = all.get(j);
            if (outKey[i].equals(outKey[j])) {
                if (inKey[i].equals(inKey[j])) k.duplicate(a.id, b.id, describe(a) + " is added again as " + b.id);
                continue;
            }
            k.conflict(
                a.id,
                b.id,
                describe(b) + " and the earlier "
                    + describe(a)
                    + " take the same items in every cell: the earlier one is crafted (on altars of tier "
                    + Math.max(a.tier, b.tier)
                    + " and up)");
        }
        return size + " recipes (AltarRecipes.find; grids compared cell by cell)"
            + (unverified.isEmpty() ? "" : "; not verified: " + join(unverified));
    }

    private static String describe(AltarRecipe r) {
        List<String> cells = new ArrayList<>();
        for (int c = 0; c < 9; c++) cells.add(r.cell(c) == null ? "-" : thing(r.cell(c), 1));
        return r.id + " [tier "
            + r.tier
            + "] ("
            + join(cells.subList(0, 3))
            + " / "
            + join(cells.subList(3, 6))
            + " / "
            + join(cells.subList(6, 9))
            + " -> "
            + stack(r.output())
            + ")";
    }

    // ---------------------------------------------------------------------------------------------------- Astral Forge

    /**
     * TileAstralForge.recipe() asks each recipe's match (in list order) with its three input slots: each input in its
     * own slot with enough items, nothing extra. Recipe.match is package-private, so it is called by reflection with
     * each recipe's own inputs; then the definitions are compared (the same kinds in the same number of slots, any
     * counts): the earlier recipe takes the later one's slots at once (counts allowing) or with fuller stacks.
     */
    private static String astralForge(Sink k) throws Exception {
        List<TileAstralForge.Recipe> all = new ArrayList<>(TileAstralForge.RECIPES);
        Method match = null;
        String why = null;
        try {
            match = TileAstralForge.Recipe.class.getDeclaredMethod("match", ItemStack[].class);
            match.setAccessible(true);
        } catch (Throwable t) {
            why = "Recipe.match not callable (" + t + "), definitions compared only";
        }
        Overlap ov = new Overlap(false); // Recipe.is: the Item (any meta, any NBT) or an ore name
        List<String> unverified = new ArrayList<>();
        int size = all.size();
        int[][] in = new int[size][];
        for (int j = 0; j < size; j++) {
            TileAstralForge.Recipe r = all.get(j);
            in[j] = new int[r.ores.length];
            for (int a = 0; a < r.ores.length; a++) in[j][a] = ov.id(r.ores[a]);
            if (match == null) continue;
            if (r.ores.length > 3) {
                unverified.add(astralId(j, r) + " (more than three inputs)");
                continue;
            }
            ItemStack[] slots = new ItemStack[3];
            boolean ok = true;
            for (int a = 0; a < r.ores.length; a++) {
                slots[a] = realize(r.ores[a], r.counts[a]);
                if (slots[a] == null) ok = false;
            }
            if (!ok) {
                unverified.add(astralId(j, r) + " (an input with no item)");
                continue;
            }
            TileAstralForge.Recipe got = null;
            for (TileAstralForge.Recipe q : all) if (match.invoke(q, (Object) slots) != null) {
                got = q;
                break;
            }
            if (got == null) unverified.add(astralId(j, r) + " (its own inputs match nothing)");
            else if (got != r && !sameStack(got.output, r.output)) k.conflict(
                astralId(all.indexOf(got), got),
                astralId(j, r),
                describe(r) + ": its inputs start the earlier " + describe(got) + " (first match in RECIPES)");
        }
        for (int j = 1; j < size; j++) for (int i = 0; i < j; i++) {
            TileAstralForge.Recipe a = all.get(i), b = all.get(j);
            if (a.ores.length != b.ores.length) continue; // nothing extra may be in the slots
            int[] pick = assign(in[i], in[j], ov);
            if (pick == null) continue;
            boolean once = true;
            for (int x = 0; x < pick.length; x++) if (a.counts[x] > b.counts[pick[x]]) once = false;
            if (sameStack(a.output, b.output)) {
                if (once && Arrays.equals(a.counts, permute(b.counts, pick)))
                    k.duplicate(astralId(i, a), astralId(j, b), describe(a) + " is added again");
                continue;
            }
            k.conflict(
                astralId(i, a),
                astralId(j, b),
                describe(b) + " is shadowed by the earlier "
                    + describe(a)
                    + " ("
                    + (once ? "its own inputs start the earlier one" : "fuller stacks start the earlier one")
                    + ")");
        }
        return size + " recipes (TileAstralForge.Recipe.match in list order; definitions compared)"
            + (why == null ? "" : "; " + why)
            + (unverified.isEmpty() ? "" : "; not verified: " + join(unverified));
    }

    /** For each of a's inputs, a distinct input of b one item fills both of, or null (n <= 3: every permutation). */
    private static int[] assign(int[] a, int[] b, Overlap ov) {
        int[] pick = new int[a.length];
        return assign(a, b, ov, pick, 0, new boolean[b.length]) ? pick : null;
    }

    private static boolean assign(int[] a, int[] b, Overlap ov, int[] pick, int x, boolean[] used) {
        if (x == a.length) return true;
        for (int y = 0; y < b.length; y++) {
            if (used[y] || !ov.test(a[x], b[y])) continue;
            used[y] = true;
            pick[x] = y;
            if (assign(a, b, ov, pick, x + 1, used)) return true;
            used[y] = false;
        }
        return false;
    }

    private static int[] permute(int[] counts, int[] pick) {
        int[] out = new int[pick.length];
        for (int x = 0; x < pick.length; x++) out[x] = counts[pick[x]];
        return out;
    }

    private static String astralId(int i, TileAstralForge.Recipe r) {
        return "#" + i + " " + stack(r.output);
    }

    private static String describe(TileAstralForge.Recipe r) {
        List<String> in = new ArrayList<>();
        for (int a = 0; a < r.ores.length; a++) in.add(thing(r.ores[a], r.counts[a]));
        return "(" + join(in) + " -> " + stack(r.output) + ")";
    }

    // ---------------------------------------------------------------------------------------------------- Exchange

    /** Ash per aspect, in ExchangeRecipes' and InfusionRecipes' order. */
    private static final String[] ASH = { "iron", "copper", "lead", "silver", "dawnstone" };

    /**
     * The Exchange Tablet asks {@link ExchangeRecipes#find} with its centre item and the ash on the pedestals. Each
     * recipe's own centre and ash go to it. (With more ash than a recipe needs, find picks the one needing the most
     * ash on purpose, so that case is not a conflict.)
     */
    private static String exchange(Sink k) {
        List<ExchangeRecipes.Recipe> all = ExchangeRecipes.all();
        List<String> unverified = new ArrayList<>();
        for (int j = 0; j < all.size(); j++) {
            ExchangeRecipes.Recipe r = all.get(j);
            ItemStack centre = realize(r.center, 1);
            ExchangeRecipes.Recipe got = centre == null ? null : ExchangeRecipes.find(centre, r.aspects.clone());
            if (got == null) unverified.add("#" + j);
            else if (got != r && !sameStack(got.output, r.output)) k.conflict(
                "#" + all.indexOf(got),
                "#" + j,
                describe(r) + ": its centre and ash pick " + describe(got) + " (ExchangeRecipes.find)");
            for (int i = 0; i < j; i++) {
                ExchangeRecipes.Recipe a = all.get(i);
                if (key(a.center, true).equals(key(r.center, true)) && Arrays.equals(a.aspects, r.aspects)
                    && sameStack(a.output, r.output)) k.duplicate("#" + i, "#" + j, describe(a) + " is added again");
            }
        }
        return all.size() + " recipes (ExchangeRecipes.find)"
            + (unverified.isEmpty() ? "" : "; not picked by their own inputs: " + join(unverified));
    }

    private static String describe(ExchangeRecipes.Recipe r) {
        List<String> ash = new ArrayList<>();
        for (int a = 0; a < r.aspects.length; a++)
            if (r.aspects[a] > 0) ash.add(r.aspects[a] + " " + (a < ASH.length ? ASH[a] : "aspect " + a) + " ash");
        return "(" + stack(r.center) + " with " + join(ash) + " -> " + stack(r.output) + ")";
    }

    // ---------------------------------------------------------------------------------------------------- Matrix

    /**
     * The Ember Infusion Matrix asks {@link InfusionRecipes#find} with its catalyst (first match). Every item of each
     * infusion's catalyst ore name (every rune socketable for the rune infusion) goes to it; it must give that
     * infusion, or one with the same trait and level.
     */
    private static String matrix(Sink k) {
        List<InfusionRecipes.Infusion> all = InfusionRecipes.all();
        int fed = 0;
        List<String> unverified = new ArrayList<>();
        for (int j = 0; j < all.size(); j++) {
            InfusionRecipes.Infusion r = all.get(j);
            List<ItemStack> cats = new ArrayList<>();
            if (r.isRune()) {
                for (SocketType t : SocketTypes.all()) if (t.kind == SocketKind.RUNE) cats.add(t.stack(1, 1, 0));
            } else for (ItemStack s : OreDictionary.getOres(r.catalyst)) cats.add(realize(s, 1));
            for (ItemStack c : cats) {
                if (c == null) continue;
                fed++;
                InfusionRecipes.Infusion got = InfusionRecipes.find(c);
                if (got == null) unverified.add(name(c) + " for " + describe(r));
                else if (got != r && !sameOutcome(got, r)) k.conflict(
                    "#" + all.indexOf(got),
                    "#" + j,
                    describe(r) + ": its catalyst "
                        + name(c)
                        + " starts the earlier "
                        + describe(got)
                        + " (InfusionRecipes.find)");
            }
            for (int i = 0; i < j; i++) {
                InfusionRecipes.Infusion a = all.get(i);
                boolean sameCat = a.isRune() ? r.isRune() : a.catalyst.equals(r.catalyst);
                if (!sameCat) continue;
                if (sameOutcome(a, r)) { // the same trait and level whichever is found
                    if (Arrays.equals(a.ash, r.ash)) k.duplicate("#" + i, "#" + j, describe(a) + " is added again");
                } else k.conflict(
                    "#" + i,
                    "#" + j,
                    describe(r) + " has the same catalyst as the earlier " + describe(a) + ", which always wins");
            }
        }
        return all.size() + " infusions, "
            + fed
            + " catalyst items (InfusionRecipes.find)"
            + (unverified.isEmpty() ? "" : "; not found for their own catalyst: " + join(unverified));
    }

    private static boolean sameOutcome(InfusionRecipes.Infusion a, InfusionRecipes.Infusion b) {
        if (a.isRune() || b.isRune()) return a.isRune() && b.isRune();
        return String.valueOf(a.trait)
            .equals(String.valueOf(b.trait)) && a.level == b.level;
    }

    private static String describe(InfusionRecipes.Infusion r) {
        List<String> ash = new ArrayList<>();
        for (int a = 0; a < r.ash.length; a++)
            if (r.ash[a] > 0) ash.add(r.ash[a] + " " + (a < ASH.length ? ASH[a] : "aspect " + a) + " ash");
        return "(" + (r.isRune() ? "any rune -> its own trait" : "<" + r.catalyst + "> -> " + r.trait + " " + r.level)
            + ", "
            + join(ash)
            + " an item)";
    }

    // ---------------------------------------------------------------------------------------------------- Mixer

    /**
     * The Mixer Centrifuge asks {@link MixingRecipes#find} with its tanks (the first recipe whose every input is there
     * in full). Each recipe's inputs go to it once as one run's worth and once as 64 runs' (melters keep the tanks
     * full).
     */
    private static String mixer(Sink k) {
        List<MixingRecipes.Recipe> all = MixingRecipes.all();
        for (int j = 0; j < all.size(); j++) {
            MixingRecipes.Recipe r = all.get(j);
            for (int runs : new int[] { 1, 64 }) {
                FluidTank[] tanks = new FluidTank[r.inputs.length];
                for (int t = 0; t < tanks.length; t++) {
                    FluidStack f = r.inputs[t].copy();
                    f.amount = Math.max(1, f.amount) * runs;
                    tanks[t] = new FluidTank(f.amount);
                    tanks[t].setFluid(f);
                }
                MixingRecipes.Recipe got = MixingRecipes.find(tanks);
                if (got == null || got == r || sameFluid(got.output, r.output)) continue;
                k.conflict(
                    "#" + all.indexOf(got),
                    "#" + j,
                    describe(r) + ": "
                        + (runs == 1 ? "its inputs" : "full tanks of its inputs")
                        + " mix the earlier "
                        + describe(got)
                        + " (MixingRecipes.find)");
            }
            for (int i = 0; i < j; i++) {
                MixingRecipes.Recipe a = all.get(i);
                if (sameFluids(a.inputs, r.inputs) && sameFluid(a.output, r.output))
                    k.duplicate("#" + i, "#" + j, describe(a) + " is added again");
            }
        }
        return all.size() + " recipes (MixingRecipes.find, one run and full tanks)";
    }

    private static boolean sameFluids(FluidStack[] a, FluidStack[] b) {
        List<String> x = new ArrayList<>(), y = new ArrayList<>();
        for (FluidStack f : a) x.add(fluidKey(f));
        for (FluidStack f : b) y.add(fluidKey(f));
        return sorted(x).equals(sorted(y));
    }

    private static String describe(MixingRecipes.Recipe r) {
        List<String> in = new ArrayList<>();
        for (FluidStack f : r.inputs) in.add(fluid(f));
        return "(" + join(in) + " -> " + fluid(r.output) + " a tick)";
    }

    // ---------------------------------------------------------------------------------------------------- Melter

    /**
     * The Melter asks {@link MeltingRecipes#get}, which melts an item by the first of its ore names that names a
     * metal. Every item of every name in its NEI listing must melt to that name's metal and amount; an item that also
     * carries another metal's name melts to whichever name comes first.
     */
    private static String melter(Sink k) {
        List<Object[]> rows = MeltingRecipes.listing();
        int items = 0;
        for (Object[] row : rows) {
            String name = (String) row[0];
            FluidStack want = (FluidStack) row[1];
            for (ItemStack o : OreDictionary.getOres(name)) {
                if (o == null || o.getItem() == null) continue;
                ItemStack s = o.copy();
                s.stackSize = 1;
                items++;
                FluidStack got = MeltingRecipes.get(s);
                if (got != null && got.isFluidEqual(want) && got.amount == want.amount) continue;
                List<String> names = new ArrayList<>();
                for (int id : OreDictionary.getOreIDs(s)) names.add(OreDictionary.getOreName(id));
                k.conflict(
                    key(s, false),
                    "melt",
                    name(s) + " is listed as <"
                        + name
                        + "> ("
                        + fluid(want)
                        + ") but melts to "
                        + (got == null ? "nothing" : fluid(got))
                        + ": its ore names are "
                        + join(names)
                        + " (MeltingRecipes.get takes the first)");
            }
        }
        return rows.size() + " ore names, " + items + " items (MeltingRecipes.get)";
    }

    // ---------------------------------------------------------------------------------------------------- Stamper

    private static final String[] MELT_PREFIXES = { "ore", "ingot", "dust", "plate", "crushed", "nugget", "block" };

    /**
     * {@link StampingRecipes#find}: extra stamps (forged tools) are asked first, so none may claim the base stamps;
     * the bar and plate stamps name the metal by {@link MeltingRecipes#metalOf} (the first metal with that fluid), so
     * no two metals may share a molten fluid.
     */
    private static String stamper(Sink k) {
        Map<String, Fluid> metals = new LinkedHashMap<>();
        for (Object[] row : MeltingRecipes.listing()) {
            String name = (String) row[0];
            for (String p : MELT_PREFIXES) if (name.startsWith(p) && name.length() > p.length()) {
                metals.putIfAbsent(name.substring(p.length()), ((FluidStack) row[1]).getFluid());
                break;
            }
        }
        for (Map.Entry<String, Fluid> e : metals.entrySet()) {
            String m = MeltingRecipes.metalOf(e.getValue());
            if (!e.getKey()
                .equals(m))
                k.conflict(
                    e.getKey(),
                    String.valueOf(m),
                    "molten " + e.getKey()
                        + " ("
                        + (e.getValue() == null ? "no fluid"
                            : e.getValue()
                                .getName())
                        + ") is also "
                        + m
                        + "'s fluid: the bar and plate stamps make "
                        + m
                        + " from it (MeltingRecipes.metalOf takes the first)");
        }
        Item[] base = { Content.stampBar, Content.stampPlate, Content.stampFlat };
        for (Item st : base) {
            if (st == null) continue;
            ItemStack s = new ItemStack(st);
            for (StampingRecipes.Extra x : StampingRecipes.EXTRAS) if (x.isStamp(s)) k.conflict(
                key(s, false),
                x.getClass()
                    .getName(),
                "the " + name(s)
                    + "'s stampings are never reached: the extra stamp kind "
                    + x.getClass()
                        .getSimpleName()
                    + " claims it first (StampingRecipes.find)");
        }
        return StampingRecipes.listing()
            .size() + " bar, plate and flat stampings, "
            + metals.size()
            + " molten metals, "
            + StampingRecipes.EXTRAS.size()
            + " extra stamp kinds (StampingRecipes.find; the extras' own stamps can't be listed)";
    }

    // ---------------------------------------------------------------------------------------------------- Activator

    /**
     * {@link EmberValues#get} reads the Ember Shard and Crystal before {@link EmberValues#EXTRA}, so an EXTRA entry for
     * either is never read; each EXTRA item must give its own value. (A second EXTRA.put for one item replaces the
     * first without a trace; that can't be seen afterwards.)
     */
    private static String emberValues(Sink k) {
        for (Item it : new Item[] { Content.shardEmber, Content.crystalEmber })
            if (it != null && EmberValues.EXTRA.containsKey(it)) k.conflict(
                key(new ItemStack(it), false),
                "extra",
                name(new ItemStack(it)) + " has an EmberValues.EXTRA entry ("
                    + EmberValues.EXTRA.get(it)
                        .getAsDouble()
                    + ") that is never read: get() gives "
                    + EmberValues.get(new ItemStack(it)));
        for (Map.Entry<Item, DoubleSupplier> e : EmberValues.EXTRA.entrySet()) {
            if (e.getKey() == null) continue;
            ItemStack s = new ItemStack(e.getKey());
            double want = e.getValue()
                .getAsDouble(), got = EmberValues.get(s);
            if (got != want) k.conflict(
                key(s, false),
                "extra",
                name(s) + " should give " + want + " ember (EmberValues.EXTRA) but gives " + got);
        }
        return (2 + EmberValues.EXTRA.size()) + " ember sources (EmberValues.get)";
    }

    // ---------------------------------------------------------------------------------------------------- Rune Scribe

    /** {@link TileRuneScribe#tierOf}: the first of a plate's ore names in PLATES; every listed plate gives its tier. */
    private static String runeScribe(Sink k) {
        int items = 0;
        for (Map.Entry<String, Integer> e : TileRuneScribe.PLATES.entrySet()) {
            for (ItemStack o : OreDictionary.getOres(e.getKey())) {
                if (o == null || o.getItem() == null) continue;
                ItemStack s = o.copy();
                items++;
                int t = TileRuneScribe.tierOf(s);
                if (t != e.getValue()) k.conflict(
                    key(s, false),
                    "tier",
                    name(s) + " is <"
                        + e.getKey()
                        + "> (rune tier "
                        + e.getValue()
                        + ") but cuts tier "
                        + t
                        + " runes (TileRuneScribe.tierOf takes its first plate name)");
            }
        }
        return TileRuneScribe.PLATES.size() + " plate names, " + items + " items (TileRuneScribe.tierOf)";
    }

    // ---------------------------------------------------------------------------------------------------- inputs

    /** Whether two inputs (ItemStack, ore name or Item) can be filled by one item; memoised by input. */
    private static final class Overlap {

        /** Whether NBT on a wanted stack counts (the Athanor's buses: yes; the altars, the Astral Forge: no). */
        final boolean nbt;
        final Map<String, Integer> ids = new HashMap<>();
        final List<Object> defs = new ArrayList<>();
        final Map<Long, Boolean> memo = new HashMap<>();

        Overlap(boolean nbt) {
            this.nbt = nbt;
        }

        int id(Object o) {
            String k = key(o, nbt);
            Integer i = ids.get(k);
            if (i == null) {
                i = defs.size();
                ids.put(k, i);
                defs.add(o);
            }
            return i;
        }

        boolean test(int a, int b) {
            if (a == b) return true;
            long k = (long) Math.min(a, b) << 32 | Math.max(a, b);
            Boolean r = memo.get(k);
            if (r == null) {
                r = overlaps(defs.get(a), defs.get(b));
                memo.put(k, r);
            }
            return r;
        }

        private boolean overlaps(Object a, Object b) {
            if (a == null || b == null) return false;
            if (a instanceof String && a.equals(b)) return true;
            for (ItemStack x : candidates(a)) for (ItemStack y : candidates(b)) if (sameItem(x, y, nbt)) return true;
            return false;
        }
    }

    /** The items an input takes: the stack, the ore name's entries, or the Item at any meta. */
    private static List<ItemStack> candidates(Object o) {
        if (o instanceof ItemStack s) {
            if (s.getItem() == null) return Collections.emptyList();
            return Collections.singletonList(s);
        }
        if (o instanceof String n) return OreDictionary.getOres(n);
        if (o instanceof Item it) return Collections.singletonList(new ItemStack(it, 1, OreDictionary.WILDCARD_VALUE));
        return Collections.emptyList();
    }

    /** One item fills both: same Item, same meta (or either any-meta), and NBT that doesn't rule it out. */
    private static boolean sameItem(ItemStack x, ItemStack y, boolean nbt) {
        if (x == null || y == null || x.getItem() == null || x.getItem() != y.getItem()) return false;
        int a = x.getItemDamage(), b = y.getItemDamage();
        if (a != b && a != OreDictionary.WILDCARD_VALUE && b != OreDictionary.WILDCARD_VALUE) return false;
        return !nbt || !x.hasTagCompound()
            || !y.hasTagCompound()
            || x.getTagCompound()
                .equals(y.getTagCompound());
    }

    /** A concrete stack for an input: the stack, an ore name's first item, or the Item; any-meta as 0. */
    private static ItemStack realize(Object o, int count) {
        ItemStack s = null;
        if (o instanceof ItemStack is) s = is.copy();
        else if (o instanceof String n) {
            List<ItemStack> l = OreDictionary.getOres(n);
            if (!l.isEmpty() && l.get(0) != null) s = l.get(0)
                .copy();
        } else if (o instanceof Item it) s = new ItemStack(it);
        if (s == null || s.getItem() == null) return null;
        if (s.getItemDamage() == OreDictionary.WILDCARD_VALUE) s.setItemDamage(0);
        s.stackSize = Math.max(1, count);
        return s;
    }

    /** An input's identity: item id and meta (and NBT if it counts), ore name, or Item. */
    private static String key(Object o, boolean nbt) {
        if (o == null) return "-";
        if (o instanceof ItemStack s) {
            if (s.getItem() == null) return "i?";
            return "i" + Item.getIdFromItem(s.getItem())
                + "@"
                + s.getItemDamage()
                + (nbt && s.hasTagCompound() ? "#" + s.getTagCompound() : "");
        }
        if (o instanceof String n) return "o:" + n;
        if (o instanceof Item it) return "I" + Item.getIdFromItem(it);
        if (o instanceof FluidStack f) return fluidKey(f);
        return "x:" + o;
    }

    private static String fluidKey(FluidStack f) {
        return f == null || f.getFluid() == null ? "f?"
            : "f:" + f.getFluid()
                .getName() + "x" + f.amount;
    }

    private static String stackKey(ItemStack s) {
        if (s == null) return "-";
        return key(s, true) + "x" + s.stackSize;
    }

    /** Outputs as one comparable key (order doesn't matter; counts and NBT do). */
    private static String outputKey(List<ItemStack> items, List<FluidStack> fluids) {
        List<String> l = new ArrayList<>();
        if (items != null) for (ItemStack s : items) if (s != null) l.add(stackKey(s));
        if (fluids != null) for (FluidStack f : fluids) if (f != null) l.add(fluidKey(f));
        return sorted(l);
    }

    private static boolean sameStack(ItemStack a, ItemStack b) {
        return stackKey(a).equals(stackKey(b));
    }

    private static boolean sameFluid(FluidStack a, FluidStack b) {
        return fluidKey(a).equals(fluidKey(b));
    }

    private static String sorted(List<String> l) {
        List<String> c = new ArrayList<>(l);
        Collections.sort(c);
        return String.join(",", c);
    }

    // ---------------------------------------------------------------------------------------------------- text

    /** "4 x Iron Dust", "2 x <dustIron>", "250 mB molten.copper". */
    private static String thing(Object o, int count) {
        String c = count > 1 ? count + " x " : "";
        if (o instanceof ItemStack s) return c + name(s);
        if (o instanceof Item it) return c + name(new ItemStack(it));
        if (o instanceof String n) return c + "<" + n + ">";
        if (o instanceof FluidStack f) return fluid(f);
        return c + o;
    }

    private static String stack(ItemStack s) {
        if (s == null) return "nothing";
        return (s.stackSize > 1 ? s.stackSize + " x " : "") + name(s);
    }

    /** The display name (guarded), else the unlocalised or registry name; "(any meta)" for a wildcard. */
    private static String name(ItemStack s) {
        if (s == null) return "nothing";
        if (s.getItem() == null) return "(no item)";
        boolean any = s.getItemDamage() == OreDictionary.WILDCARD_VALUE;
        ItemStack d = s;
        if (any) {
            d = s.copy();
            d.setItemDamage(0);
        }
        String n = null;
        try {
            n = d.getDisplayName();
        } catch (Throwable t) {
            // some items throw for a meta they don't have
        }
        if (n == null || n.isEmpty()) try {
            n = d.getUnlocalizedName();
        } catch (Throwable t) {
            n = null;
        }
        if (n == null || n.isEmpty()) n = Item.itemRegistry.getNameForObject(s.getItem()) + "@" + s.getItemDamage();
        return n + (any ? " (any meta)" : "");
    }

    private static String fluid(FluidStack f) {
        if (f == null || f.getFluid() == null) return "no fluid";
        return f.amount + " mB "
            + f.getFluid()
                .getName();
    }

    private static String join(List<String> l) {
        return l.isEmpty() ? "nothing" : String.join(", ", l);
    }
}
