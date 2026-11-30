package com.valier.magic.confluence.rite;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.play.server.S21PacketChunkData;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.fluids.FluidStack;

import com.valier.magic.confluence.ConfluenceConfig;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.ICircle;
import com.valier.magic.confluence.RingShape;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.confluence.item.ItemConfluenceFocus;
import com.valier.magic.confluence.tile.TileConfluenceHatch;
import com.valier.magic.confluence.tile.TileConfluenceStone;

import cpw.mods.fml.common.Loader;

/** Embers' world, logistics and combat rites that need more than an area: Veinsight to the mob Calling. */
public final class WorldRites {

    private WorldRites() {}

    static ItemStack focusStack(int meta) {
        return new ItemStack(ConfluenceContent.focus, 1, meta);
    }

    /** A bound focus of this kind on the plinths, or null. */
    static ItemStack bound(ICircle c, int meta, String key) {
        for (ItemStack s : c.foci()) if (s != null && s.getItem() == ConfluenceContent.focus
            && s.getItemDamage() == meta
            && s.hasTagCompound()
            && s.getTagCompound()
                .hasKey(key))
            return s;
        return null;
    }

    // ------------------------------------------------------------------------------------------------ Veinsight

    /** Binding (HV): shows the GT ore veins within 4 chunks to the owner and the coven (VisualProspecting's map). */
    public static final class Veinsight extends ConfluenceRite {

        public Veinsight() {
            super("veinsight", 6, RiteKind.BINDING, 3, 2, 30);
        }

        @Override
        public void begin(ICircle c) {
            List<EntityPlayerMP> to = new ArrayList<>();
            for (Object o : c.world().playerEntities) if (o instanceof EntityPlayerMP p && (p.getUniqueID()
                .equals(c.owner()) || c.inRing(p)) && !(p instanceof net.minecraftforge.common.util.FakePlayer))
                to.add(p);
            if (Loader.isModLoaded("visualprospecting")) Vp.show(c, to);
            else for (EntityPlayerMP p : to)
                p.addChatMessage(new ChatComponentTranslation("valiermagic.confluence.veinsight.novp"));
        }

        /** Self-tests: veins found by the last Veinsight. */
        public static int lastFound = -1;

        static final class Vp {

            static void show(ICircle c, List<EntityPlayerMP> to) {
                List<com.sinthoras.visualprospecting.database.OreVeinPosition> veins = com.sinthoras.visualprospecting.VisualProspecting_API.LogicalServer
                    .prospectOreVeinsWithinRadius(c.world().provider.dimensionId, c.x(), c.z(), 4 * 16);
                lastFound = veins.size();
                for (EntityPlayerMP p : to) {
                    com.sinthoras.visualprospecting.VisualProspecting_API.LogicalServer
                        .sendProspectionResultsToClient(p, veins, new ArrayList<>());
                    p.addChatMessage(
                        new ChatComponentTranslation("valiermagic.confluence.veinsight.found", veins.size()));
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ Confluence Link

    /**
     * Vigil (EV): items and fluids put into the stone go to the Confluence Stone a Link focus is bound to, in the same
     * dimension (any dimension from UV). The target must be loaded and belong to the owner's team.
     */
    public static final class ConfluenceLink extends ConfluenceRite {

        public ConfluenceLink() {
            super("confluence_link", 7, RiteKind.VIGIL, 4, 2, 1, focusStack(ItemConfluenceFocus.LINK));
        }

        /** Self-tests: items and mB moved. */
        public static long items, fluid;

        @Override
        public String blocked(ICircle c, EntityPlayer starter) {
            ItemStack f = bound(c, ItemConfluenceFocus.LINK, "X");
            if (f == null) return "valiermagic.confluence.why.link";
            if (f.getTagCompound()
                .getInteger("Dim") != c.world().provider.dimensionId && c.heartTier() < 8)
                return "valiermagic.confluence.why.linkdim";
            return null;
        }

        static TileConfluenceStone target(ICircle c) {
            ItemStack f = bound(c, ItemConfluenceFocus.LINK, "X");
            if (f == null) return null;
            NBTTagCompound t = f.getTagCompound();
            int dim = t.getInteger("Dim");
            if (dim != c.world().provider.dimensionId && c.heartTier() < 8) return null;
            World w = DimensionManager.getWorld(dim);
            int x = t.getInteger("X"), y = t.getInteger("Y"), z = t.getInteger("Z");
            if (w == null || !w.getChunkProvider()
                .chunkExists(x >> 4, z >> 4)) return null;
            TileEntity te = w.getTileEntity(x, y, z);
            if (!(te instanceof TileConfluenceStone s) || s == c) return null;
            if (!c.ownerTeam()
                .equals(s.ownerTeam())) return null;
            return s;
        }

        @Override
        public int step(ICircle c, long now) {
            if (!(c instanceof TileConfluenceStone me)) return STOP;
            TileConfluenceStone to = target(c);
            if (to == null) return 40;
            int budget = (int) Math.min(4096, ConfluenceConfig.linkItems * c.power(tier));
            for (int i = TileConfluenceStone.OUT; i < me.getSizeInventory() && budget > 0; i++) {
                ItemStack s = me.getStackInSlot(i);
                if (s == null) continue;
                ItemStack part = s.splitStack(Math.min(budget, s.stackSize));
                int had = part.stackSize;
                boolean all = to.output(part);
                int moved = all ? had : had - part.stackSize;
                if (!all) s.stackSize += part.stackSize;
                me.setInventorySlotContents(i, s.stackSize <= 0 ? null : s);
                budget -= moved;
                items += moved;
                if (!all) break;
            }
            int mb = (int) Math.min(1_000_000, ConfluenceConfig.linkFluid * c.power(tier));
            FluidStack f = me.linkIn.drain(mb, false);
            if (f != null && f.amount > 0) {
                int took = to.linkOut.fill(f, true);
                me.linkIn.drain(took, true);
                fluid += took;
            }
            return 20;
        }
    }

    // ------------------------------------------------------------------------------------------------ Earthshaping

    /**
     * Vigil (LuV): with a Shaping focus, levels the land within reach down to the stone's height (drops go to the
     * stone or its hatch) or fills it up to just below (with blocks from the hatch), as the owner, never inside the
     * ring,
     * never tile entities or unbreakable blocks. Stops when the whole reach is done.
     */
    public static final class Earthshaping extends ConfluenceRite {

        public Earthshaping() {
            super("earthshaping", 10, RiteKind.VIGIL, 6, 3, 1, focusStack(ItemConfluenceFocus.SHAPING));
        }

        /** Self-tests: blocks changed. */
        public static long changed;

        @Override
        public int step(ICircle c, long now) {
            ItemStack f = focus(c, focusStack(ItemConfluenceFocus.SHAPING));
            boolean fill = f != null && f.hasTagCompound()
                && f.getTagCompound()
                    .getBoolean("Fill");
            World w = c.world();
            int r = c.reach(tier), side = 2 * r + 1, columns = side * side, inner = RingShape.RADIUS[c.ring()] + 1;
            int cur = c.riteData()
                .getInteger("Cur");
            int ops = 0, visited = 0;
            while (cur < columns && ops < 64 && visited++ < 64) {
                int x = c.x() - r + cur % side, z = c.z() - r + cur / side;
                double dx = x - c.x(), dz = z - c.z();
                boolean skip = dx * dx + dz * dz > (double) r * r || Math.abs(dx) <= inner && Math.abs(dz) <= inner;
                if (!skip) {
                    int did = fill ? fillColumn(c, w, x, z, 64 - ops) : levelColumn(c, w, x, z, 64 - ops);
                    if (did < 0) break; // waiting (no blocks to fill with, output full)
                    ops += did;
                    if (did > 0 && ops >= 64) break; // the column may have more
                }
                cur++;
            }
            c.riteData()
                .setInteger("Cur", cur);
            changed += Math.max(0, ops);
            return cur >= columns ? STOP : 20;
        }

        /** Clears blocks above the stone's height in this column (top down); returns blocks changed, -1 to wait. */
        static int levelColumn(ICircle c, World w, int x, int z, int max) {
            int n = 0;
            for (int y = Math.min(255, c.y() + 32); y > c.y() && n < max; y--) {
                Block b = w.getBlock(x, y, z);
                if (b.isAir(w, x, y, z)) continue;
                int meta = w.getBlockMetadata(x, y, z);
                if (b.getBlockHardness(w, x, y, z) < 0 || w.getTileEntity(x, y, z) != null
                    || b.getMaterial()
                        .isLiquid()
                    || !c.canChange(x, y, z)) continue;
                ArrayList<ItemStack> drops = b.getDrops(w, x, y, z, meta, 0);
                for (ItemStack d : drops) if (!c.output(d)) return n == 0 ? -1 : n;
                w.setBlock(x, y, z, net.minecraft.init.Blocks.air, 0, 2);
                n++;
            }
            return n;
        }

        /** Fills air and liquid from just below the stone downwards; returns blocks placed, -1 to wait. */
        static int fillColumn(ICircle c, World w, int x, int z, int max) {
            int n = 0;
            for (int y = c.y() - 1; y >= Math.max(1, c.y() - ConfluenceConfig.earthshapeDepth) && n < max; y--) {
                Block b = w.getBlock(x, y, z);
                if (!b.isReplaceable(w, x, y, z)) break; // ground reached
                if (!c.canChange(x, y, z)) break;
                ItemStack fillWith = takeFiller(c);
                if (fillWith == null) return n == 0 ? -1 : n;
                ItemBlock ib = (ItemBlock) fillWith.getItem();
                w.setBlock(x, y, z, ib.field_150939_a, ib.getMetadata(fillWith.getItemDamage()), 2);
                n++;
            }
            return n;
        }

        /** One full-cube block item from the hatch's inputs, or null. */
        static ItemStack takeFiller(ICircle c) {
            if (!(c instanceof TileConfluenceStone s)) return null;
            TileConfluenceHatch h = TileConfluenceHatch.near(s);
            if (h == null) return null;
            for (int i = 0; i < TileConfluenceHatch.IN; i++) {
                ItemStack st = h.getStackInSlot(i);
                if (st == null || !(st.getItem() instanceof ItemBlock ib)) continue;
                Block b = ib.field_150939_a;
                if (!b.isOpaqueCube() || !b.renderAsNormalBlock() || b.hasTileEntity(st.getItemDamage())) continue;
                return h.decrStackSize(i, 1);
            }
            return null;
        }
    }

    // ------------------------------------------------------------------------------------------------ Biome Shaping

    /** Vigil (ZPM): sets the biome within reach to a Biome focus's, column by column, as the owner's claims allow. */
    public static final class BiomeShaping extends ConfluenceRite {

        public BiomeShaping() {
            super("biome_shaping", 11, RiteKind.VIGIL, 7, 4, 1, focusStack(ItemConfluenceFocus.BIOME));
        }

        /** Self-tests: columns changed. */
        public static long changed;

        @Override
        public String blocked(ICircle c, EntityPlayer starter) {
            return bound(c, ItemConfluenceFocus.BIOME, "Biome") == null ? "valiermagic.confluence.why.biome" : null;
        }

        @Override
        public int step(ICircle c, long now) {
            ItemStack f = bound(c, ItemConfluenceFocus.BIOME, "Biome");
            if (f == null) return STOP;
            int id = f.getTagCompound()
                .getInteger("Biome");
            World w = c.world();
            int r = c.reach(tier), side = 2 * r + 1, columns = side * side;
            int cur = c.riteData()
                .getInteger("Cur");
            Set<Chunk> touched = new HashSet<>();
            int ops = 0, visited = 0;
            while (cur < columns && ops < 64 && visited++ < 256) {
                int x = c.x() - r + cur % side, z = c.z() - r + cur / side;
                cur++;
                if (!within(c, x + 0.5, z + 0.5, r) || !w.getChunkProvider()
                    .chunkExists(x >> 4, z >> 4)) continue;
                if (!com.valier.magic.confluence.ClaimCheck.allowed(w, x >> 4, z >> 4, c.ownerTeam())) continue;
                Chunk ch = w.getChunkFromBlockCoords(x, z);
                int i = (z & 15) << 4 | (x & 15);
                if (!setBiome(ch, i, id)) continue;
                ch.setChunkModified();
                touched.add(ch);
                ops++;
            }
            c.riteData()
                .setInteger("Cur", cur);
            changed += ops;
            if (w instanceof WorldServer ws) for (Chunk ch : touched) resend(ws, ch);
            return cur >= columns ? STOP : 20;
        }

        private static java.lang.reflect.Method shortArray;
        private static boolean looked;

        /**
         * Sets column i of the chunk to biome id; false if it already was. GTNH's EndlessIDs keeps biomes in a short
         * array ({@code ChunkBiomeHook.getBiomeShortArray}, by reflection) and refuses the vanilla byte array.
         */
        public static boolean setBiome(Chunk ch, int i, int id) {
            if (!looked) {
                looked = true;
                try {
                    shortArray = ch.getClass()
                        .getMethod("getBiomeShortArray");
                } catch (ReflectiveOperationException e) {
                    shortArray = null;
                }
            }
            if (shortArray != null) {
                try {
                    short[] a = (short[]) shortArray.invoke(ch);
                    if (a[i] == (short) id) return false;
                    a[i] = (short) id;
                    return true;
                } catch (ReflectiveOperationException e) {
                    return false;
                }
            }
            byte[] a = ch.getBiomeArray();
            if (a[i] == (byte) id) return false;
            a[i] = (byte) id;
            return true;
        }

        public static void resend(WorldServer w, Chunk ch) {
            S21PacketChunkData p = new S21PacketChunkData(ch, true, 65535);
            for (Object o : w.playerEntities) if (o instanceof EntityPlayerMP pl && w.getPlayerManager()
                .isPlayerWatchingChunk(pl, ch.xPosition, ch.zPosition)) pl.playerNetServerHandler.sendPacket(p);
        }
    }

    // ------------------------------------------------------------------------------------------------ mob Calling

    /**
     * Vigil (IV): spawns monsters of the kind sealed in a Soul Lens within reach, one at a time, while fewer than
     * {@code callingMax} of them are near, for mob farms. Only where the owner may build; never bosses.
     */
    public static final class MobCalling extends ConfluenceRite {

        public MobCalling() {
            super("calling", 15, RiteKind.VIGIL, 5, 3, 1, focusStack(ItemConfluenceFocus.SOUL_LENS));
        }

        /** Self-tests: mobs called. */
        public static long called;

        @Override
        public String blocked(ICircle c, EntityPlayer starter) {
            return bound(c, ItemConfluenceFocus.SOUL_LENS, "Mob") == null ? "valiermagic.confluence.why.lens" : null;
        }

        @Override
        public int step(ICircle c, long now) {
            ItemStack lens = bound(c, ItemConfluenceFocus.SOUL_LENS, "Mob");
            if (lens == null) return STOP;
            String id = lens.getTagCompound()
                .getString("Mob");
            World w = c.world();
            int r = Math.min(16, c.reach(tier));
            Class<?> cls = (Class<?>) EntityList.stringToClassMapping.get(id);
            if (cls == null) return STOP;
            int near = w
                .getEntitiesWithinAABB(
                    cls,
                    AxisAlignedBB
                        .getBoundingBox(c.x() - r, c.y() - 8, c.z() - r, c.x() + r + 1, c.y() + 8, c.z() + r + 1))
                .size();
            int every = (int) Math.max(20, ConfluenceConfig.callingEvery / c.power(tier));
            if (near >= ConfluenceConfig.callingMax) return every;
            int inner = RingShape.RADIUS[c.ring()] + 2;
            for (int tries = 0; tries < 8; tries++) {
                int x = c.x() + w.rand.nextInt(2 * r + 1) - r, z = c.z() + w.rand.nextInt(2 * r + 1) - r;
                if (Math.abs(x - c.x()) <= inner && Math.abs(z - c.z()) <= inner) continue;
                for (int y = c.y() + 3; y >= c.y() - 3; y--) {
                    if (!w.blockExists(x, y, z) || !World.doesBlockHaveSolidTopSurface(w, x, y - 1, z)
                        || !w.isAirBlock(x, y, z)
                        || !w.isAirBlock(x, y + 1, z)) continue;
                    if (!c.canChange(x, y, z)) break;
                    Entity e = EntityList.createEntityByName(id, w);
                    if (!(e instanceof EntityLiving el)) return STOP;
                    el.setLocationAndAngles(x + 0.5, y, z + 0.5, w.rand.nextFloat() * 360, 0);
                    el.onSpawnWithEgg(null);
                    w.spawnEntityInWorld(el);
                    called++;
                    return every;
                }
            }
            return every;
        }
    }
}
