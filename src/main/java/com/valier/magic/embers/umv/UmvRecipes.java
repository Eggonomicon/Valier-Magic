package com.valier.magic.embers.umv;

import java.util.LinkedHashSet;
import java.util.Set;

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
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTUtility;

/**
 * UMV recipes (postInit, once GregTech and BartWorks have their ore names), all in a UMV assembler: everything needs
 * UMV parts (the UMV hull; UMV circuits, {@code circuitExotic}; spacetime plates, {@code plateSpaceTime}) and SpaceTime
 * Astralite where it fits ({@code plateSpaceTimeAstralite}, falling back to spacetime, then infinity, while the
 * Werkstoff isn't in the pack).
 */
public final class UmvRecipes {

    private UmvRecipes() {}

    /** GregTech's practical UMV voltage. */
    static final int UMV = (int) GTValues.VP[UmvContent.TIER];
    /** Plates a head takes: pickaxe 3, axe 3, shovel 1, sword 2 (as the forged tools' assembler heads). */
    static final int[] HEAD_PLATES = { 3, 3, 1, 2 };
    /** Plates each Spacetime armour piece takes (helm, coat, greaves, boots), as vanilla armour's ingots. */
    static final int[] ARMOUR_PLATES = { 5, 8, 7, 4 };
    /** Self-tests: recipes added, forged heads added. */
    static int added, heads;
    /** The augments raised to UMV (their items). */
    static final Set<Item> RAISED = new LinkedHashSet<>();

    static String circuit() {
        return EmbersRecipes.ore(
            "circuitExotic",
            OrePrefixes.circuit.get(Materials.UMV)
                .toString());
    }

    static String spacetime() {
        return EmbersRecipes
            .ore(UmvContent.SPACETIME_PLATE, EmbersRecipes.ore("plateInfinity", "plateCosmicNeutronium"));
    }

    static String astralite() {
        return EmbersRecipes.ore("plateSpaceTimeAstralite", spacetime());
    }

    static ItemStack hull() {
        return ItemList.Hull_UMV.hasBeenSet() ? ItemList.Hull_UMV.get(1) : ItemList.Hull_MAX.get(1);
    }

    private static void assembler(ItemStack out, int seconds, Object... in) {
        EmbersRecipes.assemblerAt(out, seconds, UMV, in);
        added++;
    }

    public static void register() {
        String umv = circuit(), st = spacetime(), sta = astralite();

        // socket tier XIII: the tier-12 Socket Frame
        assembler(new ItemStack(Content.socketFrame, 1, UmvContent.TIER), 30, st, 2, sta, 1, umv, 1);

        // every augment there is raised to UMV (11 to 12), the later ages' as well as the earlier
        for (SocketType t : SocketTypes.all()) {
            if (!(t.item instanceof ItemAugment a) || a.firstTier >= UmvContent.TIER || !RAISED.add(t.item)) continue;
            assembler(
                new ItemStack(t.item, 1, UmvContent.TIER),
                40,
                new ItemStack(t.item, 1, UmvContent.TIER - 1),
                st,
                2,
                sta,
                1,
                umv,
                1);
        }

        // spacetime rune stencils: Before (a book: what was), After (an eye of ender: what comes), on spacetime
        Object[][] stencils = { { UmvContent.stencilBefore, new ItemStack(Items.book) },
            { UmvContent.stencilAfter, new ItemStack(Items.ender_eye) } };
        for (Object[] s : stencils) EmbersRecipes.shaped(
            new ItemStack(Content.runeStencil, 1, (Integer) s[0]),
            "APA",
            "SKS",
            "APA",
            'A',
            st,
            'P',
            new ItemStack(Items.paper),
            'S',
            Content.shardEmber,
            'K',
            s[1]);

        // the Rift Bore: an Ember Bore opened onto the void round a UMV hull
        assembler(
            new ItemStack(UmvContent.riftBore),
            120,
            hull(),
            new ItemStack(Content.emberBore),
            sta,
            8,
            st,
            4,
            umv,
            4);

        // the Spacetime Catalyst: four of the bore's own cells, bound in spacetime (no circuit: it is used up)
        assembler(new ItemStack(UmvContent.catalyst), 20, new ItemStack(UmvContent.voidCell, 4), st, 1, sta, 2);

        // Spacetime armour: SpaceTime Astralite over Void Ember Cells; coat, greaves and boots on the Ashen pieces
        ItemStack[] base = { new ItemStack(Items.diamond_helmet), new ItemStack(EvContent.ashenCloak),
            new ItemStack(EvContent.ashenLeggings), new ItemStack(EvContent.ashenBoots) };
        for (int t = 0; t < 4; t++) assembler(
            new ItemStack(UmvContent.ARMOUR[t]),
            60,
            base[t],
            sta,
            ARMOUR_PLATES[t],
            new ItemStack(UmvContent.voidCell, 8),
            umv,
            2);

        forgedHeads();
        EmbersModule.LOG
            .info("Embers UMV: {} assembler recipes, {} augments raised, {} forged heads", added, RAISED.size(), heads);
    }

    /**
     * SpaceTime Astralite heads in the UMV assembler: the four v1 heads over their part stamps (not used up), and the
     * hammer (6 plates, 2 rods) and excavator heads (4 plates, 2 rods), told apart by a programmed circuit. Only when
     * the Werkstoff is in the pack with tool stats.
     */
    static void forgedHeads() {
        String metal = UmvForged.MATERIAL, plate = "plate" + metal, rod = "stick" + metal;
        if (OreDictionary.getOres(plate)
            .isEmpty() || !ForgedMaterials.known(metal)) {
            EmbersModule.LOG
                .info("Embers UMV: no {} with tool stats, the SpaceTime Astralite heads are left out", plate);
            return;
        }
        if (!ToolParts.EXTRA_HEAD_SAMPLES.contains(metal)) ToolParts.EXTRA_HEAD_SAMPLES.add(metal);
        for (int k = 0; k <= ToolParts.HEAD_SWORD; k++) {
            assembler(
                ToolParts.make(k, metal),
                5 + 3 * HEAD_PLATES[k],
                plate,
                HEAD_PLATES[k],
                new ItemStack(ForgedTier.partStamp, 0, k));
            heads++;
        }
        boolean rods = !OreDictionary.getOres(rod)
            .isEmpty();
        Object[][] big = { { ToolParts.HEAD_HAMMER, 6, 30, 6 }, { ToolParts.HEAD_EXCAVATOR, 4, 25, 7 } };
        for (Object[] b : big) {
            GTValues.RA.stdBuilder()
                .itemInputs(
                    new Object[] { plate, b[1] },
                    rods ? new Object[] { rod, 2 } : new Object[] { plate, 2 },
                    GTUtility.getIntegratedCircuit((Integer) b[3]))
                .itemOutputs(ToolParts.make((Integer) b[0], metal))
                .duration((Integer) b[2] * 20)
                .eut(UMV)
                .addTo(RecipeMaps.assemblerRecipes);
            added++;
            heads++;
        }
    }
}
