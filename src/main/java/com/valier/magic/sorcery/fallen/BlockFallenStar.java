package com.valier.magic.sorcery.fallen;

import java.util.ArrayList;
import java.util.Random;

import net.minecraft.block.Block;
import net.minecraft.block.ITileEntityProvider;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.DamageSource;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;

import com.valier.magic.codex.Codex;
import com.valier.magic.confluence.gear.ConfluenceForces;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * A fallen star (1.5): a glowing stone that set down without breaking anything and fades after ten minutes. It can't be
 * mined. A player with Fire Resistance (a Fornax elixir), or anyone once a Quench cast has cooled it, takes it with a
 * right-click: 2 to 4 Starfall Cinder. Bare-handed it burns the one who touches it (only them).
 */
public class BlockFallenStar extends Block implements ITileEntityProvider {

    public BlockFallenStar() {
        super(Material.rock);
        setBlockName("valiermagic.fallen_star");
        setBlockTextureName("valiermagic:sorcery/fallen_star");
        setLightLevel(1.0F);
        setBlockUnbreakable();
        setResistance(6_000_000F);
        setBlockBounds(0.2F, 0F, 0.2F, 0.8F, 0.6F, 0.8F);
        setStepSound(soundTypeGlass);
    }

    @Override
    public TileEntity createNewTileEntity(World w, int meta) {
        return new TileFallenStar();
    }

    @Override
    public boolean hasTileEntity(int meta) {
        return true;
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
    public ArrayList<ItemStack> getDrops(World w, int x, int y, int z, int meta, int fortune) {
        return new ArrayList<>(); // only taken by hand, never dropped
    }

    @Override
    public boolean canEntityDestroy(IBlockAccess w, int x, int y, int z, Entity e) {
        return false; // withers and dragons leave it
    }

    /** Whether this player may take it now: Fire Resistance, or it was cooled by a Quench cast. */
    public static boolean safeFor(World w, int x, int y, int z, EntityPlayer p) {
        if (p.isPotionActive(Potion.fireResistance)) return true;
        return w.getTileEntity(x, y, z) instanceof TileFallenStar t && t.cooled;
    }

    /** A Quench cast reached it: it cools (Embers' Quench Force calls this through the quench hook). */
    public static boolean quench(World w, int x, int y, int z) {
        if (w.getBlock(x, y, z) != FallenStars.block || !(w.getTileEntity(x, y, z) instanceof TileFallenStar t))
            return false;
        t.cooled = true;
        t.markDirty();
        w.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.fizz", 1.0F, 0.8F);
        return true;
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer p, int side, float hx, float hy,
        float hz) {
        if (w.isRemote) return true;
        if (!ConfluenceForces.mayChange(p, x, y, z)) return true; // in someone's claim: theirs to take
        if (!safeFor(w, x, y, z, p)) {
            p.setFire(3);
            p.attackEntityFrom(DamageSource.inFire, 2);
            p.addChatMessage(new ChatComponentTranslation("valiersorcery.fallen_star.hot"));
            return true;
        }
        int n = 2 + w.rand.nextInt(3);
        ItemStack c = new ItemStack(FallenStars.cinder, n);
        if (!p.inventory.addItemStackToInventory(c)) p.dropPlayerItemWithRandomChoice(c, false);
        w.setBlockToAir(x, y, z);
        w.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.orb", 1.0F, 0.6F);
        FallenStars.taken++;
        Codex.event(p, "sorcery.fallen_star.taken");
        Codex.made(p, new ItemStack(FallenStars.cinder));
        return true;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister r) {
        blockIcon = r.registerIcon(getTextureName());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World w, int x, int y, int z, Random rnd) {
        for (int i = 0; i < 2; i++) w.spawnParticle(
            i == 0 ? "fireworksSpark" : "flame",
            x + 0.3 + rnd.nextDouble() * 0.4,
            y + 0.4 + rnd.nextDouble() * 0.3,
            z + 0.3 + rnd.nextDouble() * 0.4,
            (rnd.nextDouble() - 0.5) * 0.05,
            0.04,
            (rnd.nextDouble() - 0.5) * 0.05);
    }
}
