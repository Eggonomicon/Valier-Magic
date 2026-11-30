package com.valier.magic.sorcery.confluence.rites;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.valier.magic.confluence.ICircle;
import com.valier.magic.confluence.RiteInfo;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.sorcery.confluence.boss.ConfluenceBosses;
import com.valier.magic.sorcery.machine.PedestalRituals;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Constellations;
import com.valier.magic.sorcery.sky.SkyEvents;
import com.valier.magic.sorcery.socket.ItemConstellationGem;

/**
 * Constellation Vigil (ZPM, ring IV): each constellation gem on a plinth works as its Ritual Pedestal ritual over the
 * circle's whole reach, at night while its constellation is up. Every block change goes through the circle's claim
 * check ({@link ICircle#canChange}: unclaimed land or the owner's claims), yields go to the circle's output, and
 * Evorsio has no circle-wide form (no quarrying from a circle). Costs per second per gem.
 * <p>
 * Bounded work: rituals that act on creatures and players cover the whole reach (one box query); rituals that walk
 * blocks (growth, harvest, tides, frost) work one 17 x 17 window a second, at a random spot in reach, as a pedestal's
 * own reach would, so over a minute the whole circle is covered.
 */
final class ConstellationVigilRite extends SorceryRite {

    /** Self-tests only: treat every constellation as up (the night's sky is seeded and can't be chosen). */
    static volatile boolean allUpForTests;
    /** Self-tests only: the block window's centre (x, z) instead of a random spot. */
    static volatile int[] windowForTests;

    /** Rituals that walk blocks: they work a window, not the whole reach. */
    static final java.util.Set<String> BLOCK_RITUALS = new java.util.HashSet<>(
        java.util.Arrays.asList("aevitas", "pelotrum", "octans", "gelu"));
    static final int WINDOW = 8;

    ConstellationVigilRite() {
        super("sorcery.constellation_vigil", RiteKind.VIGIL, 7, 4);
    }

    static List<ItemStack> gems(List<ItemStack> foci) {
        List<ItemStack> out = new ArrayList<>();
        for (ItemStack s : foci) if (s != null && s.getItem() instanceof ItemConstellationGem) out.add(s);
        return out;
    }

    @Override
    public boolean matches(ItemStack centre, List<ItemStack> foci) {
        if (!same(centre, focus("vigil_focus"))) return false;
        int gems = 0;
        for (ItemStack s : foci) {
            if (s == null || ward(s)) continue;
            if (!(s.getItem() instanceof ItemConstellationGem)) return false;
            gems++;
        }
        return gems > 0;
    }

    @Override
    public double ember(ICircle c) {
        return vigilEmber(tier) * Math.max(1, gems(c.foci()).size());
    }

    @Override
    public double starlight(ICircle c) {
        return ember(c) / 16;
    }

    @Override
    public int quintessence(ICircle c) {
        return vigilQuint(tier) * Math.max(1, gems(c.foci()).size());
    }

    @Override
    public String blocked(ICircle c, EntityPlayer starter) {
        if (c.world().provider.hasNoSky) return "the Constellation Vigil needs a dimension with a sky";
        return null;
    }

    @Override
    public boolean takesFoci() {
        return false; // a Vigil reads its gems and never takes them
    }

    @Override
    public void begin(ICircle c) {}

    static boolean up(World w, Constellation k) {
        if (allUpForTests) return true;
        if (!ConfluenceBosses.night(w)) return false;
        long time = w.getWorldTime();
        return Constellations.visible(k, SkyEvents.seed(w), time / 24000L, w.provider.getMoonPhase(time));
    }

    @Override
    public int step(ICircle c, long now) {
        World w = c.world();
        int reach = c.reach(tier);
        for (ItemStack g : gems(c.foci())) {
            Constellation k = ((ItemConstellationGem) g.getItem()).constellation;
            if (k == null || "evorsio".equals(k.name) || !up(w, k)) continue;
            if (BLOCK_RITUALS.contains(k.name)) {
                int[] at = windowForTests;
                int span = Math.max(0, reach - WINDOW);
                int wx = at != null ? at[0]
                    : c.x() + (span == 0 ? 0
                        : c.random()
                            .nextInt(2 * span + 1) - span);
                int wz = at != null ? at[1]
                    : c.z() + (span == 0 ? 0
                        : c.random()
                            .nextInt(2 * span + 1) - span);
                PedestalRituals.run(new Site(c, g.getItemDamage(), wx, wz), k.name, WINDOW, true);
            } else PedestalRituals.run(new Site(c, g.getItemDamage(), c.x(), c.z()), k.name, reach, true);
        }
        return 20;
    }

    @Override
    public void describe(ICircle c, List<String> lines) {
        List<String> on = new ArrayList<>();
        for (ItemStack g : gems(c.foci())) {
            Constellation k = ((ItemConstellationGem) g.getItem()).constellation;
            if (k != null && up(c.world(), k)) on.add(k.name);
        }
        lines.add("Constellation Vigil over " + c.reach(tier) + " blocks: " + (on.isEmpty() ? "none up now" : on));
    }

    @Override
    public RiteInfo info() {
        return RiteInfo.of(focus("vigil_focus"), "gemConstellation")
            .withConditions("valiermagic.rite.constellation_vigil.conditions");
    }

    /** The circle as a ritual site: its reach, its claim check, its output. */
    static final class Site implements PedestalRituals.RitualSite {

        final ICircle c;
        final int gemTier, cx, cz;

        Site(ICircle c, int gemTier, int cx, int cz) {
            this.c = c;
            this.gemTier = gemTier;
            this.cx = cx;
            this.cz = cz;
        }

        @Override
        public World world() {
            return c.world();
        }

        @Override
        public int x() {
            return cx;
        }

        @Override
        public int y() {
            return c.y();
        }

        @Override
        public int z() {
            return cz;
        }

        @Override
        public int tier() {
            return gemTier;
        }

        @Override
        public void store(ItemStack s) {
            if (!c.output(s)) c.world()
                .spawnEntityInWorld(new EntityItem(c.world(), c.x() + 0.5, c.y() + 1.2, c.z() + 0.5, s));
        }

        @Override
        public boolean mayChange(int x, int y, int z) {
            return c.canChange(x, y, z);
        }

        @Override
        public int quarry(int n, int q) {
            return 0;
        }

        @Override
        public int counter(String key) {
            int v = c.riteData()
                .getInteger("n_" + key);
            c.riteData()
                .setInteger("n_" + key, v + 1);
            return v;
        }
    }
}
