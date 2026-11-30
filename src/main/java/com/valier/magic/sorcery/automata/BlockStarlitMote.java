package com.valier.magic.sorcery.automata;

import java.util.ArrayList;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Starlit Mote (1.4): the light a Lamplighter spirit leaves in a dark spot. Invisible, light 15, no collision, no
 * selection box and no drop; anything may be placed over it (it is replaceable), and it doesn't tick. On the client a
 * faint star glints in it now and then, so players can tell where the light comes from.
 */
public class BlockStarlitMote extends Block {

    public BlockStarlitMote() {
        super(Material.circuits);
        setBlockName("valiermagic.starlit_mote");
        setBlockTextureName("valiermagic:sorcery/starlit_mote");
        setLightLevel(1.0F);
        setHardness(0.0F);
        setResistance(0.0F);
        setBlockBounds(0.4F, 0.4F, 0.4F, 0.6F, 0.6F, 0.6F);
        setStepSound(soundTypeCloth);
    }

    @Override
    public boolean isReplaceable(IBlockAccess w, int x, int y, int z) {
        return true;
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBoxFromPool(World w, int x, int y, int z) {
        return null;
    }

    @Override
    public MovingObjectPosition collisionRayTrace(World w, int x, int y, int z, Vec3 a, Vec3 b) {
        return null; // never targeted: clicks pass through to what is behind it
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
    public int getRenderType() {
        return -1;
    }

    @Override
    public boolean canCollideCheck(int meta, boolean liquid) {
        return false;
    }

    @Override
    public ArrayList<ItemStack> getDrops(World w, int x, int y, int z, int meta, int fortune) {
        return new ArrayList<>();
    }

    @Override
    public boolean canCreatureSpawn(EnumCreatureType type, IBlockAccess w, int x, int y, int z) {
        return false;
    }

    @Override
    public boolean canEntityDestroy(IBlockAccess w, int x, int y, int z, Entity e) {
        return true;
    }

    @Override
    public boolean isBlockSolid(IBlockAccess w, int x, int y, int z, int side) {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        blockIcon = r.registerIcon(getTextureName());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World w, int x, int y, int z, Random rnd) {
        if (rnd.nextInt(6) != 0) return;
        w.spawnParticle(
            "fireworksSpark",
            x + 0.3 + rnd.nextDouble() * 0.4,
            y + 0.3 + rnd.nextDouble() * 0.4,
            z + 0.3 + rnd.nextDouble() * 0.4,
            0,
            0.005,
            0);
    }
}
