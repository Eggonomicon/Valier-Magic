package com.valier.magic.forgecraft;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;

import com.valier.magic.codex.Codex;
import com.valier.magic.confluence.gear.ItemConfluencePlate;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ItemReinforcingMesh;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.hybrid.TileDawnstoneAnvil;

/**
 * Forgecraft at the Dawnstone Anvil, struck with the Tinker's Hammer (tried after the forged tools' own work):
 * <ul>
 * <li><b>Assembling:</b> the face on the anvil and its two other parts beside it — an armour plating with a lining
 * and fittings (a GT screw); a shield plate with a rim (a GT ring) and a grip (a GT rod); bow limbs with a grip and a
 * string (string or a GT fine wire); a forged bow with a stock (a GT rod) and a GT spring makes a crossbow, its grip
 * coming back.</li>
 * <li><b>Swapping:</b> a piece and a new part, lining, string or better brace: it goes in, the old one comes back.</li>
 * <li><b>Braces:</b> a forged armour piece or a Confluence Plate piece takes a brace for its full figure from HV.</li>
 * <li><b>Repair</b> with plates of the face's metal, and <b>Reinforcing</b> with the next Reinforcing Mesh, as
 * tools.</li>
 * <li><b>Mastery:</b> a forged tool or piece with a level to spend, alone on the anvil: a sneak-strike shows the next
 * mark it offers, a plain strike takes the one shown.</li>
 * </ul>
 */
final class ForgeAnvil implements TileDawnstoneAnvil.Extension {

    static final int HOST = TileDawnstoneAnvil.HOST, MATERIAL = TileDawnstoneAnvil.MATERIAL,
        EXTRA = TileDawnstoneAnvil.EXTRA;

    /** Self-tests: work done. */
    static int assembled, swapped, braced, repaired, reinforced, marked, cuts, dyed, layered;

    /**
     * 1.7.1, layering: the metal of a plate that may be folded into this face part (a tool head, armour plating, shield
     * plate or limbs), or null: another metal with tool numbers, of the part's age or earlier, onto a part with no
     * layer
     * yet (nor one waiting).
     */
    public static String layerMetal(ItemStack part, ItemStack plate) {
        if (part == null || plate == null || !ToolParts.isPartItem(part) || !ToolParts.isFace(ToolParts.kind(part)))
            return null;
        if (ToolParts.layer(part) != null || ToolParts.layerPending(part) != null) return null;
        String own = ToolParts.material(part);
        int ownAge = ForgeAges.age(own);
        if (own == null || ownAge < 0) return null;
        int[] ids;
        try {
            ids = net.minecraftforge.oredict.OreDictionary.getOreIDs(plate);
        } catch (RuntimeException e) {
            return null;
        }
        for (int id : ids) {
            String n = net.minecraftforge.oredict.OreDictionary.getOreName(id);
            if (!n.startsWith("plate") || n.length() <= 5) continue;
            String m = n.substring(5);
            if (m.equals(own) || !com.valier.magic.embers.forged.ForgedMaterials.known(m)) continue;
            int a = ForgeAges.age(m);
            if (a >= 0 && a <= ownAge) return m;
        }
        return null;
    }

    /** The ore names of the 16 dyes, in vanilla's dye order (black ... white). */
    static final String[] DYES = { "dyeBlack", "dyeRed", "dyeGreen", "dyeBrown", "dyeBlue", "dyePurple", "dyeCyan",
        "dyeLightGray", "dyeGray", "dyePink", "dyeLime", "dyeYellow", "dyeLightBlue", "dyeMagenta", "dyeOrange",
        "dyeWhite" };

    /** A dye's cloth colour (vanilla's dye colours), or -1 if the stack isn't a dye. */
    static int dyeColour(ItemStack s) {
        if (s == null || s.getItem() == null) return -1;
        int[] ids;
        try {
            ids = net.minecraftforge.oredict.OreDictionary.getOreIDs(s);
        } catch (RuntimeException e) {
            return -1;
        }
        for (int id : ids) {
            String n = net.minecraftforge.oredict.OreDictionary.getOreName(id);
            for (int i = 0; i < DYES.length; i++)
                if (DYES[i].equals(n)) return net.minecraft.item.ItemDye.field_150922_c[i];
        }
        return -1;
    }

    /** A face part that starts a piece on the anvil. */
    static boolean isFace(ItemStack s) {
        int k = ToolParts.kind(s);
        return ToolParts.isPartItem(s)
            && (ToolParts.isPlating(k) || k == ToolParts.SHIELD_PLATE || k == ToolParts.LIMBS);
    }

    /** What may lie beside a face or a bow. */
    static boolean isSideItem(ItemStack s) {
        int k = ToolParts.kind(s);
        return k == ToolParts.FITTINGS || k == ToolParts.BINDING
            || k == ToolParts.HANDLE
            || k == ToolParts.SPRING
            || ItemLining.type(s) >= 0
            || ForgedGear.stringOf(s) != null;
    }

    @Override
    public boolean accepts(TileDawnstoneAnvil anvil, int slot, ItemStack s) {
        ItemStack host = anvil.getStackInSlot(HOST);
        if (slot == HOST) return isFace(s);
        if (slot == EXTRA) return isSideItem(s);
        if (slot != MATERIAL) return false;
        if (isSideItem(s)) return true;
        if (layerMetal(host, s) != null) return true; // 1.7.1: a second metal's plate onto a face part
        if (ForgedGear.isPiece(host)) return ForgedGear.canSwap(host, s) || ForgedGear.isRepairMaterial(host, s)
            || ItemReinforcingMesh.level(s) > 0
            || ForgedGear.isArmour(host) && (ItemArmourCut.cut(s) >= 0 || dyeColour(s) >= 0);
        return host != null && host.getItem() instanceof ItemConfluencePlate && ItemBrace.tier(s) > 0;
    }

    /** The two side slots' items as {a, b} for a check by kind, either way round. */
    private static ItemStack[] sides(TileDawnstoneAnvil a) {
        return new ItemStack[] { a.getStackInSlot(MATERIAL), a.getStackInSlot(EXTRA) };
    }

    /** {piece, side slot used for the first input, side slot for the second, came back (or null)}, or null. */
    private static Object[] assembly(TileDawnstoneAnvil anvil) {
        ItemStack host = anvil.getStackInSlot(HOST);
        ItemStack[] s = sides(anvil);
        for (int swap = 0; swap < 2; swap++) {
            ItemStack x = s[swap], y = s[1 - swap];
            int xs = swap == 0 ? MATERIAL : EXTRA, ys = swap == 0 ? EXTRA : MATERIAL;
            if (x == null || y == null) continue;
            if (isFace(host)) {
                int k = ToolParts.kind(host);
                ItemStack out = null;
                if (ToolParts.isPlating(k)) out = ForgedGear.armour(host, x, y);
                else if (k == ToolParts.SHIELD_PLATE) out = ForgedGear.shield(host, x, y);
                else if (k == ToolParts.LIMBS) out = ForgedGear.bow(host, x, y);
                if (out != null) return new Object[] { out, xs, ys, null };
            } else if (ForgedGear.piece(host) == ForgedGear.BOW) {
                ItemStack[] c = ForgedGear.crossbow(host, x, y);
                if (c != null) return new Object[] { c[0], xs, ys, c[1] };
            }
        }
        return null;
    }

    @Override
    public boolean strike(TileDawnstoneAnvil anvil, EntityPlayer striker) {
        ItemStack host = anvil.getStackInSlot(HOST), mat = anvil.getStackInSlot(MATERIAL),
            extra = anvil.getStackInSlot(EXTRA);
        if (host == null) return false;
        EntityPlayer owner = striker != null ? striker : anvil.ownerOnline();
        // 1.7.1, layering: a plate of a second metal beaten onto a face part; its next Starforge fold takes it in
        String layer = layerMetal(host, mat);
        if (layer != null && extra == null) {
            ItemStack part = host.copy();
            part.stackSize = 1;
            part.getTagCompound()
                .setString(ToolParts.LAYER_PENDING, layer);
            anvil.decrStackSize(MATERIAL, 1);
            ItemStack spare = host.stackSize > 1 ? host.copy() : null;
            anvil.setInventorySlotContents(HOST, part);
            if (spare != null) {
                spare.stackSize--;
                giveBack(anvil, striker, spare);
            }
            layered++;
            if (owner != null) Codex.event(owner, "forge.layer");
            return true;
        }
        // assembling (and a bow into a crossbow)
        if (isFace(host) || ForgedGear.piece(host) == ForgedGear.BOW && mat != null && extra != null) {
            Object[] a = assembly(anvil);
            if (a != null) {
                anvil.decrStackSize((Integer) a[1], 1);
                anvil.decrStackSize((Integer) a[2], 1);
                ItemStack spare = host.stackSize > 1 ? host.copy() : null;
                anvil.setInventorySlotContents(HOST, (ItemStack) a[0]);
                if (spare != null) {
                    spare.stackSize--;
                    giveBack(anvil, striker, spare);
                }
                if (a[3] != null) giveBack(anvil, striker, (ItemStack) a[3]);
                assembled++;
                if (owner != null)
                    Codex.event(owner, "forge.made." + ForgedGear.NAMES[ForgedGear.piece((ItemStack) a[0])]);
                return true;
            }
            if (isFace(host)) return false;
        }
        // a brace into a Confluence Plate piece
        if (host.getItem() instanceof ItemConfluencePlate && ItemBrace.tier(mat) > 0) {
            int t = ItemBrace.tier(mat), had = ForgeArmourHooks.plateBrace(host);
            if (t <= had) return false;
            ForgeArmourHooks.setPlateBrace(host, t);
            anvil.decrStackSize(MATERIAL, 1);
            if (had > 0) giveBack(anvil, striker, ItemBrace.of(had));
            anvil.setInventorySlotContents(HOST, host);
            braced++;
            return true;
        }
        // 1.7.1: the look of armour, a cut (the pattern stays) or a dye on the cloth (used up)
        if (ForgedGear.isArmour(host) && mat != null) {
            int cut = ItemArmourCut.cut(mat);
            if (cut >= 0) {
                if (ForgedGear.cut(host) == cut) return false;
                ForgedGear.setCut(host, cut);
                anvil.setInventorySlotContents(HOST, host);
                cuts++;
                if (owner != null) Codex.event(owner, "forge.cut");
                return true;
            }
            int dye = dyeColour(mat);
            if (dye >= 0) {
                if (ForgedGear.clothColour(host) == dye) return false;
                ForgedGear.setCloth(host, dye);
                anvil.decrStackSize(MATERIAL, 1);
                anvil.setInventorySlotContents(HOST, host);
                dyed++;
                return true;
            }
        }
        if (ForgedGear.isPiece(host) && mat != null) {
            if (ForgedGear.canSwap(host, mat)) {
                boolean brace = ItemBrace.tier(mat) > 0;
                ItemStack old = ForgedGear.swap(host, mat);
                anvil.decrStackSize(MATERIAL, 1);
                if (old != null) giveBack(anvil, striker, old);
                anvil.setInventorySlotContents(HOST, host);
                if (brace) {
                    braced++;
                    if (owner != null) Codex.event(owner, "forge.braced");
                } else swapped++;
                return true;
            }
            int mesh = ItemReinforcingMesh.level(mat);
            if (mesh > 0) {
                ItemStack up = ForgedGear.withReinforcement(host, mesh);
                if (up == null) return false;
                anvil.decrStackSize(MATERIAL, 1);
                anvil.setInventorySlotContents(HOST, up);
                reinforced++;
                if (owner != null) Codex.event(owner, "embers.tool.reinforced");
                return true;
            }
            if (ForgedGear.isRepairMaterial(host, mat) && ForgedGear.repairOnce(host)) {
                anvil.decrStackSize(MATERIAL, 1);
                anvil.setInventorySlotContents(HOST, host);
                repaired++;
                return true;
            }
            return false;
        }
        // mastery: a tool or piece alone on the anvil, with a level to spend
        if (mat == null && extra == null
            && (ForgedTools.isTool(host) || ForgedGear.isPiece(host))
            && Mastery.pending(host) > 0) {
            boolean sneak = striker != null && striker.isSneaking();
            String m = sneak ? Mastery.cycle(host) : Mastery.take(host);
            if (m == null) return false;
            anvil.setInventorySlotContents(HOST, host);
            if (striker != null) striker.addChatMessage(
                new ChatComponentTranslation(
                    sneak ? "valiermagic.forge.mastery.offer" : "valiermagic.forge.mastery.taken",
                    new ChatComponentTranslation("valiermagic.forge.mark." + m)));
            if (!sneak) {
                marked++;
                if (owner != null) Codex.event(owner, "forge.marked");
            }
            return true;
        }
        return false;
    }

    /** What came back: to the striker, else into a free side slot, else on top of the anvil. */
    static void giveBack(TileDawnstoneAnvil anvil, EntityPlayer striker, ItemStack old) {
        if (striker != null && striker.inventory.addItemStackToInventory(old)) {
            striker.inventoryContainer.detectAndSendChanges();
            return;
        }
        if (anvil.getStackInSlot(EXTRA) == null) {
            anvil.setInventorySlotContents(EXTRA, old);
            return;
        }
        if (anvil.getStackInSlot(MATERIAL) == null) {
            anvil.setInventorySlotContents(MATERIAL, old);
            return;
        }
        EntityItem e = new EntityItem(
            anvil.getWorldObj(),
            anvil.xCoord + 0.5,
            anvil.yCoord + 1.2,
            anvil.zCoord + 0.5,
            old);
        e.motionX = e.motionY = e.motionZ = 0;
        anvil.getWorldObj()
            .spawnEntityInWorld(e);
    }

    @Override
    public String hint(TileDawnstoneAnvil anvil) {
        ItemStack host = anvil.getStackInSlot(HOST), mat = anvil.getStackInSlot(MATERIAL),
            extra = anvil.getStackInSlot(EXTRA);
        if (host == null) return null;
        if (layerMetal(host, mat) != null && extra == null) return "forge_layer";
        if (isFace(host)) return assembly(anvil) != null ? "forge_assemble" : "forge_parts";
        if (host.getItem() instanceof ItemConfluencePlate && ItemBrace.tier(mat) > 0) return "forge_brace";
        if (ForgedGear.isPiece(host)) {
            if (ForgedGear.piece(host) == ForgedGear.BOW && mat != null && extra != null && assembly(anvil) != null)
                return "forge_crossbow";
            if (ForgedGear.isArmour(host) && ItemArmourCut.cut(mat) >= 0) return "forge_cut";
            if (ForgedGear.isArmour(host) && dyeColour(mat) >= 0) return "forge_dye";
            if (mat != null && ForgedGear.canSwap(host, mat)) return ItemBrace.tier(mat) > 0 ? "forge_brace" : "swap";
            if (mat != null && ForgedGear.isRepairMaterial(host, mat))
                return ForgedGear.needsRepair(host) ? "repair" : "repaired";
            int mesh = ItemReinforcingMesh.level(mat);
            if (mesh > 0) {
                int r = ForgedGear.reinforcement(host);
                if (r >= ForgedTools.MAX_REINFORCED) return "reinforced_max";
                return mesh == r + 1 ? "reinforce" : "reinforce_level";
            }
        }
        if (mat == null && extra == null
            && (ForgedTools.isTool(host) || ForgedGear.isPiece(host))
            && Mastery.pending(host) > 0) return "forge_mark";
        if (mat == null && ForgedGear.isPiece(host) && ForgedGear.isBroken(host)) return "broken";
        return null;
    }

    static String colour(String s) {
        return EnumChatFormatting.LIGHT_PURPLE + s;
    }
}
