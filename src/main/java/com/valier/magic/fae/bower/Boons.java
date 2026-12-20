package com.valier.magic.fae.bower;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.world.World;

import com.valier.magic.fae.FaeConfig;
import com.valier.magic.fae.genetics.Trait;

/**
 * A working Sovereign's boon, once a cycle (phase 2 keeps them few and cheap, as the design asks): Nightsight, Vigour
 * and Swiftness touch only players inside its reach (the world's player list, a distance check each: no entity search),
 * with effects that last just past the next cycle; Tending gives a few blocks in reach one growth tick as bonemeal
 * does. Nothing harmful; nothing on a cycle with no player near.
 */
public final class Boons {

    private Boons() {}

    /** Effects outlast a cycle a little, so a player in reach keeps them. */
    static int duration() {
        return FaeConfig.cycleTicks + 100;
    }

    /** For the self-tests: boons given (player effects and growth ticks). */
    public static long given;

    public static void apply(TileFaeBower b, int boon, int reach) {
        if (boon == Trait.NONE) return;
        World w = b.getWorldObj();
        if (boon == Trait.TENDING) {
            tend(b, w, reach, b.rand());
            return;
        }
        int id = boon == Trait.NIGHTSIGHT ? Potion.nightVision.id
            : boon == Trait.VIGOUR ? Potion.regeneration.id : Potion.moveSpeed.id;
        int time = boon == Trait.VIGOUR ? 100 : duration();
        double r2 = (reach + 0.5) * (reach + 0.5);
        for (Object o : w.playerEntities) {
            EntityPlayer p = (EntityPlayer) o;
            double dx = p.posX - (b.xCoord + 0.5), dy = p.posY - (b.yCoord + 0.5), dz = p.posZ - (b.zCoord + 0.5);
            if (dx * dx + dz * dz > r2 || Math.abs(dy) > reach) continue;
            p.addPotionEffect(new PotionEffect(id, time, 0, true));
            given++;
        }
    }

    /**
     * Tending: a few bounded tries at a vanilla bonemeal-style growth tick on crops and saplings in reach (they never
     * tick at random otherwise on a Bower's behalf). Loaded blocks only.
     */
    static void tend(TileFaeBower b, World w, int reach, Random r) {
        for (int i = 0; i < FaeConfig.tendingTries; i++) {
            int x = b.xCoord + r.nextInt(2 * reach + 1) - reach, z = b.zCoord + r.nextInt(2 * reach + 1) - reach;
            int y = b.yCoord + r.nextInt(5) - 2;
            if (!w.blockExists(x, y, z)) continue;
            Block bl = w.getBlock(x, y, z);
            if (!(bl instanceof IGrowable g) || !g.func_149851_a(w, x, y, z, false)) continue;
            if (!g.func_149852_a(w, r, x, y, z)) continue;
            g.func_149853_b(w, r, x, y, z);
            given++;
        }
    }
}
