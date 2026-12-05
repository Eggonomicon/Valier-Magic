package com.valier.magic.embers.uiv;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.embers.item.ItemSimple;
import com.valier.magic.embers.tile.TileBase;

/**
 * Lattice Tuner (UIV): shows your Ember Lattice from anywhere (right-click the air: your pool, or your GT team's, and
 * its room); on a Lattice Node it shows that node's direction and pool, and sneaking switches it between putting in and
 * taking out (only its owner's).
 */
public class ItemLatticeTuner extends ItemSimple {

    public ItemLatticeTuner() {
        super("lattice_tuner", "eyepiece");
        setMaxStackSize(1);
    }

    /** The chat line for a player's own pool (server). */
    static ChatComponentTranslation poolLine(EntityPlayer p) {
        LatticeData d = LatticeData.get();
        UUID key = LatticeData.poolKey(p.getUniqueID());
        double v = d == null ? 0 : d.ember(key);
        return new ChatComponentTranslation(
            key != null && !key.equals(p.getUniqueID()) ? "valiermagic.embers.uiv.tuner.team"
                : "valiermagic.embers.uiv.tuner.pool",
            TileBase.fmt(v),
            TileBase.fmt(LatticeData.capacity()),
            Math.round(UivConfig.loss * 100));
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (!w.isRemote) p.addChatComponentMessage(poolLine(p));
        return s;
    }

    /**
     * The click's client half on a block this item works on (1.7.2): taken here, after its packet has gone to the
     * server (which does the work in onItemUseFirst), so no second use-item packet follows.
     */
    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer p, World w, int x, int y, int z, int side, float hx,
        float hy, float hz) {
        return w.isRemote && (w.getTileEntity(x, y, z) instanceof TileLatticeNode);
    }

    @Override
    public boolean onItemUseFirst(ItemStack stack, EntityPlayer p, World w, int x, int y, int z, int side, float hx,
        float hy, float hz) {
        if (!(w.getTileEntity(x, y, z) instanceof TileLatticeNode n)) return false;
        if (w.isRemote) return false; // 1.7.2: true here ended the click before the server heard of it
        if (p.isSneaking()) BlockLatticeNode.toggle(n, p);
        else BlockLatticeNode.status(n, p);
        return true;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        lines.add(StatCollector.translateToLocal("valiermagic.embers.uiv.tuner.tip"));
    }
}
