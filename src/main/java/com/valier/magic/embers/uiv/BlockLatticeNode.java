package com.valier.magic.embers.uiv;

import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;

import com.valier.magic.embers.block.BlockModelBase;
import com.valier.magic.embers.tile.TileBase;

/**
 * The Lattice Node block: placed, it belongs to its placer (and their GT team). An empty hand shows its state;
 * sneaking with an empty hand switches its owner's node between putting ember into the lattice and taking it out (the
 * Lattice Tuner does the same, and shows the pool from anywhere).
 */
public class BlockLatticeNode extends BlockModelBase {

    public BlockLatticeNode() {
        super(Material.iron, "lattice_node", "lattice_node", "archaic_bricks");
        setHardness(5f);
        setResistance(30f);
    }

    @Override
    protected TileEntity tile(int meta) {
        return new TileLatticeNode();
    }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        if (!w.isRemote && placer instanceof EntityPlayer p && w.getTileEntity(x, y, z) instanceof TileBase b) {
            b.owner = p.getUniqueID();
            b.markDirty();
        }
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        if (p.getCurrentEquippedItem() != null) return false;
        if (w.isRemote) return true;
        if (!(w.getTileEntity(x, y, z) instanceof TileLatticeNode n)) return false;
        if (p.isSneaking()) toggle(n, p);
        else status(n, p);
        return true;
    }

    /** Switches the node's direction for its owner (an unowned node becomes the player's first). */
    static void toggle(TileLatticeNode n, EntityPlayer p) {
        if (n.owner == null) n.owner = p.getUniqueID();
        if (!n.owner.equals(p.getUniqueID()) && !p.capabilities.isCreativeMode) {
            p.addChatComponentMessage(new ChatComponentTranslation("valiermagic.embers.uiv.node.not_yours"));
            return;
        }
        n.setDrawing(!n.drawing());
        p.addChatComponentMessage(
            new ChatComponentTranslation(
                n.drawing() ? "valiermagic.embers.uiv.node.now_draw" : "valiermagic.embers.uiv.node.now_deposit"));
    }

    /** The node's direction and its pool, in chat. */
    static void status(TileLatticeNode n, EntityPlayer p) {
        LatticeData d = LatticeData.get();
        double pool = d == null ? 0 : d.ember(n.poolKey());
        p.addChatComponentMessage(
            new ChatComponentTranslation(
                n.drawing() ? "valiermagic.embers.uiv.node.status_draw" : "valiermagic.embers.uiv.node.status_deposit",
                TileBase.fmt(pool),
                TileBase.fmt(LatticeData.capacity())));
    }
}
