package com.valier.magic.sorcery.test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidContainerRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import com.mojang.authlib.GameProfile;
import com.valier.magic.compat.ValierTweaks;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.fluid.SorceryFluids;
import com.valier.magic.sorcery.item.ItemComponent;
import com.valier.magic.sorcery.item.ItemRockCrystal;
import com.valier.magic.sorcery.machine.TileLightwell;
import com.valier.magic.test.SelfTestStep;

import cpw.mods.fml.common.Loader;

/**
 * {@code vmagic selftest sorcery.lightwell}: three Lightwells at y 200 at midnight.
 * <ol>
 * <li>Open sky, an aquamarine put in by a hopper-like insert from the top: it makes liquid starlight from the night's
 * starlight and uses up the aquamarine's 250 mB charge; a Valier fluid pipe (with Valier Tweaks) carries it into a GT
 * tank.</li>
 * <li>Under a roof, a rock crystal and 30 starlight fed through the starlight API: it makes 20 mB per starlight from
 * the
 * fed starlight alone.</li>
 * <li>No catalyst: it makes nothing (and sleeps).</li>
 * </ol>
 * Also: the bucket holds 1000 mB, pipes can't push fluid in, catalysts only go in from the top and sides, and the
 * Starmetal chemical bath recipe exists.
 */
final class LightwellTest extends SelfTestStep {

    static final UUID OWNER = UUID.fromString("5e1f7e57-0000-4000-8000-0000000017e1");
    WorldServer w;
    int x0, z0, y = 200;
    long time;
    TileLightwell open, roofed, empty;
    TileEntity tank;
    final List<int[]> placed = new ArrayList<>();
    boolean pipeSkip;

    @Override
    public void begin() throws Exception {
        w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 62, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 2, cz + 2);
        x0 = (cx << 4) + 6;
        z0 = (cz << 4) + 4;
        time = w.getWorldTime();
        SkyTest.clearWeather(w);
        w.setWorldTime(18000);
        for (int dx = -3; dx <= 6; dx++) for (int dz = -1; dz <= 10; dz++)
            for (int yy = y - 1; yy <= y + 4; yy++) w.setBlockToAir(x0 + dx, yy, z0 + dz);

        open = well(x0, z0);
        ItemStack aqua = ItemComponent.make(ItemComponent.AQUAMARINE, 1);
        check(
            open.canInsertItem(0, aqua, 1) && !open.canInsertItem(0, aqua, 0)
                && !open.canInsertItem(0, new ItemStack(Blocks.dirt), 1),
            "catalysts go in from the top and sides only, and only crystals or aquamarine");
        open.setInventorySlotContents(0, aqua);
        check(open.fill(ForgeDirection.UP, SorceryFluids.stack(100), true) == 0, "nothing can push fluid into it");

        roofed = well(x0, z0 + 4);
        put(x0, y + 2, z0 + 4, Blocks.stone);
        roofed.setInventorySlotContents(
            0,
            ItemRockCrystal.withProps(new ItemStack(SorceryItems.rockCrystal), new ItemRockCrystal.Props(200, 50, 0)));
        check(
            roofed.getStarlightStorage(ForgeDirection.UP)
                .addStarlight(30, false) == 30,
            "it takes 30 starlight through the API");

        empty = well(x0, z0 + 8);

        if (!Loader.isModLoaded("miscutils") || !ValierTweaks.loaded()) {
            log("GT++ or Valier Tweaks missing: the pipe rig is skipped");
            pipeSkip = true;
        } else {
            FakePlayer p = FakePlayerFactory.get(w, new GameProfile(OWNER, "vsorcery_lightwell"));
            put(x0 + 2, y - 1, z0, Blocks.stone);
            new ItemStack(gregtech.api.GregTechAPI.sBlockMachines, 1, 817)
                .tryPlaceItemIntoWorld(p, w, x0 + 2, y - 1, z0, 1, 0.5f, 1f, 0.5f);
            placed.add(new int[] { x0 + 2, y, z0 });
            tank = w.getTileEntity(x0 + 2, y, z0);
            TileEntity pipe = ValierTweaks.pipe(w, x0 + 1, y, z0, true, 0, OWNER);
            placed.add(new int[] { x0 + 1, y, z0 });
            boolean faces = ValierTweaks.face(pipe, ForgeDirection.WEST, "EXTRACT", null, 0)
                && ValierTweaks.face(pipe, ForgeDirection.EAST, "INSERT", null, 0);
            check(tank instanceof IFluidHandler && faces, "a Valier fluid pipe joins the Lightwell to a GT tank");
        }
    }

    TileLightwell well(int x, int z) {
        put(x, y, z, SorceryBlocks.lightwell);
        return (TileLightwell) w.getTileEntity(x, y, z);
    }

    void put(int x, int yy, int z, net.minecraft.block.Block b) {
        w.setBlock(x, yy, z, b, 0, 3);
        placed.add(new int[] { x, yy, z });
    }

    static int fluidIn(TileEntity te) {
        if (!(te instanceof IFluidHandler)) return -1;
        int n = 0;
        FluidTankInfo[] infos = ((IFluidHandler) te).getTankInfo(ForgeDirection.UNKNOWN);
        if (infos != null) for (FluidTankInfo i : infos) {
            if (i != null && i.fluid != null && i.fluid.getFluid() == SorceryFluids.liquidStarlight)
                n += i.fluid.amount;
        }
        return n;
    }

    @Override
    public void tick(int t) throws Exception {
        SelfTest.load(w, (x0 >> 4) - 1, (z0 >> 4) - 1, (x0 >> 4) + 2, (z0 >> 4) + 2);
        w.setWorldTime(18000);
        if (t < 200) return;
        check(
            open.made > 0 && open.lastGather > 0,
            "under the night sky it makes liquid starlight (" + open.made
                + " mB, "
                + String.format("%.3f", open.lastGather)
                + " starlight a tick)");
        check(open.made <= 250 && open.getStackInSlot(0) == null, "an aquamarine gives at most 250 mB and is used up");
        if (!pipeSkip)
            check(fluidIn(tank) > 0, "the Valier fluid pipe carried it into the GT tank (" + fluidIn(tank) + " mB)");
        check(
            roofed.lastGather == 0 && roofed.made == 600 && roofed.fed.getStarlight() < 1e-9,
            "under a roof it makes 20 mB per fed starlight (" + roofed.made + " mB from 30 starlight)");
        FluidStack out = roofed.drain(ForgeDirection.NORTH, 100, true);
        check(
            out != null && out.amount == 100 && out.getFluid() == SorceryFluids.liquidStarlight,
            "liquid starlight drains out on any side");
        check(empty.made == 0, "without a catalyst it makes nothing");
        FluidStack inBucket = FluidContainerRegistry.getFluidForFilledItem(new ItemStack(SorceryFluids.bucket));
        check(
            inBucket != null && inBucket.amount == 1000 && inBucket.getFluid() == SorceryFluids.liquidStarlight,
            "a bucket holds 1000 mB");
        if (Loader.isModLoaded("gregtech"))
            check(Gt.bath(), "the chemical bath turns iron dust and liquid starlight into Starmetal dust");
        done();
    }

    @Override
    public int timeoutTicks() {
        return 600;
    }

    @Override
    public void cleanup() {
        if (w == null) return;
        for (int i = placed.size() - 1; i >= 0; i--) {
            int[] b = placed.get(i);
            w.setBlockToAir(b[0], b[1], b[2]);
        }
        w.setWorldTime(time);
    }

    static final class Gt {

        static boolean bath() {
            ItemStack starmetal = com.valier.magic.material.MagicMaterials
                .get(com.valier.magic.material.MagicMaterial.STARMETAL, gregtech.api.enums.OrePrefixes.dust, 1);
            if (starmetal == null) return false;
            for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.chemicalBathRecipes.getAllRecipes()) {
                if (r.mOutputs == null || r.mOutputs.length == 0 || r.mOutputs[0] == null || r.mFluidInputs == null)
                    continue;
                if (r.mOutputs[0].getItem() != starmetal.getItem()
                    || r.mOutputs[0].getItemDamage() != starmetal.getItemDamage()) continue;
                for (FluidStack f : r.mFluidInputs)
                    if (f != null && f.getFluid() == SorceryFluids.liquidStarlight) return true;
            }
            return false;
        }
    }
}
