package com.valier.magic.confluence.automata;

import java.util.List;
import java.util.UUID;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.embers.Content;
import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.socket.ISocketHost;
import com.valier.magic.socket.SocketEvents;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.PlayerEvent;

/**
 * The Lantern Companion (1.4): one a player, out of the cap. Bound into a Companion Bell at a circle (the Companion
 * Binding: the bell on the stone, Anima, a star salt and an ember salt on the plinths); rebinding at a stronger circle
 * raises its level (the circle's age). Its ember aspect picks its form (Iron a hound, Copper a moth, Lead a tortoise,
 * Silver an owl, Dawnstone a salamander), its star aspect the boon Sorcery gives while it is out.
 * <ul>
 * <li>Use the bell to call it, again to fold it. It follows its owner, hovering, and catches up when left behind.</li>
 * <li>It strikes monsters near its owner lightly (2 + level every 2 s; monsters only), and from HV gathers dropped
 * items
 * into its owner's inventory.</li>
 * <li>It costs 10 ember a minute from its owner's Mantle Jars, and folds into its bell when they run dry, its owner
 * logs off or changes dimension.</li>
 * <li>The bell is a socket host (1 socket at HV, up to 4): its effects work for the owner while the companion is
 * out.</li>
 * </ul>
 */
public final class Companions {

    private Companions() {}

    public static Item bell;
    /** Sorcery's boon: (owner, star aspect id, level), every 5 s while out. Null until Sorcery sets it. */
    public static TriConsumer boon;
    /** Self-tests: strikes, items gathered. */
    public static long strikes, gathered;

    public interface TriConsumer {

        void accept(EntityPlayer owner, String star, int level);
    }

    public static final String OWNER = "Owner", STAR = "Star", EMBER = "Ember", LEVEL = "Level", OUT = "Out";
    /** Companions out, by owner (server side). */
    static final java.util.Map<UUID, EntityCompanion> OUT_NOW = new java.util.concurrent.ConcurrentHashMap<>();

    public static void register() {
        bell = Content.item(new ItemCompanionBell("companion_bell"));
        bell.setCreativeTab(com.valier.magic.confluence.ConfluenceContent.TAB);
        cpw.mods.fml.common.registry.EntityRegistry.registerModEntity(
            EntityCompanion.class,
            "lantern_companion",
            40,
            com.valier.magic.ValierMagic.instance,
            64,
            2,
            true);
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new Events());
        // the bell's sockets work for its owner while the companion is out
        SocketEvents.EXTRA_HOSTS.add(p -> {
            EntityCompanion c = find(p);
            return c == null ? null : c.bellIn(p);
        });
    }

    static NBTTagCompound tag(ItemStack s) {
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        return s.getTagCompound();
    }

    /** Binds (or rebinds) a bell to a player with these aspects at this level; returns the bell. */
    public static ItemStack bind(ItemStack bell, UUID owner, Aspect star, Aspect ember, int level) {
        NBTTagCompound t = tag(bell);
        t.setString(OWNER, owner.toString());
        t.setString(STAR, star.id);
        t.setString(EMBER, ember.id);
        t.setInteger(LEVEL, Math.max(t.getInteger(LEVEL), level));
        return bell;
    }

    public static boolean bound(ItemStack bell) {
        return bell != null && bell.hasTagCompound()
            && bell.getTagCompound()
                .hasKey(OWNER);
    }

    public static int level(ItemStack bell) {
        return bell != null && bell.hasTagCompound() ? bell.getTagCompound()
            .getInteger(LEVEL) : 0;
    }

    /** The Companion Bell. */
    public static final class ItemCompanionBell extends Item implements ISocketHost {

        ItemCompanionBell(String name) {
            setUnlocalizedName("valiermagic." + name);
            setTextureName("valiermagic:confluence/" + name);
            setMaxStackSize(1);
        }

        @Override
        public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
            if (w.isRemote) return s;
            if (!bound(s)) {
                p.addChatMessage(new ChatComponentTranslation("valiermagic.companion.unbound"));
                return s;
            }
            if (!p.getUniqueID()
                .toString()
                .equals(
                    s.getTagCompound()
                        .getString(OWNER))) {
                p.addChatMessage(new ChatComponentTranslation("valiermagic.companion.notyours"));
                return s;
            }
            EntityCompanion out = find(p);
            if (out != null) {
                out.setDead();
                p.addChatMessage(new ChatComponentTranslation("valiermagic.companion.folded"));
                return s;
            }
            call(p, s);
            return s;
        }

        /** One socket at HV, up to four from LuV. */
        @Override
        public int hostTier(ItemStack s) {
            return Math.max(0, Math.min(3, level(s) - 3));
        }

        @Override
        public boolean socketsWork(ItemStack s) {
            return level(s) >= 3;
        }

        @Override
        @SuppressWarnings({ "rawtypes", "unchecked" })
        public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
            if (!bound(s)) {
                lines.add(StatCollector.translateToLocal("valiermagic.companion.unbound"));
                return;
            }
            NBTTagCompound t = s.getTagCompound();
            lines.add(
                StatCollector.translateToLocalFormatted(
                    "valiermagic.companion.tip",
                    StatCollector.translateToLocal("valiermagic.companion.form." + t.getString(EMBER)),
                    StatCollector.translateToLocal("valiermagic.aspect." + t.getString(STAR)),
                    t.getInteger(LEVEL)));
        }
    }

    /** Calls the bell's companion beside its owner. */
    public static EntityCompanion call(EntityPlayer p, ItemStack bell) {
        EntityCompanion c = new EntityCompanion(p.worldObj);
        NBTTagCompound t = bell.getTagCompound();
        c.setup(p.getUniqueID(), t.getString(STAR), t.getString(EMBER), t.getInteger(LEVEL));
        c.setPosition(p.posX + 1, p.posY + 1, p.posZ);
        p.worldObj.spawnEntityInWorld(c);
        OUT_NOW.put(p.getUniqueID(), c);
        return c;
    }

    /** The player's companion out in their world, or null. */
    public static EntityCompanion find(EntityPlayer p) {
        EntityCompanion c = OUT_NOW.get(p.getUniqueID());
        if (c == null) return null;
        if (c.isDead || c.worldObj != p.worldObj) {
            if (c.isDead) OUT_NOW.remove(p.getUniqueID(), c);
            return null;
        }
        return c;
    }

    /** The companion entity: hovers after its owner, strikes monsters lightly, gathers drops from HV. */
    public static class EntityCompanion extends EntityLiving {

        UUID owner;
        String star = "", ember = "";
        int level;

        public EntityCompanion(World w) {
            super(w);
            setSize(0.5f, 0.5f);
            noClip = true;
        }

        @Override
        public void setDead() {
            super.setDead();
            if (owner != null) OUT_NOW.remove(owner, this);
        }

        /** The owner's bell for this companion (the first bound bell of theirs they carry), or null. */
        ItemStack bellIn(EntityPlayer p) {
            for (ItemStack s : p.inventory.mainInventory) if (s != null && s.getItem() == bell
                && bound(s)
                && p.getUniqueID()
                    .toString()
                    .equals(
                        s.getTagCompound()
                            .getString(OWNER)))
                return s;
            return null;
        }

        void setup(UUID owner, String star, String ember, int level) {
            this.owner = owner;
            this.star = star;
            this.ember = ember;
            this.level = level;
            getDataWatcher().updateObject(20, ember);
        }

        @Override
        protected void entityInit() {
            super.entityInit();
            getDataWatcher().addObject(20, "");
        }

        public int level() {
            return level;
        }

        /** The owner's name (from the server's profile cache), or the start of their id. */
        public String ownerName() {
            if (owner == null) return "";
            net.minecraft.server.MinecraftServer s = net.minecraft.server.MinecraftServer.getServer();
            com.mojang.authlib.GameProfile g = s == null ? null
                : s.func_152358_ax()
                    .func_152652_a(owner);
            return g != null ? g.getName()
                : owner.toString()
                    .substring(0, 8);
        }

        /** The form (ember aspect id), for the renderer. */
        public String form() {
            return getDataWatcher().getWatchableObjectString(20);
        }

        @Override
        protected void applyEntityAttributes() {
            super.applyEntityAttributes();
            getEntityAttribute(SharedMonsterAttributes.maxHealth).setBaseValue(20);
        }

        @Override
        public boolean attackEntityFrom(DamageSource src, float amount) {
            return false; // a companion can't be hurt; it folds instead
        }

        @Override
        protected boolean canDespawn() {
            return false;
        }

        @Override
        public void moveEntityWithHeading(float strafe, float forward) {
            // it hovers: no gravity, no walking (onUpdate moves it)
        }

        @Override
        public boolean canBePushed() {
            return false;
        }

        @Override
        protected void collideWithEntity(net.minecraft.entity.Entity e) {}

        @Override
        public boolean allowLeashing() {
            return false;
        }

        @Override
        protected boolean interact(EntityPlayer p) {
            return false;
        }

        @Override
        public boolean writeToNBTOptional(NBTTagCompound tag) {
            return false; // never saved: it lives in its bell
        }

        EntityPlayer ownerPlayer() {
            return owner == null ? null : worldObj.func_152378_a(owner);
        }

        @Override
        public void onUpdate() {
            super.onUpdate();
            if (worldObj.isRemote) return;
            EntityPlayer p = ownerPlayer();
            if (p == null || p.isDead || p.dimension != dimension) {
                setDead();
                return;
            }
            // follow: hover beside the owner's shoulder, catch up past 16 blocks
            double tx = p.posX + Math.cos(ticksExisted * 0.05) * 1.2, ty = p.posY + 1.6,
                tz = p.posZ + Math.sin(ticksExisted * 0.05) * 1.2;
            if (getDistanceSqToEntity(p) > 256) setPosition(tx, ty, tz);
            else {
                motionX = (tx - posX) * 0.2;
                motionY = (ty - posY) * 0.2;
                motionZ = (tz - posZ) * 0.2;
                moveEntity(motionX, motionY, motionZ);
            }
            if ((ticksExisted + getEntityId()) % 20 != 0) return;
            work(p);
        }

        /** Once a second (also called by the self-tests). */
        public void work(EntityPlayer p) {
            // upkeep: 10 ember a minute
            if (ticksExisted % 1200 < 20 && !p.capabilities.isCreativeMode && !EmberItems.take(p, 10, false)) {
                p.addChatMessage(new ChatComponentTranslation("valiermagic.companion.dry"));
                setDead();
                return;
            }
            // strike: every 2 s, the nearest monster within 6 blocks of the owner
            if (ticksExisted % 40 < 20) {
                AxisAlignedBB box = p.boundingBox.expand(6, 3, 6);
                EntityLivingBase best = null;
                double bd = Double.MAX_VALUE;
                for (Object o : worldObj.getEntitiesWithinAABB(EntityLivingBase.class, box)) {
                    if (!(o instanceof IMob) || !(o instanceof EntityLivingBase e) || e.isDead) continue;
                    double d = e.getDistanceSqToEntity(p);
                    if (d < bd) {
                        bd = d;
                        best = e;
                    }
                }
                if (best != null) {
                    EntityLivingBase target = best;
                    SocketEvents.quietly(
                        () -> {
                            if (target.attackEntityFrom(DamageSource.causeIndirectMagicDamage(this, p), 2 + level))
                                strikes++;
                        });
                }
            }
            // gather drops from HV
            if (level >= 3)
                for (Object o : worldObj.getEntitiesWithinAABB(EntityItem.class, p.boundingBox.expand(4, 2, 4))) {
                    EntityItem it = (EntityItem) o;
                    if (it.isDead || it.delayBeforeCanPickup > 0) continue;
                    ItemStack s = it.getEntityItem();
                    int before = s.stackSize;
                    if (p.inventory.addItemStackToInventory(s)) it.setDead();
                    if (s.stackSize < before) gathered += before - s.stackSize;
                }
            // Sorcery's boon, every 5 s
            if (boon != null && ticksExisted % 100 < 20) boon.accept(p, star, level);
        }
    }

    /** Companions fold when their owner logs off or changes dimension. */
    public static final class Events {

        @SubscribeEvent
        public void loggedOut(PlayerEvent.PlayerLoggedOutEvent e) {
            EntityCompanion c = find(e.player);
            if (c != null) c.setDead();
        }

        @SubscribeEvent
        public void changedDim(PlayerEvent.PlayerChangedDimensionEvent e) {
            // the companion stays in the old world: it folds by itself on its next tick (owner not in its dimension)
        }
    }
}
