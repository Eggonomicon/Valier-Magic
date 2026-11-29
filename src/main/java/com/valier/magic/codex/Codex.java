package com.valier.magic.codex;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;

import com.valier.magic.ValierMagic;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;

/**
 * The shared Valier Magic codex: a research map with a tab per school (and shared tabs), research joined to what they
 * need by lines, unlocked by progress (crafting, items, GregTech tiers) and by each school's own mechanics (named
 * events), and saved per player. Both schools register their tabs and research here in preInit or init; the server
 * decides what a player knows and the client mirrors it ({@link com.valier.magic.codex.client.ClientResearch}).
 * <p>
 * Hooks for the schools: {@link #event(EntityPlayer, String)} when a player does something an unlock can name, and
 * {@link #made(EntityPlayer, ItemStack)} when a machine that knows its player makes something.
 */
public final class Codex {

    public static final SimpleNetworkWrapper NET = NetworkRegistry.INSTANCE.newSimpleChannel("vm_codex");
    static final Map<String, ResearchTab> TABS = new LinkedHashMap<>();
    static final Map<String, Research> RESEARCH = new LinkedHashMap<>();
    static final Map<String, List<Research>> BY_EVENT = new HashMap<>();
    static final List<Research> BY_ITEM = new ArrayList<>();
    static final Map<String, BiConsumer<EntityPlayer, ResearchData>> MIGRATIONS = new LinkedHashMap<>();
    private static boolean started;

    public enum State {
        DONE,
        AVAILABLE,
        LOCKED
    }

    private Codex() {}

    /** Called once by ValierMagic in preInit: the channel and the event handlers. */
    public static void preInit() {
        if (started) return;
        started = true;
        NET.registerMessage(ResearchMessage.Handler.class, ResearchMessage.class, 0, Side.CLIENT);
        CodexEvents events = new CodexEvents();
        FMLCommonHandler.instance()
            .bus()
            .register(events);
        MinecraftForge.EVENT_BUS.register(events);
        if (FMLCommonHandler.instance()
            .getSide()
            .isClient()) com.valier.magic.codex.client.CodexClient.register();
        CodexSelfTest.register();
        if (cpw.mods.fml.common.Loader.isModLoaded("betterquesting")) QuestBridge.register(); // quests unlock research
    }

    // ---- registering

    /** A tab of the map; tabs are listed by {@code order}. */
    public static ResearchTab tab(String id, ItemStack icon, String titleKey, School school, int order) {
        ResearchTab t = new ResearchTab(id, icon, titleKey, school, order);
        if (TABS.put(id, t) != null) ValierMagic.LOG.warn("[Codex] tab {} registered twice", id);
        return t;
    }

    /** A research on tab {@code tabId} at grid cell (col, row). */
    public static Research research(String id, String tabId, int col, int row, ItemStack icon, String titleKey) {
        ResearchTab tab = TABS.get(tabId);
        if (tab == null) throw new IllegalArgumentException("no codex tab " + tabId + " for research " + id);
        Research r = new Research(id, tab, col, row, icon, titleKey);
        if (RESEARCH.put(id, r) != null) ValierMagic.LOG.warn("[Codex] research {} registered twice", id);
        return r;
    }

    /**
     * Converts older saved progress once per player (at login): {@code fix} may add ids to the data's done set.
     */
    public static void migration(String id, BiConsumer<EntityPlayer, ResearchData> fix) {
        MIGRATIONS.put(id, fix);
    }

    /** Called after every school has registered (ValierMagic postInit): indexes the unlocks. */
    public static void index() {
        BY_EVENT.clear();
        BY_ITEM.clear();
        for (Research r : RESEARCH.values()) {
            boolean item = false;
            for (Unlock u : r.unlocks) {
                if (u.kind == Unlock.Kind.EVENT) BY_EVENT.computeIfAbsent(u.key, k -> new ArrayList<>())
                    .add(r);
                item |= u.byItem();
            }
            if (item) BY_ITEM.add(r);
            for (String need : r.requires) if (!RESEARCH.containsKey(need))
                ValierMagic.LOG.warn("[Codex] {} needs unknown research {}", r.id, need);
        }
        if (QuestBridge.registered) QuestBridge.index();
    }

    public static Research get(String id) {
        return RESEARCH.get(id);
    }

    public static ResearchTab getTab(String id) {
        return TABS.get(id);
    }

    public static Collection<Research> all() {
        return Collections.unmodifiableCollection(RESEARCH.values());
    }

    /** The tabs in their order. */
    public static List<ResearchTab> tabs() {
        List<ResearchTab> l = new ArrayList<>(TABS.values());
        l.sort((a, b) -> Integer.compare(a.order, b.order));
        return l;
    }

    public static List<Research> inTab(String tabId) {
        List<Research> l = new ArrayList<>();
        for (Research r : RESEARCH.values()) if (r.tab.id.equals(tabId)) l.add(r);
        return l;
    }

    // ---- knowledge (server decides)

    /** Both sides: whether {@code player} has done research {@code id} (the client knows only its own player). */
    public static boolean knows(EntityPlayer player, String id) {
        if (player.worldObj != null && player.worldObj.isRemote) return knowsClient(id);
        return ResearchData.of(player).done.contains(id);
    }

    /**
     * Server: whether research {@code id} is done or already unlocked and waiting on its requirements (so the thing
     * that
     * unlocks it, a discovery say, has happened for this player).
     */
    public static boolean unlocked(EntityPlayer player, String id) {
        ResearchData d = ResearchData.of(player);
        return d.done.contains(id) || d.pending.contains(id);
    }

    private static boolean knowsClient(String id) {
        return com.valier.magic.codex.client.ClientResearch.done.contains(id);
    }

    /**
     * Screenshots and wiki shots only: research shown in a chosen state whatever the player knows (id -> state). Empty
     * in play; set through {@code CodexClient.showAs} and cleared with {@code CodexClient.clearShown}.
     */
    public static final java.util.Map<String, State> SHOWN = new java.util.concurrent.ConcurrentHashMap<>();

    /** Notes the schools give for recipes on the codex's recipe pages (a starlight cost, say). */
    private static final List<java.util.function.Function<net.minecraft.item.ItemStack, String>> RECIPE_NOTES = new java.util.concurrent.CopyOnWriteArrayList<>();

    /** Adds a source of recipe notes: given the result, a short line, or null when it has nothing to say. */
    public static void recipeNote(java.util.function.Function<net.minecraft.item.ItemStack, String> note) {
        RECIPE_NOTES.add(note);
    }

    /** The first note any school has for a recipe making {@code result}, or null. */
    public static String recipeNote(net.minecraft.item.ItemStack result) {
        for (java.util.function.Function<net.minecraft.item.ItemStack, String> f : RECIPE_NOTES) {
            try {
                String n = f.apply(result);
                if (n != null) return n;
            } catch (Throwable t) {
                // a school's note failing never breaks the page
            }
        }
        return null;
    }

    public static State state(java.util.Set<String> done, Research r) {
        if (!SHOWN.isEmpty()) {
            State shown = SHOWN.get(r.id);
            if (shown != null) return shown;
        }
        if (done.contains(r.id)) return State.DONE;
        return requirementsDone(done, r) ? State.AVAILABLE : State.LOCKED;
    }

    static boolean requirementsDone(java.util.Set<String> done, Research r) {
        for (String need : r.requires) if (!done.contains(need)) return false;
        return true;
    }

    static boolean auto(Research r) {
        if (r.unlocks.isEmpty()) return true;
        for (Unlock u : r.unlocks) if (u.kind == Unlock.Kind.AUTO) return true;
        return false;
    }

    /**
     * Server: unlocks research {@code id} for {@code player} as if one of its unlocks happened. If its requirements
     * aren't done yet, it is remembered and lights up when they are. Returns true if it is now done.
     */
    public static boolean unlock(EntityPlayer player, String id) {
        Research r = RESEARCH.get(id);
        if (r == null || player.worldObj.isRemote) return false;
        ResearchData d = ResearchData.of(player);
        List<Research> granted = new ArrayList<>();
        cascade(d, granted);
        satisfied(d, r, granted);
        finish(player, d, granted, false);
        return d.done.contains(id);
    }

    /** Server (ops): research {@code id} and everything it needs, done now. Returns how many were new. */
    public static int force(EntityPlayer player, String id) {
        Research r = RESEARCH.get(id);
        if (r == null) return 0;
        ResearchData d = ResearchData.of(player);
        List<Research> granted = new ArrayList<>();
        forceInto(d, r, granted, 0);
        cascade(d, granted);
        finish(player, d, granted, false);
        return granted.size();
    }

    private static void forceInto(ResearchData d, Research r, List<Research> granted, int depth) {
        if (d.done.contains(r.id) || depth > 64) return;
        for (String need : r.requires) {
            Research n = RESEARCH.get(need);
            if (n != null) forceInto(d, n, granted, depth + 1);
        }
        d.done.add(r.id);
        d.pending.remove(r.id);
        granted.add(r);
    }

    /** Server (ops): forgets research {@code id} and everything that needs it. Returns how many were forgotten. */
    public static int revoke(EntityPlayer player, String id) {
        ResearchData d = ResearchData.of(player);
        int before = d.done.size();
        revokeFrom(d, id);
        finish(player, d, Collections.emptyList(), true);
        return before - d.done.size();
    }

    private static void revokeFrom(ResearchData d, String id) {
        if (!d.done.remove(id)) return;
        d.pending.remove(id);
        for (Research r : RESEARCH.values()) if (r.requires.contains(id)) revokeFrom(d, r.id);
    }

    /** Server (ops): forgets everything, then lights what needs nothing again. */
    public static void reset(EntityPlayer player) {
        ResearchData d = ResearchData.of(player);
        d.done.clear();
        d.pending.clear();
        List<Research> granted = new ArrayList<>();
        cascade(d, granted);
        finish(player, d, granted, true);
    }

    /** Server: a named event; unlocks every research with {@code Unlock.event(key)}. */
    public static void event(EntityPlayer player, String key) {
        if (player == null || player.worldObj == null || player.worldObj.isRemote) return;
        List<Research> rs = BY_EVENT.get(key);
        if (rs == null) return;
        ResearchData d = ResearchData.of(player);
        List<Research> granted = new ArrayList<>();
        cascade(d, granted);
        boolean changed = !granted.isEmpty();
        for (Research r : rs) changed |= satisfied(d, r, granted);
        if (changed) finish(player, d, granted, false);
    }

    /** Server: a Valier Magic machine made {@code stack} for {@code player}; counts as crafting it. */
    public static void made(EntityPlayer player, ItemStack stack) {
        item(player, stack, Unlock.Kind.CRAFTED);
    }

    /**
     * Server: {@code player} crafted, picked up or holds {@code stack} ({@code how}: CRAFTED, PICKED_UP or SEEN). A
     * craft also counts as a pick-up and as holding it; a pick-up counts as holding it.
     */
    static void item(EntityPlayer player, ItemStack stack, Unlock.Kind how) {
        if (player == null || stack == null || player.worldObj == null || player.worldObj.isRemote) return;
        ResearchData d = null;
        List<Research> granted = null;
        boolean changed = false;
        for (Research r : BY_ITEM) {
            for (Unlock u : r.unlocks) {
                if (!u.byItem() || !counts(how, u.kind) || !u.matches(stack)) continue;
                if (d == null) {
                    d = ResearchData.of(player);
                    granted = new ArrayList<>();
                    cascade(d, granted);
                    changed = !granted.isEmpty();
                }
                changed |= satisfied(d, r, granted);
                break;
            }
        }
        if (changed) finish(player, d, granted, false);
    }

    /** Server: checks a whole inventory for SEEN and GT_TIER unlocks (the periodic scan). */
    static void scan(EntityPlayer player) {
        ResearchData d = ResearchData.of(player);
        List<Research> granted = new ArrayList<>();
        boolean changed = false;
        ItemStack[] inv = player.inventory.mainInventory;
        for (Research r : BY_ITEM) {
            if (d.done.contains(r.id) || d.pending.contains(r.id)) continue;
            outer: for (Unlock u : r.unlocks) {
                if (u.kind != Unlock.Kind.SEEN && u.kind != Unlock.Kind.GT_TIER) continue;
                for (ItemStack s : inv) if (u.matches(s)) {
                    changed |= satisfied(d, r, granted);
                    break outer;
                }
            }
        }
        if (changed) finish(player, d, granted, false);
    }

    private static boolean counts(Unlock.Kind happened, Unlock.Kind wanted) {
        if (wanted == Unlock.Kind.SEEN || wanted == Unlock.Kind.GT_TIER) return true;
        if (wanted == Unlock.Kind.PICKED_UP) return happened != Unlock.Kind.SEEN;
        return happened == Unlock.Kind.CRAFTED;
    }

    /** One unlock of {@code r} happened. Returns true if the data changed. */
    private static boolean satisfied(ResearchData d, Research r, List<Research> granted) {
        if (d.done.contains(r.id)) return false;
        if (!requirementsDone(d.done, r)) return d.pending.add(r.id);
        d.done.add(r.id);
        d.pending.remove(r.id);
        granted.add(r);
        cascade(d, granted);
        return true;
    }

    /** Lights everything whose requirements are now done and that needs nothing more (auto or remembered). */
    static void cascade(ResearchData d, List<Research> granted) {
        boolean more = true;
        for (int pass = 0; more && pass < 64; pass++) {
            more = false;
            for (Research r : RESEARCH.values()) {
                if (d.done.contains(r.id) || !requirementsDone(d.done, r)) continue;
                if (!d.pending.contains(r.id) && !auto(r)) continue;
                d.done.add(r.id);
                d.pending.remove(r.id);
                granted.add(r);
                more = true;
            }
        }
    }

    /** Saves and tells the player: the new research one by one (with a toast), or the whole list. */
    static void finish(EntityPlayer player, ResearchData d, List<Research> granted, boolean full) {
        d.save(player);
        if (!(player instanceof EntityPlayerMP)) return;
        EntityPlayerMP mp = (EntityPlayerMP) player;
        if (mp.playerNetServerHandler == null) return; // a test player
        if (full) NET.sendTo(new ResearchMessage(true, new ArrayList<>(d.done)), mp);
        else if (!granted.isEmpty()) {
            List<String> ids = new ArrayList<>();
            for (Research r : granted) ids.add(r.id);
            NET.sendTo(new ResearchMessage(false, ids), mp);
        }
    }

    /** Server, at login: old progress converted, research that needs nothing lit, the full list sent. */
    public static void login(EntityPlayer player) {
        ResearchData d = ResearchData.of(player);
        for (Map.Entry<String, BiConsumer<EntityPlayer, ResearchData>> m : MIGRATIONS.entrySet()) {
            if (!d.migrated.add(m.getKey())) continue;
            try {
                m.getValue()
                    .accept(player, d);
            } catch (RuntimeException e) {
                ValierMagic.LOG.error("[Codex] migration {} failed", m.getKey(), e);
            }
        }
        List<Research> granted = new ArrayList<>();
        cascade(d, granted);
        finish(player, d, granted, true);
    }

    /** Server: sends the full list again (respawn, dimension change). */
    static void sync(EntityPlayer player) {
        finish(player, ResearchData.of(player), Collections.emptyList(), true);
    }
}
