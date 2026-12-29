package com.valier.magic.confluence.block;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.valier.magic.confluence.tile.TileConfluenceHatch;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The Confluence Hatch: set it against a Confluence Stone and pipe a Working's ingredients in. */
public class BlockConfluenceHatch extends BlockContainer {

    @Override
    public boolean isOpaqueCube() {
        return false; // its model doesn't fill the cell
    }

    @Override
    public int getRenderType() {
        return com.valier.magic.confluence.ArtHooks.renderType();
    }

    private IIcon top;

    public BlockConfluenceHatch() {
        super(Material.iron);
        setBlockName("valiermagic.confluence_hatch");
        setLightOpacity(255); // light as the full cube it was
        useNeighborBrightness = true;
        setHardness(3f);
        setResistance(20f);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 1);
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        return new TileConfluenceHatch();
    }

    @Override
    public void onNeighborBlockChange(World w, int x, int y, int z, Block b) {
        if (!w.isRemote && w.getTileEntity(x, y, z) instanceof TileConfluenceHatch h) h.wake();
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
        if (!w.isRemote && w.getTileEntity(x, y, z) instanceof TileConfluenceHatch h)
            for (int i = 0; i < h.getSizeInventory(); i++) if (h.getStackInSlot(i) != null)
                w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 0.5, z + 0.5, h.getStackInSlot(i)));
        super.breakBlock(w, x, y, z, b, meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        blockIcon = reg.registerIcon("valiermagic:confluence/confluence_hatch");
        top = reg.registerIcon("valiermagic:confluence/confluence_hatch_top");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        return side < 2 ? top : blockIcon;
    }
}
