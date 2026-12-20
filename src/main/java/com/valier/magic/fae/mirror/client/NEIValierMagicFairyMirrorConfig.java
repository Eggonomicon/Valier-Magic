package com.valier.magic.fae.mirror.client;

import com.valier.magic.Tags;
import com.valier.magic.fae.mirror.Mirror;
import com.valier.magic.fae.mirror.MirrorFairies;

import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;
import codechicken.nei.recipe.TemplateRecipeHandler;

/** Found by NEI by its name: the mirrored fairies' produce and breeding pages. Nothing when the mirror is off. */
public class NEIValierMagicFairyMirrorConfig implements IConfigureNEI {

    @Override
    public void loadConfig() {
        if (!Mirror.available() || MirrorFairies.item == null) return;
        for (TemplateRecipeHandler h : new TemplateRecipeHandler[] { new MirrorProduceNei(), new MirrorBreedNei() }) {
            API.registerRecipeHandler(h);
            API.registerUsageHandler(h);
        }
    }

    @Override
    public String getName() {
        return "Valier Magic: Fairy Mirror";
    }

    @Override
    public String getVersion() {
        return Tags.VERSION;
    }
}
