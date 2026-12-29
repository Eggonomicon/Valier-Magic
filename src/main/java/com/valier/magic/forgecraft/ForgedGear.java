package com.valier.magic.forgecraft;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.embers.forged.ForgedConfig;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolStats;

/**
 * Forgecraft's pieces built from parts, as {@link ForgedTools} is for tools: forged armour (helmet, chestplate,
 * leggings, boots), the shield, the bow and the crossbow. Their own NBT:
 *
 * <pre>
 * "ValierMagic.Forge" { Parts: [ {Kind, Material, Traits, Grade?} ... ], Damage, Broken, Wear, Reinforced, Eternal,
 *                       Lining (armour), Brace (armour), String (bows: "" plain string, else a fine wire's metal),
 *                       Loaded (a crossbow's bolt), Mastery {...} }
 * </pre>
 *
 * The parts: armour a plating, fittings (a GT screw or our part) and a lining; the shield a plate, a rim (a GT ring)
 * and a grip (a GT rod); the bow limbs, a grip and a string; the crossbow a bow's limbs and string, a stock (a GT rod)
 * and a GT spring. Wear, breaking, repair with plates of the face's metal, Reinforced I-III and Eternal work as on
 * forged tools (the same config numbers).
 */
public final class ForgedGear {

    private ForgedGear() {}

    public static final String TAG = "ValierMagic.Forge", PARTS = "Parts", DAMAGE = "Damage", BROKEN = "Broken",
        WEAR = "Wear", REINFORCED = "Reinforced", ETERNAL = "Eternal", LINING = "Lining", BRACE = "Brace",
        STRING = "String", LOADED = "Loaded",
        /**
         * 1.7.1: the armour's cut (0 Knight, 1 Robed, 2 Mage, 3 Asterwing), and a dye's colour on its cloth (absent: the lining's);
         * the plate's and trim's dyes are ArmourLook's.
         */
        CUT = "Cut", CLOTH = "Cloth";
    public static final int CUT_KNIGHT = 0, CUT_ROBED = 1, CUT_MAGE = 2, CUT_ASTERWING = 3, CUTS = 4 + ForgeAges.AGES;
    public static final String[] CUT_NAMES = { "knight", "robed", "mage", "asterwing",
        "kilnward", "sunrook", "gloamveil", "stormtalon", "solbrand", "tideglass", "briarflame",
        "novathorn", "veilwalker", "orbital", "zenith", "hourkeeper", "riftwarden", "concord" };
    public static final int HELMET = 0, CHEST = 1, LEGS = 2, BOOTS = 3, SHIELD = 4, BOW = 5, CROSSBOW = 6, PIECES = 7;
    public static final String[] NAMES = { "helmet", "chestplate", "leggings", "boots", "shield", "bow", "crossbow" };

    /** The items, by piece (set in preInit). */
    public static final Item[] ITEMS = new Item[PIECES];

    /** On every piece item. */
    public interface IForgedPiece {

        int piece();
    }

    public static boolean isArmourPiece(int piece) {
        return piece >= HELMET && piece <= BOOTS;
    }

    /** The part kind that is the piece's face. */
    public static int faceKind(int piece) {
        if (isArmourPiece(piece)) return ToolParts.PLATING_HELMET + piece;
        if (piece == SHIELD) return ToolParts.SHIELD_PLATE;
        return ToolParts.LIMBS;
    }

    /** The piece's binding-like part: fittings (armour), the rim (shield, a ring), the spring (crossbow); -1 none. */
    public static int secondKind(int piece) {
        if (isArmourPiece(piece)) return ToolParts.FITTINGS;
        if (piece == SHIELD) return ToolParts.BINDING;
        if (piece == CROSSBOW) return ToolParts.SPRING;
        return -1;
    }

    /** Whether the piece has a grip or stock (a handle). */
    public static boolean hasHandle(int piece) {
        return piece == SHIELD || piece == BOW || piece == CROSSBOW;
    }

    public static boolean isPiece(ItemStack s) {
        return s != null && s.getItem() instanceof IForgedPiece;
    }

    public static int piece(ItemStack s) {
        return isPiece(s) ? ((IForgedPiece) s.getItem()).piece() : -1;
    }

    public static boolean isArmour(ItemStack s) {
        return isArmourPiece(piece(s));
    }

    public static NBTTagCompound tag(ItemStack s) {
        if (!isPiece(s) || !s.hasTagCompound()
            || !s.getTagCompound()
                .hasKey(TAG, 10))
            return null;
        return s.getTagCompound()
            .getCompoundTag(TAG);
    }

    public static NBTTagList parts(ItemStack s) {
        NBTTagCompound t = tag(s);
        return t == null ? null : t.getTagList(PARTS, 10);
    }

    public static PieceStats stats(ItemStack s) {
        NBTTagList p = parts(s);
        return p == null ? null : PieceStats.of(piece(s), p);
    }

    public static boolean isBroken(ItemStack s) {
        NBTTagCompound t = tag(s);
        return t == null || t.getBoolean(BROKEN) || stats(s) == null;
    }

    public static int damage(ItemStack s) {
        NBTTagCompound t = tag(s);
        return t == null ? 0 : t.getInteger(DAMAGE);
    }

    public static int maxUses(ItemStack s) {
        PieceStats st = stats(s);
        return st == null ? 1 : st.maxUses;
    }

    public static int lining(ItemStack s) {
        NBTTagCompound t = tag(s);
        return t == null || !t.hasKey(LINING) ? -1 : t.getInteger(LINING);
    }

    public static int brace(ItemStack s) {
        NBTTagCompound t = tag(s);
        return t == null ? 0 : t.getInteger(BRACE);
    }

    /** A bow's string: "" plain string, else the fine wire's metal; null without one. */
    public static String string(ItemStack s) {
        NBTTagCompound t = tag(s);
        return t == null || !t.hasKey(STRING) ? null : t.getString(STRING);
    }

    /** A worn armour piece's set figure (0 broken or unknown). */
    public static double figure(ItemStack s) {
        PieceStats st = stats(s);
        if (st == null || isBroken(s) || !isArmour(s)) return 0;
        return ForgeAges.figure(st.age, st.grade, brace(s));
    }

    // ---- the look (1.7.1): purely visual, the same protection whatever the cut or colour

    /** The armour's cut: Knight plate (the default) or Robed. */
    public static int cut(ItemStack s) {
        NBTTagCompound t = tag(s);
        int c = t == null ? 0 : t.getInteger(CUT);
        return c >= 0 && c < CUTS ? c : 0;
    }

    public static void setCut(ItemStack s, int cut) {
        NBTTagCompound t = tag(s);
        if (t != null) t.setInteger(CUT, Math.max(0, Math.min(CUTS - 1, cut)));
    }

    /** The cloth's colour: a dye's (mixed in a crafting grid) if it has one, else the lining's (crimson for wool). */
    public static int clothColour(ItemStack s) {
        NBTTagCompound t = tag(s);
        if (t != null && t.hasKey(CLOTH)) return t.getInteger(CLOTH);
        int l = lining(s);
        return l >= 0 && l < ItemLining.CLOTH.length ? ItemLining.CLOTH[l] : ItemLining.CLOTH[ItemLining.WOOL];
    }

    /** Dyes the cloth (or, with -1, gives it back the lining's colour). */
    public static void setCloth(ItemStack s, int colour) {
        NBTTagCompound t = tag(s);
        if (t == null) return;
        if (colour < 0) t.removeTag(CLOTH);
        else t.setInteger(CLOTH, colour & 0xFFFFFF);
    }

    // ---- assembling

    /** A string for a bow: plain string ("") or a GT fine wire ("wireFine<metal>": its metal); null if neither. */
    public static String stringOf(ItemStack s) {
        if (s == null || s.getItem() == null) return null;
        if (s.getItem() == net.minecraft.init.Items.string) return "";
        int[] ids;
        try {
            ids = OreDictionary.getOreIDs(s);
        } catch (RuntimeException e) {
            return null;
        }
        for (int id : ids) {
            String n = OreDictionary.getOreName(id);
            if (n.startsWith("wireFine") && n.length() > 8) return n.substring(8);
        }
        return null;
    }

    private static ItemStack make(int piece, NBTTagList parts) {
        if (ITEMS[piece] == null) return null;
        ItemStack out = new ItemStack(ITEMS[piece]);
        NBTTagCompound t = new NBTTagCompound();
        t.setTag(PARTS, parts);
        t.setInteger(DAMAGE, 0);
        t.setBoolean(BROKEN, false);
        NBTTagCompound root = new NBTTagCompound();
        root.setTag(TAG, t);
        out.setTagCompound(root);
        return out;
    }

    private static NBTTagCompound entry(ItemStack part, int kind) {
        if (ToolParts.kind(part) != kind) return null;
        ItemStack p = ToolParts.asPart(part);
        if (p == null) return null;
        NBTTagCompound e = (NBTTagCompound) p.getTagCompound()
            .copy();
        e.setInteger(ToolParts.KIND, kind);
        e.removeTag(ToolParts.WORN);
        if (!e.hasKey(ToolParts.TRAITS)) e.setTag(ToolParts.TRAITS, new NBTTagList());
        return e;
    }

    /**
     * An armour piece from a plating (our part), a lining and fittings (a GT screw or our part); null if they don't.
     */
    public static ItemStack armour(ItemStack plating, ItemStack lining, ItemStack fittings) {
        int k = ToolParts.kind(plating);
        if (!ToolParts.isPlating(k) || !ToolParts.isPartItem(plating) || ItemLining.type(lining) < 0) return null;
        NBTTagCompound f = entry(plating, k), b = entry(fittings, ToolParts.FITTINGS);
        if (f == null || b == null) return null;
        NBTTagList parts = new NBTTagList();
        parts.appendTag(f);
        parts.appendTag(b);
        ItemStack out = make(k - ToolParts.PLATING_HELMET, parts);
        if (out == null) return null;
        tag(out).setInteger(LINING, ItemLining.type(lining));
        return stats(out) == null ? null : out;
    }

    /** A shield from its plate (our part), a rim (a GT ring) and a grip (a GT rod). */
    public static ItemStack shield(ItemStack plate, ItemStack rim, ItemStack grip) {
        if (!ToolParts.isPartItem(plate)) return null;
        NBTTagCompound f = entry(plate, ToolParts.SHIELD_PLATE), b = entry(rim, ToolParts.BINDING),
            h = entry(grip, ToolParts.HANDLE);
        if (f == null || b == null || h == null) return null;
        NBTTagList parts = new NBTTagList();
        parts.appendTag(f);
        parts.appendTag(b);
        parts.appendTag(h);
        ItemStack out = make(SHIELD, parts);
        return out == null || stats(out) == null ? null : out;
    }

    /** A bow from its limbs (our part), a grip (a GT rod) and a string (string or a GT fine wire). */
    public static ItemStack bow(ItemStack limbs, ItemStack grip, ItemStack string) {
        if (!ToolParts.isPartItem(limbs)) return null;
        NBTTagCompound f = entry(limbs, ToolParts.LIMBS), h = entry(grip, ToolParts.HANDLE);
        String str = stringOf(string);
        if (f == null || h == null || str == null) return null;
        NBTTagList parts = new NBTTagList();
        parts.appendTag(f);
        parts.appendTag(h);
        ItemStack out = make(BOW, parts);
        if (out == null) return null;
        tag(out).setString(STRING, str);
        return stats(out) == null ? null : out;
    }

    /**
     * A crossbow from a forged bow (its limbs and string; its grip comes back, worn), a stock (a GT rod) and a spring
     * (a
     * GT spring): {crossbow, the bow's old grip}; null if they don't make one.
     */
    public static ItemStack[] crossbow(ItemStack bow, ItemStack stock, ItemStack spring) {
        if (piece(bow) != BOW || isBroken(bow)) return null;
        NBTTagCompound s = entry(spring, ToolParts.SPRING), h = entry(stock, ToolParts.HANDLE);
        if (s == null || h == null) return null;
        NBTTagList old = parts(bow), parts = new NBTTagList();
        ItemStack grip = null;
        for (int i = 0; i < old.tagCount(); i++) {
            NBTTagCompound e = old.getCompoundTagAt(i);
            if (e.getInteger(ToolParts.KIND) == ToolParts.HANDLE) grip = ToolParts.fromEntry(e);
            else parts.appendTag(e.copy());
        }
        parts.appendTag(h);
        parts.appendTag(s);
        ItemStack out = make(CROSSBOW, parts);
        if (out == null) return null;
        NBTTagCompound t = tag(out), from = tag(bow);
        t.setString(STRING, from.getString(STRING));
        for (String key : new String[] { REINFORCED, ETERNAL, Mastery.TAG }) if (from.hasKey(key)) t.setTag(
            key,
            from.getTag(key)
                .copy());
        if (bow.getTagCompound()
            .hasKey("ValierMagic.Sockets"))
            out.getTagCompound()
                .setTag(
                    "ValierMagic.Sockets",
                    bow.getTagCompound()
                        .getTag("ValierMagic.Sockets")
                        .copy());
        double spent = damage(bow) / (double) Math.max(1, maxUses(bow));
        if (stats(out) == null) return null;
        t.setInteger(DAMAGE, (int) Math.min(maxUses(out) - 1, Math.round(spent * maxUses(out))));
        if (grip != null) grip.getTagCompound()
            .setDouble(ToolParts.WORN, Math.max(spent, ForgedConfig.wornMin));
        return new ItemStack[] { out, grip };
    }

    // ---- swapping a part, a lining, a string, a brace

    /** Can {@code s} go into this piece in place of one of its parts (or as its lining, string or a better brace)? */
    public static boolean canSwap(ItemStack piece, ItemStack s) {
        int p = piece(piece);
        if (p < 0 || tag(piece) == null || s == null) return false;
        int k = ToolParts.kind(s);
        if (k >= 0) {
            if (k == faceKind(p)) return ToolParts.isPartItem(s);
            // 1.7.1: a chestplate takes the cores as tools do: the ember core (ZPM), the starlight core (UHV) and
            // the confluence core (UXV, the Last Plate)
            if (p == CHEST && (k == ToolParts.CORE || ToolParts.isCore(k))) return true;
            return k == secondKind(p) || k == ToolParts.HANDLE && hasHandle(p);
        }
        if (isArmourPiece(p)) {
            int l = ItemLining.type(s);
            if (l >= 0) return l != lining(piece);
            int b = ItemBrace.tier(s);
            return b > brace(piece);
        }
        return (p == BOW || p == CROSSBOW) && stringOf(s) != null;
    }

    /**
     * Swaps {@code s} (one of it) into the piece in place and returns what comes out (the old part, worn by the share
     * of uses spent; the old lining or brace; null for a plain string or when the piece lacked that part).
     */
    public static ItemStack swap(ItemStack piece, ItemStack s) {
        if (!canSwap(piece, s)) return null;
        int p = piece(piece);
        NBTTagCompound t = tag(piece);
        int k = ToolParts.kind(s);
        if (k < 0) {
            if (isArmourPiece(p) && ItemLining.type(s) >= 0) {
                int old = lining(piece);
                t.setInteger(LINING, ItemLining.type(s));
                return old >= 0 ? ItemLining.of(old) : null;
            }
            if (isArmourPiece(p)) {
                int old = brace(piece);
                t.setInteger(BRACE, ItemBrace.tier(s));
                return old > 0 ? ItemBrace.of(old) : null;
            }
            String old = string(piece);
            t.setString(STRING, stringOf(s));
            return old == null || old.isEmpty() ? new ItemStack(net.minecraft.init.Items.string) : fineWire(old);
        }
        double spent = damage(piece) / (double) Math.max(1, maxUses(piece));
        NBTTagCompound entry = entry(s, k);
        if (entry == null) return null;
        double wornIn = ToolParts.worn(s);
        NBTTagList old = t.getTagList(PARTS, 10), parts = new NBTTagList();
        ItemStack out = null;
        for (int i = 0; i < old.tagCount(); i++) {
            NBTTagCompound e = old.getCompoundTagAt(i);
            if (out == null && e.getInteger(ToolParts.KIND) == k) {
                out = ToolParts.fromEntry(e);
                out.getTagCompound()
                    .setDouble(ToolParts.WORN, Math.min(1.0, Math.max(spent, ForgedConfig.wornMin)));
                parts.appendTag(entry);
            } else parts.appendTag(e.copy());
        }
        if (out == null) parts.appendTag(entry);
        t.setTag(PARTS, parts); // a new list: the stats are worked out again
        int max = maxUses(piece);
        t.setInteger(
            DAMAGE,
            t.getBoolean(BROKEN) ? max : (int) Math.min(max - 1, Math.round(Math.max(spent, wornIn) * max)));
        return out;
    }

    /** One GT fine wire of the metal (a string that comes back from a swap), or a plain string if there is none. */
    static ItemStack fineWire(String metal) {
        java.util.List<ItemStack> l = OreDictionary.getOres("wireFine" + metal);
        if (l.isEmpty()) return new ItemStack(net.minecraft.init.Items.string);
        ItemStack w = l.get(0)
            .copy();
        w.stackSize = 1;
        return w;
    }

    // ---- wear, Reinforced, Eternal, repair

    public static int reinforcement(ItemStack s) {
        NBTTagCompound t = tag(s);
        return t == null ? 0 : Math.max(0, Math.min(ForgedTools.MAX_REINFORCED, t.getInteger(REINFORCED)));
    }

    public static boolean isEternal(ItemStack s) {
        NBTTagCompound t = tag(s);
        return t != null && t.getBoolean(ETERNAL);
    }

    public static ItemStack withReinforcement(ItemStack s, int level) {
        if (tag(s) == null || level < 1 || level > ForgedTools.MAX_REINFORCED || level != reinforcement(s) + 1)
            return null;
        ItemStack out = s.copy();
        out.stackSize = 1;
        tag(out).setInteger(REINFORCED, level);
        return out;
    }

    public static ItemStack withEternal(ItemStack s) {
        if (tag(s) == null || reinforcement(s) != ForgedTools.MAX_REINFORCED || isEternal(s)) return null;
        ItemStack out = s.copy();
        out.stackSize = 1;
        NBTTagCompound t = tag(out);
        t.setBoolean(ETERNAL, true);
        t.setInteger(DAMAGE, 0);
        t.setBoolean(BROKEN, false);
        t.removeTag(WEAR);
        return out;
    }

    /** The share of wear the piece's traits and marks save (Hardened, Steady). */
    public static double wearSaved(ItemStack s) {
        PieceStats st = stats(s);
        if (st == null) return 0;
        double keep = 1;
        for (ToolStats.Active a : st.actives) if (a.effect instanceof ForgedTools.WearSaver ws)
            keep *= 1 - Math.max(0, Math.min(1, ws.wearSaved(s, a.power)));
        keep *= 1 - Mastery.wearSaved(s);
        return 1 - keep;
    }

    /** Spends {@code n} uses (see {@link ForgedTools#use}); at the last the piece breaks (it isn't destroyed). */
    public static void use(ItemStack s, int n, EntityLivingBase user) {
        NBTTagCompound t = tag(s);
        if (t == null || n <= 0 || t.getBoolean(BROKEN)) return;
        if (user != null && user.worldObj != null && user.worldObj.isRemote) return;
        if (user instanceof EntityPlayer p && p.capabilities.isCreativeMode) return;
        if (t.getBoolean(ETERNAL)) return;
        double factor = ForgedTools.wearFactor(reinforcement(s)) * (1 - wearSaved(s));
        if (factor < 1) {
            double owed = t.getDouble(WEAR) + n * factor;
            int whole = (int) Math.floor(owed + 1e-9);
            t.setDouble(WEAR, Math.max(0, owed - whole));
            if (whole <= 0) return;
            n = whole;
        }
        int max = maxUses(s);
        int d = Math.min(max, t.getInteger(DAMAGE) + n);
        t.setInteger(DAMAGE, d);
        if (d >= max) {
            t.setBoolean(BROKEN, true);
            if (user != null) user.worldObj.playSoundAtEntity(user, "random.break", 0.8f, 0.8f);
        }
    }

    /** Plates and ingots of the face's metal repair the piece. */
    public static boolean isRepairMaterial(ItemStack piece, ItemStack s) {
        PieceStats st = stats(piece);
        if (st == null || s == null || s.getItem() == null) return false;
        String plate = "plate" + st.face, ingot = "ingot" + st.face;
        int[] ids;
        try {
            ids = OreDictionary.getOreIDs(s);
        } catch (RuntimeException e) {
            return false;
        }
        for (int id : ids) {
            String n = OreDictionary.getOreName(id);
            if (n.equals(plate) || n.equals(ingot)) return true;
        }
        return false;
    }

    public static boolean needsRepair(ItemStack s) {
        NBTTagCompound t = tag(s);
        return t != null && (t.getBoolean(BROKEN) || t.getInteger(DAMAGE) > 0);
    }

    public static boolean repairOnce(ItemStack s) {
        if (!needsRepair(s)) return false;
        NBTTagCompound t = tag(s);
        int max = maxUses(s);
        int back = (int) Math.max(1, Math.round(max * ForgedConfig.repairShare));
        t.setInteger(DAMAGE, Math.max(0, Math.min(max - 1, t.getInteger(DAMAGE)) - back));
        t.setBoolean(BROKEN, false);
        return true;
    }

    /** A piece of plain parts of the given metals, for the creative tab, NEI and tests; null if they make none. */
    public static ItemStack sample(int piece, String face, String other) {
        ItemStack f = ToolParts.make(faceKind(piece), face);
        if (isArmourPiece(piece))
            return armour(f, ItemLining.of(ItemLining.WOOL), ToolParts.make(ToolParts.FITTINGS, other));
        if (piece == SHIELD)
            return shield(f, ToolParts.make(ToolParts.BINDING, other), ToolParts.make(ToolParts.HANDLE, other));
        ItemStack bow = bow(
            ToolParts.make(ToolParts.LIMBS, face),
            ToolParts.make(ToolParts.HANDLE, other),
            new ItemStack(net.minecraft.init.Items.string));
        if (piece == BOW || bow == null) return bow;
        ItemStack[] c = crossbow(bow, ToolParts.make(ToolParts.HANDLE, other), ToolParts.make(ToolParts.SPRING, other));
        return c == null ? null : c[0];
    }
}
