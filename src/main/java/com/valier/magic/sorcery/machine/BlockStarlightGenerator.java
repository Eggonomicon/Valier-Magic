package com.valier.magic.sorcery.machine;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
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
public class BlockStarlightGenerator extends BlockContainer
    implements com.valier.magic.sorcery.machine.StarModel.Block {

    @Override
    public String starModel(int meta) {
        int mark = Math.max(0, Math.min(TIERS - 1, meta)) + 1;
        return "starlight_generator_" + (mark < 10 ? "0" : "") + mark;
    }

    @Override
    public int getRenderType() {
        return com.valier.magic.sorcery.machine.StarModel.renderType();
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @SideOnly(Side.CLIENT)
    private IIcon top, side, bottom;

    public BlockStarlightGenerator() {
        super(Material.iron);
        setHardness(4.0F);
        setResistance(15F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 1);
        setLightLevel(0.25F);
        setBlockName("valiersorcery.starlight_generator.0");
        setCreativeTab(SorceryItems.TAB);
    }

    /** Tiers made so far: Mk I (LV) and Mk II (MV). */
    public static final int TIERS = 13; // Mk I (LV) to Mk XIII (UXV, the last tier)

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < TIERS; i++) list.add(new ItemStack(item, 1, i));
    }

    /** The generator's item: its name carries the tier (Mk I, Mk II). */
    public static class TierItem extends net.minecraft.item.ItemBlock {

        public TierItem(net.minecraft.block.Block block) {
            super(block);
            setHasSubtypes(true);
            setMaxDamage(0);
        }

        @Override
        public int getMetadata(int damage) {
            return damage;
        }

        @Override
        public String getUnlocalizedName(ItemStack stack) {
            return "tile.valiersorcery.starlight_generator." + Math.max(0, Math.min(TIERS - 1, stack.getItemDamage()));
        }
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
