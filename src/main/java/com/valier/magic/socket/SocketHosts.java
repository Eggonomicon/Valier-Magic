package com.valier.magic.socket;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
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
 * level opens a socket.
 * <ul>
 * <li><b>Socket tiers:</b> a socket opens at tier 0 (Steam) and is raised at a station of a later GT age (the
 * Socketing Table: LV ...). A socketable of tier T only fits a free socket of tier T or higher.</li>
 * <li><b>How many:</b> at most 1 + the host's own tier, {@code sockets.maxSlots}, and 2 + its highest socket tier (so
 * Steam gear stops at 2 until a socket is raised).</li>
 * <li><b>Growth:</b> use adds heat (times the socketed effects' heat factors) and Xp to every socketed item (times its
 * growth); tempering costs crystals that aren't pure some Xp.</li>
 * <li><b>Sets:</b> registered {@link SocketSet}s whose types are all present add their bonus.</li>
 * </ul>
 *
 * <pre>
 * NBT "ValierMagic.Sockets" { Level, Heat, Tiers: int[], Gems: [ { Id, Slot, Tier, Grade, Xp, Q, G, K, Item } ] }
 * </pre>
 *
 * Item is the socketed stack itself (its own NBT, such as a crystal's size and purity), so it comes back unchanged
 * apart from its grown Xp.
 */
public final class SocketHosts {

    private SocketHosts() {}

    public static final String LEVEL = "Level", HEAT = "Heat", GEMS = "Gems", TIERS = "Tiers", ID = "Id", SLOT = "Slot",
        TIER = "Tier", GRADE = "Grade", XP = "Xp", QUALITY = "Q", GROWTH = "G", KEPT = "K", ITEM = "Item",
        /** The extra gem type ids of a multi-constellation gem (a list of strings). */
        EXTRAS = "X";
    /** Share of a gem's Xp a tempering takes when the gem keeps none of it ({@link ISocketable#xpKeptOnTemper} 0). */
    public static final double TEMPER_XP_LOSS = 0.2;

    /** One socketed item, as read from a host. */
    public static final class Socketed {

        public final SocketType type;
        public final int slot, tier, grade;
        /** Power per constellation it carries (the gem's power times {@link SocketTypes#share}). */
        public final double quality, power;
        /** The other constellations a multi-constellation gem carries (empty for most). */
        public final List<SocketType> extras;

        Socketed(SocketType type, int slot, int tier, int grade, double quality, double power,
            List<SocketType> extras) {
            this.type = type;
            this.slot = slot;
            this.tier = tier;
            this.grade = grade;
            this.quality = quality;
            this.power = power;
            this.extras = extras;
        }
    }

    /** An effect that runs for this host: a socketed type (all of that type added up) or a set bonus. */
    public static final class Active {

        public final SocketEffect effect;
        public final double power;
        /** The type, or null for a set. */
        public final SocketType type;
        /** The set, or null for a type. */
        public final SocketSet set;

        Active(SocketEffect effect, double power, SocketType type, SocketSet set) {
            this.effect = effect;
            this.power = power;
            this.type = type;
            this.set = set;
        }
    }

    /** What the event hooks need, parsed once per gems list (the list object is replaced whenever it changes). */
    private static final class Parsed {

        final List<Socketed> gems;
        final Map<SocketType, Double> powerByType;
        final List<Active> actives;
        /** Whether an effect here raises the others ({@link SocketBoosts.Amplifier}, UIV's Rune of Kindling). */
        final boolean amplified;

        Parsed(List<Socketed> gems, Map<SocketType, Double> powerByType, List<Active> actives) {
            this.gems = gems;
            this.powerByType = powerByType;
            this.actives = actives;
            boolean amp = false;
            for (Active a : actives) amp |= a.effect instanceof SocketBoosts.Amplifier;
            this.amplified = amp;
        }
    }

    private static final Parsed EMPTY = new Parsed(
        Collections.emptyList(),
        Collections.emptyMap(),
        Collections.emptyList());
    /** Weak, identity keys: the host's own gems list. */
    private static final Map<NBTTagList, Parsed> CACHE = new MapMaker().weakKeys()
        .makeMap();

    // ---- what can be a host

    /** Tools, weapons, bows and armour (vanilla, GregTech, Tinkers: anything with a tool class) that don't stack. */
    /** Items that are never hosts though they are tools (1.6: the Delving Wand; its power is its tier). */
    public static final java.util.Set<Item> NOT_HOSTS = java.util.Collections
        .newSetFromMap(new java.util.IdentityHashMap<>());

    public static boolean isHostItem(ItemStack s) {
        if (s == null || s.getItem() == null || s.getMaxStackSize() != 1) return false;
        Item i = s.getItem();
        if (NOT_HOSTS.contains(i)) return false;
        if (i instanceof ItemTool || i instanceof ItemSword
            || i instanceof ItemArmor
            || i instanceof ItemBow
            || i instanceof ItemHoe) return true;
        if (gtTool(i)) return true; // GregTech tools: hammers, wrenches, drills, saws ...
        if (i instanceof ISocketHost) return true; // items that say so (forged tools, ember weapons)
        Set<String> classes = i.getToolClasses(s);
        return classes != null && !classes.isEmpty();
    }

    // GregTech's tool class implements other mods' interfaces, so it is only reached by reflection (looked up once)
    private static final Class<?> GT_TOOL;
    private static final java.lang.reflect.Method GT_PRIMARY;

    static {
        Class<?> c = null;
        java.lang.reflect.Method m = null;
        try {
            c = Class.forName("gregtech.api.items.MetaGeneratedTool");
            m = c.getMethod("getPrimaryMaterial", ItemStack.class);
        } catch (Throwable t) {
            c = null;
        }
        GT_TOOL = c;
        GT_PRIMARY = m;
    }

    private static boolean gtTool(Item i) {
        return GT_TOOL != null && GT_TOOL.isInstance(i);
    }

    private static int gtToolQuality(ItemStack s) {
        try {
            Object m = GT_PRIMARY.invoke(null, s);
            return m instanceof gregtech.api.enums.Materials mat ? mat.mToolQuality : 0;
        } catch (ReflectiveOperationException e) {
            return 0;
        }
    }

    /** How good the host is (0 = wood/leather ... ), from its harvest level or armour. */
    public static int hostTier(ItemStack s) {
        Item i = s.getItem();
        // an item that decides its own tier (forged tools: from their parts; the late ages' armour up to UXV)
        if (i instanceof ISocketHost h) return Math.max(0, Math.min(SocketPower.MAX_TIER, h.hostTier(s)));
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
        if (gtTool(i)) t = Math.max(t, gtToolQuality(s)); // GT tools: their head material's tool quality
        return Math.max(0, Math.min(10, t));
    }

    /** Most sockets this host can have now: its own limit, the config's, and 2 + its highest socket tier. */
    public static int maxSlots(ItemStack s) {
        int byHost = Math.min(MagicConfig.socketMaxSlots, 1 + hostTier(s));
        return Math.min(byHost, 2 + highestSocketTier(s));
    }

    /** Sockets the host could reach with every socket raised (shown in tooltips). */
    public static int maxSlotsEver(ItemStack s) {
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

    /** Next level, heat back to 0; socketed items that aren't pure lose some Xp. False if it isn't ready. */
    public static boolean temper(ItemStack s) {
        if (!canTemper(s)) return false;
        NBTTagCompound t = tag(s);
        t.setInteger(LEVEL, t.getInteger(LEVEL) + 1);
        t.setInteger(HEAT, 0);
        NBTTagList gems = (NBTTagList) t.getTagList(GEMS, 10)
            .copy();
        for (int i = 0; i < gems.tagCount(); i++) {
            NBTTagCompound g = gems.getCompoundTagAt(i);
            double kept = g.hasKey(KEPT) ? g.getDouble(KEPT) : 1.0;
            int xp = g.getInteger(XP);
            int loss = (int) Math.round(xp * TEMPER_XP_LOSS * (1 - Math.max(0, Math.min(1, kept))));
            if (loss > 0) {
                g.setInteger(XP, xp - loss);
                g.setInteger(GRADE, SocketPower.gradeFor(xp - loss));
            }
        }
        t.setTag(GEMS, gems);
        return true;
    }

    /**
     * Use adds heat (times the socketed effects' heat factors, up to what the next temper needs) and grows every
     * socketed item. Cheap: only the host's own NBT is touched, and the parsed sockets are only redone when a grade
     * goes
     * up.
     */
    public static void addHeat(ItemStack s, int amount) {
        NBTTagCompound t = tag(s);
        if (t == null || amount <= 0 || !socketsWork(s)) return;
        double factor = 1;
        for (Active a : parsed(s).actives) factor *= a.effect.heatMultiplier(s, a.power);
        int heat = (int) Math.round(amount * factor);
        int lv = t.getInteger(LEVEL);
        if (lv < maxSlots(s)) t.setInteger(HEAT, Math.min(heatToTemper(lv), t.getInteger(HEAT) + heat));
        NBTTagList gems = t.getTagList(GEMS, 10);
        boolean gradeUp = false;
        for (int i = 0; i < gems.tagCount(); i++) {
            NBTTagCompound g = gems.getCompoundTagAt(i);
            double growth = g.hasKey(GROWTH) ? g.getDouble(GROWTH) : 1.0;
            int xp = g.getInteger(XP) + Math.max(1, (int) Math.round(amount * growth));
            g.setInteger(XP, xp);
            int grade = SocketPower.gradeFor(xp);
            if (grade != g.getInteger(GRADE)) {
                g.setInteger(GRADE, grade);
                gradeUp = true;
            }
        }
        if (gradeUp) t.setTag(GEMS, gems.copy()); // a new list object, so the parsed copy is redone
    }

    // ---- socket tiers

    /** Tier of open socket {@code i} (0 = Steam until raised). */
    public static int socketTier(ItemStack s, int i) {
        NBTTagCompound t = tag(s);
        if (t == null) return 0;
        int[] tiers = t.getIntArray(TIERS);
        return i < tiers.length ? tiers[i] : 0;
    }

    public static int highestSocketTier(ItemStack s) {
        NBTTagCompound t = tag(s);
        if (t == null) return 0;
        int best = 0;
        for (int v : t.getIntArray(TIERS)) best = Math.max(best, v);
        return best;
    }

    /**
     * Raises the lowest open socket below {@code tier} to it (a station's work). The first raise above Steam also lets
     * the host grow past 2 sockets. Returns the socket raised, or -1 if every open socket is already at that tier or
     * the
     * host has no open socket.
     */
    public static int raiseSocket(ItemStack s, int tier) {
        NBTTagCompound t = tag(s);
        if (t == null) return -1;
        int open = slots(s);
        int[] old = t.getIntArray(TIERS);
        int[] tiers = new int[Math.max(open, old.length)];
        System.arraycopy(old, 0, tiers, 0, old.length);
        // a free socket first (so what it was raised for can go in), the lowest tier among them
        boolean[] used = new boolean[open];
        NBTTagList gl = t.getTagList(GEMS, 10);
        for (int i = 0; i < gl.tagCount(); i++) {
            int slot = gl.getCompoundTagAt(i)
                .hasKey(SLOT)
                    ? gl.getCompoundTagAt(i)
                        .getInteger(SLOT)
                    : i;
            if (slot < open) used[slot] = true;
        }
        int pick = -1;
        for (int pass = 0; pass < 2 && pick < 0; pass++) for (int i = 0; i < open; i++)
            if ((pass == 1 || !used[i]) && tiers[i] < tier && (pick < 0 || tiers[i] < tiers[pick])) pick = i;
        if (pick < 0) return -1;
        tiers[pick] = tier;
        t.setIntArray(TIERS, tiers);
        t.setTag(
            GEMS,
            t.getTagList(GEMS, 10)
                .copy()); // power caps may change: redo the parsed copy
        return pick;
    }

    // ---- sockets

    /** A socketable at another tier, its own NBT kept ({@link ISocketable#withTier}; else the damage value). */
    public static ItemStack withTier(ItemStack socketable, int tier) {
        if (socketable.getItem() instanceof ISocketable is) return is.withTier(socketable, tier);
        ItemStack s = socketable.copy();
        s.stackSize = 1;
        s.setItemDamage(tier);
        return s;
    }

    /** The GregTech tier of a socketable stack. */
    public static int tierOf(ItemStack socketable) {
        return socketable.getItem() instanceof ISocketable is ? is.gtTier(socketable) : socketable.getItemDamage();
    }

    public static List<Socketed> gems(ItemStack s) {
        return parsed(s).gems;
    }

    /** Total power per socketable type in this host (several of a type add up). */
    public static Map<SocketType, Double> powerByType(ItemStack s) {
        return parsed(s).powerByType;
    }

    /**
     * Every effect that runs for this host: its socketed types, then its active sets. None while an
     * {@link ISocketHost} says its sockets rest (a broken forged tool); they stay socketed. On a host with an
     * {@link SocketBoosts.Amplifier} at work, the others' power is raised ({@link SocketBoosts}).
     */
    public static List<Active> effects(ItemStack s) {
        if (!socketsWork(s)) return Collections.emptyList();
        Parsed p = parsed(s);
        return p.amplified ? SocketBoosts.apply(s, p.actives) : p.actives;
    }

    /** False only for an {@link ISocketHost} whose sockets rest now (a broken forged tool). */
    public static boolean socketsWork(ItemStack s) {
        return s == null || !(s.getItem() instanceof ISocketHost h) || h.socketsWork(s);
    }

    /** The first free open socket that takes a socketable of {@code tier}, or -1. */
    public static int freeSlotFor(ItemStack s, int tier) {
        NBTTagCompound t = tag(s);
        if (t == null) return -1;
        int open = slots(s);
        boolean[] used = new boolean[Math.max(open, 1)];
        NBTTagList gems = t.getTagList(GEMS, 10);
        for (int i = 0; i < gems.tagCount(); i++) {
            int slot = gems.getCompoundTagAt(i)
                .hasKey(SLOT)
                    ? gems.getCompoundTagAt(i)
                        .getInteger(SLOT)
                    : i;
            if (slot < used.length) used[slot] = true;
        }
        // best fit: the free socket of the lowest tier that holds it, so a Steam gem never takes an LV socket while a
        // Steam one is free
        int best = -1, bestTier = Integer.MAX_VALUE;
        for (int i = 0; i < open; i++) {
            int st = socketTier(s, i);
            if (!used[i] && st >= tier && st < bestTier) {
                best = i;
                bestTier = st;
            }
        }
        return best;
    }

    public static boolean hasFreeSlot(ItemStack s) {
        return freeSlotFor(s, 0) >= 0;
    }

    /** Can this socketable go into this host (a free socket of its tier)? */
    public static boolean canInsert(ItemStack host, ItemStack socketable) {
        return socketable != null && SocketTypes.of(socketable) != null && freeSlotFor(host, tierOf(socketable)) >= 0;
    }

    /** Puts a socketable into a free socket of its tier (the stack is not changed). False if it doesn't fit. */
    public static boolean insert(ItemStack host, ItemStack socketable) {
        SocketType type = SocketTypes.of(socketable);
        if (type == null) return false;
        int tier = tierOf(socketable);
        int slot = freeSlotFor(host, tier);
        if (slot < 0) return false;
        NBTTagCompound t = tag(host);
        NBTTagList gems = (NBTTagList) t.getTagList(GEMS, 10)
            .copy();
        NBTTagCompound g = new NBTTagCompound();
        g.setString(ID, type.id);
        g.setInteger(SLOT, slot);
        g.setInteger(TIER, tier);
        int xp = socketable.hasTagCompound() ? socketable.getTagCompound()
            .getInteger(XP) : 0;
        g.setInteger(XP, xp);
        g.setInteger(GRADE, SocketPower.gradeFor(xp));
        ISocketable is = socketable.getItem() instanceof ISocketable i ? i : null;
        g.setDouble(QUALITY, is == null ? 1 : is.quality(socketable));
        g.setDouble(GROWTH, is == null ? 1 : is.growth(socketable));
        g.setDouble(KEPT, is == null ? 1 : is.xpKeptOnTemper(socketable));
        List<SocketType> extras = SocketTypes.extras(socketable);
        if (!extras.isEmpty()) {
            NBTTagList x = new NBTTagList();
            for (SocketType e : extras) x.appendTag(new net.minecraft.nbt.NBTTagString(e.id));
            g.setTag(EXTRAS, x);
        }
        ItemStack one = socketable.copy();
        one.stackSize = 1;
        g.setTag(ITEM, one.writeToNBT(new NBTTagCompound()));
        gems.appendTag(g);
        t.setTag(GEMS, gems);
        return true;
    }

    /** Takes the last socketed item out and returns it as an item (keeping its own NBT, grade and growth), or null. */
    public static ItemStack removeLast(ItemStack host) {
        NBTTagCompound t = tag(host);
        if (t == null) return null;
        NBTTagList old = t.getTagList(GEMS, 10);
        if (old.tagCount() == 0) return null;
        NBTTagList gems = new NBTTagList();
        for (int i = 0; i < old.tagCount() - 1; i++) gems.appendTag(old.getCompoundTagAt(i));
        NBTTagCompound g = old.getCompoundTagAt(old.tagCount() - 1);
        t.setTag(GEMS, gems);
        return itemOf(g);
    }

    /** The tier of the last socketed item, or -1. */
    public static int lastTier(ItemStack host) {
        NBTTagCompound t = tag(host);
        if (t == null) return -1;
        NBTTagList gems = t.getTagList(GEMS, 10);
        return gems.tagCount() == 0 ? -1
            : gems.getCompoundTagAt(gems.tagCount() - 1)
                .getInteger(TIER);
    }

    private static ItemStack itemOf(NBTTagCompound g) {
        ItemStack s = g.hasKey(ITEM, 10) ? ItemStack.loadItemStackFromNBT(g.getCompoundTag(ITEM)) : null;
        if (s == null) {
            SocketType type = SocketTypes.get(g.getString(ID));
            if (type == null) return null; // its school is gone from this build: lost, as an unknown item would be
            return type.stack(g.getInteger(TIER), g.getInteger(GRADE), g.getInteger(XP));
        }
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        s.getTagCompound()
            .setInteger(XP, g.getInteger(XP));
        s.getTagCompound()
            .setInteger(GRADE, g.getInteger(GRADE));
        return s;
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
        Map<SocketType, Integer> count = new LinkedHashMap<>();
        for (int i = 0; i < gems.tagCount(); i++) {
            NBTTagCompound g = gems.getCompoundTagAt(i);
            SocketType type = SocketTypes.get(g.getString(ID));
            if (type == null) continue;
            int tier = g.getInteger(TIER), grade = Math.max(1, g.getInteger(GRADE));
            double q = g.hasKey(QUALITY) ? g.getDouble(QUALITY) : 1.0;
            // a multi-constellation gem works as each of its constellations, at a share of its power
            List<SocketType> types = new ArrayList<>();
            types.add(type);
            NBTTagList x = g.getTagList(EXTRAS, 8);
            for (int k = 0; k < x.tagCount() && types.size() < SocketTypes.MAX_CONSTELLATIONS; k++) {
                SocketType e = SocketTypes.get(x.getStringTagAt(k));
                if (e != null && !types.contains(e)) types.add(e);
            }
            double pw = SocketPower.power(tier, grade, hostTier) * q * SocketTypes.share(types.size());
            list.add(
                new Socketed(
                    type,
                    g.hasKey(SLOT) ? g.getInteger(SLOT) : i,
                    tier,
                    grade,
                    q,
                    pw,
                    Collections.unmodifiableList(types.subList(1, types.size()))));
            for (SocketType ty : types) {
                power.merge(ty, pw, Double::sum);
                count.merge(ty, 1, Integer::sum);
            }
        }
        List<Active> actives = new ArrayList<>();
        for (Map.Entry<SocketType, Double> e : power.entrySet())
            actives.add(new Active(e.getKey().effect, e.getValue(), e.getKey(), null));
        for (SocketSet set : SocketSets.all()) {
            double sum = 0;
            int n = 0;
            boolean all = true;
            for (String id : set.typeIds) {
                SocketType ty = SocketTypes.get(id);
                Double pw = ty == null ? null : power.get(ty);
                if (pw == null) {
                    all = false;
                    break;
                }
                sum += pw / count.get(ty);
                n++;
            }
            if (all && n > 0) actives.add(new Active(set.bonus, sum / n, null, set));
        }
        p = new Parsed(
            Collections.unmodifiableList(list),
            Collections.unmodifiableMap(power),
            Collections.unmodifiableList(actives));
        CACHE.put(gems, p);
        return p;
    }
}
