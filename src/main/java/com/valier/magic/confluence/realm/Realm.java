package com.valier.magic.confluence.realm;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.Teleporter;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.config.Configuration;

import com.valier.magic.ValierMagic;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.Teams;
import com.valier.magic.confluence.tile.TileConfluenceStone;
import com.valier.magic.embers.recipe.EmbersRecipes;

/**
 * The Confluence Realm (1.5, Embers' part): its config, registering the dimension, and going in and out.
 * <ul>
 * <li>The dimension id is a config value (default -37, checked free at start; if it is taken the realm stays shut and
 * the log says so).</li>
 * <li>In: a Realm Gate inside an active Grand Ring of UIV or later, for 1000 mB of the ring's Quintessence (the
 * ring's owner and their team). You arrive on the Gate isle.</li>
 * <li>Out: the Return Gate on the Gate isle takes you back where you came from.</li>
 * </ul>
 */
public final class Realm {

    private Realm() {}

    public static boolean enabled = true;
    public static int dimension = -37;
    public static int gateQuintessence = 1000;
    /** True once the dimension is registered. */
    public static boolean registered;

    public static final String RETURN = "ValierRealmReturn";

    /** preInit. */
    public static void load(Configuration c) {
        String k = "realm";
        enabled = c.getBoolean("enabled", k, enabled, "The Confluence Realm (UIV) on or off.");
        dimension = c.getInt(
            "dimension",
            k,
            dimension,
            -1000,
            1000,
            "The Confluence Realm's dimension id (must be free; the realm stays shut if another mod has it).");
        com.valier.magic.confluence.engine.Engine.load(c);
        gateQuintessence = c.getInt(
            "gateQuintessence",
            k,
            gateQuintessence,
            0,
            1_000_000,
            "mB of a Grand Ring's Quintessence a trip in.");
    }

    /** preInit: blocks. */
    public static void register() {
        RealmBlocks.register();
        RealmAltars.register();
        EmberVent.register();
        com.valier.magic.confluence.engine.Engine.register();
        RealmWardens.register();
    }

    /** init: the dimension, the gate's recipe, Ascension's tokens and events. */
    public static void init() {
        Ascension.init();
        Ascension.registerToken(new ItemStack(com.valier.magic.confluence.engine.Engine.gyreHeart));
        com.valier.magic.confluence.engine.Engine.init();
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(new RealmAltars.Events());
        Ascension.Events ev = new Ascension.Events();
        cpw.mods.fml.common.FMLCommonHandler.instance()
            .bus()
            .register(ev);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(ev);
        EmbersRecipes.shaped(
            new ItemStack(RealmBlocks.gate),
            "PQP",
            "QTQ",
            "PQP",
            'P',
            "plateTranscendentSunsteel",
            'Q',
            new ItemStack(ConfluenceContent.cluster),
            'T',
            "trophyForgeFather");
        if (!enabled) return;
        if (DimensionManager.isDimensionRegistered(dimension)) {
            ValierMagic.LOG.error(
                "The Confluence Realm's dimension id {} is already taken; the realm stays shut (set realm.dimension to a free id)",
                dimension);
            return;
        }
        if (!DimensionManager.registerProviderType(dimension, RealmProvider.class, false)) {
            ValierMagic.LOG
                .error("The Confluence Realm's provider id {} is already taken; the realm stays shut", dimension);
            return;
        }
        DimensionManager.registerDimension(dimension, dimension);
        registered = true;
    }

    // ---- in and out

    /** The active Grand Ring of UIV or later within reach of a gate, or null. */
    public static TileConfluenceStone ringFor(World w, int x, int y, int z) {
        for (int cx = (x - 10) >> 4; cx <= (x + 10) >> 4; cx++)
            for (int cz = (z - 10) >> 4; cz <= (z + 10) >> 4; cz++) {
                if (!w.getChunkProvider()
                    .chunkExists(cx, cz)) continue;
                for (Object o : w.getChunkFromChunkCoords(cx, cz).chunkTileEntityMap.values()) {
                    TileEntity te = (TileEntity) o;
                    if (te instanceof TileConfluenceStone s && !s.isInvalid()
                        && Math.abs(s.xCoord - x) <= 10
                        && Math.abs(s.zCoord - z) <= 10
                        && Math.abs(s.yCoord - y) <= 4
                        && s.ring() >= 5
                        && s.heartTier() >= 11) return s;
                }
            }
        return null;
    }

    /** Takes a player in through a Realm Gate; null if they went, else the lang key why not. */
    public static String enter(EntityPlayerMP p, World w, int x, int y, int z) {
        if (!registered) return "valiermagic.realm.why.shut";
        if (RealmProvider.isRealm(w)) return "valiermagic.realm.why.inside";
        TileConfluenceStone s = ringFor(w, x, y, z);
        if (s == null) return "valiermagic.realm.why.ring";
        if (s.owner() != null && !Teams.same(p.getUniqueID(), s.owner())) return "valiermagic.realm.why.team";
        if (s.quintTank()
            .getFluidAmount() < gateQuintessence) return "valiermagic.realm.why.quint";
        s.quintTank()
            .drain(gateQuintessence, true);
        setReturn(p, p.dimension, p.posX, p.posY, p.posZ);
        int[] a = RealmLayout.arrival();
        teleport(p, dimension, a[0] + 0.5, a[1], a[2] + 0.5);
        com.valier.magic.codex.Codex.event(p, "confluence.realm.entered");
        entered++;
        return null;
    }

    /** Takes a player out through the Return Gate, back where they came from (or the Overworld's spawn). */
    public static String leave(EntityPlayerMP p) {
        double[] r = getReturn(p);
        if (r != null && DimensionManager.isDimensionRegistered((int) r[0])) teleport(p, (int) r[0], r[1], r[2], r[3]);
        else {
            WorldServer o = MinecraftServer.getServer()
                .worldServerForDimension(0);
            ChunkCoordinates c = o.getSpawnPoint();
            teleport(p, 0, c.posX + 0.5, o.getTopSolidOrLiquidBlock(c.posX, c.posZ), c.posZ + 0.5);
        }
        return null;
    }

    /** Self-tests: trips in. */
    public static long entered;

    public static void setReturn(EntityPlayer p, int dim, double x, double y, double z) {
        NBTTagCompound t = new NBTTagCompound();
        t.setInteger("Dim", dim);
        t.setDouble("X", x);
        t.setDouble("Y", y);
        t.setDouble("Z", z);
        persisted(p).setTag(RETURN, t);
    }

    /** {dim, x, y, z} of where the player came from, or null. */
    public static double[] getReturn(EntityPlayer p) {
        NBTTagCompound root = persisted(p);
        if (!root.hasKey(RETURN)) return null;
        NBTTagCompound t = root.getCompoundTag(RETURN);
        return new double[] { t.getInteger("Dim"), t.getDouble("X"), t.getDouble("Y"), t.getDouble("Z") };
    }

    static NBTTagCompound persisted(EntityPlayer p) {
        NBTTagCompound data = p.getEntityData();
        if (!data.hasKey(EntityPlayer.PERSISTED_NBT_TAG))
            data.setTag(EntityPlayer.PERSISTED_NBT_TAG, new NBTTagCompound());
        return data.getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
    }

    /** Moves a player to a place, across dimensions without making portals. */
    public static void teleport(EntityPlayerMP p, int dim, double x, double y, double z) {
        if (p.dimension != dim) {
            WorldServer target = MinecraftServer.getServer()
                .worldServerForDimension(dim);
            p.mcServer.getConfigurationManager()
                .transferPlayerToDimension(p, dim, new Placer(target, x, y, z));
        }
        p.playerNetServerHandler.setPlayerLocation(x, y, z, p.rotationYaw, p.rotationPitch);
        p.fallDistance = 0;
    }

    /** A teleporter that only places: no portal is looked for or built. */
    static final class Placer extends Teleporter {

        final double x, y, z;

        Placer(WorldServer w, double x, double y, double z) {
            super(w);
            this.x = x;
            this.y = y;
            this.z = z;
        }

        @Override
        public void placeInPortal(Entity e, double a, double b, double c, float yaw) {
            e.setLocationAndAngles(x, y, z, e.rotationYaw, e.rotationPitch);
            e.motionX = e.motionY = e.motionZ = 0;
        }

        @Override
        public boolean placeInExistingPortal(Entity e, double a, double b, double c, float yaw) {
            placeInPortal(e, a, b, c, yaw);
            return true;
        }

        @Override
        public boolean makePortal(Entity e) {
            return true;
        }

        @Override
        public void removeStalePortalLocations(long time) {}
    }
}
