package com.valier.magic.sorcery.nei;

import net.minecraft.item.ItemStack;

import com.valier.magic.Tags;
import com.valier.magic.sorcery.SorceryBlocks;

import codechicken.nei.api.API;
import codechicken.nei.api.IConfigureNEI;

/**
 * Found by NEI by its name (NEI...Config): Valier Sorcery's recipe pages, with the Luminous Crafting Table as the
 * catalyst of its own page. Only loaded when NEI is.
 */
public class NEIValierMagicSorceryConfig implements IConfigureNEI {

    @Override
    public void loadConfig() {
        LuminousTableNei table = new LuminousTableNei();
        API.registerRecipeHandler(table);
        API.registerUsageHandler(table);
        API.addRecipeCatalyst(new ItemStack(SorceryBlocks.luminousTable), table);
        StarlightAltarNei altar = new StarlightAltarNei();
        API.registerRecipeHandler(altar);
        API.registerUsageHandler(altar);
        API.addRecipeCatalyst(new ItemStack(SorceryBlocks.starlightAltar), altar);
        AttunementNei attune = new AttunementNei();
        API.registerRecipeHandler(attune);
        API.registerUsageHandler(attune);
        API.addRecipeCatalyst(new ItemStack(SorceryBlocks.attunementAltar), attune);
        API.addRecipeCatalyst(new ItemStack(SorceryBlocks.starlightAltar), table); // the altar makes the table's
                                                                                   // recipes too
    }

    @Override
    public String getName() {
        return "Valier Magic: Sorcery";
    }

    @Override
    public String getVersion() {
        return Tags.VERSION;
    }
}
