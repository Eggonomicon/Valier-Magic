package com.valier.magic.sorcery.machine;

import java.util.List;

import net.minecraft.block.Block;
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

import com.valier.magic.sorcery.SorceryItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Starlight lenses: thin glass discs set on top of a starlight gatherer (table, altar, generator, Lightwell). They let
 * the sky through (no light opacity) and focus it ({@link com.valier.magic.sorcery.sky.Gathering}). Meta 0:
 * Dawnstone-framed lens (LV); meta 1: Ember-charged lens (MV), which holds ember ({@link TileEmberLens}).
 */
public class BlockStarlightLens extends Block implements StarModel.Block {

    @Override
    public String starModel(int meta) {
        return meta == 1 ? "ember_lens" : "dawnstone_lens";
    }

    @Override
    public int getRenderType() {
        return StarModel.renderType();
    }

    public static final String[] NAMES = { "dawnstone_lens", "ember_lens" };
    @SideOnly(Side.CLIENT)
    private IIcon[] top, side;

    public BlockStarlightLens() {
        super(Material.glass);
        setHardness(0.6F);
        setResistance(3F);
        setStepSound(soundTypeGlass);
        setLightOpacity(0);
        setLightLevel(0.3F);
        setBlockBounds(0.0625F, 0F, 0.0625F, 0.9375F, 0.1875F, 0.9375F);
        setBlockName("valiersorcery.lens");
        setCreativeTab(SorceryItems.TAB);
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    public boolean hasTileEntity(int meta) {
        return meta == 1;
    }

    @Override
    public TileEntity createTileEntity(World world, int meta) {
        return meta == 1 ? new TileEmberLens() : null;
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer player, int s, float hx, float hy,
        float hz) {
        if (w.getBlockMetadata(x, y, z) != 1 || player.getHeldItem() != null) return false;
        if (!w.isRemote) {
            TileEntity te = w.getTileEntity(x, y, z);
            if (te instanceof TileEmberLens) player.addChatMessage(
                new ChatComponentTranslation(
                    "valiersorcery.lens.ember",
                    (int) ((TileEmberLens) te).getEmber(),
                    (int) TileEmberLens.CAPACITY));
        }
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < NAMES.length; i++) list.add(new ItemStack(item, 1, i));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        top = new IIcon[NAMES.length];
        side = new IIcon[NAMES.length];
        for (int i = 0; i < NAMES.length; i++) {
            top[i] = reg.registerIcon("valiermagic:sorcery/" + NAMES[i] + "_top");
            side[i] = reg.registerIcon("valiermagic:sorcery/" + NAMES[i] + "_side");
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int face, int meta) {
        int m = meta >= 0 && meta < NAMES.length ? meta : 0;
        return face < 2 ? top[m] : side[m];
    }

    @Override
    @SideOnly(Side.CLIENT)
    public int getRenderBlockPass() {
        return 1;
    }

    /** The lens's item names carry the kind. */
    public static class LensItem extends net.minecraft.item.ItemBlock {

        public LensItem(Block block) {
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
            int m = stack.getItemDamage();
            return "tile.valiersorcery." + NAMES[m >= 0 && m < NAMES.length ? m : 0];
        }
    }
}
