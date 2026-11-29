package com.valier.magic.embers.iv;

import java.util.List;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemSword;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.StatCollector;

import com.valier.magic.embers.net.EmbersNet;
import com.valier.magic.energy.ember.EmberItems;
import com.valier.magic.socket.ISocketHost;
import com.valier.magic.socket.SocketEvents;

/**
 * Grandhammer (IV): a great Astralite hammer. Every hit that lands is also an area strike: for
 * {@code grandhammerEmber} ember from your Mantle Jars, up to {@code grandhammerMaxHits} creatures in the 3x3 around
 * the one hit (and a block above and below) take {@code grandhammerSplash} damage and are knocked away from you. It
 * never strikes a player or a block, and without ember it is a plain heavy weapon. A socket host of IV's tier (5).
 */
public class ItemGrandhammer extends ItemSword implements ISocketHost {

    /** Self-tests: strikes, creatures struck around the target. */
    public int strikes, struck;

    public ItemGrandhammer(ToolMaterial m) {
        super(m);
        setUnlocalizedName("valiermagic.grandhammer");
        setTextureName("valiermagic:embers/grandhammer");
    }

    @Override
    public boolean hitEntity(ItemStack stack, EntityLivingBase target, EntityLivingBase attacker) {
        if (attacker instanceof EntityPlayer p && !p.worldObj.isRemote) strike(p, target);
        return super.hitEntity(stack, target, attacker);
    }

    /**
     * The area strike around {@code target} (server). Returns how many creatures around it were struck, or -1 when
     * the jars hadn't the ember (nothing happens then).
     */
    public int strike(EntityPlayer p, EntityLivingBase target) {
        if (!EmberItems.take(p, IvConfig.hammerEmber, false)) return -1;
        int bx = MathHelper.floor_double(target.posX), by = MathHelper.floor_double(target.posY),
            bz = MathHelper.floor_double(target.posZ);
        AxisAlignedBB box = AxisAlignedBB.getBoundingBox(bx - 1, by - 1, bz - 1, bx + 2, by + 3, bz + 2);
        @SuppressWarnings("unchecked")
        List<EntityLivingBase> near = p.worldObj.getEntitiesWithinAABB(EntityLivingBase.class, box);
        final float dmg = (float) IvConfig.hammerSplash;
        int n = 0;
        for (EntityLivingBase e : near) {
            if (n >= IvConfig.hammerMaxHits) break;
            if (e == target || e == p || e instanceof EntityPlayer || e.isDead || e.getHealth() <= 0) continue;
            SocketEvents.quietly(() -> {
                e.hurtResistantTime = 0;
                e.attackEntityFrom(DamageSource.causePlayerDamage(p), dmg);
            });
            knock(p, e, IvConfig.hammerKnock);
            n++;
        }
        knock(p, target, IvConfig.hammerKnock * 0.5);
        strikes++;
        struck += n;
        EmbersNet.fx(p.worldObj, 0, target.posX, target.posY + 0.2, target.posZ);
        p.worldObj.playSoundAtEntity(target, "random.explode", 0.5f, 1.6f);
        return n;
    }

    /** Pushes {@code e} away from the player, a little up. */
    static void knock(EntityPlayer p, EntityLivingBase e, double strength) {
        double dx = e.posX - p.posX, dz = e.posZ - p.posZ, d = Math.sqrt(dx * dx + dz * dz);
        if (d < 0.1) {
            dx = -MathHelper.sin(p.rotationYaw * (float) Math.PI / 180f);
            dz = MathHelper.cos(p.rotationYaw * (float) Math.PI / 180f);
            d = 1;
        }
        e.addVelocity(dx / d * strength, 0.3 * strength, dz / d * strength);
        e.velocityChanged = true;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean adv) {
        lines.add(
            StatCollector.translateToLocalFormatted(
                "valiermagic.embers.iv.grandhammer.tip",
                Math.round(IvConfig.hammerSplash),
                IvConfig.hammerMaxHits,
                Math.round(IvConfig.hammerEmber)));
    }

    @Override
    public boolean getIsRepairable(ItemStack tool, ItemStack material) {
        return IvContent.isAstralitePlate(material);
    }

    /** A socket host of IV's tier (5). */
    @Override
    public int hostTier(ItemStack stack) {
        return 5;
    }
}
