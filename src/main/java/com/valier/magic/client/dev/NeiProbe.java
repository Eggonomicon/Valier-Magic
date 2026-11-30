package com.valier.magic.client.dev;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.client.Minecraft;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.valier.magic.ValierMagic;

import codechicken.nei.recipe.GuiCraftingRecipe;
import codechicken.nei.recipe.GuiRecipeTab;
import codechicken.nei.recipe.GuiUsageRecipe;
import codechicken.nei.recipe.HandlerInfo;
import codechicken.nei.recipe.IRecipeHandler;
import codechicken.nei.recipe.RecipeCatalysts;
import cpw.mods.fml.common.registry.GameData;

/**
 * Dev-client NEI check ({@code gradlew runClient -PvalierDevClient -PforceEnableMixins=true -PvalierShots=neiprobe}):
 * lists Valier Magic's NEI handlers with their ids, tab info and catalysts, opens
 * every handler's page, then every Valier Magic item's recipe and usage pages, and reads each item's tooltip. Every
 * problem it sees is logged as "[DevClient] NEIPROBE ERROR".
 */
final class NeiProbe {

    private NeiProbe() {}

    static final int HANDLERS_PER = 8, ITEMS_PER = 24, ITEM_SHOTS = 62;
    static List<String> ids;
    static List<ItemStack> items;
    static int errors, crafting, usage, opened;

    /** Only when asked for: {@code -PvalierShots=neiprobe} (it takes several minutes). */
    static void add() {
        if (!System.getProperty("valiermagic.devclient.only", "")
            .contains("neiprobe")) return;
        DevClient.add(new Base("neiprobe-00-list") {

            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                if (t == 2) lists();
                return t >= 4;
            }
        });
        for (int k = 0; k < 8; k++) {
            final int from = k * HANDLERS_PER;
            DevClient.add(new Base(String.format("neiprobe-h%02d", k)) {

                @Override
                public boolean client(Minecraft mc, int t, int x, int y, int z) {
                    if (ids == null) lists();
                    if (t == 2) DevClient.creativeTab(mc, com.valier.magic.embers.Content.TAB);
                    int i = (t - 6) / 12, at = (t - 6) % 12;
                    if (t >= 6 && at == 0 && from + i < ids.size() && i < HANDLERS_PER) {
                        String id = ids.get(from + i);
                        try {
                            boolean ok = GuiCraftingRecipe.openRecipeGui(id);
                            opened++;
                            DevClient.log("NEIPROBE page " + id + " opened " + ok + " (" + mc.currentScreen + ")");
                            if (!ok) err("handler page " + id + " did not open", null);
                        } catch (Throwable e) {
                            err("handler page " + id, e);
                        }
                    }
                    return t >= 6 + 12 * Math.min(HANDLERS_PER, Math.max(0, ids.size() - from)) + 2;
                }
            });
        }
        for (int k = 0; k < ITEM_SHOTS; k++) {
            final int from = k * ITEMS_PER;
            final boolean last = k == ITEM_SHOTS - 1;
            DevClient.add(new Base(String.format("neiprobe-i%02d", k)) {

                @Override
                public boolean client(Minecraft mc, int t, int x, int y, int z) {
                    if (items == null) lists();
                    if (t == 2) DevClient.creativeTab(mc, com.valier.magic.embers.Content.TAB);
                    int i = (t - 6) / 8, at = (t - 6) % 8;
                    if (t >= 6 && i < ITEMS_PER && from + i < items.size()) {
                        ItemStack s = items.get(from + i);
                        String name = name(s);
                        if (at == 0) {
                            try {
                                List<?> tip = s.getTooltip(mc.thePlayer, true);
                                if (tip == null || tip.isEmpty()) err("empty tooltip " + name, null);
                            } catch (Throwable e) {
                                err("tooltip " + name, e);
                            }
                            try {
                                if (GuiCraftingRecipe.openRecipeGui("item", s.copy())) crafting++;
                            } catch (Throwable e) {
                                err("recipes of " + name, e);
                            }
                        }
                        if (at == 4) {
                            try {
                                if (GuiUsageRecipe.openRecipeGui("item", s.copy())) usage++;
                            } catch (Throwable e) {
                                err("usages of " + name, e);
                            }
                        }
                    }
                    boolean done = t >= 6 + 8 * Math.min(ITEMS_PER, Math.max(0, items.size() - from)) + 2;
                    if (done && last) DevClient.log(
                        "NEIPROBE done: " + ids.size()
                            + " Valier handler ids, "
                            + opened
                            + " pages opened, "
                            + items.size()
                            + " items ("
                            + Math.min(items.size(), ITEMS_PER * ITEM_SHOTS)
                            + " probed), "
                            + crafting
                            + " with recipes, "
                            + usage
                            + " with usages, "
                            + errors
                            + " errors");
                    return done;
                }
            });
        }
    }

    abstract static class Base implements DevClient.Shot {

        final String file;

        Base(String file) {
            this.file = file;
        }

        @Override
        public String file() {
            return file + ".png";
        }

        @Override
        public boolean needsScene() {
            return false;
        }

        @Override
        public boolean savesItself() {
            return true;
        }

        @Override
        public boolean hideGui() {
            return false;
        }
    }

    static void err(String what, Throwable e) {
        errors++;
        DevClient.log("NEIPROBE ERROR " + what + (e == null ? "" : ": " + e));
        if (e != null) ValierMagic.LOG.error("[DevClient] NEIPROBE", e);
    }

    static String name(ItemStack s) {
        Object n = GameData.getItemRegistry()
            .getNameForObject(s.getItem());
        return n + "@" + s.getItemDamage();
    }

    static void lists() {
        if (ids != null) return;
        Set<String> out = new LinkedHashSet<>();
        List<IRecipeHandler> all = new ArrayList<>();
        all.addAll(GuiCraftingRecipe.craftinghandlers);
        all.addAll(GuiUsageRecipe.usagehandlers);
        Set<IRecipeHandler> seen = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        int total = 0;
        for (IRecipeHandler h : all) {
            total++;
            if (!seen.add(h)) continue;
            if (!h.getClass()
                .getName()
                .startsWith("com.valier")) continue;
            String id = null, hid = null, name = null;
            int cats = -1;
            boolean info = false;
            try {
                id = h.getOverlayIdentifier();
                hid = h.getHandlerId();
                name = h.getRecipeName();
                cats = RecipeCatalysts.getRecipeCatalysts(h)
                    .size();
                HandlerInfo hi = GuiRecipeTab.getHandlerInfo(h);
                info = hi != null && hi != GuiRecipeTab.DEFAULT_HANDLER_INFO;
            } catch (Throwable e) {
                err(
                    "handler " + h.getClass()
                        .getName(),
                    e);
            }
            DevClient.log(
                "NEIPROBE handler " + h.getClass()
                    .getName()
                    + " overlayId="
                    + id
                    + " handlerId="
                    + hid
                    + " name="
                    + name
                    + " catalysts="
                    + cats
                    + " tabInfo="
                    + info
                    + (GuiCraftingRecipe.craftinghandlers.contains(h) ? " crafting" : "")
                    + (GuiUsageRecipe.usagehandlers.contains(h) ? " usage" : ""));
            if (cats == 0) err("no catalyst for " + id, null);
            if (id != null && !id.isEmpty()) out.add(id);
        }
        ids = new ArrayList<>(out);
        items = new ArrayList<>();
        for (Object o : GameData.getItemRegistry()) {
            Item it = (Item) o;
            Object n = GameData.getItemRegistry()
                .getNameForObject(it);
            if (n == null || !n.toString()
                .startsWith("valiermagic:")) continue;
            List<ItemStack> subs = new ArrayList<>();
            try {
                it.getSubItems(it, it.getCreativeTab(), subs);
            } catch (Throwable e) {
                err("sub-items of " + n, e);
            }
            if (subs.isEmpty()) subs.add(new ItemStack(it));
            items.addAll(subs);
        }
        DevClient.log(
            "NEIPROBE lists: " + total
                + " NEI handler entries, "
                + ids.size()
                + " Valier handler ids "
                + ids
                + ", "
                + items.size()
                + " Valier items");
    }
}
