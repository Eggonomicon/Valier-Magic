package com.valier.magic.confluence.codex;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.valier.magic.codex.Page;
import com.valier.magic.codex.Unlock;
import com.valier.magic.confluence.engine.Engine;
import com.valier.magic.confluence.realm.RealmAltars;
import com.valier.magic.confluence.realm.RealmBlocks;

/**
 * The late ages' research (1.5) on the Confluence tab, row 17: the Confluence Realm, its wardens and the Heart, the
 * Confluence Engine and the Gyre (Embers' texts); the realm's sky, Fallen Stars and the Last Light (Sorcery's texts,
 * its ids: realm_sky, fallen_stars, last_light). Worldbridge and Ascension are rites, on the rites' rows.
 */
public final class RealmResearch {

    private RealmResearch() {}

    static final String P = ConfluenceResearch.P;

    static Page text(String id, int n) {
        return ConfluenceResearch.text(id, n);
    }

    public static void register() {
        int iv = ConfluenceResearch.col(5), uiv = ConfluenceResearch.col(11), umv = ConfluenceResearch.col(12),
            uxv = ConfluenceResearch.col(13);
        Item star = cpw.mods.fml.common.registry.GameRegistry.findItem("valiermagic", "starfall_cinder");
        ConfluenceResearch
            .entry("fallen_stars", iv, 17, star != null ? new ItemStack(star) : new ItemStack(RealmBlocks.stone))
            .requires(P + "circles")
            .unlock(Unlock.gtTier(5))
            .pages(text("fallen_stars", 1), text("fallen_stars", 2));
        ItemStack gate = new ItemStack(RealmBlocks.gate);
        ConfluenceResearch.entry("confluence_realm", uiv, 17, gate)
            .requires(P + "ring_grand")
            .unlock(Unlock.gtTier(11))
            .pages(
                text("confluence_realm", 1),
                Page.recipe(gate),
                text("confluence_realm", 2),
                text("confluence_realm", 3))
            .round();
        ConfluenceResearch.entry("realm_sky", uiv + 1, 17, new ItemStack(RealmBlocks.stone, 1, RealmBlocks.TURF))
            .requires(P + "confluence_realm")
            .unlock(Unlock.gtTier(11), Unlock.event("confluence.realm.entered"))
            .pages(text("realm_sky", 1), text("realm_sky", 2));
        ConfluenceResearch.entry("realm_wardens", uiv, 18, new ItemStack(RealmAltars.key, 1, 0))
            .requires(P + "confluence_realm")
            .unlock(Unlock.gtTier(11), Unlock.event("confluence.realm.entered"))
            .pages(text("realm_wardens", 1), text("realm_wardens", 2), text("realm_wardens", 3));
        ConfluenceResearch.entry("confluence_engine", umv, 17, new ItemStack(Engine.controller))
            .requires(P + "realm_wardens")
            .unlock(Unlock.gtTier(12), Unlock.event("confluence.realm.heart"))
            .pages(
                text("confluence_engine", 1),
                Page.recipe(new ItemStack(Engine.controller)),
                text("confluence_engine", 2),
                Page.recipe(new ItemStack(RealmBlocks.stone, 8, RealmBlocks.CASING)),
                text("confluence_engine", 3));
        ConfluenceResearch.entry("the_gyre", umv, 18, new ItemStack(Engine.gyreHeart))
            .requires(P + "realm_wardens")
            .unlock(Unlock.gtTier(12), Unlock.event("confluence.realm.heart"))
            .pages(text("the_gyre", 1), text("the_gyre", 2));
        ConfluenceResearch.entry("last_light", uxv, 17, new ItemStack(RealmAltars.altar, 1, RealmAltars.HEART))
            .requires(P + "the_gyre")
            .unlock(Unlock.gtTier(13))
            .pages(text("last_light", 1), text("last_light", 2));
    }
}
