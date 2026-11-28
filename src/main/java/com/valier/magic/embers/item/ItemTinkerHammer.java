package com.valier.magic.embers.item;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.embers.tile.TileEmitter;
import com.valier.magic.energy.ember.IEmberPacketTarget;

/**
 * Tinker's Hammer: links emitters to receptors as in Embers 1.12. Right-click a receptor to remember it, then
 * right-click
 * an emitter (within 32 blocks, same dimension) to aim it there.
 */
public class ItemTinkerHammer extends ItemSimple {

    public ItemTinkerHammer() {
        super("tinker_hammer");
        setMaxStackSize(1);
        setFull3D();
    }

    @Override
    public boolean onItemUseFirst(ItemStack stack, EntityPlayer p, World w, int x, int y, int z, int side, float hx,
        float hy, float hz) {
        TileEntity te = w.getTileEntity(x, y, z);
        if (!(te instanceof IEmberPacketTarget) && !(te instanceof TileEmitter)) return false;
        if (w.isRemote) return true;
        if (te instanceof IEmberPacketTarget) {
            NBTTagCompound t = new NBTTagCompound();
            t.setInteger("X", x);
            t.setInteger("Y", y);
            t.setInteger("Z", z);
            t.setInteger("Dim", w.provider.dimensionId);
            stack.setTagInfo("Target", t);
            p.addChatComponentMessage(new ChatComponentTranslation("valiermagic.embers.hammer.remembered", x, y, z));
            w.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.anvil_land", 0.5f, 1.95f);
            return true;
        }
        TileEmitter em = (TileEmitter) te;
        NBTTagCompound t = stack.getTagCompound() == null ? null
            : stack.getTagCompound()
                .getCompoundTag("Target");
        if (t == null || !t.hasKey("X")) {
            p.addChatComponentMessage(new ChatComponentTranslation("valiermagic.embers.hammer.none"));
            return true;
        }
        int tx = t.getInteger("X"), ty = t.getInteger("Y"), tz = t.getInteger("Z");
        double d2 = (tx - x) * (double) (tx - x) + (ty - y) * (double) (ty - y) + (tz - z) * (double) (tz - z);
        if (t.getInteger("Dim") != w.provider.dimensionId || d2 > TileEmitter.MAX_LINK * TileEmitter.MAX_LINK) {
            p.addChatComponentMessage(
                new ChatComponentTranslation("valiermagic.embers.hammer.toofar", TileEmitter.MAX_LINK));
            return true;
        }
        em.setTarget(tx, ty, tz);
        p.addChatComponentMessage(new ChatComponentTranslation("valiermagic.embers.hammer.linked", tx, ty, tz));
        w.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.anvil_land", 0.5f, 0.95f);
        return true;
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addInformation(ItemStack stack, EntityPlayer p, List lines, boolean adv) {
        lines.add(StatCollector.translateToLocal("valiermagic.embers.hammer.tip"));
        NBTTagCompound t = stack.getTagCompound() == null ? null
            : stack.getTagCompound()
                .getCompoundTag("Target");
        if (t != null && t.hasKey("X")) lines.add(
            StatCollector.translateToLocalFormatted(
                "valiermagic.embers.hammer.tip.target",
                t.getInteger("X"),
                t.getInteger("Y"),
                t.getInteger("Z")));
    }
}
