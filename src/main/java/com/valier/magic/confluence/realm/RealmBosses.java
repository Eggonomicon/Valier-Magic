package com.valier.magic.confluence.realm;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.Teams;
import com.valier.magic.sorcery.confluence.boss.ConfluenceBosses;
import com.valier.magic.sorcery.confluence.boss.EntityConfluenceBoss;

/**
 * Calling the realm's bosses at their altars (1.5) through Sorcery's boss framework: the wardens on the outer isles,
 * the Gyre on the Heart isle (once the team has opened the Heart Lock). A call costs a Quintessence cluster. Until a
 * boss is registered the altar says so and takes nothing.
 */
public final class RealmBosses {

    private RealmBosses() {}

    /** Self-tests: realm bosses called. */
    public static long called;

    /**
     * Calls boss {@code id} at the altar; null if it came (the cluster is spent), else the lang key or text why not.
     */
    public static String call(World w, int x, int y, int z, String id, EntityPlayer p, ItemStack held) {
        if (ConfluenceBosses.def(id) == null) return "valiermagic.realm.altar.waiting";
        if (held == null || held.getItem() != Item.getItemFromBlock(ConfluenceContent.cluster))
            return "valiermagic.realm.altar.how";
        String team = Teams.of(p.getUniqueID());
        if ("the_gyre".equals(id) && !RealmAltars.get()
            .unlocked(team)) return "valiermagic.realm.sealed";
        if (ConfluenceBosses.aliveAt(w, x, y, z) != null) return "valiermagic.realm.altar.busy";
        String why = ConfluenceBosses.blocked(w, x, y, z, id, team);
        if (why != null) return why;
        List<EntityConfluenceBoss> bs = ConfluenceBosses
            .summon(w, x, y, z, id, team, p.getUniqueID(), p.getCommandSenderName());
        if (bs.isEmpty()) return "valiermagic.realm.altar.room";
        held.stackSize--;
        called++;
        return null;
    }
}
