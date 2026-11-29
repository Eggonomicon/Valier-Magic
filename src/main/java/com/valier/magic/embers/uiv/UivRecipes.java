package com.valier.magic.embers.uiv;

import java.util.LinkedHashSet;
import java.util.Set;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersModule;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.ev.EvContent;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTier;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.recipe.EmbersRecipes;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;

/**
 * UIV recipes (postInit, once GregTech and BartWorks have their ore names), all in a UIV assembler: everything needs
 * UIV parts (the UIV hull {@code Hull_UIV}; UIV circuits, {@code circuitOptical}; transcendent metal plates,
 * {@code plateTranscendentMetal}) and Transcendent Sunsteel where it fits ({@code plateTranscendentSunsteel}, falling
 * back to transcendent metal, then infinity, while the Werkstoff isn't in the pack).
 */
public final class UivRecipes {

    private UivRecipes() {}

    /** GregTech's practical UIV voltage (about 31.5 million EU/t). */
    static final int UIV = (int) GTValues.VP[UivContent.TIER];
    /** Plates a head takes: pickaxe 3, axe 3, shovel 1, sword 2 (as the forged tools' assembler heads). */
    static final int[] HEAD_PLATES = { 3, 3, 1, 2 };
    /** Self-tests: recipes added. */
    static int added;
    /** The augments raised to UIV (their items). */
    static final Set<Item> RAISED = new LinkedHashSet<>();

    static String circuit() {
        return EmbersRecipes.ore(
            "circuitOptical",
            OrePrefixes.circuit.get(Materials.UIV)
                .toString());
    }

    static String transcendentMetal() {
        return EmbersRecipes.ore(
            OrePrefixes.plate.get(Materials.TranscendentMetal)
                .toString(),
            EmbersRecipes.ore("plateInfinity", "plateCosmicNeutronium"));
    }

    static String transcendentSunsteel() {
        return EmbersRecipes.ore("plateTranscendentSunsteel", transcendentMetal());
    }

    private static void assembler(ItemStack out, int seconds, Object... in) {
        EmbersRecipes.assemblerAt(out, seconds, UIV, in);
        added++;
    }

    public static void register() {
        String c = circuit(), tm = transcendentMetal(), ts = transcendentSunsteel();
        ItemStack hull = ItemList.Hull_UIV.get(1);

        // socket tier XII: the tier-11 Socket Frame
        assembler(new ItemStack(Content.socketFrame, 1, UivContent.TIER), 30, tm, 2, ts, 1, c, 1);

        // every augment there is raised to UIV (10 to 11), the earlier ages' and the later ones'
        for (SocketType t : SocketTypes.all()) {
            if (!(t.item instanceof ItemAugment a) || a.firstTier >= UivContent.TIER || !RAISED.add(t.item)) continue;
            assembler(
                new ItemStack(t.item, 1, UivContent.TIER),
                40,
                new ItemStack(t.item, 1, UivContent.TIER - 1),
                tm,
                2,
                ts,
                1,
                c,
                1);
        }

        // transcendent rune stencils: Stillfall (packed ice), Kindling (a fire charge), on transcendent metal
        Object[][] stencils = { { UivContent.stencilStillfall, new ItemStack(Blocks.packed_ice) },
            { UivContent.stencilKindling, new ItemStack(Items.fire_charge) } };
        for (Object[] st : stencils) EmbersRecipes.shaped(
            new ItemStack(Content.runeStencil, 1, (Integer) st[0]),
            "APA",
            "SKS",
            "APA",
            'A',
            tm,
            'P',
            new ItemStack(Items.paper),
            'S',
            Content.shardEmber,
            'K',
            st[1]);

        // the Ember Lattice: shards, nodes and the tuner
        assembler(
            new ItemStack(UivContent.latticeShard, 2),
            20,
            new ItemStack(Content.crystalEmber, 4),
            new ItemStack(Items.ender_eye, 2),
            tm,
            1,
            c,
            1);
        assembler(
            new ItemStack(UivContent.latticeNode),
            60,
            hull.copy(),
            new ItemStack(UivContent.latticeShard, 4),
            new ItemStack(EvContent.crystalCell),
            ts,
            4,
            c,
            2);
        assembler(
            new ItemStack(UivContent.latticeTuner),
            20,
            new ItemStack(UivContent.latticeShard),
            new ItemStack(Content.emberDetector),
            tm,
            2,
            c,
            1);

        // Time Crystals (the Chrono Forge's catalyst) and the Chrono Forge round an Inferno Forge and a UIV hull
        assembler(
            new ItemStack(UivContent.timeCrystal),
            20,
            new ItemStack(Items.clock),
            new ItemStack(EvContent.crystalCluster),
            new ItemStack(Content.crystalEmber, 8),
            ts,
            2);
        assembler(
            new ItemStack(UivContent.chronoForge),
            120,
            hull.copy(),
            new ItemStack(Content.infernoForge),
            new ItemStack(UivContent.timeCrystal, 4),
            ts,
            8,
            tm,
            4,
            c,
            4);

        // the Transcendent Ember Jar
        assembler(
            new ItemStack(UivContent.transcendentJar),
            30,
            new ItemStack(Content.emberJar),
            new ItemStack(EvContent.crystalCell),
            ts,
            4,
            c,
            1);

        // UIV augments, made at UIV
        assembler(
            new ItemStack(UivContent.latticeLink, 1, UivContent.TIER),
            40,
            new ItemStack(UivContent.latticeShard, 2),
            new ItemStack(Content.emberJar),
            ts,
            2,
            c,
            1);
        assembler(
            new ItemStack(UivContent.chronoCharm, 1, UivContent.TIER),
            40,
            new ItemStack(UivContent.timeCrystal, 2),
            new ItemStack(Items.clock),
            ts,
            2,
            c,
            1);

        // Transcendent Sunsteel heads over the part stamps (kept), as the forged tools' assembler heads
        if (!OreDictionary.getOres("plateTranscendentSunsteel")
            .isEmpty() && ForgedMaterials.known(UivForged.TRANSCENDENT)) {
            for (int k = 0; k <= ToolParts.HEAD_SWORD; k++) assembler(
                ToolParts.make(k, UivForged.TRANSCENDENT),
                5 + 3 * HEAD_PLATES[k],
                "plateTranscendentSunsteel",
                HEAD_PLATES[k],
                new ItemStack(ForgedTier.partStamp, 0, k));
        } else EmbersModule.LOG
            .info("UIV: no Transcendent Sunsteel plates (or tool stats); its forged heads are left out");
        EmbersModule.LOG.info("UIV: {} assembler recipes, {} augments raised", added, RAISED.size());
    }
}
