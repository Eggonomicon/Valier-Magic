package com.valier.magic.fae.mirror;

import java.util.Collections;
import java.util.List;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.util.Vec3;
import net.minecraft.world.World;
import net.minecraft.world.biome.BiomeGenBase;

import com.mojang.authlib.GameProfile;

import forestry.api.apiculture.BeeManager;
import forestry.api.apiculture.DefaultBeeModifier;
import forestry.api.apiculture.IBeeGenome;
import forestry.api.apiculture.IBeeHousing;
import forestry.api.apiculture.IBeeHousingInventory;
import forestry.api.apiculture.IBeeListener;
import forestry.api.apiculture.IBeeModifier;
import forestry.api.apiculture.IBeekeepingLogic;
import forestry.api.core.EnumHumidity;
import forestry.api.core.EnumTemperature;
import forestry.api.core.ForestryAPI;
import forestry.api.core.IErrorLogic;

/**
 * The Bower as Forestry sees it: a bee housing at the Bower's place, with the Bower's climate, light and sky,
 * Forestry's
 * own way of combining modifiers and listeners (so mutation conditions and research checks behave as in an Apiary), and
 * the Bower's own modifier ({@link MirrorConfig}). Its inventory turns the Bower's fairy items into bee
 * stacks on the way in and back into fairies on the way out, so every bee mod's code sees ordinary bees.
 */
public final class BowerHousing implements IBeeHousing, IBeeHousingInventory {

    private final MirrorHost host;
    private final IErrorLogic errors = ForestryAPI.errorStateRegistry.createErrorLogic();
    /** The Bower's own modifiers and listeners (Forestry's aggregates below combine them, as for an Apiary). */
    private final List<IBeeModifier> modifiers = Collections.singletonList(new BowerModifier());
    private final List<IBeeListener> listeners = Collections.emptyList();
    /** Forestry's combined modifier and listener over the lists above (what its Apiary logic uses). */
    final IBeeModifier aggregate;
    final IBeeListener listener;
    private final IBeekeepingLogic logic = new StubLogic();

    BowerHousing(MirrorHost host) {
        this.host = host;
        this.aggregate = BeeManager.beeRoot.createBeeHousingModifier(this);
        this.listener = BeeManager.beeRoot.createBeeHousingListener(this);
    }

    // ---- IBeeHousing
    @Override
    public Iterable<IBeeModifier> getBeeModifiers() {
        return modifiers;
    }

    @Override
    public Iterable<IBeeListener> getBeeListeners() {
        return listeners;
    }

    @Override
    public IBeeHousingInventory getBeeInventory() {
        return this;
    }

    @Override
    public IBeekeepingLogic getBeekeepingLogic() {
        return logic;
    }

    @Override
    public int getBlockLightValue() {
        return host.mirrorWorld()
            .getBlockLightValue(host.mirrorX(), host.mirrorY() + 1, host.mirrorZ());
    }

    @Override
    public boolean canBlockSeeTheSky() {
        return host.mirrorWorld()
            .canBlockSeeTheSky(host.mirrorX(), host.mirrorY() + 1, host.mirrorZ());
    }

    @Override
    public World getWorld() {
        return host.mirrorWorld();
    }

    @Override
    public GameProfile getOwner() {
        return host.mirrorOwner();
    }

    @Override
    public Vec3 getBeeFXCoordinates() {
        return Vec3.createVectorHelper(host.mirrorX() + 0.5, host.mirrorY() + 0.5, host.mirrorZ() + 0.5);
    }

    @Override
    public ChunkCoordinates getCoordinates() {
        return new ChunkCoordinates(host.mirrorX(), host.mirrorY(), host.mirrorZ());
    }

    @Override
    public BiomeGenBase getBiome() {
        return host.mirrorWorld()
            .getBiomeGenForCoords(host.mirrorX(), host.mirrorZ());
    }

    forestry.api.apiculture.IAlleleBeeSpecies resident;

    @Override

    public EnumTemperature getTemperature() {
        if (resident != null) return resident.getTemperature();
        if (BiomeGenBase.hell != null && getBiome() == BiomeGenBase.hell) return EnumTemperature.HELLISH;
        return EnumTemperature.getFromValue(
            ForestryAPI.climateManager
                .getTemperature(host.mirrorWorld(), host.mirrorX(), host.mirrorY(), host.mirrorZ()));
    }

    @Override
    public EnumHumidity getHumidity() {
        if (resident != null) return resident.getHumidity();
        return EnumHumidity.getFromValue(
            ForestryAPI.climateManager.getHumidity(host.mirrorWorld(), host.mirrorX(), host.mirrorY(), host.mirrorZ()));
    }

    @Override
    public IErrorLogic getErrorLogic() {
        return errors;
    }

    // ---- IBeeHousingInventory: fairies in the Bower, bees to Forestry
    @Override
    public ItemStack getQueen() {
        return MirrorFairies.toBee(host.mirrorQueen());
    }

    @Override
    public ItemStack getDrone() {
        return MirrorFairies.toBee(host.mirrorMate());
    }

    @Override
    public void setQueen(ItemStack s) {
        host.setMirrorQueen(MirrorFairies.fromBee(s));
    }

    @Override
    public void setDrone(ItemStack s) {
        host.setMirrorMate(MirrorFairies.fromBee(s));
    }

    @Override
    public boolean addProduct(ItemStack product, boolean all) {
        if (product == null) return true;
        ItemStack s = MirrorFairies.isBee(product) ? MirrorFairies.fromBee(product) : product;
        boolean done = host.mirrorAddOutput(s, all);
        if (s != product && !done && !all) product.stackSize = s.stackSize;
        return done;
    }

    /**
     * The Bower's own modifier: production, lifespan and mutation from the config; never sealed, lit or hellish.
     * Production is additive in Forestry (an Apiary's is -0.9, so it makes 10 %), so the config's factor minus 1.
     */
    static final class BowerModifier extends DefaultBeeModifier {

        @Override
        public float getProductionModifier(IBeeGenome g, float current) {
            return (float) MirrorConfig.production - 1f;
        }

        @Override
        public float getLifespanModifier(IBeeGenome g, IBeeGenome mate, float current) {
            return (float) MirrorConfig.lifespan;
        }

        @Override
        public float getMutationModifier(IBeeGenome g, IBeeGenome mate, float current) {
            return (float) MirrorConfig.mutation;
        }
    }

    /** Forestry's housing contract wants a logic; the Bower's clock does the work ({@link MirrorLogic}). */
    private final class StubLogic implements IBeekeepingLogic {

        @Override
        public boolean canWork() {
            return !errors.hasErrors();
        }

        @Override
        public void doWork() {}

        @Override
        public void syncToClient() {}

        @Override
        public void syncToClient(EntityPlayerMP p) {}

        @Override
        public int getBeeProgressPercent() {
            return 0;
        }

        @Override
        public boolean canDoBeeFX() {
            return false;
        }

        @Override
        public void doBeeFX() {}

        @Override
        public void readFromNBT(NBTTagCompound t) {}

        @Override
        public void writeToNBT(NBTTagCompound t) {}
    }
}
