package com.valier.magic.test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import com.valier.magic.material.MagicMaterial;

import gregtech.api.recipe.RecipeMap;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;

/**
 * {@code recipes.conflicts} (1.7.3): no recipe of ours (Valier Magic, Valier Tweaks, Valier Loot) shadows another or is
 * shadowed. Live: "dawn stone ... prevents tumbaga from being made" (ours had copper and gold with no circuit, so the
 * mixer found it even with Tumbaga's circuit 12 in).
 * <ul>
 * <li><b>GregTech maps:</b> every recipe that is ours, or shares an input with one of ours, is looked up with its own
 * inputs the way a machine does ({@code findRecipeQuery().findAll()}). Any other recipe that also matches, with other
 * outputs, is a conflict (one shadows the other). For each of ours it also logs which circuits recipes with
 * overlapping inputs use, to pick a free one.</li>
 * <li><b>Crafting:</b> each recipe's inputs laid in a grid (the first ore-dictionary choice), and every recipe that
 * matches that grid: ours matching another's grid, or another matching ours, with other outputs, is a conflict.
 * Worked through over many ticks (the pack has tens of thousands).</li>
 * <li><b>Furnace:</b> the same input smelted to two outputs.</li>
 * <li><b>Our own machines:</b> {@link OwnRecipeConflicts}.</li>
 * </ul>
 * Ours: an item or fluid registered by one of the three mods, or a Valier Magic material's (by its ore name).
 */
public final class RecipeConflictsTest extends SelfTestStep {

    static final Set<String> MODS = new HashSet<>(Arrays.asList("valiermagic", "valiertweaks", "valierloot"));
    static final String[] MATERIALS = Arrays.stream(MagicMaterial.values())
        .map(MagicMaterial::oreName)
        .toArray(String[]::new);

    final World world = DimensionManager.getWorld(0);
    final Map<Long, String> ownerCache = new HashMap<>();
    final Set<String> conflicts = new LinkedHashSet<>(), duplicates = new LinkedHashSet<>();
    // crafting, worked through over ticks
    List<IRecipe> recipes;
    final List<IRecipe> ours = new ArrayList<>();
    final List<InventoryCrafting> ourGrids = new ArrayList<>();
    int next;
    int gtOurs, gtMaps, craftOurs, furnaceOurs;
    final List<String> circuitsLog = new ArrayList<>(), flood = new ArrayList<>();

    @Override
    public int timeoutTicks() {
        return 6000;
    }

    @Override
    public void begin() throws Exception {
        gt();
        furnace();
        log(
            "recipes.conflicts: GregTech: " + gtOurs
                + " recipes of ours in "
                + gtMaps
                + " maps; furnace: "
                + furnaceOurs
                + " of ours");
        for (String c : circuitsLog) log("  circuits near ours: " + c);
        @SuppressWarnings("unchecked")
        List<IRecipe> all = new ArrayList<>(
            CraftingManager.getInstance()
                .getRecipeList());
        recipes = all;
        for (IRecipe r : recipes) {
            if (!isOurs(r)) continue;
            InventoryCrafting g = grid(r);
            if (g == null) continue;
            ours.add(r);
            ourGrids.add(g);
        }
        craftOurs = ours.size();
        ourFilled = new int[craftOurs];
        for (int k = 0; k < craftOurs; k++) ourFilled[k] = fixed(ours.get(k)) ? filled(ourGrids.get(k)) : -1;
    }

    private int[] ourFilled;

    /** A recipe of a set number of ingredients: vanilla's, Forge's and GregTech's own kinds. */
    static boolean fixed(IRecipe r) {
        String n = r.getClass()
            .getName();
        return n.startsWith("net.minecraft.item.crafting.Shape") || n.startsWith("net.minecraftforge.oredict.")
            || n.equals("gregtech.api.util.GTShapedRecipe")
            || n.equals("gregtech.api.util.GTShapelessRecipe");
    }

    static int filled(InventoryCrafting g) {
        int n = 0;
        for (int i = 0; i < g.getSizeInventory(); i++) if (g.getStackInSlot(i) != null) n++;
        return n;
    }

    @Override
    public void tick(int t) throws Exception {
        // a slice of the pack's crafting recipes a tick: each one's grid against ours, and ours against it
        int end = Math.min(recipes.size(), next + 1500);
        for (int i = next; i < end; i++) {
            IRecipe x = recipes.get(i);
            boolean xOurs = ours.contains(x);
            InventoryCrafting gx = grid(x);
            int filled = gx == null || !fixed(x) ? -1 : filled(gx);
            for (int k = 0; k < ours.size(); k++) {
                IRecipe o = ours.get(k);
                if (o == x) continue;
                if (filled >= 0 && ourFilled[k] >= 0 && filled != ourFilled[k]) continue; // neither can take the other's
                // one of ours takes the other's grid, or the other takes ours
                boolean oTakesX = gx != null && matches(o, gx), xTakesO = !xOurs && matches(x, ourGrids.get(k));
                if (!oTakesX && !xTakesO) continue;
                if (xOurs && ours.indexOf(x) < k) continue; // ours vs ours: once
                String what = describe(o) + (oTakesX ? " takes the grid of " : " has its grid taken by ") + describe(x);
                if (sameItem(o.getRecipeOutput(), x.getRecipeOutput())) duplicates.add("crafting: " + what);
                else conflicts.add("crafting: " + what);
            }
        }
        next = end;
        if (next < recipes.size()) return;
        List<String> own = new ArrayList<>();
        try { // OwnRecipeConflicts: our machines' own registries
            Class<?> c = Class.forName("com.valier.magic.test.OwnRecipeConflicts");
            @SuppressWarnings("unchecked")
            List<String> found = (List<String>) c.getMethod("scan")
                .invoke(null);
            own.addAll(found);
            for (Object s : (List<?>) c.getField("checked")
                .get(null)) log("  own registry: " + s);
            for (Object s : (List<?>) c.getField("duplicates")
                .get(null)) log("  own duplicate: " + s);
        } catch (ClassNotFoundException e) {
            log("  own registries: not checked in this build");
        } catch (Throwable e) {
            own.add("own registries: the scan threw " + e);
        }
        log("recipes.conflicts: crafting: " + craftOurs + " of ours against " + recipes.size() + " recipes");
        for (String d : duplicates) log("  duplicate (same output): " + d);
        for (String c : conflicts) log("  CONFLICT " + c);
        for (String c : own) log("  CONFLICT own: " + c);
        List<String> byMod = new ArrayList<>();
        for (String mod : new String[] { "Valier Magic", "Valier Tweaks", "Valier Loot" }) {
            long n = conflicts.stream()
                .filter(c -> c.contains("[" + mod + "]"))
                .count();
            byMod.add(mod + " " + n);
        }
        check(gtOurs > 0, "the scan found our GregTech recipes (" + gtOurs + " in " + gtMaps + " maps)");
        check(flood.isEmpty(), "none of our things fills a machine with recipes " + flood);
        check(
            conflicts.isEmpty() && own.isEmpty(),
            "no recipe of ours shadows another or is shadowed: GregTech maps, crafting, furnace, our machines ("
                + (conflicts.size() + own.size())
                + " conflicts: "
                + byMod
                + ", own machines "
                + own.size()
                + "; "
                + duplicates.size()
                + " same-output duplicates)");
        done();
    }

    // ---- GregTech ------------------------------------------------------------------------------------------------

    void gt() {
        for (RecipeMap<?> map : RecipeMap.ALL_RECIPE_MAPS.values()) {
            Collection<GTRecipe> all;
            try {
                all = map.getAllRecipes();
            } catch (Throwable e) {
                continue;
            }
            Set<GTRecipe> mine = new LinkedHashSet<>();
            Set<Long> keys = new HashSet<>();
            Set<Fluid> fluids = new HashSet<>();
            for (GTRecipe r : all) {
                if (r == null || r.mFakeRecipe || !r.mEnabled || owner(r) == null) continue;
                mine.add(r);
                for (ItemStack s : r.mInputs) if (s != null && !GTUtility.isAnyIntegratedCircuit(s)) keys.add(key(s));
                if (r.mFluidInputs != null) for (FluidStack f : r.mFluidInputs) if (f != null) fluids.add(f.getFluid());
            }
            if (mine.isEmpty()) continue;
            gtMaps++;
            gtOurs += mine.size();
            Map<String, Integer> by = new HashMap<>();
            for (GTRecipe r : mine) by.merge(why(r), 1, Integer::sum);
            for (Map.Entry<String, Integer> e : by.entrySet())
                if (e.getValue() > 1000) flood.add(e.getKey() + ": " + e.getValue() + " in " + map.unlocalizedName);
            if (mine.size() > 1000) {
                StringBuilder top = new StringBuilder();
                by.entrySet()
                    .stream()
                    .sorted((a, b) -> b.getValue() - a.getValue())
                    .limit(6)
                    .forEach(
                        e -> top.append(e.getKey())
                            .append(" ")
                            .append(e.getValue())
                            .append("; "));
                circuitsLog.add(map.unlocalizedName + ": " + mine.size() + " of " + all.size() + " are ours: " + top);
            }
            Set<String> seen = new HashSet<>();
            for (GTRecipe b : all) {
                if (b == null || b.mFakeRecipe || !b.mEnabled) continue;
                boolean bOurs = mine.contains(b);
                if (!bOurs && !shares(b, keys, fluids)) continue;
                List<GTRecipe> found;
                try {
                    found = map.findRecipeQuery()
                        .items(nonNull(b.mInputs))
                        .fluids(nonNull(b.mFluidInputs))
                        .voltage(Integer.MAX_VALUE)
                        .findAll()
                        .collect(Collectors.toList());
                } catch (Throwable e) {
                    continue;
                }
                for (GTRecipe r : found) {
                    if (r == b) continue;
                    boolean rOurs = mine.contains(r);
                    if (!bOurs && !rOurs) continue;
                    int ir = System.identityHashCode(r), ib = System.identityHashCode(b);
                    String pair = Math.min(ir, ib) + "/" + Math.max(ir, ib);
                    if (!seen.add(pair)) continue;
                    String what = map.unlocalizedName + ": " + describe(b) + " is also matched by " + describe(r);
                    if (sameOutputs(b, r)) duplicates.add(what);
                    else conflicts.add(what);
                }
            }
            Map<GTRecipe, Set<Long>> items = new java.util.IdentityHashMap<>(); // once for each: some maps have 30,000
            Map<Long, List<GTRecipe>> users = new HashMap<>();
            for (GTRecipe b : all) {
                if (b == null || b.mFakeRecipe) continue;
                Set<Long> k = itemKeys(b);
                items.put(b, k);
                for (Long one : k) if (keys.contains(one)) users.computeIfAbsent(one, x -> new ArrayList<>())
                    .add(b);
            }
            for (GTRecipe a : mine)
                circuitsLog.add(map.unlocalizedName + ": " + describe(a) + " -> " + circuitsNear(a, items, users));
        }
    }

    /** The circuits recipes with overlapping inputs (one's items a subset of the other's) use, "none" for none. */
    String circuitsNear(GTRecipe a, Map<GTRecipe, Set<Long>> all, Map<Long, List<GTRecipe>> users) {
        Set<Long> ka = itemKeys(a);
        Set<String> used = new TreeSet<>();
        Set<GTRecipe> near = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (Long one : ka) near.addAll(users.getOrDefault(one, java.util.Collections.emptyList()));
        for (GTRecipe b : near) {
            if (b == a) continue;
            Set<Long> kb = all.get(b);
            if (!(ka.containsAll(kb) || kb.containsAll(ka))) continue;
            int c = circuit(b);
            used.add(c < 0 ? "none" : String.valueOf(c));
        }
        return "own circuit " + (circuit(a) < 0 ? "none" : circuit(a)) + "; others " + used;
    }

    static int circuit(GTRecipe r) {
        for (ItemStack s : r.mInputs) if (s != null && GTUtility.isAnyIntegratedCircuit(s)) return s.getItemDamage();
        return -1;
    }

    Set<Long> itemKeys(GTRecipe r) {
        Set<Long> k = new HashSet<>();
        for (ItemStack s : r.mInputs) if (s != null && !GTUtility.isAnyIntegratedCircuit(s)) k.add(key(s));
        return k;
    }

    boolean shares(GTRecipe b, Set<Long> keys, Set<Fluid> fluids) {
        for (ItemStack s : b.mInputs) if (s != null && keys.contains(key(s))) return true;
        if (b.mFluidInputs != null)
            for (FluidStack f : b.mFluidInputs) if (f != null && fluids.contains(f.getFluid())) return true;
        return false;
    }

    static boolean sameOutputs(GTRecipe a, GTRecipe b) {
        return sameStacks(a.mOutputs, b.mOutputs) && sameFluids(a.mFluidOutputs, b.mFluidOutputs);
    }

    static boolean sameStacks(ItemStack[] a, ItemStack[] b) {
        List<String> x = new ArrayList<>(), y = new ArrayList<>();
        if (a != null) for (ItemStack s : a)
            if (s != null) x.add(Item.getIdFromItem(s.getItem()) + ":" + s.getItemDamage() + "x" + s.stackSize);
        if (b != null) for (ItemStack s : b)
            if (s != null) y.add(Item.getIdFromItem(s.getItem()) + ":" + s.getItemDamage() + "x" + s.stackSize);
        x.sort(null);
        y.sort(null);
        return x.equals(y);
    }

    static boolean sameFluids(FluidStack[] a, FluidStack[] b) {
        List<String> x = new ArrayList<>(), y = new ArrayList<>();
        if (a != null) for (FluidStack f : a) if (f != null) x.add(
            f.getFluid()
                .getName() + "x"
                + f.amount);
        if (b != null) for (FluidStack f : b) if (f != null) y.add(
            f.getFluid()
                .getName() + "x"
                + f.amount);
        x.sort(null);
        y.sort(null);
        return x.equals(y);
    }

    static ItemStack[] nonNull(ItemStack[] a) {
        return a == null ? new ItemStack[0]
            : Arrays.stream(a)
                .filter(s -> s != null)
                .toArray(ItemStack[]::new);
    }

    static FluidStack[] nonNull(FluidStack[] a) {
        return a == null ? new FluidStack[0]
            : Arrays.stream(a)
                .filter(s -> s != null)
                .toArray(FluidStack[]::new);
    }

    /** The first thing in a recipe that makes it ours. */
    String why(GTRecipe r) {
        for (ItemStack[] a : new ItemStack[][] { r.mInputs, r.mOutputs })
            if (a != null) for (ItemStack s : a) if (owner(s) != null) return name(s);
        for (FluidStack[] a : new FluidStack[][] { r.mFluidInputs, r.mFluidOutputs })
            if (a != null) for (FluidStack f : a) if (owner(f) != null) return f.getFluid()
                .getName();
        return "?";
    }

    String owner(GTRecipe r) {
        for (ItemStack[] a : new ItemStack[][] { r.mInputs, r.mOutputs }) if (a != null) for (ItemStack s : a) {
            String o = owner(s);
            if (o != null) return o;
        }
        for (FluidStack[] a : new FluidStack[][] { r.mFluidInputs, r.mFluidOutputs })
            if (a != null) for (FluidStack f : a) {
                String o = owner(f);
                if (o != null) return o;
            }
        return null;
    }

    String describe(GTRecipe r) {
        StringBuilder b = new StringBuilder();
        String o = owner(r);
        b.append(o == null ? "[GTNH] " : "[" + o + "] ");
        b.append(stacks(r.mInputs));
        if (r.mFluidInputs != null && r.mFluidInputs.length > 0) b.append(" + ")
            .append(fluids(r.mFluidInputs));
        b.append(" -> ")
            .append(stacks(r.mOutputs));
        if (r.mFluidOutputs != null && r.mFluidOutputs.length > 0) b.append(" + ")
            .append(fluids(r.mFluidOutputs));
        b.append(" (")
            .append(r.mEUt)
            .append(" EU/t)");
        return b.toString();
    }

    static String stacks(ItemStack[] a) {
        List<String> out = new ArrayList<>();
        if (a != null) for (ItemStack s : a) {
            if (s == null) continue;
            if (GTUtility.isAnyIntegratedCircuit(s)) out.add("circuit " + s.getItemDamage());
            else out.add(s.stackSize + " " + name(s));
        }
        return out.toString();
    }

    static String fluids(FluidStack[] a) {
        List<String> out = new ArrayList<>();
        for (FluidStack f : a) if (f != null) out.add(
            f.amount + " mB "
                + f.getFluid()
                    .getName());
        return out.toString();
    }

    static String name(ItemStack s) {
        try {
            return s.getDisplayName();
        } catch (Throwable e) {
            return String.valueOf(Item.itemRegistry.getNameForObject(s.getItem())) + "@" + s.getItemDamage();
        }
    }

    // ---- ownership ------------------------------------------------------------------------------------------------

    static long key(ItemStack s) {
        return (long) Item.getIdFromItem(s.getItem()) << 16 | (s.getItemDamage() & 0xFFFF);
    }

    /** "Valier Magic", "Valier Tweaks", "Valier Loot", or null. */
    String owner(ItemStack s) {
        if (s == null || s.getItem() == null) return null;
        long k = key(s);
        if (ownerCache.containsKey(k)) return ownerCache.get(k);
        String o = null;
        String id = Item.itemRegistry.getNameForObject(s.getItem());
        if (id != null && id.indexOf(':') > 0) o = label(id.substring(0, id.indexOf(':')));
        if (o == null) try {
            for (int oid : OreDictionary.getOreIDs(s)) {
                String n = OreDictionary.getOreName(oid);
                for (String m : MATERIALS) if (n.endsWith(m) && n.length() > m.length()
                    && Character.isLowerCase(n.charAt(0))
                    && !Character.isLowerCase(n.charAt(n.length() - m.length()))) {
                        o = "Valier Magic";
                        break;
                    }
                if (o != null) break;
            }
        } catch (Throwable ignored) {}
        ownerCache.put(k, o);
        return o;
    }

    static String owner(FluidStack f) {
        if (f == null || f.getFluid() == null) return null;
        String n = f.getFluid()
            .getName()
            .toLowerCase();
        for (String m : MATERIALS) if (n.endsWith(m.toLowerCase())) return "Valier Magic";
        try {
            String id = net.minecraftforge.fluids.FluidRegistry.getDefaultFluidName(f.getFluid());
            if (id != null && id.indexOf(':') > 0) return label(id.substring(0, id.indexOf(':')));
        } catch (Throwable ignored) {}
        return null;
    }

    static String label(String mod) {
        mod = mod.toLowerCase();
        return "valiermagic".equals(mod) ? "Valier Magic"
            : "valiertweaks".equals(mod) ? "Valier Tweaks" : "valierloot".equals(mod) ? "Valier Loot" : null;
    }

    // ---- furnace --------------------------------------------------------------------------------------------------

    void furnace() {
        @SuppressWarnings("unchecked")
        Map<ItemStack, ItemStack> list = FurnaceRecipes.smelting()
            .getSmeltingList();
        List<Map.Entry<ItemStack, ItemStack>> e = new ArrayList<>(list.entrySet());
        for (int i = 0; i < e.size(); i++) {
            ItemStack in = e.get(i)
                .getKey(),
                out = e.get(i)
                    .getValue();
            if (in == null || owner(in) == null && owner(out) == null) continue;
            furnaceOurs++;
            for (int j = 0; j < e.size(); j++) {
                if (j == i) continue;
                ItemStack in2 = e.get(j)
                    .getKey();
                if (in2 == null || in2.getItem() != in.getItem()) continue;
                if (in2.getItemDamage() != in.getItemDamage() && in2.getItemDamage() != OreDictionary.WILDCARD_VALUE
                    && in.getItemDamage() != OreDictionary.WILDCARD_VALUE) continue;
                String what = "furnace: " + name(in)
                    + " -> "
                    + name(out)
                    + " and -> "
                    + name(
                        e.get(j)
                            .getValue());
                if (sameItem(
                    out,
                    e.get(j)
                        .getValue()))
                    duplicates.add(what);
                else conflicts.add(what + " [" + (owner(in) != null ? owner(in) : owner(out)) + "]");
            }
        }
    }

    // ---- crafting -------------------------------------------------------------------------------------------------

    boolean isOurs(IRecipe r) {
        if (r.getClass()
            .getName()
            .startsWith("com.valier.")) return true;
        return owner(r.getRecipeOutput()) != null;
    }

    String describe(IRecipe r) {
        ItemStack o = r.getRecipeOutput();
        String who = r.getClass()
            .getName()
            .startsWith("com.valier.")
                ? label(
                    r.getClass()
                        .getName()
                        .contains(".tweaks.") ? "valiertweaks"
                            : r.getClass()
                                .getName()
                                .contains(".loot.") ? "valierloot" : "valiermagic")
                : owner(o);
        return "[" + (who == null ? "other" : who)
            + "] "
            + r.getClass()
                .getSimpleName()
            + " -> "
            + (o == null ? "?" : o.stackSize + " " + name(o));
    }

    boolean matches(IRecipe r, InventoryCrafting g) {
        try {
            return r.matches(g, world);
        } catch (Throwable e) {
            return false;
        }
    }

    static boolean sameItem(ItemStack a, ItemStack b) {
        return a != null && b != null && a.getItem() == b.getItem() && a.getItemDamage() == b.getItemDamage();
    }

    static final Container NONE = new Container() {

        @Override
        public boolean canInteractWith(net.minecraft.entity.player.EntityPlayer p) {
            return true;
        }
    };

    /** A grid holding the recipe's inputs (the first choice of each ore-dictionary entry), or null if it can't. */
    static InventoryCrafting grid(IRecipe r) {
        try {
            InventoryCrafting g = new InventoryCrafting(NONE, 3, 3);
            if (r instanceof ShapedRecipes s) {
                for (int y = 0; y < s.recipeHeight; y++) for (int x = 0; x < s.recipeWidth; x++)
                    g.setInventorySlotContents(y * 3 + x, concrete(s.recipeItems[y * s.recipeWidth + x]));
                return g;
            }
            if (r instanceof ShapedOreRecipe s) {
                int w = (Integer) field(ShapedOreRecipe.class, "width").get(s),
                    h = (Integer) field(ShapedOreRecipe.class, "height").get(s);
                Object[] in = s.getInput();
                for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                    Object o = in[y * w + x];
                    if (o == null) continue;
                    ItemStack c = concrete(o);
                    if (c == null) return null;
                    g.setInventorySlotContents(y * 3 + x, c);
                }
                return g;
            }
            if (r instanceof ShapelessRecipes s) {
                int i = 0;
                for (Object o : s.recipeItems) g.setInventorySlotContents(i++, concrete(o));
                return g;
            }
            if (r instanceof ShapelessOreRecipe s) {
                int i = 0;
                for (Object o : s.getInput()) {
                    ItemStack c = concrete(o);
                    if (c == null) return null;
                    g.setInventorySlotContents(i++, c);
                }
                return g;
            }
        } catch (Throwable ignored) {}
        return null;
    }

    static final Map<String, java.lang.reflect.Field> FIELDS = new HashMap<>();

    static java.lang.reflect.Field field(Class<?> c, String name) throws NoSuchFieldException {
        java.lang.reflect.Field f = FIELDS.get(c.getName() + "." + name);
        if (f == null) {
            f = c.getDeclaredField(name);
            f.setAccessible(true);
            FIELDS.put(c.getName() + "." + name, f);
        }
        return f;
    }

    static ItemStack concrete(Object o) {
        if (o instanceof ItemStack s) {
            ItemStack c = s.copy();
            c.stackSize = 1;
            if (c.getItemDamage() == OreDictionary.WILDCARD_VALUE) c.setItemDamage(0);
            return c;
        }
        if (o instanceof List<?>l && !l.isEmpty() && l.get(0) instanceof ItemStack) return concrete(l.get(0));
        return null;
    }
}
