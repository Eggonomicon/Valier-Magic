package com.valier.magic.forgecraft;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;

import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolStats;

/** Read-only power gate. A cut always keeps its appearance, even when its powers are dormant. */
public final class RegaliaEligibility {

    private RegaliaEligibility() {}

    /** Vanilla inventory order is boots, legs, chest, helmet. Forgecraft stores the reverse. */
    public static int armour(ItemStack stack, int vanillaInventoryIndex) {
        if (stack == null || stack.stackSize != 1 || vanillaInventoryIndex < 0 || vanillaInventoryIndex > 3) return -1;
        int piece = ForgedGear.BOOTS - vanillaInventoryIndex;
        if (stack.getItem() != ForgedGear.ITEMS[piece] || ForgedGear.piece(stack) != piece) return -1;
        int age = Regalia.age(stack);
        if (age < 0) return -1;
        NBTTagCompound tag = ForgedGear.tag(stack);
        if (!intact(tag, ForgedGear.BROKEN, ForgedGear.DAMAGE) || !tag.hasKey(ForgedGear.LINING, 3)) return -1;
        int lining = ForgedGear.lining(stack);
        if (lining < 0 || lining >= ItemLining.TYPES) return -1;
        String face = primary(ForgedGear.parts(stack), ForgedGear.faceKind(piece), false, piece == ForgedGear.CHEST);
        if (face == null || tier(face, false) < age) return -1;
        PieceStats stats = ForgedGear.stats(stack);
        return stats != null && stats.piece == piece && face.equals(stats.face) && ForgedGear.damage(stack) < stats.maxUses
            ? age : -1;
    }

    /** A pick, axe or sword must actually carry the head for that tool. */
    public static int tool(ItemStack stack, int kind) {
        if (stack == null || stack.stackSize != 1 || !Regalia.supports(kind)
            || stack.getItem() != ForgedTools.TOOLS[kind] || ForgedTools.kind(stack) != kind) return -1;
        int age = Regalia.age(stack);
        if (age < 0 || !intact(ForgedTools.tag(stack), ForgedTools.BROKEN, ForgedTools.DAMAGE)) return -1;
        String head = primary(ForgedTools.parts(stack), ForgedTools.headKind(kind), true, true);
        if (head == null || tier(head, true) < age) return -1;
        ToolStats stats = ForgedTools.stats(stack);
        return stats != null && stats.kind == kind && head.equals(stats.head) && ForgedTools.damage(stack) < stats.maxUses
            ? age : -1;
    }

    private static boolean intact(NBTTagCompound tag, String broken, String damage) {
        return tag != null && tag.hasKey(ForgedGear.CUT, 3) && tag.hasKey(broken, 1) && !tag.getBoolean(broken)
            && tag.hasKey(damage, 3) && tag.getInteger(damage) >= 0;
    }

    // Reject incomplete, duplicate or off-slot assemblies. The native stats alone tolerate missing secondary
    // parts and accept the last of multiple heads. Only the primary material can unlock a power.
    private static String primary(NBTTagList parts, int faceKind, boolean tool, boolean cores) {
        int second = tool ? ToolParts.BINDING : ToolParts.FITTINGS;
        int count = tool ? 3 : 2;
        // One ember core and the registered later cores. No unbounded walk of a malformed list.
        if (parts == null || parts.tagCount() < count || parts.tagCount() > count + (cores ? 14 : 0)) return null;
        String material = null;
        boolean hasSecond = false, hasHandle = false;
        for (int i = 0; i < parts.tagCount(); i++) {
            NBTTagCompound entry = parts.getCompoundTagAt(i);
            if (!entry.hasKey(ToolParts.KIND, 3) || !entry.hasKey(ToolParts.MATERIAL, 8)) return null;
            int kind = entry.getInteger(ToolParts.KIND);
            String name = entry.getString(ToolParts.MATERIAL);
            if (!ForgedMaterials.known(name)) return null;
            if (kind == faceKind) {
                if (material != null) return null;
                material = name;
            } else if (kind == second) {
                if (hasSecond) return null;
                hasSecond = true;
            } else if (tool && kind == ToolParts.HANDLE) {
                if (hasHandle) return null;
                hasHandle = true;
            } else {
                if (!cores || (kind != ToolParts.CORE && !ToolParts.isCore(kind))) return null;
                for (int j = 0; j < i; j++) {
                    if (parts.getCompoundTagAt(j).getInteger(ToolParts.KIND) == kind) return null;
                }
            }
        }
        return hasSecond && (!tool || hasHandle) ? material : null;
    }

    private static int tier(String metal, boolean tool) {
        // GT registers MagMatter as Magmatter in the ore dictionary. Workings.workingPlate uses that spelling.
        if ("Magmatter".equals(metal)) return ForgeAges.UXV;
        // Starmetal heads are assembled at MV. Forgecraft platings use the HV Working.
        if (tool && "Starmetal".equals(metal)) return ForgedMaterials.assembledTier(metal);
        return ForgeAges.age(metal); // cast metals (including Dawnstone) precede the later Working aliases
    }
}
