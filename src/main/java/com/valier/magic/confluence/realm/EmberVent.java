package com.valier.magic.confluence.realm;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

import com.valier.magic.ValierMagic;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.tile.TileBase;
import com.valier.magic.energy.ember.EmberStorage;
import com.valier.magic.energy.ember.IEmberStorage;
import com.valier.magic.perf.MagicScheduler;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Ember vents (1.5): the realm's own ember, rising through the riverbed (and one on each warden's isle). A vent can't
 * be broken or moved; it refills {@link #PER_SECOND} ember a second up to {@link #CAPACITY}, and Ember Emitters set
 * against it draw from it, as from a Kindler. It sleeps whenever it is full.
 */
public final class EmberVent {

    private EmberVent() {}

    public static final double CAPACITY = 4000, PER_SECOND = 200;
    public static Block vent;

    static void register() {
        vent = Content.block(new BlockEmberVent("ember_vent"), null);
        vent.setCreativeTab(ConfluenceContent.TAB);
        GameRegistry.registerTileEntity(TileEmberVent.class, ValierMagic.MODID + ".ember_vent");
    }

    /** True where the riverbed has a vent: about one chunk in six, at its middle, never in a river. */
    public static boolean ventAt(int cx, int cz) {
        int x = (cx << 4) + 8, z = (cz << 4) + 8;
        if (Math.hypot(x, z) > RealmLayout.FLOOR_RADIUS - 8 || RealmLayout.river(x, z)) return false;
        return new Random(cx * 341873128712L + cz * 132897987541L + 77).nextInt(6) == 0;
    }

    public static final class TileEmberVent extends TileBase implements IEmberStorage {

        /** Self-tests: ember the vents have made. */
        public static double made;

        public TileEmberVent() {
            ember = new EmberStorage(CAPACITY);
        }

        @Override
        public String costPart() {
            return "Confluence Realm";
        }

        @Override
        protected int serverWork(long now) {
            if (getEmber() >= getEmberCapacity()) return MagicScheduler.SLEEP;
            made += addEmber(PER_SECOND, false);
            return 20;
        }

        @Override
        protected void onEmberChanged() {
            if (getEmber() < getEmberCapacity()) wake(); // drawn on: refill again
        }

        @Override
        public boolean acceptsEmberFrom(int side) {
            return false;
        }
    }

    public static final class BlockEmberVent extends BlockContainer {

        private IIcon top, side;

        BlockEmberVent(String name) {
            super(Material.rock);
            setBlockName("valiermagic." + name);
            setBlockUnbreakable();
            setResistance(6_000_000f);
            setLightLevel(0.9f);
            setStepSound(soundTypeStone);
        }

        @Override
        public TileEntity createNewTileEntity(World w, int meta) {
            return new TileEmberVent();
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void registerBlockIcons(IIconRegister reg) {
            top = reg.registerIcon("valiermagic:confluence/ember_vent_top");
            side = reg.registerIcon("valiermagic:confluence/ember_vent_side");
            blockIcon = side;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public IIcon getIcon(int s, int meta) {
            return s == 1 ? top : side;
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void randomDisplayTick(World w, int x, int y, int z, Random r) {
            w.spawnParticle(
                "flame",
                x + 0.3 + r.nextDouble() * 0.4,
                y + 1.05,
                z + 0.3 + r.nextDouble() * 0.4,
                0,
                0.05,
                0);
            if (r.nextInt(3) == 0) w.spawnParticle("lava", x + 0.5, y + 1.05, z + 0.5, 0, 0, 0);
        }
    }
}
