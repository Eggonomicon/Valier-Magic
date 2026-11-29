package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import cpw.mods.fml.common.registry.GameData;

/**
 * {@code vmagic selftest sorcery.tiles}: every Valier Magic block (both arts) that has a tile entity, at every
 * subtype, makes one that saves. A tile class left out of {@code GameRegistry.registerTileEntity} throws "missing a
 * mapping" on save and is lost with its chunk (the Celestial Array was).
 */
final class TileMappingTest {

    private TileMappingTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int blocks = 0, tiles = 0;
        List<String> broken = new ArrayList<>();
        for (Object o : GameData.getBlockRegistry()) {
            Block b = (Block) o;
            String name = GameData.getBlockRegistry()
                .getNameForObject(b);
            if (name == null || !name.startsWith("valiermagic:")) continue;
            blocks++;
            java.util.Set<Class<?>> seen = new java.util.HashSet<>();
            for (int meta = 0; meta < 16; meta++) {
                if (!b.hasTileEntity(meta)) continue;
                TileEntity te;
                try {
                    te = b.createTileEntity(w, meta);
                } catch (Throwable t) {
                    continue; // a subtype that doesn't exist
                }
                if (te == null || !seen.add(te.getClass())) continue;
                tiles++;
                try {
                    te.writeToNBT(new NBTTagCompound());
                } catch (Throwable t) {
                    broken.add(
                        name + "@"
                            + meta
                            + " ("
                            + te.getClass()
                                .getSimpleName()
                            + ")");
                }
            }
        }
        check(
            broken.isEmpty() && tiles > 0,
            "every tile entity of the " + blocks
                + " Valier Magic blocks saves ("
                + tiles
                + " kinds"
                + (broken.isEmpty() ? "" : "; missing a mapping: " + String.join(", ", broken))
                + ")");
    }
}
