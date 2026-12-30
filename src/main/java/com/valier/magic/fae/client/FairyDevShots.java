package com.valier.magic.fae.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.WorldServer;

import com.valier.magic.client.dev.DevClient;
import com.valier.magic.fae.FaeContent;
import com.valier.magic.fae.bower.TileFaeBower;
import com.valier.magic.fae.genetics.FaeGenome;
import com.valier.magic.fae.genetics.FaeSpecies;
import com.valier.magic.fae.genetics.Fancy;
import com.valier.magic.fae.genetics.Haunt;
import com.valier.magic.fae.genetics.Trait;
import com.valier.magic.fae.item.ItemFae;
import com.valier.magic.fae.look.FairyLook;
import com.valier.magic.fae.wild.EntityWildFairy;
import com.valier.magic.fae.wild.WildFairies;

/**
 * The fairies' dev-client pictures (left out of the release jar): both models side by side for the user to choose,
 * the light and the dark family lined up, one fairy over sand with its shadow (the second reference picture's pose), a
 * working Bower with its fairies flying round it (drawn by the client only), wild fairies drifting, and a turnaround
 * (front, side, back) to check the skins' faces. {@code -PvalierShots=fairy-} takes only these. Files
 * {@code fairy-<nn>-<what>-<model>.png}.
 */
public final class FairyDevShots {

    private FairyDevShots() {}

    static final FaeSpecies[] LIGHT_FRONT = { FaeSpecies.SYLVAN, FaeSpecies.MEADOW, FaeSpecies.RIME, FaeSpecies.BRINE,
        FaeSpecies.PETAL, FaeSpecies.KINDLE, FaeSpecies.ARGENT, FaeSpecies.PRISM };
    static final FaeSpecies[] LIGHT_BACK = { FaeSpecies.CAIRN, FaeSpecies.EMBER, FaeSpecies.VERDANT, FaeSpecies.VITAL,
        FaeSpecies.LEY, FaeSpecies.ELDER, FaeSpecies.RUNE };
    static final FaeSpecies[] DARK = { FaeSpecies.GLOAMING, FaeSpecies.NOCTURNE, FaeSpecies.MIRE, FaeSpecies.GLINT,
        FaeSpecies.STAR, FaeSpecies.HEDGE, FaeSpecies.ECLIPSE };

    public static void add() {
        for (int v = 0; v < 2; v++) {
            String m = FairyLook.VARIANTS[v];
            DevClient.add(new Lineup("fairy-0" + (1 + v) + "-light-" + m + ".png", v, false));
            DevClient.add(new Lineup("fairy-0" + (3 + v) + "-dark-" + m + ".png", v, true));
        }
        for (int v = 0; v < 2; v++) DevClient
            .add(new OverSand("fairy-0" + (5 + v) + "-ember-" + FairyLook.VARIANTS[v] + ".png", v, FaeSpecies.EMBER));
        DevClient.add(new AtBower("fairy-07-bower-chibi.png", FairyLook.CHIBI, FaeSpecies.PETAL, 6000));
        DevClient.add(new AtBower("fairy-08-bower-slim.png", FairyLook.SLIM, FaeSpecies.PETAL, 6000));
        DevClient.add(new AtBower("fairy-09-bower-dark-chibi.png", FairyLook.CHIBI, FaeSpecies.NOCTURNE, 13400));
        DevClient.add(new AtBower("fairy-10-bower-dark-slim.png", FairyLook.SLIM, FaeSpecies.NOCTURNE, 13400));
        DevClient.add(new Wild("fairy-11-wild-chibi.png", FairyLook.CHIBI));
        DevClient.add(new Wild("fairy-12-wild-slim.png", FairyLook.SLIM));
        DevClient.add(new Compare("fairy-00-compare-day.png", 6000));
        DevClient.add(new Compare("fairy-00-compare-dusk.png", 13300));
        DevClient.add(new Turn("fairy-13-turn-chibi.png", FairyLook.CHIBI));
        DevClient.add(new Turn("fairy-14-turn-slim.png", FairyLook.SLIM));
        // fairy-04's sheet (6 Dec): every fairy on the slim model, each family at noon and at dusk
        DevClient.add(new Lineup("fairy-20-light-slim-noon.png", 1, false, 6000));
        DevClient.add(new Lineup("fairy-21-light-slim-dusk.png", 1, false, 13300));
        DevClient.add(new Lineup("fairy-22-dark-slim-noon.png", 1, true, 6000));
        DevClient.add(new Lineup("fairy-23-dark-slim-dusk.png", 1, true, 13300));
        DevClient.add(com.valier.magic.client.dev.DevShots.gui("fairy-30-icons.png", Icons::new, 2));
        DevClient.add(com.valier.magic.client.dev.DevShots.gui("fairy-31-icons-large.png", IconsLarge::new, 2));
        DevClient.add(new Menu("fairy-32-menu-pair.png", FaeContent.bower, true));
        DevClient.add(new Menu("fairy-33-menu-electric.png", FaeContent.bowerElectric, false));
        DevClient.add(new Menu("fairy-34-menu-empty.png", FaeContent.bower, false));
        DevClient.add(new Restore());
    }

    /** 1.10: a Bower's menu: an Heir and a Sprite of other species with magic, or a Bower with no power. */
    static final class Menu extends Base {

        final net.minecraft.block.Block block;
        final boolean fed;

        Menu(String file, net.minecraft.block.Block block, boolean fed) {
            super(file, FairyLook.SLIM);
            this.block = block;
            this.fed = fed;
        }

        @Override
        public boolean hideGui() {
            return false;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            clearMobs(w, x, y, z);
            w.setWorldTime(6000);
            w.setBlock(x, y, z, block, 2, 3);
            if ((fed || block != FaeContent.bower) && w.getTileEntity(x, y, z) instanceof TileFaeBower b) {
                b.setInventorySlotContents(TileFaeBower.QUEEN, ItemFae.make(ItemFae.HEIR, FaeSpecies.MEADOW.template(), true));
                b.setInventorySlotContents(TileFaeBower.MATE, ItemFae.make(ItemFae.SPRITE, FaeSpecies.SYLVAN.template(), true));
                if (fed) b.setInventorySlotContents(
                    TileFaeBower.FUEL,
                    new ItemStack(com.valier.magic.embers.Content.shardEmber, 16));
            }
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 2.0, z - 3.0, 0f, 18f);
            DevClient.mouse(mc, 4, 4);
            if (t == 40) for (Object o : net.minecraft.server.MinecraftServer.getServer()
                .getConfigurationManager().playerEntityList) ((EntityPlayerMP) o)
                    .openGui(com.valier.magic.ValierMagic.instance, com.valier.magic.fae.FaeGui.BOWER, ((EntityPlayerMP) o).worldObj, x, y, z);
            return t >= 300; // long enough for the bars to move
        }

        @Override
        public void after(Minecraft mc) {
            if (mc.currentScreen != null) mc.thePlayer.closeScreen();
        }
    }

    /** 1.10: every caste of every species as the inventory draws it, at the size of a slot. */
    static class Icons extends net.minecraft.client.gui.GuiScreen {

        private final net.minecraft.client.renderer.entity.RenderItem items = new net.minecraft.client.renderer.entity.RenderItem();

        float size() {
            return 1;
        }

        @Override
        public void drawScreen(int mx, int my, float pt) {
            drawRect(0, 0, width, height, 0xFFC6C6C6);
            java.util.List<net.minecraft.item.ItemStack> all = new java.util.ArrayList<>();
            com.valier.magic.fae.FaeContent.fae.getSubItems(com.valier.magic.fae.FaeContent.fae, null, all);
            net.minecraft.client.renderer.RenderHelper.enableGUIStandardItemLighting();
            org.lwjgl.opengl.GL11.glEnable(org.lwjgl.opengl.GL12.GL_RESCALE_NORMAL);
            org.lwjgl.opengl.GL11.glPushMatrix();
            org.lwjgl.opengl.GL11.glScalef(size(), size(), 1);
            int across = (int) (width / size() / 20);
            for (int i = 0; i < all.size(); i++) items.renderItemAndEffectIntoGUI(
                fontRendererObj,
                mc.getTextureManager(),
                all.get(i),
                3 + i % across * 20,
                3 + i / across * 20);
            org.lwjgl.opengl.GL11.glPopMatrix();
            net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
        }
    }

    static final class IconsLarge extends Icons {

        @Override
        float size() {
            return 2.6f;
        }
    }

    /** Takes the dev world's own mobs out of a scene (they wander into the pictures). */
    static void clearMobs(WorldServer w, int x, int y, int z) {
        for (Object o : w.getEntitiesWithinAABB(
            net.minecraft.entity.EntityLiving.class,
            AxisAlignedBB.getBoundingBox(x - 40, y - 8, z - 40, x + 40, y + 24, z + 40)))
            ((net.minecraft.entity.Entity) o).setDead();
    }

    /** A posed fairy: it stays where it is put, facing {@code yaw}. */
    static EntityWildFairy pose(WorldServer w, FaeSpecies s, int caste, double x, double y, double z, float yaw) {
        if (!cleared) {
            cleared = true;
            clearMobs(w, (int) x, (int) y, (int) z);
        }
        EntityWildFairy e = new EntityWildFairy(w, s.template(), caste, x, y, z);
        e.still = true;
        e.setLocationAndAngles(x, y, z, yaw, 0f);
        e.prevRotationYaw = yaw;
        w.spawnEntityInWorld(e);
        return e;
    }

    /** Set by each scene's build: the first pose clears the scene's mobs. */
    static boolean cleared;

    static int fairiesNear(Minecraft mc, int x, int y, int z, int r) {
        if (mc.theWorld == null) return 0;
        return mc.theWorld
            .getEntitiesWithinAABB(
                EntityWildFairy.class,
                AxisAlignedBB.getBoundingBox(x - r, y - 4, z - r, x + r, y + 8, z + r))
            .size();
    }

    /** A base for the shots: sets the model at t = 0 and waits for the fairies and enough frames. */
    abstract static class Base implements DevClient.Shot {

        final String file;
        final int variant;
        int framesAt = -1;

        Base(String file, int variant) {
            this.file = file;
            this.variant = variant;
        }

        @Override
        public String file() {
            return file;
        }

        boolean waitFor(Minecraft mc, int t, int x, int y, int z, int want, int r) {
            if (t == 0) {
                FairyLook.setVariant(FairyLook.VARIANTS[variant]);
                mc.gameSettings.fancyGraphics = true; // the round shadows
                framesAt = -1;
            }
            if (fairiesNear(mc, x, y, z, r) < want) {
                if (t == 200) DevClient.log("waiting for " + file + ": " + fairiesNear(mc, x, y, z, r) + "/" + want);
                return false;
            }
            if (framesAt < 0) framesAt = DevClient.frames;
            return t >= 50 && DevClient.frames - framesAt >= 20;
        }
    }

    /** The light family (15, two rows) at noon among flowers, or the dark family (7) at dusk among mushrooms. */
    static final class Lineup extends Base {

        final boolean dark;
        /** The world time, or -1 for the family's own (the light at noon, the dark at dusk). */
        final long time;

        Lineup(String file, int variant, boolean dark) {
            this(file, variant, dark, -1);
        }

        Lineup(String file, int variant, boolean dark, long time) {
            super(file, variant);
            this.dark = dark;
            this.time = time;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            cleared = false;
            w.setWorldTime(time >= 0 ? time : dark ? 13300 : 6000);
            for (int dx = -9; dx <= 9; dx++) for (int dz = -2; dz <= 6; dz++) {
                if ((dx * 7 + dz * 3) % 5 != 0) continue;
                w.setBlock(
                    x + dx,
                    y,
                    z + dz,
                    dark ? (dx % 2 == 0 ? Blocks.brown_mushroom : Blocks.red_mushroom)
                        : (dx % 2 == 0 ? Blocks.yellow_flower : Blocks.red_flower),
                    0,
                    3);
            }
            if (dark) {
                w.setBlock(x - 7, y, z + 1, Blocks.torch, 5, 3);
                w.setBlock(x + 7, y, z + 1, Blocks.torch, 5, 3);
                for (int i = 0; i < DARK.length; i++)
                    pose(w, DARK[i], ItemFae.HEIR, x + 0.5 + (3 - i) * 1.5, y + 0.45, z + 0.5, 180f);
            } else {
                for (int i = 0; i < LIGHT_BACK.length; i++)
                    pose(w, LIGHT_BACK[i], ItemFae.HEIR, x + 0.5 + (3 - i) * 1.55, y + 1.15, z + 2.2, 180f);
                for (int i = 0; i < LIGHT_FRONT.length; i++)
                    pose(w, LIGHT_FRONT[i], ItemFae.HEIR, x + 0.5 + (3.5 - i) * 1.55, y + 0.35, z + 0.5, 180f);
            }
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            if (dark) DevClient.camera(mc, x + 0.5, y + 1.5, z - 3.9, 0f, 8f);
            else DevClient.camera(mc, x + 0.5, y + 2.0, z - 4.5, 0f, 12f);
            return waitFor(mc, t, x, y, z, dark ? DARK.length : 15, 12);
        }
    }

    /** One fairy about a block over sand, its round shadow under it, close up (the second reference picture). */
    static final class OverSand extends Base {

        final FaeSpecies s;

        OverSand(String file, int variant, FaeSpecies s) {
            super(file, variant);
            this.s = s;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            cleared = false;
            w.setWorldTime(6000);
            for (int dx = -4; dx <= 4; dx++)
                for (int dz = -3; dz <= 5; dz++) w.setBlock(x + dx, y - 1, z + dz, Blocks.sand);
            pose(w, s, ItemFae.HEIR, x + 0.5, y + 1.0, z + 0.5, 180f);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 1.7, z - 1.75, 0f, 16f);
            return waitFor(mc, t, x, y, z, 1, 4);
        }
    }

    /** A working Bower (its Sovereign works anywhere), its fairies flying round it on this client alone. */
    static final class AtBower extends Base {

        final FaeSpecies s;
        final int time;

        AtBower(String file, int variant, FaeSpecies s, int time) {
            super(file, variant);
            this.s = s;
            this.time = time;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            clearMobs(w, x, y, z);
            w.setWorldTime(time);
            for (int dx = -2; dx <= 2; dx++) w.setBlock(x + dx, y, z + 3, Blocks.leaves, 0, 3);
            w.setBlock(x + 2, y, z, Blocks.leaves, 0, 3);
            w.setBlock(x - 3, y, z - 1, Blocks.red_flower, 0, 3);
            w.setBlock(x + 3, y, z - 2, Blocks.yellow_flower, 0, 3);
            w.setBlock(x, y, z, FaeContent.bower, 2, 3);
            TileEntity te = w.getTileEntity(x, y, z);
            if (te instanceof TileFaeBower b) {
                FaeGenome g = s.template();
                for (int[] c : new int[][] { g.a, g.b }) {
                    c[Trait.HAUNT.ordinal()] = Haunt.WANDERER.ordinal();
                    c[Trait.HOURS.ordinal()] = Trait.CEASELESS;
                    c[Trait.WEATHER.ordinal()] = Trait.HARDY;
                    c[Trait.FANCY.ordinal()] = Fancy.LEAVES.ordinal();
                }
                ItemStack q = ItemFae.sovereign(g, g, true);
                b.lastCycle = w.getTotalWorldTime();
                b.setInventorySlotContents(TileFaeBower.QUEEN, q);
                b.setInventorySlotContents(
                    TileFaeBower.FUEL,
                    new ItemStack(com.valier.magic.embers.Content.shardEmber, 16));
            }
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            if (t == 0) {
                FairyLook.setVariant(FairyLook.VARIANTS[variant]);
                framesAt = -1;
            }
            DevClient.camera(mc, x + 0.5, y + 2.0, z - 3.6, 0f, 18f);
            TileEntity te = mc.theWorld == null ? null : mc.theWorld.getTileEntity(x, y, z);
            if (!(te instanceof TileFaeBower b)) return false;
            if (b.clientSpecies < 0) {
                if (t < 160) return false;
                DevClient.log(file + ": the working update never came; drawing the Bower's fairies by hand");
                b.clientSpecies = s.index;
            }
            if (framesAt < 0) framesAt = DevClient.frames;
            return t >= 60 && DevClient.frames - framesAt >= 30;
        }
    }

    /** Wild fairies drifting and following, as the game has them (not posed), on plains at noon. */
    static final class Wild extends Base {

        Wild(String file, int variant) {
            super(file, variant);
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            clearMobs(w, x, y, z);
            w.setWorldTime(6000);
            for (int dx = -6; dx <= 6; dx++) for (int dz = 0; dz <= 8; dz++)
                if ((dx * 5 + dz * 3) % 4 == 0) w.setBlock(x + dx, y, z + dz, Blocks.tallgrass, 1, 3);
            FaeSpecies[] kinds = { FaeSpecies.MEADOW, FaeSpecies.SYLVAN, FaeSpecies.PETAL, FaeSpecies.KINDLE,
                FaeSpecies.BRINE };
            for (int i = 0; i < kinds.length; i++) WildFairies.spawn(
                w,
                kinds[i].template(),
                i == 0 ? ItemFae.HEIR : ItemFae.SPRITE,
                x + 0.5 + (i - 2) * 2.0,
                y + 1.0 + (i % 2) * 0.6,
                z + 3.5 + (i % 3));
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 2.2, z - 3.5, 0f, 12f);
            if (!waitFor(mc, t, x, y, z, 3, 14)) return false;
            return t >= 120;
        }
    }

    /**
     * Both models side by side, close up, for the user's choice: Ember and Kindle (light) and Hedge and Nocturne
     * (dark), each as the chibi (left of its pair) and the slim (right).
     */
    static final class Compare extends Base {

        final int time;
        static final FaeSpecies[] KINDS = { FaeSpecies.EMBER, FaeSpecies.KINDLE, FaeSpecies.HEDGE,
            FaeSpecies.NOCTURNE };

        Compare(String file, int time) {
            super(file, FairyLook.CHIBI);
            this.time = time;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            cleared = false;
            w.setWorldTime(time);
            for (int i = 0; i < KINDS.length; i++) for (int m = 0; m < 2; m++)
                pose(w, KINDS[i], ItemFae.HEIR, x + 0.5 + (2.9 - i * 2.0 - m * 0.95), y + 0.5, z + 0.5, 180f);
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 1.45, z - 3.3, 0f, 7f);
            if (mc.theWorld != null) for (Object o : mc.theWorld.getEntitiesWithinAABB(
                EntityWildFairy.class,
                AxisAlignedBB.getBoundingBox(x - 6, y - 2, z - 3, x + 7, y + 4, z + 4))) {
                    EntityWildFairy e = (EntityWildFairy) o;
                    double off = x + 0.5 + 2.9 - e.posX; // i * 2.0 + m * 0.95
                    double frac = off - Math.floor(off / 2.0) * 2.0;
                    e.modelOverride = frac > 0.5 && frac < 1.5 ? FairyLook.SLIM : FairyLook.CHIBI;
                }
            return waitFor(mc, t, x, y, z, 8, 7);
        }
    }

    /** A turnaround: Ember (light) and Hedge (dark) facing the camera, side-on, away and three-quarters away. */
    static final class Turn extends Base {

        Turn(String file, int variant) {
            super(file, variant);
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            cleared = false;
            w.setWorldTime(6000);
            float[] yaws = { 180f, 90f, 0f, 315f };
            for (int i = 0; i < 4; i++) {
                pose(w, FaeSpecies.EMBER, ItemFae.HEIR, x + 0.5 + (3.5 - i) * 1.4, y + 0.4, z + 0.5, yaws[i]);
                pose(w, FaeSpecies.HEDGE, ItemFae.HEIR, x + 0.5 - (i + 0.5) * 1.4, y + 0.4, z + 0.5, yaws[i]);
            }
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            DevClient.camera(mc, x + 0.5, y + 1.4, z - 4.4, 0f, 6f);
            return waitFor(mc, t, x, y, z, 8, 10);
        }
    }

    /** No picture: puts the model the player chose back. */
    static final class Restore implements DevClient.Shot {

        final String model = com.valier.magic.fae.FaeConfig.model;

        @Override
        public String file() {
            return "";
        }

        @Override
        public boolean needsScene() {
            return false;
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            FairyLook.setVariant(model);
            return true;
        }
    }
}
