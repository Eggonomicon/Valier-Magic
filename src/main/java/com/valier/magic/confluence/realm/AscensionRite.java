package com.valier.magic.confluence.realm;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentTranslation;

import com.valier.magic.confluence.ICircle;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.confluence.alchemy.InfusionRites;
import com.valier.magic.confluence.rite.ConfluenceRite;
import com.valier.magic.confluence.tile.TileConfluenceHatch;

/**
 * The rite of Ascension (1.5, a UXV Working on a Grand Ring): the Sigil of Ascension on the stone, one of every
 * {@link Ascension#tokens token} on the plinths, and the player on the stone wearing UXV Confluence Plate, not yet
 * Ascendant. A minute later the tokens are spent and the player is Ascendant for good.
 */
public final class AscensionRite extends ConfluenceRite {

    public AscensionRite() {
        super("ascension", 17, RiteKind.WORKING, 13, 5, 1);
    }

    @Override
    public boolean matches(ItemStack centre, List<ItemStack> on) {
        if (!super.matches(centre, on)) return false; // the sigil
        List<ItemStack> left = new ArrayList<>();
        for (ItemStack s : on) if (s != null) left.add(s);
        for (Object want : Ascension.TOKENS) {
            boolean found = false;
            for (int i = 0; i < left.size(); i++) if (TileConfluenceHatch.matches(want, left.get(i))) {
                left.remove(i);
                found = true;
                break;
            }
            if (!found) return false;
        }
        return !Ascension.TOKENS.isEmpty();
    }

    @Override
    public String blocked(ICircle c, EntityPlayer starter) {
        EntityPlayer p = InfusionRites.standing(c);
        if (p == null) return "valiermagic.ascension.why.nobody";
        if (Ascension.isAscended(p)) return "valiermagic.ascension.why.already";
        if (!Ascension.ascendantArmour(p)) return "valiermagic.ascension.why.armour";
        return null;
    }

    @Override
    public double ember(ICircle c) {
        return 64_000_000;
    }

    @Override
    public double starlight(ICircle c) {
        return 4_000_000;
    }

    @Override
    public int quintessence(ICircle c) {
        return 256_000;
    }

    @Override
    public int ticks() {
        return 1200;
    }

    @Override
    public boolean takesFoci() {
        return true; // the tokens are spent
    }

    @Override
    public void finish(ICircle c) {
        EntityPlayer p = InfusionRites.standing(c);
        if (p == null || !Ascension.ascendantArmour(p) || !Ascension.ascend(p)) return;
        p.addChatMessage(new ChatComponentTranslation("valiermagic.ascension.done"));
        c.codex("confluence.ascension");
        com.valier.magic.codex.Codex.event(p, "confluence.ascension");
    }
}
