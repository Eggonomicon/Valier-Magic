package com.valier.magic.forgecraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import com.google.common.collect.MapMaker;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolStats;
import com.valier.magic.embers.forged.ToolTraits;

/**
 * Mastery (1.7, from IguanaTweaks' levelling): every forged tool and Forgecraft piece earns mastery from use — blocks
 * broken (picks, shovels, axes, the scythe's reaped crops), hits landed (swords), hearts of blows taken (armour) or
 * blocked (shields), arrows and bolts that hit (bows, crossbows). Level 1 takes {@link ForgeConfig#masteryBlocks}
 * blocks (50 hits, 50 hearts, 50 arrows), each level twice the last, up to level 10. Each level lets you choose one
 * mark
 * at the Dawnstone Anvil: a sneak-strike shows the next of the marks your kind of piece offers, a plain strike takes
 * the one shown. Taking a mark again raises it.
 * <ul>
 * <li>A mark's power follows the trait formula: level L in a host of tier H is {@link ToolTraits#power}(L, H).</li>
 * <li>A <b>Masterwork</b> (IV): a level-10 piece whose face metal is of IV or later counts its marks double.</li>
 * <li>No mark adds ore or crop drops, or protection.</li>
 * </ul>
 *
 * <pre>
 * Mastery { Xp: int (blocks, hits, half-hearts or arrows), Marks: [ {Id, Level} ], Pick: int }
 * </pre>
 *
 * kept in the tool's {@code ValierMagic.Tool} or the piece's {@code ValierMagic.Forge} tag.
 */
public final class Mastery {

    private Mastery() {}

    public static final String TAG = "Mastery", XP = "Xp", MARKS = "Marks", PICK = "Pick", ID = "Id", LEVEL = "Level";

    public static final String QUARRIER = "quarrier", VEINFINDER = "veinfinder", STEADY = "steady",
        WOODSMAN = "woodsman", REPLANTER = "replanter", EXECUTIONER = "executioner", PARRY = "parry", SWIFT = "swift",
        UNSHAKEN = "unshaken", SPRINTER = "sprinter";

    /** What a kind of piece counts, and the marks it offers. */
    public enum Kind {

        PICK(Measure.BLOCKS, QUARRIER, VEINFINDER, STEADY),
        SHOVEL(Measure.BLOCKS, QUARRIER, STEADY),
        AXE(Measure.BLOCKS, WOODSMAN, REPLANTER, STEADY),
        SWORD(Measure.HITS, EXECUTIONER, PARRY, STEADY),
        SCYTHE(Measure.BLOCKS, WOODSMAN, EXECUTIONER, STEADY),
        BOW(Measure.ARROWS, SWIFT, EXECUTIONER, STEADY),
        ARMOUR(Measure.HEARTS, UNSHAKEN, SPRINTER, STEADY),
        SHIELD(Measure.HEARTS, UNSHAKEN, PARRY, STEADY);

        public final Measure measure;
        public final String[] marks;

        Kind(Measure m, String... marks) {
            this.measure = m;
            this.marks = marks;
        }
    }

    public enum Measure {
        BLOCKS,
        HITS,
        HEARTS,
        ARROWS
    }

    /** The kind of a forged tool or piece, or null. */
    public static Kind kind(ItemStack s) {
        int t = ForgedTools.kind(s);
        if (t >= 0) {
            switch (t) {
                case 0:
                case 4:
                    return Kind.PICK;
                case 2:
                case 5:
                    return Kind.SHOVEL;
                case 1:
                case 6:
                    return Kind.AXE;
                case 3:
                    return Kind.SWORD;
                case 7:
                    return Kind.SCYTHE;
                default:
                    return null;
            }
        }
        int p = ForgedGear.piece(s);
        if (p < 0) return null;
        if (ForgedGear.isArmourPiece(p)) return Kind.ARMOUR;
        return p == ForgedGear.SHIELD ? Kind.SHIELD : Kind.BOW;
    }

    /** The tag holding the item's own data (tool or piece), or null. */
    static NBTTagCompound owner(ItemStack s) {
        NBTTagCompound t = ForgedTools.tag(s);
        return t != null ? t : ForgedGear.tag(s);
    }

    /** The mastery tag, made if asked. */
    static NBTTagCompound tag(ItemStack s, boolean make) {
        NBTTagCompound o = owner(s);
        if (o == null) return null;
        if (!o.hasKey(TAG, 10)) {
            if (!make) return null;
            o.setTag(TAG, new NBTTagCompound());
        }
        return o.getCompoundTag(TAG);
    }

    public static int xp(ItemStack s) {
        NBTTagCompound t = tag(s, false);
        return t == null ? 0 : t.getInteger(XP);
    }

    /** What level 1 takes, in the kind's measure (hearts as half-hearts). */
    public static int base(Measure m) {
        switch (m) {
            case HITS:
                return ForgeConfig.masteryHits;
            case HEARTS:
                return 2 * ForgeConfig.masteryHearts;
            case ARROWS:
                return ForgeConfig.masteryArrows;
            default:
                return ForgeConfig.masteryBlocks;
        }
    }

    /** The total a piece needs for level {@code level}: base x (2^level - 1). */
    public static long needed(Measure m, int level) {
        return (long) base(m) * ((1L << Math.max(0, level)) - 1);
    }

    /** The mastery level reached. */
    public static int level(ItemStack s) {
        Kind k = kind(s);
        if (k == null) return 0;
        int xp = xp(s), l = 0;
        while (l < ForgeConfig.masteryLevels && xp >= needed(k.measure, l + 1)) l++;
        return l;
    }

    /** Marks taken (their levels added up). */
    public static int taken(ItemStack s) {
        NBTTagCompound t = tag(s, false);
        if (t == null) return 0;
        NBTTagList l = t.getTagList(MARKS, 10);
        int n = 0;
        for (int i = 0; i < l.tagCount(); i++) n += l.getCompoundTagAt(i)
            .getInteger(LEVEL);
        return n;
    }

    /** Levels earned but not yet spent on a mark. */
    public static int pending(ItemStack s) {
        return Math.max(0, level(s) - taken(s));
    }

    /** Self-tests: counts added. */
    public static long counted;

    /**
     * Adds {@code n} of the piece's measure (server side). Returns true if a new level was reached (the caller tells
     * the
     * player).
     */
    public static boolean add(ItemStack s, int n) {
        if (n <= 0 || kind(s) == null) return false;
        NBTTagCompound t = tag(s, true);
        if (t == null) return false;
        int before = level(s);
        long v = Math.min(Integer.MAX_VALUE, (long) t.getInteger(XP) + n);
        t.setInteger(XP, (int) v);
        counted++;
        return level(s) > before;
    }

    /** The mark the next plain strike takes (the one a sneak-strike last showed), or null with nothing to choose. */
    public static String offered(ItemStack s) {
        Kind k = kind(s);
        if (k == null || pending(s) <= 0) return null;
        NBTTagCompound t = tag(s, false);
        int pick = t == null ? 0 : t.getInteger(PICK);
        return k.marks[Math.floorMod(pick, k.marks.length)];
    }

    /** A sneak-strike: shows the next mark. Returns it (null with nothing to choose). */
    public static String cycle(ItemStack s) {
        Kind k = kind(s);
        if (k == null || pending(s) <= 0) return null;
        NBTTagCompound t = tag(s, true);
        t.setInteger(PICK, Math.floorMod(t.getInteger(PICK) + 1, k.marks.length));
        return offered(s);
    }

    /** A plain strike: takes the offered mark (or raises it). Returns it, or null. */
    public static String take(ItemStack s) {
        String m = offered(s);
        if (m == null) return null;
        NBTTagCompound t = tag(s, true);
        NBTTagList old = t.getTagList(MARKS, 10), list = new NBTTagList();
        boolean found = false;
        for (int i = 0; i < old.tagCount(); i++) {
            NBTTagCompound e = (NBTTagCompound) old.getCompoundTagAt(i)
                .copy();
            if (m.equals(e.getString(ID))) {
                e.setInteger(LEVEL, e.getInteger(LEVEL) + 1);
                found = true;
            }
            list.appendTag(e);
        }
        if (!found) {
            NBTTagCompound e = new NBTTagCompound();
            e.setString(ID, m);
            e.setInteger(LEVEL, 1);
            list.appendTag(e);
        }
        t.setTag(MARKS, list); // a new list: the cached powers are worked out again
        t.setInteger(PICK, 0);
        return m;
    }

    /** The level of a mark on the piece (0 without it). */
    public static int markLevel(ItemStack s, String mark) {
        NBTTagCompound t = tag(s, false);
        if (t == null) return 0;
        NBTTagList l = t.getTagList(MARKS, 10);
        for (int i = 0; i < l.tagCount(); i++) if (mark.equals(
            l.getCompoundTagAt(i)
                .getString(ID)))
            return l.getCompoundTagAt(i)
                .getInteger(LEVEL);
        return 0;
    }

    /** The host tier marks run at (the tool's or piece's). */
    static int hostTier(ItemStack s) {
        ToolStats ts = ForgedTools.stats(s);
        if (ts != null) return ts.hostTier;
        PieceStats ps = ForgedGear.stats(s);
        return ps == null ? 0 : ps.hostTier;
    }

    /** The face metal's age (tool head or piece face). */
    static int faceAge(ItemStack s) {
        ToolStats ts = ForgedTools.stats(s);
        if (ts != null) return ForgeAges.age(ts.head);
        PieceStats ps = ForgedGear.stats(s);
        return ps == null ? -1 : ps.age;
    }

    /** A Masterwork: mastery level 10 (the top) with a face metal of IV or later. Its marks count double. */
    public static boolean isMasterwork(ItemStack s) {
        return kind(s) != null && level(s) >= ForgeConfig.masteryLevels && faceAge(s) >= ForgeAges.IV;
    }

    private static final Map<NBTTagList, Map<String, Double>> CACHE = new MapMaker().weakKeys()
        .makeMap();

    /** Mark id -> power, for the hooks (empty without marks; broken pieces' marks rest). */
    public static Map<String, Double> powers(ItemStack s) {
        NBTTagCompound t = tag(s, false);
        if (t == null || !t.hasKey(MARKS)) return Collections.emptyMap();
        if (ForgedTools.isTool(s) ? ForgedTools.isBroken(s) : ForgedGear.isBroken(s)) return Collections.emptyMap();
        NBTTagList l = t.getTagList(MARKS, 10);
        Map<String, Double> m = CACHE.get(l);
        if (m != null) return m;
        m = new java.util.LinkedHashMap<>();
        int host = hostTier(s);
        double f = isMasterwork(s) ? 2 : 1;
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound e = l.getCompoundTagAt(i);
            m.put(e.getString(ID), ToolTraits.power(e.getInteger(LEVEL), host) * f);
        }
        m = Collections.unmodifiableMap(m);
        CACHE.put(l, m);
        return m;
    }

    public static double power(ItemStack s, String mark) {
        Double p = powers(s).get(mark);
        return p == null ? 0 : p;
    }

    // ---- the marks' numbers (each saturates as the metal traits do)

    public static double quarrier(double p) {
        return p <= 0 ? 0 : Math.min(0.5, 0.06 * MetalTraits.g(p));
    }

    public static double steady(double p) {
        return p <= 0 ? 0 : Math.min(0.5, 0.06 * MetalTraits.g(p));
    }

    public static double executioner(double p) {
        return p <= 0 ? 0 : Math.min(0.5, 0.06 * MetalTraits.g(p));
    }

    public static double parry(double p) {
        return p <= 0 ? 0 : Math.min(1.0, 0.25 + 0.08 * MetalTraits.g(p));
    }

    public static double swift(double p) {
        return p <= 0 ? 0 : Math.min(0.4, 0.05 * MetalTraits.g(p));
    }

    public static double unshaken(double p) {
        return p <= 0 ? 0 : Math.min(0.1, 0.02 * MetalTraits.g(p));
    }

    public static double sprinter(double p) {
        return p <= 0 ? 0 : Math.min(0.02, 0.004 * MetalTraits.g(p));
    }

    /** Wear the Steady mark saves. */
    public static double wearSaved(ItemStack s) {
        return steady(power(s, STEADY));
    }

    static double armourKnockback(ItemStack s) {
        return unshaken(power(s, UNSHAKEN));
    }

    static double armourSpeed(ItemStack s) {
        return sprinter(power(s, SPRINTER));
    }

    @SuppressWarnings({ "unchecked", "rawtypes" })
    public static void tooltip(ItemStack s, List lines) {
        Kind k = kind(s);
        if (k == null) return;
        int level = level(s);
        long next = level >= ForgeConfig.masteryLevels ? -1 : needed(k.measure, level + 1);
        int xp = xp(s);
        String measure = StatCollector.translateToLocal(
            "valiermagic.forge.mastery.measure." + k.measure.name()
                .toLowerCase());
        if (next < 0) lines.add(
            EnumChatFormatting.LIGHT_PURPLE
                + StatCollector.translateToLocalFormatted("valiermagic.forge.mastery.top", level));
        else lines.add(
            EnumChatFormatting.LIGHT_PURPLE + StatCollector.translateToLocalFormatted(
                "valiermagic.forge.mastery.level",
                level,
                k.measure == Measure.HEARTS ? xp / 2 : xp,
                k.measure == Measure.HEARTS ? next / 2 : next,
                measure));
        for (Map.Entry<String, Double> e : powers(s).entrySet()) lines.add(
            EnumChatFormatting.LIGHT_PURPLE + StatCollector.translateToLocalFormatted(
                "valiermagic.forge.mastery.mark",
                StatCollector.translateToLocal("valiermagic.forge.mark." + e.getKey()),
                markLevel(s, e.getKey())));
        if (pending(s) > 0) lines.add(
            EnumChatFormatting.YELLOW + StatCollector.translateToLocalFormatted(
                "valiermagic.forge.mastery.pending",
                pending(s),
                StatCollector.translateToLocal("valiermagic.forge.mark." + offered(s))));
        if (isMasterwork(s))
            lines.add(EnumChatFormatting.GOLD + StatCollector.translateToLocal("valiermagic.forge.mastery.masterwork"));
    }

    /** Every mark id, for the codex and tests. */
    public static List<String> allMarks() {
        List<String> l = new ArrayList<>();
        for (Kind k : Kind.values()) for (String m : k.marks) if (!l.contains(m)) l.add(m);
        return l;
    }
}
