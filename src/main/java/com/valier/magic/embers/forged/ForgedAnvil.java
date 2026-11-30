package com.valier.magic.embers.forged;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import com.valier.magic.codex.Codex;
import com.valier.magic.embers.hybrid.TileDawnstoneAnvil;

/**
 * Forged tools at the Dawnstone Anvil, struck with the Tinker's Hammer:
 * <ul>
 * <li><b>Assembling:</b> a head on the anvil (the host slot), a binding and a handle beside it (our parts, or a GT ring
 * and rod): one strike makes the tool. The first tool a player assembles fires {@code embers.tool.made}.</li>
 * <li><b>Swapping:</b> a forged tool and a new part (a head of the tool's kind, a binding, a handle or an ember core):
 * the part goes in and the old one comes back worn (to the striker, else beside the tool, else on top of the anvil).
 * The tool keeps its sockets, its spent share of uses and its broken state. An ember core also goes into a tool
 * without one; then nothing comes back.</li>
 * <li><b>Repair:</b> a forged tool and plates or ingots of its head's material: each strike uses one and gives back a
 * quarter of its uses; a broken tool works again.</li>
 * <li><b>Reinforcing:</b> a forged tool and the Reinforcing Mesh of its next level (I, II, III, made at MV, HV and EV):
 * one strike weaves it in and the tool's wear drops by a quarter more. It lives on the tool, through any part swap.
 * Fires {@code embers.tool.reinforced}.</li>
 * </ul>
 * The anvil's own work (an Ancient Motive Core lets the tool take heat, Ember Crystals temper it) works on forged
 * tools as on any host.
 */
final class ForgedAnvil implements TileDawnstoneAnvil.Extension {

    static final int HOST = TileDawnstoneAnvil.HOST, MATERIAL = TileDawnstoneAnvil.MATERIAL,
        EXTRA = TileDawnstoneAnvil.EXTRA;

    /** Self-tests: work done. */
    static int assembled, swapped, repaired, reinforced;

    @Override
    public boolean accepts(TileDawnstoneAnvil anvil, int slot, ItemStack s) {
        int k = ToolParts.kind(s);
        ItemStack host = anvil.getStackInSlot(HOST);
        boolean tool = ForgedTools.isTool(host);
        if (slot == HOST) return ToolParts.isHead(k) && ToolParts.isPartItem(s);
        if (slot == MATERIAL) {
            if (k == ToolParts.BINDING || k == ToolParts.HANDLE) return true;
            if (tool) return ForgedTools.canSwap(host, s) || ForgedTools.isRepairMaterial(host, s)
                || ItemReinforcingMesh.level(s) > 0;
            // 1.3: a Confluence piece takes its next Reinforcing Mesh
            return host != null && host.getItem() instanceof com.valier.magic.confluence.gear.IConfluenceGear
                && ItemReinforcingMesh.level(s) > 0;
        }
        return slot == EXTRA && (k == ToolParts.BINDING || k == ToolParts.HANDLE);
    }

    /** The binding and the handle beside a head, as {binding slot, handle slot}, or null. */
    private static int[] bindingAndHandle(TileDawnstoneAnvil anvil) {
        int a = ToolParts.kind(anvil.getStackInSlot(MATERIAL)), b = ToolParts.kind(anvil.getStackInSlot(EXTRA));
        if (a == ToolParts.BINDING && b == ToolParts.HANDLE) return new int[] { MATERIAL, EXTRA };
        if (a == ToolParts.HANDLE && b == ToolParts.BINDING) return new int[] { EXTRA, MATERIAL };
        return null;
    }

    @Override
    public boolean strike(TileDawnstoneAnvil anvil, EntityPlayer striker) {
        ItemStack host = anvil.getStackInSlot(HOST), mat = anvil.getStackInSlot(MATERIAL);
        if (host == null) return false;
        // assembling
        if (ToolParts.isPartItem(host) && ToolParts.isHead(ToolParts.kind(host))) {
            int[] bh = bindingAndHandle(anvil);
            if (bh == null) return false;
            ItemStack tool = ForgedTools.assemble(host, anvil.getStackInSlot(bh[0]), anvil.getStackInSlot(bh[1]));
            if (tool == null) return false;
            anvil.decrStackSize(bh[0], 1);
            anvil.decrStackSize(bh[1], 1);
            ItemStack spare = host.stackSize > 1 ? host.copy() : null; // more heads than one were put on
            anvil.setInventorySlotContents(HOST, tool);
            if (spare != null) {
                spare.stackSize--;
                giveBack(anvil, striker, spare);
            }
            assembled++;
            EntityPlayer p = striker != null ? striker : anvil.ownerOnline();
            if (p != null) Codex.event(p, "embers.tool.made");
            return true;
        }
        // 1.3: Confluence pieces (Plate armour, the Gauntlet...) take Reinforcing Mesh too
        if (mat != null && !ForgedTools.isTool(host)
            && host != null
            && host.getItem() instanceof com.valier.magic.confluence.gear.IConfluenceGear
            && ItemReinforcingMesh.level(mat) > 0) {
            ItemStack up = com.valier.magic.confluence.gear.ConfluenceGear
                .withReinforcement(host, ItemReinforcingMesh.level(mat));
            if (up == null) return false;
            anvil.decrStackSize(MATERIAL, 1);
            anvil.setInventorySlotContents(HOST, up);
            reinforced++;
            EntityPlayer p = striker != null ? striker : anvil.ownerOnline();
            if (p != null) Codex.event(p, "embers.tool.reinforced");
            return true;
        }
        if (!ForgedTools.isTool(host) || mat == null) return false;
        // swapping a part
        if (ToolParts.kind(mat) >= 0 && ForgedTools.canSwap(host, mat)) {
            boolean had = ForgedTools.part(host, ToolParts.kind(mat)) != null;
            ItemStack old = ForgedTools.swap(host, mat);
            if (old == null && had) return false;
            anvil.decrStackSize(MATERIAL, 1); // a part the tool lacked (an ember core) went in: nothing comes back
            if (old != null) giveBack(anvil, striker, old);
            anvil.setInventorySlotContents(HOST, host); // syncs the changed tool
            swapped++;
            return true;
        }
        // reinforcing: the mesh of the tool's next level
        int mesh = ItemReinforcingMesh.level(mat);
        if (mesh > 0) {
            ItemStack up = ForgedTools.withReinforcement(host, mesh);
            if (up == null) return false;
            anvil.decrStackSize(MATERIAL, 1);
            anvil.setInventorySlotContents(HOST, up);
            reinforced++;
            EntityPlayer p = striker != null ? striker : anvil.ownerOnline();
            if (p != null) Codex.event(p, "embers.tool.reinforced");
            return true;
        }
        // repairing
        if (ForgedTools.isRepairMaterial(host, mat) && ForgedTools.repairOnce(host)) {
            anvil.decrStackSize(MATERIAL, 1);
            anvil.setInventorySlotContents(HOST, host);
            repaired++;
            return true;
        }
        return false;
    }

    /** The old part: to the striker, else into the anvil's free third slot, else on top of the anvil. */
    private static void giveBack(TileDawnstoneAnvil anvil, EntityPlayer striker, ItemStack old) {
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
        ItemStack host = anvil.getStackInSlot(HOST), mat = anvil.getStackInSlot(MATERIAL);
        if (host == null) return null;
        if (ToolParts.isPartItem(host) && ToolParts.isHead(ToolParts.kind(host)))
            return bindingAndHandle(anvil) != null ? "assemble" : "parts";
        if (!ForgedTools.isTool(host)) return null;
        if (mat != null && ToolParts.kind(mat) >= 0 && ForgedTools.canSwap(host, mat)) return "swap";
        int mesh = ItemReinforcingMesh.level(mat);
        if (mesh > 0) {
            int r = ForgedTools.reinforcement(host);
            if (r >= ForgedTools.MAX_REINFORCED) return "reinforced_max";
            return mesh == r + 1 ? "reinforce" : "reinforce_level";
        }
        if (mat != null && ForgedTools.isRepairMaterial(host, mat))
            return ForgedTools.needsRepair(host) ? "repair" : "repaired";
        if (mat == null && ForgedTools.isBroken(host)) return "broken";
        return null;
    }
}
