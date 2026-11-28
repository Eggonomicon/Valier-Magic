package com.valier.magic.embers.nei;

import net.minecraft.item.ItemStack;

import com.valier.magic.Tags;
import com.valier.magic.embers.Content;

import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;

/**
 * Found by NEI by its name (NEI...Config): the Embers machines' recipe pages, with the machine as each page's catalyst.
 * Only loaded when NEI is.
 */
public class NEIValierMagicEmbersConfig implements IConfigureNEI {

    @Override
    public void loadConfig() {
        for (com.valier.magic.embers.EmbersTier t : com.valier.magic.embers.EmbersTier.loaded()) t.nei();
        register(new EmbersNeiHandlers.Melter(), new ItemStack(Content.melter));
        register(new EmbersNeiHandlers.Stamper(), new ItemStack(Content.stamper));
        register(new EmbersNeiHandlers.Mixer(), new ItemStack(Content.mixer));
        register(new EmbersNeiHandlers.RuneScribe(), new ItemStack(Content.runeScribe));
        register(new EmbersNeiHandlers.Kindling(), new ItemStack(Content.starfireHearth));
        register(new EmbersNeiHandlers.Socketing(), new ItemStack(Content.socketingTable));
        register(new EmbersNeiHandlers.Starforge(), new ItemStack(Content.starforge));
        register(new EmbersNeiHandlers.InfernoForge(), new ItemStack(Content.infernoForge));
    }

    private static void register(EmbersNeiHandler h, ItemStack machine) {
        API.registerRecipeHandler(h);
        API.registerUsageHandler(h);
        API.addRecipeCatalyst(machine, h);
    }

    @Override
    public String getName() {
        return "Valier Magic: Embers";
    }

    @Override
    public String getVersion() {
        return Tags.VERSION;
    }
}
