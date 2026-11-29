package com.valier.magic.sorcery.confluence.boss;

import java.util.Map;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;

import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketType;

/**
 * Which art a hit belongs to, for the bosses' wards: ember, star or plain. No weapon needs changing:
 * <ol>
 * <li>a damage type named {@code valiermagic.star*} is star; {@code valiermagic.ember*}, the Beam Cannon's and the
 * Blasting Core's are ember;</li>
 * <li>fire damage is ember, magic damage is star (Embers' bolts and weapons burn; starlight strikes as magic);</li>
 * <li>otherwise the weapon in the attacker's hand decides: the art whose socketed gems are stronger, else the school
 * whose item it is (an Embers or a Sorcery weapon);</li>
 * <li>anything else (a GregTech sword, an arrow) is plain.</li>
 * </ol>
 */
public final class ArtDamage {

    private ArtDamage() {}

    public static final int PLAIN = 0, EMBER = 1, STAR = 2;

    /** Damage the bosses deal: ember burns, star is magic, both name the art for anything that wants to tell. */
    public static DamageSource ember(Entity source, Entity attacker) {
        return (attacker == null || attacker == source ? new EntityDamageSource("valiermagic.ember", source)
            : new EntityDamageSourceIndirect("valiermagic.ember", source, attacker)).setFireDamage();
    }

    public static DamageSource star(Entity source, Entity attacker) {
        return (attacker == null || attacker == source ? new EntityDamageSource("valiermagic.star", source)
            : new EntityDamageSourceIndirect("valiermagic.star", source, attacker)).setMagicDamage()
                .setDamageBypassesArmor();
    }

    public static int artOf(DamageSource s) {
        if (s == null) return PLAIN;
        String type = s.getDamageType();
        if (type != null) {
            if (type.startsWith("valiermagic.star")) return STAR;
            if (type.startsWith("valiermagic.ember") || type.equals("valiermagic.beam_cannon")
                || type.equals("valiermagic.blast")) return EMBER;
        }
        if (s.isFireDamage()) return EMBER;
        if (s.isMagicDamage()) return STAR;
        Entity a = s.getEntity();
        if (a instanceof EntityLivingBase l) return artOf(l.getHeldItem());
        return PLAIN;
    }

    /** The art of a weapon: its stronger socketed art, else the school that made it; plain for anything else. */
    public static int artOf(ItemStack held) {
        if (held == null || held.getItem() == null) return PLAIN;
        double ember = 0, star = 0;
        try {
            for (Map.Entry<SocketType, Double> e : SocketHosts.powerByType(held)
                .entrySet()) {
                String school = e.getKey()
                    .school();
                if ("embers".equals(school)) ember += e.getValue();
                else if ("sorcery".equals(school)) star += e.getValue();
            }
        } catch (RuntimeException ignored) {} // not a socket host
        if (ember > star) return EMBER;
        if (star > ember) return STAR;
        String cls = held.getItem()
            .getClass()
            .getName();
        if (cls.startsWith("com.valier.magic.embers.")) return EMBER;
        if (cls.startsWith("com.valier.magic.sorcery.")) return STAR;
        return PLAIN;
    }

    public static String name(int art) {
        return art == EMBER ? "ember" : art == STAR ? "star" : "plain";
    }
}
