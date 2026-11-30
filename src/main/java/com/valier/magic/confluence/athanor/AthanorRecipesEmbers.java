package com.valier.magic.confluence.athanor;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.valier.magic.confluence.ConfluenceConfig;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.quintessence.Quintessence;
import com.valier.magic.confluence.rite.Workings;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.recipe.EmbersRecipes;

import gregtech.api.enums.GTValues;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;

/**
 * Embers' Athanor recipes (1.2): Fusion, Calcination of the five ember salts, and the Conjunctions of Anima,
 * Emberglass, the Kindled Cores and the coil ladder; plus the crafting of the Athanor's parts. Costs keep the 1.1
 * scale:
 * 16 ember per starlight, ember x4 and Quintessence x2 per GT age.
 */
public final class AthanorRecipesEmbers {

    private AthanorRecipesEmbers() {}

    /** The ember salts' source dusts, in Aspect order (iron, copper, lead, silver, dawnstone). */
    static final String[] DUSTS = { "dustIron", "dustCopper", "dustLead", "dustSilver", "dustDawnstone" };

    /**
     * The coils' deep ties by age (confluence.crossMod = deep): Thaumium (EV), Manasteel (IV), Demonic Slate (LuV),
     * Elementium (ZPM), Terrasteel (UV), Draconium (UHV), Awakened Draconium (UEV).
     */
    public static final String[] COIL_TIE = { null, null, null, null, "plateThaumium", "ingotManasteel",
        "AWWayofTime:demonicSlate", "ingotElvenElementium", "ingotTerrasteel", "ingotDraconium",
        "ingotDraconiumAwakened", null, null, null };

    public static ItemStack salt(Aspect a, int n) {
        return new ItemStack(ConfluenceContent.aspectSalt, n, a.ordinal());
    }

    public static ItemStack core(int age, Aspect a) {
        ItemStack s = new ItemStack(AthanorContent.kindledCore, 1, age - 1);
        NBTTagCompound t = new NBTTagCompound();
        t.setString("Aspect", a.id);
        s.setTagCompound(t);
        return s;
    }

    static double ember(int t) {
        return ConfluenceConfig.workEmber * Math.pow(4, t - 1);
    }

    static int quint(int t) {
        return (int) Math.min(Integer.MAX_VALUE / 4, ConfluenceConfig.quintBase * (1L << (t - 1)));
    }

    /** postInit (GT ore names exist). */
    public static void register() {
        // Fusion: 144 mB a parallel, 16 ember and 1 starlight a mB (less with better coils)
        AthanorRecipes.add(
            new AthanorRecipe("confluence.fusion", AthanorMode.FUSION).coil(1)
                .ticks(100)
                .costs(144 * ConfluenceConfig.fusionEmberPerMb, 144 * ConfluenceConfig.fusionStarlightPerMb, 0)
                .out(Quintessence.stack(144)));
        // Calcination: dusts (and, from EV, Aspect Ash) into ember salts; fire only
        Aspect[] ember = { Aspect.IRON, Aspect.COPPER, Aspect.LEAD, Aspect.SILVER, Aspect.DAWNSTONE };
        for (int i = 0; i < ember.length; i++) {
            AthanorRecipes.add(
                new AthanorRecipe("confluence.calcine." + ember[i].id, AthanorMode.CALCINATION).coil(1)
                    .ticks(80)
                    .costs(400, 0, 0)
                    .in(DUSTS[i], 4)
                    .out(salt(ember[i], 1)));
            AthanorRecipes.add(
                new AthanorRecipe("confluence.calcine." + ember[i].id + ".ash", AthanorMode.CALCINATION).coil(1)
                    .ticks(80)
                    .costs(400, 0, 0)
                    .in(new ItemStack(com.valier.magic.embers.ev.EvContent.aspectAsh, 1, i), 1)
                    .in(DUSTS[i], 2)
                    .out(salt(ember[i], 4)));
        }
        // Muddied Essence back into a third of its salts: one of each ember salt from 3,000 mB
        AthanorRecipe mud = new AthanorRecipe("confluence.calcine.muddied", AthanorMode.CALCINATION).coil(1)
            .ticks(120)
            .costs(800, 0, 0)
            .in(new net.minecraftforge.fluids.FluidStack(AthanorContent.muddied, 3000));
        for (Aspect a : ember) mud.out(salt(a, 1));
        AthanorRecipes.add(mud);
        // Conjunction: Anima, Emberglass, the Kindled Cores, the coils
        AthanorRecipes.add(
            new AthanorRecipe("confluence.anima", AthanorMode.CONJUNCTION).coil(3)
                .ticks(200)
                .costs(ember(3) / 4, ember(3) / 64, quint(3) / 4)
                .in(salt(Aspect.AEVITAS, 1), 1)
                .in(salt(Aspect.SILVER, 1), 1)
                .out(new ItemStack(AthanorContent.anima, 2)));
        AthanorRecipes.add(
            new AthanorRecipe("confluence.emberglass", AthanorMode.CONJUNCTION).coil(1)
                .ticks(100)
                .costs(400, 25, 50)
                .in(new ItemStack(Blocks.glass), 4)
                .in(salt(Aspect.DAWNSTONE, 1), 1)
                .out(new ItemStack(AthanorContent.emberglass, 4)));
        for (int t = 1; t <= 13; t++) for (Aspect a : ember) AthanorRecipes.add(
            new AthanorRecipe("confluence.kindled_core." + t + "." + a.id, AthanorMode.CONJUNCTION).coil(t)
                .ticks(200)
                .costs(ember(t) / 4, ember(t) / 64, quint(t) / 2)
                .in("plate" + Workings.ALLOY[t], 4)
                .in(salt(a, 1), 2)
                .out(core(t, a)));
        for (int t = 2; t <= 13; t++) {
            // the deep tie from EV (light path, or a missing mod: twice the Quintessence)
            Object tie = COIL_TIE[t] == null ? null : com.valier.magic.confluence.CrossMod.tie(COIL_TIE[t]);
            int q = quint(t) / 8 * (COIL_TIE[t] != null && tie == null ? 2 : 1);
            AthanorRecipe r = new AthanorRecipe("confluence.coil." + t, AthanorMode.CONJUNCTION).coil(t - 1)
                .ticks(200)
                .costs(ember(t) / 8, ember(t) / 128, q)
                .in(new ItemStack(AthanorContent.coil, 1, t - 2), 1)
                .in("plate" + Workings.GT_MAT[t], 4)
                .in("plate" + Workings.ALLOY[t], 2)
                .in(Workings.CIRCUIT[t], 1);
            if (tie != null) r.in(tie, 2);
            AthanorRecipes.add(r.out(new ItemStack(AthanorContent.coil, 1, t - 1)));
        }
        machines();
    }

    /** The LV coil in a GT assembler (the ladder starts there), and the parts at a crafting table. */
    static void machines() {
        GTValues.RA.stdBuilder()
            .itemInputs(
                GTOreDictUnificator.get("plateSteel", 4),
                GTOreDictUnificator.get("plateDawnstone", 2),
                GTOreDictUnificator.get("circuitBasic", 1))
            .itemOutputs(new ItemStack(AthanorContent.coil, 1, 0))
            .duration(10 * 20)
            .eut(30)
            .addTo(RecipeMaps.assemblerRecipes);
    }

    /** init: crafting-grid recipes for the casing, controller and hatches. */
    public static void crafting() {
        ItemStack casing = new ItemStack(AthanorContent.casing, 2);
        EmbersRecipes.shaped(casing, "PDP", "DhD", "PDP", 'P', "plateSteel", 'D', "plateDawnstone");
        EmbersRecipes.shaped(
            new ItemStack(AthanorContent.controller),
            "CKC",
            "QAQ",
            "CKC",
            'C',
            "circuitBasic",
            'K',
            new ItemStack(Content.kindledCrystal),
            'Q',
            new ItemStack(ConfluenceContent.crystal),
            'A',
            new ItemStack(AthanorContent.casing));
        Object[] extra = { new ItemStack(Blocks.chest), new ItemStack(Blocks.hopper), new ItemStack(Blocks.glass),
            "pipeSmallSteel", new ItemStack(Content.emitter), new ItemStack(Content.emberKindler) };
        for (int m = 0; m < extra.length; m++) EmbersRecipes.shaped(
            new ItemStack(AthanorContent.hatch, 1, m),
            " X ",
            "PAP",
            'X',
            extra[m],
            'P',
            "plateSteel",
            'A',
            new ItemStack(AthanorContent.casing));
    }
}
