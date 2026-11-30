package com.valier.magic.sorcery.sky;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.valier.magic.codex.Codex;

/**
 * Discovering constellations, Astral's own research route on the codex map: looking at the open night sky through a
 * Looking Glass picks one of tonight's constellations the player hasn't found yet; a Constellation Paper names one
 * outright. Each discovery is the codex event {@code sorcery.constellation.<name>}, which unlocks that constellation's
 * research (it waits if the player hasn't learned the Looking Glass yet).
 */
public final class Discovery {

    public static final String PREFIX = "sorcery.constellation.";

    public enum Result {
        FOUND,
        NOTHING_NEW,
        NO_SKY
    }

    private Discovery() {}

    /** The codex id (and event key) of constellation {@code c}. */
    public static String id(Constellation c) {
        return PREFIX + c.name;
    }

    /** Server: whether {@code player} has discovered {@code c}. */
    public static boolean knows(EntityPlayer player, Constellation c) {
        return Codex.unlocked(player, id(c));
    }

    /** The constellations in {@code world}'s sky tonight. */
    public static List<Constellation> tonight(World world) {
        if (SkyDims.isRealm(world.provider)) return Constellations.ALL; // every constellation is up in the realm
        long day = world.getWorldTime() / 24000L;
        return Constellations.visible(SkyEvents.seed(world), day, world.provider.getMoonPhase(world.getWorldTime()));
    }

    /** Whether {@code player} sees an open night sky with starlight right now. */
    public static boolean seesStars(EntityPlayer player) {
        World w = player.worldObj;
        int x = MathHelper.floor_double(player.posX), y = MathHelper.floor_double(player.posY + player.getEyeHeight()),
            z = MathHelper.floor_double(player.posZ);
        return Starlight.sky(w) > 0 && w.canBlockSeeTheSky(x, Math.min(255, y + 1), z);
    }

    /**
     * Server: {@code player} looks at the sky. If the stars show, one of tonight's constellations they haven't found is
     * discovered (picked by the night and the player, so each look finds the next) and named in chat.
     */
    public static Result observe(EntityPlayer player) {
        if (!seesStars(player)) {
            player.addChatMessage(new ChatComponentTranslation("valiersorcery.glass.no_sky"));
            return Result.NO_SKY;
        }
        List<Constellation> fresh = new ArrayList<>();
        for (Constellation c : tonight(player.worldObj)) if (!knows(player, c)) fresh.add(c);
        if (fresh.isEmpty()) {
            player.addChatMessage(new ChatComponentTranslation("valiersorcery.glass.nothing_new"));
            return Result.NOTHING_NEW;
        }
        Constellation c = fresh.get(0);
        discover(player, c);
        return Result.FOUND;
    }

    /** Server: {@code player} discovers {@code c} (Looking Glass, Constellation Paper, a ritual...). */
    public static void discover(EntityPlayer player, Constellation c) {
        boolean known = knows(player, c);
        Codex.event(player, id(c));
        if (!known) player.addChatMessage(
            new ChatComponentTranslation(
                "valiersorcery.glass.found",
                new ChatComponentTranslation("valiersorcery.constellation." + c.name)));
    }
}
