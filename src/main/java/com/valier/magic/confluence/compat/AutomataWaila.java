package com.valier.magic.confluence.compat;

import java.util.List;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.confluence.automata.AutomatonParts;
import com.valier.magic.confluence.automata.Companions;
import com.valier.magic.confluence.automata.EntityAutomaton;

import mcp.mobius.waila.api.IWailaConfigHandler;
import mcp.mobius.waila.api.IWailaEntityAccessor;
import mcp.mobius.waila.api.IWailaEntityProvider;
import mcp.mobius.waila.api.IWailaRegistrar;

/**
 * WAILA lines for mobile automata and the Lantern Companion (1.4): kind or form, owner, stores, workplace. Uses no
 * client-only classes; only touched through WAILA's IMC.
 */
public final class AutomataWaila implements IWailaEntityProvider {

    static final String TAG = "ValierAutomaton";

    /** Called by WAILA (IMC {@code register}). */
    public static void callbackRegister(IWailaRegistrar r) {
        AutomataWaila p = new AutomataWaila();
        r.registerBodyProvider(p, EntityAutomaton.class);
        r.registerNBTProvider(p, EntityAutomaton.class);
        r.registerBodyProvider(p, Companions.EntityCompanion.class);
        r.registerNBTProvider(p, Companions.EntityCompanion.class);
        registered = true;
    }

    /** Self-tests: WAILA called {@link #callbackRegister}. */
    public static boolean registered;

    /** The server's lines' data for an automaton or a companion (also used by the self-tests). */
    public static NBTTagCompound data(Entity e) {
        NBTTagCompound t = new NBTTagCompound();
        if (e instanceof EntityAutomaton a) {
            t.setString("Kind", a.kindId());
            t.setString("Owner", a.ownerName());
            t.setInteger("Ember", (int) a.storedEmber());
            t.setInteger("Star", (int) a.storedStar());
            int[] w = a.workplace();
            t.setInteger("Box", w == null ? 0 : w[3] - w[0] + 1);
        } else if (e instanceof Companions.EntityCompanion c) {
            t.setString("Form", c.form());
            t.setString("Owner", c.ownerName());
            t.setInteger("Level", c.level());
        }
        return t;
    }

    /** The lines for that data (also used by the self-tests). */
    public static void lines(NBTTagCompound t, List<String> tip) {
        if (t.hasKey("Kind")) {
            tip.add(AutomatonParts.kindName(t.getString("Kind")));
            int box = t.getInteger("Box");
            tip.add(
                box > 0 ? StatCollector.translateToLocalFormatted("valiermagic.automaton.waila.worker", box)
                    : StatCollector.translateToLocal("valiermagic.automaton.waila.escort"));
            tip.add(
                StatCollector.translateToLocalFormatted(
                    "valiermagic.automaton.waila.stores",
                    t.getInteger("Ember"),
                    t.getInteger("Star")));
        } else if (t.hasKey("Form")) {
            tip.add(StatCollector.translateToLocal("valiermagic.companion.form." + t.getString("Form")));
            tip.add(
                StatCollector.translateToLocalFormatted("valiermagic.companion.waila.level", t.getInteger("Level")));
        }
        if (t.hasKey("Owner") && !t.getString("Owner")
            .isEmpty())
            tip.add(StatCollector.translateToLocalFormatted("valiermagic.automaton.waila.owner", t.getString("Owner")));
    }

    @Override
    public Entity getWailaOverride(IWailaEntityAccessor accessor, IWailaConfigHandler config) {
        return null;
    }

    @Override
    public List<String> getWailaHead(Entity e, List<String> tip, IWailaEntityAccessor accessor,
        IWailaConfigHandler config) {
        return tip;
    }

    @Override
    public List<String> getWailaBody(Entity e, List<String> tip, IWailaEntityAccessor accessor,
        IWailaConfigHandler config) {
        if (tip == null || accessor == null) return tip;
        NBTTagCompound n = accessor.getNBTData();
        if (n != null && n.hasKey(TAG)) lines(n.getCompoundTag(TAG), tip);
        return tip;
    }

    @Override
    public List<String> getWailaTail(Entity e, List<String> tip, IWailaEntityAccessor accessor,
        IWailaConfigHandler config) {
        return tip;
    }

    @Override
    public NBTTagCompound getNBTData(EntityPlayerMP player, Entity e, NBTTagCompound tag, World world) {
        if (tag != null) tag.setTag(TAG, data(e));
        return tag;
    }
}
