package com.valier.magic.client.dev;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Supplier;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import com.valier.magic.codex.Codex;
import com.valier.magic.codex.Research;
import com.valier.magic.codex.ResearchTab;
import com.valier.magic.codex.client.ClientResearch;
import com.valier.magic.codex.client.GuiResearchMap;
import com.valier.magic.codex.client.GuiResearchPage;

import cpw.mods.fml.common.registry.GameData;

/**
 * Ready-made {@link DevClient.Shot}s for the wiki (and any school's own shots): one block on a plinth, an item with its
 * tooltip, a GUI, the Codex at a tab or a research page, and the BetterQuesting book at our line or one quest. With
 * {@code -Dvaliermagic.wiki=true} ({@code -PvalierWiki}) {@link #registerWiki} adds a shot for every Valier Magic block
 * and item and every research, the quest book, and the data dump ({@link WikiDump}). File names:
 * {@code wiki-<group>-<name>.png}.
 */
public final class DevShots {

    private DevShots() {}

    public static final boolean WIKI = Boolean.getBoolean("valiermagic.wiki");

    // ---- shot types

    /**
     * One block (a multiblock's centre builds its edges, as when a player places it) on the flat world's ground at
     * noon, seen from the front left and above; the camera backs off for bigger builds.
     */
    public static DevClient.Shot block(String file, Block block, int meta) {
        return new DevClient.Shot() {

            int radius, framesAt, resent;

            @Override
            public String file() {
                return file;
            }

            @Override
            public void build(WorldServer w, EntityPlayerMP player, int x, int y, int z) {
                w.setWorldTime(6000);
                w.setBlock(x, y, z, block, meta, 3);
                try {
                    ItemStack stack = new ItemStack(block, 1, meta);
                    block.onBlockPlacedBy(w, x, y, z, player, stack);
                    block.onPostBlockPlaced(w, x, y, z, meta);
                } catch (Throwable ignored) {} // a block that wants more than a player to place it: shown alone
                radius = 0;
                for (int dx = -4; dx <= 4; dx++) for (int dy = 0; dy <= 6; dy++)
                    for (int dz = -4; dz <= 4; dz++) if (!w.isAirBlock(x + dx, y + dy, z + dz))
                        radius = Math.max(radius, Math.max(Math.max(Math.abs(dx), Math.abs(dz)), dy));
            }

            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                double d = 2.6 + radius * 2.0;
                float yaw = -35F, pitch = 28F;
                double ry = Math.toRadians(yaw), rp = Math.toRadians(pitch);
                double cx = x + 0.5, cy = y + 0.5 + radius * 0.4, cz = z + 0.5;
                // the camera looks along (yaw, pitch) at the block's centre
                double fx = -Math.sin(ry) * Math.cos(rp), fy = -Math.sin(rp), fz = Math.cos(ry) * Math.cos(rp);
                DevClient.camera(mc, cx - fx * d, cy - fy * d, cz - fz * d, yaw, pitch);
                // the block must have reached the client's world: one long run (28 Nov) saved 78 shots of empty sky. A
                // shot now waits for it, has the scene sent again if it doesn't come, and fails rather than save sky
                if (TEST_RESEND && t == 5 && resent == 0 && file.equals(firstBlock)) { // test the resend path once
                    resent++;
                    DevClient.log("test: sending the scene for " + file + " again");
                    DevClient.resendScene();
                    return false;
                }
                if (t == 0 || mc.theWorld == null || mc.theWorld.getBlock(x, y, z) != block) {
                    framesAt = DevClient.frames;
                    if (t == 100 || t == 390) DevClient.log("waiting for " + file + ": " + DevClient.state(x, y, z));
                    // not there after 10 s (a shot normally sees it within 2): have the scene sent again, twice at most
                    if (t == 200 && resent < 2) {
                        resent++;
                        DevClient
                            .log("scene for " + file + " never reached the client: sending it again (" + resent + ")");
                        DevClient.resendScene();
                    }
                    return false;
                }
                return t >= 40 && DevClient.frames - framesAt >= 20; // chunks drawn, not just ticks gone by
            }
        };
    }

    /**
     * {@code -Dvaliermagic.devclient.testResend=true}: the first block shot resends its scene once, to test that path.
     */
    static final boolean TEST_RESEND = Boolean.getBoolean("valiermagic.devclient.testResend");
    static String firstBlock;

    /** An item drawn large with its tooltip, on a plain backdrop (no scene). */
    public static DevClient.Shot tooltip(String file, Supplier<ItemStack> stack) {
        return gui(file, () -> new GuiItemCard(stack.get()), 3);
    }

    /** A GUI open, no scene: ready {@code frames} ticks after it opens. */
    public static DevClient.Shot gui(String file, Supplier<GuiScreen> screen, int frames) {
        return new DevClient.Shot() {

            int opened;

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
                    mc.displayGuiScreen(screen.get());
                    DevClient.mouse(mc, 2, 2);
                    opened = DevClient.frames;
                }
                // ready once enough frames have been drawn with the screen open (ticks can outrun frames)
                return t >= 2 && DevClient.frames - opened >= frames;
            }
        };
    }

    /** The Codex at a tab, with {@code done} the research shown as done (the rest available or locked from it). */
    public static DevClient.Shot codexMap(String file, String tabId, Collection<String> done) {
        return withResearch(gui(file, () -> startOfTab(tabId), 6), done);
    }

    /**
     * The tab opened on the start of its tree (its first columns, the middle of its rows) at the furthest zoom a
     * player can use (0.5): a tab runs to a hundred columns, which no zoom fits on one screen.
     */
    static GuiResearchMap startOfTab(String tabId) {
        int minC = Integer.MAX_VALUE, minR = Integer.MAX_VALUE, maxR = Integer.MIN_VALUE;
        for (Research r : Codex.all()) if (r.tab != null && r.tab.id.equals(tabId)) {
            minC = Math.min(minC, r.col);
            minR = Math.min(minR, r.row);
            maxR = Math.max(maxR, r.row);
        }
        if (minC != Integer.MAX_VALUE) GuiResearchMap.centerOn(tabId, minC + 6, (minR + maxR) / 2, 0.5F);
        return new GuiResearchMap(tabId);
    }

    /** One research's page, everything done (so every page and its recipes show). */
    public static DevClient.Shot codexPage(String file, Research r) {
        return withResearch(new DevClient.Shot() {

            int opened, spread, spreads = -1;

            @Override
            public String file() {
                return file;
            }

            @Override
            public boolean needsScene() {
                return false;
            }

            /** Every spread of the research: the first saved as {@code file}, the next as {@code <file>-2.png}, ... */
            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                if (t == 0) {
                    com.valier.magic.codex.client.CodexClient.openPage(r.id, 0);
                    DevClient.mouse(mc, 2, 2);
                    opened = DevClient.frames;
                    spread = 0;
                    spreads = -1;
                    return false;
                }
                if (DevClient.frames - opened < 6 || !(mc.currentScreen instanceof GuiResearchPage g)) return false;
                if (spreads < 0) spreads = spreadsOf(g);
                String name = spread == 0 ? file : file.replace(".png", "-" + (spread + 1) + ".png");
                net.minecraft.util.ScreenShotHelper
                    .saveScreenshot(mc.mcDataDir, name, mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
                DevClient.log("shot " + name);
                if (spread + 1 >= spreads) return true; // every spread saved
                spread++;
                g.showSpread(spread);
                opened = DevClient.frames;
                return false;
            }

            @Override
            public boolean savesItself() {
                return true;
            }

            @Override
            public String toString() {
                return file;
            }
        }, allResearch());
    }

    /** How many two-page spreads a research page has (GuiResearchPage keeps it package-private). */
    static int spreadsOf(GuiResearchPage g) {
        try {
            java.lang.reflect.Method m = GuiResearchPage.class.getDeclaredMethod("spreads");
            m.setAccessible(true);
            return (Integer) m.invoke(g);
        } catch (Throwable e) {
            return 1;
        }
    }

    /** Shows {@code done} as the player's research for this shot, then puts the player's own back. */
    static DevClient.Shot withResearch(DevClient.Shot inner, Collection<String> done) {
        return new DevClient.Shot() {

            Set<String> saved;

            @Override
            public String file() {
                return inner.file();
            }

            @Override
            public boolean needsScene() {
                return false;
            }

            @Override
            public boolean client(Minecraft mc, int t, int x, int y, int z) {
                if (t == 0) {
                    saved = new LinkedHashSet<>(ClientResearch.done);
                    ClientResearch.done.clear();
                    ClientResearch.done.addAll(done);
                    ClientResearch.version++;
                }
                return inner.client(mc, t, x, y, z);
            }

            @Override
            public boolean savesItself() {
                return inner.savesItself();
            }

            @Override
            public void after(Minecraft mc) {
                inner.after(mc);
                if (saved != null) {
                    ClientResearch.done.clear();
                    ClientResearch.done.addAll(saved);
                    ClientResearch.version++;
                }
            }
        };
    }

    static List<String> allResearch() {
        List<String> ids = new ArrayList<>();
        for (Research r : Codex.all()) ids.add(r.id);
        return ids;
    }

    // ---- the wiki set

    /** Every shot the wiki uses, in the order the pages need them. Call after every block and item exists. */
    public static void registerWiki() {
        DevClient.add(WikiDump.shot());
        ToolGallery.register(); // forged tools: the gallery and a tool in hand
        // the Codex: every tab with everything done; one tab showing done, available and locked research
        for (ResearchTab tab : Codex.tabs())
            DevClient.add(codexMap("wiki-codex-tab-" + tab.id + ".png", tab.id, allResearch()));
        List<Research> ember = Codex.inTab(
            Codex.tabs()
                .get(0).id);
        List<String> some = new ArrayList<>();
        for (int i = 0; i < ember.size() / 3; i++) some.add(ember.get(i).id);
        DevClient.add(
            codexMap(
                "wiki-codex-states.png",
                Codex.tabs()
                    .get(0).id,
                some));
        for (Research r : Codex.all()) DevClient.add(codexPage("wiki-codex-page-" + r.id + ".png", r));
        // every block on its own, every item with its tooltip
        for (Object o : GameData.getBlockRegistry()) {
            Block b = (Block) o;
            String name = GameData.getBlockRegistry()
                .getNameForObject(b);
            if (name == null || !name.startsWith("valiermagic:") || b.getCreativeTabToDisplayOn() == null) continue;
            if (firstBlock == null) firstBlock = "wiki-block-" + name.substring(12) + ".png";
            DevClient.add(block("wiki-block-" + name.substring(12) + ".png", b, 0));
        }
        for (Object o : GameData.getItemRegistry()) {
            Item it = (Item) o;
            String name = GameData.getItemRegistry()
                .getNameForObject(it);
            if (name == null || !name.startsWith("valiermagic:") || it.getCreativeTab() == null) continue;
            // a card per subtype, at most four per item (forged tools and parts come in every material)
            int n = 0;
            for (ItemStack s : WikiDump.subtypes(it)) {
                if (n >= 4) break;
                ItemStack copy = s.copy();
                DevClient.add(tooltip("wiki-item-" + WikiDump.fileName(s, n) + ".png", () -> copy.copy()));
                n++;
            }
        }
        // the quest book
        if (cpw.mods.fml.common.Loader.isModLoaded("betterquesting")) QuestShots.register();
    }

    /** A plain screen with one item drawn large and its full tooltip beside it. */
    public static final class GuiItemCard extends GuiScreen {

        final ItemStack stack;
        static final RenderItem ITEMS = new RenderItem();

        GuiItemCard(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }

        @Override
        @SuppressWarnings("unchecked")
        public void drawScreen(int mouseX, int mouseY, float partial) {
            drawRect(0, 0, width, height, 0xFF1E1E26);
            if (stack == null || stack.getItem() == null) return;
            GL11.glPushMatrix();
            GL11.glTranslatef(24, 24, 0);
            GL11.glScalef(4F, 4F, 1F);
            RenderHelper.enableGUIStandardItemLighting();
            GL11.glEnable(GL12.GL_RESCALE_NORMAL);
            ITEMS.renderItemAndEffectIntoGUI(fontRendererObj, mc.getTextureManager(), stack, 0, 0);
            RenderHelper.disableStandardItemLighting();
            GL11.glPopMatrix();
            List<String> lines = stack.getTooltip(mc.thePlayer, false);
            drawHoveringText(lines, 88, 34, fontRendererObj);
            GL11.glDisable(GL11.GL_LIGHTING);
        }
    }

    /** A stone plinth under (x, y, z), for scenes that want one. */
    public static void plinth(WorldServer w, int x, int y, int z) {
        w.setBlock(x, y - 1, z, Blocks.stonebrick, 0, 3);
    }
}
