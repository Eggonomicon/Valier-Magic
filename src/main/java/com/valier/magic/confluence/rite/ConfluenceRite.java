package com.valier.magic.confluence.rite;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import com.valier.magic.confluence.ConfluenceConfig;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.ICircle;
import com.valier.magic.confluence.IRite;
import com.valier.magic.confluence.RiteInfo;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.confluence.tile.TileConfluenceHatch;

/**
 * Base of Embers' Confluence rites ({@code confluence.<name>}). A Vigil or Binding is selected by its Rite Sigil on the
 * stone (kept) plus its foci on the plinths (any plinths; other items ignored, never taken). Costs follow the
 * equal-value
 * rule: a Vigil pays {@code vigilEmber x 4^(t-1)} ember a second times its factor, and a sixteenth of that in
 * starlight;
 * from EV it also pays a little Quintessence.
 */
public abstract class ConfluenceRite implements IRite {

    protected final String name;
    protected final int sigil;
    protected final RiteKind kind;
    protected final int tier, minRing;
    protected final double costFactor;
    protected final List<Object> foci;

    protected ConfluenceRite(String name, int sigil, RiteKind kind, int tier, int minRing, double costFactor,
        Object... foci) {
        this.name = name;
        this.sigil = sigil;
        this.kind = kind;
        this.tier = tier;
        this.minRing = minRing;
        this.costFactor = costFactor;
        this.foci = Arrays.asList(foci);
    }

    public String name() {
        return name;
    }

    public int sigil() {
        return sigil;
    }

    @Override
    public String id() {
        return "confluence." + name;
    }

    @Override
    public RiteKind kind() {
        return kind;
    }

    @Override
    public int tier() {
        return tier;
    }

    @Override
    public int minRing() {
        return minRing;
    }

    @Override
    public boolean keepsCentre() {
        return true; // the sigil only selects the rite
    }

    @Override
    public boolean takesFoci() {
        return false; // a sigil rite reads its foci and never takes them
    }

    public ItemStack sigilStack() {
        return new ItemStack(ConfluenceContent.sigil, 1, sigil);
    }

    @Override
    public boolean matches(ItemStack centre, List<ItemStack> on) {
        if (centre == null || centre.getItem() != ConfluenceContent.sigil || centre.getItemDamage() != sigil)
            return false;
        List<ItemStack> left = new ArrayList<>();
        for (ItemStack s : on) if (s != null) left.add(s);
        for (Object want : foci) {
            boolean found = false;
            for (int i = 0; i < left.size(); i++) if (TileConfluenceHatch.matches(want, left.get(i))) {
                left.remove(i);
                found = true;
                break;
            }
            if (!found) return false;
        }
        return true;
    }

    /** The first plinth item that matches {@code want}, or null. */
    protected static ItemStack focus(ICircle c, Object want) {
        for (ItemStack s : c.foci()) if (TileConfluenceHatch.matches(want, s)) return s;
        return null;
    }

    @Override
    public double ember(ICircle c) {
        return ConfluenceConfig.vigilEmber * Math.pow(4, tier - 1) * costFactor;
    }

    @Override
    public double starlight(ICircle c) {
        return ember(c) / 16;
    }

    @Override
    public int quintessence(ICircle c) {
        return tier >= 4 ? (int) Math.ceil(ConfluenceConfig.quintBase * Math.pow(2, tier - 1) / 600.0) : 0;
    }

    @Override
    public String blocked(ICircle c, EntityPlayer starter) {
        return null;
    }

    @Override
    public void begin(ICircle c) {}

    @Override
    public RiteInfo info() {
        return new RiteInfo(sigilStack(), foci, java.util.Collections.emptyList(), null, conditions());
    }

    /** Lang key of the conditions line, or null. */
    protected String conditions() {
        return null;
    }

    /** True if (x, z) is within {@code r} blocks (horizontally) of the stone. */
    protected static boolean within(ICircle c, double x, double z, int r) {
        double dx = x - (c.x() + 0.5), dz = z - (c.z() + 0.5);
        return dx * dx + dz * dz <= (double) r * r;
    }
}
