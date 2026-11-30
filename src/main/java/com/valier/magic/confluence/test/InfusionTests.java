package com.valier.magic.confluence.test;

import java.util.UUID;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.util.FakePlayer;

import com.valier.magic.confluence.ConfluenceConfig;
import com.valier.magic.confluence.ConfluenceContent;
import com.valier.magic.confluence.Teams;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.alchemy.EmbersInfusions;
import com.valier.magic.confluence.alchemy.InfusionRites;
import com.valier.magic.confluence.alchemy.Infusions;
import com.valier.magic.confluence.athanor.AthanorContent;
import com.valier.magic.confluence.tile.TileConfluenceStone;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.test.SelfTests;

/**
 * The infusions' self-test (1.2), {@code confluence.infusions}, two HV circles from chunk 1560, 1300: the Infusion
 * (Hallowed onto a diamond sword), the Self-infusion (Emberblood onto a teammate on the stone), then the Unbinding on
 * each; the caps (two infusions an item, 1 + tier / 3 levels, one past the cap from EV at double cost), self slots, and
 * the effects.
 */
public final class InfusionTests {

    private InfusionTests() {}

    public static void register() {
        SelfTests.register("confluence.infusions", Main::new);
    }

    static ItemStack salt(Aspect a) {
        return new ItemStack(ConfluenceContent.aspectSalt, 1, a.ordinal());
    }

    static final class Main extends ConfluenceTests.CStep {

        static final UUID MATE = UUID.fromString("00000000-0000-4000-8000-0000000c0f12");
        TileConfluenceStone a, b;
        FakePlayer mate;
        int unbindAt = -1;

        Main() {
            super(1560, 1300, 24);
        }

        @Override
        void setUp() {
            Teams.TEST_TEAMS.put(MATE, ConfluenceTests.TEAM);
            mate = player("Mate", MATE);
            InfusionRites.standingOverride = c -> c.x() == b.xCoord && c.z() == b.zCoord ? mate : null;
            // the caps, through the API
            ItemStack sword = new ItemStack(Items.diamond_sword);
            Infusions.Infusion hal = Infusions.get(EmbersInfusions.HALLOWED),
                heavy = Infusions.get(EmbersInfusions.HEAVY), sturdy = Infusions.get(EmbersInfusions.STURDY);
            check(Infusions.cap(sword) == 2, "a diamond sword's cap is level 2 (" + Infusions.cap(sword) + ")");
            check(Infusions.whyNot(new ItemStack(Items.apple), hal, 3) != null, "an apple takes no infusion");
            ItemStack t = sword.copy();
            Infusions.add(t, hal.id);
            Infusions.add(t, hal.id);
            check(
                Infusions.level(t, hal.id) == 2 && Infusions.whyNot(t, hal, 3) != null,
                "level 3 is past the cap: not at HV");
            check(
                Infusions.whyNot(t, hal, 4) == null && Infusions.overCap(t, hal),
                "... allowed at EV, at double cost");
            Infusions.add(t, hal.id);
            check(Infusions.whyNot(t, hal, 13) != null, "never two past the cap");
            Infusions.add(t, heavy.id);
            check(Infusions.whyNot(t, sturdy, 13) != null, "two infusions an item");
            check(
                Infusions.removeLast(t)
                    .equals(heavy.id)
                    && Infusions.on(t)
                        .size() == 1,
                "removing takes the last one off");
            check(Infusions.selfSlots(3) == 1 && Infusions.selfSlots(13) == 11, "one self slot per age from HV");
            // the effects
            EntityZombie z = new EntityZombie(w);
            EntityPig pig = new EntityPig(w);
            double p1 = ToolTraits.power(1, 3);
            float dz = ToolTraits.effect(EmbersInfusions.HALLOWED)
                .attack(mate, sword, z, 10f, p1),
                dp = ToolTraits.effect(EmbersInfusions.HALLOWED)
                    .attack(mate, sword, pig, 10f, p1);
            check(dz > 10f && dp == 10f, "Hallowed strikes the undead harder (" + dz + "), others the same");

            // circle A: the Infusion; circle B: the Self-infusion
            a = circle(x0 - 10, z0, 2, 3);
            a.setCentre(new ItemStack(Items.diamond_sword));
            foci(a, salt(Aspect.SILVER), salt(Aspect.SILVER));
            check(
                start(a, "the Infusion (Hallowed)") && "confluence.infusion".equals(a.active()),
                "... it is the Infusion");
            b = circle(x0 + 10, z0, 2, 3);
            b.setCentre(new ItemStack(AthanorContent.anima));
            foci(b, salt(Aspect.DAWNSTONE), salt(Aspect.DAWNSTONE));
            check(
                start(b, "the Self-infusion (Emberblood)") && "confluence.self_infusion".equals(b.active()),
                "... it is the Self-infusion");
        }

        ItemStack outputSword(TileConfluenceStone s, boolean take) {
            for (int i = 0; i < TileConfluenceStone.OUT; i++) {
                ItemStack st = s.getStackInSlot(i);
                if (st != null && st.getItem() == Items.diamond_sword) {
                    ItemStack r = st.copy();
                    if (take) s.setInventorySlotContents(i, null);
                    return r;
                }
            }
            return null;
        }

        @Override
        void step(int t) {
            int done = ConfluenceConfig.workTicks + 20;
            if (t == done) {
                ItemStack sw = outputSword(a, true);
                check(
                    sw != null && Infusions.level(sw, EmbersInfusions.HALLOWED) == 1,
                    "the sword comes out Hallowed I");
                check(
                    outputCount(a, ConfluenceContent.aspectSalt) == 0 && itemsOnPlinths(a) == 0,
                    "... the salts are spent");
                check(
                    Infusions.selfOf(mate)
                        .contains(EmbersInfusions.EMBERBLOOD),
                    "the teammate on the stone took Emberblood");
                Infusions.Infusion emb = Infusions.get(EmbersInfusions.EMBERBLOOD);
                check(
                    emb.effect.hurt(mate, DamageSource.lava, 4f) == 0f
                        && emb.effect.hurt(mate, DamageSource.fall, 4f) == 4f,
                    "Emberblood: no lava damage, fall damage as before");
                check(
                    Infusions.whyNotSelf(mate, Infusions.get(EmbersInfusions.IRONSKIN), 3) != null,
                    "an HV circle opens one self slot: Ironskin waits");
                check(
                    Infusions.whyNotSelf(mate, Infusions.get(EmbersInfusions.IRONSKIN), 4) == null,
                    "... an EV circle opens a second");
                // the Unbinding on both
                if (sw != null) a.setCentre(sw);
                foci(a, salt(Aspect.LEAD), salt(Aspect.LEAD), salt(Aspect.LEAD), salt(Aspect.LEAD));
                fillStores(a);
                check(
                    start(a, "the Unbinding (gear)") && "confluence.unbinding".equals(a.active()),
                    "... it is the Unbinding");
                b.setCentre(new ItemStack(AthanorContent.anima));
                foci(b, salt(Aspect.LEAD), salt(Aspect.LEAD), salt(Aspect.LEAD), salt(Aspect.LEAD));
                fillStores(b);
                start(b, "the Unbinding (self)");
                unbindAt = t;
            }
            if (unbindAt > 0 && t == unbindAt + done) {
                ItemStack sw = outputSword(a, false);
                check(
                    sw != null && Infusions.on(sw)
                        .isEmpty(),
                    "the Unbinding takes Hallowed off the sword");
                check(
                    Infusions.selfOf(mate)
                        .isEmpty(),
                    "the Unbinding takes Emberblood off the teammate");
                done();
            }
        }

        FakePlayer player(String name, UUID id) {
            FakePlayer p = net.minecraftforge.common.util.FakePlayerFactory
                .get(w, new com.mojang.authlib.GameProfile(id, "[" + name + "]"));
            if (p.playerNetServerHandler == null) new net.minecraft.network.NetHandlerPlayServer(
                net.minecraft.server.MinecraftServer.getServer(),
                new net.minecraft.network.NetworkManager(false),
                p);
            return p;
        }

        @Override
        public void cleanup() {
            InfusionRites.standingOverride = null;
            if (mate != null) {
                Infusions.removeLastSelf(mate);
                Infusions.removeLastSelf(mate);
            }
            super.cleanup();
        }

        @Override
        public int timeoutTicks() {
            return 2 * ConfluenceConfig.workTicks + 200;
        }
    }
}
