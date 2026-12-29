package com.valier.magic.confluence.athanor;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.valier.magic.ValierMagic;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.block.ItemBlockNamed;
import com.valier.magic.embers.Content;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** The Athanor's blocks: casing, the 13 coils, the controller and the hatches. */
public final class AthanorContent {

    private AthanorContent() {}

    public static Block casing, coil, controller, hatch, testLens;
    public static Item anima, emberglass, kindledCore;
    /** Muddied Essence: what an essence Conjunction leaves when its power is cut; calcines back into salts. */
    public static net.minecraftforge.fluids.Fluid muddied;

    /** The coils by GT age (meta = age - 1), named after each age's Valier alloy. */
    public static final String[] COILS = { "dawnstone", "duskmetal", "starmetal", "sunsteel", "astralite", "dawnforged",
        "nova", "eventide", "cosmic_sunsteel", "starforged", "transcendent", "spacetime", "confluent" };
    /** Hatch metas. */
    public static final String[] HATCHES = { "item_in", "item_out", "fluid_in", "fluid_out", "ember", "kindling" };

    public static void register() {
        casing = tab(Content.block(new BlockPart("athanor_casing", Material.iron, "athanor_casing"), null));
        coil = tab(Content.block(new BlockCoil("athanor_coil"), ItemBlockNamed.class));
        controller = tab(Content.block(new BlockController("athanor"), null));
        hatch = tab(Content.block(new BlockHatch(), ItemBlockNamed.class));
        anima = tab(
            Content.item(
                new Item().setUnlocalizedName("valiermagic.anima")
                    .setTextureName("valiermagic:confluence/anima")));
        emberglass = tab(
            Content.item(
                new Item().setUnlocalizedName("valiermagic.emberglass")
                    .setTextureName("valiermagic:confluence/emberglass")));
        kindledCore = tab(Content.item(new com.valier.magic.confluence.item.ItemMeta("kindled_core", "core_", COILS) {

            @Override
            @SuppressWarnings({ "rawtypes", "unchecked" })
            public void addInformation(ItemStack st, net.minecraft.entity.player.EntityPlayer p, List lines,
                boolean adv) {
                String a = st.hasTagCompound() ? st.getTagCompound()
                    .getString("Aspect") : "";
                if (!a.isEmpty()) lines.add(
                    net.minecraft.util.StatCollector.translateToLocalFormatted(
                        "valiermagic.athanor.core.aspect",
                        net.minecraft.util.StatCollector.translateToLocal("valiermagic.aspect." + a)));
            }
        }));
        net.minecraftforge.fluids.Fluid mud = new net.minecraftforge.fluids.Fluid("muddied_essence").setDensity(1200)
            .setViscosity(2000)
            .setUnlocalizedName("valiermagic.muddied_essence");
        if (!net.minecraftforge.fluids.FluidRegistry.registerFluid(mud))
            mud = net.minecraftforge.fluids.FluidRegistry.getFluid("muddied_essence");
        muddied = mud;
        if (com.valier.magic.test.SelfTests.ENABLED) {
            testLens = tab(Content.block(new BlockTestLens(), null));
            GameRegistry.registerTileEntity(TestLens.class, ValierMagic.MODID + ".athanor_test_lens");
        }
        GameRegistry.registerTileEntity(TileAthanor.class, ValierMagic.MODID + ".athanor");
        GameRegistry.registerTileEntity(AthanorHatches.Bus.class, ValierMagic.MODID + ".athanor_bus");
        GameRegistry.registerTileEntity(AthanorHatches.Tank.class, ValierMagic.MODID + ".athanor_tank");
        GameRegistry.registerTileEntity(AthanorHatches.EmberHatch.class, ValierMagic.MODID + ".athanor_ember_hatch");
        GameRegistry
            .registerTileEntity(AthanorHatches.KindlingHatch.class, ValierMagic.MODID + ".athanor_kindling_hatch");
    }

    static Block tab(Block b) {
        b.setCreativeTab(ConfluenceContent.TAB);
        return b;
    }

    /** A part of the structure: tells the controllers near it when it is placed or broken. */
    public static class BlockPart extends Block {

        @Override
        public boolean isOpaqueCube() {
            return false; // its model doesn't fill the cell
        }

        @Override
        public int getRenderType() {
            return com.valier.magic.confluence.ArtHooks.renderType();
        }

        public BlockPart(String name, Material m, String texture) {
            super(m);
            setBlockName("valiermagic." + name);
            setLightOpacity(255); // light as the full cube it was
            useNeighborBrightness = true;
            setBlockTextureName("valiermagic:confluence/" + texture);
            setHardness(4f);
            setResistance(20f);
            setStepSound(soundTypeMetal);
            setHarvestLevel("pickaxe", 1);
        }

        @Override
        public void onBlockAdded(World w, int x, int y, int z) {
            AthanorIndex.partChanged(w, x, y, z);
        }

        @Override
        public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
            super.breakBlock(w, x, y, z, b, meta);
            AthanorIndex.partChanged(w, x, y, z);
        }
    }

    /** The coils, one per GT age. */
    public static final class BlockCoil extends BlockPart {

        private IIcon[] icons;

        public BlockCoil(String name) {
            super(name, Material.iron, "athanor_coil_dawnstone");
            setLightLevel(0.4f);
        }

        @Override
        public int damageDropped(int meta) {
            return meta;
        }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({ "rawtypes", "unchecked" })
        public void getSubBlocks(Item item, CreativeTabs tab, List list) {
            for (int i = 0; i < COILS.length; i++) list.add(new ItemStack(item, 1, i));
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            icons = new IIcon[COILS.length];
            for (int i = 0; i < COILS.length; i++)
                icons[i] = reg.registerIcon("valiermagic:confluence/athanor_coil_" + COILS[i]);
            blockIcon = icons[0];
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) {
            return icons[Math.min(meta, icons.length - 1)];
        }
    }

    /** The controller: faces the player who places it; the structure lies behind it. */
    public static final class BlockController extends BlockContainer {

        @Override
        public boolean isOpaqueCube() {
            return false; // its model doesn't fill the cell
        }

        @Override
        public int getRenderType() {
            return com.valier.magic.confluence.ArtHooks.renderType();
        }

        private IIcon front, side;

        public BlockController(String name) {
            super(Material.iron);
            setBlockName("valiermagic." + name);
            setLightOpacity(255); // light as the full cube it was
            useNeighborBrightness = true;
            setHardness(4f);
            setResistance(20f);
            setStepSound(soundTypeMetal);
            setHarvestLevel("pickaxe", 1);
            setLightLevel(0.5f);
        }

        @Override
        public TileEntity createNewTileEntity(World w, int meta) {
            return new TileAthanor();
        }

        @Override
        public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase by, ItemStack s) {
            int l = MathHelper.floor_double(by.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
            int facing = l == 0 ? 2 : l == 1 ? 5 : l == 2 ? 3 : 4; // faces the player
            w.setBlockMetadataWithNotify(x, y, z, facing, 2);
            if (w.getTileEntity(x, y, z) instanceof TileAthanor t) {
                if (by instanceof net.minecraft.entity.player.EntityPlayer p) t.owner = p.getUniqueID();
                t.structureChanged();
            }
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            front = reg.registerIcon("valiermagic:confluence/athanor_front");
            side = reg.registerIcon("valiermagic:confluence/athanor_casing");
            blockIcon = side;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int s, int meta) {
            int f = meta >= 2 && meta <= 5 ? meta : 3;
            return s == f ? front : side;
        }
    }

    /** The hatches (meta: item in, item out, fluid in, fluid out, ember, kindling). */
    public static final class BlockHatch extends BlockContainer {

        @Override
        public boolean isOpaqueCube() {
            return false; // its model doesn't fill the cell
        }

        @Override
        public int getRenderType() {
            return com.valier.magic.confluence.ArtHooks.renderType();
        }

        private IIcon[] icons;

        public BlockHatch() {
            super(Material.iron);
            setBlockName("valiermagic.athanor_hatch");
            setLightOpacity(255); // light as the full cube it was
            useNeighborBrightness = true;
            setHardness(4f);
            setResistance(20f);
            setStepSound(soundTypeMetal);
            setHarvestLevel("pickaxe", 1);
        }

        @Override
        public TileEntity createNewTileEntity(World w, int meta) {
            switch (meta) {
                case 0:
                    return new AthanorHatches.Bus(false);
                case 1:
                    return new AthanorHatches.Bus(true);
                case 2:
                    return new AthanorHatches.Tank(false);
                case 3:
                    return new AthanorHatches.Tank(true);
                case 4:
                    return new AthanorHatches.EmberHatch();
                default:
                    return new AthanorHatches.KindlingHatch();
            }
        }

        @Override
        public int damageDropped(int meta) {
            return meta;
        }

        @Override
        public void onBlockAdded(World w, int x, int y, int z) {
            super.onBlockAdded(w, x, y, z);
            AthanorIndex.partChanged(w, x, y, z);
        }

        @Override
        public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
            if (!w.isRemote && w.getTileEntity(x, y, z) instanceof IInventory inv)
                for (int i = 0; i < inv.getSizeInventory(); i++) if (inv.getStackInSlot(i) != null)
                    w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 0.5, z + 0.5, inv.getStackInSlot(i)));
            super.breakBlock(w, x, y, z, b, meta);
            AthanorIndex.partChanged(w, x, y, z);
        }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({ "rawtypes", "unchecked" })
        public void getSubBlocks(Item item, CreativeTabs tab, List list) {
            for (int i = 0; i < HATCHES.length; i++) list.add(new ItemStack(item, 1, i));
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            icons = new IIcon[HATCHES.length];
            for (int i = 0; i < HATCHES.length; i++)
                icons[i] = reg.registerIcon("valiermagic:confluence/athanor_hatch_" + HATCHES[i]);
            blockIcon = icons[0];
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) {
            return icons[Math.min(meta, icons.length - 1)];
        }
    }

    static Item tab(Item i) {
        i.setCreativeTab(ConfluenceContent.TAB);
        return i;
    }

    /** Self-tests only: a starlight hatch with a plain store, until Sorcery's Starlight Lens Hatch is in the build. */
    public static final class BlockTestLens extends BlockContainer {

        public BlockTestLens() {
            super(Material.glass);
            setBlockName("valiermagic.athanor_test_lens");
            setBlockTextureName("valiermagic:confluence/athanor_hatch_item_in");
        }

        @Override
        public TileEntity createNewTileEntity(World w, int meta) {
            return new TestLens();
        }

        @Override
        public void onBlockAdded(World w, int x, int y, int z) {
            super.onBlockAdded(w, x, y, z);
            AthanorIndex.partChanged(w, x, y, z);
        }
    }

    public static final class TestLens extends TileEntity
        implements IAthanorHatch, com.valier.magic.energy.starlight.IStarlightHandler {

        public final com.valier.magic.energy.starlight.StarlightStorage store = new com.valier.magic.energy.starlight.StarlightStorage(
            1e12);

        @Override
        public Kind hatchKind() {
            return Kind.STARLIGHT;
        }

        @Override
        public com.valier.magic.energy.starlight.IStarlightStorage getStarlightStorage(
            net.minecraftforge.common.util.ForgeDirection side) {
            return store;
        }

        @Override
        public boolean canUpdate() {
            return false;
        }
    }

    /** True if the block at (x, y, z) is a part of an Athanor (casing, coil or hatch). */
    public static boolean isPart(IBlockAccess w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        return b == casing || b == coil || b == hatch;
    }
}
