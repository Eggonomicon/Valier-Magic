package com.valier.magic.forgecraft.gt;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.confluence.ConfluenceConfig;
import com.valier.magic.confluence.rite.Workings;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTier;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.forgecraft.ForgeAges;
import com.valier.magic.forgecraft.ForgeBridge;
import com.valier.magic.forgecraft.ForgeContent;
import com.valier.magic.forgecraft.ForgeLog;
import com.valier.magic.forgecraft.ItemBrace;
import com.valier.magic.forgecraft.ItemForgePattern;
import com.valier.magic.forgecraft.ItemLining;
import com.valier.magic.forgecraft.MetalTraits;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.hazards.HazardProtection;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.common.ores.OreManager;

/**
 * Forgecraft's GregTech side, kept apart so a build without GregTech can drop this package: the armour item that
 * answers
 * GT's hazard check, metal traits from GT's material data, recipes on GT's assembler, and the braces, whose recipes are
 * copied at load from GT's own Mechanical Armor frames in the pack.
 */
public final class GtForge extends ForgeBridge {

    /** preInit, before Forgecraft's items. */
    public static void install() {
        ForgeBridge.install(new GtForge());
        if (com.valier.magic.test.SelfTests.ENABLED) GtForgeTests.register();
    }

    @Override
    public Item armourItem(int type) {
        return new ItemForgedArmourGT(type);
    }

    @Override
    public boolean radiationProtected(EntityLivingBase e) {
        return HazardProtection.isWearingFullRadioHazmat(e);
    }

    @Override
    public void irradiate(EntityLivingBase e, int level) {
        GTUtility.applyRadioactivity(e, Math.max(1, Math.min(10, level)), 1);
    }

    @Override
    public boolean isOre(World w, Block b, int meta, int x, int y, int z) {
        try {
            return OreManager.isOre(b, meta)
                .orElse(false);
        } catch (Throwable t) {
            return false;
        }
    }

    @Override
    public boolean markVein(EntityPlayer p, int x, int y, int z) {
        if (!(p instanceof EntityPlayerMP mp)) return false;
        try {
            Class<?> api = Class.forName("com.sinthoras.visualprospecting.VisualProspecting_API$LogicalServer");
            Object vein = api.getMethod("getOreVein", int.class, int.class, int.class)
                .invoke(null, p.worldObj.provider.dimensionId, x >> 4, z >> 4);
            if (vein == null) return false;
            api.getMethod("sendProspectionResultsToClient", EntityPlayerMP.class, List.class, List.class)
                .invoke(null, mp, Collections.singletonList(vein), Collections.emptyList());
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    @Override
    public long voltage(int tier) {
        return GTValues.VP[Math.max(1, Math.min(GTValues.VP.length - 1, tier))];
    }

    @Override
    public boolean isCircuit(ItemStack s) {
        try {
            return GTUtility.isAnyIntegratedCircuit(s);
        } catch (Throwable t) {
            return false;
        }
    }

    // ---- metal traits from GT's data

    static final Set<String> PRECIOUS = new HashSet<>(
        Arrays.asList(
            "Gold",
            "Silver",
            "Platinum",
            "Palladium",
            "Rhodium",
            "Ruthenium",
            "Osmium",
            "Iridium",
            "Osmiridium",
            "Electrum",
            "RoseGold",
            "SterlingSilver",
            "InfusedGold")),
        HOLY = new HashSet<>(Arrays.asList("Silver", "SterlingSilver", "Platinum")),
        RADIOACTIVE = new HashSet<>(
            Arrays.asList(
                "Uranium",
                "Uranium235",
                "Plutonium",
                "Plutonium241",
                "Thorium",
                "Americium",
                "Naquadria",
                "Neptunium",
                "Curium"));
    /** Self-tests: metals given traits, and traits given. */
    public static int traitMetals, traitsGiven;

    /** Which metal traits a GT material gets (its age sets their level). */
    public static List<String> traitsOf(Materials m) {
        List<String> l = new ArrayList<>();
        String n = m.mName;
        long mass = m.getMass();
        if (mass >= 150) l.add(MetalTraits.DENSE);
        else if (mass > 0 && mass <= 50) l.add(MetalTraits.LIGHT);
        if (n.contains("Magnetic")) l.add(MetalTraits.MAGNETIC);
        if (m.mMeltingPoint >= 3000) l.add(MetalTraits.HEATPROOF);
        if (m.mToolQuality >= 5) l.add(MetalTraits.HARDENED);
        if (PRECIOUS.contains(n)) l.add(MetalTraits.LUSTROUS);
        if (HOLY.contains(n)) l.add(MetalTraits.SANCTIFIED);
        if (RADIOACTIVE.contains(n)) l.add(MetalTraits.IRRADIATED);
        if (ConfluenceConfig.deep()) { // the deep path's bridging traits
            if (n.equals("Thaumium")) l.add(MetalTraits.THAUMIUM);
            if (n.equals("Void")) l.add(MetalTraits.VOIDMETAL);
            if (n.equals("Knightmetal")) l.add(MetalTraits.KNIGHTMETAL);
            if (n.equals("BloodInfusedIron")) l.add(MetalTraits.BLOODIRON);
        }
        return l;
    }

    /** A trait level for a metal: its age + 1, or by its tool quality when Forgecraft gives it no age. */
    public static int level(Materials m) {
        int age = ForgeAges.age(m.mName);
        return age >= 0 ? age + 1 : 1 + Math.max(0, Math.min(12, m.mToolQuality - 1));
    }

    @Override
    public void traits() {
        for (Materials m : Materials.getAll()) {
            if (m == null || m == Materials._NULL || m.mDurability <= 0 || m.mToolSpeed <= 0) continue;
            List<String> t = traitsOf(m);
            if (t.isEmpty()) continue;
            traitMetals++;
            int lv = level(m);
            for (String id : t) {
                ForgedMaterials.addTrait(m.mName, id, lv, 1.0);
                traitsGiven++;
            }
        }
        ForgeLog.LOG.info("Forgecraft: {} metal traits on {} GT metals", traitsGiven, traitMetals);
    }

    // ---- recipes

    /** Self-tests: recipes added. */
    public static int partRecipes, liningRecipes, forgeRecipes;

    static boolean has(String ore) {
        return !OreDictionary.getOres(ore)
            .isEmpty();
    }

    static void assembler(ItemStack out, int seconds, long eut, Object... in) {
        List<Object> inputs = new ArrayList<>();
        for (int i = 0; i < in.length; i++) {
            if (in[i] instanceof String s) inputs.add(new Object[] { s, (Integer) in[++i] });
            else inputs.add(in[i]);
        }
        GTValues.RA.stdBuilder()
            .itemInputs(inputs.toArray())
            .itemOutputs(out)
            .duration(seconds * 20)
            .eut(eut)
            .addTo(RecipeMaps.assemblerRecipes);
    }

    static ItemStack mould(int kind) {
        return new ItemStack(ForgedTier.partStamp, 0, kind); // size 0: not used up
    }

    @Override
    public void recipes() {
        parts();
        linings();
        forge();
    }

    /** Platings, shield plates, limbs, felling-axe and scythe heads, from plates at the metal's age (LV at least). */
    static void parts() {
        for (String metal : ForgeContent.metals()) {
            int age = ForgeAges.age(metal);
            String plate = "plate" + metal;
            if (age < 0 || !has(plate) || !ForgedMaterials.known(metal)) continue;
            long eu = ForgeBridge.get()
                .voltage(Math.max(1, age));
            for (int k = ToolParts.PLATING_HELMET; k <= ToolParts.SHIELD_PLATE; k++) {
                int n = ToolParts.PLATING_INGOTS[k - ToolParts.PLATING_HELMET];
                assembler(ToolParts.make(k, metal), 4 + 2 * n, eu, plate, n, mould(k));
                partRecipes++;
            }
            assembler(ToolParts.make(ToolParts.HEAD_FELLING, metal), 12, eu, plate, 4, mould(ToolParts.HEAD_FELLING));
            assembler(ToolParts.make(ToolParts.HEAD_SCYTHE, metal), 10, eu, plate, 3, mould(ToolParts.HEAD_SCYTHE));
            partRecipes += 2;
            if (has("stick" + metal)) {
                assembler(
                    ToolParts.make(ToolParts.LIMBS, metal),
                    10,
                    eu,
                    plate,
                    1,
                    "stick" + metal,
                    2,
                    mould(ToolParts.LIMBS));
                partRecipes++;
            }
        }
        ForgeLog.LOG.info("Forgecraft: {} assembler part recipes", partRecipes);
    }

    /**
     * Sealed linings on a wool lining, each at its hazard's age: rubber and plastic sheets as GT's hazmat is made of,
     * and what the hazard asks (PTFE and wool against frost, aluminium foil against heat, lead and tungstensteel
     * against
     * radiation, silicone rubber and PBI against electricity).
     */
    static void linings() {
        ItemStack wool = ItemLining.of(ItemLining.WOOL);
        String rubber = EmbersOre.or("plateAnyRubber", "plateRubber"),
            plastic = EmbersOre.or("platePlastic", "plateRubber"),
            ptfe = EmbersOre.or("platePolytetrafluoroethylene", plastic),
            silicone = EmbersOre.or("plateSiliconeRubber", rubber), pbi = EmbersOre.or("platePolybenzimidazole", ptfe);
        lining(ItemLining.BIO, wool, rubber, 6, plastic, 2);
        lining(ItemLining.FROST, wool, rubber, 4, ptfe, 2, "blockWool", 4);
        lining(ItemLining.HEAT, wool, rubber, 4, ptfe, 2, EmbersOre.or("foilAluminium", "plateAluminium"), 6);
        lining(ItemLining.RADIO, wool, rubber, 4, ptfe, 2, "plateLead", 8, "plateTungstenSteel", 2);
        lining(ItemLining.ELECTRIC, wool, silicone, 6, pbi, 2, EmbersOre.or("foilNiobiumTitanium", "foilPlatinum"), 4);
    }

    static void lining(int type, Object... in) {
        int age = ItemLining.AGE[type];
        assembler(
            ItemLining.of(type),
            20,
            ForgeBridge.get()
                .voltage(age),
            in);
        liningRecipes++;
    }

    /** The Grand Forge's blocks and the Forge Patterns. */
    static void forge() {
        long hv = ForgeBridge.get()
            .voltage(3);
        String star = EmbersOre.or("plateStarmetal", "plateDawnstone");
        ItemStack casing = new ItemStack(ForgeContent.forgeCasing, 2);
        assembler(
            casing,
            10,
            hv,
            "plateStainlessSteel",
            4,
            star,
            2,
            EmbersOre.or("frameGtStainlessSteel", "stickStainlessSteel"),
            1);
        assembler(
            new ItemStack(ForgeContent.forgeController),
            30,
            hv,
            new ItemStack(ForgeContent.forgeCasing),
            new ItemStack(Content.dawnstoneAnvil),
            "circuitAdvanced",
            2,
            star,
            4);
        // the anvil cores: HV, IV, LuV, ZPM, UEV, each on the last
        int[] ages = ForgeContent.CORE_AGES;
        for (int i = 0; i < ages.length; i++) {
            int a = ages[i];
            Object base = i == 0 ? new ItemStack(Blocks.anvil) : new ItemStack(ForgeContent.forgeCore, 1, i - 1);
            assembler(
                new ItemStack(ForgeContent.forgeCore, 1, i),
                20 + 10 * i,
                ForgeBridge.get()
                    .voltage(a),
                base,
                "plate" + Workings.GT_MAT[a],
                6,
                EmbersOre.or("plate" + Workings.ALLOY[a], "plate" + Workings.GT_MAT[a]),
                4,
                Workings.CIRCUIT[a],
                2);
            forgeRecipes++;
        }
        for (int m = 0; m < ItemForgePattern.MODES; m++) {
            assembler(
                ItemForgePattern.of(m),
                5,
                ForgeBridge.get()
                    .voltage(1),
                "plateBrass",
                1,
                new ItemStack(Items.paper),
                GTUtility.getIntegratedCircuit(m + 1));
            forgeRecipes++;
        }
        forgeRecipes += 2;
    }

    // ---- braces from GT's own frame recipes

    /** GT's frames by brace tier (1 HV ... 4 UHV): the one each brace copies, and the ones it stands in for. */
    static final String[] COPY = { null, "Armor_Frame_Heavy", "Armor_Frame_Tough", "Armor_Frame_Bulwark",
        "Armor_Frame_Infinity" };
    static final String[][] STANDS_FOR = { null, { "Armor_Frame_Light", "Armor_Frame_Medium", "Armor_Frame_Heavy" },
        { "Armor_Frame_Nimble", "Armor_Frame_Adaptive", "Armor_Frame_Tough" },
        { "Armor_Frame_Lightning", "Armor_Frame_Morphic", "Armor_Frame_Bulwark" }, { "Armor_Frame_Infinity" } };
    /** The Valier alloy each brace adds (4 plates). */
    static final String[] ALLOY = { null, "Starmetal", "Astralite", "NovaAlloy", "CosmicSunsteel" };
    /** For the self-test: the frame recipe each brace copied, and the brace's own. */
    public static final GTRecipe[] FRAME = new GTRecipe[5], BRACE = new GTRecipe[5];

    static ItemStack frame(String name) {
        try {
            return ItemList.valueOf(name)
                .get(1);
        } catch (Throwable t) {
            return null;
        }
    }

    /** The brace tier a GT frame stands for (0 if the stack isn't one). */
    static int braceFor(ItemStack s) {
        if (s == null) return 0;
        for (int t = 1; t < STANDS_FOR.length; t++) for (String f : STANDS_FOR[t]) {
            ItemStack fr = frame(f);
            if (fr != null && GTUtility.areStacksEqual(fr, s, true)) return t;
        }
        return 0;
    }

    public static GTRecipe frameRecipe(String name) {
        ItemStack fr = frame(name);
        if (fr == null) return null;
        for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
            if (r.mOutputs == null || r.mOutputs.length == 0) continue;
            if (GTUtility.areStacksEqual(r.mOutputs[0], fr, true)) return r;
        }
        return null;
    }

    @Override
    public void lateRecipes() {
        for (int t = 1; t <= ForgeAges.BRACES; t++) {
            GTRecipe f = frameRecipe(COPY[t]);
            if (f == null) {
                ForgeLog.LOG.error("Forgecraft: no GT recipe for {} in this pack: the {} brace has none", COPY[t], t);
                continue;
            }
            List<ItemStack> in = new ArrayList<>();
            for (ItemStack s : f.mInputs) {
                if (s == null || GTUtility.isAnyIntegratedCircuit(s)) continue;
                int b = braceFor(s);
                ItemStack add = b > 0 ? ItemBrace.of(b) : s.copy(); // a frame in the recipe: its tier's brace instead
                add.stackSize = s.stackSize;
                boolean merged = false; // the three ZPM frames become 96 ZPM braces in one input
                for (ItemStack have : in) if (GTUtility.areStacksEqual(have, add, true)) {
                    have.stackSize += add.stackSize;
                    merged = true;
                    break;
                }
                if (!merged) in.add(add);
            }
            List<ItemStack> alloy = OreDictionary.getOres("plate" + ALLOY[t]);
            if (!alloy.isEmpty()) {
                ItemStack a = alloy.get(0)
                    .copy();
                a.stackSize = 4;
                in.add(a);
            }
            in.add(GTUtility.getIntegratedCircuit(20 + t));
            List<FluidStack> fl = new ArrayList<>();
            if (f.mFluidInputs != null) for (FluidStack x : f.mFluidInputs) if (x != null) fl.add(x.copy());
            java.util.Collection<GTRecipe> added = GTValues.RA.stdBuilder()
                .itemInputs(in.toArray(new ItemStack[0]))
                .fluidInputs(fl.toArray(new FluidStack[0]))
                .itemOutputs(ItemBrace.of(t))
                .duration(f.mDuration)
                .eut(f.mEUt)
                .addTo(RecipeMaps.assemblerRecipes);
            FRAME[t] = f;
            BRACE[t] = added == null || added.isEmpty() ? null
                : added.iterator()
                    .next();
            forgeRecipes++;
        }
        ForgeLog.LOG.info("Forgecraft: braces copied from GT's frames ({} of {})", count(), ForgeAges.BRACES);
    }

    static int count() {
        int n = 0;
        for (int t = 1; t <= ForgeAges.BRACES; t++) if (BRACE[t] != null) n++;
        return n;
    }

    /** Small ore-dictionary helper (a name, else its fallback). */
    static final class EmbersOre {

        static String or(String name, String fallback) {
            return has(name) ? name : fallback;
        }
    }
}
