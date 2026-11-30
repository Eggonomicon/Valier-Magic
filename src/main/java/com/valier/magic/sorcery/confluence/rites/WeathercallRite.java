package com.valier.magic.sorcery.confluence.rites;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import com.valier.magic.confluence.ICircle;
import com.valier.magic.confluence.RiteInfo;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.sorcery.confluence.ConfluenceConfig;
import com.valier.magic.sorcery.confluence.sky.SkyRites;

/**
 * Weathercall (EV, ring II, a Working; three rites, one per centre focus): clear, rain or a storm, and after 20 seconds
 * the whole dimension has that weather for 10 to 20 minutes. Server rules ({@link SkyRites}): open sky over the stone,
 * the
 * weather switch on, the dimension's 20-minute cooldown over (checked again when it finishes, in case another circle
 * called first).
 */
final class WeathercallRite extends SorceryRite {

    static final String[] FOCI = { "weather_clear_focus", "weather_rain_focus", "weather_storm_focus" };
    static final String[] KINDS = { "clear", "rain", "storm" };

    /** SkyRites.CLEAR, RAIN or THUNDER. */
    final int kind;

    WeathercallRite(int kind) {
        super("sorcery.weathercall." + KINDS[kind], RiteKind.WORKING, 4, 2);
        this.kind = kind;
    }

    @Override
    public boolean matches(ItemStack centre, List<ItemStack> foci) {
        return same(centre, focus(FOCI[kind])) && plinthsEmpty(foci);
    }

    @Override
    public double ember(ICircle c) {
        return workingEmber(tier);
    }

    @Override
    public double starlight(ICircle c) {
        return workingEmber(tier) / 16;
    }

    @Override
    public int quintessence(ICircle c) {
        return workingQuint(tier);
    }

    @Override
    public String blocked(ICircle c, EntityPlayer starter) {
        if (!c.skyAbove()) return "Weathercall needs open sky above the stone";
        return SkyRites.weatherBlocked(c.world());
    }

    @Override
    public int ticks() {
        return workTicks();
    }

    @Override
    public void begin(ICircle c) {}

    @Override
    public void finish(ICircle c) {
        if (SkyRites.weatherBlocked(c.world()) != null) return; // another circle called first: nothing (mild)
        int min = ConfluenceConfig.weatherMinMin, max = ConfluenceConfig.weatherMaxMin;
        int ticks = (min + c.random()
            .nextInt(Math.max(1, max - min + 1))) * 1200;
        SkyRites.callWeather(c.world(), kind, ticks, who(c));
    }

    @Override
    public RiteInfo info() {
        return RiteInfo.of(focus(FOCI[kind]))
            .withConditions("valiermagic.rite.weathercall.conditions");
    }
}
