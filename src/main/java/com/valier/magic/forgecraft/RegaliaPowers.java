package com.valier.magic.forgecraft;

import static com.valier.magic.forgecraft.RegaliaRules.*;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.perf.Cost;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/** Regalia's server authority. Clients request an action id, never an age, fuel amount, target or duration. */
public final class RegaliaPowers {
    private static final String STORE = "VMRegalia1";
    static final String SPELL = "VMRegaliaCast";
    private static final String[] LABEL = { "", "", "", "", "Armour", "Sword", "Pick", "Axe" };
    private static final NBTTagCompound EMPTY = new NBTTagCompound();
    RegaliaPowers() {}

    static void init() {
        RegaliaControls.init();
        RegaliaPowers events = new RegaliaPowers();
        MinecraftForge.EVENT_BUS.register(events);
        MinecraftForge.EVENT_BUS.register(new RegaliaCombat());
        FMLCommonHandler.instance().bus().register(events);
    }
    static boolean server(EntityPlayer p) {
        return p != null && p.worldObj != null && !p.worldObj.isRemote && ForgeEvents.isReal(p);
    }
    static boolean active(EntityPlayer p) {
        return server(p) && !p.capabilities.isCreativeMode && p.isEntityAlive();
    }
    static long now(EntityPlayer p) {
        WorldServer w = DimensionManager.getWorld(0);
        return w == null ? p.worldObj.getTotalWorldTime() : w.getTotalWorldTime();
    }
    static NBTTagCompound data(EntityPlayer p, boolean create) {
        NBTTagCompound root = p.getEntityData();
        String key = EntityPlayer.PERSISTED_NBT_TAG;
        if (!root.hasKey(key, 10)) {
            if (!create) return EMPTY;
            root.setTag(key, new NBTTagCompound());
        }
        NBTTagCompound saved = root.getCompoundTag(key);
        if (!saved.hasKey(STORE, 10)) {
            if (!create) return EMPTY;
            saved.setTag(STORE, new NBTTagCompound());
        }
        return saved.getCompoundTag(STORE);
    }
    static long counts(EntityPlayer p) {
        long c = 0;
        for (int i = 0; i < 4; i++) c = count(c, RegaliaEligibility.armour(p.inventory.armorInventory[i], i));
        return c;
    }
    static int mask(EntityPlayer p) {
        return p.worldObj.isRemote ? RegaliaControls.clientMask() : data(p, false).getInteger("off") & DISABLE_MASK;
    }
    static void tell(EntityPlayer p, String key, Object... args) {
        p.addChatMessage(new ChatComponentTranslation("valiermagic.regalia.msg." + key, args));
    }
    static String state(boolean on) { return on ? "ON" : "OFF"; }

    public static void action(EntityPlayer p, int key) {
        if (!server(p) || key < 0 || key > AXE) return;
        if (!active(p)) { tell(p, "survival"); return; }
        if (toggle(key)) {
            int bits = flip(mask(p), key);
            data(p, true).setInteger("off", bits);
            RegaliaControls.sync(p, bits);
            tell(p, "toggle", LABEL[key], state(!disabled(bits, key)));
            return;
        }
        long now = now(p);
        if (key == 2) { RegaliaMotion.toggleFlight(p, now); return; }
        long c = counts(p);
        if (key == 1) { RegaliaMotion.toggleStep(p, c); return; }
        int age = best(c);
        int wait = left(now, data(p, false).getLong("cast"), 60);
        if (key == 3) {
            int bits = mask(p);
            int chest = RegaliaMotion.chest(p);
            NBTTagCompound saved = data(p, false);
            NBTTagCompound spell = p.getEntityData().hasKey(SPELL, 10) ? p.getEntityData().getCompoundTag(SPELL) : EMPTY;
            tell(p, "status", age < 0 ? "-" : SET[age].name(), pieces(c, age),
                age < 0 ? "-" : SET[age].spell(), wait, age < 0 ? 0 : SET[age].ember(), spell.getInteger("hits"),
                left(now, spell.getLong("until"), 12));
            tell(p, "travel", state(p.getEntityData().hasKey(RegaliaMotion.STRIDE)),
                RegaliaMotion.flying(p) < 0 ? "OFF" : p.capabilities.isFlying ? "ON" : "READY", chest < 0 ? 0 : SET[chest].fly(), RegaliaMotion.fuel(p, chest));
            tell(p, "switches", state(!disabled(bits, PAIR)), left(now, saved.getLong("pair"), 32),
                state(!disabled(bits, SWORD)), left(now, saved.getLong("blade"), 5),
                state(!disabled(bits, PICK)), state(!disabled(bits, AXE)));
            ItemStack s = p.getCurrentEquippedItem();
            int look = Regalia.age(s);
            if (look >= 0) {
                for (int kind : new int[]{0,1,3}) {
                    if (RegaliaEligibility.tool(s, kind) == look) {
                        School school = SET[look];
                        String condition = kind == 3 ? school.sword() : kind == 0 ? school.pick() : school.axe();
                        tell(p, "held", school.name(), new ChatComponentTranslation("valiermagic.regalia.if." + condition),
                            state(RegaliaCombat.affinity(p, condition)),
                            match(c,look) ? "100%" : "50%");
                        return;
                    }
                }
                if (!ForgedGear.isArmour(s)) tell(p, "dormant");
            }
            return;
        }
        if (!full(c, age)) { tell(p, "suit"); return; }
        if (wait > 0) { tell(p, "wait", wait); return; }
        School s = SET[age];
        if (s.ember() > 0 && !EmberItems.take(p, s.ember(), false)) { tell(p, "jar", s.ember()); return; }
        data(p, true).setLong("cast", now + 20L * s.cool());
        NBTTagCompound spell = new NBTTagCompound();
        spell.setInteger("tier", age + 1);
        spell.setInteger("hits", s.hits());
        spell.setLong("until", now + 20L * s.window());
        p.getEntityData().setTag(SPELL, spell);
        RegaliaCombat.gift(p, s.gift());
        RegaliaSignals.cast(p, age, 0);
        tell(p, "cast", s.spell(), s.hits(), s.window(), s.cool());
    }

    // Single idle gate, no maps, surrounding searches, periodic network broadcasts or fuel scans while idle.
    @SubscribeEvent
    public void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !server(e.player)) return;
        EntityPlayer p = e.player;
        NBTTagCompound root = p.getEntityData();
        if (p.ticksExisted % RegaliaMotion.LOOK != 0 && !root.hasKey(SPELL) && !root.hasKey(RegaliaMotion.WING)
            && !root.hasKey(RegaliaMotion.STRIDE) && !root.hasKey(RegaliaMotion.SAFE)) return;
        long start = Cost.start();
        try {
            long time = now(p);
            RegaliaMotion.tick(p, time);
            if (root.hasKey(SPELL) && !root.hasKey(SPELL, 10)) root.removeTag(SPELL);
            if (root.hasKey(SPELL, 10)) {
                NBTTagCompound tag = root.getCompoundTag(SPELL);
                if (!active(p) || left(time, tag.getLong("until"), 12) == 0 ||
                    !full(counts(p), tag.getInteger("tier") - 1)) root.removeTag(SPELL);
            }
        } finally { Cost.add("Regalia", start); }
    }
    @SubscribeEvent
    public void fall(LivingFallEvent e) {
        if (!(e.entityLiving instanceof EntityPlayer p) || !server(p)) return;
        NBTTagCompound root = p.getEntityData();
        if (!root.hasKey(RegaliaMotion.SAFE)) return;
        if (left(now(p), root.getLong(RegaliaMotion.SAFE), 10) > 0) e.distance = 0;
        root.removeTag(RegaliaMotion.SAFE);
    }
    private void clear(EntityPlayer p, boolean sync, boolean dead) {
        if (!server(p)) return;
        NBTTagCompound root = p.getEntityData();
        root.removeTag(SPELL);
        RegaliaMotion.stopStep(p);
        RegaliaMotion.stopFlight(p, now(p));
        if (dead) root.removeTag(RegaliaMotion.SAFE);
        if (sync) RegaliaControls.sync(p, mask(p));
    }
    @SubscribeEvent public void login(PlayerEvent.PlayerLoggedInEvent e) {
        clear(e.player,true,false);
        if (server(e.player)) RegaliaMotion.welcome(e.player, now(e.player));
    }
    @SubscribeEvent public void logout(PlayerEvent.PlayerLoggedOutEvent e) { clear(e.player,false,false); }
    @SubscribeEvent
    public void clonePlayer(net.minecraftforge.event.entity.player.PlayerEvent.Clone e) {
        if (server(e.entityPlayer)) RegaliaMotion.prepareReturn(e.original, e.entityPlayer, e.wasDeath);
    }
    @SubscribeEvent
    public void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (!server(e.player)) return;
        clear(e.player, true, true);
        RegaliaMotion.finishReturn(e.player, now(e.player));
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void changed(PlayerEvent.PlayerChangedDimensionEvent e) {
        EntityPlayer p = e.player;
        if (!server(p)) return;
        p.getEntityData().removeTag(SPELL);
        RegaliaMotion.stopStep(p);
        RegaliaMotion.travel(p, e.fromDim, e.toDim, now(p));
        RegaliaControls.sync(p, mask(p));
    }
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void death(LivingDeathEvent e) {
        if (!e.isCanceled() && e.entityLiving instanceof EntityPlayer p) clear(p,false,true);
    }
}
