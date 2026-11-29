package com.valier.magic.confluence.codex;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Page;
import com.valier.magic.codex.Research;
import com.valier.magic.codex.Unlock;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.ConfluenceRites;
import com.valier.magic.confluence.IRite;
import com.valier.magic.confluence.RingShape;
import com.valier.magic.confluence.item.ItemHeartstone;
import com.valier.magic.confluence.rite.ConfluenceRite;
import com.valier.magic.confluence.rite.Workings;

/**
 * Confluence Circles' research on the Confluence tab (below the 1.0 hybrids, rows -2 to 1): columns by GT age (Steam
 * 8, LV 10, MV 12 ... UIV 30, two columns an age). Row 2 the heartstones, row 3 the circle and its rings, row 4
 * Quintessence, rows 5 and 6 Embers' rites; row 7 Sorcery's sky rites and row 9 its bosses (Sorcery's own entries).
 */
public final class ConfluenceResearch {

    private ConfluenceResearch() {}

    public static final String TAB = "confluence";
    static final String P = "confluence.";

    /** The Confluence tab's column of GT age t (Steam 0). */
    public static int col(int t) {
        return 8 + 2 * t;
    }

    static Research entry(String id, int col, int row, ItemStack icon) {
        String base = "valiermagic.research." + P + id;
        return Codex.research(P + id, TAB, col, row, icon, base);
    }

    static Page text(String id, int n) {
        return Page.text("valiermagic.research." + P + id + "." + n);
    }

    /** postInit: after the schools have registered their rites. */
    public static void register() {
        ItemHeartstone hs = (ItemHeartstone) ConfluenceContent.heartstone;
        // Steam: the Cold Star Shard, hidden until found
        entry("cold_star_shard", col(0), 3, new ItemStack(ConfluenceContent.coldStarShard))
            .pages(text("cold_star_shard", 1), Page.item(new ItemStack(ConfluenceContent.coldStarShard), null))
            .unlock(Unlock.pickedUp(new ItemStack(ConfluenceContent.coldStarShard)))
            .hidden();
        // LV: the circle
        entry("circles", col(1), 3, new ItemStack(ConfluenceContent.stone)).requires("confluence.kindled_crystal")
            .unlock(Unlock.gtTier(1))
            .pages(
                text("circles", 1),
                text("circles", 2),
                ring(1),
                Page.recipe(new ItemStack(ConfluenceContent.stone)),
                Page.recipe(new ItemStack(ConfluenceContent.emberInlay, 1, 0)),
                Page.recipe(new ItemStack(ConfluenceContent.plinth)),
                Page.recipe(hs.ofTier(1)),
                text("circles", 3))
            .round();
        entry("quintessence", col(1), 4, new ItemStack(ConfluenceContent.crystal)).requires(P + "circles")
            .unlock(Unlock.event("confluence.circle.formed"))
            .pages(
                text("quintessence", 1),
                text("quintessence", 2),
                Page.recipe(new ItemStack(ConfluenceContent.sigil, 1, 0)),
                Page.recipe(new ItemStack(ConfluenceContent.crystal), "Solidifier"),
                Page.recipe(new ItemStack(ConfluenceContent.cluster), "Solidifier"));
        entry("hatch", col(2), 3, new ItemStack(ConfluenceContent.hatch)).requires(P + "quintessence")
            .unlock(Unlock.gtTier(2))
            .pages(text("hatch", 1), text("hatch", 2), Page.recipe(new ItemStack(ConfluenceContent.hatch)));
        entry("fizzle", col(2), 4, new ItemStack(ConfluenceContent.wardFocus)).requires(P + "quintessence")
            .unlock(Unlock.event("confluence.failed"), Unlock.gtTier(2))
            .pages(text("fizzle", 1), Page.recipe(new ItemStack(ConfluenceContent.wardFocus)));
        // the rings
        String[] ringIds = { null, null, "ring_2", "ring_3", "ring_4", "ring_grand" };
        int[] ringMeta = { 0, 0, 0, 1, 2, 3 };
        String prev = P + "circles";
        for (int r = 2; r <= RingShape.MAX_RING; r++) {
            int t = RingShape.OPENS_AT[r];
            entry(ringIds[r], col(t), 3, new ItemStack(ConfluenceContent.joint, 1, ringMeta[r])).requires(prev)
                .unlock(Unlock.gtTier(t))
                .pages(
                    text(ringIds[r], 1),
                    ring(r),
                    Page.recipe(new ItemStack(ConfluenceContent.joint, 1, ringMeta[r])),
                    r >= 3 ? Page.recipe(new ItemStack(ConfluenceContent.emberInlay, 1, 1)) : text(ringIds[r], 2));
            prev = P + ringIds[r];
        }
        // the heartstones: one per age, each a Working in a circle of the age below
        for (int t = 2; t <= 13; t++) {
            String id = "heartstone_" + ItemHeartstone.AGES[t - 1];
            Research r = entry(id, col(t), 2, hs.ofTier(t))
                .requires(t == 2 ? P + "quintessence" : P + "heartstone_" + ItemHeartstone.AGES[t - 2])
                .unlock(Unlock.gtTier(t));
            List<Page> pages = new ArrayList<>();
            pages.add(Page.text("valiermagic.research.confluence.heartstone.1"));
            if (t <= Workings.LAST_IN_1_1) {
                if (Workings.TROPHY[t] != null) pages.add(Page.text("valiermagic.research.confluence." + id + ".boss"));
                pages.add(Page.recipe(hs.ofTier(t)));
            } else pages.add(Page.note("valiermagic.research.confluence.heartstone.later"));
            r.pages(pages.toArray(new Page[0]));
        }
        // Embers' rites: rows 5 and 6 by age
        Map<Integer, Integer> used = new HashMap<>();
        for (IRite rite : ConfluenceRites.all()) {
            if (!(rite instanceof ConfluenceRite cr) || cr.name()
                .equals("fusion")) continue;
            int t = cr.tier();
            int k = used.merge(t, 1, Integer::sum) - 1;
            int c = col(t) + k % 2, row = 5 + k / 2;
            String parent = t <= 1 ? P + "circles" : P + "heartstone_" + ItemHeartstone.AGES[t - 1];
            if (t >= 2 && cr.minRing() > 1 && RingShape.OPENS_AT[cr.minRing()] == t)
                parent = P + new String[] { null, null, "ring_2", "ring_3", "ring_4", "ring_grand" }[cr.minRing()];
            entry(cr.name(), c, row, cr.sigilStack()).requires(parent)
                .unlock(Unlock.gtTier(t))
                .pages(
                    text(cr.name(), 1),
                    Page.item(cr.sigilStack(), "valiermagic.confluence.rite." + cr.name() + ".tip"),
                    Page.recipe(cr.sigilStack()));
        }
    }

    /** A page drawing ring n round its stone. */
    public static Page ring(int n) {
        String[] rows = RingShape.rows(n);
        Map<Character, ItemStack> legend = new HashMap<>();
        legend.put('O', new ItemStack(ConfluenceContent.stone));
        legend.put('E', new ItemStack(ConfluenceContent.emberInlay, 1, 0));
        legend.put('F', new ItemStack(ConfluenceContent.emberInlay, 1, 1));
        net.minecraft.block.Block star = ConfluenceContent.starInlay();
        if (star != null) {
            legend.put('S', new ItemStack(star, 1, 0));
            legend.put('T', new ItemStack(star, 1, 1));
        }
        legend.put('P', new ItemStack(ConfluenceContent.plinth));
        for (int m = 0; m < 4; m++) legend.put((char) ('a' + m), new ItemStack(ConfluenceContent.joint, 1, m));
        return Page.multiblock("valiermagic.confluence.ring." + n, new String[][] { rows }, legend);
    }
}
