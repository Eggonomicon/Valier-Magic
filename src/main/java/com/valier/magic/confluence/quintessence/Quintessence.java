package com.valier.magic.confluence.quintessence;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemStack;
import net.minecraft.util.IIcon;
import net.minecraftforge.fluids.BlockFluidClassic;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.magic.confluence.ConfluenceContent;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Quintessence, the third resource: made only by fusing ember and starlight (16 ember and 1 starlight per mB, equal
 * value). A plain Forge fluid ({@code quintessence}), so Valier pipes and barrels, GT pipes, tanks and cells and AE2
 * fluid storage carry it with no extra code; a GT Fluid Solidifier sets 144 mB into a Quintessence Crystal (Ball mold)
 * and 1,296 mB into a Quintessence Cluster (Block mold), and a Fluid Extractor melts them back at 100%. A crystal
 * counts
 * as 144 mB in every recipe: the stone and the Confluence Hatch melt crystals and clusters into the circle's tank.
 */
public final class Quintessence {

    private Quintessence() {}

    public static final int CRYSTAL = 144, CLUSTER = 1296;
    public static Fluid fluid;
    public static Block block;
    public static ItemBucket bucket;

    public static void register() {
        Fluid f = new Fluid("quintessence").setLuminosity(12)
            .setDensity(800)
            .setViscosity(1500)
            .setTemperature(330)
            .setUnlocalizedName("valiermagic.quintessence");
        if (!FluidRegistry.registerFluid(f)) f = FluidRegistry.getFluid("quintessence");
        fluid = f;
        block = new BlockQuintessence(fluid);
        GameRegistry.registerBlock(block, "quintessence");
        fluid.setBlock(block);
        bucket = new ItemBucket(block);
        bucket.setUnlocalizedName("valiermagic.quintessence_bucket")
            .setTextureName("valiermagic:confluence/quintessence_bucket")
            .setContainerItem(Items.bucket)
            .setCreativeTab(ConfluenceContent.TAB);
        GameRegistry.registerItem(bucket, "quintessence_bucket");
        FluidContainerRegistry.registerFluidContainer(
            new FluidStack(fluid, FluidContainerRegistry.BUCKET_VOLUME),
            new ItemStack(bucket),
            new ItemStack(Items.bucket));
    }

    public static FluidStack stack(int mB) {
        return new FluidStack(fluid, mB);
    }

    /** mB of Quintessence in this item (a crystal 144, a cluster 1,296), else 0. */
    public static int inItem(ItemStack s) {
        if (s == null) return 0;
        if (s.getItem() == ConfluenceContent.crystal) return CRYSTAL;
        if (s.getItem() == Item.getItemFromBlock(ConfluenceContent.cluster)) return CLUSTER;
        return 0;
    }

    /** The fluid's block: glows gold and blue, flows slowly. */
    public static final class BlockQuintessence extends BlockFluidClassic {

        public BlockQuintessence(Fluid f) {
            super(f, Material.water);
            setBlockName("valiermagic.quintessence");
            setLightLevel(0.8f);
            setQuantaPerBlock(4);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            blockIcon = reg.registerIcon("valiermagic:confluence/quintessence_still");
            IIcon flow = reg.registerIcon("valiermagic:confluence/quintessence_flow");
            getFluid().setIcons(blockIcon, flow);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) {
            return side < 2 ? getFluid().getStillIcon() : getFluid().getFlowingIcon();
        }
    }
}
