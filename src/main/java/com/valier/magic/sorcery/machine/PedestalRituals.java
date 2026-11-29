package com.valier.magic.sorcery.machine;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.IGrowable;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;

/**
 * The constellation rituals, one second at a time, for any {@link RitualSite}: a Ritual Pedestal (its own reach) or a
 * Confluence Circle's Constellation Vigil (the circle's reach; every block change through the circle's claim check).
 */
public final class PedestalRituals {

    private PedestalRituals() {}

    /** Where a ritual runs. */
    public interface RitualSite {

        World world();

        int x();

        int y();

        int z();

        /** The gem's GregTech tier (3 = HV): some rituals need EV or UHV. */
        int tier();

        /** Where a ritual's yield goes (an inventory, the circle's output, the ground). */
        void store(ItemStack s);

        /** Whether the ritual may change block (x, y, z) (claims, protection). */
        boolean mayChange(int x, int y, int z);

        /** Evorsio: breaks up to n natural blocks in the square of half-width q below the site; how many it broke. */
        int quarry(int n, int q);

        /** A per-ritual counter (starfall, herd): returns its value, then adds one. */
        int counter(String key);
    }

    /** One second of the ritual for constellation {@code name} at {@code site}; returns how many things it did. */
    public static int run(RitualSite site, String name, int r, boolean fed) {
        World w = site.world();
        int xCoord = site.x(), yCoord = site.y(), zCoord = site.z();
        AxisAlignedBB box = AxisAlignedBB
            .getBoundingBox(xCoord - r, yCoord - 3, zCoord - r, xCoord + r + 1, yCoord + 4, zCoord + r + 1);
        int done = 0, budget = fed ? 8 : 4;
        switch (name) {
            case "aevitas": { // growth: random spots around, up to the budget of growth steps
                for (int i = 0; i < budget * 6 && done < budget; i++) {
                    int x = xCoord + w.rand.nextInt(2 * r + 1) - r, z = zCoord + w.rand.nextInt(2 * r + 1) - r;
                    for (int y = yCoord - 2; y <= yCoord + 2; y++) {
                        Block b = w.getBlock(x, y, z);
                        if (b instanceof IGrowable && ((IGrowable) b).func_149851_a(w, x, y, z, false)) {
                            if (!site.mayChange(x, y, z)) break;
                            ((IGrowable) b).func_149853_b(w, w.rand, x, y, z);
                            done++;
                            break;
                        }
                    }
                }
                return done;
            }
            case "pelotrum": { // harvest: ripe crops reaped (drops kept) and replanted
                for (int x = xCoord - r; x <= xCoord + r && done < budget; x++)
                    for (int z = zCoord - r; z <= zCoord + r && done < budget; z++)
                        for (int y = yCoord - 2; y <= yCoord + 2; y++) {
                            Block b = w.getBlock(x, y, z);
                            if (!(b instanceof BlockCrops) || w.getBlockMetadata(x, y, z) < 7) continue;
                            if (!site.mayChange(x, y, z)) continue;
                            ArrayList<ItemStack> drops = b.getDrops(w, x, y, z, 7, 0);
                            for (ItemStack d : drops) if (d.getItem() instanceof net.minecraftforge.common.IPlantable) { // one
                                                                                                                         // seed
                                                                                                                         // sows
                                                                                                                         // again
                                d.stackSize--;
                                break;
                            }
                            w.setBlockMetadataWithNotify(x, y, z, 0, 3);
                            for (ItemStack d : drops) if (d.stackSize > 0) site.store(d);
                            done++;
                        }
                return done;
            }
            case "fornax": { // smelting field
                @SuppressWarnings("unchecked")
                List<EntityItem> items = w.getEntitiesWithinAABB(EntityItem.class, box);
                for (EntityItem e : items) {
                    if (done >= budget || e.isDead) continue;
                    ItemStack s = e.getEntityItem(), out = FurnaceRecipes.smelting()
                        .getSmeltingResult(s);
                    if (out == null) continue;
                    ItemStack o = out.copy();
                    o.stackSize = Math.min(o.getMaxStackSize(), out.stackSize * s.stackSize);
                    e.setEntityItemStack(o);
                    done++;
                }
                return done;
            }
            case "vorux": { // drain: hostile creatures hurt
                @SuppressWarnings("unchecked")
                List<EntityLivingBase> mobs = w.getEntitiesWithinAABB(EntityLivingBase.class, box);
                for (EntityLivingBase m : mobs) if (m instanceof IMob && done < budget * 2) {
                    m.attackEntityFrom(DamageSource.magic, fed ? 4F : 2F);
                    done++;
                }
                return done;
            }
            case "armara":
            case "vicio": { // players around: protected, or quickened
                @SuppressWarnings("unchecked")
                List<EntityPlayer> players = w.getEntitiesWithinAABB(EntityPlayer.class, box);
                for (EntityPlayer p : players) {
                    p.addPotionEffect(
                        new PotionEffect(
                            "armara".equals(name) ? Potion.resistance.id : Potion.moveSpeed.id,
                            60,
                            fed ? 1 : 0,
                            true));
                    done++;
                }
                return done;
            }
            case "evorsio":
                return site.quarry(Math.max(1, fed ? 2 : 1), Math.min(r, 3));
            case "lucerna":
                return 1; // the spawn check does the work
            // ---- EV rituals: only from a tier-4 (EV) gem
            case "octans": { // tides: flowing water around becomes still (source) water
                if (site.tier() < 4) return 0;
                for (int i = 0; i < budget * 8 && done < budget; i++) {
                    int x = xCoord + w.rand.nextInt(2 * r + 1) - r, z = zCoord + w.rand.nextInt(2 * r + 1) - r;
                    for (int y = yCoord - 3; y <= yCoord + 3; y++) {
                        Block b = w.getBlock(x, y, z);
                        if ((b == net.minecraft.init.Blocks.flowing_water || b == net.minecraft.init.Blocks.water)
                            && w.getBlockMetadata(x, y, z) != 0
                            && site.mayChange(x, y, z)) {
                            w.setBlock(x, y, z, net.minecraft.init.Blocks.water, 0, 3);
                            done++;
                            break;
                        }
                    }
                }
                return done;
            }
            case "gelu": { // frost: still water under the open sky freezes; hostile creatures are slowed
                if (site.tier() < 4) return 0;
                for (int i = 0; i < budget * 8 && done < budget; i++) {
                    int x = xCoord + w.rand.nextInt(2 * r + 1) - r, z = zCoord + w.rand.nextInt(2 * r + 1) - r;
                    for (int y = yCoord + 1; y >= yCoord - 3; y--) {
                        if (w.getBlock(x, y, z) == net.minecraft.init.Blocks.water && w.getBlockMetadata(x, y, z) == 0
                            && w.isAirBlock(x, y + 1, z)
                            && site.mayChange(x, y, z)) {
                            w.setBlock(x, y, z, net.minecraft.init.Blocks.ice);
                            done++;
                            break;
                        }
                    }
                }
                @SuppressWarnings("unchecked")
                List<EntityLivingBase> mobs = w.getEntitiesWithinAABB(EntityLivingBase.class, box);
                for (EntityLivingBase m : mobs)
                    if (m instanceof IMob) m.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id, 60, 1));
                return done;
            }
            case "alcara": { // plenty: experience orbs around drift to the nearest player in reach
                if (site.tier() < 4) return 0;
                @SuppressWarnings("unchecked")
                List<net.minecraft.entity.item.EntityXPOrb> orbs = w
                    .getEntitiesWithinAABB(net.minecraft.entity.item.EntityXPOrb.class, box);
                @SuppressWarnings("unchecked")
                List<EntityPlayer> players = w.getEntitiesWithinAABB(EntityPlayer.class, box);
                if (players.isEmpty()) return 0;
                for (net.minecraft.entity.item.EntityXPOrb o : orbs) {
                    EntityPlayer to = players.get(0);
                    o.setPosition(to.posX, to.posY + 0.5, to.posZ);
                    done++;
                }
                return done;
            }
            case "mineralis": { // starfall (UHV): every five minutes of night, ore of the late ages falls into the
                                // store
                if (site.tier() < 9 || site.counter("starfall") % 300 != 0) return 0;
                java.util.List<ItemStack> ores = new java.util.ArrayList<>();
                for (String n : TileRitualPedestal.STARFALL) {
                    java.util.List<ItemStack> l = net.minecraftforge.oredict.OreDictionary.getOres(n);
                    if (!l.isEmpty()) ores.add(l.get(0));
                }
                if (ores.isEmpty()) return 0;
                for (int i = 0; i < (fed ? 6 : 3); i++) {
                    ItemStack o = ores.get(w.rand.nextInt(ores.size()))
                        .copy();
                    if (o.getItemDamage() == net.minecraftforge.oredict.OreDictionary.WILDCARD_VALUE)
                        o.setItemDamage(0);
                    o.stackSize = 1;
                    site.store(o);
                    done++;
                }
                return done;
            }
            case "bootes": { // the herd: adult animals around fall in love, up to 16 of a kind in reach
                if (site.tier() < 4 || site.counter("herd") % 10 != 0) return 0; // every 10 seconds
                @SuppressWarnings("unchecked")
                List<net.minecraft.entity.passive.EntityAnimal> animals = w
                    .getEntitiesWithinAABB(net.minecraft.entity.passive.EntityAnimal.class, box);
                java.util.Map<Class<?>, Integer> kinds = new java.util.HashMap<>();
                for (net.minecraft.entity.passive.EntityAnimal a : animals) kinds.merge(a.getClass(), 1, Integer::sum);
                for (net.minecraft.entity.passive.EntityAnimal a : animals) {
                    if (kinds.get(a.getClass()) >= 16 || a.getGrowingAge() != 0 || a.isInLove()) continue;
                    a.func_146082_f(null);
                    done++;
                }
                return done;
            }
            default:
                return 0;
        }
    }
}
