package com.valier.magic.embers.compat;

import java.util.List;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;
import net.minecraft.world.IBlockAccess;

import com.valier.magic.embers.block.BlockEmberDial;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.socket.SocketHosts;

/**
 * What WAILA shows for every Embers block (and the hybrid blocks the Embers school builds), with no WAILA types, so the
 * self-tests call it directly and the mod runs without WAILA. Server: {@link #data} while a player looks at the block
 * (small: ember, flows, tanks, contents, progress, the machine's job and cost). Client: {@link #lines} from that data
 * (sneak for more). Each tile entity says its own through {@link TileBase#wailaData} / {@link TileBase#wailaLines}.
 * {@link EmbersWailaProvider} hands it to WAILA, registered by IMC only when WAILA is loaded.
 */
public final class EmbersWaila {

    private EmbersWaila() {}

    /** The compound added to WAILA's block data. */
    public static final String TAG = "VMEmbers";

    /** Server: the data for a looked-at Embers tile, or null. */
    public static NBTTagCompound data(TileEntity te) {
        if (!(te instanceof TileBase b) || te.isInvalid()) return null;
        NBTTagCompound t = new NBTTagCompound();
        b.wailaData(t);
        return t;
    }

    /** Client: the body lines for that data. */
    public static void lines(TileEntity te, NBTTagCompound data, List<String> tip, boolean sneaking) {
        if (te instanceof TileBase b && data != null) b.wailaLines(data, tip, sneaking);
    }

    /** {@code valiermagic.embers.waila.<key>}, formatted. */
    public static String tr(String key, Object... args) {
        return StatCollector.translateToLocalFormatted("valiermagic.embers.waila." + key, args);
    }

    /**
     * The Ember Dial has no tile entity: it shows the storage it reads, from what the player's world already has (the
     * storage's synced ember), with no server call.
     */
    public static void dialLines(IBlockAccess w, int x, int y, int z, List<String> tip) {
        IEmberStorage s = BlockEmberDial.target(w, x, y, z);
        if (s == null) tip.add(tr("dial.none"));
        else tip.add(tr("dial.reads", TileBase.fmt(s.getEmber()), TileBase.fmt(s.getEmberCapacity())));
    }

    // ---- a socket host on a hybrid block (Socketing Table, Starforge, Dawnstone Anvil)

    /** Server: level, heat, sockets and what is in them, for the host in a machine. */
    public static void putHost(NBTTagCompound t, ItemStack host) {
        if (host == null || !SocketHosts.isHostItem(host)) return;
        NBTTagCompound h = new NBTTagCompound();
        h.setBoolean("Heat", SocketHosts.hasHeat(host));
        int lv = SocketHosts.level(host);
        h.setInteger("Lv", lv);
        h.setInteger("H", SocketHosts.heat(host));
        h.setInteger("Need", SocketHosts.heatToTemper(lv));
        int n = SocketHosts.slots(host);
        int[] tiers = new int[n];
        for (int i = 0; i < n; i++) tiers[i] = SocketHosts.socketTier(host, i);
        h.setIntArray("Tiers", tiers);
        h.setInteger("Max", SocketHosts.maxSlots(host));
        NBTTagList gems = new NBTTagList();
        for (SocketHosts.Socketed g : SocketHosts.gems(host)) {
            if (gems.tagCount() >= 6) break;
            NBTTagCompound k = TileBase.stackTag(g.type.stack(g.tier, g.grade, 0));
            k.setInteger("T", g.tier);
            gems.appendTag(k);
        }
        h.setTag("Gems", gems);
        t.setTag("Host", h);
    }

    /** Client: the host's lines (the gems only when sneaking). */
    public static void hostLines(NBTTagCompound t, List<String> tip, boolean sneaking) {
        if (!t.hasKey("Host")) return;
        NBTTagCompound h = t.getCompoundTag("Host");
        if (!h.getBoolean("Heat")) {
            tip.add(tr("host.cold"));
            return;
        }
        tip.add(tr("host.level", h.getInteger("Lv"), h.getInteger("H"), h.getInteger("Need")));
        int[] tiers = h.getIntArray("Tiers");
        NBTTagList gems = h.getTagList("Gems", 10);
        StringBuilder b = new StringBuilder();
        for (int x : tiers) {
            if (b.length() > 0) b.append(", ");
            b.append(x);
        }
        tip.add(tr("host.sockets", gems.tagCount(), tiers.length, h.getInteger("Max"), b.toString()));
        if (sneaking) for (int i = 0; i < gems.tagCount(); i++) {
            NBTTagCompound k = gems.getCompoundTagAt(i);
            String name = TileBase.stackName(k);
            if (name != null) tip.add(tr("host.gem", name, k.getInteger("T")));
        }
    }
}
