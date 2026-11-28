package com.valier.magic.sorcery.machine;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.sorcery.SorceryItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Starlight Generator Mk I (LV). Right-click with an empty hand: how much starlight it holds, what the sky gives
 * now and how much EU it has sent.
 */
public class BlockStarlightGenerator extends BlockContainer {

    @SideOnly(Side.CLIENT)
    private IIcon top, side, bottom;

    public BlockStarlightGenerator() {
        super(Material.iron);
        setHardness(4.0F);
        setResistance(15F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 1);
        setLightLevel(0.25F);
        setBlockName("valiersorcery.starlight_generator");
        setCreativeTab(SorceryItems.TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileStarlightGenerator();
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbour) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileStarlightGenerator) ((TileStarlightGenerator) te).neighbourChanged();
    }

    @Override
    public void onNeighborChange(net.minecraft.world.IBlockAccess world, int x, int y, int z, int tx, int ty, int tz) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileStarlightGenerator) ((TileStarlightGenerator) te).neighbourChanged();
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int s, float hx, float hy,
        float hz) {
        if (player.getHeldItem() != null || player.isSneaking()) return false;
        if (!world.isRemote) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof TileStarlightGenerator) {
                TileStarlightGenerator g = (TileStarlightGenerator) te;
                player.addChatMessage(
                    new ChatComponentTranslation(
                        "valiersorcery.generator.status",
                        (int) g.bank.getStarlight(),
                        (int) g.bank.getMaxStarlight(),
                        Math.round(g.lastGather * SorceryConfig.euPerStarlight),
                        g.volts(),
                        g.euOut));
            }
        }
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        top = reg.registerIcon("valiermagic:sorcery/starlight_generator_top");
        side = reg.registerIcon("valiermagic:sorcery/starlight_generator_side");
        bottom = reg.registerIcon("valiermagic:sorcery/starlight_generator_bottom");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int face, int meta) {
        return face == 1 ? top : face == 0 ? bottom : side;
    }
}
