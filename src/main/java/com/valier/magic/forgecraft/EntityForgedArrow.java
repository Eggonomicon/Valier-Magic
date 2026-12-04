package com.valier.magic.forgecraft;

import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.ReflectionHelper;

/**
 * A shot forged arrow or bolt (or a plain arrow from a forged bow): a vanilla arrow that comes back as what was shot,
 * and remembers the bow's slot and its Executioner mark for the hit ({@link ForgeEvents}).
 */
public class EntityForgedArrow extends EntityArrow {

    /** What a pick-up gives back (null: a plain arrow). */
    public ItemStack ammo;
    /** The shooter's hotbar slot holding the bow or crossbow (for its mastery), and its Executioner power. */
    public int bowSlot = -1;
    public double executioner;

    public EntityForgedArrow(World w) {
        super(w);
    }

    public EntityForgedArrow(World w, EntityLivingBase shooter, float speed) {
        super(w, shooter, speed);
    }

    private boolean grounded() {
        try {
            return ReflectionHelper.getPrivateValue(EntityArrow.class, this, "field_70254_i", "inGround");
        } catch (Throwable t) {
            return false;
        }
    }

    @Override
    public void onCollideWithPlayer(EntityPlayer p) {
        if (worldObj.isRemote || !grounded() || arrowShake > 0) return;
        if (canBePickedUp == 0) return;
        boolean got = canBePickedUp == 2 && p.capabilities.isCreativeMode;
        if (canBePickedUp == 1) {
            ItemStack back = ammo != null ? ammo.copy() : new ItemStack(net.minecraft.init.Items.arrow);
            back.stackSize = 1;
            got = p.inventory.addItemStackToInventory(back);
        }
        if (got) {
            playSound("random.pop", 0.2f, ((rand.nextFloat() - rand.nextFloat()) * 0.7f + 1.0f) * 2.0f);
            p.onItemPickup(this, 1);
            setDead();
        }
    }

    @Override
    public void writeEntityToNBT(NBTTagCompound t) {
        super.writeEntityToNBT(t);
        if (ammo != null) t.setTag("ValierAmmo", ammo.writeToNBT(new NBTTagCompound()));
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound t) {
        super.readEntityFromNBT(t);
        if (t.hasKey("ValierAmmo")) ammo = ItemStack.loadItemStackFromNBT(t.getCompoundTag("ValierAmmo"));
    }
}
