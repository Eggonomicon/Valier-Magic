package com.valier.magic.sorcery.item;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;

import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.ValierSorcery;
import com.valier.magic.sorcery.net.WandMessage;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Once a second, for each player holding a Resonating Wand: finds Rock Crystal ores within
 * {@link SorceryConfig#wandRadius} blocks sideways, in the ore's height band, and sends them to that player to
 * sparkle. Reads only chunks that are already loaded, straight from their block storage.
 */
public final class WandScanner {

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayer p = event.player;
        if (p.worldObj.getTotalWorldTime() % 20 != (p.getEntityId() & 15)) return;
        ItemStack held = p.getHeldItem();
        if (held == null || held.getItem() != SorceryItems.wand) return;
        List<int[]> found = scan(
            p.worldObj,
            (int) Math.floor(p.posX),
            (int) Math.floor(p.posZ),
            SorceryConfig.wandRadius,
            40);
        if (found.isEmpty()) return;
        int[] xyz = new int[found.size() * 3];
        for (int i = 0; i < found.size(); i++) System.arraycopy(found.get(i), 0, xyz, i * 3, 3);
        ValierSorcery.NET.sendTo(new WandMessage(xyz), (EntityPlayerMP) p);
    }

    /**
     * Rock Crystal ores within {@code r} blocks of (x, z) sideways, between the ore's lowest and highest height (one
     * block extra each way), nearest first, at most {@code max}. Unloaded chunks are skipped, never loaded.
     */
    public static List<int[]> scan(World world, int x, int z, int r, int max) {
        List<int[]> out = new ArrayList<>();
        Block ore = SorceryBlocks.rockCrystalOre;
        int y0 = Math.max(1, SorceryConfig.crystalMinY - 1), y1 = Math.min(255, SorceryConfig.crystalMaxY + 1);
        for (int cx = (x - r) >> 4; cx <= (x + r) >> 4; cx++) {
            for (int cz = (z - r) >> 4; cz <= (z + r) >> 4; cz++) {
                if (!world.getChunkProvider()
                    .chunkExists(cx, cz)) continue;
                Chunk c = world.getChunkFromChunkCoords(cx, cz);
                for (int lx = 0; lx < 16; lx++) {
                    int bx = (cx << 4) + lx;
                    if (Math.abs(bx - x) > r) continue;
                    for (int lz = 0; lz < 16; lz++) {
                        int bz = (cz << 4) + lz;
                        if (Math.abs(bz - z) > r) continue;
                        for (int y = y0; y <= y1; y++)
                            if (c.getBlock(lx, y, lz) == ore) out.add(new int[] { bx, y, bz });
                    }
                }
            }
        }
        out.sort((a, b) -> Integer.compare(dist(a, x, z), dist(b, x, z)));
        return out.size() > max ? new ArrayList<>(out.subList(0, max)) : out;
    }

    private static int dist(int[] p, int x, int z) {
        return (p[0] - x) * (p[0] - x) + (p[2] - z) * (p[2] - z);
    }
}
