package com.valier.magic.confluence.gear;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.socket.ISocketHost;

/**
 * The Confluence Gauntlet (1.3), the casting instrument. It holds plates ({@link ItemGauntletPlate}), each a star Form
 * with an ember Force ({@link Invocation}): one at LV, one more each age to six at LuV. Use casts the chosen plate;
 * sneak-use picks the next. A cast costs the Force's ember (times its Form's cost and 1 + a quarter an age past LV)
 * from the Mantle Jars in your inventory, and only when it hits something. One cast a second.
 * <p>
 * NBT: {@code Plates [{Form, Force}]}, {@code Active}, {@code Ready} (world time of the next cast). Its age is its
 * ember core's ({@link ConfluenceGear#coreAge}).
 */
public class ItemConfluenceGauntlet extends Item implements ISocketHost, IConfluenceGear {

    public static final String PLATES = "Plates", ACTIVE = "Active", READY = "Ready", FORM = "Form", FORCE = "Force";
    public static final int COOLDOWN = 20;
    /** Self-tests: casts that hit. */
    public static long casts;

    public ItemConfluenceGauntlet() {
        setUnlocalizedName("valiermagic.confluence_gauntlet");
        setTextureName("valiermagic:confluence/confluence_gauntlet");
        setMaxStackSize(1);
    }

    public static int age(ItemStack s) {
        return Math.max(1, ConfluenceGear.coreAge(s));
    }

    /** Plates it holds at this age: one at LV, six from LuV. */
    public static int slots(int age) {
        return Math.max(1, Math.min(6, age));
    }

    /** A cast's power: its age. */
    public static double power(ItemStack s) {
        return age(s);
    }

    static NBTTagList plates(ItemStack s) {
        if (!s.hasTagCompound()) s.setTagCompound(new NBTTagCompound());
        return s.getTagCompound()
            .getTagList(PLATES, 10);
    }

    /** Sets a plate into the gauntlet; false if it is full or already holds that pair. */
    public static boolean insert(ItemStack gauntlet, String form, String force) {
        NBTTagList l = plates(gauntlet);
        if (l.tagCount() >= slots(age(gauntlet))) return false;
        for (int i = 0; i < l.tagCount(); i++) if (form.equals(
            l.getCompoundTagAt(i)
                .getString(FORM))
            && force.equals(
                l.getCompoundTagAt(i)
                    .getString(FORCE)))
            return false;
        NBTTagCompound p = new NBTTagCompound();
        p.setString(FORM, form);
        p.setString(FORCE, force);
        l.appendTag(p);
        gauntlet.getTagCompound()
            .setTag(PLATES, l);
        return true;
    }

    /** The chosen plate as {form, force}, or null. */
    public static String[] active(ItemStack s) {
        NBTTagList l = plates(s);
        if (l.tagCount() == 0) return null;
        int i = Math.floorMod(
            s.getTagCompound()
                .getInteger(ACTIVE),
            l.tagCount());
        NBTTagCompound p = l.getCompoundTagAt(i);
        return new String[] { p.getString(FORM), p.getString(FORCE) };
    }

    /** One cast now (server side): the hits it made, 0 if nothing happened (nothing taken). */
    public static int cast(EntityPlayer p, ItemStack s) {
        String[] plate = active(s);
        if (plate == null) return 0;
        Invocation.Form form = Invocation.form(plate[0]);
        Invocation.Force force = Invocation.force(plate[1]);
        if (form == null || force == null) return 0;
        long now = p.worldObj.getTotalWorldTime();
        if (now < s.getTagCompound()
            .getLong(READY)) return 0;
        int age = age(s);
        double cost = EmberBaubles.castCost(p, force.ember() * form.costMult() * (1 + 0.25 * (age - 1)));
        if (!EmberItems.take(p, cost, true)) {
            p.addChatMessage(new ChatComponentTranslation("valiermagic.gauntlet.noember"));
            return 0;
        }
        boolean quint = age >= 7; // from ZPM a cast also draws Quintessence from a worn Vial
        if (quint && !p.capabilities.isCreativeMode && !EmberBaubles.drawQuint(p, EmberBaubles.CAST_QUINT, true)) {
            p.addChatMessage(new ChatComponentTranslation("valiermagic.gauntlet.noquint"));
            return 0;
        }
        int hits = form.cast(p, force, power(s));
        if (hits <= 0) return 0;
        EmberItems.take(p, cost, false);
        if (quint && !p.capabilities.isCreativeMode) EmberBaubles.drawQuint(p, EmberBaubles.CAST_QUINT, false);
        s.getTagCompound()
            .setLong(READY, now + COOLDOWN);
        casts++;
        return hits;
    }

    @Override
    public ItemStack onItemRightClick(ItemStack s, World w, EntityPlayer p) {
        if (w.isRemote) return s;
        if (p.isSneaking()) {
            int n = plates(s).tagCount();
            if (n > 0) {
                s.getTagCompound()
                    .setInteger(
                        ACTIVE,
                        (s.getTagCompound()
                            .getInteger(ACTIVE) + 1) % n);
                String[] a = active(s);
                p.addChatMessage(new ChatComponentTranslation("valiermagic.gauntlet.chosen", name(a[0]), name(a[1])));
            }
            return s;
        }
        cast(p, s);
        return s;
    }

    static String name(String id) {
        return StatCollector.translateToLocal("valiermagic.invocation." + id);
    }

    @Override
    public int hostTier(ItemStack s) {
        return Math.min(com.valier.magic.socket.SocketPower.MAX_TIER, age(s) + 1);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        NBTTagList l = s.hasTagCompound() ? s.getTagCompound()
            .getTagList(PLATES, 10) : new NBTTagList();
        lines.add(StatCollector.translateToLocalFormatted("valiermagic.gauntlet.plates", l.tagCount(), slots(age(s))));
        String[] a = l.tagCount() > 0 ? active(s) : null;
        if (a != null)
            lines.add(StatCollector.translateToLocalFormatted("valiermagic.gauntlet.active", name(a[0]), name(a[1])));
    }
}
