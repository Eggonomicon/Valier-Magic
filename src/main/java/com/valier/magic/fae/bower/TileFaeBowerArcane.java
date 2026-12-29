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

/** Item magic first. A ring of four aspect containers on the same level adds diagonal infusion. */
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
    public int reserve() {
        return shardCycles;
    }

    @Override
    protected void reserve(int cycles) {
        shardCycles = cycles;
    }

    @Override
    public boolean fuel(boolean take) {
        if (super.fuel(take)) return true;
        if (worldObj == null || FaeConfig.arcaneEssentia <= 0) return false;
        // Prefer an ordinary touching container. Never load an absent chunk to find a jar.
        int cost = FaeConfig.arcaneEssentia;
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            if (draw(jar(d.offsetX, d.offsetY, d.offsetZ), cost, take)) return true;
        }
        for (int i = 0; i < 4; i++) if (corner(i) == null) return false;
        for (int i = 0; i < 4; i++) {
            if (draw(corner((cyclesWorked + i) & 3), Math.max(1, cost / 2), take)) return true;
        }
        return false;
    }

    private IAspectContainer corner(int i) {
        return jar((i & 1) == 0 ? -1 : 1, 0, (i & 2) == 0 ? -1 : 1);
    }

    private IAspectContainer jar(int dx, int dy, int dz) {
        int x = xCoord + dx, y = yCoord + dy, z = zCoord + dz;
        if (!worldObj.blockExists(x, y, z)) return null;
        TileEntity te = worldObj.getTileEntity(x, y, z);
        return te instanceof IAspectContainer c ? c : null;
    }

    /** One atomic debit. A refusing jar never grants a free work cycle or spends another jar's share. */
    static boolean draw(IAspectContainer jar, int need, boolean take) {
        if (jar == null || need < 1) return false;
        AspectList contents = jar.getAspects();
        if (contents == null) return false;
        for (Aspect a : PRIMALS) {
            if (contents.getAmount(a) >= need && (!take || jar.takeFromContainer(a, need))) {
                if (take && jar instanceof TileEntity te) te.markDirty();
                return true;
            }
        }
        return false;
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
