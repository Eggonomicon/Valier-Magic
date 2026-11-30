package com.valier.magic.confluence.realm;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.Teams;
import com.valier.magic.confluence.block.ItemBlockNamed;
import com.valier.magic.embers.Content;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The realm's altars and the Heart's seal (1.5).
 * <ul>
 * <li><b>Warden Altars</b> on the three outer isles (meta 0 Cinder, 1 Forge, 2 Dim) call that isle's warden for a
 * Quintessence cluster. Each warden drops its Warden Key.</li>
 * <li><b>The Heart Lock</b> (meta 4) on the Heart isle's south edge takes the three keys, one at a time, for your team.
 * With all three, your team may walk onto the Heart isle; until then the seal sends you back to the Gate isle.</li>
 * <li><b>The Heart Altar</b> (meta 3) at the Heart's middle calls the Gyre.</li>
 * <li><b>Arena Altars</b> (metas 5 to 12) on eight stepping isles: the earlier bosses wait there, each called for a
 * Quintessence cluster, as at a circle but without its foci.</li>
 * </ul>
 * The seal is a look once a second at players in the realm, nothing more; it changes no blocks.
 */
public final class RealmAltars extends WorldSavedData {

    public static final String NAME = "valiermagic_realm";
    public static final int CINDER = 0, FORGE = 1, DIM = 2, HEART = 3, LOCK = 4, ARENA = 5;
    /** The earlier bosses, one an Arena Altar (meta 5 + i). */
    public static final String[] EARLIER = { "cinder_warden", "starfallen_knight", "twin_lights", "hollow_colossus",
        "dissonant", "starless", "aurora_serpent", "forge_father" };
    static final String[] BOSS = { "cinder_warden_realm", "forge_warden_realm", "dim_warden", "the_gyre" };

    public static Block altar;
    public static Item key;

    /** team -> keys set in the Heart Lock (bits 0 to 2). */
    final Map<String, Integer> keys = new HashMap<>();

    public RealmAltars(String name) {
        super(name);
    }

    public static RealmAltars get() {
        WorldServer w = DimensionManager.getWorld(0);
        RealmAltars r = (RealmAltars) w.mapStorage.loadData(RealmAltars.class, NAME);
        if (r == null) {
            r = new RealmAltars(NAME);
            w.mapStorage.setData(NAME, r);
        }
        return r;
    }

    static void register() {
        altar = Content.block(new BlockRealmAltar("realm_altar"), ItemBlockNamed.class);
        altar.setCreativeTab(ConfluenceContent.TAB);
        key = Content.item(new ItemWardenKey("warden_key"));
        key.setCreativeTab(ConfluenceContent.TAB);
    }

    /** True once this team has set all three keys in the Heart Lock. */
    public boolean unlocked(String team) {
        Integer k = keys.get(team);
        return k != null && (k & 7) == 7;
    }

    /** Sets a key for a team; the lang key of what happened. */
    public String setKey(String team, int which) {
        int k = keys.getOrDefault(team, 0);
        if ((k & 1 << which) != 0) return "valiermagic.realm.lock.has";
        keys.put(team, k | 1 << which);
        markDirty();
        return unlocked(team) ? "valiermagic.realm.lock.open" : "valiermagic.realm.lock.set";
    }

    /** True when this place is on the sealed Heart isle. */
    public static boolean onHeart(double x, double y, double z) {
        RealmLayout.Isle h = RealmLayout.HEART;
        double dx = x - h.x, dz = z - h.z;
        return dx * dx + dz * dz < (h.radius + 3) * (h.radius + 3) && y > h.top - h.depth - 8 && y < h.top + 40;
    }

    /** Self-tests: players sent back from the sealed Heart. */
    public static long turnedBack;

    /** Events: the Heart's seal. */
    public static final class Events {

        @SubscribeEvent
        public void tick(TickEvent.PlayerTickEvent e) {
            if (e.phase != TickEvent.Phase.END || e.player.worldObj.isRemote
                || (e.player.ticksExisted + e.player.getEntityId()) % 20 != 0
                || !RealmProvider.isRealm(e.player.worldObj)) return;
            if (e.player.capabilities.isCreativeMode || !onHeart(e.player.posX, e.player.posY, e.player.posZ)) return;
            if (get().unlocked(Teams.of(e.player.getUniqueID()))) return;
            if (e.player instanceof EntityPlayerMP mp) {
                int[] a = RealmLayout.arrival();
                Realm.teleport(mp, Realm.dimension, a[0] + 0.5, a[1], a[2] + 0.5);
                mp.addChatMessage(new ChatComponentTranslation("valiermagic.realm.sealed"));
                turnedBack++;
            }
        }
    }

    /** The altars and the Lock. */
    public static final class BlockRealmAltar extends Block {

        private final IIcon[] icons = new IIcon[6];

        BlockRealmAltar(String name) {
            super(Material.rock);
            setBlockName("valiermagic." + name);
            setBlockUnbreakable();
            setResistance(6_000_000f);
            setLightLevel(0.7f);
            setStepSound(soundTypeStone);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            for (int i = 0; i < 5; i++) icons[i] = reg.registerIcon("valiermagic:confluence/realm_altar_" + i);
            icons[5] = reg.registerIcon("valiermagic:confluence/realm_altar_arena");
            blockIcon = icons[0];
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int side, int meta) {
            return icons[meta >= ARENA ? 5 : Math.max(0, meta)];
        }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({ "rawtypes", "unchecked" })
        public void getSubBlocks(Item item, CreativeTabs tab, List list) {
            for (int i = 0; i < 5 + EARLIER.length; i++) list.add(new ItemStack(item, 1, i));
        }

        @Override
        public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
            float hz) {
            if (w.isRemote) return true;
            int meta = w.getBlockMetadata(x, y, z);
            ItemStack held = p.getHeldItem();
            String team = Teams.of(p.getUniqueID());
            if (meta == LOCK) {
                if (held == null || held.getItem() != key) {
                    p.addChatMessage(new ChatComponentTranslation("valiermagic.realm.lock.how"));
                    return true;
                }
                String what = get().setKey(team, Math.max(0, Math.min(2, held.getItemDamage())));
                if (!"valiermagic.realm.lock.has".equals(what) && --held.stackSize <= 0)
                    p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
                p.addChatMessage(new ChatComponentTranslation(what));
                if ("valiermagic.realm.lock.open".equals(what))
                    com.valier.magic.codex.Codex.event(p, "confluence.realm.heart");
                return true;
            }
            String id = meta >= ARENA ? EARLIER[Math.min(EARLIER.length - 1, meta - ARENA)] : BOSS[Math.min(meta, 3)];
            String why = RealmBosses.call(w, x, y, z, id, p, held);
            if (why != null) p.addChatMessage(new ChatComponentTranslation(why));
            else if (held != null && held.stackSize <= 0)
                p.inventory.setInventorySlotContents(p.inventory.currentItem, null);
            return true;
        }
    }

    /** Warden Keys: meta 0 Cinder, 1 Forge, 2 Dim. */
    public static final class ItemWardenKey extends Item {

        private final IIcon[] icons = new IIcon[3];

        ItemWardenKey(String name) {
            setUnlocalizedName("valiermagic." + name);
            setHasSubtypes(true);
            setMaxDamage(0);
        }

        @Override
        public String getUnlocalizedName(ItemStack s) {
            return super.getUnlocalizedName() + "." + Math.max(0, Math.min(2, s.getItemDamage()));
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerIcons(IIconRegister reg) {
            for (int i = 0; i < 3; i++) icons[i] = reg.registerIcon("valiermagic:confluence/warden_key_" + i);
            itemIcon = icons[0];
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIconFromDamage(int meta) {
            return icons[Math.max(0, Math.min(2, meta))];
        }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({ "rawtypes", "unchecked" })
        public void getSubItems(Item item, CreativeTabs tab, List list) {
            for (int i = 0; i < 3; i++) list.add(new ItemStack(item, 1, i));
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        keys.clear();
        NBTTagList l = tag.getTagList("Keys", 10);
        for (int i = 0; i < l.tagCount(); i++) {
            NBTTagCompound t = l.getCompoundTagAt(i);
            keys.put(t.getString("Team"), t.getInteger("Bits"));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        NBTTagList l = new NBTTagList();
        for (Map.Entry<String, Integer> e : keys.entrySet()) {
            NBTTagCompound t = new NBTTagCompound();
            t.setString("Team", e.getKey());
            t.setInteger("Bits", e.getValue());
            l.appendTag(t);
        }
        tag.setTag("Keys", l);
    }

    /** Self-tests only: forgets a test team's keys. */
    public void forgetForTests(String team) {
        keys.remove(team);
        markDirty();
    }
}
