package com.valier.magic.client.dev;

import java.util.UUID;

import net.minecraft.client.Minecraft;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

/**
 * The BetterQuesting book for the wiki: our chapter, then every quest's page (from the quest bundle in the jar). Only
 * loaded when BetterQuesting is (it uses BetterQuesting's own screens).
 */
final class QuestShots {

    private QuestShots() {}

    static void register() {
        // edit mode shows every quest on the map, locked or not (an admin's view); switched off again at the end
        DevClient.add(command("", "/bq_admin edit"));
        DevClient.add(DevShots.gui("wiki-quest-line.png", () -> {
            selectLine();
            return new betterquesting.client.gui2.GuiQuestLines(null);
        }, 12));
        try (java.io.InputStream in = QuestShots.class.getResourceAsStream("/assets/valiermagic/quests/bundle.json")) {
            if (in == null) return;
            JsonObject root = new JsonParser()
                .parse(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8))
                .getAsJsonObject();
            for (JsonElement e : root.getAsJsonArray("quests")) {
                JsonObject q = e.getAsJsonObject();
                UUID id = new UUID(
                    q.get("questIDHigh:4")
                        .getAsLong(),
                    q.get("questIDLow:4")
                        .getAsLong());
                DevClient.add(
                    DevShots
                        .gui("wiki-quest-" + id + ".png", () -> new betterquesting.client.gui2.GuiQuest(null, id), 8));
            }
        } catch (Exception e) {
            DevClient.log("FAIL quest shots: " + e);
        }
        DevClient.add(command("", "/bq_admin edit"));
    }

    /** A step that runs a chat command as the player and saves no picture. */
    static DevClient.Shot command(String file, String cmd) {
        return new DevClient.Shot() {

            @Override
            public String file() {
                return file;
            }

            @Override
            public boolean needsScene() {
                return false;
            }

            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                if (t == 0) mc.thePlayer.sendChatMessage(cmd);
                return t >= 20;
            }
        };
    }

    /** The book opens on our chapter (BetterQuesting remembers the last one in a private static). */
    static void selectLine() {
        try {
            java.lang.reflect.Field f = betterquesting.client.gui2.GuiQuestLines.class
                .getDeclaredField("selectedLineId");
            f.setAccessible(true);
            f.set(null, UUID.fromString("59f97716-8de4-5440-9ec3-48ef79903a5f"));
        } catch (Throwable t) {
            DevClient.log("couldn't select the Valier Magic chapter: " + t);
        }
        Minecraft.getMinecraft();
    }
}
