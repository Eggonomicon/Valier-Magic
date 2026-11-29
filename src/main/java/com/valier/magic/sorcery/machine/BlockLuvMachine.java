package com.valier.magic.sorcery.machine;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.fluid.SorceryFluids;
import com.valier.magic.sorcery.item.ItemRockCrystal;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Valier Sorcery's LuV machines: meta 0 the Crystal Growth Pool, meta 1 the Observatory.
 * <ul>
 * <li>Pool: right-click with a crystal or gem lays it in; with a bucket of liquid starlight fills it; with an empty
 * hand takes the crystal (or, sneaking, shows how it grows).</li>
 * <li>Observatory: right-click with an empty hand at night to learn tonight's constellations; with paper, feeds it;
 * sneaking with an empty hand takes the charts.</li>
 * </ul>
 */
public class BlockLuvMachine extends BlockContainer implements com.valier.magic.sorcery.machine.StarModel.Block {

    @Override
    public String starModel(int meta) {
        return meta == 1 ? "observatory" : "crystal_pool";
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

    public static final int POOL = 0, OBSERVATORY = 1;
    static final String[] NAMES = { "crystal_pool", "observatory" };
    @SideOnly(Side.CLIENT)
    private IIcon[] top, side, bottom;

    public BlockLuvMachine() {
        super(Material.rock);
        setHardness(4F);
        setResistance(30F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 2);
        setLightLevel(0.5F);
        setBlockName("valiersorcery.luv_machine");
        setCreativeTab(SorceryItems.TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return meta == OBSERVATORY ? new TileObservatory() : new TileCrystalPool();
    }

    @Override
    public int damageDropped(int meta) {
        return meta;
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer player, int s, float hx, float hy,
        float hz) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (w.isRemote) return te instanceof TileCrystalPool || te instanceof TileObservatory;
        ItemStack held = player.getHeldItem();
        if (te instanceof TileCrystalPool) {
            TileCrystalPool p = (TileCrystalPool) te;
            if (held != null && held.getItem() == SorceryFluids.bucket) {
                if (p.fill(ForgeDirection.UNKNOWN, SorceryFluids.stack(1000), false) == 1000) {
                    p.fill(ForgeDirection.UNKNOWN, SorceryFluids.stack(1000), true);
                    if (!player.capabilities.isCreativeMode) player.inventory
                        .setInventorySlotContents(player.inventory.currentItem, new ItemStack(Items.bucket));
                }
                return true;
            }
            if (held != null && TileCrystalPool.growable(held) && p.crystal() == null) {
                p.setInventorySlotContents(0, held.splitStack(1));
                return true;
            }
            if (held != null) return false;
            if (player.isSneaking() && com.valier.magic.sorcery.socket.SorceryTraits.isPart(p.crystal())) {
                player.addChatMessage(
                    new ChatComponentTranslation(
                        "valiersorcery.pool.part",
                        p.tank.getFluidAmount(),
                        TileCrystalPool.TANK,
                        p.crystal()
                            .getDisplayName(),
                        com.valier.magic.sorcery.socket.SorceryTraits.starlit(p.crystal()),
                        com.valier.magic.sorcery.socket.SorceryTraits.POOL_MAX));
                return true;
            }
            if (player.isSneaking() || p.crystal() == null) {
                ItemRockCrystal.Props c = ItemRockCrystal.get(p.crystal());
                player.addChatMessage(
                    new ChatComponentTranslation(
                        "valiersorcery.pool.status",
                        p.tank.getFluidAmount(),
                        TileCrystalPool.TANK,
                        c == null ? 0 : c.size,
                        c == null ? 0 : c.purity,
                        c == null ? 0 : c.cut));
                return true;
            }
            ItemStack c = p.decrStackSize(0, 1);
            if (!player.inventory.addItemStackToInventory(c)) player.dropPlayerItemWithRandomChoice(c, false);
            return true;
        }
        if (te instanceof TileObservatory) {
            TileObservatory o = (TileObservatory) te;
            if (held != null && held.getItem() == Items.paper) {
                ItemStack in = o.getStackInSlot(TileObservatory.PAPER);
                int room = in == null ? 64 : 64 - in.stackSize;
                int n = Math.min(room, held.stackSize);
                if (n > 0) {
                    o.setInventorySlotContents(
                        TileObservatory.PAPER,
                        new ItemStack(Items.paper, (in == null ? 0 : in.stackSize) + n));
                    held.stackSize -= n;
                }
                return true;
            }
            if (held != null) return false;
            if (player.isSneaking()) {
                ItemStack out = o.getStackInSlot(TileObservatory.OUT);
                if (out != null) {
                    o.setInventorySlotContents(TileObservatory.OUT, null);
                    if (!player.inventory.addItemStackToInventory(out))
                        player.dropPlayerItemWithRandomChoice(out, false);
                }
                return true;
            }
            int found = o.look(player);
            player
                .addChatMessage(
                    new ChatComponentTranslation(
                        found == -1 ? "valiersorcery.observatory.no_sky"
                            : found == -2 ? "valiersorcery.observatory.no_starlight"
                                : "valiersorcery.observatory.looked",
                        Math.max(0, found)));
            return true;
        }
        return false;
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof net.minecraft.inventory.IInventory) {
            net.minecraft.inventory.IInventory inv = (net.minecraft.inventory.IInventory) te;
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack s = inv.getStackInSlotOnClosing(i);
                if (s != null) w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 0.5, z + 0.5, s));
            }
        }
        super.breakBlock(w, x, y, z, b, meta);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        list.add(new ItemStack(item, 1, POOL));
        list.add(new ItemStack(item, 1, OBSERVATORY));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        top = new IIcon[2];
        side = new IIcon[2];
        bottom = new IIcon[2];
        for (int i = 0; i < 2; i++) {
            top[i] = reg.registerIcon("valiermagic:sorcery/" + NAMES[i] + "_top");
            side[i] = reg.registerIcon("valiermagic:sorcery/" + NAMES[i] + "_side");
            bottom[i] = reg.registerIcon("valiermagic:sorcery/" + NAMES[i] + "_bottom");
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int face, int meta) {
        int m = meta == OBSERVATORY ? 1 : 0;
        return face == 1 ? top[m] : face == 0 ? bottom[m] : side[m];
    }

    public static class MachineItem extends ItemBlock {

        public MachineItem(Block b) {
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
            return "tile.valiersorcery." + NAMES[stack.getItemDamage() == OBSERVATORY ? 1 : 0];
        }
    }
}
