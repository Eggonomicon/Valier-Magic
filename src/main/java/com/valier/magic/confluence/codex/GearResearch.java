package com.valier.magic.confluence.codex;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.valier.magic.codex.Page;
import com.valier.magic.codex.Unlock;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.gear.ConfluenceGear;
import com.valier.magic.confluence.gear.EmberBaubles;
import com.valier.magic.confluence.gear.GearContent;
import com.valier.magic.confluence.gear.Homeward;
import com.valier.magic.confluence.gear.InvocationItems;

/**
 * Combined gear's research (1.3) on the Confluence tab, rows 14 and 15: the pieces, the Gauntlet and its plates, the
 * baubles and Homeward (Embers' texts); constellation sets, star weapons, Forms and star baubles (Sorcery's lines).
 */
public final class GearResearch {

    private GearResearch() {}

    static final String P = ConfluenceResearch.P;

    static ItemStack piece(Item i, int age) {
        ItemStack s = new ItemStack(i);
        ConfluenceGear.setCore(s, age, Aspect.IRON);
        return s;
    }

    static Page text(String id, int n) {
        return ConfluenceResearch.text(id, n);
    }

    public static void register() {
        int lv = ConfluenceResearch.col(1), mv = ConfluenceResearch.col(2), hv = ConfluenceResearch.col(3),
            ev = ConfluenceResearch.col(4), uv = ConfluenceResearch.col(8);
        ConfluenceResearch.entry("confluence_plate", lv, 14, piece(GearContent.chestplate, 1))
            .requires(P + "conjunction")
            .unlock(Unlock.gtTier(1))
            .pages(
                text("confluence_plate", 1),
                text("confluence_plate", 2),
                Page.recipe(piece(GearContent.chestplate, 1)),
                Page.recipe(piece(GearContent.helmet, 1)))
            .round();
        ConfluenceResearch.entry("confluence_weapons", lv + 1, 14, piece(GearContent.blade, 1))
            .requires(P + "confluence_plate")
            .unlock(Unlock.gtTier(1))
            .pages(
                text("confluence_weapons", 1),
                Page.recipe(piece(GearContent.blade, 1)),
                Page.recipe(piece(GearContent.glaive, 1)),
                Page.recipe(piece(GearContent.bow, 1)));
        ConfluenceResearch.entry("confluence_gauntlet", lv, 15, piece(GearContent.gauntlet, 1))
            .requires(P + "confluence_plate")
            .unlock(Unlock.gtTier(1))
            .pages(
                text("confluence_gauntlet", 1),
                text("confluence_gauntlet", 2),
                Page.recipe(piece(GearContent.gauntlet, 1)),
                text("confluence_gauntlet", 3),
                Page.recipe(InvocationItems.glyphOf(InvocationItems.FORCE, "confluence.flame")));
        ConfluenceResearch
            .entry("invocation_forms", lv + 1, 15, InvocationItems.glyphOf(InvocationItems.FORM, "sorcery.bolt"))
            .requires(P + "confluence_gauntlet")
            .unlock(Unlock.gtTier(1))
            .pages(text("invocation_forms", 1), text("invocation_forms", 2));
        ConfluenceResearch.entry("ember_baubles", mv, 15, new ItemStack(EmberBaubles.signet))
            .requires(P + "confluence_gauntlet")
            .unlock(Unlock.gtTier(2))
            .pages(
                text("ember_baubles", 1),
                Page.recipe(new ItemStack(EmberBaubles.signet)),
                Page.recipe(new ItemStack(EmberBaubles.vial)),
                Page.recipe(new ItemStack(EmberBaubles.orrery)),
                Page.recipe(new ItemStack(EmberBaubles.charm)),
                text("ember_baubles", 2),
                Page.recipe(new ItemStack(EmberBaubles.runeCharm)));
        Item vessel = cpw.mods.fml.common.registry.GameRegistry.findItem("valiermagic", "star_vessel");
        if (vessel != null) ConfluenceResearch.entry("star_baubles", mv + 1, 15, new ItemStack(vessel))
            .requires(P + "confluence_gauntlet")
            .unlock(Unlock.gtTier(1))
            .pages(text("star_baubles", 1), Page.recipe(new ItemStack(vessel)), text("star_baubles", 2));
        ConfluenceResearch.entry("constellation_sets", hv, 14, piece(GearContent.helmet, 3))
            .requires(P + "confluence_plate", P + "attunement_lattices")
            .unlock(Unlock.gtTier(3), Unlock.event("sorcery.gear.attuned"))
            .pages(text("constellation_sets", 1), text("constellation_sets", 2));
        ConfluenceResearch.entry("star_weapons", hv + 1, 14, piece(GearContent.glaive, 3))
            .requires(P + "confluence_weapons", P + "attunement_lattices")
            .unlock(Unlock.gtTier(3), Unlock.event("sorcery.gear.attuned"))
            .pages(text("star_weapons", 1), text("star_weapons", 2));
        ConfluenceResearch.entry("area_mining", hv, 15, piece(GearContent.blade, 3))
            .requires(P + "constellation_sets")
            .unlock(Unlock.gtTier(3))
            .pages(text("area_mining", 1));
        ConfluenceResearch.entry("homeward", ev, 14, new ItemStack(Homeward.waymarkStone))
            .requires(P + "ring_2")
            .unlock(Unlock.gtTier(4), Unlock.event("confluence.homeward"))
            .pages(text("homeward", 1), Page.recipe(new ItemStack(Homeward.waymarkStone)), text("homeward", 2));
        ConfluenceResearch.entry("eternal_gear", uv, 14, piece(GearContent.blade, 8))
            .requires(P + "star_weapons")
            .unlock(Unlock.gtTier(8))
            .pages(text("eternal_gear", 1));
        // 1.6: the Delving Wand, from Steam (Embers' Dawnstone), left of the Gauntlet
        ItemStack wand = com.valier.magic.confluence.delving.ItemDelvingWand.of(0);
        ConfluenceResearch.entry("delving_wand", ConfluenceResearch.col(0), 15, wand)
            .requires("embers.mixer")
            .unlock(Unlock.seen(wand), Unlock.pickedUp("ingotDawnstone"))
            .pages(
                text("delving_wand", 1),
                text("delving_wand", 2),
                Page.recipe(wand),
                text("delving_wand", 3),
                text("delving_wand", 4),
                Page.recipe(com.valier.magic.confluence.delving.ItemDelvingWand.of(1)),
                text("delving_wand", 5));
    }
}
