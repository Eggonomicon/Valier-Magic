package com.valier.magic.sorcery.altar;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The Celestial Crafting Altar block: the table's block with the third altar's tile and look. */
public class BlockCelestialAltar extends BlockLuminousTable {

    @Override
    public String starModel(int meta) {
        return "celestial_altar";
    }

    @SideOnly(Side.CLIENT)
    private IIcon top, side, bottom;

    public BlockCelestialAltar() {
        setHardness(5.0F);
        setLightLevel(0.6F);
        setBlockName("valiersorcery.celestial_altar");
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileCelestialAltar();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        top = reg.registerIcon("valiermagic:sorcery/celestial_altar_top");
        side = reg.registerIcon("valiermagic:sorcery/celestial_altar_side");
        bottom = reg.registerIcon("valiermagic:sorcery/celestial_altar_bottom");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int face, int meta) {
        return face == 1 ? top : face == 0 ? bottom : side;
    }
}
