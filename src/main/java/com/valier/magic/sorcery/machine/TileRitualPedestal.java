package com.valier.magic.sorcery.machine;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

import net.minecraft.block.Block;
import net.minecraft.block.BlockCrops;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.world.BlockEvent;

import com.mojang.authlib.GameProfile;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberPacketTarget;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.energy.starlight.IStarlightHandler;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightStorage;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Gathering;
import com.valier.magic.sorcery.sky.SkyEvents;
import com.valier.magic.sorcery.socket.ItemConstellationGem;

/**
 * The Ritual Pedestal (HV): a constellation gem set on it works that constellation's ritual on the land around, once a
 * second, paid with starlight (from the open sky above, lenses and neighbours). Ember fed in from an emitter doubles
 * the ritual's reach. The rituals:
 * <ul>
 * <li>aevitas: growth (crops and saplings around grow); pelotrum: harvest (ripe crops are reaped and replanted);</li>
 * <li>fornax: smelting field (items lying around are smelted); vorux: drain (hostile creatures are hurt);</li>
 * <li>evorsio: quarry (breaks natural stone, earth and ores below the pedestal, as its owner would: claims are
 * respected); lucerna: no hostile creature spawns around;</li>
 * <li>armara: players around are protected; vicio: players around are quickened.</li>
 * </ul>
 * What a ritual gathers goes into an inventory beside the pedestal (a chest, a Valier barrel...), or on the ground. It
 * runs on {@link MagicScheduler}, once a second, and sleeps without a gem.
 */
public class TileRitualPedestal extends TileEntity
    implements MagicScheduler.Worker, IStarlightHandler, IEmberStorage, IEmberPacketTarget {

    // ---- what the client renderer shows (StarModel): sent only when it changes
    /** Client: the render state and the item the renderer shows, from the server. */
    public int clientState;
    public net.minecraft.item.ItemStack clientItem;
    private final int[] sentState = { -1, -1 };

    @Override
    public net.minecraft.network.Packet getDescriptionPacket() {
        return com.valier.magic.sorcery.machine.StarModel.packet(this, renderState(), renderItem());
    }

    @Override
    public void onDataPacket(net.minecraft.network.NetworkManager net,
        net.minecraft.network.play.server.S35PacketUpdateTileEntity p) {
        clientState = com.valier.magic.sorcery.machine.StarModel.read(p);
        clientItem = com.valier.magic.sorcery.machine.StarModel.readItem(p);
    }

    @Override
    @cpw.mods.fml.relauncher.SideOnly(cpw.mods.fml.relauncher.Side.CLIENT)
    public net.minecraft.util.AxisAlignedBB getRenderBoundingBox() {
        return net.minecraft.util.AxisAlignedBB
            .getBoundingBox(xCoord - 1, yCoord, zCoord - 1, xCoord + 2, yCoord + 3, zCoord + 2);
    }

    protected void syncState() {
        com.valier.magic.sorcery.machine.StarModel.sync(this, renderState(), renderItem(), sentState);
    }

    @Override
    public void markDirty() {
        super.markDirty();
        syncState();
    }

    protected int renderState() {
        int s = (gem != null && starlight.getStarlight() >= 1 ? com.valier.magic.sorcery.machine.StarModel.LIT : 0)
            | (active ? com.valier.magic.sorcery.machine.StarModel.WORKING : 0);
        if (gem != null && gem.getItem() instanceof com.valier.magic.sorcery.socket.ItemConstellationGem)
            s = com.valier.magic.sorcery.machine.StarModel.withConstellation(
                s,
                ((com.valier.magic.sorcery.socket.ItemConstellationGem) gem.getItem()).constellation.index);
        return s;
    }

    protected net.minecraft.item.ItemStack renderItem() {
        return gem;
    }

    public static final double STARLIGHT_PER_SECOND = 2, EMBER_PER_SECOND = 10;
    public static final int STEP = 20;
    /** Pedestals with a working lucerna ritual (checked when hostile creatures spawn). */
    static final Set<TileRitualPedestal> LUCERNA = Collections.newSetFromMap(new WeakHashMap<>());

    private ItemStack gem;
    public final EmberStorage ember = new EmberStorage(4000);
    public final StarlightStorage starlight = new StarlightStorage(2000, Double.MAX_VALUE, 0) {

        @Override
        public double addStarlight(double add, boolean simulate) {
            double ok = super.addStarlight(add, simulate);
            if (!simulate && ok > 0) wake();
            return ok;
        }
    };
    public UUID owner;
    public String ownerName = "";
    /** Whether the last second's ritual ran, and what it did (for WAILA and the tests). */
    public boolean active;
    public int lastDone;
    /** Quarry: where the next block to look at is (relative column index and depth). */
    int quarryIndex, quarryDepth = 1;
    /** The Herd: seconds counted, so it breeds every tenth. */
    int herdSeconds;
    /** Starfall: seconds counted, so it falls every five minutes. */
    int starfallSeconds;
    /** What may fall in a starfall: the ores of the late ages that the pack has. */
    static final String[] STARFALL = { "oreNaquadah", "oreNaquadahEnriched", "oreNaquadria", "oreTrinium", "oreIridium",
        "oreOsmium", "orePlatinum", "orePalladium" };

    // ---- scheduler

    @Override
    public boolean canUpdate() {
        return false;
    }

    @Override
    public void validate() {
        super.validate();
        if (worldObj != null && !worldObj.isRemote) MagicScheduler.INSTANCE.schedule(worldObj, this, 1);
    }

    @Override
    public void invalidate() {
        super.invalidate();
        LUCERNA.remove(this);
        if (worldObj != null) MagicScheduler.INSTANCE.remove(worldObj, this);
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        LUCERNA.remove(this);
        if (worldObj != null) MagicScheduler.INSTANCE.remove(worldObj, this);
    }

    @Override
    public boolean isWorkerValid() {
        return !isInvalid() && worldObj != null && worldObj.getTileEntity(xCoord, yCoord, zCoord) == this;
    }

    @Override
    public String costPart() {
        return "sorcery.ritual";
    }

    void wake() {
        if (worldObj != null && !worldObj.isRemote) MagicScheduler.INSTANCE.wake(worldObj, this);
    }

    public ItemStack gem() {
        return gem;
    }

    public void setGem(ItemStack s, EntityPlayer by) {
        gem = s;
        if (by != null && by.getGameProfile() != null) {
            owner = by.getGameProfile()
                .getId();
            ownerName = by.getCommandSenderName();
        }
        quarryIndex = 0;
        quarryDepth = 1;
        markDirty();
        wake();
    }

    public Constellation constellation() {
        return gem != null && gem.getItem() instanceof ItemConstellationGem
            ? ((ItemConstellationGem) gem.getItem()).constellation
            : null;
    }

    /** The gem's GregTech tier (3 = HV), 0 without one. */
    public int tier() {
        return gem == null ? 0 : gem.getItemDamage();
    }

    /** The ritual's reach in blocks: 6 at HV, 2 more per tier above, twice that with ember. */
    public int radius() {
        int base = 6 + 2 * Math.max(0, (gem == null ? 3 : gem.getItemDamage()) - 3);
        return ember.getEmber() >= EMBER_PER_SECOND ? base * 2 : base;
    }

    @Override
    public int work(long now) {
        int next = workStep(now);
        syncState();
        return next;
    }

    int workStep(long now) {
        Constellation c = constellation();
        if (c == null) {
            active = false;
            LUCERNA.remove(this);
            return MagicScheduler.SLEEP; // woken when a gem is set
        }
        starlight.addStarlight(
            Gathering.rate(worldObj, SkyEvents.seed(worldObj), xCoord, yCoord, zCoord, STEP) * STEP,
            false);
        if (starlight.getStarlight() < STARLIGHT_PER_SECOND) {
            active = false;
            LUCERNA.remove(this);
            return STEP * 2;
        }
        int r = radius();
        boolean fed = ember.getEmber() >= EMBER_PER_SECOND;
        lastDone = ritual(c.name, r, fed);
        active = true;
        starlight.setStarlight(starlight.getStarlight() - STARLIGHT_PER_SECOND);
        if (fed) ember.removeEmber(EMBER_PER_SECOND, false);
        if ("lucerna".equals(c.name)) LUCERNA.add(this);
        else LUCERNA.remove(this);
        markDirty();
        return STEP;
    }

    /** One second of the ritual for constellation {@code name}; returns how many things it did. */
    int ritual(String name, int r, boolean fed) {
        World w = worldObj;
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
                            ArrayList<ItemStack> drops = b.getDrops(w, x, y, z, 7, 0);
                            for (ItemStack d : drops) if (d.getItem() instanceof net.minecraftforge.common.IPlantable) { // one
                                                                                                                         // seed
                                                                                                                         // sows
                                                                                                                         // again
                                d.stackSize--;
                                break;
                            }
                            w.setBlockMetadataWithNotify(x, y, z, 0, 3);
                            for (ItemStack d : drops) if (d.stackSize > 0) store(d);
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
                return quarry(Math.max(1, fed ? 2 : 1), Math.min(r, 3));
            case "lucerna":
                return 1; // the spawn check does the work
            // ---- EV rituals: only from a tier-4 (EV) gem
            case "octans": { // tides: flowing water around becomes still (source) water
                if (tier() < 4) return 0;
                for (int i = 0; i < budget * 8 && done < budget; i++) {
                    int x = xCoord + w.rand.nextInt(2 * r + 1) - r, z = zCoord + w.rand.nextInt(2 * r + 1) - r;
                    for (int y = yCoord - 3; y <= yCoord + 3; y++) {
                        Block b = w.getBlock(x, y, z);
                        if ((b == net.minecraft.init.Blocks.flowing_water || b == net.minecraft.init.Blocks.water)
                            && w.getBlockMetadata(x, y, z) != 0) {
                            w.setBlock(x, y, z, net.minecraft.init.Blocks.water, 0, 3);
                            done++;
                            break;
                        }
                    }
                }
                return done;
            }
            case "gelu": { // frost: still water under the open sky freezes; hostile creatures are slowed
                if (tier() < 4) return 0;
                for (int i = 0; i < budget * 8 && done < budget; i++) {
                    int x = xCoord + w.rand.nextInt(2 * r + 1) - r, z = zCoord + w.rand.nextInt(2 * r + 1) - r;
                    for (int y = yCoord + 1; y >= yCoord - 3; y--) {
                        if (w.getBlock(x, y, z) == net.minecraft.init.Blocks.water && w.getBlockMetadata(x, y, z) == 0
                            && w.isAirBlock(x, y + 1, z)) {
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
                if (tier() < 4) return 0;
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
                if (tier() < 9 || starfallSeconds++ % 300 != 0) return 0;
                java.util.List<ItemStack> ores = new java.util.ArrayList<>();
                for (String n : STARFALL) {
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
                    store(o);
                    done++;
                }
                return done;
            }
            case "bootes": { // the herd: adult animals around fall in love, up to 16 of a kind in reach
                if (tier() < 4 || herdSeconds++ % 10 != 0) return 0; // every 10 seconds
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

    /**
     * Breaks up to {@code n} natural blocks (stone, earth, sand, gravel, ores) in the square of half-width {@code q}
     * below the pedestal, row by row and layer by layer downwards, as the owner would (a block break event their
     * protection can refuse). Drops go to an inventory beside the pedestal, or the ground.
     */
    int quarry(int n, int q) {
        World w = worldObj;
        int side = 2 * q + 1, done = 0;
        for (int tries = 0; tries < side * side * 2 && done < n; tries++) {
            int y = yCoord - quarryDepth;
            if (y < 1) return done; // reached the bottom: it rests
            int x = xCoord - q + quarryIndex % side, z = zCoord - q + quarryIndex / side;
            if (++quarryIndex >= side * side) {
                quarryIndex = 0;
                quarryDepth++;
            }
            Block b = w.getBlock(x, y, z);
            int meta = w.getBlockMetadata(x, y, z);
            if (b.isAir(w, x, y, z) || b.hasTileEntity(meta) || b.getBlockHardness(w, x, y, z) < 0) continue;
            Material m = b.getMaterial();
            if (m != Material.rock && m != Material.ground
                && m != Material.sand
                && m != Material.grass
                && m != Material.clay) continue;
            if (!allowed(x, y, z, b, meta)) continue;
            ArrayList<ItemStack> drops = b.getDrops(w, x, y, z, meta, 0);
            w.setBlockToAir(x, y, z);
            for (ItemStack d : drops) store(d);
            done++;
        }
        return done;
    }

    /** Whether the owner may break the block (their claims, other mods' protection). */
    boolean allowed(int x, int y, int z, Block b, int meta) {
        if (!(worldObj instanceof WorldServer) || owner == null) return false;
        EntityPlayer as = FakePlayerFactory
            .get((WorldServer) worldObj, new GameProfile(owner, ownerName.isEmpty() ? "[ValierRitual]" : ownerName));
        BlockEvent.BreakEvent e = new BlockEvent.BreakEvent(x, y, z, worldObj, b, meta, as);
        MinecraftForge.EVENT_BUS.post(e);
        return !e.isCanceled();
    }

    /** Puts {@code s} into an inventory beside the pedestal, or drops it on top. */
    void store(ItemStack s) {
        for (ForgeDirection d : ForgeDirection.VALID_DIRECTIONS) {
            TileEntity te = worldObj.getTileEntity(xCoord + d.offsetX, yCoord + d.offsetY, zCoord + d.offsetZ);
            if (!(te instanceof IInventory) || te instanceof TileRitualPedestal) continue;
            IInventory inv = (IInventory) te;
            for (int i = 0; i < inv.getSizeInventory() && s.stackSize > 0; i++) {
                ItemStack in = inv.getStackInSlot(i);
                if (!inv.isItemValidForSlot(i, s)) continue;
                if (in == null) {
                    inv.setInventorySlotContents(i, s.copy());
                    s.stackSize = 0;
                } else if (in.isItemEqual(s) && ItemStack.areItemStackTagsEqual(in, s)) {
                    int move = Math
                        .min(s.stackSize, Math.min(in.getMaxStackSize(), inv.getInventoryStackLimit()) - in.stackSize);
                    if (move > 0) {
                        in.stackSize += move;
                        s.stackSize -= move;
                    }
                }
            }
            inv.markDirty();
            if (s.stackSize <= 0) return;
        }
        if (s.stackSize > 0)
            worldObj.spawnEntityInWorld(new EntityItem(worldObj, xCoord + 0.5, yCoord + 1.2, zCoord + 0.5, s));
    }

    /** True if a working lucerna pedestal covers (x, z) in world {@code w}. */
    public static boolean lucernaCovers(World w, double x, double z) {
        for (TileRitualPedestal p : LUCERNA) {
            if (p.worldObj != w || p.isInvalid() || !p.active) continue;
            int r = p.radius();
            if (Math.abs(x - p.xCoord - 0.5) <= r && Math.abs(z - p.zCoord - 0.5) <= r) return true;
        }
        return false;
    }

    // ---- starlight and ember in

    @Override
    public IStarlightStorage getStarlightStorage(ForgeDirection side) {
        return starlight;
    }

    @Override
    public double getEmber() {
        return ember.getEmber();
    }

    @Override
    public double getEmberCapacity() {
        return ember.getEmberCapacity();
    }

    @Override
    public double addEmber(double amount, boolean simulate) {
        double ok = ember.addEmber(amount, simulate);
        if (!simulate && ok > 0) markDirty();
        return ok;
    }

    @Override
    public double removeEmber(double amount, boolean simulate) {
        return 0;
    }

    @Override
    public boolean acceptsEmberFrom(int side) {
        return true;
    }

    @Override
    public boolean givesEmberTo(int side) {
        return false;
    }

    @Override
    public double receivePacket(double amount) {
        return addEmber(amount, false);
    }

    @Override
    public boolean wantsPacket() {
        return !ember.isFull();
    }

    // ---- saving

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        if (gem != null) {
            NBTTagCompound g = new NBTTagCompound();
            gem.writeToNBT(g);
            tag.setTag("Gem", g);
        }
        ember.writeToNBT(tag, "Ember");
        starlight.writeToNBT(tag, "Starlight");
        tag.setInteger("QuarryIndex", quarryIndex);
        tag.setInteger("QuarryDepth", quarryDepth);
        if (owner != null) {
            tag.setString("Owner", owner.toString());
            tag.setString("OwnerName", ownerName);
        }
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        gem = tag.hasKey("Gem") ? ItemStack.loadItemStackFromNBT(tag.getCompoundTag("Gem")) : null;
        ember.readFromNBT(tag, "Ember");
        starlight.readFromNBT(tag, "Starlight");
        quarryIndex = tag.getInteger("QuarryIndex");
        quarryDepth = Math.max(1, tag.getInteger("QuarryDepth"));
        try {
            owner = tag.hasKey("Owner") ? UUID.fromString(tag.getString("Owner")) : null;
        } catch (IllegalArgumentException e) {
            owner = null;
        }
        ownerName = tag.getString("OwnerName");
    }
}
