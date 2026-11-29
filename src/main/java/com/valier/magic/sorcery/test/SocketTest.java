package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.socket.ISocketable;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.altar.AltarRecipe;
import com.valier.magic.sorcery.altar.AltarRecipes;
import com.valier.magic.sorcery.socket.SorcerySockets;
import com.valier.magic.sorcery.socket.StarlitCrystalEffect;

import cpw.mods.fml.common.Loader;

/**
 * {@code vmagic selftest sorcery.sockets}: the Starlit Crystal is a GEM on the core socket framework (tier from its
 * damage value); its effect speeds mining and strengthens blows under the open night sky, and does nothing by day or
 * under a roof; the Luminous Table makes it at LV with Dawnstone; GregTech assemblers raise it to MV (Starmetal) and
 * HV.
 */
final class SocketTest {

    private SocketTest() {}

    static void run() {
        SocketType t = SocketTypes.get(SorcerySockets.STARLIT);
        check(
            t != null && t.kind == SocketKind.GEM && t.item == SorceryItems.starlitCrystal,
            "the Starlit Crystal is a GEM socketable");
        ItemStack mv = SorcerySockets.crystal(2);
        check(
            SocketTypes.of(mv) == t && mv.getItem() instanceof ISocketable
                && ((ISocketable) mv.getItem()).gtTier(mv) == 2,
            "a tier-2 crystal reads as MV through the core");
        check("sorcery".equals(t == null ? null : t.school()), "its school is sorcery");
        java.util.SortedSet<Integer> frames = com.valier.magic.embers.hybrid.ItemSocketFrame.CRAFTED;
        int top = frames.isEmpty() ? 0 : frames.last();
        java.util.List<ItemStack> shown = new java.util.ArrayList<>(), gems = new java.util.ArrayList<>();
        SorceryItems.starlitCrystal.getSubItems(SorceryItems.starlitCrystal, null, shown);
        SorceryItems.gems[0].getSubItems(SorceryItems.gems[0], null, gems);
        check(
            top > 0 && shown.get(shown.size() - 1)
                .getItemDamage() == Math.max(4, top)
                && gems.get(gems.size() - 1)
                    .getItemDamage() == Math.max(4, top),
            "NEI lists Starlit Crystals and constellation gems up to the highest Socket Frame ("
                + com.valier.magic.socket.SocketPower.tierName(top)
                + "), the tiers a frame can tune them to");

        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 56, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
        int x = (cx << 4) + 8, y = 200, z = (cz << 4) + 8;
        for (int yy = y; yy < 256; yy++) w.setBlockToAir(x, yy, z);
        FakePlayer p = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-00000000c7a1"), "vsorcery_socket"));
        p.setPosition(x + 0.5, y, z + 0.5);
        long time = w.getWorldTime();
        StarlitCrystalEffect e = new StarlitCrystalEffect();
        ItemStack pick = new ItemStack(Items.iron_pickaxe);
        try {
            SkyTest.clearWeather(w);
            w.setWorldTime(18000);
            float night = e.breakSpeed(p, pick, Blocks.stone, 0, 1F, 10);
            float hitNight = e.attack(p, pick, p, 10F, 10);
            w.setWorldTime(6000);
            float day = e.breakSpeed(p, pick, Blocks.stone, 0, 1F, 10);
            w.setWorldTime(18000);
            w.setBlock(x, y + 3, z, Blocks.stone);
            float roofed = e.breakSpeed(p, pick, Blocks.stone, 0, 1F, 10);
            w.setBlockToAir(x, y + 3, z);
            check(
                night > 1.3F && hitNight > 11F,
                String.format(
                    "at midnight under open sky, power 10: mining x%.2f, damage %.1f from 10",
                    night,
                    hitNight));
            check(day == 1F, "by day it does nothing");
            check(roofed == 1F, "under a roof it does nothing");
            List<String> lines = new ArrayList<>();
            e.tooltip(pick, 10, lines);
            check(
                lines.size() == 1 && lines.get(0)
                    .contains("60"),
                "its tooltip names the bonus (" + lines + ")");
        } finally {
            w.setWorldTime(time);
        }

        // Crystal properties as socket factors.
        com.valier.magic.sorcery.socket.ItemStarlitCrystal item = SorceryItems.starlitCrystal;
        ItemStack big = com.valier.magic.sorcery.item.ItemRockCrystal
            .withProps(SorcerySockets.crystal(1), new com.valier.magic.sorcery.item.ItemRockCrystal.Props(300, 80, 50));
        check(
            Math.abs(item.quality(big) - 1.25) < 1e-9 && Math.abs(item.growth(big) - 1.0) < 1e-9
                && Math.abs(item.xpKeptOnTemper(big) - 0.8) < 1e-9,
            "size 300 / cut 50 / purity 80 -> quality 1.25, growth 1.0, keeps 80% on tempering");
        check(item.quality(SorcerySockets.crystal(1)) == 1.0, "a crystal without properties counts as 1.0");

        AltarRecipe r = AltarRecipes.byId("starlit_crystal");
        check(
            r != null && r.output()
                .getItem() == SorceryItems.starlitCrystal
                && r.output()
                    .getItemDamage() == 1,
            "the Luminous Table makes it at LV");
        check(
            r != null && "plateDawnstone".equals(r.cell(3)) && "plateDawnstone".equals(r.cell(5)),
            "with Dawnstone plates (Valier Embers' metal)");
        if (r != null) check(
            TableCraft.keepsProps(w, r),
            "the Luminous Table gives the gem the grid crystal's size, purity and cut");
        if (Loader.isModLoaded("gregtech")) {
            check(Gt.upgrade(1, 2), "a GregTech assembler raises it LV -> MV (Starmetal plates)");
            check(Gt.upgrade(2, 3), "and MV -> HV");
        }
    }

    static final class Gt {

        static boolean upgrade(int from, int to) {
            for (gregtech.api.util.GTRecipe g : gregtech.api.recipe.RecipeMaps.assemblerRecipes.getAllRecipes()) {
                if (g.mOutputs == null || g.mOutputs.length == 0 || g.mOutputs[0] == null) continue;
                ItemStack o = g.mOutputs[0];
                if (o.getItem() != SorceryItems.starlitCrystal || o.getItemDamage() != to) continue;
                for (ItemStack i : g.mInputs) {
                    if (i != null && i.getItem() == SorceryItems.starlitCrystal && i.getItemDamage() == from)
                        return true;
                }
            }
            return false;
        }
    }

    /** Crafts the Starlit Crystal on a real table with a known rock crystal and checks the result's properties. */
    static final class TableCraft {

        static boolean keepsProps(WorldServer w, AltarRecipe r) {
            int cx = SelfTest.CX + 56, cz = SelfTest.CZ + 1;
            SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
            int x = (cx << 4) + 8, y = 200, z = (cz << 4) + 8;
            w.setBlock(x, y, z, com.valier.magic.sorcery.SorceryBlocks.luminousTable);
            com.valier.magic.sorcery.altar.TileLuminousTable t = (com.valier.magic.sorcery.altar.TileLuminousTable) w
                .getTileEntity(x, y, z);
            try {
                com.valier.magic.sorcery.item.ItemRockCrystal.Props want = new com.valier.magic.sorcery.item.ItemRockCrystal.Props(
                    270,
                    66,
                    12);
                for (int i = 0; i < 9; i++) {
                    Object c = r.cell(i);
                    ItemStack s = null;
                    if (c instanceof String) {
                        List<ItemStack> ores = net.minecraftforge.oredict.OreDictionary.getOres((String) c);
                        if (ores.isEmpty()) return false;
                        s = ores.get(0)
                            .copy();
                        if (s.getItemDamage() == net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE)
                            s.setItemDamage(0);
                    } else if (c instanceof ItemStack) {
                        s = ((ItemStack) c).getItem() == SorceryItems.rockCrystal
                            ? com.valier.magic.sorcery.item.ItemRockCrystal
                                .withProps(new ItemStack(SorceryItems.rockCrystal), want)
                            : ((ItemStack) c).copy();
                        if (s.getItemDamage() == net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE)
                            s.setItemDamage(0);
                    }
                    t.setInventorySlotContents(i, s);
                }
                t.starlight = 1000;
                long time = w.getWorldTime();
                w.setWorldTime(6000);
                for (int i = 0; i < r.ticks; i++) t.updateEntity();
                w.setWorldTime(time);
                ItemStack out = t.getStackInSlot(com.valier.magic.sorcery.altar.TileLuminousTable.OUTPUT);
                com.valier.magic.sorcery.item.ItemRockCrystal.Props got = com.valier.magic.sorcery.item.ItemRockCrystal
                    .get(out);
                SelfTest.log(
                    "table craft: " + out
                        + " props "
                        + (got == null ? "none" : got.size + "/" + got.purity + "/" + got.cut));
                return out != null && out.getItem() == SorceryItems.starlitCrystal
                    && got != null
                    && got.size == want.size
                    && got.purity == want.purity
                    && got.cut == want.cut;
            } finally {
                if (t != null) for (int i = 0; i < t.getSizeInventory(); i++) t.setInventorySlotContents(i, null);
                w.setBlockToAir(x, y, z);
            }
        }
    }
}
