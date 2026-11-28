package com.valier.magic.socket;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemBow;
import net.minecraft.item.ItemHoe;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.item.ItemTool;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import com.google.common.collect.MapMaker;
import com.valier.magic.config.MagicConfig;

/**
 * Equipment that holds sockets, Embers style: a host first learns to take heat (each school has its own way: Embers
 * hammers an Ancient Motive Core into it), gains heat as it is used, and when full is tempered to the next level. Each
 * level opens a socket, up to the host's own limit (1 + its tier: a wooden tool 1, iron 3, diamond 4, better GregTech
 * tools more, at most {@code sockets.maxSlots}). Socketed items grow with the host's use and keep their grade when
 * taken out.
 *
 * <pre>
 * NBT "ValierMagic.Sockets" { Level, Heat, Gems: [ { Id, Tier, Grade, Xp } ] }
 * </pre>
 */
public final class SocketHosts {

    private SocketHosts() {}

    public static final String LEVEL = "Level", HEAT = "Heat", GEMS = "Gems", ID = "Id", TIER = "Tier", GRADE = "Grade",
        XP = "Xp";

    /** One socketed item, as read from a host. */
    public static final class Socketed {

        public final SocketType type;
        public final int tier, grade;
        public final double power;

        Socketed(SocketType type, int tier, int grade, double power) {
            this.type = type;
            this.tier = tier;
            this.grade = grade;
            this.power = power;
        }
    }

    /** What the event hooks need, parsed once per gems list (the list object is replaced whenever it changes). */
    private static final class Parsed {

        final List<Socketed> gems;
        final Map<SocketType, Double> powerByType;

        Parsed(List<Socketed> gems, Map<SocketType, Double> powerByType) {
            this.gems = gems;
            this.powerByType = powerByType;
        }
    }

    private static final Parsed EMPTY = new Parsed(Collections.emptyList(), Collections.emptyMap());
    /** Weak, identity keys: the host's own gems list. */
    private static final Map<NBTTagList, Parsed> CACHE = new MapMaker().weakKeys()
        .makeMap();

    // ---- what can be a host

    /** Tools, weapons, bows and armour (vanilla, GregTech, Tinkers: anything with a tool class) that don't stack. */
    public static boolean isHostItem(ItemStack s) {
        if (s == null || s.getItem() == null || s.getMaxStackSize() != 1) return false;
        Item i = s.getItem();
        if (i instanceof ItemTool || i instanceof ItemSword
            || i instanceof ItemArmor
            || i instanceof ItemBow
            || i instanceof ItemHoe) return true;
        Set<String> classes = i.getToolClasses(s);
        return classes != null && !classes.isEmpty();
    }

    /** How good the host is (0 = wood/leather ... ), from its harvest level or armour. */
    public static int hostTier(ItemStack s) {
        Item i = s.getItem();
        int t = 0;
        if (i instanceof ItemArmor a) {
            int total = 0;
            for (int slot = 0; slot < 4; slot++) total += a.getArmorMaterial()
                .getDamageReductionAmount(slot);
            t = total / 6; // leather 1, gold 1, chain 2, iron 2, diamond 3
        } else if (i instanceof ItemSword sw) {
            try {
                t = Item.ToolMaterial.valueOf(sw.getToolMaterialName())
                    .getHarvestLevel();
            } catch (IllegalArgumentException e) {
                t = 2;
            }
        } else if (i instanceof ItemBow) {
            t = 1;
        }
        Set<String> classes = i.getToolClasses(s);
        if (classes != null) for (String c : classes) t = Math.max(t, i.getHarvestLevel(s, c));
        return Math.max(0, Math.min(10, t));
    }

    public static int maxSlots(ItemStack s) {
        return Math.min(MagicConfig.socketMaxSlots, 1 + hostTier(s));
    }

    // ---- heat and levels

    public static NBTTagCompound tag(ItemStack s) {
        if (s == null || !s.hasTagCompound()
            || !s.getTagCompound()
                .hasKey(ISocketable.NBT_KEY, 10))
            return null;
        return s.getTagCompound()
            .getCompoundTag(ISocketable.NBT_KEY);
    }

    /** Has this host learnt to take heat? */
    public static boolean hasHeat(ItemStack s) {
        return tag(s) != null;
    }

    /** Lets a host take heat (level 0, no sockets yet). False if it can't be a host or already can. */
    public static boolean enableHeat(ItemStack s) {
        if (!isHostItem(s) || hasHeat(s)) return false;
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger(LEVEL, 0);
        t.setInteger(HEAT, 0);
        t.setTag(GEMS, new NBTTagList());
        s.getTagCompound()
            .setTag(ISocketable.NBT_KEY, t);
        return true;
    }

    public static int level(ItemStack s) {
        NBTTagCompound t = tag(s);
        return t == null ? 0 : t.getInteger(LEVEL);
    }

    public static int heat(ItemStack s) {
        NBTTagCompound t = tag(s);
        return t == null ? 0 : t.getInteger(HEAT);
    }

    /** Heat needed to temper from {@code level} to the next. */
    public static int heatToTemper(int level) {
        return (int) Math.round(MagicConfig.socketHeatBase * Math.pow(MagicConfig.socketHeatGrowth, level));
    }

    /** Open sockets. */
    public static int slots(ItemStack s) {
        return Math.min(level(s), maxSlots(s));
    }

    public static boolean canTemper(ItemStack s) {
        NBTTagCompound t = tag(s);
        if (t == null) return false;
        int lv = t.getInteger(LEVEL);
        return lv < maxSlots(s) && t.getInteger(HEAT) >= heatToTemper(lv);
    }

    /** Next level, heat back to 0. False if it isn't ready. */
    public static boolean temper(ItemStack s) {
        if (!canTemper(s)) return false;
        NBTTagCompound t = tag(s);
        t.setInteger(LEVEL, t.getInteger(LEVEL) + 1);
        t.setInteger(HEAT, 0);
        return true;
    }

    /**
     * Use adds heat (up to what the next temper needs) and grows every socketed item. Cheap: only the host's own NBT is
     * touched, and the parsed sockets are only redone when a grade goes up.
     */
    public static void addHeat(ItemStack s, int amount) {
        NBTTagCompound t = tag(s);
        if (t == null || amount <= 0) return;
        int lv = t.getInteger(LEVEL);
        if (lv < maxSlots(s)) t.setInteger(HEAT, Math.min(heatToTemper(lv), t.getInteger(HEAT) + amount));
        NBTTagList gems = t.getTagList(GEMS, 10);
        boolean gradeUp = false;
        for (int i = 0; i < gems.tagCount(); i++) {
            NBTTagCompound g = gems.getCompoundTagAt(i);
            int xp = g.getInteger(XP) + amount;
            g.setInteger(XP, xp);
            int grade = SocketPower.gradeFor(xp);
            if (grade != g.getInteger(GRADE)) {
                g.setInteger(GRADE, grade);
                gradeUp = true;
            }
        }
        if (gradeUp) t.setTag(GEMS, gems.copy()); // a new list object, so the parsed copy is redone
    }

    // ---- sockets

    public static List<Socketed> gems(ItemStack s) {
        return parsed(s).gems;
    }

    /** Total power per socketable type in this host (several of a type add up). */
    public static Map<SocketType, Double> powerByType(ItemStack s) {
        return parsed(s).powerByType;
    }

    public static boolean hasFreeSlot(ItemStack s) {
        NBTTagCompound t = tag(s);
        return t != null && t.getTagList(GEMS, 10)
            .tagCount() < slots(s);
    }

    /**
     * Puts a socketable into the next free slot (the stack is not changed). False if it isn't one or there's no room.
     */
    public static boolean insert(ItemStack host, ItemStack socketable) {
        SocketType type = SocketTypes.of(socketable);
        if (type == null || !hasFreeSlot(host)) return false;
        NBTTagCompound t = tag(host);
        NBTTagList gems = (NBTTagList) t.getTagList(GEMS, 10)
            .copy();
        NBTTagCompound g = new NBTTagCompound();
        g.setString(ID, type.id);
        int tier = socketable.getItem() instanceof ISocketable is ? is.gtTier(socketable) : socketable.getItemDamage();
        g.setInteger(TIER, tier);
        int xp = socketable.hasTagCompound() ? socketable.getTagCompound()
            .getInteger(XP) : 0;
        g.setInteger(XP, xp);
        g.setInteger(GRADE, SocketPower.gradeFor(xp));
        gems.appendTag(g);
        t.setTag(GEMS, gems);
        return true;
    }

    /** Takes the last socketed item out and returns it as an item (keeping its grade and growth), or null. */
    public static ItemStack removeLast(ItemStack host) {
        NBTTagCompound t = tag(host);
        if (t == null) return null;
        NBTTagList old = t.getTagList(GEMS, 10);
        if (old.tagCount() == 0) return null;
        NBTTagList gems = new NBTTagList();
        for (int i = 0; i < old.tagCount() - 1; i++) gems.appendTag(old.getCompoundTagAt(i));
        NBTTagCompound g = old.getCompoundTagAt(old.tagCount() - 1);
        t.setTag(GEMS, gems);
        SocketType type = SocketTypes.get(g.getString(ID));
        if (type == null) return null; // its school is gone from this build: it is lost, as an unknown item would be
        return type.stack(g.getInteger(TIER), g.getInteger(GRADE), g.getInteger(XP));
    }

    private static Parsed parsed(ItemStack s) {
        NBTTagCompound t = tag(s);
        if (t == null) return EMPTY;
        NBTTagList gems = t.getTagList(GEMS, 10);
        if (gems.tagCount() == 0) return EMPTY;
        Parsed p = CACHE.get(gems);
        if (p != null) return p;
        int hostTier = hostTier(s);
        List<Socketed> list = new ArrayList<>(gems.tagCount());
        Map<SocketType, Double> power = new IdentityHashMap<>();
        for (int i = 0; i < gems.tagCount(); i++) {
            NBTTagCompound g = gems.getCompoundTagAt(i);
            SocketType type = SocketTypes.get(g.getString(ID));
            if (type == null) continue;
            int tier = g.getInteger(TIER), grade = Math.max(1, g.getInteger(GRADE));
            double pw = SocketPower.power(tier, grade, hostTier);
            list.add(new Socketed(type, tier, grade, pw));
            power.merge(type, pw, Double::sum);
        }
        p = new Parsed(Collections.unmodifiableList(list), Collections.unmodifiableMap(power));
        CACHE.put(gems, p);
        return p;
    }
}
