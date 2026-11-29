package com.valier.magic.sorcery.altar;

import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The Starlight Crafting Altar block: the Luminous Crafting Table's block with the altar's tile and look. */
public class BlockStarlightAltar extends BlockLuminousTable {

    @Override
    public String starModel(int meta) {
        return "starlight_altar";
    }

    @SideOnly(Side.CLIENT)
    private IIcon top, side, bottom;

    public BlockStarlightAltar() {
        setHardness(4.0F);
        setLightLevel(0.45F);
        setBlockName("valiersorcery.starlight_altar");
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileStarlightAltar();
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        top = reg.registerIcon("valiermagic:sorcery/starlight_altar_top");
        side = reg.registerIcon("valiermagic:sorcery/starlight_altar_side");
        bottom = reg.registerIcon("valiermagic:sorcery/starlight_altar_bottom");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int face, int meta) {
        return face == 1 ? top : face == 0 ? bottom : side;
    }
}
