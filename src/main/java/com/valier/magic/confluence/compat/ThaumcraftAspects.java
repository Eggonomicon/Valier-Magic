package com.valier.magic.confluence.compat;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import com.valier.magic.confluence.ConfluenceContent;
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
