package com.valier.magic.sorcery.fluid;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.init.Items;
import net.minecraft.item.ItemBucket;
import net.minecraft.item.ItemStack;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.fluids.BlockFluidClassic;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.magic.sorcery.SorceryItems;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Liquid starlight: a Forge fluid ({@code liquidstarlight}) with a glowing fluid block and a bucket, so GregTech cells,
 * tanks and machines and Valier fluid pipes all handle it. Made in the Lightwell; Starmetal is bathed in it.
 */
public final class SorceryFluids {

    private SorceryFluids() {}

    public static Fluid liquidStarlight;
    public static Block block;
    public static ItemBucket bucket;

    /** preInit, before any recipe uses it. */
    public static void register() {
        Fluid f = new Fluid("liquidstarlight").setLuminosity(15)
            .setDensity(1000)
            .setViscosity(900)
            .setTemperature(260)
            .setUnlocalizedName("valiersorcery.liquidstarlight");
        if (!FluidRegistry.registerFluid(f)) f = FluidRegistry.getFluid("liquidstarlight");
        liquidStarlight = f;
        block = new BlockLiquidStarlight(liquidStarlight);
        GameRegistry.registerBlock(block, "liquid_starlight");
        liquidStarlight.setBlock(block);
        bucket = new ItemBucket(block);
        bucket.setUnlocalizedName("valiersorcery.starlight_bucket")
            .setTextureName("valiermagic:sorcery/starlight_bucket")
            .setContainerItem(Items.bucket)
            .setCreativeTab(SorceryItems.TAB);
        GameRegistry.registerItem(bucket, "starlight_bucket");
        FluidContainerRegistry.registerFluidContainer(
            new FluidStack(liquidStarlight, FluidContainerRegistry.BUCKET_VOLUME),
            new ItemStack(bucket),
            new ItemStack(Items.bucket));
        MinecraftForge.EVENT_BUS.register(new Buckets());
    }

    public static FluidStack stack(int mB) {
        return new FluidStack(liquidStarlight, mB);
    }

    /** The fluid's block: glows, flows like water, a little slower. */
    public static final class BlockLiquidStarlight extends BlockFluidClassic {

        public BlockLiquidStarlight(Fluid fluid) {
            super(fluid, Material.water);
            setBlockName("valiersorcery.liquid_starlight");
            setLightLevel(1.0F);
            setQuantaPerBlock(6);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            blockIcon = reg.registerIcon("valiermagic:sorcery/liquid_starlight_still");
            net.minecraft.util.IIcon flow = reg.registerIcon("valiermagic:sorcery/liquid_starlight_flow");
            getFluid().setIcons(blockIcon, flow);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public net.minecraft.util.IIcon getIcon(int side, int meta) {
            return side < 2 ? getFluid().getStillIcon() : getFluid().getFlowingIcon();
        }
    }

    /** An empty bucket on a liquid starlight source picks it up. */
    public static final class Buckets {

        @SubscribeEvent
        public void onFill(FillBucketEvent e) {
            MovingObjectPosition t = e.target;
            if (t == null || t.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) return;
            World w = e.world;
            if (w.getBlock(t.blockX, t.blockY, t.blockZ) != block
                || w.getBlockMetadata(t.blockX, t.blockY, t.blockZ) != 0) return;
            w.setBlockToAir(t.blockX, t.blockY, t.blockZ);
            e.result = new ItemStack(bucket);
            e.setResult(Event.Result.ALLOW);
        }
    }
}
