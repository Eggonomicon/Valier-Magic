package com.valier.magic.client.dev;

import java.awt.image.BufferedImage;
import java.io.File;
import java.io.InputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.config.ConfigCategory;
import net.minecraftforge.common.config.Property;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;

import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Page;
import com.valier.magic.codex.Research;
import com.valier.magic.config.MagicConfig;

import cpw.mods.fml.common.registry.GameData;

/**
 * The wiki's data, written by the dev client ({@code -PvalierWiki}) to {@code run/valiermagic-wiki/}: {@code dump.json}
 * (every Valier Magic item and block subtype with its name and tooltip, the recipes that make or use them or our
 * materials, every research with its text, every config value, the quest bundle) and a 64 px icon per item
 * ({@code icons/<name>_<damage>.png}). Other recipe kinds (Sorcery's altars) come in through {@link #addRecipeSource}.
 */
public final class WikiDump {

    private WikiDump() {}

    /**
     * A named list of recipes, each a map of plain values (strings, numbers, lists, maps, item maps from
     * {@link #item}).
     */
    private static final Map<String, Supplier<List<Map<String, Object>>>> SOURCES = new LinkedHashMap<>();

    public static void addRecipeSource(String name, Supplier<List<Map<String, Object>>> source) {
        SOURCES.put(name, source);
    }

    /** Ore names of our materials: GT recipes that make or use them are ours too. */
    static final String[] MATERIALS = { "Dawnstone", "Starmetal", "Duskmetal", "Sunsteel", "Astralite",
        "DawnforgedSteel", "NovaAlloy", "Eventide", "CosmicSunsteel", "StarforgedInfinity", "TranscendentSunsteel",
        "SpaceTimeAstralite", "StarmatterEventide", "ConfluentMagmatter" };

    /** The dump as a no-scene shot that saves no screenshot. */
    static DevClient.Shot shot() {
        return new DevClient.Shot() {

            @Override
            public String file() {
                return "";
            }

            @Override
            public boolean needsScene() {
                return false;
            }

            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                if (t == 1) {
                    try {
                        write(mc);
                    } catch (Throwable e) {
                        DevClient.log("FAIL the wiki dump: " + e);
                        com.valier.magic.ValierMagic.LOG.error("[DevClient] wiki dump", e);
                    }
                }
                return t >= 2;
            }
        };
    }

    @SuppressWarnings("unchecked")
    static List<ItemStack> subtypes(Item it) {
        List<ItemStack> list = new ArrayList<>();
        try {
            it.getSubItems(it, it.getCreativeTab(), list);
        } catch (Throwable ignored) {}
        if (list.isEmpty()) list.add(new ItemStack(it));
        return list;
    }

    /**
     * A subtype's file name: {@code <name>_<damage>}, plus {@code _<n>} for the n-th subtype sharing a damage value
     * (forged tools and parts differ in their NBT only).
     */
    static String fileName(ItemStack s, int n) {
        String name = GameData.getItemRegistry()
            .getNameForObject(s.getItem());
        String base = (name == null ? "unknown" : name.replace("valiermagic:", "")) + "_" + s.getItemDamage();
        return s.hasTagCompound() && n > 0 ? base + "_" + n : base;
    }

    static void write(Minecraft mc) throws Exception {
        File dir = new File(mc.mcDataDir, "valiermagic-wiki");
        File icons = new File(dir, "icons");
        if (!icons.mkdirs() && !icons.isDirectory()) throw new IllegalStateException("can't make " + icons);
        Map<String, Object> root = new LinkedHashMap<>();
        // items, with icons
        List<Map<String, Object>> items = new ArrayList<>();
        IconRenderer ir = new IconRenderer(mc, 64);
        try {
            for (Object o : GameData.getItemRegistry()) {
                Item it = (Item) o;
                String name = GameData.getItemRegistry()
                    .getNameForObject(it);
                if (name == null || !name.startsWith("valiermagic:")) continue;
                int n = 0;
                for (ItemStack s : subtypes(it)) {
                    Map<String, Object> m = item(s);
                    List<String> tip = new ArrayList<>();
                    try {
                        for (Object line : s.getTooltip(mc.thePlayer, false))
                            tip.add(EnumChatFormatting.getTextWithoutFormattingCodes(String.valueOf(line)));
                    } catch (Throwable ignored) {}
                    m.put("tooltip", tip);
                    m.put(
                        "tab",
                        it.getCreativeTab() == null ? null
                            : it.getCreativeTab()
                                .getTabLabel());
                    String icon = fileName(s, n++) + ".png";
                    if (ir.write(s, new File(icons, icon))) m.put("icon", "icons/" + icon);
                    items.add(m);
                }
            }
        } finally {
            ir.close();
        }
        root.put("items", items);
        // recipes
        Map<String, Object> recipes = new LinkedHashMap<>();
        recipes.put("crafting", crafting());
        recipes.put("gregtech", gregtech());
        for (Map.Entry<String, Supplier<List<Map<String, Object>>>> e : SOURCES.entrySet()) {
            try {
                recipes.put(
                    e.getKey(),
                    e.getValue()
                        .get());
            } catch (Throwable t) {
                DevClient.log("FAIL recipe source " + e.getKey() + ": " + t);
            }
        }
        root.put("recipes", recipes);
        root.put("research", research());
        root.put("config", config());
        Gson gson = new GsonBuilder().setPrettyPrinting()
            .disableHtmlEscaping()
            .create();
        try (Writer w = new OutputStreamWriter(
            Files.newOutputStream(new File(dir, "dump.json").toPath()),
            StandardCharsets.UTF_8)) {
            gson.toJson(root, w);
        }
        try (InputStream in = WikiDump.class.getResourceAsStream("/assets/valiermagic/quests/bundle.json")) {
            if (in != null) Files.copy(in, new File(dir, "quests.json").toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
        DevClient.log("wiki dump: " + items.size() + " items, written to " + dir);
    }

    // ---- items and stacks

    public static Map<String, Object> item(ItemStack s) {
        Map<String, Object> m = new LinkedHashMap<>();
        if (s == null || s.getItem() == null) return m;
        m.put(
            "id",
            GameData.getItemRegistry()
                .getNameForObject(s.getItem()));
        m.put("damage", s.getItemDamage());
        if (s.stackSize != 1) m.put("count", s.stackSize);
        try {
            m.put("name", s.getDisplayName());
        } catch (Throwable t) {
            m.put("name", "?");
        }
        return m;
    }

    static Map<String, Object> fluid(FluidStack f) {
        Map<String, Object> m = new LinkedHashMap<>();
        if (f == null || f.getFluid() == null) return m;
        m.put(
            "fluid",
            f.getFluid()
                .getName());
        m.put("name", f.getLocalizedName());
        m.put("mB", f.amount);
        return m;
    }

    private static IdentityHashMap<Object, String> oreLists;

    /** A recipe input: an item, an ore name (for an ore dictionary list), or null. */
    static Object input(Object o) {
        if (o == null) return null;
        if (o instanceof ItemStack s) return item(s);
        if (o instanceof String s) return "ore:" + s;
        if (o instanceof List<?>list) {
            if (oreLists == null) {
                oreLists = new IdentityHashMap<>();
                for (String n : OreDictionary.getOreNames()) oreLists.put(OreDictionary.getOres(n), n);
            }
            String n = oreLists.get(list);
            if (n != null) return "ore:" + n;
            List<Object> any = new ArrayList<>();
            for (Object e : list) any.add(input(e));
            return any;
        }
        return String.valueOf(o);
    }

    static boolean ours(ItemStack s) {
        if (s == null || s.getItem() == null) return false;
        String n = GameData.getItemRegistry()
            .getNameForObject(s.getItem());
        if (n != null && n.startsWith("valiermagic:")) return true;
        for (int id : OreDictionary.getOreIDs(s)) {
            String ore = OreDictionary.getOreName(id);
            for (String m : MATERIALS) if (ore.endsWith(m)) return true;
        }
        return false;
    }

    static boolean oursAny(Object o) {
        if (o instanceof ItemStack s) return ours(s);
        if (o instanceof List<?>l) {
            for (Object e : l) if (oursAny(e)) return true;
        }
        if (o instanceof Object[]a) {
            for (Object e : a) if (oursAny(e)) return true;
        }
        return false;
    }

    // ---- recipes

    @SuppressWarnings("unchecked")
    static List<Map<String, Object>> crafting() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Object o : CraftingManager.getInstance()
            .getRecipeList()) {
            IRecipe r = (IRecipe) o;
            ItemStack result = r.getRecipeOutput();
            Object[] in;
            int width = 0;
            String kind;
            try {
                if (r instanceof ShapedOreRecipe sr) {
                    in = sr.getInput();
                    width = field(sr, "width");
                    kind = "shaped";
                } else if (r instanceof ShapedRecipes sr) {
                    in = sr.recipeItems;
                    width = sr.recipeWidth;
                    kind = "shaped";
                } else if (r instanceof ShapelessOreRecipe sr) {
                    in = sr.getInput()
                        .toArray();
                    kind = "shapeless";
                } else if (r instanceof ShapelessRecipes sr) {
                    in = sr.recipeItems.toArray();
                    kind = "shapeless";
                } else continue;
            } catch (Throwable t) {
                continue;
            }
            if (!ours(result) && !oursAny(in)) continue;
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("kind", kind);
            if (width > 0) m.put("width", width);
            List<Object> ins = new ArrayList<>();
            for (Object e : in) ins.add(input(e));
            m.put("in", ins);
            m.put("out", item(result));
            out.add(m);
        }
        return out;
    }

    static int field(Object o, String name) throws ReflectiveOperationException {
        java.lang.reflect.Field f = ShapedOreRecipe.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.getInt(o);
    }

    static List<Map<String, Object>> gregtech() {
        List<Map<String, Object>> out = new ArrayList<>();
        try {
            for (Map.Entry<String, gregtech.api.recipe.RecipeMap<?>> e : gregtech.api.recipe.RecipeMap.ALL_RECIPE_MAPS
                .entrySet()) {
                for (gregtech.api.util.GTRecipe r : e.getValue()
                    .getAllRecipes()) {
                    if (!oursAny(r.mInputs) && !oursAny(r.mOutputs)) continue;
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("map", e.getKey());
                    m.put("machine", StatCollector.translateToLocal(e.getValue().unlocalizedName));
                    List<Object> ins = new ArrayList<>(), outs = new ArrayList<>();
                    if (r.mInputs != null) for (ItemStack s : r.mInputs) if (s != null) ins.add(item(s));
                    if (r.mFluidInputs != null) for (FluidStack f : r.mFluidInputs) if (f != null) ins.add(fluid(f));
                    if (r.mOutputs != null) for (ItemStack s : r.mOutputs) if (s != null) outs.add(item(s));
                    if (r.mFluidOutputs != null) for (FluidStack f : r.mFluidOutputs) if (f != null) outs.add(fluid(f));
                    m.put("in", ins);
                    m.put("out", outs);
                    m.put("eut", r.mEUt);
                    m.put("seconds", r.mDuration / 20.0);
                    m.put("tier", tierOf(r.mEUt));
                    if (r.mSpecialValue != 0) m.put("special", r.mSpecialValue);
                    out.add(m);
                }
            }
        } catch (Throwable t) {
            DevClient.log("FAIL GregTech recipes: " + t);
        }
        return out;
    }

    static final String[] TIERS = { "ULV", "LV", "MV", "HV", "EV", "IV", "LuV", "ZPM", "UV", "UHV", "UEV", "UIV", "UMV",
        "UXV", "MAX" };

    /** The voltage tier a recipe's EU/t needs. */
    static String tierOf(int eut) {
        long v = 8;
        for (String t : TIERS) {
            if (eut <= v) return t;
            v *= 4;
        }
        return "MAX";
    }

    // ---- research and config

    static List<Map<String, Object>> research() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Research r : Codex.all()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", r.id);
            m.put("tab", r.tab.id);
            m.put("tabTitle", StatCollector.translateToLocal(r.tab.titleKey));
            m.put("col", r.col);
            m.put("row", r.row);
            m.put("title", StatCollector.translateToLocal(r.titleKey));
            m.put("icon", item(r.icon));
            m.put("requires", r.requires());
            List<Object> pages = new ArrayList<>();
            for (Page p : r.pages()) {
                Map<String, Object> pm = new LinkedHashMap<>();
                pm.put(
                    "kind",
                    p.kind.name()
                        .toLowerCase());
                if (p.key != null) pm.put(
                    "text",
                    EnumChatFormatting.getTextWithoutFormattingCodes(StatCollector.translateToLocal(p.key)));
                if (p.stack != null) pm.put("item", item(p.stack));
                pages.add(pm);
            }
            m.put("pages", pages);
            List<String> unlocks = new ArrayList<>();
            for (Object u : r.unlocks()) unlocks.add(String.valueOf(u));
            m.put("unlocks", unlocks);
            out.add(m);
        }
        return out;
    }

    static Map<String, Object> config() {
        Map<String, Object> out = new LinkedHashMap<>();
        if (MagicConfig.config == null) return out;
        for (String cat : MagicConfig.config.getCategoryNames()) {
            ConfigCategory c = MagicConfig.config.getCategory(cat);
            Map<String, Object> m = new LinkedHashMap<>();
            for (Map.Entry<String, Property> e : c.entrySet()) {
                Property p = e.getValue();
                Map<String, Object> pm = new LinkedHashMap<>();
                pm.put("value", p.isList() ? p.getStringList() : p.getString());
                if (p.comment != null) pm.put("comment", p.comment);
                m.put(e.getKey(), pm);
            }
            out.put(cat, m);
        }
        return out;
    }

    /** Renders item icons into an off-screen buffer and saves them as PNGs. */
    static final class IconRenderer {

        final Minecraft mc;
        final int size;
        final Framebuffer fb;
        final RenderItem items = new RenderItem();

        IconRenderer(Minecraft mc, int size) {
            this.mc = mc;
            this.size = size;
            fb = new Framebuffer(size, size, true);
        }

        boolean write(ItemStack s, File out) {
            try {
                fb.setFramebufferColor(0, 0, 0, 0);
                fb.framebufferClear();
                fb.bindFramebuffer(true);
                GL11.glMatrixMode(GL11.GL_PROJECTION);
                GL11.glPushMatrix();
                GL11.glLoadIdentity();
                GL11.glOrtho(0, 16, 16, 0, 1000, 3000);
                GL11.glMatrixMode(GL11.GL_MODELVIEW);
                GL11.glPushMatrix();
                GL11.glLoadIdentity();
                GL11.glTranslatef(0, 0, -2000);
                GL11.glEnable(GL11.GL_DEPTH_TEST);
                GL11.glEnable(GL12.GL_RESCALE_NORMAL);
                RenderHelper.enableGUIStandardItemLighting();
                items.renderItemAndEffectIntoGUI(mc.fontRenderer, mc.getTextureManager(), s, 0, 0);
                RenderHelper.disableStandardItemLighting();
                GL11.glDisable(GL11.GL_LIGHTING);
                ByteBuffer buf = BufferUtils.createByteBuffer(size * size * 4);
                GL11.glReadPixels(0, 0, size, size, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buf);
                GL11.glMatrixMode(GL11.GL_PROJECTION);
                GL11.glPopMatrix();
                GL11.glMatrixMode(GL11.GL_MODELVIEW);
                GL11.glPopMatrix();
                BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
                for (int y = 0; y < size; y++) for (int x = 0; x < size; x++) {
                    int i = (x + (size - 1 - y) * size) * 4;
                    int r = buf.get(i) & 255, g = buf.get(i + 1) & 255, b = buf.get(i + 2) & 255,
                        a = buf.get(i + 3) & 255;
                    img.setRGB(x, y, a << 24 | r << 16 | g << 8 | b);
                }
                ImageIO.write(img, "png", out);
                return true;
            } catch (Throwable t) {
                return false;
            } finally {
                mc.getFramebuffer()
                    .bindFramebuffer(true);
            }
        }

        void close() {
            fb.deleteFramebuffer();
            mc.getFramebuffer()
                .bindFramebuffer(true);
        }
    }
}
