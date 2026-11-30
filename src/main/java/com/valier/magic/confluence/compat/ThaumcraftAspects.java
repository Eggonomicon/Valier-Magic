package com.valier.magic.confluence.compat;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.alchemy.AlchemyContent;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.quintessence.Quintessence;

import thaumcraft.api.ThaumcraftApi;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;

/**
 * Thaumcraft aspects on Confluence Circles' items, so they can be scanned and used in research, in both cross-mod
 * paths. Only loaded when Thaumcraft is.
 */
public final class ThaumcraftAspects {

    private ThaumcraftAspects() {}

    /** Self-tests: items tagged. */
    public static int tagged;

    public static void register() {
        tag(
            new ItemStack(ConfluenceContent.stone),
            list(Aspect.MAGIC, 6, Aspect.FIRE, 3, Aspect.LIGHT, 3, Aspect.EARTH, 4));
        tag(new ItemStack(ConfluenceContent.emberInlay, 1, 0), list(Aspect.FIRE, 2, Aspect.METAL, 1, Aspect.MAGIC, 1));
        tag(new ItemStack(ConfluenceContent.emberInlay, 1, 1), list(Aspect.FIRE, 3, Aspect.METAL, 2, Aspect.MAGIC, 2));
        for (int m = 0; m < 4; m++) tag(
            new ItemStack(ConfluenceContent.joint, 1, m),
            list(Aspect.METAL, 2 + m, Aspect.ORDER, 1 + m, Aspect.MAGIC, 1));
        tag(new ItemStack(ConfluenceContent.plinth), list(Aspect.EARTH, 3, Aspect.MAGIC, 1, Aspect.ORDER, 1));
        tag(new ItemStack(ConfluenceContent.hatch), list(Aspect.MECHANISM, 3, Aspect.VOID, 2, Aspect.MAGIC, 1));
        tag(
            new ItemStack(ConfluenceContent.crystal),
            list(Aspect.MAGIC, 4, Aspect.FIRE, 2, Aspect.LIGHT, 2, Aspect.CRYSTAL, 2));
        tag(
            new ItemStack(ConfluenceContent.cluster),
            list(Aspect.MAGIC, 24, Aspect.FIRE, 12, Aspect.LIGHT, 12, Aspect.CRYSTAL, 12));
        tag(
            new ItemStack(Quintessence.bucket),
            list(Aspect.MAGIC, 8, Aspect.WATER, 4, Aspect.LIGHT, 4, Aspect.FIRE, 4));
        tag(new ItemStack(ConfluenceContent.coldStarShard), list(Aspect.LIGHT, 3, Aspect.COLD, 3, Aspect.CRYSTAL, 2));
        tag(new ItemStack(ConfluenceContent.wardFocus), list(Aspect.ARMOR, 4, Aspect.MAGIC, 2));
        for (int t = 1; t <= 13; t++) tag(
            new ItemStack(ConfluenceContent.heartstone, 1, t - 1),
            list(Aspect.MAGIC, 2 + t, Aspect.ENERGY, 1 + t, Aspect.FIRE, 1 + t / 2, Aspect.LIGHT, 1 + t / 2));
        for (int m = 0; m < ConfluenceContent.SIGILS.length; m++) tag(
            new ItemStack(ConfluenceContent.sigil, 1, m),
            list(Aspect.MAGIC, 3, Aspect.MIND, 2, Aspect.FIRE, 1, Aspect.LIGHT, 1));
        for (int m = 0; m < 5; m++) tag(
            new ItemStack(ConfluenceContent.focus, 1, m),
            list(Aspect.MAGIC, 2, Aspect.CRYSTAL, 1, Aspect.ORDER, 1));
        alchemy();
        automata();
        realm();
    }

    /** 1.5: realm stone, liquid ember's gate and altars, Warden Keys, the Engine and the Gyre Heart. */
    static void realm() {
        for (int m = 0; m < 6; m++) tag(
            new ItemStack(com.valier.magic.confluence.realm.RealmBlocks.stone, 1, m),
            list(Aspect.EARTH, 2, Aspect.ELDRITCH, 1, Aspect.MAGIC, 1));
        tag(
            new ItemStack(com.valier.magic.confluence.realm.RealmBlocks.gate),
            list(Aspect.TRAVEL, 6, Aspect.ELDRITCH, 4, Aspect.MAGIC, 4));
        for (int m = 0; m < 3; m++) tag(
            new ItemStack(com.valier.magic.confluence.realm.RealmAltars.key, 1, m),
            list(Aspect.MECHANISM, 3, Aspect.ELDRITCH, 3, Aspect.MAGIC, 3));
        tag(
            new ItemStack(com.valier.magic.confluence.engine.Engine.controller),
            list(Aspect.MECHANISM, 8, Aspect.ENERGY, 8, Aspect.MAGIC, 6, Aspect.WEATHER, 4));
        tag(
            new ItemStack(com.valier.magic.confluence.engine.Engine.gyreHeart),
            list(Aspect.WEATHER, 8, Aspect.AIR, 6, Aspect.ELDRITCH, 4, Aspect.MAGIC, 4));
    }

    /** 1.4: lanterns, the bell, bodies, automata, the bench, markers and the Dock. */
    static void automata() {
        for (int m = 0; m < com.valier.magic.confluence.automata.AutomataContent.AGES.length; m++) tag(
            new ItemStack(com.valier.magic.confluence.automata.AutomataContent.lantern, 1, m),
            list(Aspect.LIGHT, 2, Aspect.SOUL, 2, Aspect.MECHANISM, 1 + m / 2, Aspect.MAGIC, 2));
        tag(
            new ItemStack(com.valier.magic.confluence.automata.Companions.bell),
            list(Aspect.SENSES, 2, Aspect.SOUL, 2, Aspect.BEAST, 2, Aspect.MAGIC, 2));
        for (int m = 0; m < com.valier.magic.confluence.automata.AutomatonParts.BODIES.length; m++) tag(
            new ItemStack(com.valier.magic.confluence.automata.AutomatonParts.body, 1, m),
            list(Aspect.METAL, 4 + m, Aspect.MECHANISM, 3, Aspect.MAN, 2));
        tag(
            new ItemStack(com.valier.magic.confluence.automata.AutomatonParts.automaton),
            list(Aspect.MECHANISM, 4, Aspect.MAN, 3, Aspect.SOUL, 3, Aspect.MAGIC, 2));
        tag(
            new ItemStack(com.valier.magic.confluence.automata.AutomatonBlocks.bench),
            list(Aspect.CRAFT, 4, Aspect.MECHANISM, 2, Aspect.MAGIC, 1));
        for (int m = 0; m < 3; m++) tag(
            new ItemStack(com.valier.magic.confluence.automata.AutomatonBlocks.marker, 1, m),
            list(Aspect.ORDER, 2 + m, Aspect.TRAVEL, 1, Aspect.MAGIC, 1));
        tag(
            new ItemStack(com.valier.magic.confluence.automata.AutomatonBlocks.dock),
            list(Aspect.VOID, 3, Aspect.MECHANISM, 2, Aspect.ENERGY, 2));
    }

    /** 1.2: the Athanor, salts, essences' machines and materials. */
    static void alchemy() {
        for (com.valier.magic.confluence.alchemy.Aspect a : com.valier.magic.confluence.alchemy.Aspect.values()) {
            Aspect tc = Aspect.getAspect(a.thaumcraft);
            AspectList l = list(Aspect.CRYSTAL, 1, Aspect.MAGIC, 1);
            if (tc != null) l.add(tc, 2);
            tag(new ItemStack(ConfluenceContent.aspectSalt, 1, a.ordinal()), l);
        }
        tag(new ItemStack(AthanorContent.anima), list(Aspect.LIFE, 4, Aspect.SOUL, 2, Aspect.MAGIC, 2));
        tag(new ItemStack(AthanorContent.emberglass), list(Aspect.CRYSTAL, 2, Aspect.FIRE, 2, Aspect.MAGIC, 1));
        for (int t = 1; t <= 13; t++) {
            tag(
                new ItemStack(AthanorContent.kindledCore, 1, t - 1),
                list(Aspect.MAGIC, 2 + t, Aspect.FIRE, 2 + t / 2, Aspect.METAL, 2 + t / 2, Aspect.ENERGY, 1 + t / 2));
            tag(
                new ItemStack(AthanorContent.coil, 1, t - 1),
                list(Aspect.FIRE, 2 + t / 2, Aspect.METAL, 3 + t / 2, Aspect.ENERGY, 1 + t / 3));
        }
        tag(new ItemStack(AthanorContent.casing), list(Aspect.METAL, 3, Aspect.FIRE, 1, Aspect.ORDER, 1));
        tag(new ItemStack(AthanorContent.controller), list(Aspect.FIRE, 4, Aspect.MECHANISM, 3, Aspect.MAGIC, 3));
        for (int m = 0; m < AthanorContent.HATCHES.length; m++) tag(
            new ItemStack(AthanorContent.hatch, 1, m),
            list(Aspect.METAL, 2, Aspect.MECHANISM, 2, m == 4 || m == 5 ? Aspect.ENERGY : Aspect.VOID, 2));
        tag(new ItemStack(AlchemyContent.ampoule), list(Aspect.CRYSTAL, 2, Aspect.WATER, 1, Aspect.VOID, 1));
        tag(new ItemStack(AlchemyContent.oil), list(Aspect.WEAPON, 1, Aspect.WATER, 1, Aspect.MAGIC, 1));
        tag(new ItemStack(AlchemyContent.vessel), list(Aspect.WATER, 3, Aspect.MECHANISM, 2, Aspect.MAGIC, 2));
        tag(
            new ItemStack(AlchemyContent.censer),
            list(Aspect.AIR, 3, Aspect.MECHANISM, 2, Aspect.MAGIC, 2, Aspect.SENSES, 1));
    }

    static AspectList list(Object... a) {
        AspectList l = new AspectList();
        for (int i = 0; i < a.length; i += 2) l.add((Aspect) a[i], (Integer) a[i + 1]);
        return l;
    }

    static void tag(ItemStack s, AspectList l) {
        if (s == null || s.getItem() == null) return;
        ThaumcraftApi.registerObjectTag(s, l);
        tagged++;
    }

    /** True if Thaumcraft knows aspects for the item (self-tests). */
    public static boolean has(Item item, int meta) {
        AspectList l = ThaumcraftApi.objectTags.get(java.util.Arrays.asList(item, meta));
        return l != null && l.size() > 0;
    }
}
