package com.valier.magic.sorcery.altar;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.sorcery.SorceryBlocks;

/**
 * The Celestial Crafting Altar: the third altar tier (EV). Crafts every lower recipe and its own tier-3 ones, holds
 * {@value #BUFFER} starlight and gathers {@value #RATE} times what the sky gives, but only with its four pillars: at
 * each corner two blocks out (x and z +-2), two Marble Pillars capped with a block of Starmetal. Without them it
 * gathers nothing and crafts nothing. The pillars are looked at every five seconds.
 */
public class TileCelestialAltar extends TileLuminousTable {

    public static final double BUFFER = 16000, RATE = 4.0;
    private boolean pillars;
    private long checkedAt = Long.MIN_VALUE / 2; // (not MIN_VALUE: now - MIN_VALUE overflows)

    @Override
    public int tier() {
        return 3;
    }

    @Override
    public double maxStarlight() {
        return BUFFER;
    }

    @Override
    public double rateFactor() {
        return hasPillars() ? RATE : 0;
    }

    @Override
    public String getInventoryName() {
        return "valiersorcery.celestial_altar";
    }

    @Override
    public void updateEntity() {
        if (worldObj == null || worldObj.isRemote) return;
        if (!hasPillars()) return; // nothing without its pillars
        super.updateEntity();
    }

    /** Whether all four pillars stand (looked at again every 100 ticks). */
    public boolean hasPillars() {
        if (worldObj == null) return false;
        long now = worldObj.getTotalWorldTime();
        if (now - checkedAt >= 100 || now < checkedAt) checkPillars();
        return pillars;
    }

    /** The pillars as last looked at (no new look: other threads such as WAILA's may read it). */
    public boolean pillarsSeen() {
        return pillars;
    }

    /** Looks at the pillars now (and remembers the answer for the next five seconds). */
    public boolean checkPillars() {
        checkedAt = worldObj.getTotalWorldTime();
        pillars = lookAtPillars();
        return pillars;
    }

    private boolean lookAtPillars() {
        int pillar = SorceryBlocks.marble.meta("pillar");
        for (int dx = -2; dx <= 2; dx += 4) for (int dz = -2; dz <= 2; dz += 4) {
            int x = xCoord + dx, z = zCoord + dz;
            for (int dy = 0; dy < 2; dy++) if (worldObj.getBlock(x, yCoord + dy, z) != SorceryBlocks.marble
                || worldObj.getBlockMetadata(x, yCoord + dy, z) != pillar) return false;
            if (!isStarmetalBlock(worldObj.getBlock(x, yCoord + 2, z), worldObj.getBlockMetadata(x, yCoord + 2, z)))
                return false;
        }
        return true;
    }

    static boolean isStarmetalBlock(Block b, int meta) {
        Item item = Item.getItemFromBlock(b);
        if (item == null) return false;
        ItemStack s = new ItemStack(item, 1, b.damageDropped(meta));
        int want = OreDictionary.getOreID("blockStarmetal");
        for (int id : OreDictionary.getOreIDs(s)) if (id == want) return true;
        return false;
    }
}
