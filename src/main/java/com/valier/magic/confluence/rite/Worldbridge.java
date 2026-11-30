package com.valier.magic.confluence.rite;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fluids.FluidStack;

import com.valier.magic.confluence.ConfluenceConfig;
import com.valier.magic.confluence.ICircle;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.confluence.item.ItemConfluenceFocus;
import com.valier.magic.confluence.tile.TileConfluenceStone;

/**
 * Worldbridge (1.5, a UEV Vigil on a Grand Ring): a Link focus bound to another Grand Ring of UEV or later, in any
 * dimension, of the same team. While it runs, the two rings are one:
 * <ul>
 * <li><b>One pool:</b> a rite at either ring that runs short pays the rest from the other ring's ember, starlight and
 * Quintessence.</li>
 * <li><b>Logistics:</b> items from this ring's output slots to the far ring's, and fluid from each ring's link tank
 * to the other's, sixteen times what a Confluence Link of the age carries.</li>
 * </ul>
 * Both rings must be loaded; the bridge never loads a chunk. It costs about what a Confluence Field does.
 */
public final class Worldbridge extends ConfluenceRite {

    public Worldbridge() {
        super("worldbridge", 16, RiteKind.VIGIL, 12, 5, 1.0 / 64, WorldRites.focusStack(ItemConfluenceFocus.LINK));
    }

    /** Self-tests: items and mB carried, pays made from the partner. */
    public static long items, fluid;

    /** Bridged rings: a stone's position key -> its partner and until when (world time). Both directions. */
    static final Map<String, Object[]> BRIDGES = new ConcurrentHashMap<>();

    static String key(World w, int x, int y, int z) {
        return w.provider.dimensionId + ":" + x + ":" + y + ":" + z;
    }

    /** The ring bridged to this stone (loaded, still bridged), or null. Read by the stone's pool. */
    public static TileConfluenceStone partner(TileConfluenceStone s) {
        if (s.getWorldObj() == null || BRIDGES.isEmpty()) return null;
        Object[] v = BRIDGES.get(key(s.getWorldObj(), s.xCoord, s.yCoord, s.zCoord));
        if (v == null) return null;
        TileConfluenceStone p = (TileConfluenceStone) v[0];
        long until = (Long) v[1];
        if (p.isInvalid() || p.getWorldObj() == null
            || p.getWorldObj()
                .getTotalWorldTime() > until) {
            BRIDGES.remove(key(s.getWorldObj(), s.xCoord, s.yCoord, s.zCoord));
            return null;
        }
        return p;
    }

    static TileConfluenceStone target(ICircle c) {
        ItemStack f = WorldRites.bound(c, ItemConfluenceFocus.LINK, "X");
        if (f == null) return null;
        NBTTagCompound t = f.getTagCompound();
        World w = DimensionManager.getWorld(t.getInteger("Dim"));
        int x = t.getInteger("X"), y = t.getInteger("Y"), z = t.getInteger("Z");
        if (w == null || !w.getChunkProvider()
            .chunkExists(x >> 4, z >> 4)) return null;
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileConfluenceStone s) || s == c
            || s.ring() < 5
            || s.heartTier() < 12
            || !c.ownerTeam()
                .equals(s.ownerTeam()))
            return null;
        return s;
    }

    @Override
    public String blocked(ICircle c, EntityPlayer starter) {
        if (WorldRites.bound(c, ItemConfluenceFocus.LINK, "X") == null) return "valiermagic.confluence.why.link";
        return null;
    }

    @Override
    public int step(ICircle c, long now) {
        if (!(c instanceof TileConfluenceStone me)) return STOP;
        TileConfluenceStone to = target(c);
        if (to == null) return 40;
        // the bridge holds for a few seconds past each step, both ways
        BRIDGES.put(key(me.getWorldObj(), me.xCoord, me.yCoord, me.zCoord), new Object[] { to, now + 60 });
        BRIDGES.put(
            key(to.getWorldObj(), to.xCoord, to.yCoord, to.zCoord),
            new Object[] { me, to.getWorldObj()
                .getTotalWorldTime() + 60 });
        int budget = (int) Math.min(65_536, 16L * ConfluenceConfig.linkItems * c.power(tier));
        carry(me, to, budget);
        int mb = (int) Math.min(16_000_000L, 16L * ConfluenceConfig.linkFluid * (long) c.power(tier));
        fluid += pour(me, to, mb) + pour(to, me, mb);
        return 20;
    }

    static int carry(TileConfluenceStone from, TileConfluenceStone to, int budget) {
        int moved = 0;
        for (int i = TileConfluenceStone.OUT; i < from.getSizeInventory() && moved < budget; i++) {
            ItemStack s = from.getStackInSlot(i);
            if (s == null) continue;
            ItemStack part = s.splitStack(Math.min(budget - moved, s.stackSize));
            int had = part.stackSize;
            boolean all = to.output(part);
            int m = all ? had : had - part.stackSize;
            if (!all) s.stackSize += part.stackSize;
            from.setInventorySlotContents(i, s.stackSize <= 0 ? null : s);
            moved += m;
            if (!all) break;
        }
        items += moved;
        return moved;
    }

    static int pour(TileConfluenceStone from, TileConfluenceStone to, int mb) {
        FluidStack f = from.linkIn.drain(mb, false);
        if (f == null || f.amount <= 0) return 0;
        int took = to.linkOut.fill(f, true);
        from.linkIn.drain(took, true);
        return took;
    }
}
