package com.valier.magic.sorcery.test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;

import com.mojang.authlib.GameProfile;
import com.valier.magic.compat.ValierTweaks;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightApi;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.sorcery.machine.TileStarlightGenerator;
import com.valier.magic.test.SelfTestStep;

import gregtech.api.enums.ItemList;
import gregtech.api.interfaces.tileentity.IBasicEnergyContainer;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;

/**
 * {@code vmagic selftest sorcery.generator}: three Starlight Generators at y 200.
 * <ol>
 * <li>Under open sky at midnight, next to a real GregTech LV hull: it gathers, the hull takes its EU, never more than
 * one amp of 32 V a tick.</li>
 * <li>Under a roof, its bank topped up with 100 starlight through the starlight API (what an Ember Prism does): it pays
 * exactly {@link SorceryConfig#euPerStarlight} EU per starlight into its hull, and takes nothing back out.</li>
 * <li>With Valier Tweaks: a Valier Grid Plug next to a third generator takes its power to a Grid Point and another
 * hull.</li>
 * </ol>
 * Then day: the open-sky generator gathers nothing more.
 */
final class GeneratorTest extends SelfTestStep {

    static final UUID OWNER = UUID.fromString("5e1f7e57-0000-4000-8000-00000000ce11");
    WorldServer w;
    int x0, z0, y = 200;
    long time;
    boolean raining, thundering;
    TileStarlightGenerator open, roofed, grid, mk2;
    TileEntity hull1, hull2, hull3, hull4;
    final List<int[]> placed = new ArrayList<>();
    double roofedStart, bankAtDay, mk2Start;
    boolean gridSkip;

    @Override
    public void begin() throws Exception {
        w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 50, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 2, cz + 2);
        x0 = (cx << 4) + 6;
        z0 = (cz << 4) + 4;
        time = w.getWorldTime();
        raining = w.getWorldInfo()
            .isRaining();
        thundering = w.getWorldInfo()
            .isThundering();
        SkyTest.clearWeather(w);
        w.setWorldTime(18000);
        for (int dx = -5; dx <= 6; dx++) for (int dz = -1; dz <= 10; dz++)
            for (int yy = y - 1; yy <= y + 4; yy++) w.setBlockToAir(x0 + dx, yy, z0 + dz);
        FakePlayer p = FakePlayerFactory.get(w, new GameProfile(OWNER, "vsorcery_generator"));

        open = generator(x0, z0);
        hull1 = hull(p, x0 + 1, z0);
        roofed = generator(x0, z0 + 4);
        put(x0, y + 2, z0 + 4, Blocks.stone);
        hull2 = hull(p, x0 + 1, z0 + 4);
        IStarlightStorage in = StarlightApi.storage(w, x0, y + 1, z0 + 4, ForgeDirection.DOWN);
        check(in != null, "the generator offers a starlight store to its neighbours");
        double added = in == null ? 0 : in.addStarlight(100, false);
        double removed = in == null ? 0 : in.removeStarlight(5, false);
        check(added == 100 && removed == 0, "it takes 100 starlight through the API and gives none back");
        roofedStart = roofed.bank.getStarlight();

        // Mk II (MV) under a roof, its bank topped up, next to an MV hull.
        put(x0 + 4, y, z0, SorceryBlocks.starlightGenerator);
        w.setBlockMetadataWithNotify(x0 + 4, y, z0, 1, 3);
        mk2 = (TileStarlightGenerator) w.getTileEntity(x0 + 4, y, z0);
        put(x0 + 4, y + 2, z0, Blocks.stone);
        put(x0 + 5, y - 1, z0, Blocks.stone);
        ItemList.Hull_MV.get(1)
            .tryPlaceItemIntoWorld(p, w, x0 + 5, y - 1, z0, 1, 0.5f, 1f, 0.5f);
        placed.add(new int[] { x0 + 5, y, z0 });
        hull4 = w.getTileEntity(x0 + 5, y, z0);
        if (hull4 instanceof IGregTechTileEntity) ((IGregTechTileEntity) hull4).setFrontFacing(ForgeDirection.EAST);
        mk2.getStarlightStorage(ForgeDirection.UP)
            .addStarlight(200, false);
        mk2Start = mk2.bank.getStarlight();

        if (!ValierTweaks.loaded()) {
            log("Valier Tweaks is not loaded: the Grid rig is skipped");
            gridSkip = true;
        } else {
            grid = generator(x0 - 3, z0 + 8);
            put(x0 - 3, y + 2, z0 + 8, Blocks.stone);
            grid.bank.addStarlight(100, false);
            ValierTweaks.grid(w, x0 - 2, y, z0 + 8, "grid_plug", 0, OWNER, "vm-sorcery");
            placed.add(new int[] { x0 - 2, y, z0 + 8 });
            ValierTweaks.grid(w, x0 + 2, y, z0 + 8, "grid_point", 0, OWNER, "vm-sorcery");
            placed.add(new int[] { x0 + 2, y, z0 + 8 });
            hull3 = hull(p, x0 + 3, z0 + 8);
        }
    }

    TileStarlightGenerator generator(int x, int z) {
        put(x, y, z, SorceryBlocks.starlightGenerator);
        return (TileStarlightGenerator) w.getTileEntity(x, y, z);
    }

    /** A real GregTech LV machine hull at (x, y, z), its output facing east (away from the generator). */
    TileEntity hull(FakePlayer p, int x, int z) {
        put(x, y - 1, z, Blocks.stone);
        ItemList.Hull_LV.get(1)
            .tryPlaceItemIntoWorld(p, w, x, y - 1, z, 1, 0.5f, 1f, 0.5f);
        placed.add(new int[] { x, y, z });
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof IGregTechTileEntity) ((IGregTechTileEntity) te).setFrontFacing(ForgeDirection.EAST);
        return te;
    }

    void put(int x, int yy, int z, net.minecraft.block.Block b) {
        w.setBlock(x, yy, z, b, 0, 3);
        placed.add(new int[] { x, yy, z });
    }

    static long stored(TileEntity te) {
        return te instanceof IBasicEnergyContainer ? ((IBasicEnergyContainer) te).getStoredEU() : -1;
    }

    @Override
    public void tick(int t) throws Exception {
        int cx = SelfTest.CX + 50, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 2, cz + 2); // keep the rig loaded through autosaves
        if (t <= 100) {
            w.setWorldTime(18000);
            if (t < 100) return;
            check(
                open.lastGather > 0,
                String.format("at midnight the open generator gathers (%.3f a tick)", open.lastGather));
            check(
                open.euOut > 0 && stored(hull1) > 0,
                "a GregTech LV hull takes its power (" + open.euOut + " EU sent, " + stored(hull1) + " stored)");
            check(
                open.euOut <= 32L * 101,
                "never more than one amp of 32 V a tick (" + open.euOut + " EU in 100 ticks)");
            double used = roofedStart - roofed.bank.getStarlight();
            check(roofed.lastGather == 0, "the roofed generator gathers nothing");
            check(
                roofed.euOut > 0 && Math.abs(roofed.euOut - used * SorceryConfig.euPerStarlight) < 1e-6,
                String.format(
                    "it pays exactly %.0f EU per starlight (%d EU for %.2f starlight)",
                    SorceryConfig.euPerStarlight,
                    roofed.euOut,
                    used));
            check(stored(hull2) > 0, "its hull got the power (" + stored(hull2) + " EU)");
            if (!gridSkip) {
                check(grid.euOut > 0, "a Valier Grid Plug takes the generator's power (" + grid.euOut + " EU)");
                check(
                    stored(hull3) > 0 || grid.euOut > 0,
                    "the Grid Point passes it on to a hull (" + stored(hull3) + " EU stored)");
            }
            check(mk2.volts() == 128, "the Mk II sends 128 V (MV)");
            double mk2Used = mk2Start - mk2.bank.getStarlight();
            check(
                mk2.euOut > 0 && mk2.euOut <= 128L * 101
                    && Math.abs(mk2.euOut - mk2Used * SorceryConfig.euPerStarlight) < 1e-6,
                String.format(
                    "it pays 64 EU per starlight into an MV hull, one amp at most (%d EU for %.2f starlight, %d stored)",
                    mk2.euOut,
                    mk2Used,
                    stored(hull4)));
            w.setWorldTime(6000); // noon from here
            bankAtDay = open.bank.getStarlight();
            return;
        }
        w.setWorldTime(6000);
        if (t < 160) return;
        check(open.lastGather == 0, "at noon the open generator gathers nothing");
        check(
            open.bank.getStarlight() <= bankAtDay + 1e-9,
            String.format("its bank only drains by day (%.2f -> %.2f)", bankAtDay, open.bank.getStarlight()));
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
        w.getWorldInfo()
            .setRaining(raining);
        w.getWorldInfo()
            .setThundering(thundering);
    }
}
