package com.valier.magic.embers.iv;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;

import com.valier.magic.socket.SocketEffect;
import com.valier.magic.worldgen.WorldUtil;

/**
 * IV socket effects and the astral forged-tool trait. Every effect is capped. The runes: Sight (night vision and
 * invisible monsters shown) and Anchoring (no knockback, no being teleported by others). Astral (Astralite parts):
 * faster and harder under the open sky, more so in space.
 */
public final class IvEffects {

    private IvEffects() {}

    static String tr(String key, Object... args) {
        return "  " + StatCollector.translateToLocalFormatted("valiermagic.embers.iv." + key, args);
    }

    // ---------------------------------------------------------------- tungstensteel runes

    /**
     * Rune of Sight (worn or held), once a second: night vision for real players (renewed only when it runs low, so
     * one packet in ten seconds; never for fake players), and invisible monsters within 8 + power blocks (at most 24)
     * become visible, up to {@code sightMobs} a second (their invisibility is taken off).
     */
    public static final class Sight implements SocketEffect {

        /** Self-tests: monsters revealed. */
        public int revealed;

        public static double radius(double power) {
            return Math.min(24, 8 + power);
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            if (p instanceof EntityPlayerMP mp && !(p instanceof FakePlayer) && mp.playerNetServerHandler != null) {
                PotionEffect nv = p.getActivePotionEffect(Potion.nightVision);
                if (nv == null || nv.getDuration() < 220)
                    p.addPotionEffect(new PotionEffect(Potion.nightVision.id, 300, 0, true));
            }
            reveal(p.worldObj, p.posX, p.posY, p.posZ, radius(power));
        }

        /** Shows invisible monsters around a point; returns how many. */
        public int reveal(World w, double x, double y, double z, double r) {
            AxisAlignedBB box = AxisAlignedBB.getBoundingBox(x - r, y - r, z - r, x + r, y + r, z + r);
            @SuppressWarnings("unchecked")
            List<EntityLiving> near = w.getEntitiesWithinAABB(EntityLiving.class, box);
            int n = 0;
            for (EntityLiving e : near) {
                if (n >= IvConfig.sightMobs) break;
                if (!(e instanceof IMob) || e.isDead || !e.isInvisible()) continue;
                if (e.isPotionActive(Potion.invisibility)) e.removePotionEffect(Potion.invisibility.id);
                e.setInvisible(false);
                n++;
            }
            revealed += n;
            return n;
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("rune.sight.effect", Math.round(radius(power))));
        }
    }

    /**
     * Rune of Anchoring (worn): no knockback (resistance 0.5 + 0.05 x power, at most all of it), and nothing but your
     * own ender pearl can teleport you (hooked through Forge's teleport event, which mods' teleporting attacks fire);
     * both come off a second and a half after the rune stops being worn.
     */
    public static final class Anchoring implements SocketEffect {

        static final UUID MODIFIER = UUID.fromString("7a2b3c4d-5e6f-4a1b-9c8d-0e1f2a3b4c5d");
        /** When each player's anchoring runs out (renewed by every tick while worn; {@link IvEvents} takes it off). */
        final Map<EntityPlayer, Long> expires = new WeakHashMap<>();
        /** Self-tests: seconds anchored. */
        public int ticks;

        public static double resistance(double power) {
            return Math.min(1.0, 0.5 + 0.05 * power);
        }

        @Override
        public void tick(EntityPlayer p, ItemStack host, boolean worn, double power) {
            if (!worn) return;
            ticks++;
            IAttributeInstance kb = p.getEntityAttribute(SharedMonsterAttributes.knockbackResistance);
            AttributeModifier old = kb.getModifier(MODIFIER);
            double amount = resistance(power);
            if (old == null || Math.abs(old.getAmount() - amount) > 1e-6) {
                if (old != null) kb.removeModifier(old);
                kb.applyModifier(new AttributeModifier(MODIFIER, "Valier Anchoring", amount, 0).setSaved(false));
            }
            expires.put(p, p.worldObj.getTotalWorldTime() + 30);
        }

        /** Is this player anchored now? */
        public boolean anchored(EntityPlayer p) {
            Long until = expires.get(p);
            return until != null && until >= p.worldObj.getTotalWorldTime();
        }

        /** Takes the anchoring off (the rune no longer worn). */
        void clear(EntityPlayer p) {
            expires.remove(p);
            IAttributeInstance kb = p.getEntityAttribute(SharedMonsterAttributes.knockbackResistance);
            AttributeModifier old = kb == null ? null : kb.getModifier(MODIFIER);
            if (old != null) kb.removeModifier(old);
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(tr("rune.anchoring.effect", Math.round(100 * resistance(power))));
        }
    }

    // ---------------------------------------------------------------- the astral trait (Astralite parts)

    /** The astral trait's id. */
    public static final String ASTRAL = "embers.astral";

    /** 0, 1 under the open sky, 1.5 under a space sky. */
    public static double sky(EntityPlayer p) {
        World w = p == null ? null : p.worldObj;
        if (w == null || w.provider.hasNoSky) return 0;
        int x = MathHelper.floor_double(p.posX), y = MathHelper.floor_double(p.posY),
            z = MathHelper.floor_double(p.posZ);
        if (!w.canBlockSeeTheSky(x, y + 1, z)) return 0;
        return WorldUtil.isSpace(w) ? 1.5 : 1;
    }

    /**
     * Astral (Astralite heads and bindings): under the open sky, day or night, 4% x power faster (at most
     * {@code astralMiningCap}) and 3% x power harder hits (at most {@code astralDamageCap}); half again in space.
     */
    public static final class Astral implements SocketEffect {

        public static double mining(double power, double sky) {
            return Math.min(IvConfig.astralMining, 0.04 * power * sky);
        }

        public static double damage(double power, double sky) {
            return Math.min(IvConfig.astralDamage, 0.03 * power * sky);
        }

        @Override
        public float breakSpeed(EntityPlayer player, ItemStack host, Block block, int meta, float speed, double power) {
            double s = sky(player);
            return s <= 0 ? speed : (float) (speed * (1 + mining(power, s)));
        }

        @Override
        public float attack(EntityPlayer player, ItemStack host, EntityLivingBase target, float damage, double power) {
            double s = sky(player);
            return s <= 0 ? damage : (float) (damage * (1 + damage(power, s)));
        }

        @Override
        public void tooltip(ItemStack host, double power, List<String> lines) {
            lines.add(
                "  " + StatCollector.translateToLocalFormatted(
                    "valiermagic.tool_trait.embers.astral.tip",
                    Math.round(100 * mining(power, 1)),
                    Math.round(100 * damage(power, 1))));
        }
    }
}
