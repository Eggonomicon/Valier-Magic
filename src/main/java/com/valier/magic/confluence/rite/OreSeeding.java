package com.valier.magic.confluence.rite;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import com.valier.magic.confluence.ConfluenceConfig;
import com.valier.magic.confluence.ICircle;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.confluence.item.ItemConfluenceFocus;

import gregtech.api.interfaces.IOreMaterial;
import gregtech.common.ores.OreInfo;
import gregtech.common.ores.OreManager;

/**
 * Vigil (UV): seeds the GT ore an Ore Seed focus holds into natural stone within reach below the stone, one block at a
 * time (every {@code oreSeedEvery} ticks at UV), as the owner. The focus must have been bound in this dimension, from
 * an ore that grows here, so only native veins are seeded; it stays well slower than a GT void miner of the age.
 */
public final class OreSeeding extends ConfluenceRite {

    public OreSeeding() {
        super("ore_seeding", 13, RiteKind.VIGIL, 8, 4, 2, WorldRites.focusStack(ItemConfluenceFocus.ORE));
    }

    /** Self-tests: ores placed. */
    public static long seeded;

    /** True if the block at (x, y, z) is a big GT-family ore (what an Ore Seed focus can take). */
    public static boolean isSeedable(World w, int x, int y, int z) {
        try (OreInfo<IOreMaterial> info = OreManager.getOreInfo(w, x, y, z)) {
            return info != null && info.material != null && !info.isSmall;
        } catch (Throwable t) {
            return false;
        }
    }

    static IOreMaterial material(ICircle c) {
        ItemStack f = WorldRites.bound(c, ItemConfluenceFocus.ORE, "Block");
        if (f == null) return null;
        NBTTagCompound t = f.getTagCompound();
        if (t.getInteger("Dim") != c.world().provider.dimensionId) return null;
        Block b = (Block) Block.blockRegistry.getObject(t.getString("Block"));
        if (b == null) return null;
        try {
            return OreManager.getMaterial(b, t.getInteger("Meta"));
        } catch (Throwable e) {
            return null;
        }
    }

    @Override
    public String blocked(ICircle c, EntityPlayer starter) {
        return material(c) == null ? "valiermagic.confluence.why.ore" : null;
    }

    @Override
    public int step(ICircle c, long now) {
        IOreMaterial mat = material(c);
        if (mat == null) return STOP;
        World w = c.world();
        int r = c.reach(tier);
        int every = (int) Math.max(20, ConfluenceConfig.oreSeedEvery / c.power(tier));
        for (int tries = 0; tries < 16; tries++) {
            int x = c.x() + w.rand.nextInt(2 * r + 1) - r, z = c.z() + w.rand.nextInt(2 * r + 1) - r;
            int y = 5 + w.rand.nextInt(Math.max(1, c.y() - 6));
            if (!within(c, x + 0.5, z + 0.5, r) || !c.canChange(x, y, z)) continue;
            if (com.valier.magic.worldgen.OreHelper.placeOre(w, x, y, z, mat, false, true)) {
                seeded++;
                return every;
            }
        }
        return every;
    }
}
