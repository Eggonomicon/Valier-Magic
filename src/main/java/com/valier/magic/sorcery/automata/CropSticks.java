package com.valier.magic.sorcery.automata;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;

import com.gtnewhorizon.cropsnh.api.ICropStickTile;

/**
 * CropsNH crop sticks for the Harvester and the Grower (1.4). Only loaded when CropsNH is: callers check
 * {@link StarJobs#CROPSNH} first (a plain static call links lazily; never a method reference to this class).
 */
final class CropSticks {

    private CropSticks() {}

    static ICropStickTile stick(World w, int x, int y, int z) {
        TileEntity t = w.getTileEntity(x, y, z);
        return t instanceof ICropStickTile c ? c : null;
    }

    static boolean isStick(World w, int x, int y, int z) {
        return stick(w, x, y, z) != null;
    }

    static boolean ripe(World w, int x, int y, int z) {
        ICropStickTile c = stick(w, x, y, z);
        return c != null && c.hasCrop() && c.canHarvest();
    }

    /** A ripe crop on a stick: its harvest (the plant stays, as a player's harvest leaves it), or null. */
    static List<ItemStack> harvest(World w, int x, int y, int z) {
        ICropStickTile c = stick(w, x, y, z);
        if (c == null || !c.hasCrop() || !c.canHarvest()) return null;
        return c.harvest(1.0);
    }

    static boolean growing(World w, int x, int y, int z) {
        ICropStickTile c = stick(w, x, y, z);
        return c != null && c.hasCrop() && !c.isMature() && c.canGrow();
    }

    /** One extra growth tick for a crop on a stick. */
    static void grow(World w, int x, int y, int z) {
        ICropStickTile c = stick(w, x, y, z);
        if (c != null) c.onGrowthTick();
    }
}
