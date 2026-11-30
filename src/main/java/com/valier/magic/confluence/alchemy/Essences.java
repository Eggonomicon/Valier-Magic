package com.valier.magic.confluence.alchemy;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.IIcon;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;

import com.valier.magic.confluence.Teams;

/**
 * The 80 essences: one fluid per (star aspect, ember aspect) pair, {@code essence_<star>_<ember>}. The star aspect
 * picks
 * the effect (Sorcery's {@link IStarEffects}); the ember aspect is the modifier:
 * <ul>
 * <li><b>Iron</b>, long: twice the duration;</li>
 * <li><b>Copper</b>, spread: splash and vapour also reach the team within 8 blocks;</li>
 * <li><b>Lead</b>, steady: milk doesn't clear it (no elixir is ever cleared by damage);</li>
 * <li><b>Silver</b>, pure: one level stronger;</li>
 * <li><b>Dawnstone</b>, quick: half the duration, one level stronger.</li>
 * </ul>
 * A dose is 250 mB. Being plain fluids, essences go through GT canners, pipes, tanks and AE2 fluid storage.
 */
public final class Essences {

    private Essences() {}

    public static final int DOSE = 250, BASE_TICKS = 3600;
    private static final List<Essence> ALL = new ArrayList<>();
    private static IStarEffects stars;
    /** Self-tests: doses taken. */
    public static long doses;

    /** An essence fluid. */
    public static final class Essence extends Fluid {

        public final Aspect star, ember;

        Essence(Aspect star, Aspect ember) {
            super("essence_" + star.id + "_" + ember.id);
            this.star = star;
            this.ember = ember;
            setUnlocalizedName("valiermagic.essence");
            setLuminosity(6);
            setDensity(1100);
            setViscosity(1200);
        }

        @Override
        public int getColor() {
            int a = star.colour, b = ember.colour;
            int r = ((a >> 16 & 255) * 3 + (b >> 16 & 255)) / 4, g = ((a >> 8 & 255) * 3 + (b >> 8 & 255)) / 4,
                bl = ((a & 255) * 3 + (b & 255)) / 4;
            return 0xFF000000 | r << 16 | g << 8 | bl;
        }

        @Override
        public String getLocalizedName(FluidStack s) {
            return net.minecraft.util.StatCollector.translateToLocalFormatted(
                "valiermagic.essence.name",
                net.minecraft.util.StatCollector.translateToLocal("valiermagic.aspect." + star.id),
                net.minecraft.util.StatCollector.translateToLocal("valiermagic.aspect." + ember.id));
        }
    }

    public static void register() {
        for (Aspect s : Aspect.values()) {
            if (s.art != Aspect.Art.STAR) continue;
            for (Aspect e : Aspect.values()) {
                if (e.art != Aspect.Art.EMBER) continue;
                Essence f = new Essence(s, e);
                if (!FluidRegistry.registerFluid(f)) continue; // another mod took the name: skip it
                ALL.add(f);
            }
        }
    }

    public static List<Essence> all() {
        return ALL;
    }

    public static Essence get(Aspect star, Aspect ember) {
        for (Essence e : ALL) if (e.star == star && e.ember == ember) return e;
        return null;
    }

    public static Essence of(FluidStack f) {
        return f != null && f.getFluid() instanceof Essence e ? e : null;
    }

    /** Client: shares the essence icons (tinted by {@link Essence#getColor}). */
    public static void setIcons(IIcon still, IIcon flow) {
        for (Essence e : ALL) e.setIcons(still, flow);
    }

    public static void setStarEffects(IStarEffects s) {
        stars = s;
    }

    public static IStarEffects starEffects() {
        return stars;
    }

    public static int level(Essence e) {
        return 1 + (e.ember == Aspect.SILVER || e.ember == Aspect.DAWNSTONE ? 1 : 0);
    }

    public static int ticks(Essence e, int baseTicks) {
        if (e.ember == Aspect.IRON) return baseTicks * 2;
        if (e.ember == Aspect.DAWNSTONE) return baseTicks / 2;
        return baseTicks;
    }

    /**
     * One dose to {@code drinker}; with {@code splash} (or the Copper modifier on a splash or vapour) also to the
     * drinker's team within 8 blocks. Returns how many players it reached.
     */
    public static int dose(EntityPlayer drinker, Essence e, int baseTicks, boolean splash) {
        return dose(drinker, e, baseTicks, splash, drinker.worldObj.playerEntities);
    }

    /** {@link #dose(EntityPlayer, Essence, int, boolean)} over these players (the world's, or a self-test's). */
    public static int dose(EntityPlayer drinker, Essence e, int baseTicks, boolean splash, Iterable<?> players) {
        if (drinker.worldObj.isRemote) return 0;
        doses++;
        int n = 0;
        int level = level(e), ticks = ticks(e, baseTicks);
        boolean steady = e.ember == Aspect.LEAD;
        if (splash) {
            int r = e.ember == Aspect.COPPER ? 8 : 4;
            String team = Teams.of(drinker.getUniqueID());
            for (Object o : players) {
                if (!(o instanceof EntityPlayer p) || p.getDistanceSqToEntity(drinker) > r * r) continue;
                if (p != drinker && !team.equals(Teams.of(p.getUniqueID()))) continue; // elixirs are for your team
                give(p, e, level, ticks, steady);
                n++;
            }
        } else {
            give(drinker, e, level, ticks, steady);
            n = 1;
        }
        return n;
    }

    static void give(EntityPlayer p, Essence e, int level, int ticks, boolean steady) {
        if (stars != null) stars.apply(p, e.star, level, ticks, steady);
    }
}
