package com.valier.magic.sorcery.confluence.rites;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;

import com.valier.magic.confluence.ICircle;
import com.valier.magic.confluence.RiteInfo;
import com.valier.magic.confluence.RiteKind;
import com.valier.magic.sorcery.confluence.ConfluenceConfig;
import com.valier.magic.sorcery.confluence.sky.SkyZones;

/**
 * Clearsky (HV, ring II) and Skyward (EV, ring II), Vigils that hold a zone around the stone while they run:
 * <ul>
 * <li><b>Clearsky:</b> no rain or snow falls within reach (clients draw the weather without those columns); the
 * dimension's weather itself is left alone.</li>
 * <li><b>Skyward:</b> the owner's team may fly within {@code skywardRadius} blocks of the stone.</li>
 * </ul>
 * Each step (once a second) refreshes the zone; it is gone when the Vigil ends or runs dry.
 */
final class ZoneVigilRite extends SorceryRite {

    final boolean skyward;

    ZoneVigilRite(boolean skyward) {
        super(skyward ? "sorcery.skyward" : "sorcery.clearsky", RiteKind.VIGIL, skyward ? 4 : 3, 2);
        this.skyward = skyward;
    }

    ItemStack centreFocus() {
        return focus(skyward ? "skyward_focus" : "clearsky_focus");
    }

    SkyZones zones() {
        return skyward ? SkyZones.SKYWARD : SkyZones.CLEARSKY;
    }

    int radius(ICircle c) {
        return skyward ? ConfluenceConfig.skywardRadius : c.reach(tier);
    }

    @Override
    public boolean matches(ItemStack centre, List<ItemStack> foci) {
        return same(centre, centreFocus()) && plinthsEmpty(foci);
    }

    @Override
    public double ember(ICircle c) {
        return vigilEmber(tier);
    }

    @Override
    public double starlight(ICircle c) {
        return vigilEmber(tier) / 16;
    }

    @Override
    public int quintessence(ICircle c) {
        return vigilQuint(tier);
    }

    @Override
    public String blocked(ICircle c, EntityPlayer starter) {
        if (!skyward && c.world().provider.hasNoSky) return "Clearsky needs a dimension with a sky";
        return null;
    }

    @Override
    public boolean takesFoci() {
        return false; // a Vigil never takes what is on the plinths
    }

    @Override
    public void begin(ICircle c) {
        zones().hold(c.world(), c.x(), c.y(), c.z(), radius(c), c.ownerTeam());
    }

    @Override
    public int step(ICircle c, long now) {
        zones().hold(c.world(), c.x(), c.y(), c.z(), radius(c), c.ownerTeam());
        return 20;
    }

    @Override
    public void end(ICircle c) {
        zones().remove(c.world(), c.x(), c.y(), c.z());
    }

    @Override
    public void describe(ICircle c, List<String> lines) {
        lines.add((skyward ? "Skyward: your team flies within " : "Clearsky: no rain within ") + radius(c) + " blocks");
    }

    @Override
    public RiteInfo info() {
        return RiteInfo.of(centreFocus())
            .withConditions(skyward ? "valiermagic.rite.skyward.conditions" : "valiermagic.rite.clearsky.conditions");
    }
}
