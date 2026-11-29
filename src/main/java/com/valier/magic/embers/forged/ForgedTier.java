package com.valier.magic.embers.forged;

import net.minecraft.item.Item;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersTier;
import com.valier.magic.embers.hybrid.TileDawnstoneAnvil;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.embers.hybrid.TileStarforge;
import com.valier.magic.embers.recipe.StampingRecipes;

import cpw.mods.fml.common.FMLCommonHandler;

/**
 * Forged tools, v1 (loaded by name as the "forged" age, after EV): a pickaxe, axe, shovel and sword built from a head,
 * a binding and a handle, Steam to EV.
 * <ul>
 * <li><b>Parts</b> ({@link ToolParts}, the API Sorcery's infusion uses): cast in the Stamper from the Melter's molten
 * metals with the new part stamps, or (the higher metals) made from plates in a GregTech assembler at the metal's
 * voltage; a GT rod is a handle and a GT ring a binding.</li>
 * <li><b>The Dawnstone Anvil</b> assembles them, swaps a part (the old one comes back worn) and repairs
 * ({@link ForgedAnvil}).</li>
 * <li><b>Improving parts:</b> the Rune Scribe etches a rune into a part as a trait (LV); the Starforge folds a head a
 * grade (MV) ({@link ForgedJobs}).</li>
 * <li><b>Traits</b> ({@link ToolTraits}): Dawnstone kindling, Starmetal starlit, Duskmetal both at half, Sunsteel
 * radiant; they run through the socket effect hooks ({@link ForgedEvents}).</li>
 * <li><b>Balance:</b> stats from GregTech's material data, never above the GT tool of the head's material
 * ({@link ToolStats}); broken, not lost; every forged tool is a socket host whose tier comes from its parts.</li>
 * </ul>
 * Its own files: lang {@code embers_forged.lang}, config {@code embers.forged}, self-test {@code embers.forged},
 * research on the Confluence tab, NEI pages for assembling and the part stamps.
 */
public final class ForgedTier implements EmbersTier {

    public static Item toolPart, partStamp, partStampRaw, reinforcingMesh;

    @Override
    public void register(Configuration config) {
        ForgedConfig.load(config);
        toolPart = Content.item(new ItemToolPart());
        ToolParts.item = toolPart;
        partStampRaw = Content.item(new ItemPartStamp(true));
        partStamp = Content.item(new ItemPartStamp(false));
        for (int k = 0; k < 4; k++) ForgedTools.TOOLS[k] = Content.item(new ItemForgedTool(k));
        reinforcingMesh = Content.item(new ItemReinforcingMesh());
        TraitEffects.registerDefaults();
        ForgedMaterials.registerDefaults();
        // hooks into the Embers machines (each a small extension point there)
        TileDawnstoneAnvil.EXTENSIONS.add(new ForgedAnvil());
        TileRuneScribe.EXTRA_JOBS.add(ForgedJobs.ETCH);
        TileRuneScribe.EXTRA_JOBS.add(ForgedJobs.REINFORCE);
        TileStarforge.EXTRA_JOBS.add(ForgedJobs.FOLD);
        StampingRecipes.EXTRAS.add(new ForgedStamping());
        MinecraftForge.EVENT_BUS.register(ForgedEvents.INSTANCE);
        FMLCommonHandler.instance()
            .bus()
            .register(ForgedEvents.INSTANCE); // ticks and pick-ups are on the FML bus
    }

    @Override
    public void init() {
        ForgedRecipes.crafting();
    }

    @Override
    public void postInit() {
        ForgedRecipes.machines();
        ForgedResearch.register();
    }

    @Override
    public void selfTests() {
        ForgedTests.register();
        ForgedReinforceTests.register();
    }

    @Override
    public void nei() {
        ForgedNei.register(); // a separate class, so NEI's types stay out of this one
    }
}
