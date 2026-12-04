package com.valier.magic.embers.forged;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.oredict.OreDictionary;

/**
 * The forged-tool part API (agreed with Valier Sorcery, whose starlight infusion writes traits onto parts).
 * <ul>
 * <li>One item, {@code valiermagic:tool_part}; its damage value is the part's kind: 0 pickaxe head, 1 axe head, 2
 * shovel head, 3 sword head, 4 binding, 5 handle; and the heads later ages add (LuV: 6 hammer head, 7 excavator head),
 * which are made in GregTech machines only (no part stamps).</li>
 * <li>NBT on the stack: {@code {Kind, Material, Traits:[{Id, Level}]}}. {@code Material} is a GregTech material name
 * ({@code Materials.mName}) or a Werkstoff's ore dictionary name ("Dawnstone", "Sunsteel"); see
 * {@link ForgedMaterials}. {@code Traits} are the traits added to the part (etched runes, Sorcery's infusions); the
 * material's own traits are not stored, they come from the material ({@link ForgedMaterials#traits}). Two optional
 * keys: {@code Grade} (times a head was folded at the Starforge, 0-4) and {@code Worn} (0-1, the share of uses it
 * brought back worn from a swap at the anvil).</li>
 * <li>A GregTech rod ({@code stick<Material>}, wooden sticks too) counts as a plain handle and a GT ring
 * ({@code ring<Material>}) as a plain binding of its material. Heads are only ours: GregTech has no pickaxe, axe,
 * shovel or sword heads in this pack. {@link #asPart} turns a rod or ring into our item, so traits can be added.</li>
 * <li>The fourth part (ZPM on): an <b>ember core</b>, kind {@link #CORE}, its own item ({@link #coreItem}, set by the
 * age that makes it) with the same NBT. It is set into a finished tool at the Dawnstone Anvil (a fourth entry of the
 * tool's parts), holds one added trait at full strength and gives its material's traits at half. It is not cast or
 * stamped, so it stays outside {@link #KINDS} (the {@code tool_part} item's kinds).</li>
 * </ul>
 */
public final class ToolParts {

    private ToolParts() {}

    /** {@code KINDS}: the kinds with part stamps (the v1 heads, binding, handle); {@code ALL_KINDS}: every kind. */
    public static final int HEAD_PICKAXE = 0, HEAD_AXE = 1, HEAD_SHOVEL = 2, HEAD_SWORD = 3, BINDING = 4, HANDLE = 5,
        KINDS = 6,
        // later ages' heads (LuV), made in GregTech machines only; kinds 6 and 7 are cores (ZPM's ember core is its own
        // item, UHV's starlight core a tool_part of kind 7), so the heads are 8 and 9
        HEAD_HAMMER = 8, HEAD_EXCAVATOR = 9,
        // 1.7 (Forgecraft), from 20 (10 to 19 are left to cores: UXV's confluence core is 13): the felling axe's and
        // scythe's heads (LV, GT assembler); the four armour platings and the shield plate (cast at Steam, assembled
        // from LV); bow limbs (LV); fittings (a GT screw, as a ring is a binding); a crossbow spring (a GT spring)
        HEAD_FELLING = 20, HEAD_SCYTHE = 21, PLATING_HELMET = 22, PLATING_CHEST = 23, PLATING_LEGS = 24,
        PLATING_BOOTS = 25, SHIELD_PLATE = 26, LIMBS = 27, FITTINGS = 28, SPRING = 29, ALL_KINDS = 30;
    /**
     * Plates (or ingots) an armour plating (helmet, chestplate, leggings, boots) and a shield plate take (1.7): as many
     * as a vanilla piece's ingots, 4 for the shield.
     */
    public static final int[] PLATING_INGOTS = { 5, 8, 7, 4, 4 };
    /** Kinds that have a part stamp (cast in the Stamper, or the GT assembler's mould). */
    public static final int[] STAMPED = { 0, 1, 2, 3, 4, 5, HEAD_FELLING, HEAD_SCYTHE, PLATING_HELMET, PLATING_CHEST,
        PLATING_LEGS, PLATING_BOOTS, SHIELD_PLATE, LIMBS };
    /** Kinds the Stamper casts from molten metal (the rest are made in GT assemblers over their stamp). */
    public static final int[] CAST = { 0, 1, 2, 3, 4, 5, PLATING_HELMET, PLATING_CHEST, PLATING_LEGS, PLATING_BOOTS,
        SHIELD_PLATE };
    /** The ember core (see the class comment): not a {@code tool_part} kind, so {@code CORE >= KINDS}. */
    public static final int CORE = 6;
    /** Kind names, as in the research events {@code embers.tool.part.<name>} and lang keys. */
    public static final String[] KIND_NAMES = { "head_pickaxe", "head_axe", "head_shovel", "head_sword", "binding",
        "handle", "ember_core", "core_starlight", "head_hammer", "head_excavator", null, null, null, null, null, null,
        null, null, null, null, "head_felling", "head_scythe", "plating_helmet", "plating_chestplate",
        "plating_leggings", "plating_boots", "shield_plate", "limbs", "fittings", "spring" };
    /** Materials whose hammer and excavator heads are listed in the creative tab and NEI (the ages add theirs). */
    public static final java.util.List<String> EXTRA_HEAD_SAMPLES = new java.util.concurrent.CopyOnWriteArrayList<>();
    public static final String KIND = "Kind", MATERIAL = "Material", TRAITS = "Traits", ID = "Id", LEVEL = "Level",
        GRADE = "Grade", WORN = "Worn",
        /**
         * 1.7.1 (layering): the second metal folded into a face part ({@code Layer}), and the plate beaten onto it at
         * the
         * Dawnstone Anvil that its next Starforge fold takes in ({@code LayerPending}).
         */
        LAYER = "Layer", LAYER_PENDING = "LayerPending";

    /** The metal a face part is layered with, or null. */
    public static String layer(ItemStack part) {
        if (part == null || !part.hasTagCompound()) return null;
        String m = part.getTagCompound()
            .getString(LAYER);
        return m.isEmpty() ? null : m;
    }

    /** The metal beaten onto a face part, waiting for its next fold, or null. */
    public static String layerPending(ItemStack part) {
        if (part == null || !part.hasTagCompound()) return null;
        String m = part.getTagCompound()
            .getString(LAYER_PENDING);
        return m.isEmpty() ? null : m;
    }

    /**
     * Traits a layer adds: the layer metal's material traits at half (of the part's own share), as the proposal's
     * layering asks: the part keeps its own metal's numbers.
     */
    public static void addLayerTraits(java.util.Map<String, Double> into, NBTTagCompound part, double share,
        int hostTier) {
        String m = part.getString(LAYER);
        if (m.isEmpty()) return;
        for (ForgedMaterials.MaterialTrait mt : ForgedMaterials.traits(m))
            into.merge(mt.id, ToolTraits.power(mt.level, hostTier) * mt.scale * share * 0.5, Double::sum);
    }

    /** The {@code valiermagic:tool_part} item (set in preInit). */
    public static Item item;
    /** The ember core item (set in preInit by the age that makes it, ZPM), or null. */
    public static Item coreItem;

    public static boolean isHead(int kind) {
        return kind >= HEAD_PICKAXE && kind <= HEAD_SWORD || kind == HEAD_HAMMER
            || kind == HEAD_EXCAVATOR
            || kind == HEAD_FELLING
            || kind == HEAD_SCYTHE;
    }

    /** An armour plating (1.7): helmet, chestplate, leggings or boots. */
    public static boolean isPlating(int kind) {
        return kind >= PLATING_HELMET && kind <= PLATING_BOOTS;
    }

    /**
     * The part that carries a piece's numbers and folds at the Starforge: a tool head, an armour plating, a shield
     * plate or bow limbs.
     */
    public static boolean isFace(int kind) {
        return isHead(kind) || kind >= PLATING_HELMET && kind <= LIMBS;
    }

    /** A kind of the {@code tool_part} item (not the ember core's own item). */
    public static boolean isItemKind(int kind) {
        return isPartKind(kind) || isCore(kind);
    }

    /** A part kind that is not a core: the cast kinds, the LuV heads and Forgecraft's kinds. */
    public static boolean isPartKind(int kind) {
        return kind >= 0 && kind < KINDS || kind == HEAD_HAMMER
            || kind == HEAD_EXCAVATOR
            || kind >= HEAD_FELLING && kind < ALL_KINDS;
    }

    public static boolean isStamped(int kind) {
        for (int k : STAMPED) if (k == kind) return true;
        return false;
    }

    public static boolean isCast(int kind) {
        for (int k : CAST) if (k == kind) return true;
        return false;
    }

    /** A new part of {@code material} with no traits (an ember core for {@link #CORE}; null if there is none). */
    public static ItemStack make(int kind, String material) {
        if (kind == CORE && coreItem == null) return null;
        ItemStack s = kind == CORE ? new ItemStack(coreItem) : new ItemStack(item, 1, kind);
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger(KIND, kind);
        t.setString(MATERIAL, material);
        t.setTag(TRAITS, new NBTTagList());
        s.setTagCompound(t);
        return s;
    }

    /** Our own part item (not a GT rod or ring)? */
    public static boolean isPartItem(ItemStack s) {
        return s != null && item != null && s.getItem() == item;
    }

    /** An ember core ({@link #CORE})? */
    public static boolean isCoreItem(ItemStack s) {
        return s != null && coreItem != null && s.getItem() == coreItem;
    }

    /**
     * The part kind: our part's, 5 for a GT rod, 4 for a GT ring, {@link #FITTINGS} for a GT screw, {@link #SPRING} for
     * a GT spring; -1 if the stack is not a part.
     */
    public static int kind(ItemStack s) {
        if (s == null || s.getItem() == null) return -1;
        if (isPartItem(s)) {
            int k = s.hasTagCompound() && s.getTagCompound()
                .hasKey(KIND) ? s.getTagCompound()
                    .getInteger(KIND) : s.getItemDamage();
            return isItemKind(k) && material(s) != null ? k : -1;
        }
        if (isCoreItem(s)) return material(s) != null ? CORE : -1;
        String[] gt = gtPart(s);
        return gt == null ? -1 : Integer.parseInt(gt[0]);
    }

    /** The part's material, or null if it is not a part (or its material has no tool stats). */
    public static String material(ItemStack s) {
        if (s == null || s.getItem() == null) return null;
        if (isPartItem(s) || isCoreItem(s)) {
            String m = s.hasTagCompound() ? s.getTagCompound()
                .getString(MATERIAL) : "";
            return ForgedMaterials.known(m) ? m : null;
        }
        String[] gt = gtPart(s);
        return gt == null ? null : gt[1];
    }

    /** One of our part items for any part (a GT rod or ring becomes a plain part of its material); null if none. */
    public static ItemStack asPart(ItemStack s) {
        int k = kind(s);
        if (k < 0) return null;
        if (isPartItem(s) || isCoreItem(s)) {
            ItemStack one = s.copy();
            one.stackSize = 1;
            return one;
        }
        return make(k, material(s));
    }

    /** Times this head was folded (0 to {@link ToolStats#MAX_GRADE}). */
    public static int grade(ItemStack part) {
        return part != null && part.hasTagCompound() ? part.getTagCompound()
            .getInteger(GRADE) : 0;
    }

    /** The share of uses this part brought back worn from a swap (0 = fresh). */
    public static double worn(ItemStack part) {
        return part != null && part.hasTagCompound() ? part.getTagCompound()
            .getDouble(WORN) : 0;
    }

    /** The traits added to this part (not its material's), as stored: [{Id, Level}]; empty for GT rods and rings. */
    public static NBTTagList traits(ItemStack part) {
        if (!isPartItem(part) && !isCoreItem(part) || !part.hasTagCompound()) return new NBTTagList();
        return part.getTagCompound()
            .getTagList(TRAITS, 10);
    }

    /** The part as it is kept inside a tool: {Kind, Material, Traits, Grade?, Worn?}. */
    public static NBTTagCompound toolEntry(ItemStack part) {
        ItemStack p = asPart(part);
        if (p == null) return null;
        NBTTagCompound t = (NBTTagCompound) p.getTagCompound()
            .copy();
        t.setInteger(KIND, kind(part));
        if (!t.hasKey(TRAITS)) t.setTag(TRAITS, new NBTTagList());
        return t;
    }

    /** A part item back from a tool's entry. */
    public static ItemStack fromEntry(NBTTagCompound e) {
        int k = e.getInteger(KIND);
        ItemStack s = k == CORE && coreItem != null ? new ItemStack(coreItem)
            : new ItemStack(item, 1, isItemKind(k) ? k : Math.max(0, Math.min(KINDS - 1, k)));
        s.setTagCompound((NBTTagCompound) e.copy());
        return s;
    }

    // ---- cores: part kinds beyond the three a tool is built from (later ages)

    /**
     * A core kind: a part fitted into a finished forged tool at the Dawnstone Anvil (through the swap path, which adds
     * a part the tool lacks), one of each kind, on the same {@code tool_part} item with damage value = its kind. A core
     * carries its own trait ({@link #traitId} at {@link #level}, at full strength in the tool) besides its material's
     * (at half, as a binding's). Kinds are {@link #KINDS} or more: UHV's starlight core is 7 (6 is left for ZPM's ember
     * core). Registered in preInit by the age that adds it.
     */
    public static final class Core {

        public final int kind;
        public final String name, traitId;
        public final int level;

        Core(int kind, String name, String traitId, int level) {
            this.kind = kind;
            this.name = name;
            this.traitId = traitId;
            this.level = level;
        }
    }

    private static final Map<Integer, Core> CORES = new java.util.TreeMap<>();

    /** Registers a core kind (lang {@code item.valiermagic.tool_part.<name>.of}, icon {@code part_<name>}). */
    public static synchronized Core addCore(int kind, String name, String traitId, int level) {
        if (kind < KINDS || isPartKind(kind) || CORES.containsKey(kind))
            throw new IllegalArgumentException("tool part core kind " + kind + " is taken");
        Core c = new Core(kind, name, traitId, level);
        CORES.put(kind, c);
        return c;
    }

    /** The core of this kind, or null (not a core). */
    public static Core core(int kind) {
        return CORES.get(kind);
    }

    public static boolean isCore(int kind) {
        return CORES.containsKey(kind);
    }

    /** The registered cores, by kind. */
    public static java.util.Collection<Core> cores() {
        return java.util.Collections.unmodifiableCollection(CORES.values());
    }

    /**
     * The kind's name: {@link #KIND_NAMES} for the cast kinds and heads, the core's name for a core ("?" otherwise).
     */
    public static String kindName(int kind) {
        if (isPartKind(kind)) return KIND_NAMES[kind];
        Core c = CORES.get(kind);
        if (c != null) return c.name;
        return kind == CORE ? KIND_NAMES[CORE] : "?";
    }

    // ---- GregTech rods and rings, by ore dictionary name (looked up once per item and damage value)

    private static final String[] NONE = new String[0];
    private static final Map<Long, String[]> GT = new ConcurrentHashMap<>();

    /** {kind, material} for a GT rod or ring, else null. */
    static String[] gtPart(ItemStack s) {
        long key = (long) Item.getIdFromItem(s.getItem()) << 32 | s.getItemDamage() & 0xffffffffL;
        String[] r = GT.get(key);
        if (r == null) {
            r = findGtPart(s);
            GT.put(key, r);
        }
        return r == NONE ? null : r;
    }

    private static String[] findGtPart(ItemStack s) {
        int[] ids;
        try {
            ids = OreDictionary.getOreIDs(s);
        } catch (RuntimeException e) {
            return NONE;
        }
        for (int id : ids) {
            String n = OreDictionary.getOreName(id);
            String m = null;
            int kind = -1;
            if (n.startsWith("stick") && !n.startsWith("stickLong")) {
                m = n.substring(5);
                kind = HANDLE;
            } else if (n.startsWith("ring")) {
                m = n.substring(4);
                kind = BINDING;
            } else if (n.startsWith("screw")) { // 1.7: a GT screw is plain armour fittings
                m = n.substring(5);
                kind = FITTINGS;
            } else if (n.startsWith("spring") && !n.startsWith("springSmall")) { // 1.7: a crossbow's spring
                m = n.substring(6);
                kind = SPRING;
            }
            if (m != null && ForgedMaterials.known(m)) return new String[] { String.valueOf(kind), m };
        }
        return NONE;
    }
}
