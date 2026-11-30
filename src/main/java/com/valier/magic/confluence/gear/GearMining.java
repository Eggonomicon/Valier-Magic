package com.valier.magic.confluence.gear;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.socket.SocketHosts;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Area mining (1.3): a tool attuned to Evorsio (a forged tool, or any Confluence piece that mines) breaks the blocks
 * round the one it breaks, in the plane facing the player: 3x3 from HV, 5x5 from LuV (by the tool's host tier).
 * Sneaking mines one block. Each extra block is broken as the player breaks it (claims, protection, drops and tool wear
 * as usual), only if it is no harder than twice the first, holds no tile entity, and the tool can harvest it. At most
 * 24
 * extra blocks a break.
 */
public final class GearMining {

    public static final GearMining INSTANCE = new GearMining();
    private static boolean busy;
    /** Self-tests: extra blocks broken. */
    public static long extra;

    private GearMining() {}

    /** 1 for 3x3, 2 for 5x5, 0 for none, by host tier: HV (3) and LuV (6). */
    public static int radius(ItemStack tool) {
        if (!ConfluenceGear.isGear(tool) || ConfluenceGear.attunement(tool) != Aspect.EVORSIO) return 0;
        int tier = SocketHosts.hostTier(tool);
        return tier >= 6 ? 2 : tier >= 3 ? 1 : 0;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void broke(BlockEvent.BreakEvent e) {
        if (busy || e.isCanceled()
            || !(e.getPlayer() instanceof EntityPlayerMP p)
            || p.playerNetServerHandler == null
            || p.isSneaking()) return;
        ItemStack held = p.getCurrentEquippedItem();
        int r = radius(held);
        if (r <= 0) return;
        World w = e.world;
        float hard = e.block.getBlockHardness(w, e.x, e.y, e.z);
        if (hard < 0) return;
        // the plane facing the player: looking up or down, the ground plane; else the wall in front
        int axis; // 0: x is the normal (facing east/west), 1: y, 2: z
        if (Math.abs(p.rotationPitch) > 45) axis = 1;
        else {
            int f = net.minecraft.util.MathHelper.floor_double(p.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
            axis = f == 1 || f == 3 ? 0 : 2;
        }
        busy = true;
        try {
            int done = 0;
            for (int a = -r; a <= r && done < 24; a++) for (int b = -r; b <= r && done < 24; b++) {
                if (a == 0 && b == 0) continue;
                int x = e.x, y = e.y, z = e.z;
                if (axis == 0) {
                    y += a;
                    z += b;
                } else if (axis == 1) {
                    x += a;
                    z += b;
                } else {
                    x += a;
                    y += b;
                }
                if (!w.blockExists(x, y, z) || w.isAirBlock(x, y, z) || w.getTileEntity(x, y, z) != null) continue;
                Block blk = w.getBlock(x, y, z);
                float h = blk.getBlockHardness(w, x, y, z);
                if (h < 0 || h > hard * 2 + 0.01f) continue;
                int meta = w.getBlockMetadata(x, y, z);
                if (!blk.canHarvestBlock(p, meta)) continue;
                if (p.theItemInWorldManager.tryHarvestBlock(x, y, z)) {
                    done++;
                    extra++;
                }
                if (p.getCurrentEquippedItem() != held) break; // the tool broke
            }
        } finally {
            busy = false;
        }
    }
}
