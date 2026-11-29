package com.valier.magic.compat.quests;

import java.util.ArrayList;
import java.util.List;

import com.valier.magic.config.MagicConfig;

/**
 * {@code /vmagic quests status|check|install}: the last run of {@link QuestInstaller}, a dry run, or a run now (also
 * when {@code quests.autoInstall} is off).
 */
public final class QuestCommand {

    private QuestCommand() {}

    public static List<String> run(String sub) {
        List<String> out = new ArrayList<>();
        switch (sub) {
            case "check" -> out.add(
                QuestInstaller.install("check", true)
                    .summary());
            case "install" -> out.add(
                QuestInstaller.install("/vmagic quests install", false)
                    .summary());
            default -> {
                QuestInstaller.Result r = QuestInstaller.last;
                out.add("quests.autoInstall: " + (MagicConfig.questsAutoInstall ? "on" : "off"));
                out.add(r == null ? "No run yet." : r.summary());
            }
        }
        return out;
    }
}
