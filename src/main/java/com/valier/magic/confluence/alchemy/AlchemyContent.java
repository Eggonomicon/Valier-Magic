package com.valier.magic.confluence.alchemy;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.IFluidContainerItem;

import com.valier.magic.ValierMagic;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.tile.TileBase;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The elixirs' content (1.2): the 80 essences, the Ampoule, the oils, the Conjoining Vessel and the Vapour Censer. */
public final class AlchemyContent {

    private AlchemyContent() {}

    public static Item ampoule, oil;
    public static Block vessel, censer;

    /** preInit. */
    public static void register() {
        Essences.register();
        ampoule = tab(Content.item(new ItemAmpoule()));
        oil = tab(Content.item(new Oils.ItemOil()));
        vessel = tab(Content.block(new BlockAlchemy("conjoining_vessel", false), null));
        censer = tab(Content.block(new BlockAlchemy("vapour_censer", true), null));
        GameRegistry.registerTileEntity(AlchemyTiles.Vessel.class, ValierMagic.MODID + ".conjoining_vessel");
        GameRegistry.registerTileEntity(AlchemyTiles.Censer.class, ValierMagic.MODID + ".vapour_censer");
        MinecraftForge.EVENT_BUS.register(Oils.EVENTS);
        EmbersCrops.register();
        EmberDistillation.register();
    }

    static Item tab(Item i) {
        i.setCreativeTab(ConfluenceContent.TAB);
        return i;
    }

    static Block tab(Block b) {
        b.setCreativeTab(ConfluenceContent.TAB);
        return b;
    }

    /** The Vessel or the Censer. Right-click with an Ampoule to fill it (Vessel) or pour it in (Censer). */
    public static final class BlockAlchemy extends BlockContainer {

        @Override
        public boolean isOpaqueCube() {
            return false; // its model doesn't fill the cell
        }

        @Override
        public int getRenderType() {
            return com.valier.magic.confluence.ArtHooks.renderType();
        }

        final boolean censer;
        final String name;
        private IIcon top, side;

        BlockAlchemy(String name, boolean censer) {
            super(Material.iron);
            this.name = name;
            this.censer = censer;
            setBlockName("valiermagic." + name);
            setLightOpacity(255); // light as the full cube it was
            useNeighborBrightness = true;
            setHardness(3f);
            setResistance(15f);
            setStepSound(soundTypeMetal);
            setHarvestLevel("pickaxe", 1);
            setLightLevel(censer ? 0.6f : 0.3f);
        }

        @Override
        public TileEntity createNewTileEntity(World w, int meta) {
            return censer ? new AlchemyTiles.Censer() : new AlchemyTiles.Vessel();
        }

        @Override
        public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase by, ItemStack s) {
            if (by instanceof EntityPlayer p && w.getTileEntity(x, y, z) instanceof TileBase t)
                t.owner = p.getUniqueID();
        }

        @Override
        public void onNeighborBlockChange(World w, int x, int y, int z, Block b) {
            if (w.getTileEntity(x, y, z) instanceof TileBase t) t.neighborChanged();
        }

        @Override
        public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
            float hz) {
            ItemStack held = p.getHeldItem();
            if (held == null) return false;
            if (w.isRemote) return true;
            TileEntity te = w.getTileEntity(x, y, z);
            if (held.getItem() instanceof IFluidContainerItem c) {
                if (te instanceof AlchemyTiles.Vessel v) {
                    FluidStack d = v.out.getFluid();
                    if (d == null || Essences.of(d) == null) return true;
                    int n = c.fill(held, d.copy(), true);
                    if (n > 0) v.drain(ForgeDirection.UNKNOWN, n, true);
                } else if (te instanceof AlchemyTiles.Censer k) {
                    FluidStack f = c.getFluid(held);
                    if (f == null) return true;
                    int n = k.fill(ForgeDirection.UNKNOWN, f.copy(), true);
                    if (n > 0) c.drain(held, n, true);
                }
                return true;
            }
            if (te instanceof AlchemyTiles.Vessel v && AlchemyTiles.saltAspect(held) != null) {
                ItemStack left = v.insert(held);
                p.inventory.setInventorySlotContents(p.inventory.currentItem, left);
                return true;
            }
            return false;
        }

        @Override
        public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
            if (!w.isRemote && w.getTileEntity(x, y, z) instanceof IInventory inv)
                for (int i = 0; i < inv.getSizeInventory(); i++) if (inv.getStackInSlot(i) != null)
                    w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 0.5, z + 0.5, inv.getStackInSlot(i)));
            super.breakBlock(w, x, y, z, b, meta);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            top = reg.registerIcon("valiermagic:confluence/" + name + "_top");
            side = reg.registerIcon("valiermagic:confluence/" + name + "_side");
            blockIcon = side;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int s, int meta) {
            return s < 2 ? top : side;
        }
    }

    /** Client: the essence and Muddied Essence icons on the block atlas (grey, tinted by each fluid's colour). */
    @SideOnly(Side.CLIENT)
    public static final class Icons {

        @cpw.mods.fml.common.eventhandler.SubscribeEvent
        public void stitch(net.minecraftforge.client.event.TextureStitchEvent.Pre e) {
            if (e.map.getTextureType() != 0) return;
            IIcon still = e.map.registerIcon("valiermagic:confluence/essence_still"),
                flow = e.map.registerIcon("valiermagic:confluence/essence_flow");
            Essences.setIcons(still, flow);
            for (net.minecraftforge.fluids.Fluid f : EmberDistillation.all()) f.setIcons(still, flow);
            com.valier.magic.confluence.athanor.AthanorContent.muddied.setIcons(
                e.map.registerIcon("valiermagic:confluence/muddied_essence_still"),
                e.map.registerIcon("valiermagic:confluence/muddied_essence_flow"));
        }
    }
}
