package com.valier.magic.forgecraft;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.gtnewhorizon.cropsnh.api.ICropStickTile;

/** CropsNH crop sticks for the scythe. Only touched when CropsNH is loaded ({@link ForgeWork#CROPSNH}). */
final class CropsNHReap {

    private CropsNHReap() {}

    static ICropStickTile stick(World w, int x, int y, int z) {
        TileEntity t = w.getTileEntity(x, y, z);
        return t instanceof ICropStickTile c ? c : null;
    }

    static boolean ripe(World w, int x, int y, int z) {
        ICropStickTile c = stick(w, x, y, z);
        return c != null && c.hasCrop() && c.canHarvest();
    }

    /** A ripe crop's harvest (the plant stays on its stick, as a player's harvest leaves it), or null. */
    static List<ItemStack> harvest(World w, int x, int y, int z) {
        ICropStickTile c = stick(w, x, y, z);
        if (c == null || !c.hasCrop() || !c.canHarvest()) return null;
        return c.harvest(1.0);
    }
}
