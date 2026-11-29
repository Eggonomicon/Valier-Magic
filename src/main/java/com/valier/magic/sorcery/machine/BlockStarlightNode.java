package com.valier.magic.sorcery.machine;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.valier.magic.sorcery.SorceryItems;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The starlight network's blocks (IV): meta 0 the Starlight Collector, meta 1 the Starlight Relay. Right-click with an
 * empty hand: what it holds, gives and reaches.
 */
public class BlockStarlightNode extends BlockContainer implements StarModel.Block {

    @Override
    public String starModel(int meta) {
        return meta == ARRAY ? "celestial_array" : meta == RELAY ? "starlight_relay" : "starlight_collector";
    }

    @Override
    public int getRenderType() {
        return StarModel.renderType();
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    public static final int COLLECTOR = 0, RELAY = 1, ARRAY = 2;
    /** (meta 2, UHV: the Celestial Array.) */
    @SideOnly(Side.CLIENT)
    private IIcon[] top, side;

    public BlockStarlightNode() {
        super(Material.glass);
        setHardness(2.0F);
        setResistance(15F);
        setStepSound(soundTypeGlass);
        setHarvestLevel("pickaxe", 2);
        setLightLevel(0.8F);
        setBlockName("valiersorcery.starlight_node");
        setCreativeTab(SorceryItems.TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return meta == RELAY ? new TileStarlightRelay()
            : meta == ARRAY ? new TileCelestialArray() : new TileStarlightCollector();
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public int getRenderBlockPass() {
        return 1;
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer player, int s, float hx, float hy,
        float hz) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileStarlightNode) || player.getHeldItem() != null) return false;
        if (w.isRemote) return true;
        TileStarlightNode n = (TileStarlightNode) te;
        player.addChatMessage(
            new ChatComponentTranslation(
                "valiersorcery.node.status",
                (int) n.store.getStarlight(),
                (int) n.store.getMaxStarlight(),
                n.targetCount,
                n.range(),
                (int) n.lastSent));
        return true;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item, 1, COLLECTOR));
        list.add(new ItemStack(item, 1, RELAY));
        list.add(new ItemStack(item, 1, ARRAY));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        String[] names = { "starlight_collector", "starlight_relay", "celestial_array" };
        top = new IIcon[3];
        side = new IIcon[3];
        for (int k = 0; k < 3; k++) {
            top[k] = reg.registerIcon("valiermagic:sorcery/" + names[k] + "_top");
            side[k] = reg.registerIcon("valiermagic:sorcery/" + names[k] + "_side");
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int face, int meta) {
        int m = meta == RELAY ? 1 : meta == ARRAY ? 2 : 0;
        return face == 1 || face == 0 ? top[m] : side[m];
    }

    /** The item: the name carries the kind. */
    public static class NodeItem extends ItemBlock {

        public NodeItem(Block b) {
            super(b);
            setHasSubtypes(true);
            setMaxDamage(0);
        }

        @Override
        public int getMetadata(int damage) {
            return damage;
        }

        @Override
        public String getUnlocalizedName(ItemStack stack) {
            int d = stack.getItemDamage();
            return "tile.valiersorcery."
                + (d == RELAY ? "starlight_relay" : d == ARRAY ? "celestial_array" : "starlight_collector");
        }
    }
}
