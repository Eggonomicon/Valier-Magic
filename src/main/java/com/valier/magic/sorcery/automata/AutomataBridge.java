package com.valier.magic.sorcery.automata;

import java.util.Map;
import java.util.WeakHashMap;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.automata.Automata;
import com.valier.magic.confluence.automata.IAutomatonKind;
import com.valier.magic.confluence.automata.IAutomatonView;
import com.valier.magic.confluence.automata.ILanternView;
import com.valier.magic.confluence.automata.ISpiritJob;

/**
 * Puts Sorcery's star-led spirit jobs and automaton kinds on Embers' {@link Automata} registries (1.4): each job is
 * keyed by its star salt and ember salt and runs through a {@link LanternWork} over the lantern's {@link ILanternView};
 * each kind is keyed by its star aspect and runs through an {@link AutomatonWork} over the {@link IAutomatonView}.
 */
public final class AutomataBridge {

    private AutomataBridge() {}

    /** The star aspects of Sorcery's automaton kinds: all four escort; Armara and Aevitas also work. */
    public static final String[] KINDS = { "armara", "aevitas", "discidia", "ulteria" };

    public static void register() {
        // the Lantern Companion's boon: its star aspect's elixir effect for its owner, every 5 s while it is out
        com.valier.magic.confluence.automata.Companions.boon = (owner, star, level) -> StarCompanion
            .boon(owner, star, level);
        // escorts draw their starlight from their owner's Star Vessels
        com.valier.magic.confluence.automata.Roster.ownerStarlight = (owner,
            wanted) -> com.valier.magic.sorcery.gear.ItemStarVessel.takeUpTo(owner, wanted);
        for (StarJobs.Job j : StarJobs.ALL) {
            Automata.registerJob(Aspect.byId(j.star()), Aspect.byId(j.ember()), new ISpiritJob() {

                @Override
                public String id() {
                    return "sorcery." + j.id();
                }

                @Override
                public int opens() {
                    return j.opens();
                }

                @Override
                public int work(ILanternView l, long now) {
                    return j.work(lantern(l), now);
                }
            });
        }
        for (String star : KINDS) {
            // Armara and Aevitas work both ways (guard or guardian, fields or mender); Discidia and Ulteria escort only
            boolean works = "armara".equals(star) || "aevitas".equals(star);
            Automata.registerKind(Aspect.byId(star), new IAutomatonKind() {

                @Override
                public String id() {
                    return "sorcery." + star;
                }

                @Override
                public boolean escort() {
                    return true;
                }

                @Override
                public boolean worker() {
                    return works;
                }

                @Override
                public int opens() {
                    return 4;
                }

                @Override
                public int tick(IAutomatonView a, long now) {
                    return StarKinds.tick(star, automaton(a), now);
                }
            });
        }
    }

    private static final Map<ILanternView, LanternWork> LANTERNS = new WeakHashMap<>();
    private static final Map<IAutomatonView, AutomatonWork> AUTOMATA = new WeakHashMap<>();

    static LanternWork lantern(ILanternView v) {
        return LANTERNS.computeIfAbsent(v, k -> new LanternWork() {

            @Override
            public World world() {
                return v.world();
            }

            @Override
            public int x() {
                return v.x();
            }

            @Override
            public int y() {
                return v.y();
            }

            @Override
            public int z() {
                return v.z();
            }

            @Override
            public int radius() {
                return v.radius();
            }

            @Override
            public int age() {
                return v.age();
            }

            @Override
            public EntityPlayer actor() {
                return v.asOwner();
            }

            @Override
            public boolean take(double ember, double star, int quintMb, boolean simulate) {
                return v.take(ember, star, quintMb, simulate);
            }

            @Override
            public NBTTagCompound data() {
                return v.data();
            }

            @Override
            public java.util.List<net.minecraft.tileentity.TileEntity> nextTiles() {
                return v.nextTiles();
            }

            @Override
            public Object key() {
                return v;
            }
        });
    }

    static AutomatonWork automaton(IAutomatonView v) {
        return AUTOMATA.computeIfAbsent(v, k -> new AutomatonWork() {

            @Override
            public EntityLiving body() {
                return v.entity();
            }

            @Override
            public EntityPlayer owner() {
                java.util.UUID id = v.owner();
                return id == null ? null : v.entity().worldObj.func_152378_a(id);
            }

            @Override
            public EntityPlayer actor() {
                return v.asOwner();
            }

            @Override
            public int[] workplace() {
                return v.workplace();
            }

            @Override
            public int age() {
                return v.age();
            }

            @Override
            public boolean take(double ember, double star, boolean simulate) {
                return v.take(ember, star, simulate);
            }

            @Override
            public IInventory store() {
                return v.dock();
            }

            @Override
            public boolean moveTo(double x, double y, double z) {
                int[] wp = v.workplace();
                // workers never path out of their workplace
                if (wp != null
                    && (x < wp[0] || x > wp[3] + 1 || z < wp[2] || z > wp[5] + 1 || y < wp[1] - 1 || y > wp[4] + 1))
                    return false;
                return v.entity()
                    .getNavigator()
                    .tryMoveToXYZ(x, y, z, 1.0);
            }

            @Override
            public Object key() {
                return v;
            }
        });
    }
}
