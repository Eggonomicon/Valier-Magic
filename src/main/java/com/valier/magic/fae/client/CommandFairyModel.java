package com.valier.magic.fae.client;

import java.util.List;

import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.command.WrongUsageException;
import net.minecraft.util.ChatComponentTranslation;

import com.valier.magic.config.MagicConfig;
import com.valier.magic.fae.look.FairyLook;

/**
 * {@code /fairymodel chibi|slim}: a client command that switches the model fae are drawn with at once and keeps the
 * choice in {@code valiermagic.cfg} ({@code fairy.model}), so the user can compare the two in game.
 */
public class CommandFairyModel extends CommandBase {

    @Override
    public String getCommandName() {
        return "fairymodel";
    }

    @Override
    public String getCommandUsage(ICommandSender s) {
        return "valiermagic.fairy.model.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 0;
    }

    @Override
    public boolean canCommandSenderUseCommand(ICommandSender s) {
        return true;
    }

    @Override
    public void processCommand(ICommandSender s, String[] args) {
        if (args.length != 1 || !FairyLook.setVariant(args[0])) throw new WrongUsageException(getCommandUsage(s));
        String v = FairyLook.VARIANTS[FairyLook.variant()];
        try {
            MagicConfig.config.get("fairy", "model", "chibi")
                .set(v);
            MagicConfig.config.save();
        } catch (RuntimeException ignored) {} // the switch still holds for this session
        s.addChatMessage(
            new ChatComponentTranslation(
                "valiermagic.fairy.model.set",
                new ChatComponentTranslation("valiermagic.fairy.model." + v)));
    }

    @Override
    @SuppressWarnings("rawtypes")
    public List addTabCompletionOptions(ICommandSender s, String[] args) {
        return args.length == 1 ? getListOfStringsMatchingLastWord(args, FairyLook.VARIANTS) : null;
    }
}
