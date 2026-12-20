package com.valier.magic.fae.genetics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.StatCollector;

/**
 * The fae species, as data (the design: about 90 at first, 150 in the end; phase 2 ships the common fae of the magical
 * biomes and the first art fae). A species is a row here, never a class: its look (body type, wing pattern, three
 * colours), its dust, the simple craft its dust makes now, what Magi-Tech's Separation seal should make of its dust
 * (merge data, {@link #separation}), and its default alleles for the other nine traits. Resource fae for Materia's
 * metals (phase 3) and realm fae (phases 3 to 5) are more rows of tiers {@link #RESOURCE} and {@link #REALM}.
 * <p>
 * <b>Append-only:</b> a species' index is saved in every fae item's genome and is its Fairy Dust's damage value.
 */
public final class FaeSpecies {

    /** Tiers: found in the world, bred from the arts' conditions, bred from art fae; later phases' kinds after. */
    public static final int COMMON = 0, ART = 1, HIGH = 2, RESOURCE = 3, REALM = 4;
    /** Body types (one drawing each, tinted): slender, stout, moth-winged. */
    public static final int SLENDER = 0, STOUT = 1, MOTH = 2;
    public static final String[] BODIES = { "slender", "stout", "moth" };
    /** Wing patterns (one drawing each, tinted). */
    public static final int VEINED = 0, EYED = 1, BANDED = 2, TATTERED = 3;
    public static final String[] WINGS = { "veined", "eyed", "banded", "tattered" };

    private static final List<FaeSpecies> TABLE = new ArrayList<>();

    public final int index;
    public final String key;
    public final int tier;
    public final boolean dominant;
    public int body, wings, bodyColor, wingColor, glowColor;
    /** Dust a cycle at steady glamour (the fraction rolled). */
    public double dustChance = 0.35;
    /** Default alleles, by {@link Trait} ordinal (the species slot holds this species). */
    public final int[] defaults = new int[Trait.COUNT];
    /** The simple craft (phase 2): this many of its dust make {@link #product}. */
    public int productDust;
    public Supplier<ItemStack> product;
    /** What Magi-Tech's Separation seal should make of one dust: rows "what amount chance%" (merge data). */
    public String[] separation = new String[0];

    private FaeSpecies(String key, int tier, boolean dominant) {
        this.index = TABLE.size();
        this.key = key;
        this.tier = tier;
        this.dominant = dominant;
        defaults[Trait.SPECIES.ordinal()] = index;
        TABLE.add(this);
    }

    FaeSpecies look(int body, int wings, int bodyColor, int wingColor, int glowColor) {
        this.body = body;
        this.wings = wings;
        this.bodyColor = bodyColor;
        this.wingColor = wingColor;
        this.glowColor = glowColor;
        return this;
    }

    /** Lifespan, glamour, brood (Sprites, 1-4), haunt, hours, weather, reach, boon, fancy. */
    FaeSpecies traits(int life, int glamour, int brood, Haunt haunt, int hours, int weather, int reach, int boon,
        Fancy fancy) {
        defaults[Trait.LIFESPAN.ordinal()] = life;
        defaults[Trait.GLAMOUR.ordinal()] = glamour;
        defaults[Trait.BROOD.ordinal()] = brood - 1;
        defaults[Trait.HAUNT.ordinal()] = haunt.ordinal();
        defaults[Trait.HOURS.ordinal()] = hours;
        defaults[Trait.WEATHER.ordinal()] = weather;
        defaults[Trait.REACH.ordinal()] = reach;
        defaults[Trait.BOON.ordinal()] = boon;
        defaults[Trait.FANCY.ordinal()] = fancy.ordinal();
        return this;
    }

    FaeSpecies dust(double chance, int productDust, Supplier<ItemStack> product, String... separation) {
        this.dustChance = chance;
        this.productDust = productDust;
        this.product = product;
        this.separation = separation;
        return this;
    }

    // lifespan, glamour, reach indexes, for the table below
    static final int BRIEF = 0, SHORT = 1, NORMAL = 2, LONG = 3, AGED = 4;
    static final int FAINT = 0, DIM = 1, STEADY = 2, BRIGHT = 3, RADIANT = 4;
    static final int R_NEAR = 0, R_NORMAL = 1, R_FAR = 2, R_WIDE = 3;

    static Supplier<ItemStack> dye(int meta, int n) {
        return () -> new ItemStack(Items.dye, n, meta);
    }

    static Supplier<ItemStack> of(net.minecraft.item.Item i, int n) {
        return () -> new ItemStack(i, n);
    }

    static Supplier<ItemStack> emberShard(int n) {
        return () -> {
            net.minecraft.item.Item s = com.valier.magic.embers.Content.shardEmber;
            return s == null ? new ItemStack(Items.glowstone_dust, n) : new ItemStack(s, n);
        };
    }

    // ---- the table (append-only). Colours: dark, desaturated bodies and wings; the glow is the accent and the dust.
    // Common fae: found in Fairy Hollows in their biomes (FaeWorldGen); the first four also in ordinary biomes.
    public static final FaeSpecies SYLVAN = new FaeSpecies("sylvan", COMMON, true)
        .look(SLENDER, VEINED, 0x4A5E3A, 0x6F8452, 0x9CC060)
        .traits(NORMAL, STEADY, 2, Haunt.WILDWOOD, Trait.DAY, Trait.FAIR, R_NORMAL, Trait.NONE, Fancy.LEAVES)
        .dust(0.40, 2, dye(15, 3), "dustWood 1 60%", "fluid:verdant_sap 25 100%", "dyeWhite 1 20%");
    public static final FaeSpecies MEADOW = new FaeSpecies("meadow", COMMON, true)
        .look(SLENDER, BANDED, 0x6A5A38, 0x8E7E4A, 0xD0B860)
        .traits(NORMAL, STEADY, 2, Haunt.MEADOW, Trait.DAY, Trait.FAIR, R_NORMAL, Trait.NONE, Fancy.FLOWERS)
        .dust(0.40, 2, dye(11, 2), "seedWheat 1 40%", "dyeYellow 1 30%", "dustWheat 1 20%");
    public static final FaeSpecies RIME = new FaeSpecies("rime", COMMON, true)
        .look(SLENDER, VEINED, 0x4E5C6A, 0x7A8E9E, 0xB0D0E0)
        .traits(NORMAL, DIM, 2, Haunt.FROST, Trait.DAY, Trait.HARDY, R_NORMAL, Trait.NONE, Fancy.LEAVES)
        .dust(0.35, 2, of(Items.snowball, 4), "dustSnow 1 60%", "dustIce 1 20%");
    public static final FaeSpecies BRINE = new FaeSpecies("brine", COMMON, true)
        .look(STOUT, BANDED, 0x34525A, 0x527E80, 0x80C0B0)
        .traits(NORMAL, DIM, 2, Haunt.COAST, Trait.DAY, Trait.HARDY, R_NORMAL, Trait.NONE, Fancy.REEDS)
        .dust(0.35, 2, of(Items.clay_ball, 2), "dustSalt 1 50%", "dustClay 1 30%", "gemAmber 1 2%");
    public static final FaeSpecies PETAL = new FaeSpecies("petal", COMMON, true)
        .look(SLENDER, EYED, 0x62364E, 0x8E5270, 0xD080A8)
        .traits(SHORT, STEADY, 3, Haunt.MEADOW, Trait.DAY, Trait.FAIR, R_NORMAL, Trait.NONE, Fancy.FLOWERS)
        .dust(0.45, 2, dye(9, 2), "dyePink 1 40%", "dyeMagenta 1 20%", "fluid:verdant_sap 10 100%");
    public static final FaeSpecies GLOAMING = new FaeSpecies("gloaming", COMMON, true)
        .look(MOTH, TATTERED, 0x3A3E4C, 0x565C70, 0x9098C8)
        .traits(
            NORMAL,
            STEADY,
            2,
            Haunt.WILDWOOD,
            Trait.TWILIGHT,
            Trait.HARDY,
            R_NORMAL,
            Trait.NIGHTSIGHT,
            Fancy.MUSHROOMS)
        .dust(0.45, 2, dye(7, 2), "dustAsh 1 30%", "dyeLightGray 1 30%", "dustGlowstone 1 5%");
    public static final FaeSpecies NOCTURNE = new FaeSpecies("nocturne", COMMON, false)
        .look(MOTH, EYED, 0x2C2E44, 0x464A72, 0xA0A8E0)
        .traits(NORMAL, STEADY, 2, Haunt.FEN, Trait.NIGHT, Trait.FAIR, R_NORMAL, Trait.NONE, Fancy.MOONPETAL)
        .dust(0.40, 2, dye(0, 1), "dyeBlack 1 40%", "dustGlowstone 1 10%", "dustMoonstone 1 2%");
    public static final FaeSpecies MIRE = new FaeSpecies("mire", COMMON, true)
        .look(STOUT, TATTERED, 0x3A4630, 0x56663E, 0x8AB070)
        .traits(NORMAL, STEADY, 2, Haunt.FEN, Trait.DAY, Trait.HARDY, R_NORMAL, Trait.NONE, Fancy.LEY_REED)
        .dust(0.40, 2, of(Items.slime_ball, 1), "slimeball 1 30%", "dustClay 1 40%", "fluid:verdant_sap 10 100%");
    public static final FaeSpecies GLINT = new FaeSpecies("glint", COMMON, false)
        .look(MOTH, EYED, 0x383454, 0x5E5888, 0xC8C0F0)
        .traits(SHORT, BRIGHT, 2, Haunt.MEADOW, Trait.NIGHT, Trait.FAIR, R_NORMAL, Trait.NONE, Fancy.NIGHT_BLOOM)
        .dust(
            0.35,
            2,
            of(Items.glowstone_dust, 1),
            "dustGlowstone 1 40%",
            "dustStarmetal 1 3%",
            "dustSmallStarmetal 1 15%");
    public static final FaeSpecies KINDLE = new FaeSpecies("kindle", COMMON, true)
        .look(SLENDER, BANDED, 0x5A3226, 0x84462E, 0xD87436)
        .traits(NORMAL, STEADY, 2, Haunt.EMBER, Trait.DAY, Trait.FAIR, R_NORMAL, Trait.NONE, Fancy.EMBER_FERN)
        .dust(0.40, 4, emberShard(1), "dustAsh 1 50%", "dustEmber 1 10%", "dustSulfur 1 10%");
    public static final FaeSpecies ARGENT = new FaeSpecies("argent", COMMON, true)
        .look(SLENDER, VEINED, 0x545862, 0x7E8490, 0xC0C8D4)
        .traits(NORMAL, STEADY, 2, Haunt.WILDWOOD, Trait.TWILIGHT, Trait.FAIR, R_NORMAL, Trait.NONE, Fancy.GLIMMER_MOSS)
        .dust(0.40, 2, dye(12, 2), "dustSmallSilver 1 20%", "dustSilver 1 3%", "dyeLightBlue 1 20%");
    public static final FaeSpecies PRISM = new FaeSpecies("prism", COMMON, true)
        .look(STOUT, EYED, 0x30505A, 0x48767E, 0x88D8D0)
        .traits(LONG, DIM, 1, Haunt.MEADOW, Trait.DAY, Trait.HARDY, R_NEAR, Trait.NONE, Fancy.CRYSTAL_SPROUT)
        .dust(0.35, 2, of(Items.quartz, 1), "dustSmallRockCrystal 1 20%", "dustQuartz 1 20%", "dustGlass 1 40%");
    public static final FaeSpecies CAIRN = new FaeSpecies("cairn", COMMON, true)
        .look(STOUT, TATTERED, 0x484644, 0x66625E, 0xA8A090)
        .traits(LONG, DIM, 2, Haunt.HIGHLAND, Trait.DAY, Trait.HARDY, R_NORMAL, Trait.NONE, Fancy.FLOWERS)
        .dust(0.35, 2, of(Items.flint, 2), "dustStone 1 60%", "dustFlint 1 20%", "dustSmallRunestone 1 5%");
    // Art fae: bred under the arts' conditions (FaeMutations), one per art of phase 2's first set.
    public static final FaeSpecies EMBER = new FaeSpecies("ember", ART, false)
        .look(SLENDER, BANDED, 0x60281C, 0x963E28, 0xE88438)
        .traits(NORMAL, STEADY, 2, Haunt.EMBER, Trait.DAY, Trait.FAIR, R_NORMAL, Trait.NONE, Fancy.EMBER_FERN)
        .dust(0.30, 2, emberShard(1), "dustEmber 1 40%", "gemEmberCrystal 1 5%", "dustAsh 1 30%");
    public static final FaeSpecies STAR = new FaeSpecies("star", ART, false)
        .look(MOTH, EYED, 0x26264A, 0x42428A, 0xD0D0F8)
        .traits(NORMAL, BRIGHT, 2, Haunt.ARCANE, Trait.NIGHT, Trait.FAIR, R_FAR, Trait.NIGHTSIGHT, Fancy.NIGHT_BLOOM)
        .dust(
            0.28,
            2,
            of(Items.glowstone_dust, 2),
            "dustStarmetal 1 8%",
            "fluid:liquid_starlight 50 100%",
            "dustAquamarine 1 10%");
    public static final FaeSpecies VERDANT = new FaeSpecies("verdant", ART, false)
        .look(SLENDER, VEINED, 0x2C4A28, 0x44703A, 0xA8D060)
        .traits(NORMAL, STEADY, 3, Haunt.WILDWOOD, Trait.DAY, Trait.FAIR, R_FAR, Trait.TENDING, Fancy.GROVE)
        .dust(0.30, 2, dye(15, 6), "fluid:verdant_sap 100 100%", "saplingGrove 1 2%", "dustWood 1 40%");
    public static final FaeSpecies VITAL = new FaeSpecies("vital", ART, false)
        .look(SLENDER, EYED, 0x562832, 0x803A46, 0xE06070)
        .traits(LONG, STEADY, 2, Haunt.MEADOW, Trait.DAY, Trait.FAIR, R_NORMAL, Trait.VIGOUR, Fancy.FLOWERS)
        .dust(0.28, 2, of(Items.speckled_melon, 1), "fluid:vitae 50 100%", "dustSugar 1 30%", "dyeRed 1 30%");
    public static final FaeSpecies LEY = new FaeSpecies("ley", ART, false)
        .look(STOUT, VEINED, 0x283856, 0x3A5684, 0x70A0F0)
        .traits(NORMAL, STEADY, 2, Haunt.ARCANE, Trait.DAY, Trait.HARDY, R_FAR, Trait.NONE, Fancy.LEY_REED)
        .dust(0.28, 2, of(Items.redstone, 2), "dustRedstone 1 30%", "dustLeystone 1 10%", "crystalRock 1 2%");
    public static final FaeSpecies HEDGE = new FaeSpecies("hedge", ART, false)
        .look(MOTH, TATTERED, 0x382C3C, 0x56425A, 0xA878B0)
        .traits(NORMAL, STEADY, 2, Haunt.FEN, Trait.NIGHT, Trait.HARDY, R_NORMAL, Trait.SWIFTNESS, Fancy.MUSHROOMS)
        .dust(0.28, 2, of(Items.fermented_spider_eye, 1), "dustHerb 1 40%", "dyePurple 1 30%", "dustWitchAsh 1 5%");
    // High fae: bred from art fae.
    public static final FaeSpecies ELDER = new FaeSpecies("elder", HIGH, false)
        .look(STOUT, VEINED, 0x384628, 0x5A6A3E, 0xC8D080)
        .traits(AGED, STEADY, 2, Haunt.WILDWOOD, Trait.DAY, Trait.HARDY, R_WIDE, Trait.TENDING, Fancy.GROVE)
        .dust(
            0.25,
            2,
            of(Items.experience_bottle, 1),
            "fluid:verdant_sap 200 100%",
            "saplingGrove 1 5%",
            "fluid:vitae 50 100%");
    public static final FaeSpecies RUNE = new FaeSpecies("rune", HIGH, false)
        .look(STOUT, BANDED, 0x383C4C, 0x565C76, 0x90B0FF)
        .traits(LONG, STEADY, 2, Haunt.HIGHLAND, Trait.DAY, Trait.HARDY, R_NORMAL, Trait.NONE, Fancy.FLOWERS)
        .dust(0.25, 2, dye(4, 2), "dustRunestone 1 20%", "dustLapis 1 30%", "dustLeystone 1 10%");
    public static final FaeSpecies ECLIPSE = new FaeSpecies("eclipse", HIGH, false)
        .look(MOTH, EYED, 0x201C2E, 0x3A3252, 0xB090E0)
        .traits(NORMAL, BRIGHT, 1, Haunt.ARCANE, Trait.NIGHT, Trait.STORMBORN, R_FAR, Trait.NIGHTSIGHT, Fancy.MOONPETAL)
        .dust(0.22, 2, of(Items.ender_pearl, 1), "dustEnderPearl 1 20%", "dustObsidian 1 30%", "dustMoonstone 1 5%");

    public static int count() {
        return TABLE.size();
    }

    public static List<FaeSpecies> all() {
        return Collections.unmodifiableList(TABLE);
    }

    public static FaeSpecies byIndex(int i) {
        return TABLE.get(Math.max(0, Math.min(TABLE.size() - 1, i)));
    }

    public static FaeSpecies byKey(String key) {
        for (FaeSpecies s : TABLE) if (s.key.equals(key)) return s;
        return null;
    }

    public String localName() {
        return StatCollector.translateToLocal("valiermagic.fairy.species." + key);
    }

    /** The species' default genome (both copies the same: a pure-bred fae, as found wild). */
    public FaeGenome template() {
        return new FaeGenome(defaults.clone(), defaults.clone());
    }

    /** A colour scaled by {@code f} (capped): the drawings' greys darken a tint, so items use a lighter one. */
    public static int lighten(int c, double f) {
        int r = Math.min(255, (int) (((c >> 16) & 255) * f)), g = Math.min(255, (int) (((c >> 8) & 255) * f)),
            b = Math.min(255, (int) ((c & 255) * f));
        return r << 16 | g << 8 | b;
    }

    public String tierKey() {
        return new String[] { "common", "art", "high", "resource", "realm" }[Math.max(0, Math.min(4, tier))];
    }
}
