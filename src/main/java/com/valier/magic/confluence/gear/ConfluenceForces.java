package com.valier.magic.confluence.gear;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.confluence.ClaimCheck;
import com.valier.magic.confluence.Teams;
import com.valier.magic.socket.SocketEvents;

/**
 * Embers' fourteen ember Forces for the Confluence Gauntlet (1.3). Each does one bounded thing where a cast lands.
 * Harmful Forces never touch the caster's team, and touch another player only with PvP on; helpful ones touch only the
 * caster's team. Block changes go through a break event as the caster and the claim check, so claims and protection
 * mods stop them.
 * <ul>
 * <li><b>flame</b> 2 fire damage a power and 3 s alight; <b>mending</b> heals 2 a power; <b>concussion</b> 1 damage a
 * power and a hard knock back; <b>light</b> 20 s of night vision; <b>heat</b> 3 fire damage a power, or smelts the
 * block hit in place; <b>pull</b> draws the target to the caster; <b>binding</b> slows it hard for 2 s + power;
 * <b>lift</b> throws it up; <b>shatter</b> 1.5 armour-piercing damage a power, or breaks the block hit (up to
 * obsidian's hardness); <b>recall</b> sends the caster to their Waymark (Homeward); <b>quench</b> puts out a burning
 * teammate, or turns lava into obsidian and fire into air; <b>siphon</b> 1.5 damage a power, half of it healing the
 * caster; <b>phase</b> moves the caster to where the cast lands, up to 16 blocks, never into another team's claim;
 * <b>gravity</b> drags the target down.</li>
 * </ul>
 */
public final class ConfluenceForces {

    private ConfluenceForces() {}

    /** Recall's target, set by Homeward (1.3): the caster's Waymark, or null. */
    public static java.util.function.Function<EntityPlayer, int[]> waymark = p -> null;

    public static void register() {
        Invocation.registerForce(harm("flame", 40, (c, t, p) -> {
            hurt(
                c,
                t,
                DamageSource.causePlayerDamage(c)
                    .setFireDamage(),
                2 * p);
            t.setFire(3);
        }));
        Invocation.registerForce(
            help("mending", 60, (c, t, p) -> { if (t instanceof EntityLivingBase l) l.heal((float) (2 * p)); }));
        Invocation.registerForce(harm("concussion", 40, (c, t, p) -> {
            hurt(c, t, DamageSource.causePlayerDamage(c), p);
            double dx = t.posX - c.posX, dz = t.posZ - c.posZ, d = Math.max(0.1, Math.sqrt(dx * dx + dz * dz));
            t.addVelocity(dx / d * (1 + 0.3 * p), 0.4, dz / d * (1 + 0.3 * p));
            t.velocityChanged = true;
        }));
        Invocation.registerForce(
            help(
                "light",
                20,
                (c, t, p) -> {
                    if (t instanceof EntityLivingBase l)
                        l.addPotionEffect(new PotionEffect(Potion.nightVision.id, 400, 0, true));
                }));
        Invocation.registerForce(new Invocation.Force() {

            @Override
            public String id() {
                return "confluence.heat";
            }

            @Override
            public void onEntity(EntityPlayer c, Entity t, double p) {
                if (mayHarm(c, t)) hurt(
                    c,
                    t,
                    DamageSource.causePlayerDamage(c)
                        .setFireDamage(),
                    3 * p);
            }

            @Override
            public void onBlock(EntityPlayer c, MovingObjectPosition hit, double p) {
                World w = c.worldObj;
                Block b = w.getBlock(hit.blockX, hit.blockY, hit.blockZ);
                int meta = w.getBlockMetadata(hit.blockX, hit.blockY, hit.blockZ);
                ItemStack out = FurnaceRecipes.smelting()
                    .getSmeltingResult(new ItemStack(b, 1, meta));
                if (out == null || !(out.getItem() instanceof net.minecraft.item.ItemBlock ib)) return;
                if (!mayChange(c, hit.blockX, hit.blockY, hit.blockZ)) return;
                w.setBlock(hit.blockX, hit.blockY, hit.blockZ, ib.field_150939_a, out.getItemDamage(), 3);
            }

            @Override
            public double ember() {
                return 60;
            }
        });
        Invocation.registerForce(harm("pull", 30, (c, t, p) -> {
            double dx = c.posX - t.posX, dy = c.posY - t.posY, dz = c.posZ - t.posZ;
            double d = Math.max(0.5, Math.sqrt(dx * dx + dy * dy + dz * dz)), s = Math.min(2.5, 0.5 + 0.2 * p);
            t.addVelocity(dx / d * s, Math.max(0.2, dy / d * s), dz / d * s);
            t.velocityChanged = true;
        }));
        Invocation.registerForce(harm("binding", 40, (c, t, p) -> {
            if (t instanceof EntityLivingBase l)
                l.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, (int) (20 * (2 + p)), 3, false));
        }));
        Invocation.registerForce(harm("lift", 40, (c, t, p) -> {
            t.addVelocity(0, Math.min(2.0, 0.8 + 0.1 * p), 0);
            t.velocityChanged = true;
        }));
        Invocation.registerForce(new Invocation.Force() {

            @Override
            public String id() {
                return "confluence.shatter";
            }

            @Override
            public void onEntity(EntityPlayer c, Entity t, double p) {
                if (mayHarm(c, t)) hurt(
                    c,
                    t,
                    DamageSource.causePlayerDamage(c)
                        .setDamageBypassesArmor(),
                    1.5 * p);
            }

            @Override
            public void onBlock(EntityPlayer c, MovingObjectPosition hit, double p) {
                World w = c.worldObj;
                int x = hit.blockX, y = hit.blockY, z = hit.blockZ;
                Block b = w.getBlock(x, y, z);
                float hard = b.getBlockHardness(w, x, y, z);
                if (hard < 0 || hard > Blocks.obsidian.getBlockHardness(w, x, y, z)) return; // never bedrock or harder
                if (!mayChange(c, x, y, z)) return;
                b.dropBlockAsItem(w, x, y, z, w.getBlockMetadata(x, y, z), 0);
                w.setBlockToAir(x, y, z);
            }

            @Override
            public double ember() {
                return 80;
            }
        });
        Invocation.registerForce(new Invocation.Force() {

            @Override
            public String id() {
                return "confluence.recall";
            }

            @Override
            public void onEntity(EntityPlayer c, Entity t, double p) {}

            @Override
            public void onBlock(EntityPlayer c, MovingObjectPosition hit, double p) {
                int[] at = waymark.apply(c);
                if (at == null || at[0] != c.dimension) return; // across dimensions from UHV (Homeward decides)
                if (!ClaimCheck.allowed(c.worldObj, at[1] >> 4, at[3] >> 4, Teams.of(c.getUniqueID()))) return;
                c.setPositionAndUpdate(at[1] + 0.5, at[2] + 1, at[3] + 0.5);
            }

            @Override
            public boolean helpful() {
                return true;
            }

            @Override
            public double ember() {
                return 400;
            }
        });
        Invocation.registerForce(new Invocation.Force() {

            @Override
            public String id() {
                return "confluence.quench";
            }

            @Override
            public void onEntity(EntityPlayer c, Entity t, double p) {
                if (t instanceof EntityPlayer o && Teams.same(c.getUniqueID(), o.getUniqueID())) o.extinguish();
            }

            @Override
            public void onBlock(EntityPlayer c, MovingObjectPosition hit, double p) {
                World w = c.worldObj;
                int x = hit.blockX, y = hit.blockY, z = hit.blockZ;
                // the face the cast hit: fire and lava sit there
                net.minecraftforge.common.util.ForgeDirection d = net.minecraftforge.common.util.ForgeDirection
                    .getOrientation(hit.sideHit);
                int fx = x + d.offsetX, fy = y + d.offsetY, fz = z + d.offsetZ;
                Block b = w.getBlock(fx, fy, fz);
                if (b == Blocks.fire && mayChange(c, fx, fy, fz)) w.setBlockToAir(fx, fy, fz);
                else if ((b == Blocks.lava || b == Blocks.flowing_lava) && mayChange(c, fx, fy, fz))
                    w.setBlock(fx, fy, fz, w.getBlockMetadata(fx, fy, fz) == 0 ? Blocks.obsidian : Blocks.cobblestone);
            }

            @Override
            public boolean helpful() {
                return true;
            }

            @Override
            public double ember() {
                return 30;
            }
        });
        Invocation.registerForce(harm("siphon", 60, (c, t, p) -> {
            float dealt = hurt(
                c,
                t,
                DamageSource.causePlayerDamage(c)
                    .setMagicDamage(),
                1.5 * p);
            if (dealt > 0) c.heal(dealt / 2);
        }));
        Invocation.registerForce(new Invocation.Force() {

            @Override
            public String id() {
                return "confluence.phase";
            }

            @Override
            public void onEntity(EntityPlayer c, Entity t, double p) {}

            @Override
            public void onBlock(EntityPlayer c, MovingObjectPosition hit, double p) {
                net.minecraftforge.common.util.ForgeDirection d = net.minecraftforge.common.util.ForgeDirection
                    .getOrientation(hit.sideHit);
                double x = hit.blockX + d.offsetX + 0.5, y = hit.blockY + d.offsetY, z = hit.blockZ + d.offsetZ + 0.5;
                if (c.getDistanceSq(x, y, z) > 16 * 16) return;
                if (!ClaimCheck
                    .allowed(c.worldObj, (int) Math.floor(x) >> 4, (int) Math.floor(z) >> 4, Teams.of(c.getUniqueID())))
                    return;
                if (!c.worldObj.isAirBlock((int) Math.floor(x), (int) y, (int) Math.floor(z))
                    || !c.worldObj.isAirBlock((int) Math.floor(x), (int) y + 1, (int) Math.floor(z))) return;
                c.setPositionAndUpdate(x, y, z);
                c.fallDistance = 0;
            }

            @Override
            public boolean helpful() {
                return true;
            }

            @Override
            public double ember() {
                return 200;
            }
        });
        Invocation.registerForce(harm("gravity", 40, (c, t, p) -> {
            t.addVelocity(0, -Math.min(2.0, 0.8 + 0.1 * p), 0);
            t.velocityChanged = true;
        }));
    }

    interface Hit {

        void apply(EntityPlayer caster, Entity target, double power);
    }

    /** A Force that only ever harms: never the caster's team, players only with PvP on. */
    static Invocation.Force harm(String name, double ember, Hit hit) {
        return new Invocation.Force() {

            @Override
            public String id() {
                return "confluence." + name;
            }

            @Override
            public void onEntity(EntityPlayer c, Entity t, double p) {
                if (mayHarm(c, t)) hit.apply(c, t, p);
            }

            @Override
            public double ember() {
                return ember;
            }
        };
    }

    /** A Force that only ever helps: the caster's team only (the caster too). */
    static Invocation.Force help(String name, double ember, Hit hit) {
        return new Invocation.Force() {

            @Override
            public String id() {
                return "confluence." + name;
            }

            @Override
            public void onEntity(EntityPlayer c, Entity t, double p) {
                if (t instanceof EntityPlayer o && Teams.same(c.getUniqueID(), o.getUniqueID())) hit.apply(c, t, p);
            }

            @Override
            public boolean helpful() {
                return true;
            }

            @Override
            public double ember() {
                return ember;
            }
        };
    }

    /** Never the caster or their team; another player only with PvP on. */
    public static boolean mayHarm(EntityPlayer c, Entity t) {
        if (t == c || !(t instanceof EntityLivingBase)) return false;
        if (t instanceof EntityPlayer o) {
            if (Teams.same(c.getUniqueID(), o.getUniqueID())) return false;
            MinecraftServer s = MinecraftServer.getServer();
            return s != null && s.isPVPEnabled();
        }
        return true;
    }

    /** Deals damage without setting off socket effects again; returns what was dealt (0 if refused). */
    static float hurt(EntityPlayer c, Entity t, DamageSource src, double amount) {
        float[] dealt = { 0 };
        if (!(t instanceof EntityLivingBase l)) return 0;
        SocketEvents.quietly(() -> {
            float before = l.getHealth();
            if (l.attackEntityFrom(src, (float) amount)) dealt[0] = Math.max(0, before - l.getHealth());
        });
        return dealt[0];
    }

    /** The caster may change this block: claims, then a break event as the caster. */
    public static boolean mayChange(EntityPlayer c, int x, int y, int z) {
        World w = c.worldObj;
        if (!w.blockExists(x, y, z)) return false;
        if (!ClaimCheck.allowed(w, x >> 4, z >> 4, Teams.of(c.getUniqueID()))) return false;
        BlockEvent.BreakEvent ev = new BlockEvent.BreakEvent(
            x,
            y,
            z,
            w,
            w.getBlock(x, y, z),
            w.getBlockMetadata(x, y, z),
            c);
        MinecraftForge.EVENT_BUS.post(ev);
        return !ev.isCanceled();
    }
}
