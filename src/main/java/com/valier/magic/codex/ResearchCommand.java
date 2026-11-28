package com.valier.magic.codex;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.ChatComponentText;

/**
 * {@code /vmagic research <grant|revoke|list|reset> <player> [id | tab:<id> | all]} (ops): grant does the research and
 * everything it needs; revoke forgets it and everything that needs it; list shows done/total per tab.
 */
public final class ResearchCommand {

    public static final String USAGE = "/vmagic research <grant|revoke|list|reset> <player> [id|tab:<id>|all]";

    private ResearchCommand() {}

    public static void run(ICommandSender sender, String[] args) {
        if (args.length < 3) throw new WrongUsageException(USAGE);
        EntityPlayerMP p = CommandBase.getPlayer(sender, args[2]);
        String what = args.length > 3 ? args[3] : "";
        switch (args[1]) {
            case "grant": {
                int n = 0;
                for (Research r : pick(what)) n += Codex.force(p, r.id);
                say(sender, "Granted " + n + " research to " + p.getCommandSenderName() + ".");
                break;
            }
            case "revoke": {
                int n = 0;
                for (Research r : pick(what)) n += Codex.revoke(p, r.id);
                say(sender, "Revoked " + n + " research from " + p.getCommandSenderName() + ".");
                break;
            }
            case "reset":
                Codex.reset(p);
                say(sender, "Research of " + p.getCommandSenderName() + " reset.");
                break;
            case "list": {
                java.util.Set<String> done = ResearchData.of(p).done;
                for (ResearchTab t : Codex.tabs()) {
                    int n = 0, all = 0;
                    for (Research r : Codex.inTab(t.id)) {
                        all++;
                        if (done.contains(r.id)) n++;
                    }
                    say(sender, t.id + ": " + n + " / " + all);
                }
                break;
            }
            default:
                throw new WrongUsageException(USAGE);
        }
    }

    static List<Research> pick(String what) {
        List<Research> out = new ArrayList<>();
        if ("all".equals(what)) out.addAll(Codex.all());
        else if (what.startsWith("tab:")) out.addAll(Codex.inTab(what.substring(4)));
        else {
            Research r = Codex.get(what);
            if (r == null) throw new WrongUsageException("No research " + what);
            out.add(r);
        }
        return out;
    }

    private static void say(ICommandSender sender, String line) {
        sender.addChatMessage(new ChatComponentText(line));
    }
}
