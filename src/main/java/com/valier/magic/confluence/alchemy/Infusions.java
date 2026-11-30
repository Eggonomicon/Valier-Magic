package com.valier.magic.confluence.alchemy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.util.DamageSource;

import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.socket.SocketHosts;

/**
 * Infusions (1.2), a public API for both schools. A circle Working writes one onto gear (the Infusion) or onto the
 * player standing on the stone (the Self-infusion); the Unbinding takes the last one off.
 * <ul>
 * <li><b>Gear infusions</b> are tool traits ({@code ToolTraits}, so the same {@code SocketEffect} hooks run). Each is
 * picked by two aspect salts on the plinths: two of one ember aspect (Embers' ember-picked infusions) or a star aspect
 * and an ember aspect (Sorcery's star-picked ones). They live in the item's NBT {@code ValierInfusions [{Id, Level}]}
 * and work on any tool, weapon or armour, socketed or not. An item takes {@link #MAX_GEAR} infusions, each up to its
 * cap ({@link #cap}: 1 + its host tier / 3); one level past the cap is allowed on an EV circle or better, at double
 * cost.</li>
 * <li><b>Self-infusions</b> are permanent and personal: player data {@code ValierSelfInfusions [ids]} (kept through
 * death), one slot per age from HV ({@link #selfSlots}: the circle's heartstone age - 2). Their effects are
 * {@link SelfEffect}s, run once a second and on damage taken.</li>
 * </ul>
 * Register in init: {@link #gear} and {@link #self}.
 */
public final class Infusions {

    private Infusions() {}

    public static final String TAG = "ValierInfusions", SELF_TAG = "ValierSelfInfusions", ID = "Id", LEVEL = "Level";
    public static final int MAX_GEAR = 2, MAX_SELF = 13;

    /** A self-infusion's effect. Keep both cheap. */
    public interface SelfEffect {

        /** Once a second on the server. Potion effects should last a little over a second so they don't flicker. */
        default void tick(EntityPlayer p) {}

        /** Damage the player takes; returns the new damage (0 cancels it). */
        default float hurt(EntityPlayer p, DamageSource source, float damage) {
            return damage;
        }
    }

    /** One infusion: its id (for gear, the tool trait's id), the two salts that pick it and the age it needs. */
    public static final class Infusion {

        public final String id;
        public final Aspect a, b;
        public final boolean self;
        /** The heartstone age it needs (HV = 3 at least). */
        public final int tier;
        public final SelfEffect effect;

        Infusion(String id, Aspect a, Aspect b, boolean self, int tier, SelfEffect effect) {
            this.id = id;
            this.a = a;
            this.b = b;
            this.self = self;
            this.tier = Math.max(3, tier);
            this.effect = effect;
        }

        /** The salts on the plinths that pick it. */
        public List<ItemStack> salts() {
            List<ItemStack> l = new ArrayList<>();
            l.add(new ItemStack(ConfluenceContent.aspectSalt, 1, a.ordinal()));
            l.add(new ItemStack(ConfluenceContent.aspectSalt, 1, b.ordinal()));
            return l;
        }

        boolean picked(Aspect x, Aspect y) {
            return x == a && y == b || x == b && y == a;
        }
    }

    private static final Map<String, Infusion> ALL = new LinkedHashMap<>();

    /** A gear infusion: the tool trait {@code traitId} (registered with ToolTraits), picked by salts a and b. */
    public static synchronized Infusion gear(String traitId, Aspect a, Aspect b, int tier) {
        return add(new Infusion(traitId, a, b, false, tier, null));
    }

    /** A self-infusion, picked by salts a and b. */
    public static synchronized Infusion self(String id, Aspect a, Aspect b, int tier, SelfEffect effect) {
        return add(new Infusion(id, a, b, true, tier, effect));
    }

    private static Infusion add(Infusion i) {
        if (i.id == null || i.id.indexOf('.') < 0)
            throw new IllegalArgumentException("infusion id needs a school: " + i.id);
        if (ALL.containsKey(i.id)) throw new IllegalArgumentException("infusion " + i.id + " registered twice");
        for (Infusion o : ALL.values()) if (o.self == i.self && o.picked(i.a, i.b))
            throw new IllegalArgumentException("infusions " + o.id + " and " + i.id + " use the same salts");
        ALL.put(i.id, i);
        return i;
    }

    public static List<Infusion> all() {
        return Collections.unmodifiableList(new ArrayList<>(ALL.values()));
    }

    public static Infusion get(String id) {
        return ALL.get(id);
    }

    /** The infusion these foci pick: exactly two aspect salts (nothing else), or null. */
    public static Infusion match(List<ItemStack> foci, boolean self) {
        Aspect x = null, y = null;
        int n = 0;
        for (ItemStack s : foci) {
            if (s == null || s.getItem() == ConfluenceContent.wardFocus) continue;
            Aspect a = AlchemyTiles.saltAspect(s);
            if (a == null || s.stackSize != 1) return null;
            if (n == 0) x = a;
            else y = a;
            n++;
        }
        if (n != 2) return null;
        for (Infusion i : ALL.values()) if (i.self == self && i.picked(x, y)) return i;
        return null;
    }

    // ---- gear

    /** The infusions on an item, in the order they went on: {id, level} pairs. */
    public static List<Map.Entry<String, Integer>> on(ItemStack s) {
        if (s == null || !s.hasTagCompound()
            || !s.getTagCompound()
                .hasKey(TAG))
            return Collections.emptyList();
        NBTTagList l = s.getTagCompound()
            .getTagList(TAG, 10);
        List<Map.Entry<String, Integer>> r = new ArrayList<>(l.tagCount());
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound e = l.getCompoundTagAt(i);
            r.add(new java.util.AbstractMap.SimpleEntry<>(e.getString(ID), e.getInteger(LEVEL)));
        }
        return r;
    }

    public static int level(ItemStack s, String id) {
        for (Map.Entry<String, Integer> e : on(s)) if (e.getKey()
            .equals(id)) return e.getValue();
        return 0;
    }

    /** The highest level an item takes without going past its cap: 1 + host tier / 3. */
    public static int cap(ItemStack s) {
        return 1 + SocketHosts.hostTier(s) / 3;
    }

    /** True if the item can take a gear infusion at all (a tool, weapon or armour that doesn't stack). */
    public static boolean canHold(ItemStack s) {
        return SocketHosts.isHostItem(s);
    }

    /**
     * Null if {@code inf} can go onto {@code s} now on a circle of age {@code heartTier}, else a lang key why not.
     */
    public static String whyNot(ItemStack s, Infusion inf, int heartTier) {
        if (!canHold(s)) return "valiermagic.infusion.why.gear";
        int now = level(s, inf.id);
        if (now == 0 && on(s).size() >= MAX_GEAR) return "valiermagic.infusion.why.full";
        int next = now + 1, cap = cap(s);
        if (next > cap + 1) return "valiermagic.infusion.why.cap";
        if (next > cap && heartTier < 4) return "valiermagic.infusion.why.overcap";
        return null;
    }

    /** True if the next level of {@code inf} on {@code s} goes past the item's cap (double cost). */
    public static boolean overCap(ItemStack s, Infusion inf) {
        return level(s, inf.id) + 1 > cap(s);
    }

    /** Raises (or adds at level 1) an infusion on the item in place. */
    public static void add(ItemStack s, String id) {
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        NBTTagList l = s.getTagCompound()
            .getTagList(TAG, 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound e = l.getCompoundTagAt(i);
            if (id.equals(e.getString(ID))) {
                e.setInteger(LEVEL, e.getInteger(LEVEL) + 1);
                s.getTagCompound()
                    .setTag(TAG, l);
                return;
            }
        }
        NBTTagCompound e = new NBTTagCompound();
        e.setString(ID, id);
        e.setInteger(LEVEL, 1);
        l.appendTag(e);
        s.getTagCompound()
            .setTag(TAG, l);
    }

    /** Takes the last infusion off the item (all its levels); returns its id, or null if there was none. */
    public static String removeLast(ItemStack s) {
        if (s == null || !s.hasTagCompound()
            || !s.getTagCompound()
                .hasKey(TAG))
            return null;
        NBTTagList l = s.getTagCompound()
            .getTagList(TAG, 10);
        if (l.tagCount() == 0) return null;
        String id = l.getCompoundTagAt(l.tagCount() - 1)
            .getString(ID);
        l.removeTag(l.tagCount() - 1);
        if (l.tagCount() == 0) s.getTagCompound()
            .removeTag(TAG);
        return id;
    }

    // ---- self

    static NBTTagCompound persisted(EntityPlayer p) {
        NBTTagCompound d = p.getEntityData();
        if (!d.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) d.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        return d.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    /** The player's self-infusions, in the order they were taken. */
    public static List<String> selfOf(EntityPlayer p) {
        NBTTagCompound d = p.getEntityData();
        if (!d.hasKey(EntityPlayer.PERSISTED_NBT_TAG)) return Collections.emptyList();
        NBTTagList l = d.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG)
            .getTagList(SELF_TAG, 8);
        List<String> r = new ArrayList<>(l.tagCount());
        for (int i = 0; i < l.tagCount(); i++) r.add(l.getStringTagAt(i));
        return r;
    }

    /** Extra self-infusion slots a player has (Sorcery's Ascendant state: two), summed over the sources. */
    static final java.util.List<java.util.function.Function<EntityPlayer, Integer>> EXTRA_SLOTS = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Adds a source of extra self-infusion slots for a player (1.5). */
    public static void registerExtraSlots(java.util.function.Function<EntityPlayer, Integer> source) {
        EXTRA_SLOTS.add(source);
    }

    public static int extraSlots(EntityPlayer p) {
        int n = 0;
        if (p != null) for (java.util.function.Function<EntityPlayer, Integer> f : EXTRA_SLOTS) {
            Integer v = f.apply(p);
            if (v != null && v > 0) n += v;
        }
        return n;
    }

    /** Slots a circle of this heartstone age opens: one per age from HV. */
    public static int selfSlots(int heartTier) {
        return Math.max(0, Math.min(MAX_SELF, heartTier - 2));
    }

    /** Null if the player can take {@code inf} on a circle of age {@code heartTier}, else a lang key why not. */
    public static String whyNotSelf(EntityPlayer p, Infusion inf, int heartTier) {
        if (p == null) return "valiermagic.infusion.why.nobody";
        List<String> has = selfOf(p);
        if (has.contains(inf.id)) return "valiermagic.infusion.why.has";
        if (has.size() >= selfSlots(heartTier) + extraSlots(p)) return "valiermagic.infusion.why.slots";
        return null;
    }

    public static void addSelf(EntityPlayer p, String id) {
        NBTTagCompound d = persisted(p);
        NBTTagList l = d.getTagList(SELF_TAG, 8);
        l.appendTag(new NBTTagString(id));
        d.setTag(SELF_TAG, l);
    }

    /** Takes the player's last self-infusion off; returns its id, or null. */
    public static String removeLastSelf(EntityPlayer p) {
        NBTTagCompound d = persisted(p);
        NBTTagList l = d.getTagList(SELF_TAG, 8);
        if (l.tagCount() == 0) return null;
        String id = l.getStringTagAt(l.tagCount() - 1);
        l.removeTag(l.tagCount() - 1);
        d.setTag(SELF_TAG, l);
        return id;
    }
}
