package com.valier.magic.fae.compat;

import java.util.List;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;

import com.valier.magic.fae.bower.TileFaeBower;
import com.valier.magic.fae.genetics.FaeGenome;
import com.valier.magic.fae.genetics.FaeSpecies;
import com.valier.magic.fae.item.ItemFae;

/**
 * What WAILA shows for a Fairy Bower: its Sovereign's species and life, and what stops it. The server adds plain fields
 * while a player looks ({@link #data}); the player's computer makes the lines ({@link #lines}). No WAILA classes here.
 */
public final class FaeWaila {

    public static final String TAG = "Fairy";

    private FaeWaila() {}

    public static NBTTagCompound data(TileEntity te) {
        if (!(te instanceof TileFaeBower b)) return null;
        NBTTagCompound s = new NBTTagCompound();
        FaeGenome g = b.sovereign();
        if (g == null) return s;
        s.setInteger("Sp", g.species().index);
        s.setInteger("Life", b.life());
        s.setInteger("Max", ItemFae.maxLife(b.getStackInSlot(TileFaeBower.QUEEN)));
        s.setInteger("Status", b.status);
        s.setInteger("Next", b.ticksToCycle() / 20);
        return s;
    }

    public static void lines(NBTTagCompound s, List<String> tip, boolean sneaking) {
        if (s == null) return;
        if (!s.hasKey("Sp")) {
            tip.add(EnumChatFormatting.GRAY + StatCollector.translateToLocal("valiermagic.fairy.lens.no_sovereign"));
            return;
        }
        tip.add(
            EnumChatFormatting.GRAY
                + StatCollector.translateToLocalFormatted(
                    "item.valiermagic.fairy.sovereign.name",
                    FaeSpecies.byIndex(s.getInteger("Sp"))
                        .localName())
                + ": "
                + StatCollector.translateToLocalFormatted(
                    "valiermagic.fairy.tip.life",
                    s.getInteger("Life"),
                    s.getInteger("Max")));
        int st = s.getInteger("Status");
        if ((st & TileFaeBower.STOPS) == 0) tip.add(
            EnumChatFormatting.DARK_GREEN
                + StatCollector.translateToLocalFormatted("valiermagic.fairy.waila.working", s.getInteger("Next")));
        for (int i = 0; i < TileFaeBower.STATUS_KEYS.length; i++) if ((st & (1 << i)) != 0) tip.add(
            EnumChatFormatting.YELLOW
                + StatCollector.translateToLocal("valiermagic.fairy.status." + TileFaeBower.STATUS_KEYS[i]));
    }
}
