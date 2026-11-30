package com.valier.magic.confluence.automata;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiFunction;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import com.valier.magic.confluence.alchemy.AlchemyTiles;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.gear.ConfluenceForces;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.tile.TileEmberKindler;
import com.valier.magic.sorcery.automata.ItemAutomatonAnima;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;

/**
 * Who has which automata out (1.4), saved with the world: the cap per player (1 at EV, 2 at IV, 3 at LuV, 4 from UV,
 * by their best body; workers and escorts together), 8 in a chunk, setting automata down, folded escorts waiting for
 * an owner who was away, and kindling an automaton anima at an Ember Kindler.
 */
public final class Roster extends WorldSavedData {

    public static final String NAME = "valiermagic_automata";
    /** Ember the Kindler spends kindling an automaton anima. */
    public static final double KINDLE_EMBER = 4000;
    /** Sorcery's starlight for escorts: (owner, wanted) -> given; null until Sorcery sets it. */
    public static BiFunction<EntityPlayer, Double, Double> ownerStarlight;

    /** owner -> automaton -> {age, dim, chunkX, chunkZ}. */
    final Map<UUID, Map<UUID, int[]>> out = new HashMap<>();
    /** owner -> folded automata waiting for them. */
    final Map<UUID, List<NBTTagCompound>> waiting = new HashMap<>();

    public Roster(String name) {
        super(name);
    }

    public static Roster get() {
        WorldServer w = DimensionManager.getWorld(0);
        Roster r = (Roster) w.mapStorage.loadData(Roster.class, NAME);
        if (r == null) {
            r = new Roster(NAME);
            w.mapStorage.setData(NAME, r);
        }
        return r;
    }

    // ---- counting

    public int count(UUID owner) {
        Map<UUID, int[]> m = out.get(owner);
        return m == null ? 0 : m.size();
    }

    /** May this owner set down one more automaton with a body of this age? */
    public boolean canDeploy(UUID owner, int age) {
        if (fits(owner, age)) return true;
        heal(owner);
        return fits(owner, age);
    }

    boolean fits(UUID owner, int age) {
        Map<UUID, int[]> m = out.get(owner);
        int best = age, n = 0;
        if (m != null) for (int[] v : m.values()) {
            best = Math.max(best, v[0]);
            n++;
        }
        return n < Automata.cap(best);
    }

    /** Drops entries whose automaton is gone: its chunk is loaded and it isn't there. */
    void heal(UUID owner) {
        Map<UUID, int[]> m = out.get(owner);
        if (m == null) return;
        for (Iterator<Map.Entry<UUID, int[]>> it = m.entrySet()
            .iterator(); it.hasNext();) {
            Map.Entry<UUID, int[]> e = it.next();
            int[] v = e.getValue();
            WorldServer w = DimensionManager.getWorld(v[1]);
            if (w == null || !w.getChunkProvider()
                .chunkExists(v[2], v[3])) continue;
            boolean found = false;
            for (Object o : w.loadedEntityList) if (o instanceof EntityAutomaton a && !a.isDead
                && e.getKey()
                    .equals(a.getUniqueID())) {
                        found = true;
                        break;
                    }
            if (!found) {
                it.remove();
                markDirty();
            }
        }
    }

    void added(UUID owner, UUID automaton, int age, int dim, int cx, int cz) {
        out.computeIfAbsent(owner, k -> new LinkedHashMap<>())
            .put(automaton, new int[] { age, dim, cx, cz });
        markDirty();
    }

    void seen(UUID owner, UUID automaton, int dim, int cx, int cz) {
        Map<UUID, int[]> m = out.get(owner);
        int[] v = m == null ? null : m.get(automaton);
        if (v != null && (v[1] != dim || v[2] != cx || v[3] != cz)) {
            v[1] = dim;
            v[2] = cx;
            v[3] = cz;
            markDirty();
        }
    }

    void removed(UUID owner, UUID automaton) {
        Map<UUID, int[]> m = owner == null ? null : out.get(owner);
        if (m != null && m.remove(automaton) != null) {
            if (m.isEmpty()) out.remove(owner);
            markDirty();
        }
    }

    /** Self-tests: forgets these owners' automata and waiting stacks. */
    public void clearForTests(UUID... owners) {
        for (UUID o : owners) {
            out.remove(o);
            waiting.remove(o);
        }
        markDirty();
    }

    public static int countInChunk(World w, int cx, int cz) {
        if (!w.getChunkProvider()
            .chunkExists(cx, cz)) return 0;
        Chunk c = w.getChunkFromChunkCoords(cx, cz);
        int n = 0;
        for (List<?> l : c.entityLists) for (Object o : l) if (o instanceof EntityAutomaton a && !a.isDead) n++;
        return n;
    }

    // ---- setting down

    /**
     * Sets a folded automaton down: on a Workplace Marker as a worker (y >= 0 and the block is a marker), else as an
     * escort beside its owner. Null if it went out, else the lang key why not.
     */
    public static String deploy(ItemStack s, EntityPlayer p, World w, int x, int y, int z) {
        UUID o = AutomatonParts.owner(s);
        if (o != null && !o.equals(p.getUniqueID())) return "valiermagic.automaton.why.notyours";
        Aspect a = Aspect.byId(AutomatonParts.kind(s));
        IAutomatonKind k = a == null ? null : Automata.kind(a);
        if (k == null) return "valiermagic.automaton.why.nokind";
        AutomatonParts.Body b = AutomatonParts.body(AutomatonParts.bodyIndex(s));
        if (k.opens() > b.age) return "valiermagic.automaton.why.age";
        int[] wp = null;
        double sx, sy, sz;
        if (y >= 0 && w.getBlock(x, y, z) == AutomatonBlocks.marker) {
            if (!k.worker()) return "valiermagic.automaton.why.escortonly";
            if (!ConfluenceForces.mayChange(p, x, y, z)) return "valiermagic.automaton.why.claim";
            int r = Math.min(
                AutomatonBlocks.BlockWorkplaceMarker.radius(w.getBlockMetadata(x, y, z)),
                AutomatonParts.workplaceRadius(b.age));
            wp = new int[] { x - r, Math.max(1, y - r), z - r, x + r, Math.min(255, y + r), z + r };
            sx = x + 0.5;
            sy = y + 1;
            sz = z + 0.5;
        } else {
            if (!k.escort()) return "valiermagic.automaton.why.marker";
            if (y >= 0) {
                sx = x + 0.5;
                sy = y + 1;
                sz = z + 0.5;
            } else {
                sx = p.posX - Math.sin(Math.toRadians(p.rotationYaw)) * 1.5;
                sy = p.posY;
                sz = p.posZ + Math.cos(Math.toRadians(p.rotationYaw)) * 1.5;
            }
        }
        Roster r = get();
        if (!r.canDeploy(p.getUniqueID(), b.age)) return "valiermagic.automaton.why.cap";
        int cx = (int) Math.floor(sx) >> 4, cz = (int) Math.floor(sz) >> 4;
        if (countInChunk(w, cx, cz) >= Automata.PER_CHUNK) return "valiermagic.automaton.why.chunk";
        EntityAutomaton e = new EntityAutomaton(w);
        e.setup(s, p.getUniqueID(), wp);
        e.setLocationAndAngles(sx, sy, sz, p.rotationYaw, 0);
        w.spawnEntityInWorld(e);
        r.added(p.getUniqueID(), e.getUniqueID(), b.age, w.provider.dimensionId, cx, cz);
        deployed++;
        com.valier.magic.codex.Codex.event(p, "confluence.automaton.out");
        return null;
    }

    /** Self-tests: automata set down, folded stacks returned. */
    public static long deployed, returned;

    // ---- folded escorts back to their owner

    /** Gives a folded automaton to its owner if they're online, else keeps it until they log in. */
    public void returnTo(UUID owner, ItemStack folded) {
        if (folded == null || owner == null) return;
        EntityPlayerMP p = online(owner);
        if (p != null) give(p, folded);
        else {
            waiting.computeIfAbsent(owner, k -> new ArrayList<>())
                .add(folded.writeToNBT(new NBTTagCompound()));
            markDirty();
        }
        returned++;
    }

    static void give(EntityPlayer p, ItemStack s) {
        if (!p.inventory.addItemStackToInventory(s))
            p.worldObj.spawnEntityInWorld(new EntityItem(p.worldObj, p.posX, p.posY + 0.5, p.posZ, s));
        p.addChatMessage(new ChatComponentTranslation("valiermagic.automaton.returned"));
    }

    static EntityPlayerMP online(UUID id) {
        MinecraftServer s = MinecraftServer.getServer();
        if (s == null || s.getConfigurationManager() == null) return null;
        for (Object o : s.getConfigurationManager().playerEntityList)
            if (o instanceof EntityPlayerMP p && id.equals(p.getUniqueID())) return p;
        return null;
    }

    /** Events: folded escorts reach their owner at login; kindling at the Ember Kindler. */
    public static final class Events {

        @SubscribeEvent
        public void loggedIn(PlayerEvent.PlayerLoggedInEvent e) {
            Roster r = get();
            List<NBTTagCompound> l = r.waiting.remove(e.player.getUniqueID());
            if (l == null) return;
            for (NBTTagCompound t : l) {
                ItemStack s = ItemStack.loadItemStackFromNBT(t);
                if (s != null) give(e.player, s);
            }
            r.markDirty();
        }

        @SubscribeEvent
        public void loggedOut(PlayerEvent.PlayerLoggedOutEvent e) {
            // escorts fold now, not on their next look round
            UUID id = e.player.getUniqueID();
            List<EntityAutomaton> l = EntityAutomaton.ESCORTS.get(id);
            if (l != null) for (EntityAutomaton a : new ArrayList<>(l)) get().returnTo(id, a.fold());
        }

        @SubscribeEvent
        public void interact(PlayerInteractEvent e) {
            if (e.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK || e.world.isRemote) return;
            ItemStack held = e.entityPlayer.getHeldItem();
            if (held == null || !(held.getItem() instanceof ItemAutomatonAnima)
                || e.world.getBlock(e.x, e.y, e.z) != Content.emberKindler) return;
            e.setCanceled(true);
            String why = kindle(e.entityPlayer, held, e.world.getTileEntity(e.x, e.y, e.z));
            e.entityPlayer
                .addChatMessage(new ChatComponentTranslation(why == null ? "valiermagic.automaton.kindled" : why));
        }
    }

    /**
     * Kindles the held automaton anima at an Ember Kindler: one Anima and one ember salt from the player's pack and
     * {@link #KINDLE_EMBER} ember from the Kindler. The salt's aspect becomes the automaton's form. Null if done, else
     * the lang key why not.
     */
    public static String kindle(EntityPlayer p, ItemStack held, Object kindler) {
        if (ItemAutomatonAnima.kind(held) == null) return "valiermagic.automaton.why.blank";
        if (ItemAutomatonAnima.isKindled(held)) return "valiermagic.automaton.why.kindled";
        if (!(kindler instanceof TileEmberKindler k) || k.getEmber() + 1e-9 < KINDLE_EMBER)
            return "valiermagic.automaton.why.kindler";
        int anima = -1, salt = -1;
        ItemStack[] inv = p.inventory.mainInventory;
        for (int i = 0; i < inv.length; i++) {
            ItemStack s = inv[i];
            if (s == null) continue;
            if (anima < 0 && s.getItem() == AthanorContent.anima) anima = i;
            Aspect a = AlchemyTiles.saltAspect(s);
            if (salt < 0 && a != null && a.art == Aspect.Art.EMBER) salt = i;
        }
        if (anima < 0) return "valiermagic.automaton.why.anima";
        if (salt < 0) return "valiermagic.automaton.why.salt";
        Aspect form = AlchemyTiles.saltAspect(inv[salt]);
        p.inventory.decrStackSize(anima, 1);
        p.inventory.decrStackSize(salt, 1);
        k.removeEmber(KINDLE_EMBER, false);
        ItemStack one = held.splitStack(1);
        ItemAutomatonAnima.setKindled(one);
        one.getTagCompound()
            .setString(AutomatonParts.EMBER, form.id);
        if (held.stackSize <= 0) p.inventory.setInventorySlotContents(p.inventory.currentItem, one);
        else if (!p.inventory.addItemStackToInventory(one)) p.dropPlayerItemWithRandomChoice(one, false);
        kindled++;
        com.valier.magic.codex.Codex.event(p, "confluence.automaton.kindled");
        return null;
    }

    /** Self-tests: anima kindled. */
    public static long kindled;

    // ---- NBT

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        out.clear();
        waiting.clear();
        NBTTagList l = tag.getTagList("Out", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound t = l.getCompoundTagAt(i);
            try {
                UUID owner = UUID.fromString(t.getString("Owner")), id = UUID.fromString(t.getString("Id"));
                int[] v = t.getIntArray("V");
                if (v.length == 4) out.computeIfAbsent(owner, k -> new LinkedHashMap<>())
                    .put(id, v);
            } catch (IllegalArgumentException ignored) {}
        }
        NBTTagList wl = tag.getTagList("Waiting", 10);
        for (int i = 0; i < wl.tagCount(); i++) {
            NBTTagCompound t = wl.getCompoundTagAt(i);
            try {
                waiting.computeIfAbsent(UUID.fromString(t.getString("Owner")), k -> new ArrayList<>())
                    .add(t.getCompoundTag("Stack"));
            } catch (IllegalArgumentException ignored) {}
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        NBTTagList l = new NBTTagList();
        for (Map.Entry<UUID, Map<UUID, int[]>> e : out.entrySet()) for (Map.Entry<UUID, int[]> a : e.getValue()
            .entrySet()) {
                NBTTagCompound t = new NBTTagCompound();
                t.setString(
                    "Owner",
                    e.getKey()
                        .toString());
                t.setString(
                    "Id",
                    a.getKey()
                        .toString());
                t.setIntArray("V", a.getValue());
                l.appendTag(t);
            }
        tag.setTag("Out", l);
        NBTTagList wl = new NBTTagList();
        for (Map.Entry<UUID, List<NBTTagCompound>> e : waiting.entrySet()) for (NBTTagCompound s : e.getValue()) {
            NBTTagCompound t = new NBTTagCompound();
            t.setString(
                "Owner",
                e.getKey()
                    .toString());
            t.setTag("Stack", s);
            wl.appendTag(t);
        }
        tag.setTag("Waiting", wl);
    }
}
