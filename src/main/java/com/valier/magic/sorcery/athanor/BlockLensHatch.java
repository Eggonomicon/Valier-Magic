package com.valier.magic.sorcery.athanor;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.athanor.AthanorIndex;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The Starlight Lens Hatch's block: an Athanor part in place of a casing (see {@link TileLensHatch}). */
public class BlockLensHatch extends BlockContainer {

    @SideOnly(Side.CLIENT)
    private IIcon top, side;

    public BlockLensHatch() {
        super(Material.iron);
        setHardness(5.0F);
        setResistance(10.0F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 1);
        setBlockName("valiermagic.starlight_lens_hatch");
        setCreativeTab(ConfluenceContent.TAB);
        setLightLevel(0.4F);
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        return new TileLensHatch();
    }

    @Override
    public void onBlockAdded(World w, int x, int y, int z) {
        super.onBlockAdded(w, x, y, z);
        AthanorIndex.partChanged(w, x, y, z);
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
        super.breakBlock(w, x, y, z, b, meta);
        AthanorIndex.partChanged(w, x, y, z);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        top = reg.registerIcon("valiermagic:sorcery/lens_hatch_top");
        side = reg.registerIcon("valiermagic:sorcery/lens_hatch_side");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int s, int meta) {
        return s == 1 ? top : side;
    }
}
