package com.valier.magic.sorcery.nei;

/**
 * NEI's page for the Starlight Crafting Altar's own (tier 2) recipes. Its own class because NEI makes fresh handler
 * instances through the no-argument constructor (TemplateRecipeHandler.newInstance), which must give tier 2.
 */
public class StarlightAltarNei extends LuminousTableNei {

    public StarlightAltarNei() {
        super(2);
    }
}
