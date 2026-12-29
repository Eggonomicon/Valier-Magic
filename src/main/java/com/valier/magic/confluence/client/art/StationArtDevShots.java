package com.valier.magic.confluence.client.art;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.world.WorldServer;

import com.valier.magic.client.dev.DevClient;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.RingShape;
import com.valier.magic.confluence.alchemy.AlchemyContent;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.athanor.AthanorShape;
import com.valier.magic.confluence.automata.AutomataContent;
import com.valier.magic.confluence.automata.AutomatonBlocks;
import com.valier.magic.confluence.engine.Engine;
import com.valier.magic.confluence.realm.RealmBlocks;
import com.valier.magic.forgecraft.ForgeContent;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.athanor.SorceryAthanor;
import com.valier.magic.sorcery.confluence.SorceryConfluence;
import com.valier.magic.sorcery.realm.EngineStar;
import com.valier.magic.sorcery.realm.RealmSky;

/**
 * Screenshots of the Starlight, Confluence, Automata and Forgecraft art ({@code -PvalierShots=art-}): every single
 * block idle and working, the finished multiblocks and one unfinished, and the items.
 */
public final class StationArtDevShots {

    private StationArtDevShots() {}

    private static final class B {

        final Block block;
        final int meta;

        B(Block block, int meta) {
            this.block = block;
            this.meta = meta;
        }
    }

    private static void add(List<B> l, Block b, int... metas) {
        if (b == null) {
            DevClient.log("station art shots: no block at place " + l.size());
            return;
        }
        if (metas.length == 0) l.add(new B(b, 0));
        else for (int m : metas) l.add(new B(b, m));
    }

    private static int[] upTo(int n) {
        int[] a = new int[n];
        for (int i = 0; i < n; i++) a[i] = i;
        return a;
    }

    private static List<B> altars() {
        List<B> l = new ArrayList<>();
        add(l, SorceryBlocks.luminousTable);
        add(l, SorceryBlocks.starlightAltar);
        add(l, SorceryBlocks.celestialAltar);
        add(l, SorceryBlocks.lens, 0, 1);
        add(l, RealmSky.lens);
        add(l, SorceryBlocks.lightwell);
        add(l, SorceryBlocks.attunementAltar, 0, 1);
        add(l, SorceryBlocks.ritualPedestal);
        add(l, SorceryBlocks.starlightNode, 0, 1, 2);
        add(l, SorceryBlocks.luvMachine, 0, 1);
        add(l, SorceryBlocks.astralGateway, 0, 1);
        add(l, SorceryBlocks.endgame, 0, 1, 2);
        add(l, SorceryAthanor.lensHatch);
        add(l, SorceryAthanor.retort);
        add(l, EngineStar.regulator);
        add(l, SorceryConfluence.starInlay, 0, 1);
        return l;
    }

    private static List<B> generators() {
        List<B> l = new ArrayList<>();
        add(l, SorceryBlocks.starlightGenerator, upTo(13));
        return l;
    }

    private static List<B> stations() {
        List<B> l = new ArrayList<>();
        add(l, AlchemyContent.vessel);
        add(l, AlchemyContent.censer);
        add(l, AutomatonBlocks.bench);
        add(l, AutomatonBlocks.dock);
        add(l, AutomataContent.lantern, upTo(8));
        add(l, AutomatonBlocks.marker, 0, 1, 2);
        add(l, AthanorContent.controller, 2);
        add(l, ForgeContent.forgeController, 2);
        add(l, ConfluenceContent.stone);
        add(l, Engine.controller);
        add(l, AthanorContent.casing);
        add(l, ForgeContent.forgeCasing);
        add(l, RealmBlocks.stone, RealmBlocks.CASING);
        add(l, RealmBlocks.stone, RealmBlocks.BRICK);
        return l;
    }

    private static List<B> parts() {
        List<B> l = new ArrayList<>();
        add(l, AthanorContent.coil, upTo(13));
        add(l, AthanorContent.hatch, upTo(6));
        add(l, ConfluenceContent.hatch);
        add(l, ForgeContent.forgeCore, upTo(5));
        add(l, ConfluenceContent.plinth);
        add(l, ConfluenceContent.emberInlay, 0, 1);
        add(l, ConfluenceContent.joint, upTo(4));
        return l;
    }

    public static void add() {
        DevClient.add(new Grid("art-altars-idle.png", StationArtDevShots::altars, 7, -1));
        DevClient.add(new Grid("art-altars-working.png", StationArtDevShots::altars, 7, 1));
        DevClient.add(new Grid("art-altars-boost.png", StationArtDevShots::altars, 7, 3));
        DevClient.add(new Grid("art-generators-idle.png", StationArtDevShots::generators, 5, -1));
        DevClient.add(new Grid("art-generators-working.png", StationArtDevShots::generators, 5, 3));
        DevClient.add(new Grid("art-stations-idle.png", StationArtDevShots::stations, 6, -1));
        DevClient.add(new Grid("art-stations-working.png", StationArtDevShots::stations, 6, 3));
        DevClient.add(new Grid("art-parts.png", StationArtDevShots::parts, 8, -1));
        DevClient.add(new Items("art-items-1.png", StationArtDevShots::altars, StationArtDevShots::generators));
        DevClient.add(new Items("art-items-2.png", StationArtDevShots::stations, StationArtDevShots::parts));
        for (int f : new int[] { 2, 5 }) {
            DevClient.add(new Athanor("art-athanor-formed-" + f + ".png", f, false, true, -1, 9));
            DevClient.add(new Forge("art-forge-formed-" + f + ".png", f, true, -1));
        }
        DevClient.add(new Athanor("art-athanor-working.png", 2, false, true, 3, 9));
        DevClient.add(new Athanor("art-athanor-unformed.png", 2, false, false, -1, 9));
        DevClient.add(new Athanor("art-grand-athanor-formed-2.png", 2, true, true, -1, 12));
        DevClient.add(new Athanor("art-grand-athanor-working-4.png", 4, true, true, 3, 12));
        DevClient.add(new Athanor("art-grand-athanor-unformed.png", 2, true, false, -1, 12));
        DevClient.add(new Forge("art-forge-working.png", 2, true, 3));
        DevClient.add(new Forge("art-forge-unformed.png", 2, false, -1));
        for (int r = 1; r <= 5; r++) DevClient.add(new Circle("art-circle-" + r + "-formed.png", r, true, -1));
        DevClient.add(new Circle("art-circle-2-working.png", 2, true, 3));
        DevClient.add(new Circle("art-circle-2-unformed.png", 2, false, -1));
        DevClient.add(new EngineScene("art-engine-formed.png", true, -1));
        DevClient.add(new EngineScene("art-engine-working.png", true, 3));
        DevClient.add(new EngineScene("art-engine-unformed.png", false, -1));
        DevClient.add(new Altar("art-altar-formed.png", true, -1));
        DevClient.add(new Altar("art-altar-working.png", true, 3));
        DevClient.add(new Altar("art-altar-unformed.png", false, -1));
    }

    private static void place(WorldServer w, EntityPlayerMP p, int x, int y, int z, Block b, int meta) {
        w.setBlock(x, y, z, b, meta, 3);
        b.onBlockPlacedBy(w, x, y, z, p, new ItemStack(b, 1, meta));
        w.setBlockMetadataWithNotify(x, y, z, meta, 3);
    }

    /** A scene seen from the north (the models' front), a little to one side and above. */
    private abstract static class Scene implements DevClient.Shot {

        final String file;
        final int force;
        double dist = 8, up = 0.5, shiftZ = 0;
        float yaw = -20, pitch = 30;
        int wait = 70, frames;

        Scene(String file, int force) {
            this.file = file;
            this.force = force;
        }

        @Override
        public String file() {
            return file;
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            StationArtTESR.forced = force;
            if (t == 1) for (Object e : mc.theWorld.loadedEntityList.toArray())
                if (e instanceof net.minecraft.entity.monster.EntitySlime slime) slime.setDead();
            double ry = Math.toRadians(yaw), rp = Math.toRadians(pitch);
            double fx = -Math.sin(ry) * Math.cos(rp), fy = -Math.sin(rp), fz = Math.cos(ry) * Math.cos(rp);
            DevClient.camera(mc, x + 0.5 - fx * dist, y + up - fy * dist, z + shiftZ + 0.5 - fz * dist, yaw, pitch);
            if (t == 0) frames = DevClient.frames;
            return t >= wait && DevClient.frames - frames >= 30;
        }

        @Override
        public void after(Minecraft mc) {
            StationArtTESR.forced = -1;
        }
    }

    private static final class Grid extends Scene {

        /** Asked when the scene is built: the blocks are not all registered when the shots are added. */
        final Supplier<List<B>> list;
        final int cols;

        Grid(String file, Supplier<List<B>> list, int cols, int force) {
            super(file, force);
            this.list = list;
            this.cols = cols;
            pitch = 40;
            yaw = -12;
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            int rows = (list.get()
                .size() + cols - 1) / cols;
            dist = Math.max(cols * 1.05, rows * 1.8) + 0.5;
            shiftZ = rows - 1.5;
            return super.client(mc, t, x, y, z);
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(6000);
            List<B> blocks = list.get();
            for (int i = 0; i < blocks.size(); i++) {
                // row 0 nearest the camera (north), left to right as seen
                int bx = x + (cols / 2) * 2 - (i % cols) * 2, bz = z + (i / cols) * 2;
                B b = blocks.get(i);
                if (b.block == SorceryConfluence.starInlay || b.block == ConfluenceContent.emberInlay
                    || b.block == ConfluenceContent.joint) w.setBlock(bx, y - 1, bz, Blocks.stone);
                place(w, p, bx, y, bz, b.block, b.meta);
            }
        }
    }

    private static final class Items extends Scene {

        final List<B> all = new ArrayList<>();

        final Supplier<List<B>> first, second;

        Items(String file, Supplier<List<B>> a, Supplier<List<B>> b) {
            super(file, -1);
            first = a;
            second = b;
            wait = 40;
        }

        @Override
        public boolean hideGui() {
            return false;
        }

        @Override
        public boolean needsScene() {
            return false;
        }

        @Override
        public boolean client(Minecraft mc, int t, int x, int y, int z) {
            if (t == 0) {
                all.clear();
                all.addAll(first.get());
                all.addAll(second.get());
                frames = DevClient.frames;
                mc.displayGuiScreen(new net.minecraft.client.gui.GuiScreen() {

                    @Override
                    public void drawScreen(int mx, int my, float partial) {
                        drawRect(0, 0, width, height, 0xFF8B8B8B);
                        int cols = 10;
                        for (int i = 0; i < all.size(); i++) {
                            org.lwjgl.opengl.GL11.glPushMatrix();
                            org.lwjgl.opengl.GL11.glTranslatef(10 + (i % cols) * 40, 8 + (i / cols) * 38, 0);
                            org.lwjgl.opengl.GL11.glScalef(2, 2, 2);
                            net.minecraft.client.renderer.RenderHelper.enableGUIStandardItemLighting();
                            net.minecraft.client.renderer.entity.RenderItem.getInstance()
                                .renderItemAndEffectIntoGUI(
                                    mc.fontRenderer,
                                    mc.getTextureManager(),
                                    new ItemStack(all.get(i).block, 1, all.get(i).meta),
                                    0,
                                    0);
                            net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
                            org.lwjgl.opengl.GL11.glPopMatrix();
                        }
                    }
                });
            }
            return t >= 10 && DevClient.frames - frames >= 10;
        }
    }

    private static final class Athanor extends Scene {

        final int facing;
        final boolean grand, whole;

        Athanor(String file, int facing, boolean grand, boolean whole, int force, double dist) {
            super(file, force);
            this.facing = facing;
            this.grand = grand;
            this.whole = whole;
            this.dist = dist;
            up = grand ? 2 : 1;
            shiftZ = grand ? 2 : 1;
            yaw = facing == 2 ? -28 : facing == 5 ? 62 : -118;
            if (facing == 5) shiftZ = 0;
            if (facing == 4) shiftZ = 0;
            pitch = 28;
            wait = 100;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(6000);
            place(w, p, x, y, z, AthanorContent.controller, facing);
            int n = 0, hatch = 0;
            for (AthanorShape.Cell c : AthanorShape.cells(grand)) {
                int[] o = AthanorShape.offset(c, facing);
                Block b = c.part == AthanorShape.Part.COIL ? AthanorContent.coil
                    : c.part == AthanorShape.Part.CASING ? AthanorContent.casing : null;
                if (b == null) continue;
                int meta = b == AthanorContent.coil ? 6 : 0;
                if (c.part == AthanorShape.Part.CASING && c.b == 0 && c.u == 0) { // hatches beside the controller
                    b = AthanorContent.hatch;
                    meta = hatch++ % 6;
                } else if (c.part == AthanorShape.Part.CASING && c.u > 0 && c.b == 0 && c.r == 0) {
                    b = SorceryAthanor.lensHatch;
                }
                if (!whole && n++ == 5) continue;
                w.setBlock(x + o[0], y + o[1], z + o[2], b, meta, 3);
            }
        }
    }

    private static final class Forge extends Scene {

        final int facing;
        final boolean whole;

        Forge(String file, int facing, boolean whole, int force) {
            super(file, force);
            this.facing = facing;
            this.whole = whole;
            dist = 8;
            up = 1;
            shiftZ = facing == 2 ? 1 : 0;
            yaw = facing == 2 ? -28 : 62;
            pitch = 28;
            wait = 100;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(6000);
            place(w, p, x, y, z, ForgeContent.forgeController, facing);
            int hatch = 0, n = 0;
            for (AthanorShape.Cell c : AthanorShape.cells(false)) {
                int[] o = AthanorShape.offset(c, facing);
                Block b = c.part == AthanorShape.Part.AIR ? ForgeContent.forgeCore : ForgeContent.forgeCasing;
                int meta = c.part == AthanorShape.Part.AIR ? 2 : 0;
                if (c.u == 0 && c.b == 0) {
                    b = AthanorContent.hatch;
                    meta = hatch++ == 0 ? 0 : 1;
                }
                if (!whole && n++ == 8) continue;
                w.setBlock(x + o[0], y + o[1], z + o[2], b, meta, 3);
            }
        }
    }

    private static final class Circle extends Scene {

        final int ring;
        final boolean whole;

        Circle(String file, int ring, boolean whole, int force) {
            super(file, force);
            this.ring = ring;
            this.whole = whole;
            dist = 4 + RingShape.RADIUS[ring] * 2.0;
            up = 0;
            yaw = -15;
            pitch = 45;
            wait = 100;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(6000);
            place(w, p, x, y, z, ConfluenceContent.stone, 0);
            int n = 0;
            for (RingShape.Cell c : RingShape.upTo(ring)) {
                if (!whole && n++ == 3) continue;
                int bx = x + c.dx, bz = z + c.dz;
                switch (c.kind) {
                    case EMBER -> w.setBlock(bx, y, bz, ConfluenceContent.emberInlay, c.grade() - 1, 3);
                    case STAR -> w.setBlock(bx, y, bz, SorceryConfluence.starInlay, c.grade() - 1, 3);
                    case PLINTH -> {
                        w.setBlock(bx, y, bz, ConfluenceContent.plinth, 0, 3);
                        if (c.index % 2 == 0 && w.getTileEntity(bx, y, bz) instanceof
                            com.valier.magic.confluence.tile.TilePlinth pl)
                            pl.setItem(new ItemStack(net.minecraft.init.Items.diamond));
                    }
                    default -> w.setBlock(bx, y, bz, ConfluenceContent.joint, c.jointMeta(), 3);
                }
            }
            if (w.getTileEntity(x, y, z) instanceof com.valier.magic.confluence.tile.TileConfluenceStone s) {
                s.setCentre(new ItemStack(net.minecraft.init.Items.emerald));
                s.ringChanged();
                s.wake();
            }
        }
    }

    private static final class EngineScene extends Scene {

        final boolean whole;

        EngineScene(String file, boolean whole, int force) {
            super(file, force);
            this.whole = whole;
            dist = 8;
            up = 1;
            yaw = -28;
            pitch = 28;
            wait = 180;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(6000);
            int n = 0;
            for (int dx = -1; dx <= 1; dx++) for (int dy = 0; dy <= 2; dy++) for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0 && dy >= 1) continue;
                if (!whole && n++ == 4) continue;
                w.setBlock(x + dx, y + dy, z + dz, RealmBlocks.stone, RealmBlocks.CASING, 3);
            }
            place(w, p, x, y + 2, z, Engine.controller, 0);
        }
    }

    private static final class Altar extends Scene {

        final boolean whole;

        Altar(String file, boolean whole, int force) {
            super(file, force);
            this.whole = whole;
            dist = 9;
            up = 1;
            yaw = -28;
            pitch = 26;
            wait = 180;
        }

        @Override
        public void build(WorldServer w, EntityPlayerMP p, int x, int y, int z) {
            w.setWorldTime(6000);
            Block cap = Blocks.air;
            int capMeta = 0;
            for (ItemStack s : net.minecraftforge.oredict.OreDictionary.getOres("blockStarmetal")) {
                cap = Block.getBlockFromItem(s.getItem());
                capMeta = s.getItemDamage();
                break;
            }
            DevClient.log("starmetal cap " + Block.blockRegistry.getNameForObject(cap) + " " + capMeta);
            for (int dx = -2; dx <= 2; dx += 4) for (int dz = -2; dz <= 2; dz += 4) {
                for (int dy = 0; dy < 2; dy++) w.setBlock(
                    x + dx,
                    y + dy,
                    z + dz,
                    SorceryBlocks.marble,
                    SorceryBlocks.marble.meta("pillar"),
                    3);
                if (whole || dx < 0) w.setBlock(x + dx, y + 2, z + dz, cap, capMeta, 3);
            }
            place(w, p, x, y, z, SorceryBlocks.celestialAltar, 0);
        }
    }
}
