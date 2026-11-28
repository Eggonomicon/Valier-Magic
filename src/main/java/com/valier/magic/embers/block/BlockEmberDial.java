package com.valier.magic.embers.block;

import net.minecraft.block.material.Material;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.valier.magic.energy.ember.IEmberStorage;

/**
 * Ember Dial: attached to anything that holds ember, it reports "ember / capacity" (right-click, and the look-at HUD on
 * the client) and gives a comparator signal of 1 + fill x 14 (0 when empty).
 */
public class BlockEmberDial extends BlockFacing {

    public BlockEmberDial() {
        super(Material.iron, "ember_dial", "ember_dial", "ember_gauge", 0.3125f, 0.1875f, FACE_X, FACE_Y);
    }

    /** The storage this dial reads, or null. */
    public static IEmberStorage target(IBlockAccess w, int x, int y, int z) {
        int[] b = behind(x, y, z, w.getBlockMetadata(x, y, z));
        TileEntity te = w.getTileEntity(b[0], b[1], b[2]);
        return te instanceof IEmberStorage s ? s : null;
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        if (w.isRemote) return true;
        IEmberStorage s = target(w, x, y, z);
        if (s == null) p.addChatComponentMessage(new ChatComponentTranslation("valiermagic.embers.dial.none"));
        else p.addChatComponentMessage(
            new ChatComponentTranslation(
                "valiermagic.embers.dial.ember",
                String.format("%.0f", s.getEmber()),
                String.format("%.0f", s.getEmberCapacity())));
        return true;
    }

    @Override
    public boolean hasComparatorInputOverride() {
        return true;
    }

    @Override
    public int getComparatorInputOverride(World w, int x, int y, int z, int side) {
        IEmberStorage s = target(w, x, y, z);
        if (s == null || s.getEmberCapacity() <= 0 || s.getEmber() <= 0) return 0;
        return 1 + (int) (14 * s.getEmber() / s.getEmberCapacity());
    }
}
