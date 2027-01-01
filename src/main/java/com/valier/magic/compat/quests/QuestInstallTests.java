package com.valier.magic.compat.quests;

import java.io.File;
import java.util.List;
import java.util.UUID;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.DimensionManager;

import com.valier.magic.config.MagicConfig;
import com.valier.magic.test.SelfTestStep;

import betterquesting.api.properties.NativeProps;
import betterquesting.api.questing.IQuest;
import betterquesting.questing.QuestDatabase;
import betterquesting.questing.QuestLineDatabase;

/**
 * Self-test {@code core.quests.install}: the mod adds its own quest line by itself (user decision 1), on the live
 * database of the running test server.
 * <ul>
 * <li>It ran after BetterQuesting loaded; every quest and the line are there, the line after Adept Thaumaturgy.</li>
 * <li>Idempotent: a second run changes nothing and writes no backup.</li>
 * <li>A simulated pack update (our quests and line taken out of the live database, as {@code /bq_admin default load}
 * with GTNH's DefaultQuests does): it adds them all back after a timestamped backup, and every other quest and line,
 * with progress, is as it was.</li>
 * <li>An out-of-date quest of ours is updated and keeps a player's progress.</li>
 * <li>With {@code quests.autoInstall} off nothing is added by itself; switched on, the next tick adds it back. A dry
 * run only counts.</li>
 * </ul>
 * Run it on the test server only: it changes the live quest database (and puts it back).
 */
public final class QuestInstallTests extends SelfTestStep {

    static final UUID FAKE = UUID.nameUUIDFromBytes("ValierQuestInstallTest".getBytes());
    List<UUID> ours, lines;
    UUID gtnhQuest, first;
    boolean was = true;

    @Override
    public int timeoutTicks() {
        return 100;
    }

    @Override
    public void begin() throws Exception {
        QuestDatabase qdb = QuestDatabase.INSTANCE;
        QuestLineDatabase ldb = QuestLineDatabase.INSTANCE;
        ours = QuestInstaller.ownQuestIds();
        lines = QuestInstaller.ownLineIds();
        first = ours.get(0);
        was = MagicConfig.questsAutoInstall;

        // typed right after "Done", a self-test runs inside the server's first tick: before the install due at its end
        if (QuestInstaller.last == null) QuestAutoInstall.INSTANCE.runPending();
        QuestInstaller.Result start = QuestInstaller.last;
        check(
            start != null && start.error == null,
            "it ran by itself after BetterQuesting loaded (" + (start == null ? "no run" : start.summary()) + ")");
        check(
            present() == ours.size() && linesPresent() == lines.size(),
            "all " + ours.size() + " Valier Magic quests and its line are in the live database");
        int adept = QuestInstaller.orderOf("Adept Thaumaturgy");
        check(
            adept < 0 || ldb.getOrderIndex(lines.get(0)) == adept + 1,
            "the line comes right after Adept Thaumaturgy (" + ldb.getOrderIndex(lines.get(0))
                + " after "
                + adept
                + ")");

        // idempotent
        int backups = backups();
        QuestInstaller.Result again = QuestInstaller.install("self-test: a second run", false);
        check(
            !again.changed() && again.unchanged == ours.size() && again.backup == null && backups() == backups,
            "a second run changes nothing and writes no backup (" + again.summary() + ")");

        // a simulated pack update: ours gone from the live database, everything else kept
        for (UUID id : qdb.keySet()) if (!ours.contains(id)) {
            gtnhQuest = id;
            break;
        }
        int others = qdb.size() - present(), otherLines = ldb.size() - linesPresent();
        NBTTagCompound gtnhBefore = qdb.get(gtnhQuest)
            .writeToNBT(new NBTTagCompound());
        qdb.get(gtnhQuest)
            .setComplete(FAKE, 1L);
        qdb.get(first)
            .setComplete(FAKE, 3L); // progress on one of ours, which the pack update takes out
        int kept = QuestInstaller.stashProgress(); // what the hooks do before the database is replaced
        for (UUID id : ours) qdb.remove(id);
        for (UUID id : lines) ldb.remove(id);
        check(present() == 0 && linesPresent() == 0, "simulated pack update: Valier Magic's quests and line are gone");
        QuestInstaller.Result re = QuestInstaller.install("self-test: after a pack update", false);
        check(
            re.error == null && re.added == ours.size()
                && re.linesAdded == lines.size()
                && present() == ours.size()
                && linesPresent() == lines.size(),
            "it added them all back: " + re.summary());
        check(
            adept < 0 || ldb.getOrderIndex(lines.get(0)) == QuestInstaller.orderOf("Adept Thaumaturgy") + 1,
            "the line is back after Adept Thaumaturgy");
        File backup = re.backup == null ? null : new File(re.backup, "QuestDatabase.json");
        check(
            // the newest of ours (only the newest KEEP_BACKUPS stay, so the count needn't grow)
            backup != null && backup.length() > 1000
                && newestBackup().equals(
                    backup.getParentFile()
                        .getName())
                && backups() <= QuestInstaller.KEEP_BACKUPS,
            "a timestamped backup of the quest database came first ("
                + (backup == null ? "none" : backup.getPath() + ", " + backup.length() / 1024 + " KB")
                + ")");
        check(
            qdb.size() - present() == others && ldb.size() - linesPresent() == otherLines
                && qdb.get(gtnhQuest)
                    .writeToNBT(new NBTTagCompound())
                    .equals(gtnhBefore)
                && qdb.get(gtnhQuest)
                    .isComplete(FAKE),
            "every other quest (" + others + ") and line (" + otherLines + ") is as it was, progress too");
        check(
            kept >= 1 && re.progressRestored >= 1
                && qdb.get(first)
                    .isComplete(FAKE)
                && QuestInstaller.stashed() == 0,
            "a player's progress on a quest of ours comes back with it (" + re.progressRestored + " quests)");

        // an out-of-date quest of ours, with a player's progress
        IQuest q = qdb.get(first);
        String name = q.getProperty(NativeProps.NAME);
        q.setComplete(FAKE, 2L);
        q.setProperty(NativeProps.NAME, "An older name");
        QuestInstaller.Result up = QuestInstaller.install("self-test: an older version", false);
        check(
            up.updated == 1 && up.added == 0
                && name.equals(
                    qdb.get(first)
                        .getProperty(NativeProps.NAME))
                && qdb.get(first)
                    .isComplete(FAKE),
            "an out-of-date quest is brought up to date and keeps its progress (" + up.summary() + ")");

        // the switch: off, nothing by itself; a dry run only counts
        MagicConfig.questsAutoInstall = false;
        qdb.remove(first);
        QuestInstaller.Result dry = QuestInstaller.install("self-test: dry run", true);
        check(dry.added == 1 && qdb.get(first) == null, "a dry run counts 1 to add and adds nothing");
        QuestAutoInstall.INSTANCE.request("self-test, switched off");
    }

    @Override
    public void tick(int t) throws Exception {
        if (t == 3) {
            check(
                QuestDatabase.INSTANCE.get(first) == null && QuestAutoInstall.INSTANCE.pending() == null,
                "with quests.autoInstall off, nothing is added by itself");
            MagicConfig.questsAutoInstall = was;
            QuestAutoInstall.INSTANCE.request("self-test, switched on");
        }
        if (t == 6) {
            check(
                QuestDatabase.INSTANCE.get(first) != null && present() == ours.size(),
                "switched on, the next tick adds it back (" + QuestInstaller.last.summary() + ")");
            done();
        }
    }

    @Override
    public void cleanup() {
        MagicConfig.questsAutoInstall = was;
        try {
            if (gtnhQuest != null && QuestDatabase.INSTANCE.get(gtnhQuest) != null)
                QuestDatabase.INSTANCE.get(gtnhQuest)
                    .resetUser(FAKE, true);
            if (ours != null && (present() < ours.size() || linesPresent() < lines.size()))
                QuestInstaller.install("self-test cleanup", false);
            if (first != null && QuestDatabase.INSTANCE.get(first) != null) QuestDatabase.INSTANCE.get(first)
                .resetUser(FAKE, true);
        } catch (Exception e) {
            com.valier.magic.ValierMagic.LOG.error("core.quests.install cleanup", e);
        }
    }

    int present() {
        int n = 0;
        for (UUID id : ours) if (QuestDatabase.INSTANCE.get(id) != null) n++;
        return n;
    }

    int linesPresent() {
        int n = 0;
        for (UUID id : lines) if (QuestLineDatabase.INSTANCE.get(id) != null) n++;
        return n;
    }

    /** The newest of Valier Magic's backup folders in this world (names sort by time), or "". */
    static String newestBackup() {
        File dir = new File(DimensionManager.getCurrentSaveRootDirectory(), "betterquesting/backup");
        String[] names = dir.list();
        String best = "";
        if (names != null) for (String s : names) if (s.startsWith("valiermagic-") && s.compareTo(best) > 0) best = s;
        return best;
    }

    /** Valier Magic's backup folders in this world. */
    static int backups() {
        File dir = new File(DimensionManager.getCurrentSaveRootDirectory(), "betterquesting/backup");
        String[] names = dir.list();
        int n = 0;
        if (names != null) for (String s : names) if (s.startsWith("valiermagic-")) n++;
        return n;
    }
}
