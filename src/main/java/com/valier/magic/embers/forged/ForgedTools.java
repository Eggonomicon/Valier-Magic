package com.valier.magic.embers.forged;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.oredict.OreDictionary;

/**
 * Forged tools' own NBT and what happens to them: assembling from parts, swapping a part, wear, breaking and repair.
 *
 * <pre>
 * NBT "ValierMagic.Tool" { Parts: [ {Kind, Material, Traits, Grade?, Worn?} x 3, or x 4 with an ember core ], Broken,
 *                         Damage }
 * </pre>
 *
 * Damage counts uses (a block 1, a hit 2; the sword the other way round, as vanilla). At the last use the tool is
 * Broken: it stops working (hand speed, no harvest level, no damage bonus, its sockets and traits rest) but keeps its
 * parts and sockets until the Dawnstone Anvil repairs it with plates or ingots of its head's material. Sockets stay
 * under {@code ValierMagic.Sockets} as on any host.
 */
public final class ForgedTools {

    private ForgedTools() {}

    public static final String TAG = "ValierMagic.Tool", PARTS = "Parts", BROKEN = "Broken", DAMAGE = "Damage",
        /** Wear owed below one use, carried between uses (Reinforced tools). */
        WEAR = "Wear",
        /** The tool's Reinforced level, 0 to {@link #MAX_REINFORCED} (an int in the tool's tag). */
        REINFORCED = "Reinforced",
        /** Unbreakable (a boolean in the tool's tag): Valier Sorcery's UV step on a Reinforced III tool. */
        ETERNAL = "Eternal";
    /** Reinforced I-III: each cuts the tool's wear by {@code reinforcedCut} (a quarter). */
    public static final int MAX_REINFORCED = 3;

    /**
     * The tool items by kind (0 pickaxe, 1 axe, 2 shovel, 3 sword: set in preInit by the forged age; 4 hammer, 5
     * excavator: by the LuV age, null while it isn't in the build).
     */
    public static final Item[] TOOLS = new Item[8];

    /** The tool kind a head kind makes (pickaxe ... sword the same; hammer head 4, excavator head 5), or -1. */
    public static int toolKind(int headKind) {
        if (headKind >= ToolParts.HEAD_PICKAXE && headKind <= ToolParts.HEAD_SWORD) return headKind;
        if (headKind == ToolParts.HEAD_HAMMER) return 4;
        if (headKind == ToolParts.HEAD_EXCAVATOR) return 5;
        if (headKind == ToolParts.HEAD_FELLING) return 6; // 1.7: Forgecraft
        if (headKind == ToolParts.HEAD_SCYTHE) return 7;
        return -1;
    }

    /** The head kind a tool kind takes (the reverse of {@link #toolKind}), or -1. */
    public static int headKind(int toolKind) {
        if (toolKind >= 0 && toolKind <= 3) return toolKind;
        if (toolKind == 4) return ToolParts.HEAD_HAMMER;
        if (toolKind == 5) return ToolParts.HEAD_EXCAVATOR;
        if (toolKind == 6) return ToolParts.HEAD_FELLING;
        if (toolKind == 7) return ToolParts.HEAD_SCYTHE;
        return -1;
    }

    public static boolean isTool(ItemStack s) {
        return s != null && s.getItem() instanceof ItemForgedTool;
    }

    /** The tool's kind (0 pickaxe, 1 axe, 2 shovel, 3 sword, 4 hammer, 5 excavator), or -1. */
    public static int kind(ItemStack s) {
        return isTool(s) ? ((ItemForgedTool) s.getItem()).kind : -1;
    }

    public static NBTTagCompound tag(ItemStack s) {
        if (!isTool(s) || !s.hasTagCompound()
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

    /** The tool's numbers, or null for a tool without a valid head. */
    public static ToolStats stats(ItemStack s) {
        NBTTagList p = parts(s);
        return p == null ? null : ToolStats.of(kind(s), p);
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
        ToolStats st = stats(s);
        return st == null ? 1 : st.maxUses;
    }

    // ---- assembling

    /**
     * A new tool from a head, a binding and a handle (our parts, or a GT ring and rod), or null if they don't make one.
     * The parts keep their traits and folds; a worn part starts the tool that worn.
     */
    public static ItemStack assemble(ItemStack head, ItemStack binding, ItemStack handle) {
        int k = ToolParts.kind(head);
        if (!ToolParts.isHead(k) || !ToolParts.isPartItem(head)
            || ToolParts.kind(binding) != ToolParts.BINDING
            || ToolParts.kind(handle) != ToolParts.HANDLE) return null;
        NBTTagList parts = new NBTTagList();
        double worn = 0;
        for (ItemStack p : new ItemStack[] { head, binding, handle }) {
            NBTTagCompound e = ToolParts.toolEntry(p);
            if (e == null) return null;
            worn = Math.max(worn, e.getDouble(ToolParts.WORN));
            e.removeTag(ToolParts.WORN);
            parts.appendTag(e);
        }
        int tk = toolKind(k);
        if (tk < 0 || TOOLS[tk] == null) return null; // that tool's age isn't in this build
        ItemStack tool = new ItemStack(TOOLS[tk]);
        NBTTagCompound t = new NBTTagCompound();
        t.setTag(PARTS, parts);
        t.setBoolean(BROKEN, false);
        t.setInteger(DAMAGE, 0);
        NBTTagCompound root = new NBTTagCompound();
        root.setTag(TAG, t);
        tool.setTagCompound(root);
        ToolStats st = stats(tool);
        if (st == null) return null;
        t.setInteger(DAMAGE, (int) Math.min(st.maxUses - 1, Math.round(worn * st.maxUses)));
        return tool;
    }

    /** A tool of the given materials (plain parts), or null; {@code kind} is the head kind. */
    public static ItemStack make(int kind, String head, String binding, String handle) {
        return assemble(
            ToolParts.make(kind, head),
            ToolParts.make(ToolParts.BINDING, binding),
            ToolParts.make(ToolParts.HANDLE, handle));
    }

    /** The tool's part of a kind (a head for any head kind) as a part item, without wear; null if none. */
    public static ItemStack part(ItemStack tool, int kind) {
        NBTTagList parts = parts(tool);
        if (parts == null) return null;
        for (int i = 0; i < parts.tagCount(); i++) {
            NBTTagCompound e = parts.getCompoundTagAt(i);
            int k = e.getInteger(ToolParts.KIND);
            if (k == kind || ToolParts.isHead(k) && ToolParts.isHead(kind)) return ToolParts.fromEntry(e);
        }
        return null;
    }

    /**
     * Can {@code part} replace one of this tool's parts (a head of the tool's kind, a binding, a handle or an ember
     * core)? An ember core also goes into a tool that has none ({@link #swap} then returns null: nothing comes back).
     */
    public static boolean canSwap(ItemStack tool, ItemStack part) {
        int k = ToolParts.kind(part), tk = kind(tool);
        if (tk < 0 || k < 0 || tag(tool) == null) return false;
        if (ToolParts.isHead(k)) return k == headKind(tk) && ToolParts.isPartItem(part);
        // 1.7: only a tool's own kinds (Forgecraft's platings, fittings and springs are other pieces' parts)
        return k == ToolParts.BINDING || k == ToolParts.HANDLE || k == ToolParts.CORE || ToolParts.isCore(k);
    }

    /**
     * Puts {@code newPart} (one of it) in place of the tool's part of that kind, in place, and returns the old part,
     * worn by the share of uses the tool has spent (at least {@code wornMin}). The tool keeps the share of uses it had
     * spent and stays broken if it was. Null if the part doesn't fit this tool.
     */
    public static ItemStack swap(ItemStack tool, ItemStack newPart) {
        if (!canSwap(tool, newPart)) return null;
        int k = ToolParts.kind(newPart);
        NBTTagCompound t = tag(tool);
        double spent = damage(tool) / (double) Math.max(1, maxUses(tool));
        NBTTagCompound entry = ToolParts.toolEntry(newPart);
        if (entry == null) return null;
        double wornIn = entry.getDouble(ToolParts.WORN);
        entry.removeTag(ToolParts.WORN);
        NBTTagList old = t.getTagList(PARTS, 10);
        NBTTagList parts = new NBTTagList();
        ItemStack out = null;
        for (int i = 0; i < old.tagCount(); i++) {
            NBTTagCompound e = old.getCompoundTagAt(i);
            int ek = e.getInteger(ToolParts.KIND);
            if (out == null && (ek == k || ToolParts.isHead(ek) && ToolParts.isHead(k))) {
                out = ToolParts.fromEntry(e);
                out.getTagCompound()
                    .setDouble(ToolParts.WORN, Math.min(1.0, Math.max(spent, ForgedConfig.wornMin)));
                parts.appendTag(entry);
            } else parts.appendTag(e.copy());
        }
        if (out == null) parts.appendTag(entry); // the tool lacked that part
        t.setTag(PARTS, parts); // a new list: the stats are worked out again
        int max = maxUses(tool);
        boolean broken = t.getBoolean(BROKEN);
        double nowSpent = Math.max(spent, wornIn);
        t.setInteger(DAMAGE, broken ? max : (int) Math.min(max - 1, Math.round(nowSpent * max)));
        return out;
    }

    // ---- wear, breaking, repair

    // ---- reinforcement and Eternal: the forged tools' answer to Tinkers' Reinforced, on the whole tool

    /**
     * The tool's Reinforced level, 0 to {@link #MAX_REINFORCED} (woven in at the Dawnstone Anvil with Reinforcing Mesh
     * I-III, MV/HV/EV). It lives on the tool, so it stays through every part swap.
     */
    public static int reinforcement(ItemStack tool) {
        NBTTagCompound t = tag(tool);
        return t == null ? 0 : Math.max(0, Math.min(MAX_REINFORCED, t.getInteger(REINFORCED)));
    }

    /** Eternal (Valier Sorcery's UV step): the tool never wears or breaks, whatever parts it gets later. */
    public static boolean isUnbreakable(ItemStack tool) {
        NBTTagCompound t = tag(tool);
        return t != null && t.getBoolean(ETERNAL);
    }

    /**
     * A copy of the tool (one of it) one Reinforced level up, at {@code level}; null unless it is a forged tool and
     * {@code level} is its next level (1 to {@link #MAX_REINFORCED}).
     */
    public static ItemStack withReinforcement(ItemStack tool, int level) {
        if (!isTool(tool) || tag(tool) == null
            || level < 1
            || level > MAX_REINFORCED
            || level != reinforcement(tool) + 1) return null;
        ItemStack out = tool.copy();
        out.stackSize = 1;
        tag(out).setInteger(REINFORCED, level);
        return out;
    }

    /**
     * A copy of the tool (one of it) made Eternal: unbreakable from now on, worn and broken no more. Null unless it is
     * a
     * forged tool at Reinforced III and not Eternal already. Valier Sorcery's UV step calls it.
     */
    public static ItemStack withEternal(ItemStack tool) {
        if (!isTool(tool) || tag(tool) == null || reinforcement(tool) != MAX_REINFORCED || isUnbreakable(tool))
            return null;
        ItemStack out = tool.copy();
        out.stackSize = 1;
        NBTTagCompound t = tag(out);
        t.setBoolean(ETERNAL, true);
        t.setInteger(DAMAGE, 0);
        t.setBoolean(BROKEN, false);
        t.removeTag(WEAR);
        return out;
    }

    /** The share of wear a tool at this Reinforced level takes: 1, 0.75, 0.5, 0.25. */
    public static double wearFactor(int reinforcement) {
        return Math.max(0, 1 - ForgedConfig.reinforcedCut * Math.max(0, Math.min(MAX_REINFORCED, reinforcement)));
    }

    /**
     * A trait that saves wear (UIV's timeless): the share (0 to 1) of the uses the tool would spend that it doesn't.
     * The shares of several such traits multiply what is left; the trait caps its own share.
     */
    public interface WearSaver {

        /** The share of uses saved at this trait power (0 to 1). */
        double wearSaved(ItemStack tool, double power);
    }

    /** The share of uses the tool's traits save (0 with no {@link WearSaver}). */
    public static double wearSaved(ItemStack tool) {
        ToolStats st = stats(tool);
        if (st == null) return 0;
        double keep = 1;
        for (ToolStats.Active a : st.actives)
            if (a.effect instanceof WearSaver ws) keep *= 1 - Math.max(0, Math.min(1, ws.wearSaved(tool, a.power)));
        keep *= 1 - com.valier.magic.forgecraft.Mastery.wearSaved(tool); // 1.7: the Steady mark
        return 1 - keep;
    }

    /**
     * Spends {@code n} uses; at the last one the tool breaks (it isn't destroyed). Creative players spend nothing, an
     * Eternal tool nothing ever. A Reinforced tool spends {@link #wearFactor} of each use and traits that save wear
     * ({@link WearSaver}, UIV's timeless) take their share off what is left, counted exactly: the part of a use it
     * owes carries over to the next.
     */
    public static void use(ItemStack tool, int n, EntityLivingBase user) {
        NBTTagCompound t = tag(tool);
        if (t == null || n <= 0 || t.getBoolean(BROKEN)) return;
        if (user != null && user.worldObj != null && user.worldObj.isRemote) return; // the server's count is synced
        if (user instanceof EntityPlayer p && p.capabilities.isCreativeMode) return;
        if (t.getBoolean(ETERNAL)) return; // unbreakable
        double factor = wearFactor(reinforcement(tool)) * (1 - wearSaved(tool));
        if (factor < 1) {
            double owed = t.getDouble(WEAR) + n * factor;
            int whole = (int) Math.floor(owed + 1e-9);
            t.setDouble(WEAR, Math.max(0, owed - whole));
            if (whole <= 0) return;
            n = whole;
        }
        int max = maxUses(tool);
        int d = Math.min(max, t.getInteger(DAMAGE) + n);
        t.setInteger(DAMAGE, d);
        if (d >= max) {
            t.setBoolean(BROKEN, true);
            if (user != null) user.worldObj.playSoundAtEntity(user, "random.break", 0.8f, 0.8f);
        }
    }

    // ---- the ember core (ZPM on): the fourth part

    /** The tool's ember core as an item, or null if it has none. */
    public static ItemStack core(ItemStack tool) {
        return part(tool, ToolParts.CORE);
    }

    /**
     * Adds a trait to the tool's ember core in place, or raises it (the Ember Infusion Matrix works on cored tools);
     * false if the tool has no core or the core can't take it ({@link ToolTraits#with}). A new parts list, so the
     * stats are worked out again.
     */
    public static boolean addCoreTrait(ItemStack tool, String id, int level) {
        NBTTagCompound t = tag(tool);
        if (t == null) return false;
        NBTTagList old = t.getTagList(PARTS, 10);
        NBTTagList parts = new NBTTagList();
        boolean done = false;
        for (int i = 0; i < old.tagCount(); i++) {
            NBTTagCompound e = old.getCompoundTagAt(i);
            if (!done && e.getInteger(ToolParts.KIND) == ToolParts.CORE) {
                ItemStack c = ToolTraits.with(ToolParts.fromEntry(e), id, level);
                NBTTagCompound ne = c == null ? null : ToolParts.toolEntry(c);
                if (ne == null) return false;
                parts.appendTag(ne);
                done = true;
            } else parts.appendTag(e.copy());
        }
        if (done) t.setTag(PARTS, parts);
        return done;
    }

    /** Plates and ingots of the head's material repair the tool. */
    public static boolean isRepairMaterial(ItemStack tool, ItemStack s) {
        ToolStats st = stats(tool);
        if (st == null || s == null || s.getItem() == null) return false;
        String plate = "plate" + st.head, ingot = "ingot" + st.head;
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

    public static boolean needsRepair(ItemStack tool) {
        NBTTagCompound t = tag(tool);
        return t != null && (t.getBoolean(BROKEN) || t.getInteger(DAMAGE) > 0);
    }

    /** One plate or ingot's worth of repair ({@code repairShare} of the uses); mends a broken tool. */
    public static boolean repairOnce(ItemStack tool) {
        if (!needsRepair(tool)) return false;
        NBTTagCompound t = tag(tool);
        int max = maxUses(tool);
        int back = (int) Math.max(1, Math.round(max * ForgedConfig.repairShare));
        t.setInteger(DAMAGE, Math.max(0, Math.min(max - 1, t.getInteger(DAMAGE)) - back));
        t.setBoolean(BROKEN, false);
        return true;
    }
}
