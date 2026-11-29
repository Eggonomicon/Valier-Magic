package com.valier.magic.sorcery.confluence.rites;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import com.valier.magic.confluence.ICircle;
import com.valier.magic.confluence.RiteInfo;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.sorcery.confluence.boss.BossDef;
import com.valier.magic.sorcery.confluence.boss.ConfluenceBosses;
import com.valier.magic.sorcery.confluence.boss.EntityConfluenceBoss;

/**
 * A Calling: the boss's first focus on the Confluence Stone and the rest on the plinths (nothing else) summon it, if
 * the server's rules allow ({@link ConfluenceBosses#blocked}: the sky, claims over the whole arena, open ground, the
 * cap), this circle's last boss is gone and there is room for it. The foci are used up.
 */
final class CallingRite extends SorceryRite {

    final BossDef def;

    CallingRite(BossDef def) {
        super("sorcery.calling." + def.id, RiteKind.CALLING, def.age, ringFor(def.age));
        this.def = def;
    }

    /** Ring II from HV, III from IV, IV from ZPM, the Grand Ring from UHV (the ring a circle of that age has). */
    static int ringFor(int age) {
        return age >= 9 ? 5 : age >= 7 ? 4 : age >= 5 ? 3 : 2;
    }

    /** The Calling's foci as items: the first goes on the stone. */
    List<ItemStack> fociStacks() {
        List<ItemStack> out = new ArrayList<>();
        for (String n : def.fociNames) out.add(item(n));
        return out;
    }

    static ItemStack item(String name) {
        switch (name) {
            case "ancient_motive_core":
                return new ItemStack(com.valier.magic.embers.Content.ancientMotiveCore);
            case "reawakened_core":
                return new ItemStack(com.valier.magic.embers.uev.UevContent.reawakenedCore);
            default:
                return focus(name);
        }
    }

    @Override
    public boolean matches(ItemStack centre, List<ItemStack> foci) {
        List<ItemStack> want = fociStacks();
        if (!same(centre, want.get(0))) return false;
        return plinthsHoldExactly(foci, want.subList(1, want.size()));
    }

    @Override
    public double ember(ICircle c) {
        return callingEmber(tier);
    }

    @Override
    public double starlight(ICircle c) {
        return callingEmber(tier) / 16;
    }

    @Override
    public int quintessence(ICircle c) {
        return workingQuint(tier);
    }

    @Override
    public String blocked(ICircle c, EntityPlayer starter) {
        if (ConfluenceBosses.aliveAt(c.world(), c.x(), c.y(), c.z()) != null)
            return "this circle's last boss is still about";
        String why = ConfluenceBosses.blocked(c.world(), c.x(), c.y(), c.z(), def.id, c.ownerTeam());
        if (why != null) return why;
        if (!ConfluenceBosses.canPlace(c.world(), c.x(), c.y(), c.z(), def.id))
            return "there is no room in the arena for the boss";
        return null;
    }

    @Override
    public void begin(ICircle c) {
        List<EntityConfluenceBoss> bs = ConfluenceBosses
            .summon(c.world(), c.x(), c.y(), c.z(), def.id, c.ownerTeam(), c.owner(), c.ownerName());
        if (!bs.isEmpty()) c.codex("confluence.boss." + def.id + ".called");
    }

    @Override
    public RiteInfo info() {
        List<ItemStack> f = fociStacks();
        Object[] rest = f.subList(1, f.size())
            .toArray();
        return RiteInfo.of(f.get(0), rest)
            .withConditions(
                "valiermagic.rite.calling." + def.sky.name()
                    .toLowerCase());
    }
}
