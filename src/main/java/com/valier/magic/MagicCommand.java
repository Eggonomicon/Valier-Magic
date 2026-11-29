package com.valier.magic;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.util.ChatComponentText;

import com.valier.magic.test.SelfTests;
import com.valier.magic.worldgen.Features;
import com.valier.magic.worldgen.RetroGen;
import com.valier.magic.worldgen.StructureRecords;

/**
 * {@code /vmagic retrogen status|pause|resume}, {@code /vmagic retrogen sweep [dim|all|status|pause|resume|stop]}
 * ({@link com.valier.magic.worldgen.RetroSweep}), {@code /vmagic features}, {@code /vmagic structures} and, on a test
 * server started with {@code -Dvaliermagic.selftest=true}, {@code /vmagic selftest <step|prefix*|all>}. Ops and the
 * console only.
 */
public class MagicCommand extends CommandBase {

    private static final String USAGE = "/vmagic retrogen status|pause|resume"
        + " | retrogen sweep [dim|all] | retrogen sweep status|pause|resume|stop | features | structures | cost | research"
        + " | quests status|check|install | rites weather|time on|off|default|status"
        + (SelfTests.ENABLED ? " | selftest <step|prefix*|all>" : "");

    @Override
    public String getCommandName() {
        return "vmagic";
    }

    @Override
    public List<String> getCommandAliases() {
        List<String> a = new ArrayList<>();
        a.add("valiermagic");
        return a;
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return USAGE;
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 3;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args.length == 0) throw new WrongUsageException(USAGE);
        switch (args[0]) {
            case "retrogen" -> {
                String sub = args.length > 1 ? args[1] : "status";
                if ("sweep".equals(sub)) {
                    String what = args.length > 2 ? args[2] : null;
                    List<String> lines;
                    if ("status".equals(what)) lines = com.valier.magic.worldgen.RetroSweep.INSTANCE.status();
                    else if ("pause".equals(what)) lines = com.valier.magic.worldgen.RetroSweep.INSTANCE.pause(true);
                    else if ("resume".equals(what)) lines = com.valier.magic.worldgen.RetroSweep.INSTANCE.pause(false);
                    else if ("stop".equals(what)) lines = com.valier.magic.worldgen.RetroSweep.INSTANCE.stop();
                    else lines = com.valier.magic.worldgen.RetroSweep.INSTANCE.start(what);
                    for (String line : lines) say(sender, line);
                    return;
                }
                if ("pause".equals(sub)) RetroGen.INSTANCE.paused = true;
                else if ("resume".equals(sub)) RetroGen.INSTANCE.paused = false;
                else if (!"status".equals(sub)) throw new WrongUsageException(USAGE);
                for (String line : RetroGen.INSTANCE.status()) say(sender, line);
            }
            case "features" -> {
                for (String line : Features.describe()) say(sender, line);
            }
            case "cost" -> {
                for (String line : com.valier.magic.perf.Cost.describe()) say(sender, line);
            }
            case "structures" -> {
                for (String line : StructureRecords.describeAll()) say(sender, line);
            }
            case "research" -> com.valier.magic.codex.ResearchCommand.run(sender, args);
            case "quests" -> {
                if (!cpw.mods.fml.common.Loader.isModLoaded("betterquesting")) {
                    say(sender, "BetterQuesting isn't loaded.");
                    return;
                }
                String sub = args.length > 1 ? args[1] : "status";
                for (String line : com.valier.magic.compat.quests.QuestCommand.run(sub)) say(sender, line);
            }
            case "rites" -> { // the op switch for the weather and time rites (Sorcery's sky rites)
                String[] rest = java.util.Arrays.copyOfRange(args, 1, args.length);
                for (String line : com.valier.magic.sorcery.confluence.sky.SkyRites.command(rest)) say(sender, line);
            }
            case "selftest" -> {
                if (!SelfTests.ENABLED || args.length < 2) throw new WrongUsageException(USAGE);
                SelfTests.run(sender, args[1]);
            }
            default -> throw new WrongUsageException(USAGE);
        }
    }

    private static void say(ICommandSender sender, String line) {
        sender.addChatMessage(new ChatComponentText(line));
        ValierMagic.LOG.info(line);
    }
}
