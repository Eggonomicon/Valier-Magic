package com.valier.magic.forgecraft;

import java.util.Map;

import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.Vec3;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ItemForgedTool;
import com.valier.magic.embers.forged.ToolStats;
import com.valier.magic.perf.Cost;
import com.valier.magic.socket.SocketEvents;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.ReflectionHelper;

/**
 * Where Forgecraft runs (1.7), all on events: nothing here ticks per block.
 * <ul>
 * <li><b>Worn armour:</b> its traits once a second per player (as Spacetime armour's check) and on damage taken; an
 * Ashen lining cuts fire damage.</li>
 * <li><b>The shield:</b> raised, it takes its share of a blow from the front.</li>
 * <li><b>Mastery:</b> counted on breaks, hits, blows taken and arrows that hit; the marks' effects.</li>
 * <li><b>Metal traits</b> that aren't socket hooks: Lustrous (XP), Heatproof (the item never burns).</li>
 * <li><b>The felling axe and scythe</b> ({@link ForgeWork}).</li>
 * </ul>
 * Without forged gear a player costs a look at the held item and four armour slots once a second.
 */
public final class ForgeEvents {

    public static final ForgeEvents INSTANCE = new ForgeEvents();
    /** Self-tests: armour trait ticks, shield blocks, parries. */
    public static long armourTicks, blocks, parries;

    private ForgeEvents() {}

    // ---- once a second: worn armour's traits, held pieces' traits

    @SubscribeEvent
    public void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.player.worldObj.isRemote
            || (e.player.ticksExisted + e.player.getEntityId()) % 20 != 11) return;
        long t0 = Cost.start();
        EntityPlayer p = e.player;
        for (ItemStack s : p.inventory.armorInventory) {
            if (!ForgedGear.isArmour(s)) continue;
            PieceStats st = ForgedGear.stats(s); // looked up once a piece
            if (st == null || st.actives.isEmpty()
                || ForgedGear.tag(s)
                    .getBoolean(ForgedGear.BROKEN))
                continue;
            for (ToolStats.Active a : st.actives) a.effect.tick(p, s, true, a.power);
            armourTicks++;
        }
        ItemStack held = p.getCurrentEquippedItem();
        if (ForgedGear.isPiece(held) && !ForgedGear.isArmour(held) && !ForgedGear.isBroken(held))
            for (ToolStats.Active a : ForgedGear.stats(held).actives) a.effect.tick(p, held, false, a.power);
        Cost.add("Forgecraft", t0);
    }

    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent e) {
        if (e.phase == TickEvent.Phase.END) ForgeWork.tick();
    }

    // ---- damage: armour traits, the shield, mastery, marks on hits

    /** Is the blow's source in front of the player (within 90 degrees of where they look)? */
    static boolean fromFront(EntityPlayer p, DamageSource src) {
        Entity from = src.getSourceOfDamage() != null ? src.getSourceOfDamage() : src.getEntity();
        if (from == null) return false;
        Vec3 look = p.getLook(1.0f);
        double dx = from.posX - p.posX, dz = from.posZ - p.posZ;
        return look.xCoord * dx + look.zCoord * dz > 0;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public void hurt(LivingHurtEvent e) {
        if (e.entityLiving.worldObj.isRemote || SocketEvents.busy()) return;
        long t0 = Cost.start();
        if (e.entityLiving instanceof EntityPlayer p) defend(p, e);
        attack(e);
        Cost.add("Forgecraft", t0);
    }

    private void defend(EntityPlayer p, LivingHurtEvent e) {
        float dmg = e.ammount;
        // the shield, raised, takes its share of a blow from the front (vanilla halves a blocked blow after this)
        ItemStack held = p.isUsingItem() ? p.getCurrentEquippedItem() : null; // the item in use is the held one
        if (held != null && ForgedGear.piece(held) == ForgedGear.SHIELD
            && !e.source.isUnblockable()
            && fromFront(p, e.source)) {
            double share = ItemForgedShield.share(held);
            if (share > 0 && dmg > 0) {
                float before = dmg;
                float m = (float) Math.max(0, 2 * (1 - share) - 1 / dmg); // so (1 + dmg x m) / 2 = dmg x (1 - share)
                dmg *= Math.min(1, m);
                int blocked = (int) Math.ceil(before * share);
                ForgedGear.use(held, Math.max(1, blocked), p);
                if (Mastery.add(held, blocked)) levelUp(p, held);
                blocks++;
                double parry = Mastery.parry(Mastery.power(held, Mastery.PARRY));
                Entity from = e.source.getEntity();
                if (parry > 0 && from instanceof EntityLivingBase att
                    && e.source.getSourceOfDamage() == att
                    && useTicks(p, held) <= 10
                    && pvpAllows(p, att)) {
                    att.attackEntityFrom(DamageSource.causeThornsDamage(p), (float) (before * parry));
                    parries++;
                }
            }
        }
        // a sword's Parry: a well-timed sword block hands a share of the blow back
        if (held != null && ForgedTools.kind(held) == 3 && !e.source.isUnblockable() && useTicks(p, held) <= 10) {
            double parry = Mastery.parry(Mastery.power(held, Mastery.PARRY));
            Entity from = e.source.getEntity();
            if (parry > 0 && from instanceof EntityLivingBase att
                && e.source.getSourceOfDamage() == att
                && pvpAllows(p, att)) {
                att.attackEntityFrom(DamageSource.causeThornsDamage(p), (float) (dmg * parry * 0.5));
                parries++;
            }
        }
        // worn armour: traits' defend hooks, the Ashen lining, mastery from blows taken
        int ashen = 0;
        boolean any = false;
        for (ItemStack s : p.inventory.armorInventory) {
            if (!ForgedGear.isArmour(s) || ForgedGear.isBroken(s)) continue;
            any = true;
            for (ToolStats.Active a : ForgedGear.stats(s).actives) dmg = a.effect.defend(p, s, e.source, dmg, a.power);
            if (ForgedGear.lining(s) == ItemLining.ASHEN) ashen++;
            if (!e.source.isUnblockable() && Mastery.add(s, (int) Math.ceil(e.ammount))) levelUp(p, s);
        }
        if (any && ashen > 0 && e.source.isFireDamage()) dmg *= 1 - 0.1f * ashen;
        e.ammount = Math.max(0, dmg);
    }

    /**
     * Ticks the player has held the item in use (getItemInUseDuration is client-only in 1.7.10, so the server reads
     * the count left).
     */
    static int useTicks(EntityPlayer p, ItemStack held) {
        if (held == null || !p.isUsingItem()) return Integer.MAX_VALUE;
        try {
            int left = ReflectionHelper.getPrivateValue(EntityPlayer.class, p, "field_71072_f", "itemInUseCount");
            return held.getMaxItemUseDuration() - left;
        } catch (Throwable t) {
            return Integer.MAX_VALUE;
        }
    }

    /** PvP: a mark hands a blow back to a player only where PvP is on. */
    static boolean pvpAllows(EntityPlayer p, EntityLivingBase att) {
        if (!(att instanceof EntityPlayer other)) return true;
        net.minecraft.server.MinecraftServer srv = net.minecraft.server.MinecraftServer.getServer();
        return srv != null && srv.isPVPEnabled() && p.canAttackPlayer(other);
    }

    private void attack(LivingHurtEvent e) {
        DamageSource src = e.source;
        // an arrow or bolt from a forged bow: Executioner, and the bow's mastery
        if (src.getSourceOfDamage() instanceof EntityForgedArrow a && a.shootingEntity instanceof EntityPlayer p) {
            if (a.executioner > 0 && e.entityLiving.getHealth() < e.entityLiving.getMaxHealth() / 2)
                e.ammount *= (float) (1 + a.executioner);
            ItemStack bow = a.bowSlot >= 0 && a.bowSlot < 9 ? p.inventory.mainInventory[a.bowSlot] : null;
            int piece = ForgedGear.piece(bow);
            if ((piece == ForgedGear.BOW || piece == ForgedGear.CROSSBOW) && Mastery.add(bow, 1)) levelUp(p, bow);
            return;
        }
        if (!(src.getEntity() instanceof EntityPlayer p) || src.getSourceOfDamage() != p) return;
        ItemStack held = p.getCurrentEquippedItem();
        if (!ForgedTools.isTool(held) || ForgedTools.isBroken(held)) return;
        int kind = ForgedTools.kind(held);
        double ex = Mastery.executioner(Mastery.power(held, Mastery.EXECUTIONER));
        if (ex > 0 && e.entityLiving.getHealth() < e.entityLiving.getMaxHealth() / 2) e.ammount *= (float) (1 + ex);
        if (kind == 3 && Mastery.add(held, 1)) levelUp(p, held);
    }

    static void levelUp(EntityPlayer p, ItemStack s) {
        p.addChatMessage(
            new ChatComponentTranslation("valiermagic.forge.mastery.up", s.getDisplayName(), Mastery.level(s)));
        p.worldObj.playSoundAtEntity(p, "random.levelup", 0.5f, 1.4f);
        com.valier.magic.codex.Codex.event(p, "forge.mastery");
    }

    // ---- breaking: mastery, Lustrous, Veinfinder, the felling axe

    @SubscribeEvent(priority = EventPriority.LOW)
    public void broke(BlockEvent.BreakEvent e) {
        if (e.world.isRemote || e.isCanceled() || e.getPlayer() == null) return;
        EntityPlayer p = e.getPlayer();
        ItemStack held = p.getCurrentEquippedItem();
        if (!ForgedTools.isTool(held) || ForgedTools.isBroken(held)) return;
        int kind = ForgedTools.kind(held);
        if (kind != 3 && kind != 7 && e.block.getBlockHardness(e.world, e.x, e.y, e.z) > 0) {
            if (Mastery.add(held, 1)) levelUp(p, held);
        }
        ToolStats st = ForgedTools.stats(held);
        Double lustrous = st.traits.get(MetalTraits.LUSTROUS);
        if (lustrous != null && e.getExpToDrop() > 0)
            e.setExpToDrop((int) Math.round(e.getExpToDrop() * (1 + MetalTraits.lustrousExtra(lustrous))));
        if (Mastery.markLevel(held, Mastery.VEINFINDER) > 0 && ForgeBridge.get()
            .isOre(e.world, e.block, e.blockMetadata, e.x, e.y, e.z)) veinfinder(p, e.x, e.y, e.z);
        if (kind == 6) ForgeWork.broke(e);
        else if (kind == 1 && Mastery.markLevel(held, Mastery.REPLANTER) > 0
            && e.block.isWood(e.world, e.x, e.y, e.z)
            && !ForgeWork.busy) replantLater(p, e.x, e.y, e.z);
    }

    /** One vein mark per player each 5 s (VisualProspecting's map), else a chat line. */
    private static final java.util.Map<java.util.UUID, Long> VEIN = new java.util.HashMap<>();
    /** Self-tests: veins marked. */
    public static long veins;

    static void veinfinder(EntityPlayer p, int x, int y, int z) {
        long now = p.worldObj.getTotalWorldTime();
        Long last = VEIN.get(p.getUniqueID());
        if (last != null && now - last < 100) return;
        VEIN.put(p.getUniqueID(), now);
        veins++;
        if (!ForgeBridge.get()
            .markVein(p, x, y, z))
            p.addChatMessage(new ChatComponentTranslation("valiermagic.forge.mark.veinfinder.chat", x, y, z));
    }

    /** An axe with Replanter: a sapling goes where a base log was, after the break. */
    static void replantLater(EntityPlayer p, int x, int y, int z) {
        net.minecraft.block.Block below = p.worldObj.getBlock(x, y - 1, z);
        if (below != net.minecraft.init.Blocks.dirt && below != net.minecraft.init.Blocks.grass) return;
        PENDING_REPLANT.add(new Object[] { p, x, y, z, p.worldObj.getTotalWorldTime() + 2, p.worldObj });
    }

    static final java.util.List<Object[]> PENDING_REPLANT = new java.util.ArrayList<>();

    @SubscribeEvent
    public void worldTick(TickEvent.WorldTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.world.isRemote || PENDING_REPLANT.isEmpty()) return;
        java.util.Iterator<Object[]> it = PENDING_REPLANT.iterator();
        while (it.hasNext()) {
            Object[] r = it.next();
            EntityPlayer p = (EntityPlayer) r[0];
            if (p.isDead || p.worldObj != r[5]) { // gone, or left the world the tree stood in
                it.remove();
                continue;
            }
            if (p.worldObj != e.world || e.world.getTotalWorldTime() < (Long) r[4]) continue;
            it.remove();
            ForgeWork.replantAt(p, e.world, (Integer) r[1], (Integer) r[2], (Integer) r[3]);
        }
    }

    // ---- digging speed: Quarrier and Woodsman

    @SubscribeEvent
    public void breakSpeed(PlayerEvent.BreakSpeed e) {
        ItemStack held = e.entityPlayer.getCurrentEquippedItem();
        if (!ForgedTools.isTool(held) || ForgedTools.isBroken(held)) return;
        Map<String, Double> marks = Mastery.powers(held);
        if (marks.isEmpty()) return;
        float speed = e.newSpeed;
        Double q = marks.get(Mastery.QUARRIER), w = marks.get(Mastery.WOODSMAN);
        if (q != null && ((ItemForgedTool) held.getItem()).effectiveOn(e.block, e.metadata))
            speed *= 1 + Mastery.quarrier(q);
        Material m = e.block.getMaterial();
        if (w != null && (m == Material.wood || m == Material.leaves || m == Material.plants || m == Material.vine))
            speed *= 1 + Mastery.quarrier(w);
        e.newSpeed = speed;
    }

    // ---- the scythe; washing dyed armour in a cauldron (1.7.1)

    @SubscribeEvent
    public void interact(PlayerInteractEvent e) {
        if (e.action != PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK || e.world.isRemote) return;
        ItemStack held = e.entityPlayer.getCurrentEquippedItem();
        if (ForgedGear.isArmour(held) && e.world.getBlock(e.x, e.y, e.z) == net.minecraft.init.Blocks.cauldron) {
            int level = e.world.getBlockMetadata(e.x, e.y, e.z);
            if (level > 0 && ArmourLook.wash(held)) {
                net.minecraft.init.Blocks.cauldron.func_150024_a(e.world, e.x, e.y, e.z, level - 1);
                e.setCanceled(true);
            }
            return;
        }
        if (ForgedTools.kind(held) != 7 || ForgedTools.isBroken(held)) return;
        if (ForgeWork.reap(e.entityPlayer, e.world, held, e.x, e.y, e.z) > 0) e.setCanceled(true);
    }

    // ---- kills: Lustrous

    private static java.lang.reflect.Method xpOf;

    @SubscribeEvent
    public void death(LivingDeathEvent e) {
        if (e.entityLiving.worldObj.isRemote || !(e.source.getEntity() instanceof EntityPlayer p)
            || e.entityLiving instanceof EntityPlayer) return;
        ItemStack held = p.getCurrentEquippedItem();
        if (!ForgedTools.isTool(held) || ForgedTools.isBroken(held)) return;
        Double l = ForgedTools.stats(held).traits.get(MetalTraits.LUSTROUS);
        if (l == null) return;
        try {
            if (xpOf == null) xpOf = ReflectionHelper.findMethod(
                EntityLivingBase.class,
                e.entityLiving,
                new String[] { "func_70693_a", "getExperiencePoints" },
                EntityPlayer.class);
            int xp = (Integer) xpOf.invoke(e.entityLiving, p);
            int extra = (int) Math.round(xp * MetalTraits.lustrousExtra(l));
            if (extra > 0) e.entityLiving.worldObj.spawnEntityInWorld(
                new EntityXPOrb(
                    e.entityLiving.worldObj,
                    e.entityLiving.posX,
                    e.entityLiving.posY,
                    e.entityLiving.posZ,
                    extra));
        } catch (Throwable ignored) {}
    }

    // ---- Heatproof: a dropped piece or tool never burns

    @SubscribeEvent
    public void joined(EntityJoinWorldEvent e) {
        if (e.world.isRemote || !(e.entity instanceof EntityItem item)) return;
        ItemStack s = item.getEntityItem();
        Map<String, Double> t = ForgedTools.isTool(s)
            ? ForgedTools.stats(s) == null ? null : ForgedTools.stats(s).traits
            : ForgedGear.isPiece(s) && ForgedGear.stats(s) != null ? ForgedGear.stats(s).traits : null;
        if (t == null || !t.containsKey(MetalTraits.HEATPROOF)) return;
        try {
            ReflectionHelper.setPrivateValue(Entity.class, item, true, "field_70178_ae", "isImmuneToFire");
        } catch (Throwable ignored) {}
    }

    static void clear() {
        PENDING_REPLANT.clear();
        VEIN.clear();
    }

    /** Self-tests: a player for chat-free calls. */
    static boolean isReal(EntityPlayer p) {
        return p instanceof EntityPlayerMP && !(p instanceof net.minecraftforge.common.util.FakePlayer);
    }
}
