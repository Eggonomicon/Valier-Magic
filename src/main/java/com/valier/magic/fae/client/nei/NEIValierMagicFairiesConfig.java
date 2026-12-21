package com.valier.magic.fae.client.nei;

import com.valier.magic.Tags;
import com.valier.magic.fae.FaeNei;

import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;
import codechicken.nei.recipe.TemplateRecipeHandler;

/**
 * Found by NEI by its name (NEI...Config): the fairies' three pages, Fairy Mutations, Fairy Species and the Fairy
 * Bower. The Bower is their catalyst. Nothing when the fae module is off. Only loaded when NEI is.
 */
public class NEIValierMagicFairiesConfig implements IConfigureNEI {

    @Override
    public void loadConfig() {
        if (!FaeNei.loaded()) return;
        TemplateRecipeHandler[] pages = { new FaeMutationNei(), new FaeSpeciesNei(), new FaeBowerNei() };
        for (TemplateRecipeHandler h : pages) {
            API.registerRecipeHandler(h);
            API.registerUsageHandler(h);
            API.addRecipeCatalyst(new net.minecraft.item.ItemStack(com.valier.magic.fae.FaeContent.bower), h);
            if (com.valier.magic.fae.FaeContent.bowerArcane != null)
                API.addRecipeCatalyst(new net.minecraft.item.ItemStack(com.valier.magic.fae.FaeContent.bowerArcane), h);
            if (com.valier.magic.fae.FaeContent.bowerElectric != null) API
                .addRecipeCatalyst(new net.minecraft.item.ItemStack(com.valier.magic.fae.FaeContent.bowerElectric), h);
        }
    }

    @Override
    public String getName() {
        return "Valier Magic: Fairies";
    }

    @Override
    public String getVersion() {
        return Tags.VERSION;
    }
}
