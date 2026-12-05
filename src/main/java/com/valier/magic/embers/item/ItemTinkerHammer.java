package com.valier.magic.embers.item;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.embers.tile.IEmberLinkSource;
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

    /**
     * The click's client half on a block this item works on (1.7.2): taken here, after its packet has gone to the
     * server (which does the work in onItemUseFirst), so no second use-item packet follows.
     */
    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer p, World w, int x, int y, int z, int side, float hx,
        float hy, float hz) {
        return w.isRemote && (w.getTileEntity(x, y, z) instanceof IEmberLinkSource
            || w.getTileEntity(x, y, z) instanceof IEmberPacketTarget);
    }

    @Override
    public boolean onItemUseFirst(ItemStack stack, EntityPlayer p, World w, int x, int y, int z, int side, float hx,
        float hy, float hz) {
        TileEntity te = w.getTileEntity(x, y, z);
        boolean source = te instanceof IEmberLinkSource, target = te instanceof IEmberPacketTarget;
        if (!source && !target) return false;
        if (w.isRemote) return false; // 1.7.2: true here ended the click before the server heard of it
        NBTTagCompound t = stack.getTagCompound() == null ? null
            : stack.getTagCompound()
                .getCompoundTag("Target");
        boolean have = t != null && t.hasKey("X")
            && !(t.getInteger("X") == x && t.getInteger("Y") == y && t.getInteger("Z") == z);
        // a relay is both: with a remembered target it is linked to it, unless sneaking (then it is remembered)
        if (target && (!source || !have || p.isSneaking())) {
            NBTTagCompound n = new NBTTagCompound();
            n.setInteger("X", x);
            n.setInteger("Y", y);
            n.setInteger("Z", z);
            n.setInteger("Dim", w.provider.dimensionId);
            stack.setTagInfo("Target", n);
            p.addChatComponentMessage(new ChatComponentTranslation("valiermagic.embers.hammer.remembered", x, y, z));
            w.playSoundEffect(x + 0.5, y + 0.5, z + 0.5, "random.anvil_land", 0.5f, 1.95f);
            return true;
        }
        IEmberLinkSource em = (IEmberLinkSource) te;
        if (!have) {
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
        if (!em.link(tx, ty, tz)) return true;
        com.valier.magic.codex.Codex.event(p, "embers.first.emitter_network");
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
