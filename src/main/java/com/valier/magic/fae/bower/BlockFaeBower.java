package com.valier.magic.fae.bower;

import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

import com.valier.magic.ValierMagic;
import com.valier.magic.fae.FaeGui;
import com.valier.magic.fae.genetics.FaeSpecies;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Fairy Bower's block: a woven home of living wood, its door facing the player who set it. Using it opens its menu;
 * breaking it gives back what it holds. Metadata is the door's facing (2-5). A working Bower sparkles in its
 * Sovereign's colour, on clients near it only ({@link #randomDisplayTick} runs only there), from one small update sent
 * when it starts or stops working.
 */
public class BlockFaeBower extends BlockContainer {

    @SideOnly(Side.CLIENT)
    IIcon side, top, bottom, front, frontActive;

    /** The house renderer's id, set by the client (0, a plain cube, on a server). */
    public static int renderId;

    /** {@link TileFaeBower#PLAIN}, {@link TileFaeBower#ARCANE} or {@link TileFaeBower#ELECTRIC}. */
    public final int kind;

    public BlockFaeBower() {
        this(TileFaeBower.PLAIN);
    }

    public BlockFaeBower(int kind) {
        super(kind == TileFaeBower.ELECTRIC ? Material.iron : Material.wood);
        this.kind = kind;
        setBlockName("valiermagic." + TileFaeBower.KINDS[kind]);
        setHardness(kind == TileFaeBower.ELECTRIC ? 3f : 2f);
        setResistance(kind == TileFaeBower.ELECTRIC ? 8f : 5f);
        setStepSound(kind == TileFaeBower.ELECTRIC ? soundTypeMetal : soundTypeWood);
        setHarvestLevel(kind == TileFaeBower.ELECTRIC ? "pickaxe" : "axe", 0);
        setLightOpacity(255); // the house is smaller than its block, which still stops light as it did
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public boolean isNormalCube(net.minecraft.world.IBlockAccess w, int x, int y, int z) {
        return true;
    }

    @Override
    public int getRenderType() {
        return renderId;
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        if (kind == TileFaeBower.ARCANE) return new TileFaeBowerArcane();
        if (kind == TileFaeBower.ELECTRIC) return new TileFaeBowerElectric();
        return new TileFaeBower();
    }

    @Override
    public void onBlockPlacedBy(World w, int x, int y, int z, EntityLivingBase e, ItemStack st) {
        int q = MathHelper.floor_double(e.rotationYaw * 4.0F / 360.0F + 0.5D) & 3;
        int[] facing = { 2, 5, 3, 4 }; // the door looks back at the player
        w.setBlockMetadataWithNotify(x, y, z, facing[q], 2);
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileFaeBower b && !w.isRemote) {
            if (e instanceof net.minecraft.entity.player.EntityPlayer p) b.setOwner(p.getGameProfile());
            b.placed();
        }
    }

    @Override
    public void onBlockAdded(World w, int x, int y, int z) {
        super.onBlockAdded(w, x, y, z);
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileFaeBower b && !w.isRemote) b.placed();
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        if (w.isRemote) return true;
        if (w.getTileEntity(x, y, z) instanceof TileFaeBower) p.openGui(ValierMagic.instance, FaeGui.BOWER, w, x, y, z);
        return true;
    }

    @Override
    public void onNeighborBlockChange(World w, int x, int y, int z, Block b) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileFaeBower t) t.lookAgain();
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileFaeBower t && !w.isRemote) {
            for (ItemStack pending : t.mirrorState().pending)
                w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 0.5, z + 0.5, pending));
            t.mirrorState().pending.clear();
            for (int i = 0; i < t.getSizeInventory(); i++) {
                ItemStack s = t.inv[i];
                if (s == null) continue;
                t.inv[i] = null;
                w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 0.5, z + 0.5, s));
            }
        }
        super.breakBlock(w, x, y, z, b, meta);
    }

    @Override
    public boolean hasComparatorInputOverride() {
        return true;
    }

    /** Comparators read the Sovereign's remaining life (15 at full, 0 empty). */
    @Override
    public int getComparatorInputOverride(World w, int x, int y, int z, int side) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileFaeBower t)) return 0;
        ItemStack current = t.getStackInSlot(TileFaeBower.QUEEN);
        if (com.valier.magic.fae.mirror.Mirror.available() && MirrorRun.sovereign(current)) {
            int full = Math.max(1, MirrorRun.health(current, true));
            return Math.max(1, Math.min(15, MirrorRun.health(current, false) * 15 / full));
        }
        if (t.sovereign() == null) return 0;
        ItemStack q = t.getStackInSlot(TileFaeBower.QUEEN);
        int max = Math.max(1, com.valier.magic.fae.item.ItemFae.maxLife(q));
        return Math.max(1, Math.min(15, t.life() * 15 / max));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        String p = "valiermagic:fairy/" + (kind == TileFaeBower.ARCANE ? "bower_arcane_"
            : kind == TileFaeBower.ELECTRIC ? "bower_electric_" : "bower_");
        side = reg.registerIcon(p + "side");
        top = reg.registerIcon(p + "top");
        bottom = reg.registerIcon(p + "bottom");
        front = reg.registerIcon(p + "front");
        frontActive = reg.registerIcon(p + "front_active");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int s, int meta) {
        if (s == 0) return bottom;
        if (s == 1) return top;
        int f = meta < 2 ? 3 : meta; // the item shows its door to the south
        return s == f ? front : side;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(net.minecraft.world.IBlockAccess w, int x, int y, int z, int s) {
        int meta = w.getBlockMetadata(x, y, z);
        if (s > 1 && s == (meta < 2 ? 3 : meta)) {
            TileEntity te = w.getTileEntity(x, y, z);
            if (te instanceof TileFaeBower t && t.clientSpecies >= 0) return frontActive;
        }
        return getIcon(s, meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World w, int x, int y, int z, Random r) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileFaeBower t) || t.clientSpecies < 0) return;
        int c = FaeSpecies.byIndex(t.clientSpecies).glowColor;
        float red = Math.max(0.01f, ((c >> 16) & 255) / 255f), green = ((c >> 8) & 255) / 255f, blue = (c & 255) / 255f;
        for (int i = 0; i < 2; i++) {
            double px = x + 0.5 + (r.nextDouble() - 0.5) * 1.6, py = y + 0.6 + r.nextDouble() * 0.9,
                pz = z + 0.5 + (r.nextDouble() - 0.5) * 1.6;
            w.spawnParticle("reddust", px, py, pz, red, green, blue);
        }
    }
}
