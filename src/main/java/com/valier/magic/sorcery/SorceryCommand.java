package com.valier.magic.sorcery;

import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChunkCoordinates;
import net.minecraft.world.World;

import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.sky.Constellations;
import com.valier.magic.sorcery.sky.SkyEvents;
import com.valier.magic.sorcery.sky.SkyNoise;
import com.valier.magic.sorcery.sky.Starlight;

/**
 * {@code /vsorcery} (ops and the console):
 * <ul>
 * <li>{@code sky}: tonight's constellations and the starlight where you stand;</li>
 * </ul>
 * Retro-generation and the self-tests belong to the Valier Magic core: {@code /vmagic retrogen ...},
 * {@code /vmagic selftest sorcery.*}.
 */
public final class SorceryCommand extends CommandBase {

    @Override
    public String getCommandName() {
        return "vsorcery";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/vsorcery sky (retro-gen and self-tests: /vmagic)";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) throw new WrongUsageException(getCommandUsage(sender));
        switch (args[0]) {
            case "sky": {
                World w = sender.getEntityWorld();
                long day = w.getWorldTime() / 24000L;
                int phase = w.provider.getMoonPhase(w.getWorldTime());
                StringBuilder names = new StringBuilder();
                for (Constellation c : Constellations.visible(SkyEvents.seed(w), day, phase)) {
                    if (names.length() > 0) names.append(", ");
                    names.append(c.name);
                }
                say(sender, "Night " + day + ", moon phase " + phase + ": " + names);
                ChunkCoordinates p = sender.getPlayerCoordinates();
                double spread = SkyNoise.spread(SkyEvents.seed(w), p.posX, p.posZ);
                say(
                    sender,
                    String.format(
                        "Starlight here now: %.3f (sky %.3f, spot %.2f)",
                        Starlight.at(w, SkyEvents.seed(w), p.posX, p.posY, p.posZ),
                        Starlight.sky(w),
                        spread));
                return;
            }
            default:
                throw new WrongUsageException(getCommandUsage(sender));
        }
    }

    @Override
    @SuppressWarnings("rawtypes")
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, "sky") : null;
    }

    static void say(ICommandSender sender, String text) {
        sender.addChatMessage(new ChatComponentText(text));
        if (!(sender instanceof net.minecraft.entity.player.EntityPlayer)) ValierSorcery.LOG.info(text);
    }
}
