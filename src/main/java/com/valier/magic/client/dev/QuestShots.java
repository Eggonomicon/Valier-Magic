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
        DevClient.add(questLine("wiki-quest-line.png", UUID.fromString("59f97716-8de4-5440-9ec3-48ef79903a5f")));
        pages("valiermagic");
        pages("valiertweaks"); // when it is there too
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

    /** Every page of a mod's quest bundle: quest-page-<key>.png. */
    private static void pages(String mod) {
        try (java.io.InputStream in = QuestShots.class.getResourceAsStream("/assets/" + mod + "/quests/bundle.json")) {
            if (in == null) return;
            for (JsonElement e : new JsonParser()
                .parse(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8))
                .getAsJsonObject()
                .getAsJsonArray("lines")) {
                JsonObject l = e.getAsJsonObject();
                DevClient.add(
                    questLine(
                        "quest-page-" + l.get("key")
                            .getAsString() + ".png",
                        UUID.fromString(
                            l.get("uuid")
                                .getAsString())));
            }
        } catch (Exception e) {
            DevClient.log("FAIL quest pages of " + mod + ": " + e);
        }
    }

    /** The book on one page, zoomed to show all of it (BetterQuesting's own fit-to-window). */
    static DevClient.Shot questLine(String file, UUID line) {
        return new DevClient.Shot() {

            int opened;
            boolean fitted;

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
                if (t == 0) {
                    selectLine(line);
                    mc.displayGuiScreen(new betterquesting.client.gui2.GuiQuestLines(null));
                    DevClient.mouse(mc, 2, 2);
                    opened = DevClient.frames;
                    fitted = false;
                }
                if (!fitted && DevClient.frames - opened >= 3) {
                    fitted = true;
                    try {
                        java.lang.reflect.Field f = betterquesting.client.gui2.GuiQuestLines.class
                            .getDeclaredField("cvQuest");
                        f.setAccessible(true);
                        Object cv = f.get(mc.currentScreen);
                        if (cv != null) cv.getClass()
                            .getMethod("fitToWindow")
                            .invoke(cv);
                    } catch (Throwable e) {
                        DevClient.log("couldn't fit the quest map: " + e);
                    }
                    opened = DevClient.frames;
                }
                return fitted && t >= 4 && DevClient.frames - opened >= 4;
            }
        };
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

    /** The book opens on this page (BetterQuesting remembers the last one in a private static). */
    static void selectLine(UUID line) {
        try {
            java.lang.reflect.Field f = betterquesting.client.gui2.GuiQuestLines.class
                .getDeclaredField("selectedLineId");
            f.setAccessible(true);
            f.set(null, line);
        } catch (Throwable t) {
            DevClient.log("couldn't select the page: " + t);
        }
        Minecraft.getMinecraft();
    }
}
