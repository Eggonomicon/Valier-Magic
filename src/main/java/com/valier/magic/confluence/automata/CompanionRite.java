package com.valier.magic.confluence.automata;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;

import com.valier.magic.confluence.ConfluenceConfig;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.ICircle;
import com.valier.magic.confluence.IRite;
import com.valier.magic.confluence.RiteInfo;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.confluence.alchemy.AlchemyTiles;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.alchemy.InfusionRites;
import com.valier.magic.confluence.athanor.AthanorContent;

/**
 * The Companion Binding (1.4, a Working from MV on ring I): a Companion Bell on the stone; Anima, a star salt and an
 * ember salt on the plinths. The bell comes out bound to the teammate standing on the stone (else the circle's owner),
 * with that form and boon, at the circle's age. Rebinding a bound bell at a stronger circle raises its level and keeps
 * its owner.
 */
public final class CompanionRite implements IRite {

    @Override
    public String id() {
        return "confluence.companion";
    }

    @Override
    public RiteKind kind() {
        return RiteKind.WORKING;
    }

    @Override
    public int tier() {
        return 2;
    }

    @Override
    public int minRing() {
        return 1;
    }

    /** {star, ember} from the plinths (Anima and two salts, nothing else), or null. */
    static Aspect[] pick(List<ItemStack> foci) {
        Aspect star = null, ember = null;
        boolean anima = false;
        for (ItemStack s : foci) {
            if (s == null || s.getItem() == ConfluenceContent.wardFocus) continue;
            if (s.getItem() == AthanorContent.anima && !anima) {
                anima = true;
                continue;
            }
            Aspect a = AlchemyTiles.saltAspect(s);
            if (a == null) return null;
            if (a.art == Aspect.Art.STAR && star == null) star = a;
            else if (a.art == Aspect.Art.EMBER && ember == null) ember = a;
            else return null;
        }
        return anima && star != null && ember != null ? new Aspect[] { star, ember } : null;
    }

    @Override
    public boolean matches(ItemStack centre, List<ItemStack> foci) {
        return centre != null && centre.getItem() == Companions.bell && pick(foci) != null;
    }

    @Override
    public double ember(ICircle c) {
        return ConfluenceConfig.workEmber * 4;
    }

    @Override
    public double starlight(ICircle c) {
        return ember(c) / 16;
    }

    @Override
    public int quintessence(ICircle c) {
        return ConfluenceConfig.quintBase * 2;
    }

    @Override
    public int ticks() {
        return ConfluenceConfig.workTicks;
    }

    @Override
    public String blocked(ICircle c, EntityPlayer starter) {
        return null;
    }

    @Override
    public void begin(ICircle c) {
        NBTTagCompound d = c.riteData();
        d.setTag(
            "Bell",
            c.centre()
                .writeToNBT(new NBTTagCompound()));
        Aspect[] a = pick(c.foci());
        d.setString("Star", a[0].id);
        d.setString("Ember", a[1].id);
    }

    @Override
    public void finish(ICircle c) {
        NBTTagCompound d = c.riteData();
        ItemStack bell = ItemStack.loadItemStackFromNBT(d.getCompoundTag("Bell"));
        if (bell == null) return;
        EntityPlayer p = InfusionRites.standing(c);
        UUID owner = Companions.bound(bell) ? UUID.fromString(
            bell.getTagCompound()
                .getString(Companions.OWNER))
            : p != null ? p.getUniqueID() : c.owner();
        Companions
            .bind(bell, owner, Aspect.byId(d.getString("Star")), Aspect.byId(d.getString("Ember")), c.heartTier());
        if (!c.output(bell)) c.world()
            .spawnEntityInWorld(new EntityItem(c.world(), c.x() + 0.5, c.y() + 1.2, c.z() + 0.5, bell));
        c.codex("confluence.companion");
    }

    @Override
    public RiteInfo info() {
        List<Object> foci = new ArrayList<>();
        foci.add(new ItemStack(AthanorContent.anima));
        foci.add(new ItemStack(ConfluenceContent.aspectSalt, 1, Aspect.AEVITAS.ordinal()));
        foci.add(new ItemStack(ConfluenceContent.aspectSalt, 1, Aspect.IRON.ordinal()));
        return new RiteInfo(
            new ItemStack(Companions.bell),
            foci,
            Collections.emptyList(),
            null,
            "valiermagic.companion.info");
    }
}
