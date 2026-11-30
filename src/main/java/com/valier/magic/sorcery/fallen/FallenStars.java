package com.valier.magic.sorcery.fallen;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.config.Configuration;

import com.valier.magic.codex.Codex;
import com.valier.magic.confluence.ClaimCheck;
import com.valier.magic.confluence.Teams;
import com.valier.magic.sorcery.sky.SkyDims;
import com.valier.magic.sorcery.sky.Starlight;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.common.gameevent.TickEvent;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Fallen Stars (1.5, IV): at dusk each player under an open starlit sky has a small chance (2% by default) that a star
 * falls near them that night. It lands 16 to 48 blocks away on open ground they may build on (never in another
 * player's claim), breaks nothing, glows for ten minutes and fades. It is too hot to take bare-handed: with Fire
 * Resistance (a Fornax elixir) or after a Quench cast it gives Starfall Cinder, which makes IV and later Workings and
 * Athanor runs cheaper. One roll a night per player; nothing scans the world.
 */
public final class FallenStars {

    private FallenStars() {}

    public static boolean enabled = true;
    public static double chance = 0.02;
    public static int minDistance = 16, maxDistance = 48, fadeTicks = 12000;

    public static BlockFallenStar block;
    public static Item cinder;

    /** Self-tests and stats: stars landed, taken, faded. */
    public static long landed, taken, faded;

    public static void loadConfig(Configuration c) {
        enabled = c.getBoolean("enabled", "sorcery.fallen_stars", true, "Stars can fall near players at night (IV)");
        chance = c.getFloat(
            "chancePerNight",
            "sorcery.fallen_stars",
            0.02F,
            0F,
            1F,
            "Chance each night, for each player under an open starlit sky, that a star falls near them");
        minDistance = c.getInt("minDistance", "sorcery.fallen_stars", 16, 4, 128, "Nearest a star lands to its player");
        maxDistance = c
            .getInt("maxDistance", "sorcery.fallen_stars", 48, 8, 160, "Farthest a star lands from its player");
        fadeTicks = c.getInt(
            "fadeTicks",
            "sorcery.fallen_stars",
            12000,
            200,
            72000,
            "Ticks a fallen star glows before it fades");
    }

    /** preInit: the block and Starfall Cinder. */
    public static void preInit() {
        block = new BlockFallenStar();
        GameRegistry.registerBlock(block, null, "fallen_star");
        GameRegistry.registerTileEntity(TileFallenStar.class, "valiermagic.fallen_star");
        cinder = new Item().setUnlocalizedName("valiermagic.starfall_cinder")
            .setTextureName("valiermagic:sorcery/starfall_cinder")
            .setCreativeTab(com.valier.magic.confluence.ConfluenceContent.TAB);
        GameRegistry.registerItem(cinder, "starfall_cinder");
        net.minecraftforge.oredict.OreDictionary.registerOre("dustStarfallCinder", cinder);
    }

    /** init: the dusk roll; Starfall Cinder as a catalyst (IV and later Workings and Athanor runs cost 0.75). */
    public static void init() {
        com.valier.magic.confluence.Catalysts.register(s -> s != null && s.getItem() == cinder, 0.75);
        // a Quench cast cools a fallen star (Embers' Quench Force calls its targets for the block it reaches)
        com.valier.magic.confluence.gear.ConfluenceForces.QUENCH_TARGETS.add(BlockFallenStar::quench);
        Events e = new Events();
        FMLCommonHandler.instance()
            .bus()
            .register(e);
        MinecraftForge.EVENT_BUS.register(e);
    }

    /** A star due to fall near a player later tonight. */
    static final class Pending {

        final UUID player;
        final long at;

        Pending(UUID player, long at) {
            this.player = player;
            this.at = at;
        }
    }

    private static final Map<Integer, List<Pending>> PENDING = new HashMap<>();
    private static final Map<Integer, Long> LAST_NIGHT = new HashMap<>();
    private static final Random RND = new Random();

    /** The night's number (a new one starts at dusk, time of day 13,000). */
    static long nightOf(World w) {
        return (w.getWorldTime() + 11000) / 24000;
    }

    public static final class Events {

        @SubscribeEvent
        public void tick(TickEvent.WorldTickEvent e) {
            if (e.phase != TickEvent.Phase.END || e.world.isRemote || !enabled) return;
            World w = e.world;
            if (w.getTotalWorldTime() % 100 != 0 || !SkyDims.isStarlit(w.provider)) return;
            int dim = w.provider.dimensionId;
            long night = nightOf(w);
            Long last = LAST_NIGHT.get(dim);
            boolean dark = Starlight.night(w.getCelestialAngle(1)) > 0;
            if (dark && (last == null || last != night)) {
                LAST_NIGHT.put(dim, night);
                if (last != null) rollNight(w); // not on the first look after a start (no double roll on restart)
            }
            List<Pending> due = PENDING.get(dim);
            if (due == null || due.isEmpty()) return;
            long now = w.getTotalWorldTime();
            for (Iterator<Pending> it = due.iterator(); it.hasNext();) {
                Pending p = it.next();
                if (now < p.at) continue;
                it.remove();
                EntityPlayer pl = w.func_152378_a(p.player);
                if (pl != null && dark) fallNear(w, pl, RND);
            }
        }
    }

    /** At dusk: each player under an open sky rolls; a hit falls later this night. */
    static void rollNight(World w) {
        long now = w.getTotalWorldTime();
        for (Object o : w.playerEntities) {
            if (!(o instanceof EntityPlayerMP p) || p instanceof net.minecraftforge.common.util.FakePlayer) continue;
            if (!underOpenSky(w, p) || RND.nextDouble() >= chance) continue;
            PENDING.computeIfAbsent(w.provider.dimensionId, k -> new ArrayList<>())
                .add(new Pending(p.getUniqueID(), now + 600 + RND.nextInt(8000)));
        }
    }

    static boolean underOpenSky(World w, EntityPlayer p) {
        return w.canBlockSeeTheSky((int) Math.floor(p.posX), (int) Math.floor(p.posY + 1), (int) Math.floor(p.posZ));
    }

    /**
     * Lets a star fall near the player: up to eight spots tried, 16 to 48 blocks away. Returns the spot {x, y, z} or
     * null when none fit (it simply doesn't fall).
     */
    public static int[] fallNear(World w, EntityPlayer p, Random rnd) {
        if (!underOpenSky(w, p)) return null;
        for (int tries = 0; tries < 8; tries++) {
            double a = rnd.nextDouble() * Math.PI * 2, d = minDistance + rnd.nextDouble() * (maxDistance - minDistance);
            int x = (int) Math.floor(p.posX + Math.cos(a) * d), z = (int) Math.floor(p.posZ + Math.sin(a) * d);
            int[] at = spot(w, p, x, z);
            if (at == null) continue;
            land(w, at[0], at[1], at[2]);
            tell(p, at);
            Codex.event(p, "sorcery.fallen_star.seen");
            return at;
        }
        return null;
    }

    /** Open ground the player may build on at column (x, z), or null: never loads a chunk, never replaces a block. */
    public static int[] spot(World w, EntityPlayer p, int x, int z) {
        if (!w.blockExists(x, 64, z)) return null;
        int y = w.getTopSolidOrLiquidBlock(x, z);
        if (y < 2 || y > 254 || !w.isAirBlock(x, y, z) || !w.canBlockSeeTheSky(x, y, z)) return null;
        if (w.getBlock(x, y - 1, z)
            .getMaterial()
            .isLiquid() || !World.doesBlockHaveSolidTopSurface(w, x, y - 1, z)) return null;
        if (!ClaimCheck.allowed(w, x >> 4, z >> 4, Teams.of(p.getUniqueID()))) return null;
        for (int dx = -8; dx <= 8; dx++) for (int dz = -8; dz <= 8; dz++) for (int dy = -4; dy <= 4; dy++)
            if (w.blockExists(x + dx, y + dy, z + dz) && w.getBlock(x + dx, y + dy, z + dz) == block) return null;
        return new int[] { x, y, z };
    }

    /** Sets a star down (the spot was checked). */
    public static void land(World w, int x, int y, int z) {
        w.setBlock(x, y, z, block, 0, 3);
        if (w.getTileEntity(x, y, z) instanceof TileFallenStar t) t.start(w.getTotalWorldTime() + fadeTicks);
        w.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "fireworks.largeBlast_far", 4.0F, 0.6F);
        landed++;
    }

    static void tell(EntityPlayer p, int[] at) {
        double dx = at[0] + 0.5 - p.posX, dz = at[2] + 0.5 - p.posZ;
        int dist = (int) Math.round(Math.sqrt(dx * dx + dz * dz));
        String dir = Math.abs(dx) > Math.abs(dz) ? dx > 0 ? "east" : "west" : dz > 0 ? "south" : "north";
        ChatComponentTranslation m = new ChatComponentTranslation(
            "valiersorcery.fallen_star.fell",
            new ChatComponentTranslation("valiersorcery.dir." + dir),
            dist);
        m.getChatStyle()
            .setColor(EnumChatFormatting.AQUA);
        p.addChatMessage(m);
    }

    /** Self-tests: forgets tonight's rolls and pending stars. */
    public static void resetForTests() {
        PENDING.clear();
        LAST_NIGHT.clear();
    }

    /** Self-tests: rolls this night now for the world's players (chance as configured). */
    public static int rollForTests(WorldServer w, double withChance) {
        double c = chance;
        chance = withChance;
        try {
            rollNight(w);
        } finally {
            chance = c;
        }
        List<Pending> l = PENDING.get(w.provider.dimensionId);
        return l == null ? 0 : l.size();
    }
}
