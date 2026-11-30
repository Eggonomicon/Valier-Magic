package com.valier.magic.sorcery.realm;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;

import com.valier.magic.confluence.alchemy.Infusions;
import com.valier.magic.confluence.realm.Ascension;
import com.valier.magic.sorcery.automata.StarJobs;
import com.valier.magic.sorcery.confluence.boss.ArtDamage;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;

/**
 * The star half of the Ascendant state (1.5; Embers' Ascension grants it, once and for good): two more self-infusion
 * slots; an aura that strikes monsters within {@link #AURA} blocks every two seconds (never players, pets, owned
 * creatures or bosses, PvP or not); and a halo of both arts over the Ascendant's head that everyone near sees.
 */
public final class Ascendant {

    private Ascendant() {}

    /** Aura reach, damage a strike, most strikes a pulse. */
    public static final double AURA = 6;
    public static final float DAMAGE = 12;
    public static final int MAX = 4;

    /** Self-tests: aura strikes dealt. */
    public static long strikes;

    public static void init() {
        Infusions.registerExtraSlots(p -> Ascension.isAscended(p) ? 2 : 0);
        FMLCommonHandler.instance()
            .bus()
            .register(new Events());
    }

    /** One aura pulse around an Ascendant: strikes up to {@link #MAX} monsters; returns how many it struck. */
    public static int pulse(EntityPlayer p) {
        if (p == null || p.worldObj.isRemote || !Ascension.isAscended(p)) return 0;
        AxisAlignedBB box = p.boundingBox.expand(AURA, AURA / 2, AURA);
        List<?> found = p.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, box);
        int n = 0;
        for (Object o : found) {
            if (n >= MAX) break;
            EntityLivingBase e = (EntityLivingBase) o;
            if (e.getDistanceSqToEntity(p) > AURA * AURA || !StarJobs.wardable(p, e)) continue;
            if (e.attackEntityFrom(ArtDamage.star(p, p), DAMAGE)) {
                n++;
                strikes++;
            }
        }
        return n;
    }

    /** The halo: a ring of ember and starlight over the head, sent to the players near. */
    static void halo(EntityPlayer p) {
        if (!(p.worldObj instanceof WorldServer ws)) return;
        double y = p.posY + p.height + 0.35;
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4 + p.ticksExisted * 0.05;
            ws.func_147487_a(
                i % 2 == 0 ? "flame" : "fireworksSpark",
                p.posX + Math.cos(a) * 0.45,
                y,
                p.posZ + Math.sin(a) * 0.45,
                1,
                0,
                0,
                0,
                0);
        }
    }

    public static final class Events {

        @SubscribeEvent
        public void tick(TickEvent.PlayerTickEvent e) {
            if (e.phase != TickEvent.Phase.END || e.player.worldObj.isRemote) return;
            EntityPlayer p = e.player;
            int t = p.ticksExisted;
            if (t % 10 != 0 || !Ascension.isAscended(p)) return;
            if (!p.isInvisible()) halo(p);
            if (t % 40 == 0) pulse(p);
        }
    }
}
