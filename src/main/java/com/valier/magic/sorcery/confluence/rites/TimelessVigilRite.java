package com.valier.magic.sorcery.confluence.rites;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.valier.magic.confluence.ICircle;
import com.valier.magic.confluence.RiteInfo;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.sorcery.automata.StarJobs;

/**
 * Timeless Vigil (1.5, UIV, ring IV): crops, saplings and crop sticks within the circle's reach grow as if four times
 * the
 * time had passed. Vanilla gives a plant about 3 random ticks per 4,096 blocks a tick; the Vigil adds three times that,
 * walking 64 columns a step (once a second) and giving each plant it finds the ticks it is owed since the last pass.
 * Bounded at {@link #MAX_OPS} growth ticks a step.
 */
final class TimelessVigilRite extends SorceryRite {

    /** Most growth ticks one step gives. */
    static final int MAX_OPS = 1024;
    /** Self-tests: growth ticks given. */
    static long ticksGiven;

    TimelessVigilRite() {
        super("sorcery.timeless_vigil", RiteKind.VIGIL, 11, 4);
    }

    ItemStack centreFocus() {
        return focus("timeless_focus");
    }

    @Override
    public boolean matches(ItemStack centre, List<ItemStack> foci) {
        return same(centre, centreFocus()) && plinthsEmpty(foci);
    }

    @Override
    public double ember(ICircle c) {
        return vigilEmber(tier);
    }

    @Override
    public double starlight(ICircle c) {
        return vigilEmber(tier) / 16;
    }

    @Override
    public int quintessence(ICircle c) {
        return vigilQuint(tier);
    }

    @Override
    public String blocked(ICircle c, EntityPlayer starter) {
        return null;
    }

    @Override
    public boolean takesFoci() {
        return false;
    }

    @Override
    public void begin(ICircle c) {}

    /** Growth ticks a plant is owed for one pass over this many columns: three times vanilla's random ticks. */
    static double owed(int columns) {
        int passTicks = (columns + 63) / 64 * 20;
        return passTicks * 3.0 / 4096.0 * 3;
    }

    @Override
    public int step(ICircle c, long now) {
        World w = c.world();
        int r = c.reach(tier), side = 2 * r + 1, columns = side * side;
        int cur = c.riteData()
            .getInteger("Cur");
        double owed = owed(columns);
        int ops = 0;
        for (int n = 0; n < 64 && ops < MAX_OPS; n++) {
            int i = (cur + n) % columns;
            int x = c.x() - r + i % side, z = c.z() - r + i / side;
            double dx = x + 0.5 - (c.x() + 0.5), dz = z + 0.5 - (c.z() + 0.5);
            if (dx * dx + dz * dz > (double) r * r || !w.blockExists(x, c.y(), z)) continue;
            for (int y = c.y() + 6; y >= c.y() - 3 && ops < MAX_OPS; y--) {
                if (y < 0 || y > 255) continue;
                Block b = w.getBlock(x, y, z);
                if (b.isAir(w, x, y, z)) continue;
                int k = (int) owed + (w.rand.nextDouble() < owed - (int) owed ? 1 : 0);
                for (int t = 0; t < k && ops < MAX_OPS; t++) {
                    if (!StarJobs.growTick(w, x, y, z)) break;
                    ticksGiven++;
                    ops++;
                }
            }
        }
        c.riteData()
            .setInteger("Cur", (cur + 64) % columns);
        return 20;
    }

    @Override
    public void end(ICircle c) {}

    @Override
    public void describe(ICircle c, List<String> lines) {
        lines.add(
            "Timeless Vigil: plants within " + c.reach(tier) + " blocks grow as if four times the time had passed");
    }

    @Override
    public RiteInfo info() {
        return RiteInfo.of(centreFocus());
    }
}
