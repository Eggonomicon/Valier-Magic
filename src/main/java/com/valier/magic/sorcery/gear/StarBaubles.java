package com.valier.magic.sorcery.gear;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import com.valier.magic.bauble.Trinkets;
import com.valier.magic.sorcery.sky.Gathering;
import com.valier.magic.sorcery.sky.SkyEvents;

import cpw.mods.fml.common.eventhandler.EventPriority;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * The star baubles (1.3) besides the Star Vessel:
 * <ul>
 * <li><b>Confluence Cloak</b> (EV, cape): slow fall and no fall damage; at night under the open sky it fills the
 * wearer's Star Vessels (as a Luminous Crafting Table gathers there).</li>
 * <li><b>Astrolabe Circlet</b> (IV, head): tonight's constellations on the HUD (client); Star Retorts and Attunement
 * Altars within 8 blocks of the wearer work twice as fast ({@link #astrolabeNear}).</li>
 * <li><b>Eventide Locket</b> (UV, amulet): once a day, a blow that would kill the wearer is turned aside: they are
 * healed
 * to three hearts and blink to their bed in this dimension (the world spawn without one).</li>
 * </ul>
 */
public final class StarBaubles {

    private StarBaubles() {}

    public static ItemStarBauble cloak, circlet, locket;
    public static final String LOCKET_USED = "LastBlink";
    public static final long LOCKET_REST = 24000;

    /** preInit. */
    public static void register() {
        cloak = reg(new ItemStarBauble("confluence_cloak", "cape") {

            @Override
            protected void wornTick(ItemStack s, EntityPlayer p) {
                if (!p.onGround && p.motionY < -0.3 && !p.capabilities.isFlying) {
                    p.motionY = -0.3; // slow fall, both sides (the client moves the player)
                    p.fallDistance = 0;
                }
                if (p.worldObj.isRemote || (p.ticksExisted + 3) % 20 != 0) return;
                World w = p.worldObj;
                int x = (int) Math.floor(p.posX), y = (int) Math.floor(p.posY + 1), z = (int) Math.floor(p.posZ);
                if (!w.canBlockSeeTheSky(x, y, z)) return;
                double r = Math.max(0, Gathering.rate(w, SkyEvents.seed(w), x, y, z, 20)) * 20 * grade(s);
                if (r <= 0) return;
                for (ItemStack v : p.inventory.mainInventory) if (v != null && v.getItem() instanceof ItemStarVessel
                    && ItemStarVessel.get(v) < ItemStarVessel.capacity(v)) {
                        ItemStarVessel.set(v, ItemStarVessel.get(v) + r);
                        break;
                    }
            }
        }, "confluence_cloak");
        circlet = reg(new ItemStarBauble("astrolabe_circlet", "head") {

            @Override
            protected void wornTick(ItemStack s, EntityPlayer p) {} // the HUD is drawn by StarEffectsClient
        }, "astrolabe_circlet");
        locket = reg(new ItemStarBauble("eventide_locket", "amulet") {

            @Override
            protected void wornTick(ItemStack s, EntityPlayer p) {}
        }, "eventide_locket");
        MinecraftForge.EVENT_BUS.register(new Events());
    }

    private static ItemStarBauble reg(ItemStarBauble i, String name) {
        cpw.mods.fml.common.registry.GameRegistry.registerItem(i, name);
        return i;
    }

    /**
     * Whether a player wearing an Astrolabe Circlet is within 8 blocks of (x, y, z): Star Retorts and Attunement Altars
     * near one work twice as fast. One look at the world's players.
     */
    public static boolean astrolabeNear(World w, int x, int y, int z) {
        if (w == null || circlet == null) return false;
        for (Object o : w.playerEntities) {
            EntityPlayer p = (EntityPlayer) o;
            ItemStack c = Trinkets.worn(p, circlet);
            if (c == null) continue;
            double r = 4 + 4 * grade(c); // 8, 12, 16 blocks by grade
            if (p.getDistanceSq(x + 0.5, y + 0.5, z + 0.5) <= r * r) return true;
        }
        return false;
    }

    /** A bauble's grade (1 to 3; two of a grade make the next at a crafting table, Embers' GradeRecipe). */
    public static int grade(ItemStack s) {
        return com.valier.magic.confluence.gear.EmberBaubles.grade(s);
    }

    /** The Eventide Locket's rest: a day, three quarters of one at grade II, half at grade III. */
    public static long locketRest(ItemStack l) {
        return LOCKET_REST * (5 - grade(l)) / 4;
    }

    /** Adds "Grade II" (or III) to a star bauble's tooltip. */
    @SuppressWarnings({ "rawtypes", "unchecked" })
    static void gradeLine(ItemStack s, java.util.List lines) {
        int g = grade(s);
        if (g > 1) lines.add(
            net.minecraft.util.StatCollector
                .translateToLocalFormatted("valiersorcery.bauble.grade", g == 2 ? "II" : "III"));
    }

    /** The Eventide Locket's turned-aside blow. */
    public static final class Events {

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void hurt(LivingHurtEvent e) {
            if (e.isCanceled() || !(e.entityLiving instanceof EntityPlayerMP p) || e.ammount < p.getHealth()) return;
            ItemStack l = Trinkets.worn(p, locket);
            if (l == null) return;
            long now = p.worldObj.getTotalWorldTime();
            NBTTagCompound t = l.hasTagCompound() ? l.getTagCompound() : new NBTTagCompound();
            if (t.hasKey(LOCKET_USED) && now - t.getLong(LOCKET_USED) < locketRest(l)) return;
            t.setLong(LOCKET_USED, now);
            l.setTagCompound(t);
            e.setCanceled(true);
            p.setHealth(6F);
            p.extinguish();
            p.fallDistance = 0;
            ChunkCoordinates bed = p.getBedLocation(p.dimension);
            ChunkCoordinates to = bed == null ? null
                : EntityPlayer.verifyRespawnCoordinates(p.worldObj, bed, p.isSpawnForced(p.dimension));
            if (to == null) to = p.worldObj.getSpawnPoint();
            p.setPositionAndUpdate(to.posX + 0.5, to.posY + 0.1, to.posZ + 0.5);
            p.addChatMessage(new ChatComponentTranslation("valiersorcery.locket.saved"));
        }
    }
}
