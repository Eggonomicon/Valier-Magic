package com.valier.magic.embers.forged;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import gregtech.api.enums.Materials;

/**
 * What a forged part's material is worth, read from GregTech's own material data so forged tools stay in line with GT
 * tools: durability ({@code mDurability}), mining speed ({@code mToolSpeed}) and tool quality ({@code mToolQuality},
 * the harvest level). A material is named as GregTech names it ({@code Materials.mName}, e.g. "StainlessSteel") or, for
 * BartWorks Werkstoffs such as Valier Magic's own alloys, by its ore dictionary name ("Dawnstone", "Sunsteel"). GT
 * tools of a Werkstoff use its bridge material, so its stats are read from there when it has one.
 * <p>
 * Also the material traits: Dawnstone kindling, Starmetal starlit, Duskmetal both at half, Sunsteel radiant. Plain GT
 * metals carry none; their GT stats are their strength. Later ages add theirs with {@link #addTrait}.
 */
public final class ForgedMaterials {

    private ForgedMaterials() {}

    /** A material's tool numbers. */
    public static final class Stats {

        public final String name, displayName;
        public final int durability, quality, colour;
        public final float speed;
        /** The GregTech material (a Werkstoff's bridge), or null: what a GT tool of this material is made from. */
        public final Materials gt;

        Stats(String name, String displayName, int durability, float speed, int quality, int colour, Materials gt) {
            this.name = name;
            this.displayName = displayName;
            this.durability = durability;
            this.speed = speed;
            this.quality = quality;
            this.colour = colour;
            this.gt = gt;
        }
    }

    /** A trait a material gives every part made of it: id, level and a strength factor (Duskmetal: 0.5). */
    public static final class MaterialTrait {

        public final String id;
        public final int level;
        public final double scale;

        MaterialTrait(String id, int level, double scale) {
            this.id = id;
            this.level = level;
            this.scale = scale;
        }
    }

    private static final Map<String, Stats> CACHE = new ConcurrentHashMap<>();
    private static final Map<String, List<MaterialTrait>> TRAITS = new LinkedHashMap<>();

    /** The material's tool numbers, or null if it has none (unknown, or a GT material without tool stats). */
    public static Stats stats(String name) {
        if (name == null || name.isEmpty()) return null;
        Stats s = CACHE.get(name);
        if (s != null) return s;
        s = lookUp(name);
        if (s != null) CACHE.put(name, s); // misses aren't cached: a Werkstoff may still be on its way
        return s;
    }

    public static boolean known(String name) {
        return stats(name) != null;
    }

    /** Display name for tooltips and item names ("Stainless Steel"); the raw name if unknown. */
    public static String displayName(String name) {
        Stats s = stats(name);
        return s == null ? String.valueOf(name) : s.displayName;
    }

    public static int colour(String name) {
        Stats s = stats(name);
        return s == null ? 0xFFFFFF : s.colour;
    }

    /** Materials whose GregTech colour paints a tool badly: GT's wood is a near-black orange. */
    private static final Map<String, Integer> RENDER_COLOUR = new HashMap<>();

    static {
        RENDER_COLOUR.put("Wood", 0x966C3E);
    }

    /**
     * The colour a forged tool or part is tinted with. The sprites are grey and carry the shading, so the tint is the
     * material's GregTech colour brought toward full brightness (at most x1.4), its hue kept and a coloured metal a
     * little more saturated: a plain multiply by a dark GT colour (Dawnstone's 166, 120, 60) makes the part muddy.
     * {@code tools/gen_forged_sprites.py} (tint_lift) mirrors it for its preview.
     */
    public static int renderColour(String name) {
        Integer o = RENDER_COLOUR.get(name);
        return o != null ? o : lift(colour(name));
    }

    /** {@link #renderColour}'s lift for a colour from elsewhere (a material with no tool numbers here). */
    public static int liftColour(int rgb) {
        return lift(rgb);
    }

    static int lift(int rgb) {
        double r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        double max = Math.max(1, Math.max(r, Math.max(g, b)));
        double f = Math.min(1.4, Math.max(1.0, 235 / max));
        r = Math.min(255, r * f);
        g = Math.min(255, g * f);
        b = Math.min(255, b * f);
        double v = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b));
        double s = v <= 0 ? 0 : (v - min) / v;
        if (s > 0.12) { // more saturation, the brightest channel kept: c' = v - (v - c) * q
            double q = Math.min(1.12, 1 / s);
            r = v - (v - r) * q;
            g = v - (v - g) * q;
            b = v - (v - b) * q;
        }
        return (int) Math.round(r) << 16 | (int) Math.round(g) << 8 | (int) Math.round(b);
    }

    private static Stats lookUp(String name) {
        Materials m = Materials.get(name);
        if (m != null && m != Materials._NULL && m.mDurability > 0 && m.mToolSpeed > 0) return of(name, m);
        try {
            return Bw.lookUp(name);
        } catch (Throwable t) {
            return null; // no BartWorks
        }
    }

    static Stats of(String name, Materials m) {
        short[] c = m.mRGBa;
        int colour = c == null || c.length < 3 ? 0xFFFFFF : (c[0] & 255) << 16 | (c[1] & 255) << 8 | (c[2] & 255);
        String display = m.mDefaultLocalName == null || m.mDefaultLocalName.isEmpty() ? name : m.mDefaultLocalName;
        return new Stats(name, display, m.mDurability, m.mToolSpeed, m.mToolQuality, colour, m);
    }

    /** Only touched with BartWorks' classes present (they ship inside the GregTech jar). */
    static final class Bw {

        static Stats lookUp(String name) {
            bartworks.system.material.Werkstoff w = bartworks.system.material.Werkstoff.werkstoffVarNameHashMap
                .get(name);
            if (w == null) w = bartworks.system.material.Werkstoff.werkstoffNameHashMap.get(name);
            if (w == null) return null;
            Materials b = w.getBridgeMaterial();
            short[] c = w.getRGBA();
            int colour = c == null || c.length < 3 ? 0xFFFFFF : (c[0] & 255) << 16 | (c[1] & 255) << 8 | (c[2] & 255);
            String display = w.getDefaultName();
            if (b != null && b != Materials._NULL && b.mDurability > 0 && b.mToolSpeed > 0)
                return new Stats(name, display, b.mDurability, b.mToolSpeed, b.mToolQuality, colour, b);
            if (w.getDurability() <= 0 || w.getToolSpeed() <= 0) return null;
            return new Stats(name, display, w.getDurability(), w.getToolSpeed(), w.getToolQuality(), colour, null);
        }
    }

    // ---- material traits

    /** Gives every part of {@code material} a trait (later ages: Astralite, ...). */
    public static synchronized void addTrait(String material, String traitId, int level, double scale) {
        List<MaterialTrait> l = new ArrayList<>(TRAITS.getOrDefault(material, Collections.emptyList()));
        l.add(new MaterialTrait(traitId, level, scale));
        TRAITS.put(material, Collections.unmodifiableList(l));
    }

    public static List<MaterialTrait> traits(String material) {
        List<MaterialTrait> l = material == null ? null : TRAITS.get(material);
        return l == null ? Collections.emptyList() : l;
    }

    /** The materials that carry traits, for the codex and NEI. */
    public static java.util.Set<String> withTraits() {
        return Collections.unmodifiableSet(TRAITS.keySet());
    }

    /**
     * The roadmap's traits: Dawnstone (Steam) kindling, Starmetal (LV-MV) starlit, Duskmetal (MV) both at half,
     * Sunsteel (EV) radiant. A level acts like a grade-I socketable of tier level - 1 ({@link ToolTraits#power}).
     */
    static void registerDefaults() {
        addTrait("Dawnstone", TraitEffects.KINDLING, 1, 1.0);
        addTrait("Starmetal", TraitEffects.STARLIT, 2, 1.0);
        addTrait("Duskmetal", TraitEffects.KINDLING, 3, 0.5);
        addTrait("Duskmetal", TraitEffects.STARLIT, 3, 0.5);
        addTrait("Sunsteel", TraitEffects.RADIANT, 5, 1.0);
    }

    // ---- which materials get parts

    /**
     * Materials the GT assembler makes heads of from plates, with the voltage tier of the recipe (1 LV ... 4 EV); later
     * ages add theirs with {@link #addAssembled}.
     */
    static final List<Object[]> ASSEMBLED = new ArrayList<>(
        java.util.Arrays.asList(
            new Object[][] { { "Copper", 1 }, { "Bronze", 1 }, { "Iron", 1 }, { "WroughtIron", 1 }, { "Dawnstone", 1 },
                { "Steel", 1 }, { "Aluminium", 2 }, { "Starmetal", 2 }, { "Duskmetal", 2 }, { "BlackSteel", 2 },
                { "StainlessSteel", 3 }, { "Titanium", 4 }, { "Sunsteel", 4 } }));

    /** The voltage tier of the metal's GT assembler head recipe (1 LV ...), or -1 if it has none (1.7). */
    public static synchronized int assembledTier(String metal) {
        for (Object[] m : ASSEMBLED) if (m[0].equals(metal)) return (Integer) m[1];
        return -1;
    }

    /** The metals with GT assembler heads, in order (1.7: Forgecraft makes its parts of them too). */
    public static synchronized java.util.List<String> assembledMetals() {
        java.util.List<String> l = new ArrayList<>();
        for (Object[] m : ASSEMBLED) l.add((String) m[0]);
        return l;
    }

    /** Sample materials for the creative tab and NEI, low to high; later ages add theirs with {@link #addSample}. */
    static final List<String> SAMPLES = new ArrayList<>(
        java.util.Arrays.asList(
            "Copper",
            "Bronze",
            "Iron",
            "Dawnstone",
            "Steel",
            "Starmetal",
            "Duskmetal",
            "StainlessSteel",
            "Titanium",
            "Sunsteel"));

    /**
     * A later age's head material for the GT assembler, at voltage {@code tier} (ZPM: Nova alloy at 7). preInit: the
     * forged age adds the recipes in postInit, for each metal whose plates exist.
     */
    public static synchronized void addAssembled(String metal, int tier) {
        for (Object[] m : ASSEMBLED) if (m[0].equals(metal)) return;
        ASSEMBLED.add(new Object[] { metal, tier });
    }

    /** A later age's sample material for the creative tab and NEI (shown only once it has tool stats). */
    public static synchronized void addSample(String material) {
        if (material != null && !SAMPLES.contains(material)) SAMPLES.add(material);
    }
}
