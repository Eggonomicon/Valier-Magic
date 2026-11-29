package com.valier.magic.embers.luv;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;

import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ItemForgedTool;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolStats;
import com.valier.magic.perf.Cost;

/**
 * The forged hammer (tool kind 4) and excavator (kind 5), the LuV tool kinds: a pickaxe that breaks the 3x3 around the
 * block hit and a shovel that digs the 5x5 (at most {@code excavatorMax} extra blocks), in the plane of the face hit.
 * Their numbers come from the forged-tool API like every forged tool (held to GregTech's hard hammer of the head's
 * material; a third of the pickaxe's swing speed, and each block costs a use).
 * <p>
 * The extra blocks are broken as the player ({@code tryHarvestBlock}: claims and protection, drops, wear and the
 * socket and trait hooks as usual), only those the tool works on, of no higher harvest level than the tool's and no
 * harder than the block hit ({@code aoeHardness}); never bedrock. Sneaking breaks one block.
 */
public class ItemForgedAoe extends ItemForgedTool {

    private static boolean busy;
    /** Self-tests: extra blocks broken. */
    public static int extra;

    public ItemForgedAoe(int kind) {
        super(kind);
    }

    public int radius() {
        return kind == 4 ? LuvConfig.hammerRadius : LuvConfig.excavatorRadius;
    }

    public int maxExtra() {
        int r = radius(), all = (2 * r + 1) * (2 * r + 1) - 1;
        return kind == 4 ? all : Math.min(all, LuvConfig.excavatorMax);
    }

    /** Only the materials whose heads are made (the LuV material), not every forged sample. */
    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubItems(net.minecraft.item.Item item, net.minecraft.creativetab.CreativeTabs tab,
        java.util.List list) {
        for (String m : ToolParts.EXTRA_HEAD_SAMPLES) {
            ItemStack t = ForgedTools.make(ForgedTools.headKind(kind), m, m, m);
            if (t != null) list.add(t);
        }
    }

    @Override
    public boolean onBlockStartBreak(ItemStack stack, int x, int y, int z, EntityPlayer p) {
        if (busy || p.worldObj.isRemote || p.isSneaking() || !(p instanceof EntityPlayerMP mp)) return false;
        breakAround(stack, mp, x, y, z, sideHit(p, x, y, z));
        return false; // the block hit breaks as usual
    }

    /** The face of (x, y, z) the player looks at, or one from where they look (up, down or level). */
    public int sideHit(EntityPlayer p, int x, int y, int z) {
        MovingObjectPosition mop = getMovingObjectPositionFromPlayer(p.worldObj, p, false);
        if (mop != null && mop.typeOfHit == MovingObjectPosition.MovingObjectType.BLOCK
            && mop.blockX == x
            && mop.blockY == y
            && mop.blockZ == z) return mop.sideHit;
        if (p.rotationPitch > 45) return 1;
        if (p.rotationPitch < -45) return 0;
        int facing = MathHelper.floor_double(p.rotationYaw * 4 / 360 + 0.5) & 3; // 0 south, 1 west, 2 north, 3 east
        return facing == 0 ? 2 : facing == 1 ? 5 : facing == 2 ? 3 : 4;
    }

    /**
     * Breaks the blocks around (x, y, z) in the plane of {@code side}, as the player (the block itself is left to the
     * caller); returns how many. The player must be holding {@code stack}.
     */
    public int breakAround(ItemStack stack, EntityPlayerMP p, int x, int y, int z, int side) {
        // a player with no connection (another mod's fake player) can't break blocks through Forge's hooks
        if (busy || p.playerNetServerHandler == null || ForgedTools.isBroken(stack)) return 0;
        World w = p.worldObj;
        Block centre = w.getBlock(x, y, z);
        int cm = w.getBlockMetadata(x, y, z);
        if (centre.isAir(w, x, y, z) || !effectiveOn(centre, cm)) return 0;
        float hard = centre.getBlockHardness(w, x, y, z);
        if (hard < 0) return 0;
        ToolStats st = ForgedTools.stats(stack);
        int r = radius(), left = maxExtra(), done = 0;
        long t0 = Cost.start();
        busy = true;
        try {
            for (int a = -r; a <= r && left > 0; a++) for (int b = -r; b <= r && left > 0; b++) {
                if (a == 0 && b == 0) continue;
                int bx = x, by = y, bz = z;
                if (side <= 1) {
                    bx += a;
                    bz += b;
                } else if (side <= 3) {
                    bx += a;
                    by += b;
                } else {
                    bz += a;
                    by += b;
                }
                if (by < 0 || by > 255 || !w.blockExists(bx, by, bz)) continue;
                Block blk = w.getBlock(bx, by, bz);
                int m = w.getBlockMetadata(bx, by, bz);
                if (blk.isAir(w, bx, by, bz)) continue;
                float h = blk.getBlockHardness(w, bx, by, bz);
                if (h < 0 || h > hard * LuvConfig.aoeHardness + 1) continue;
                if (!effectiveOn(blk, m) || blk.getHarvestLevel(m) > st.harvestLevel) continue;
                if (ForgedTools.isBroken(stack) || p.getCurrentEquippedItem() != stack) break;
                if (p.theItemInWorldManager.tryHarvestBlock(bx, by, bz)) {
                    done++;
                    left--;
                }
            }
        } finally {
            busy = false;
            Cost.add("Sockets", t0);
        }
        extra += done;
        return done;
    }
}
