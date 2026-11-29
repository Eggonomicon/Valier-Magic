package com.valier.magic.sorcery.machine;

import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;

import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.sky.Constellation;
import com.valier.magic.sorcery.socket.ItemConstellationGem;

import cpw.mods.fml.common.eventhandler.Event;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * The Ritual Pedestal block. Right-click with a constellation gem: it is set on the pedestal (one at a time) and you
 * own the ritual. Right-click with an empty hand: take the gem back (sneaking: see what the ritual is doing).
 */
public class BlockRitualPedestal extends BlockContainer implements com.valier.magic.sorcery.machine.StarModel.Block {

    @Override
    public String starModel(int meta) {
        return "ritual_pedestal";
    }

    @Override
    public int getRenderType() {
        return com.valier.magic.sorcery.machine.StarModel.renderType();
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @SideOnly(Side.CLIENT)
    private IIcon top, side, bottom;

    public BlockRitualPedestal() {
        super(Material.rock);
        setHardness(2.5F);
        setResistance(20F);
        setStepSound(soundTypeStone);
        setHarvestLevel("pickaxe", 2);
        setLightLevel(0.4F);
        setBlockName("valiersorcery.ritual_pedestal");
        setCreativeTab(SorceryItems.TAB);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileRitualPedestal();
    }

    @Override
    public boolean onBlockActivated(World w, int x, int y, int z, EntityPlayer player, int s, float hx, float hy,
        float hz) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof TileRitualPedestal)) return false;
        if (w.isRemote) return true;
        TileRitualPedestal p = (TileRitualPedestal) te;
        ItemStack held = player.getHeldItem();
        if (held != null && held.getItem() instanceof ItemConstellationGem) {
            if (p.gem() != null) return true;
            p.setGem(held.splitStack(1), player);
            return true;
        }
        if (held != null) return false;
        if (player.isSneaking() || p.gem() == null) {
            Constellation c = p.constellation();
            player.addChatMessage(
                c == null ? new ChatComponentTranslation("valiersorcery.ritual.empty")
                    : new ChatComponentTranslation(
                        "valiersorcery.ritual.status",
                        new ChatComponentTranslation("valiersorcery.ritual." + c.name),
                        p.radius(),
                        (int) p.starlight.getStarlight(),
                        (int) p.ember.getEmber(),
                        new ChatComponentTranslation(
                            p.active ? "valiersorcery.ritual.active" : "valiersorcery.ritual.resting")));
            return true;
        }
        ItemStack g = p.gem();
        p.setGem(null, null);
        if (!player.inventory.addItemStackToInventory(g)) player.dropPlayerItemWithRandomChoice(g, false);
        return true;
    }

    @Override
    public void breakBlock(World w, int x, int y, int z, Block b, int meta) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (te instanceof TileRitualPedestal && ((TileRitualPedestal) te).gem() != null)
            w.spawnEntityInWorld(new EntityItem(w, x + 0.5, y + 0.5, z + 0.5, ((TileRitualPedestal) te).gem()));
        super.breakBlock(w, x, y, z, b, meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        top = reg.registerIcon("valiermagic:sorcery/ritual_pedestal_top");
        side = reg.registerIcon("valiermagic:sorcery/ritual_pedestal_side");
        bottom = reg.registerIcon("valiermagic:sorcery/ritual_pedestal_bottom");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int face, int meta) {
        return face == 1 ? top : face == 0 ? bottom : side;
    }

    /** The lucerna ritual: no hostile creature spawns where a working lucerna pedestal reaches. */
    public static final class Spawns {

        @SubscribeEvent
        public void check(LivingSpawnEvent.CheckSpawn e) {
            if (e.entityLiving instanceof IMob && !TileRitualPedestal.LUCERNA.isEmpty()
                && TileRitualPedestal.lucernaCovers(e.world, e.x, e.z)) e.setResult(Event.Result.DENY);
        }
    }
}
