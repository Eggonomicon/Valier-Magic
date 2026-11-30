package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.Arrays;
import java.util.UUID;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.alchemy.Infusions;
import com.valier.magic.confluence.athanor.AthanorRecipesEmbers;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.sorcery.alchemy.SorceryInfusions;

/**
 * {@code sorcery.infusions} (1.2): each star-picked infusion is chosen by its star salt and ember salt (and not by the
 * wrong pair), and its effect does what it says: Keen hits harder, Swift Dig mines faster, Bulwark softens arrows more
 * than blows, Mending mends, Starlit Eyes gives night vision, Starward softens magic.
 */
final class StarInfusionTest {

    private StarInfusionTest() {}

    static void run() {
        Object[][] gear = { { SorceryInfusions.KEEN, Aspect.DISCIDIA, Aspect.IRON },
            { SorceryInfusions.SWIFT_DIG, Aspect.EVORSIO, Aspect.DAWNSTONE },
            { SorceryInfusions.BULWARK, Aspect.ARMARA, Aspect.LEAD },
            { SorceryInfusions.MENDING, Aspect.AEVITAS, Aspect.SILVER } };
        for (Object[] g : gear) {
            Infusions.Infusion inf = Infusions.match(
                Arrays.asList(AthanorRecipesEmbers.salt((Aspect) g[1], 1), AthanorRecipesEmbers.salt((Aspect) g[2], 1)),
                false);
            check(inf != null && g[0].equals(inf.id), g[0] + " is picked by " + g[1] + " and " + g[2]);
        }
        Object[][] self = { { SorceryInfusions.STARLIT_EYES, Aspect.LUCERNA, Aspect.SILVER },
            { SorceryInfusions.FLEETFOOT, Aspect.VICIO, Aspect.COPPER },
            { SorceryInfusions.STARWARD, Aspect.ARMARA, Aspect.IRON } };
        for (Object[] g : self) {
            Infusions.Infusion inf = Infusions.match(
                Arrays.asList(AthanorRecipesEmbers.salt((Aspect) g[1], 1), AthanorRecipesEmbers.salt((Aspect) g[2], 1)),
                true);
            check(inf != null && g[0].equals(inf.id), g[0] + " (self) is picked by " + g[1] + " and " + g[2]);
        }
        check(
            Infusions.match(
                Arrays
                    .asList(AthanorRecipesEmbers.salt(Aspect.DISCIDIA, 1), AthanorRecipesEmbers.salt(Aspect.SILVER, 1)),
                false) == null,
            "a pair that picks nothing writes nothing");

        WorldServer w = DimensionManager.getWorld(0);
        FakePlayer p = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-00000001f5e1"), "vsorcery_infuser"));
        new net.minecraft.network.NetHandlerPlayServer(
            net.minecraft.server.MinecraftServer.getServer(),
            new net.minecraft.network.NetworkManager(false),
            p);
        try {
            ItemStack sword = new ItemStack(Items.iron_sword);
            float hit = ToolTraits.effect(SorceryInfusions.KEEN)
                .attack(p, sword, p, 10f, 2);
            check(Math.abs(hit - 12f) < 1e-4, "Keen at power 2: 20% more damage (" + hit + ")");
            float dig = ToolTraits.effect(SorceryInfusions.SWIFT_DIG)
                .breakSpeed(p, sword, net.minecraft.init.Blocks.stone, 0, 10f, 2);
            check(Math.abs(dig - 13f) < 1e-4, "Swift Dig at power 2: 30% faster (" + dig + ")");
            float arrow = ToolTraits.effect(SorceryInfusions.BULWARK)
                .defend(p, sword, DamageSource.causeArrowDamage(null, p), 10f, 2),
                blow = ToolTraits.effect(SorceryInfusions.BULWARK)
                    .defend(p, sword, DamageSource.causeMobDamage(p), 10f, 2);
            check(
                Math.abs(arrow - 8f) < 1e-4 && Math.abs(blow - 9.2f) < 1e-4,
                "Bulwark at power 2: arrows 20% softer, blows 8% (" + arrow + ", " + blow + ")");
            sword.setItemDamage(10);
            for (int i = 0; i < 20; i++) ToolTraits.effect(SorceryInfusions.MENDING)
                .tick(p, sword, false, 10);
            check(sword.getItemDamage() < 10, "Mending mends a held tool (" + sword.getItemDamage() + " damage left)");
            Infusions.get(SorceryInfusions.STARLIT_EYES).effect.tick(p);
            check(p.isPotionActive(Potion.nightVision), "Starlit Eyes gives night vision");
            float magic = Infusions.get(SorceryInfusions.STARWARD).effect.hurt(p, DamageSource.magic, 10f);
            check(Math.abs(magic - 8.5f) < 1e-4, "Starward: magic 15% softer (" + magic + ")");
        } finally {
            p.clearActivePotions();
            p.playerNetServerHandler = null;
        }
    }
}
