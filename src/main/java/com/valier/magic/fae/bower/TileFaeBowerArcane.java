package com.valier.magic.fae.bower;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.fae.FaeConfig;

import cpw.mods.fml.common.registry.GameRegistry;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;
import thaumcraft.api.aspects.IAspectContainer;

/**
 * The Arcane Bower (1.9): a Bower run on Thaumcraft's primal magic. It ignores the fae's needs (as the Electric Bower
 * does) and burns one primal shard (Aer, Terra, Ignis, Aqua, Ordo or Perditio, in its shard slot) for every
 * {@link FaeConfig#arcaneShardCycles} cycles; with no shard it drinks {@link FaeConfig#arcaneEssentia} primal essentia
 * a cycle from jars (any essentia container) touching it. Fuel is taken only when a cycle comes: it never ticks.
 * Mutations need their block under it ({@code genetics.Catalyst}).
 */
public class TileFaeBowerArcane extends TileFaeBower {

    /** Cycles left on the shard burning now. */
    public int shardCycles;

    private static Item shard;
    private static boolean shardLooked;
    static final Aspect[] PRIMALS = { Aspect.AIR, Aspect.EARTH, Aspect.FIRE, Aspect.WATER, Aspect.ORDER,
        Aspect.ENTROPY };

    @Override
    public int kind() {
        return ARCANE;
    }

    static Item shard() {
        if (!shardLooked) {
            shardLooked = true;
            shard = GameRegistry.findItem("Thaumcraft", "ItemShard");
        }
        return shard;
    }

    /** Thaumcraft's six primal shards (damage 0 to 5; the balanced shard, 6, isn't primal). */
    public static boolean isPrimalShard(ItemStack s) {
        return s != null && shard() != null
            && s.getItem() == shard()
            && s.getItemDamage() >= 0
            && s.getItemDamage() < 6;
    }

    @Override
    public boolean fuelItem(ItemStack s) {
        return isPrimalShard(s);
    }

    @Override
    public boolean fuel(boolean take) {
        if (shardCycles > 0) {
            if (take) {
                shardCycles--;
                saveDirty();
            }
            return true;
        }
        ItemStack f = inv[FUEL];
        if (isPrimalShard(f)) {
            if (take) {
                if (--f.stackSize <= 0) inv[FUEL] = null;
                shardCycles = Math.max(1, FaeConfig.arcaneShardCycles) - 1;
                saveDirty();
            }
            return true;
        }
        int need = FaeConfig.arcaneEssentia;
        if (need <= 0 || worldObj == null) return false;
        if (essentia(need, false) < need) return false;
        if (take) {
            essentia(need, true);
            saveDirty();
        }
        return true;
    }

    /** Primal essentia in the containers touching it (up to {@code need}); with {@code take}, drawn out. */
    int essentia(int need, boolean take) {
        int got = 0;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            int x = xCoord + d.offsetX, y = yCoord + d.offsetY, z = zCoord + d.offsetZ;
            if (!worldObj.blockExists(x, y, z)) continue;
            TileEntity te = worldObj.getTileEntity(x, y, z);
            if (!(te instanceof IAspectContainer c)) continue;
            AspectList al = c.getAspects();
            if (al == null) continue;
            for (Aspect a : PRIMALS) {
                int have = al.getAmount(a);
                while (have > 0 && got < need) {
                    if (take && !c.takeFromContainer(a, 1)) break;
                    have--;
                    got++;
                }
                if (got >= need) return got;
            }
        }
        return got;
    }

    @Override
    public void writeToNBT(NBTTagCompound t) {
        super.writeToNBT(t);
        t.setInteger("ShardCycles", shardCycles);
    }

    @Override
    public void readFromNBT(NBTTagCompound t) {
        super.readFromNBT(t);
        shardCycles = t.getInteger("ShardCycles");
    }
}
