package com.valier.magic.confluence.realm;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.event.entity.living.LivingFallEvent;

import com.valier.magic.confluence.ClaimCheck;
import com.valier.magic.confluence.gear.ConfluenceGear;
import com.valier.magic.confluence.gear.ItemConfluencePlate;
import com.valier.magic.confluence.rite.Workings;
import com.valier.magic.confluence.tile.TileConfluenceStone;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * Ascension (1.5, UXV, Embers' half): once per player, for good.
 * <ul>
 * <li><b>The rite</b> ({@link AscensionRite}): a Grand Ring with the UXV heartstone, one token of everything on its
 * plinths ({@link #tokens}: every boss trophy; the realm's bosses add theirs), and the player on the stone wearing a
 * full set of UXV Confluence Plate.</li>
 * <li><b>The Ascendant</b> flies at no cost, takes no fall damage, and their circles run rites at half cost inside
 * their
 * team's own claims. Sorcery adds two self-infusion slots, an aura that strikes monsters only, and a halo.</li>
 * </ul>
 * The flag is kept in the player's own data and in a world record (so a circle knows its owner is Ascendant while they
 * are away).
 */
public final class Ascension extends WorldSavedData {

    public static final String NAME = "valiermagic_ascended", TAG = "ValierAscended";
    /** Tokens: ore names or item stacks; every one must be on the ring's plinths. */
    static final List<Object> TOKENS = new CopyOnWriteArrayList<>();

    final Set<UUID> ascended = new HashSet<>();

    public Ascension(String name) {
        super(name);
    }

    public static Ascension get() {
        WorldServer w = DimensionManager.getWorld(0);
        Ascension a = (Ascension) w.mapStorage.loadData(Ascension.class, NAME);
        if (a == null) {
            a = new Ascension(NAME);
            w.mapStorage.setData(NAME, a);
        }
        return a;
    }

    /** init: every boss trophy is a token. */
    static void init() {
        for (String t : Workings.TROPHY) if (t != null) registerToken(t);
    }

    /** Adds a token the rite needs (an ore name or an item stack). Sorcery adds the Last Light's. */
    public static void registerToken(Object token) {
        if (!TOKENS.contains(token)) TOKENS.add(token);
    }

    public static List<Object> tokens() {
        return java.util.Collections.unmodifiableList(TOKENS);
    }

    public static boolean isAscended(EntityPlayer p) {
        return p != null && persisted(p).getBoolean(TAG);
    }

    public static boolean isAscended(UUID id) {
        return id != null && get().ascended.contains(id);
    }

    /** Ascends a player (once; false if they already are). */
    public static boolean ascend(EntityPlayer p) {
        if (isAscended(p)) return false;
        persisted(p).setBoolean(TAG, true);
        Ascension a = get();
        a.ascended.add(p.getUniqueID());
        a.markDirty();
        apply(p);
        ascents++;
        return true;
    }

    /** Self-tests only: undoes a test player's Ascension. */
    public static void forgetForTests(EntityPlayer p) {
        persisted(p).removeTag(TAG);
        Ascension a = get();
        a.ascended.remove(p.getUniqueID());
        a.markDirty();
        p.capabilities.allowFlying = false;
    }

    /** Self-tests: players ascended. */
    public static long ascents;

    /** Wearing four pieces of UXV Confluence Plate. */
    public static boolean ascendantArmour(EntityPlayer p) {
        for (ItemStack s : p.inventory.armorInventory)
            if (s == null || !(s.getItem() instanceof ItemConfluencePlate) || ConfluenceGear.coreAge(s) < 13)
                return false;
        return true;
    }

    /** True when this circle's rites cost half: its owner is Ascendant and it stands in their team's own claim. */
    public static boolean halfCost(TileConfluenceStone s) {
        if (s.owner() == null || !isAscended(s.owner()) || s.getWorldObj() == null) return false;
        String team = ClaimCheck.teamAt(s.getWorldObj(), s.xCoord >> 4, s.zCoord >> 4);
        return team != null && team.equals(s.ownerTeam());
    }

    static NBTTagCompound persisted(EntityPlayer p) {
        NBTTagCompound data = p.getEntityData();
        if (!data.hasKey(EntityPlayer.PERSISTED_NBT_TAG))
            data.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        return data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    /** Flight at no cost (kept on). */
    static void apply(EntityPlayer p) {
        if (!p.capabilities.allowFlying) {
            p.capabilities.allowFlying = true;
            if (p instanceof EntityPlayerMP mp) mp.sendPlayerAbilities();
        }
    }

    /** Events: flight kept on, no fall damage. */
    public static final class Events {

        @SubscribeEvent
        public void tick(TickEvent.PlayerTickEvent e) {
            if (e.phase != TickEvent.Phase.END || e.player.worldObj.isRemote
                || (e.player.ticksExisted + e.player.getEntityId()) % 20 != 0) return;
            if (isAscended(e.player)) apply(e.player);
        }

        @SubscribeEvent
        public void login(PlayerEvent.PlayerLoggedInEvent e) {
            if (isAscended(e.player)) {
                Ascension a = get();
                if (a.ascended.add(e.player.getUniqueID())) a.markDirty();
                apply(e.player);
            }
        }

        @SubscribeEvent
        public void fall(LivingFallEvent e) {
            if (e.entityLiving instanceof EntityPlayer p && !p.worldObj.isRemote && isAscended(p)) e.setCanceled(true);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        ascended.clear();
        NBTTagList l = tag.getTagList("Ascended", 8);
        for (int i = 0; i < l.tagCount(); i++) {
            try {
                ascended.add(UUID.fromString(l.getStringTagAt(i)));
            } catch (IllegalArgumentException ignored) {}
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        NBTTagList l = new NBTTagList();
        for (UUID id : ascended) l.appendTag(new NBTTagString(id.toString()));
        tag.setTag("Ascended", l);
    }
}
