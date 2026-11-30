package com.valier.magic.sorcery.confluence.boss;

import java.util.function.Function;

import net.minecraft.world.World;

/** One summoned boss: who it is, how strong, what calls it and what it drops. */
public final class BossDef {

    /** Sky conditions a Calling may ask for. */
    public enum Sky {
        ANY,
        NIGHT,
        FULL_MOON,
        NEW_MOON,
        OPEN_SKY
    }

    public final String id;
    /** GT age, LV = 1 (HV = 3 .. UEV = 10): the heartstone the Calling needs. */
    public final int age;
    public final String ageName;
    public final float health, damage;
    /** Share of every hit the boss shrugs off (its armour), 0..1. */
    public final float armour;
    public final int trophyMeta;
    public final Sky sky;
    /** The Calling's foci, as ItemRiteFocus metas (negative: an item named by {@link #fociNames}). */
    public final String[] fociNames;
    final Function<World, EntityConfluenceBoss[]> factory;
    /** A realm boss (1.5): it lives in the Confluence Realm and has no Calling. */
    public final boolean realm;
    /** Its drop when not a Valier trophy (1.5, e.g. Embers' Warden Keys); null: the trophy of {@link #trophyMeta}. */
    public final java.util.function.Supplier<net.minecraft.item.ItemStack> drop;

    BossDef(String id, int age, String ageName, float health, float damage, float armour, int trophyMeta, Sky sky,
        String[] fociNames, Function<World, EntityConfluenceBoss[]> factory) {
        this(id, age, ageName, health, damage, armour, trophyMeta, sky, fociNames, factory, false, null);
    }

    BossDef(String id, int age, String ageName, float health, float damage, float armour, int trophyMeta, Sky sky,
        String[] fociNames, Function<World, EntityConfluenceBoss[]> factory, boolean realm,
        java.util.function.Supplier<net.minecraft.item.ItemStack> drop) {
        this.realm = realm;
        this.drop = drop;
        this.id = id;
        this.age = age;
        this.ageName = ageName;
        this.health = health;
        this.damage = damage;
        this.armour = armour;
        this.trophyMeta = trophyMeta;
        this.sky = sky;
        this.fociNames = fociNames;
        this.factory = factory;
    }

    /** "valiermagic.boss.<id>": the boss's name key in the lang file. */
    public String nameKey() {
        return "entity.valiermagic.boss_" + id + ".name";
    }
}
