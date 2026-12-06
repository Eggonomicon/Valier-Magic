package com.valier.magic.embers.recipe;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersModule;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.GTValues;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTModHandler;

/**
 * Crafting: Embers' own shapes, GTNH-tuned (ingots become GregTech plates and rods; caminite blend makes 4, not 8, as
 * GTNH halves cheap bulk recipes). Each machine also has an LV assembler recipe. Machine recipes (melting, stamping,
 * mixing) are built in postInit, once GregTech's fluids and ore dictionary are complete.
 */
public final class EmbersRecipes {

    private EmbersRecipes() {}

    private static final long BITS = GTModHandler.RecipeBits.NOT_REMOVABLE | GTModHandler.RecipeBits.BUFFERED;
    private static final int LV = 30, MV = 120, HV = 480;

    public static void crafting() {
        GTModHandler.addShapelessCraftingRecipe(
            new ItemStack(Content.blendCaminite, 4),
            BITS,
            new Object[] { new ItemStack(Items.clay_ball), new ItemStack(Items.clay_ball),
                new ItemStack(Items.clay_ball), new ItemStack(Items.clay_ball), "sand" });
        shaped(new ItemStack(Content.plateCaminiteRaw), "XX", "XX", 'X', Content.blendCaminite);
        shaped(new ItemStack(Content.stampBarRaw), " X ", "X X", " X ", 'X', Content.blendCaminite);
        shaped(new ItemStack(Content.stampFlatRaw), "XXX", "X X", "XXX", 'X', Content.blendCaminite);
        shaped(new ItemStack(Content.stampPlateRaw), "X X", "   ", "X X", 'X', Content.blendCaminite);
        shaped(new ItemStack(Content.caminiteBricks), "XX", "XX", 'X', Content.brickCaminite);
        shaped(new ItemStack(Content.archaicBricks), "XX", "XX", 'X', Content.brickArchaic);
        smelt(Content.blendCaminite, Content.brickCaminite);
        smelt(Content.plateCaminiteRaw, Content.plateCaminite);
        smelt(Content.stampBarRaw, Content.stampBar);
        smelt(Content.stampPlateRaw, Content.stampPlate);
        smelt(Content.stampFlatRaw, Content.stampFlat);

        shaped(
            new ItemStack(Content.tinkerHammer),
            "IBI",
            "ISI",
            " S ",
            'B',
            "ingotLead",
            'I',
            "plateIron",
            'S',
            "stickWood");
        shaped(
            new ItemStack(Content.emberDetector),
            " I ",
            "CRC",
            "CIC",
            'C',
            "plateCopper",
            'I',
            "plateIron",
            'R',
            "dustRedstone");
        shaped(
            new ItemStack(Content.codex),
            " B ",
            " E ",
            " B ",
            'B',
            Content.brickArchaic,
            'E',
            Content.ancientMotiveCore);
        shaped(
            new ItemStack(Content.mechCore),
            "IBI",
            " P ",
            "I I",
            'I',
            "plateIron",
            'P',
            "plateLead",
            'B',
            new ItemStack(Items.compass));
        shaped(
            new ItemStack(Content.emberBore),
            "YCY",
            "YBY",
            "III",
            'Y',
            Content.caminiteBricks,
            'C',
            "plateCopper",
            'B',
            Content.mechCore,
            'I',
            "plateIron");
        shaped(
            new ItemStack(Content.activator),
            "CCC",
            "ChC",
            "IFI",
            'C',
            "plateCopper",
            'F',
            new ItemStack(Blocks.furnace),
            'I',
            "plateIron");
        shaped(
            new ItemStack(Content.emitter, 4),
            " C ",
            " C ",
            "IPI",
            'C',
            "stickCopper",
            'I',
            "plateIron",
            'P',
            Content.plateCaminite);
        shaped(
            new ItemStack(Content.receiver, 4),
            "I I",
            "CPC",
            'I',
            "plateIron",
            'C',
            "plateCopper",
            'P',
            Content.plateCaminite);
        shaped(
            new ItemStack(Content.copperCell),
            "BIB",
            "ICI",
            "BIB",
            'B',
            Content.caminiteBricks,
            'I',
            "plateIron",
            'C',
            "blockCopper");
        shaped(
            new ItemStack(Content.emberDial),
            "B",
            "P",
            "C",
            'B',
            "dustRedstone",
            'P',
            new ItemStack(Items.paper),
            'C',
            "plateCopper");
        shaped(
            new ItemStack(Content.melter),
            "BPB",
            "BCB",
            "IFI",
            'B',
            Content.brickCaminite,
            'P',
            Content.plateCaminite,
            'C',
            "plateCopper",
            'F',
            new ItemStack(Blocks.furnace),
            'I',
            "plateIron");
        shaped(
            new ItemStack(Content.stamper),
            "XCX",
            "XBX",
            "X X",
            'X',
            Content.brickCaminite,
            'C',
            "plateCopper",
            'B',
            "blockIron");
        shaped(
            new ItemStack(Content.stampBase),
            "I I",
            "XBX",
            'I',
            "plateIron",
            'B',
            new ItemStack(Items.bucket),
            'X',
            Content.caminiteBricks);
        shaped(new ItemStack(Content.bin), "I I", "I I", "IPI", 'I', "plateIron", 'P', "plateIron");
        shaped(
            new ItemStack(Content.mixer),
            "PPP",
            "PCP",
            "IMI",
            'P',
            "plateIron",
            'C',
            "plateCopper",
            'M',
            Content.mechCore,
            'I',
            "plateIron");

        // the LV links to GregTech power
        shaped(
            new ItemStack(Content.emberDynamo),
            "PRP",
            "MHM",
            "PCP",
            'P',
            "plateBronze",
            'R',
            Content.receiver,
            'M',
            gregtech.api.enums.ItemList.Electric_Motor_LV.get(1),
            'H',
            gregtech.api.enums.ItemList.Hull_LV.get(1),
            'C',
            "cableGt01Tin");
        shaped(
            new ItemStack(Content.emberKindler),
            "PEP",
            "CHC",
            "PWP",
            'P',
            "plateBronze",
            'E',
            Content.emitter,
            'C',
            gregtech.api.enums.OrePrefixes.circuit.get(gregtech.api.enums.Materials.LV)
                .toString(),
            'H',
            gregtech.api.enums.ItemList.Hull_LV.get(1),
            'W',
            "cableGt01Tin");
        assembler(
            new ItemStack(Content.emberDynamo),
            20,
            new ItemStack(Content.receiver),
            gregtech.api.enums.ItemList.Electric_Motor_LV.get(2),
            gregtech.api.enums.ItemList.Hull_LV.get(1),
            "plateBronze",
            4,
            "cableGt01Tin",
            1);
        assembler(
            new ItemStack(Content.emberKindler),
            20,
            new ItemStack(Content.emitter),
            gregtech.api.enums.ItemList.Hull_LV.get(1),
            gregtech.api.enums.OrePrefixes.circuit.get(gregtech.api.enums.Materials.LV)
                .toString(),
            2,
            "plateBronze",
            4,
            "cableGt01Tin",
            1);
        assembler(new ItemStack(Content.mechCore), 10, "plateIron", 4, "plateLead", 1, new ItemStack(Items.compass));
        assembler(
            new ItemStack(Content.emberBore),
            20,
            new ItemStack(Content.caminiteBricks, 4),
            "plateCopper",
            1,
            new ItemStack(Content.mechCore),
            "plateIron",
            3);
        assembler(
            new ItemStack(Content.activator),
            15,
            "plateCopper",
            5,
            new ItemStack(Blocks.furnace),
            "plateIron",
            2);
        assembler(
            new ItemStack(Content.emitter, 4),
            10,
            "stickCopper",
            2,
            "plateIron",
            2,
            new ItemStack(Content.plateCaminite));
        assembler(
            new ItemStack(Content.receiver, 4),
            10,
            "plateIron",
            2,
            "plateCopper",
            2,
            new ItemStack(Content.plateCaminite));
        assembler(
            new ItemStack(Content.copperCell),
            20,
            new ItemStack(Content.caminiteBricks, 4),
            "plateIron",
            4,
            "blockCopper",
            1);
        assembler(
            new ItemStack(Content.melter),
            15,
            new ItemStack(Content.brickCaminite, 4),
            new ItemStack(Content.plateCaminite),
            "plateCopper",
            1,
            new ItemStack(Blocks.furnace),
            "plateIron",
            2);
        assembler(
            new ItemStack(Content.stamper),
            15,
            new ItemStack(Content.brickCaminite, 6),
            "plateCopper",
            1,
            "blockIron",
            1);
        assembler(
            new ItemStack(Content.stampBase),
            10,
            "plateIron",
            2,
            new ItemStack(Items.bucket),
            new ItemStack(Content.caminiteBricks, 2));
        assembler(new ItemStack(Content.mixer), 20, "plateIron", 7, "plateCopper", 1, new ItemStack(Content.mechCore));
        augments();
    }

    /** Machine recipes, after GregTech has registered its fluids and ore names. */
    public static void machines() {
        MeltingRecipes.init();
        MixingRecipes.init();
        starmetalAugments();
        bridge();
        mv();
        hv();
        EmbersModule.LOG.info(
            "Valier Embers: Melter knows {} metals {}, Mixer {} recipes",
            MeltingRecipes.METALS.size(),
            MeltingRecipes.METALS.keySet(),
            MixingRecipes.all()
                .size());
    }

    /**
     * Augments: made at Steam by hand (Embers' ingredients plus GregTech plates and a hammer), raised to LV in an LV
     * assembler. Hosts are prepared in the grid (Augments.hostRecipes).
     */
    private static void augments() {
        shaped(
            new ItemStack(Content.superheater, 1, 0),
            "PCP",
            "CEC",
            "PhP",
            'P',
            "plateCopper",
            'C',
            Content.plateCaminite,
            'E',
            Content.crystalEmber);
        shaped(
            new ItemStack(Content.blastingCore, 1, 0),
            "PGP",
            "GEG",
            "PhP",
            'P',
            "plateIron",
            'G',
            new ItemStack(Items.gunpowder),
            'E',
            Content.crystalEmber);
        String lvCircuit = gregtech.api.enums.OrePrefixes.circuit.get(gregtech.api.enums.Materials.LV)
            .toString();
        assembler(
            new ItemStack(Content.superheater, 1, 1),
            10,
            new ItemStack(Content.superheater, 1, 0),
            "plateSteel",
            2,
            lvCircuit,
            1);
        assembler(
            new ItemStack(Content.blastingCore, 1, 1),
            10,
            new ItemStack(Content.blastingCore, 1, 0),
            "plateSteel",
            2,
            lvCircuit,
            1);
        com.valier.magic.embers.augment.Augments.hostRecipes();
    }

    /**
     * The Sorcery school's Starmetal in Embers: augments go from LV to MV in an MV assembler with Starmetal plates, so
     * Embers' MV gear needs starlight work. postInit: BartWorks makes Starmetal's parts in its own postInit.
     */
    private static void starmetalAugments() {
        String plate = "plateStarmetal";
        if (net.minecraftforge.oredict.OreDictionary.getOres(plate)
            .isEmpty()) {
            EmbersModule.LOG.warn("No Starmetal plates: the MV augment recipes are left out");
            return;
        }
        String mvCircuit = gregtech.api.enums.OrePrefixes.circuit.get(gregtech.api.enums.Materials.MV)
            .toString();
        for (Item aug : new Item[] { Content.superheater, Content.blastingCore }) GTValues.RA.stdBuilder()
            .itemInputs(new ItemStack(aug, 1, 1), new Object[] { plate, 2 }, new Object[] { mvCircuit, 1 })
            .itemOutputs(new ItemStack(aug, 1, 2))
            .duration(15 * 20)
            .eut(MV)
            .addTo(RecipeMaps.assemblerRecipes);
    }

    /**
     * The ember-starlight bridge needs both schools' metals: Dawnstone (Embers' Mixer) and Starmetal (Sorcery's
     * starlight). LV, by hand with a wrench or in an LV assembler. postInit, after BartWorks makes the parts.
     */
    private static void bridge() {
        if (net.minecraftforge.oredict.OreDictionary.getOres("plateStarmetal")
            .isEmpty()
            || net.minecraftforge.oredict.OreDictionary.getOres("plateDawnstone")
                .isEmpty()) {
            EmbersModule.LOG
                .warn("No Dawnstone or Starmetal plates: the Starfire Hearth and Ember Prism have no recipe");
            return;
        }
        String lv = gregtech.api.enums.OrePrefixes.circuit.get(gregtech.api.enums.Materials.LV)
            .toString();
        // LV: Dawnstone (Embers) and the Sorcery school's Rock Crystal or Aquamarine; Starmetal plates are MV (EBF)
        shaped(
            new ItemStack(Content.starfireHearth),
            "DKD",
            "ECE",
            "DwD",
            'K',
            "crystalRock",
            'D',
            "plateDawnstone",
            'E',
            Content.emitter,
            'C',
            lv);
        shaped(
            new ItemStack(Content.emberPrism),
            "DAD",
            "RCR",
            "DwD",
            'A',
            "gemAquamarine",
            'D',
            "plateDawnstone",
            'R',
            Content.receiver,
            'C',
            lv);
        assembler(
            new ItemStack(Content.starfireHearth),
            20,
            new ItemStack(Content.emitter, 2),
            "plateDawnstone",
            4,
            "crystalRock",
            1,
            lv,
            1);
        assembler(
            new ItemStack(Content.emberPrism),
            20,
            new ItemStack(Content.receiver, 2),
            "plateDawnstone",
            4,
            "gemAquamarine",
            2,
            lv,
            1);
        hybrids(lv);
    }

    /**
     * Batch-1 hybrids (LV): Socketing Table, Rune Scribe, Fitted Socket Frame, Rune Stencils; and the Steam Dawnstone
     * Anvil. Each machine by hand with a wrench and an LV circuit, or in an LV assembler.
     */
    private static void hybrids(String lv) {
        shaped(
            new ItemStack(Content.socketingTable),
            "DKD",
            "CHC",
            "PwP",
            'D',
            "plateDawnstone",
            'K',
            "crystalRock",
            'C',
            lv,
            'H',
            gregtech.api.enums.ItemList.Hull_LV.get(1),
            'P',
            "plateSteel");
        assembler(
            new ItemStack(Content.socketingTable),
            20,
            gregtech.api.enums.ItemList.Hull_LV.get(1),
            "plateDawnstone",
            2,
            "crystalRock",
            1,
            lv,
            2);
        shaped(
            new ItemStack(Content.runeScribe),
            "DAD",
            "CHC",
            "PwP",
            'D',
            "plateDawnstone",
            'A',
            "gemAquamarine",
            'C',
            lv,
            'H',
            gregtech.api.enums.ItemList.Hull_LV.get(1),
            'P',
            "plateSteel");
        assembler(
            new ItemStack(Content.runeScribe),
            20,
            gregtech.api.enums.ItemList.Hull_LV.get(1),
            "plateDawnstone",
            2,
            "gemAquamarine",
            1,
            lv,
            2);
        // Fitted Socket Frame (LV): steel, Dawnstone, an LV circuit
        assembler(new ItemStack(Content.socketFrame, 1, 1), 10, "plateSteel", 2, "plateDawnstone", 2, lv, 1);
        shaped(
            new ItemStack(Content.socketFrame, 1, 1),
            "PDP",
            "DCD",
            "PhP",
            'P',
            "plateSteel",
            'D',
            "plateDawnstone",
            'C',
            lv);
        // Rune Stencils: paper around an Ember Shard and the rune's key
        Object[] keys = { "gemAquamarine", "dustRedstone", "plateIron" };
        for (int i = 0; i < keys.length; i++) shaped(
            new ItemStack(Content.runeStencil, 1, i),
            " P ",
            "SKS",
            " P ",
            'P',
            new ItemStack(net.minecraft.init.Items.paper),
            'S',
            Content.shardEmber,
            'K',
            keys[i]);
        // Dawnstone Anvil (Steam)
        shaped(
            new ItemStack(Content.dawnstoneAnvil),
            "DDD",
            " B ",
            "BhB",
            'D',
            "plateDawnstone",
            'B',
            Content.caminiteBricks);
    }

    /**
     * Batch 2 (MV): Starforge, Tuned Socket Frame, the MV rune stencils (Vigor, Sundering); and the Mantle Jar and
     * Caster
     * Orb (Steam/LV/MV like the other augments). postInit: Duskmetal's parts exist from BartWorks' postInit.
     */
    private static void mv() {
        String mvCircuit = gregtech.api.enums.OrePrefixes.circuit.get(gregtech.api.enums.Materials.MV)
            .toString();
        String lvCircuit = gregtech.api.enums.OrePrefixes.circuit.get(gregtech.api.enums.Materials.LV)
            .toString();
        String dusk = net.minecraftforge.oredict.OreDictionary.getOres("plateDuskmetal")
            .isEmpty() ? "plateDawnstone" : "plateDuskmetal";
        if ("plateDawnstone".equals(dusk))
            EmbersModule.LOG.warn("No Duskmetal plates: MV hybrids use Dawnstone instead");
        shaped(
            new ItemStack(Content.starforge),
            "DCD",
            "AHA",
            "DwD",
            'D',
            dusk,
            'C',
            mvCircuit,
            'A',
            "gemAquamarine",
            'H',
            gregtech.api.enums.ItemList.Hull_MV.get(1));
        GTValues.RA.stdBuilder()
            .itemInputs(
                gregtech.api.enums.ItemList.Hull_MV.get(1),
                new Object[] { dusk, 4 },
                new Object[] { mvCircuit, 2 },
                new Object[] { "gemAquamarine", 2 })
            .itemOutputs(new ItemStack(Content.starforge))
            .duration(20 * 20)
            .eut(MV)
            .addTo(RecipeMaps.assemblerRecipes);
        // Tuned Socket Frame (MV): aluminium, Duskmetal, an MV circuit
        GTValues.RA.stdBuilder()
            .itemInputs(new Object[] { "plateAluminium", 2 }, new Object[] { dusk, 2 }, new Object[] { mvCircuit, 1 })
            .itemOutputs(new ItemStack(Content.socketFrame, 1, 2))
            .circuit(circuitFor(new ItemStack(Content.socketFrame, 1, 2)))
            .duration(10 * 20)
            .eut(MV)
            .addTo(RecipeMaps.assemblerRecipes);
        shaped(
            new ItemStack(Content.socketFrame, 1, 2),
            "PDP",
            "DCD",
            "PhP",
            'P',
            "plateAluminium",
            'D',
            dusk,
            'C',
            mvCircuit);
        // MV stencils: aluminium around the key
        Object[][] mvStencils = { { 3, "dustGlowstone" }, { 4, new ItemStack(net.minecraft.init.Items.flint) } };
        for (Object[] st : mvStencils) shaped(
            new ItemStack(Content.runeStencil, 1, (Integer) st[0]),
            "APA",
            "SKS",
            "APA",
            'A',
            "plateAluminium",
            'P',
            new ItemStack(net.minecraft.init.Items.paper),
            'S',
            Content.shardEmber,
            'K',
            st[1]);
        // Mantle Jar and Caster Orb
        shaped(
            new ItemStack(Content.emberJar),
            "GPG",
            "GEG",
            "GGG",
            'G',
            "blockGlass",
            'P',
            "plateCopper",
            'E',
            Content.crystalEmber);
        shaped(
            new ItemStack(Content.casterOrb, 1, 0),
            "BEB",
            "PSP",
            "BhB",
            'B',
            "plateBronze",
            'E',
            Content.crystalEmber,
            'P',
            "plateCopper",
            'S',
            Content.emitter);
        assembler(
            new ItemStack(Content.casterOrb, 1, 1),
            10,
            new ItemStack(Content.casterOrb, 1, 0),
            "plateSteel",
            2,
            lvCircuit,
            1);
        if (!net.minecraftforge.oredict.OreDictionary.getOres("plateStarmetal")
            .isEmpty())
            GTValues.RA.stdBuilder()
                .itemInputs(
                    new ItemStack(Content.casterOrb, 1, 1),
                    new Object[] { "plateStarmetal", 2 },
                    new Object[] { mvCircuit, 1 })
                .itemOutputs(new ItemStack(Content.casterOrb, 1, 2))
                .duration(15 * 20)
                .eut(MV)
                .addTo(RecipeMaps.assemblerRecipes);
    }

    /** A GT-style shaped recipe (ore names, GT tool letters); public for the tier packages. */
    public static void shaped(ItemStack out, Object... recipe) {
        // GregTech's recipe helper takes ItemStacks and ore names only: turn our Items and Blocks into stacks
        for (int i = 0; i < recipe.length; i++) {
            if (recipe[i] instanceof Item it) recipe[i] = new ItemStack(it);
            else if (recipe[i] instanceof net.minecraft.block.Block b) recipe[i] = new ItemStack(b);
        }
        if (!GTModHandler.addCraftingRecipe(out, BITS, recipe))
            EmbersModule.LOG.warn("Crafting recipe for {} was refused", out.getDisplayName());
    }

    private static void smelt(Item in, Item out) {
        GameRegistry.addSmelting(new ItemStack(in), new ItemStack(out), 0.35f);
    }

    /** Ingredients: an ItemStack, or an ore name followed by a count. */
    /**
     * Batch 3 (HV): Inferno Forge, Resonant (tier-3) Socket Frame, Heat Coil, Ember Relay, Beam Splitter, Ember Siphon,
     * Geologic Separator; the augments raised to HV and the three new HV augments; the stainless rune stencils (Lumen,
     * Tracking). Starmetal parts where they exist (Sorcery's material), else Duskmetal or Dawnstone.
     */
    private static void hv() {
        String hvCircuit = gregtech.api.enums.OrePrefixes.circuit.get(gregtech.api.enums.Materials.HV)
            .toString();
        String star = ore("stickStarmetal", ore("plateStarmetal", ore("plateDuskmetal", "plateDawnstone")));
        String starPlate = ore("plateStarmetal", ore("plateDuskmetal", "plateDawnstone"));
        String dusk = ore("plateDuskmetal", "plateDawnstone");
        ItemStack hull = gregtech.api.enums.ItemList.Hull_HV.get(1);
        // Resonant Socket Frame (HV): stainless steel, a Starmetal rod, an HV circuit
        assemblerAt(new ItemStack(Content.socketFrame, 1, 3), 10, HV, "plateStainlessSteel", 2, star, 1, hvCircuit, 1);
        shaped(
            new ItemStack(Content.socketFrame, 1, 3),
            "PSP",
            "DCD",
            "PhP",
            'P',
            "plateStainlessSteel",
            'S',
            star,
            'D',
            dusk,
            'C',
            hvCircuit);
        // Inferno Forge: an HV hull wrapped in stainless steel and Starmetal, fed by an Ember Receptor
        shaped(
            new ItemStack(Content.infernoForge),
            "SCS",
            "THT",
            "SRS",
            'S',
            "plateStainlessSteel",
            'C',
            hvCircuit,
            'T',
            starPlate,
            'H',
            hull,
            'R',
            Content.receiver);
        assemblerAt(
            new ItemStack(Content.infernoForge),
            30,
            HV,
            hull.copy(),
            "plateStainlessSteel",
            4,
            starPlate,
            2,
            hvCircuit,
            2,
            new ItemStack(Content.receiver));
        // Heat Coil: copper coils around an HV hull
        shaped(
            new ItemStack(Content.heatCoil),
            "WCW",
            "PHP",
            "WBW",
            'W',
            "wireGt04Copper",
            'C',
            hvCircuit,
            'P',
            "plateStainlessSteel",
            'H',
            hull,
            'B',
            Content.caminiteBricks);
        // Ember Relay and Beam Splitter
        shaped(
            new ItemStack(Content.emberRelay),
            " S ",
            "RDE",
            " S ",
            'S',
            "plateStainlessSteel",
            'R',
            Content.receiver,
            'D',
            "plateDawnstone",
            'E',
            Content.emitter);
        shaped(
            new ItemStack(Content.beamSplitter),
            "DCD",
            "ERE",
            "DSD",
            'D',
            "plateDawnstone",
            'C',
            hvCircuit,
            'E',
            Content.emitter,
            'R',
            Content.emberRelay,
            'S',
            "plateStainlessSteel");
        // Ember Siphon: a Copper Cell that empties into items
        shaped(
            new ItemStack(Content.emberSiphon),
            "BSB",
            "CXC",
            "BSB",
            'B',
            Content.caminiteBricks,
            'S',
            "plateStainlessSteel",
            'C',
            hvCircuit,
            'X',
            Content.copperCell);
        // Geologic Separator: beside a Melter
        shaped(
            new ItemStack(Content.geoSeparator),
            "B B",
            "SCS",
            "BPB",
            'B',
            Content.caminiteBricks,
            'S',
            "plateStainlessSteel",
            'C',
            hvCircuit,
            'P',
            "pipeMediumSteel");
        // the augments raised to HV; the new HV augments start at HV
        Item[] up = { Content.superheater, Content.blastingCore, Content.casterOrb };
        for (Item a : up) assemblerAt(
            new ItemStack(a, 1, 3),
            15,
            HV,
            new ItemStack(a, 1, 2),
            "plateStainlessSteel",
            2,
            starPlate,
            1,
            hvCircuit,
            1);
        assemblerAt(
            new ItemStack(Content.resonatingBell, 1, 3),
            15,
            HV,
            "plateGold",
            4,
            "plateDawnstone",
            2,
            hvCircuit,
            1,
            new ItemStack(Content.crystalEmber));
        assemblerAt(
            new ItemStack(Content.windingGears, 1, 3),
            15,
            HV,
            "gearStainlessSteel",
            2,
            hvCircuit,
            1,
            new ItemStack(Content.ancientMotiveCore));
        assemblerAt(
            new ItemStack(Content.rocketBooster, 1, 3),
            15,
            HV,
            "plateStainlessSteel",
            3,
            hvCircuit,
            1,
            new ItemStack(Content.emberJar));
        // stainless rune stencils: Lumen (a torch), Tracking (a compass)
        Object[][] hvStencils = { { 5, new ItemStack(Blocks.torch) }, { 6, new ItemStack(Items.compass) } };
        for (Object[] st : hvStencils) shaped(
            new ItemStack(Content.runeStencil, 1, (Integer) st[0]),
            "APA",
            "SKS",
            "APA",
            'A',
            "plateStainlessSteel",
            'P',
            new ItemStack(Items.paper),
            'S',
            Content.shardEmber,
            'K',
            st[1]);
    }

    /** The ore name if anything has it, else the fallback. */
    public static String ore(String name, String fallback) {
        return net.minecraftforge.oredict.OreDictionary.getOres(name)
            .isEmpty() ? fallback : name;
    }

    /**
     * 1.7.3: the programmed circuit of a part made from only a few common inputs, which are also part of bigger
     * recipes (an upgrade that takes the same plates and circuit, a GregTech machine): without one, an assembler
     * holding the bigger recipe's inputs also matched the part and could make it instead (recipes.conflicts). Socket
     * Frames 23, Reinforcing Meshes 22, Starlight Cores 21; 0: none.
     */
    public static int circuitFor(ItemStack out) {
        if (out == null || out.getItem() == null) return 0;
        if (out.getItem() == Content.socketFrame) return 23;
        if (out.getItem() == com.valier.magic.embers.forged.ForgedTier.reinforcingMesh) return 22;
        if (com.valier.magic.embers.forged.ToolParts.isPartItem(out)
            && com.valier.magic.embers.forged.ToolParts.kind(out)
                == com.valier.magic.embers.uhv.UhvForged.CORE_STARLIGHT)
            return 21;
        return 0;
    }

    /** A builder with {@link #circuitFor}'s circuit when the output has one. */
    public static gregtech.api.util.GTRecipeBuilder circuited(gregtech.api.util.GTRecipeBuilder b, ItemStack out) {
        int c = circuitFor(out);
        return c > 0 ? b.circuit(c) : b;
    }

    public static void assemblerAt(ItemStack out, int seconds, int eut, Object... in) {
        java.util.List<Object> inputs = new java.util.ArrayList<>();
        for (int i = 0; i < in.length; i++) {
            if (in[i] instanceof String s) inputs.add(new Object[] { s, (Integer) in[++i] });
            else inputs.add(in[i]);
        }
        circuited(
            GTValues.RA.stdBuilder()
                .itemInputs(inputs.toArray())
                .itemOutputs(out),
            out).duration(seconds * 20)
                .eut(eut)
                .addTo(RecipeMaps.assemblerRecipes);
    }

    private static void assembler(ItemStack out, int seconds, Object... in) {
        java.util.List<Object> inputs = new java.util.ArrayList<>();
        for (int i = 0; i < in.length; i++) {
            if (in[i] instanceof String s) inputs.add(new Object[] { s, (Integer) in[++i] });
            else inputs.add(in[i]);
        }
        circuited(
            GTValues.RA.stdBuilder()
                .itemInputs(inputs.toArray())
                .itemOutputs(out),
            out).duration(seconds * 20)
                .eut(LV)
                .addTo(RecipeMaps.assemblerRecipes);
    }
}
