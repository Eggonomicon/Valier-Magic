package com.valier.magic.sorcery.socket;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import net.minecraft.block.Block;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MathHelper;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.StatCollector;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.socket.SocketEffect;
import com.valier.magic.sorcery.sky.Constellation;

/**
 * What a constellation gem does in a socket. Every effect grows with the socket's power (1.6^tier x grade x host x the
 * crystal's quality; about 4 for a fresh HV gem): the numbers below are per point of power.
 * <ul>
 * <li>aevitas: heals 0.15 hearts a second per power (worn or held); armara: takes 4% less damage per power (max 60%);
 * discidia: deals 5% more damage per power; evorsio: breaks the 3 x 3 face around a mined block; vicio: Speed while
 * worn (II from power 6);</li>
 * <li>lucerna: night vision; mineralis: 6% per power that an ore drops twice; horologium: digs 8% faster per power;
 * octans: water breathing, and no slower digging under water; bootes: right-click the air to bring nearby animals
 * into love; fornax: smelts what it mines (25% per power); pelotrum: right-click the air to ripen crops
 * around;</li>
 * <li>gelu: slows what it hits; ulteria: right-click the air to blink 4 + power blocks ahead; alcara: 10% per power of
 * a little extra Xp from blocks; vorux: heals 3% per power of the damage dealt.</li>
 * </ul>
 * The "use" effects (bootes, pelotrum, ulteria) rest a few seconds between uses. The periodic ones run from the socket
 * core's {@code tick} hook (every 20 ticks).
 */
public final class ConstellationGemEffect implements SocketEffect {

    final Constellation c;
    /** Last use of a "use" effect per player and constellation (world time). */
    static final Map<UUID, long[]> LAST_USE = new HashMap<>();
    /** Set while evorsio breaks its neighbours, so their breaking doesn't spread again. */
    static boolean breaking;

    public ConstellationGemEffect(Constellation c) {
        this.c = c;
    }

    @Override
    public float breakSpeed(EntityPlayer player, ItemStack host, Block block, int meta, float speed, double power) {
        switch (c.name) {
            case "horologium":
                return speed * (float) (1 + 0.08 * power);
            case "octans":
                return player.isInsideOfMaterial(Material.water) ? speed * 5F : speed; // undoes the 1/5 under water
            default:
                return speed;
        }
    }

    @Override
    public void harvest(EntityPlayer player, ItemStack host, BlockEvent.HarvestDropsEvent e, double power) {
        World w = e.world;
        switch (c.name) {
            case "fornax": {
                if (e.isSilkTouching || w.rand.nextDouble() >= 0.25 * power) return;
                for (int i = 0; i < e.drops.size(); i++) {
                    ItemStack d = e.drops.get(i);
                    ItemStack smelted = d == null ? null
                        : FurnaceRecipes.smelting()
                            .getSmeltingResult(d);
                    if (smelted != null) {
                        ItemStack s = smelted.copy();
                        s.stackSize = Math.max(1, smelted.stackSize * d.stackSize);
                        e.drops.set(i, s);
                    }
                }
                return;
            }
            case "mineralis": {
                if (e.isSilkTouching || !isOre(e.block, e.blockMetadata) || w.rand.nextDouble() >= 0.06 * power) return;
                int n = e.drops.size();
                for (int i = 0; i < n; i++) if (e.drops.get(i) != null) e.drops.add(
                    e.drops.get(i)
                        .copy());
                return;
            }
            case "alcara": {
                if (w.rand.nextDouble() >= 0.1 * power) return;
                w.spawnEntityInWorld(new EntityXPOrb(w, e.x + 0.5, e.y + 0.5, e.z + 0.5, 1 + w.rand.nextInt(3)));
                return;
            }
            case "evorsio":
                if (!breaking && player instanceof EntityPlayerMP) breakAround((EntityPlayerMP) player, e);
                return;
            default:
        }
    }

    /** Breaks the 3 x 3 face around the mined block that the player looks at (blocks no harder than it). */
    static void breakAround(EntityPlayerMP p, BlockEvent.HarvestDropsEvent e) {
        World w = e.world;
        float hard = e.block.getBlockHardness(w, e.x, e.y, e.z);
        int axis = Math.abs(p.rotationPitch) > 50 ? 1
            : (MathHelper.floor_double(p.rotationYaw * 4.0 / 360.0 + 0.5) & 1) == 0 ? 2 : 0;
        breaking = true;
        try {
            for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
                if (a == 0 && b == 0) continue;
                // axis 1: looking up or down, the horizontal face; 2: facing north/south, the x-y face; 0: the z-y face
                int x = e.x + (axis == 0 ? 0 : a), y = e.y + (axis == 1 ? 0 : b),
                    z = e.z + (axis == 1 ? b : axis == 0 ? a : 0);
                Block bl = w.getBlock(x, y, z);
                if (bl.isAir(w, x, y, z) || bl.hasTileEntity(w.getBlockMetadata(x, y, z))) continue;
                float h = bl.getBlockHardness(w, x, y, z);
                if (h < 0 || h > hard + 0.5F || !bl.canHarvestBlock(p, w.getBlockMetadata(x, y, z))) continue;
                p.theItemInWorldManager.tryHarvestBlock(x, y, z);
            }
        } finally {
            breaking = false;
        }
    }

    static boolean isOre(Block b, int meta) {
        ItemStack s = new ItemStack(b, 1, meta);
        if (s.getItem() == null) return false;
        for (int id : OreDictionary.getOreIDs(s)) if (OreDictionary.getOreName(id)
            .startsWith("ore")) return true;
        return b.getUnlocalizedName()
            .contains("ore");
    }

    @Override
    public float attack(EntityPlayer player, ItemStack host, EntityLivingBase target, float damage, double power) {
        switch (c.name) {
            case "discidia":
                return damage * (float) (1 + 0.05 * power);
            case "gelu":
                target.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 60, power >= 6 ? 1 : 0));
                return damage;
            case "vorux":
                player.heal((float) (damage * 0.03 * power));
                return damage;
            default:
                return damage;
        }
    }

    @Override
    public float defend(EntityPlayer player, ItemStack host, DamageSource source, float damage, double power) {
        if ("armara".equals(c.name) && !source.isUnblockable())
            return damage * (float) (1 - Math.min(0.6, 0.04 * power));
        return damage;
    }

    @Override
    public void use(EntityPlayer player, ItemStack host, double power) {
        World w = player.worldObj;
        switch (c.name) {
            case "ulteria": {
                if (!rested(player, 60)) return;
                double reach = 4 + power;
                Vec3 eye = Vec3.createVectorHelper(player.posX, player.posY + player.getEyeHeight(), player.posZ);
                Vec3 look = player.getLookVec();
                Vec3 end = eye.addVector(look.xCoord * reach, look.yCoord * reach, look.zCoord * reach);
                MovingObjectPosition hit = w.rayTraceBlocks(eye, end, false);
                double d = hit == null ? reach : Math.max(0, eye.distanceTo(hit.hitVec) - 1.0);
                double x = player.posX + look.xCoord * d, y = player.posY + look.yCoord * d,
                    z = player.posZ + look.zCoord * d;
                if (player instanceof EntityPlayerMP && ((EntityPlayerMP) player).playerNetServerHandler != null)
                    ((EntityPlayerMP) player).playerNetServerHandler
                        .setPlayerLocation(x, y, z, player.rotationYaw, player.rotationPitch);
                else player.setPosition(x, y, z);
                player.fallDistance = 0;
                return;
            }
            case "bootes": {
                if (!rested(player, 200)) return;
                double r = 4 + power;
                @SuppressWarnings("unchecked")
                List<EntityAnimal> animals = w.getEntitiesWithinAABB(
                    EntityAnimal.class,
                    AxisAlignedBB.getBoundingBox(
                        player.posX - r,
                        player.posY - 2,
                        player.posZ - r,
                        player.posX + r,
                        player.posY + 3,
                        player.posZ + r));
                for (EntityAnimal a : animals) if (a.getGrowingAge() == 0 && !a.isInLove()) a.func_146082_f(player);
                return;
            }
            case "pelotrum": {
                if (!rested(player, 200)) return;
                int r = 2 + (int) (power / 3), px = MathHelper.floor_double(player.posX),
                    py = MathHelper.floor_double(player.posY), pz = MathHelper.floor_double(player.posZ);
                for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++) for (int dy = -1; dy <= 1; dy++) {
                    int x = px + dx, y = py + dy, z = pz + dz;
                    Block b = w.getBlock(x, y, z);
                    if (b instanceof IGrowable && ((IGrowable) b).func_149851_a(w, x, y, z, false))
                        ((IGrowable) b).func_149853_b(w, w.rand, x, y, z);
                }
                return;
            }
            default:
        }
    }

    /** Periodic effects: called by the socket core every 20 ticks for the held host and worn armour. */
    public void tick(EntityPlayer player, ItemStack host, boolean worn, double power) {
        switch (c.name) {
            case "aevitas":
                if (player.getHealth() < player.getMaxHealth()) player.heal((float) (0.3 * power));
                return;
            case "vicio":
                if (worn) player.addPotionEffect(new PotionEffect(Potion.moveSpeed.id, 50, power >= 6 ? 1 : 0, true));
                return;
            case "lucerna": {
                PotionEffect pe = player.getActivePotionEffect(Potion.nightVision);
                if (pe == null || pe.getDuration() < 220)
                    player.addPotionEffect(new PotionEffect(Potion.nightVision.id, 300, 0, true));
                return;
            }
            case "octans":
                if (player.isInsideOfMaterial(Material.water)) player.setAir(300);
                return;
            default:
        }
    }

    @Override
    public void tooltip(ItemStack host, double power, List<String> lines) {
        lines.add("  " + StatCollector.translateToLocal("valiersorcery.gem." + c.name + ".effect"));
    }

    /** True (and the use is marked) if this player's last use of this constellation is {@code ticks} ago or more. */
    boolean rested(EntityPlayer player, int ticks) {
        long now = player.worldObj.getTotalWorldTime();
        long[] last = LAST_USE.computeIfAbsent(player.getUniqueID(), k -> new long[16]);
        if (last[c.index] != 0 && now - last[c.index] < ticks) return false;
        last[c.index] = now;
        return true;
    }
}
