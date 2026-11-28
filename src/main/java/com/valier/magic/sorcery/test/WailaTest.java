package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;
import static com.valier.magic.sorcery.test.SelfTest.log;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.altar.TileLuminousTable;
import com.valier.magic.sorcery.compat.SorceryWaila;
import com.valier.magic.sorcery.item.ItemComponent;
import com.valier.magic.sorcery.machine.TileEmberLens;
import com.valier.magic.sorcery.machine.TileLightwell;
import com.valier.magic.sorcery.machine.TileStarlightGenerator;

import cpw.mods.fml.common.Loader;

/**
 * {@code vmagic selftest sorcery.waila}: every Valier Sorcery block with a state gives WAILA its numbers from the
 * server
 * ({@link SorceryWaila#data}) and turns them into lines, with more while sneaking ({@link SorceryWaila#lines}): the
 * Luminous Crafting Table and the altar (starlight, the craft and its progress), both generators (voltage, starlight,
 * EU sent), the Lightwell (fluid, catalyst, charge) and the Ember-charged lens (ember); the Dawnstone lens and the ores
 * have sneak hints. With WAILA loaded, it checks that WAILA really has them registered.
 */
final class WailaTest {

    private WailaTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 74, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
        int x = (cx << 4) + 8, y = 150, z = (cz << 4) + 8;
        List<int[]> placed = new ArrayList<>();
        boolean translated = StatCollector.canTranslate("valiersorcery.waila.starlight");
        try {
            // The table, mid-craft.
            TileLuminousTable table = (TileLuminousTable) place(w, x, y, z, SorceryBlocks.luminousTable, 0, placed);
            for (int c : new int[] { 1, 3, 5, 7 }) table.setInventorySlotContents(c, new ItemStack(Items.paper));
            table.setInventorySlotContents(4, ItemComponent.make(ItemComponent.AQUAMARINE, 1));
            table.recipe();
            table.starlight = 640;
            table.progress = 50;
            List<String> plain = lines(SorceryBlocks.luminousTable, 0, table, false),
                sneak = lines(SorceryBlocks.luminousTable, 0, table, true);
            check(
                has(plain, "640") && has(plain, "1,000") && has(plain, "50%") && sneak.size() == plain.size() + 1,
                "table: starlight 640 / 1,000, the craft at 50%, the sky's gathering when sneaking " + plain + sneak);

            TileLuminousTable altar = (TileLuminousTable) place(
                w,
                x + 2,
                y,
                z,
                SorceryBlocks.starlightAltar,
                0,
                placed);
            List<String> a = lines(SorceryBlocks.starlightAltar, 0, altar, false);
            check(has(a, "4,000") && a.size() == 2, "altar: its own 4,000 buffer, and no recipe in the grid " + a);

            // Both generators.
            TileStarlightGenerator g1 = (TileStarlightGenerator) place(
                w,
                x + 4,
                y,
                z,
                SorceryBlocks.starlightGenerator,
                0,
                placed);
            g1.bank.setStarlight(500);
            g1.euOut = 12345;
            List<String> gl = lines(SorceryBlocks.starlightGenerator, 0, g1, true);
            check(
                has(gl, "32") && has(gl, "LV") && has(gl, "500") && has(gl, "12,345") && gl.size() == 4,
                "Mk I generator: 32 EU/t LV, 500 starlight, 12,345 EU sent when sneaking " + gl);
            TileStarlightGenerator g2 = (TileStarlightGenerator) place(
                w,
                x + 6,
                y,
                z,
                SorceryBlocks.starlightGenerator,
                1,
                placed);
            List<String> g2l = lines(SorceryBlocks.starlightGenerator, 1, g2, false);
            check(
                has(g2l, "128") && has(g2l, "MV") && has(g2l, "8,000") && g2l.size() == 2,
                "Mk II generator: 128 EU/t MV, its own 8,000 bank " + g2l);

            // The Lightwell with a crystal working.
            TileLightwell well = (TileLightwell) place(w, x, y, z + 2, SorceryBlocks.lightwell, 0, placed);
            well.tank.fill(com.valier.magic.sorcery.fluid.SorceryFluids.stack(1500), true);
            well.charge = 300;
            well.setInventorySlotContents(0, new ItemStack(SorceryItems.rockCrystal, 2));
            List<String> wl = lines(SorceryBlocks.lightwell, 0, well, false),
                ws = lines(SorceryBlocks.lightwell, 0, well, true);
            check(
                has(wl, "1,500") && has(wl, "8,000") && has(wl, "300") && has(wl, "2 ") && ws.size() > wl.size(),
                "Lightwell: 1,500 / 8,000 mB, 2 crystals waiting, 300 mB left in the one being worked " + wl + ws);
            TileLightwell empty = (TileLightwell) place(w, x + 2, y, z + 2, SorceryBlocks.lightwell, 0, placed);
            List<String> el = lines(SorceryBlocks.lightwell, 0, empty, false);
            check(
                el.size() == 2 && el.get(1)
                    .startsWith(EnumChatFormatting.YELLOW.toString()),
                "an empty Lightwell asks for a catalyst " + el);

            // Lenses: ember in the Ember-charged one; a sneak hint on the Dawnstone one.
            TileEmberLens lens = (TileEmberLens) place(w, x + 4, y, z + 2, SorceryBlocks.lens, 1, placed);
            lens.addEmber(1200, false);
            List<String> ll = lines(SorceryBlocks.lens, 1, lens, true);
            check(
                has(ll, "1,200") && has(ll, "4,000") && ll.size() == 2,
                "Ember-charged lens: 1,200 / 4,000 ember, and what it does when sneaking " + ll);
            List<String> dl = new ArrayList<>(), dls = new ArrayList<>();
            SorceryWaila.lines(SorceryBlocks.lens, 0, null, dl, false);
            SorceryWaila.lines(SorceryBlocks.lens, 0, null, dls, true);
            List<String> ol = new ArrayList<>();
            SorceryWaila.lines(SorceryBlocks.rockCrystalOre, 0, null, ol, true);
            check(
                dl.isEmpty() && dls.size() == 1 && has(dls, "1.25") && ol.size() == 1,
                "Dawnstone lens and ores: hints only while sneaking " + dls + ol);
            check(
                SorceryWaila.data(w.getTileEntity(x + 8, y, z)) == null,
                "blocks that aren't Valier Sorcery's get no data");

            List<String> all = new ArrayList<>();
            all.addAll(plain);
            all.addAll(sneak);
            all.addAll(gl);
            all.addAll(ws);
            all.addAll(ll);
            if (translated) check(!has(all, "valiersorcery.waila"), "every line is translated (no bare lang keys)");
            else log("the server has no Valier lang loaded; lines checked by their numbers only");

            if (Loader.isModLoaded("Waila")) Registered.check(table, altar, g1, well, lens);
            else log("WAILA isn't loaded: registration not checked");
        } finally {
            for (int i = placed.size() - 1; i >= 0; i--) {
                int[] b = placed.get(i);
                TileEntity te = w.getTileEntity(b[0], b[1], b[2]);
                if (te instanceof net.minecraft.inventory.IInventory) {
                    net.minecraft.inventory.IInventory inv = (net.minecraft.inventory.IInventory) te;
                    for (int s = 0; s < inv.getSizeInventory(); s++) inv.setInventorySlotContents(s, null);
                }
                w.setBlockToAir(b[0], b[1], b[2]);
            }
        }
    }

    static TileEntity place(WorldServer w, int x, int y, int z, Block b, int meta, List<int[]> placed) {
        w.setBlock(x, y, z, b, meta, 3);
        placed.add(new int[] { x, y, z });
        return w.getTileEntity(x, y, z);
    }

    /** What WAILA would show: the server's data, then the player's lines. */
    static List<String> lines(Block b, int meta, TileEntity te, boolean sneaking) {
        NBTTagCompound tag = SorceryWaila.data(te);
        List<String> out = new ArrayList<>();
        SorceryWaila.lines(b, meta, tag, out, sneaking);
        return out;
    }

    static boolean has(List<String> lines, String text) {
        for (String l : lines) if (l.replaceAll("§.", "") // colour codes (the vanilla helper is client-only)
            .contains(text)) return true;
        return false;
    }

    /** Only touched when WAILA is loaded. */
    static final class Registered {

        static void check(TileEntity... tiles) {
            mcp.mobius.waila.api.impl.ModuleRegistrar r = mcp.mobius.waila.api.impl.ModuleRegistrar.instance();
            boolean nbt = true, body = true;
            for (TileEntity te : tiles) {
                nbt &= r.hasNBTProviders(te);
                body &= r.hasBodyProviders(te.getBlockType());
            }
            body &= r.hasBodyProviders(SorceryBlocks.rockCrystalOre) && r.hasBodyProviders(SorceryBlocks.aquamarineOre);
            SelfTest.check(
                nbt && body,
                "WAILA has the server data for the table, altar, generator, Lightwell and lens, and lines for them and the ores");
        }
    }
}
