package com.valier.magic.embers.uxv;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.entity.monster.EntityIronGolem;
import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.confluence.TileCelestialSocketingAltar;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolStats;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.embers.hybrid.HybridContent;
import com.valier.magic.embers.hybrid.ItemRune;
import com.valier.magic.embers.hybrid.ItemRuneStencil;
import com.valier.magic.embers.hybrid.ItemSocketFrame;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.embers.hybrid.TileSocketingTable;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketPower;
import com.valier.magic.socket.SocketSet;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;

/**
 * The UXV age's gear self-tests.
 * <ul>
 * <li>{@code embers.uxv.armour} (chunk 968, 904): each Confluence Ascendant piece is a tier-13 host with three socket
 * tier XIV sockets open; with an augment, a rune and a gem in each, the four worn wake every registered hybrid set (a
 * set whose members are missing from the build too, so it passes with or without Sorcery's gems), not the ones already
 * active in the pieces; the woken sets cut a blow taken, raise one dealt and mining speed, all capped, through the
 * events as well; a piece short of a family, or a piece missing, wakes nothing; a perf line for the check.</li>
 * <li>{@code embers.uxv.gear} (chunk 971, 904): socket tier XIV (the tier-13 frame, its UXV recipe, a socket raised
 * to 13 that takes a tier-13 rune); every augment has a UXV recipe; the runes of Nova, Hearth and Eternity are
 * registered and cut from star matter at the Rune Scribe (when the plate exists); Nova's charged burst over the
 * monsters around, capped, then its charge; Hearth's capped healing and food, once a second, only while its host has
 * heat; Eternity gives back what a tempering took and grows the host's socketables faster, capped; UXV recipes for
 * every UXV item.</li>
 * <li>{@code embers.uxv.forged} (chunk 974, 904): the confluence core (kind 13) and the traits are registered; the Last
 * Hammer is a forged hammer (head kind 8) with the core, which carries every other registered forged trait at a capped
 * power, and its hooks are capped; through the Forge event too; the core fits any forged tool; Starmatter Eventide and
 * Confluent Magmatter parts carry their traits (when the Werkstoffs are in the pack).</li>
 * </ul>
 */
final class UxvGearTests {

    private UxvGearTests() {}

    /** A Kindled Crystal (a gem of Embers' own, so the gem family exists without Sorcery) at a tier. */
    static ItemStack kindled(int tier) {
        ItemStack s = com.valier.magic.sorcery.item.ItemRockCrystal.withProps(
            new ItemStack(Content.kindledCrystal),
            new com.valier.magic.sorcery.item.ItemRockCrystal.Props(200, 0, 0));
        return SocketHosts.withTier(s, tier);
    }

    static EntityZombie zombie(net.minecraft.world.WorldServer w, double x, double y, double z) {
        EntityZombie e = new EntityZombie(w);
        e.setPosition(x, y, z);
        w.spawnEntityInWorld(e);
        return e;
    }

    // ------------------------------------------------------------------------------------------------ armour
    static final class Armour extends UxvStep {

        Armour() {
            super(968, 904);
        }

        @Override
        public int timeoutTicks() {
            return 100;
        }

        /** An augment, a rune and a gem (the Kindled Crystal, Embers' own) at tier 13 into a piece. */
        static boolean fill(ItemStack piece) {
            boolean ok = SocketHosts.insert(piece, new ItemStack(Content.superheater, 1, UxvContent.TIER));
            ok &= SocketHosts.insert(piece, new ItemStack(UxvContent.runeNova, 1, UxvContent.TIER));
            ok &= SocketHosts.insert(piece, kindled(UxvContent.TIER));
            return ok;
        }

        @Override
        void setUp() throws Exception {
            FakePlayer p = player("EmbersUxvArmour");
            p.inventory.clearInventory(null, -1);
            p.setPositionAndRotation(x0 + 0.5, 5, z0 + 0.5, 0, 0);
            ItemStack[] pieces = { ItemConfluenceArmor.fresh(UxvContent.boots),
                ItemConfluenceArmor.fresh(UxvContent.legs), ItemConfluenceArmor.fresh(UxvContent.chest),
                ItemConfluenceArmor.fresh(UxvContent.helm) };
            boolean hosts = true;
            for (ItemStack s : pieces) {
                hosts &= ((ItemConfluenceArmor) s.getItem()).hostTier(s) == 13 && SocketHosts.hasHeat(s)
                    && SocketHosts.slots(s) == UxvConfig.ascendantSockets
                    && SocketHosts.maxSlotsEver(s) == Math.min(11, com.valier.magic.config.MagicConfig.socketMaxSlots);
                for (int i = 0; i < UxvConfig.ascendantSockets; i++) hosts &= SocketHosts.socketTier(s, i) == 13;
            }
            check(
                hosts,
                "each Confluence Ascendant piece is a host of tier 13 with " + UxvConfig.ascendantSockets
                    + " sockets open at socket tier XIV, one for each family");
            boolean filled = true;
            for (ItemStack s : pieces) filled &= fill(s) && Ascendant.families(s);
            check(filled, "each takes an augment, a rune and a gem (the Kindled Crystal), one of every family");
            ItemStack short1 = ItemConfluenceArmor.fresh(UxvContent.helm);
            SocketHosts.insert(short1, new ItemStack(Content.superheater, 1, UxvContent.TIER));
            SocketHosts.insert(short1, new ItemStack(UxvContent.runeNova, 1, UxvContent.TIER));
            check(
                !Ascendant.families(short1) && !Ascendant.familyNames(short1)
                    .isEmpty(),
                "a piece with no gem lacks a family (" + Ascendant.familyNames(short1) + ")");

            // the hybrid sets: listed from SocketSets, whether or not their members exist here
            List<SocketSet> hybrid = Ascendant.hybridSets();
            int missing = 0;
            for (SocketSet s : hybrid) for (String id : s.typeIds) if (SocketTypes.get(id) == null) {
                missing++;
                break;
            }
            check(
                hybrid.size() >= 5 && hybrid.contains(HybridContent.hearthfire),
                hybrid.size() + " hybrid sets are registered (" + missing + " with members missing from this build)");

            // worn as four, short one family: nothing
            for (int i = 0; i < 4; i++) p.inventory.armorInventory[i] = pieces[i];
            p.inventory.armorInventory[3] = short1;
            check(
                !Ascendant.awake(p) && Ascendant.woken(p)
                    .isEmpty(),
                "worn with a piece short of a family, nothing wakes");
            p.inventory.armorInventory[3] = pieces[3];
            check(Ascendant.awake(p), "worn as four, each with every family: the Confluence is awake");
            List<SocketSet> woken = Ascendant.woken(p);
            boolean all = true;
            int withMissing = 0;
            for (SocketSet s : hybrid) {
                if (s == HybridContent.hearthfire) continue;
                all &= woken.contains(s);
                for (String id : s.typeIds) if (SocketTypes.get(id) == null) {
                    withMissing += woken.contains(s) ? 1 : 0;
                    break;
                }
            }
            check(
                all && !woken.contains(HybridContent.hearthfire) && woken.size() == hybrid.size() - 1,
                "it wakes every hybrid set (" + woken.size()
                    + ") but Hearthfire, which the pieces already hold; "
                    + withMissing
                    + " of them with members missing here");
            double pw = Ascendant.power(p);
            check(
                pw > 0 && pw <= UxvConfig.ascendantSetPower + 1e-9,
                "the woken sets run with power " + Math.round(pw)
                    + " (at most "
                    + Math.round(UxvConfig.ascendantSetPower)
                    + ")");

            // the hooks, capped
            EntityZombie z = zombie(w, x0 + 0.5, 5, z0 + 3.5);
            float taken = Ascendant.defend(p, DamageSource.causeMobDamage(z), 10f);
            float dealt = Ascendant.attack(p, z, 10f);
            float dig = Ascendant.breakSpeed(p, Blocks.stone, 0, 10f);
            check(
                taken < 10f && taken >= 10f * (1 - UxvConfig.ascendantDefendCap) - 1e-3,
                "a blow of 10 taken lands as " + taken
                    + " (at most "
                    + Math.round(UxvConfig.ascendantDefendCap * 100)
                    + "% off)");
            check(
                dealt > 10f && dealt <= 10f * (1 + UxvConfig.ascendantAttackCap) + 1e-3,
                "a blow of 10 dealt lands as " + dealt
                    + " (at most +"
                    + Math.round(UxvConfig.ascendantAttackCap * 100)
                    + "%)");
            check(
                dig > 10f && dig <= 10f * (1 + UxvConfig.ascendantSpeedCap) + 1e-3,
                "mining speed 10 becomes " + dig
                    + " (at most +"
                    + Math.round(UxvConfig.ascendantSpeedCap * 100)
                    + "%)");
            check(Ascendant.tick(p) == woken.size(), "their worn once-a-second effects run");
            LivingHurtEvent ev = new LivingHurtEvent(p, DamageSource.causeMobDamage(z), 10f);
            Ascendant.EVENTS.hurt(ev);
            check(ev.ammount < 10f, "through the hurt event too (10 -> " + ev.ammount + ")");

            // perf: the check each event makes
            long t0 = System.nanoTime();
            for (int i = 0; i < 20000; i++) Ascendant.woken(p);
            double us = (System.nanoTime() - t0) / 1000.0 / 20000.0;
            check(us < 50, "PERF the Confluence's check costs " + String.format("%.2f", us) + " us an event");

            // a piece off: nothing
            p.inventory.armorInventory[0] = null;
            check(
                !Ascendant.awake(p) && Ascendant.defend(p, DamageSource.causeMobDamage(z), 10f) == 10f,
                "with a piece off, nothing wakes");
            z.setDead();
            p.inventory.clearInventory(null, -1);
            for (int i = 0; i < 4; i++) p.inventory.armorInventory[i] = null;
            done();
        }
    }

    // ------------------------------------------------------------------------------------------------ gear
    static final class Gear extends UxvStep {

        FakePlayer p;
        TileRuneScribe scribe;
        ItemStack hearthHost;
        boolean scribeTest;
        double healedStart;
        int fedStart;

        Gear() {
            super(971, 904);
        }

        @Override
        public int timeoutTicks() {
            return 140;
        }

        static void setFood(FakePlayer p, int level) {
            NBTTagCompound t = new NBTTagCompound();
            p.getFoodStats()
                .writeNBT(t);
            t.setInteger("foodLevel", level);
            p.getFoodStats()
                .readNBT(t);
        }

        @Override
        void setUp() throws Exception {
            p = player("EmbersUxvGear");
            p.inventory.clearInventory(null, -1);
            p.setPositionAndRotation(x0 + 0.5, 5, z0 + 0.5, 0, 0);
            int t13 = UxvContent.TIER;
            double power = SocketPower.power(t13, 1, 10); // a grade-I UXV rune in a tier-10 host

            // ---- socket tier XIV: the frame, its recipe, a socket raised to 13
            List<GTRecipe> frame = UxvTests.recipes(Content.socketFrame, t13);
            check(
                ItemSocketFrame.CRAFTED.contains(t13) && !frame.isEmpty() && frame.get(0).mEUt >= UxvRecipes.UXV,
                "the tier-13 Socket Frame is listed and made in a UXV assembler (" + frame.size() + " recipe)");
            ItemStack pick = host(new ItemStack(Items.diamond_pickaxe), 2, 0);
            int raised = SocketHosts.raiseSocket(pick, t13);
            check(
                raised >= 0 && SocketHosts.highestSocketTier(pick) == t13
                    && SocketHosts.canInsert(pick, new ItemStack(UxvContent.runeEternity, 1, t13)),
                "a socket raised to 13 (socket tier XIV) takes a tier-13 rune");
            double raiseEmber = TileSocketingTable.emberCost(t13) * 2;
            TileCelestialSocketingAltar altar = new TileCelestialSocketingAltar();
            if (altar.getEmberCapacity() < raiseEmber) log(
                "NOTE the Celestial Socketing Altar holds " + UxvTests.f(altar.getEmberCapacity())
                    + " ember, short of a tier-13 raise ("
                    + UxvTests.f(raiseEmber)
                    + "): its store needs raising in the core for socket tiers XII-XIV");
            else check(altar.maxTier() >= t13, "the Celestial Socketing Altar raises sockets to 13");

            // ---- every augment raised to UXV
            int augs = 0, withRecipe = 0;
            for (SocketType ty : SocketTypes.all()) {
                if (!(ty.item instanceof ItemAugment ia) || ia.firstTier >= t13) continue;
                augs++;
                if (!UxvTests.recipes(ty.item, t13)
                    .isEmpty()) withRecipe++;
                else log("  no UXV assembler recipe for " + ty.id);
            }
            check(
                augs >= 10 && withRecipe == augs && ItemAugment.CRAFTED_TIERS >= t13 + 1,
                "every augment (" + augs + ") has a UXV assembler recipe, 12 to 13");

            // ---- the runes: registered, cut from star matter
            boolean runes = ItemRune.maxTier >= t13;
            for (SocketType ty : new SocketType[] { UxvContent.novaType, UxvContent.hearthType,
                UxvContent.eternityType })
                runes &= ty != null && ty.kind == SocketKind.RUNE && SocketTypes.get(ty.id) == ty;
            check(
                runes && Integer.valueOf(t13)
                    .equals(TileRuneScribe.PLATES.get(UxvContent.PLATE_STAR_MATTER))
                    && Integer.valueOf(t13)
                        .equals(TileRuneScribe.PLATES.get(UxvContent.PLATE_MAGMATTER)),
                "the Runes of Nova, Hearth and Eternity are registered; star matter and magmatter cut tier-13 runes");
            boolean stencils = true;
            int[][] st = { { UxvContent.stencilNova }, { UxvContent.stencilHearth }, { UxvContent.stencilEternity } };
            net.minecraft.item.Item[] items = { UxvContent.runeNova, UxvContent.runeHearth, UxvContent.runeEternity };
            for (int i = 0; i < 3; i++) {
                ItemStack r = ItemRuneStencil.runeOf(new ItemStack(Content.runeStencil, 1, st[i][0]), t13);
                stencils &= r != null && r.getItem() == items[i] && r.getItemDamage() == t13;
            }
            check(stencils, "their stencils cut UXV runes");
            ItemStack plates = GTOreDictUnificator.get(OrePrefixes.plate, Materials.MHDCSM, 2);
            if (plates == null || TileRuneScribe.tierOf(plates) != t13)
                plates = GTOreDictUnificator.get(OrePrefixes.plate, Materials.MagMatter, 2);
            scribeTest = plates != null && TileRuneScribe.tierOf(plates) == t13;
            put(x0 + 6, 5, z0 - 6, Content.runeScribe, 0);
            scribe = tile(x0 + 6, 5, z0 - 6, TileRuneScribe.class);
            check(
                scribe.getEmberCapacity() >= TileRuneScribe.emberCost(t13)
                    && scribe.getStarlightStorage(ForgeDirection.UNKNOWN)
                        .getMaxStarlight() >= TileRuneScribe.starlightCost(t13),
                "the Rune Scribe holds a tier-13 rune's " + UxvTests.f(TileRuneScribe.emberCost(t13)) + " ember");
            if (scribeTest) {
                scribe.addEmber(TileRuneScribe.emberCost(t13), false);
                scribe.getStarlightStorage(ForgeDirection.UNKNOWN)
                    .addStarlight(TileRuneScribe.starlightCost(t13), false);
                scribe.setInventorySlotContents(TileRuneScribe.PLATE, plates);
                scribe.setInventorySlotContents(
                    TileRuneScribe.STENCIL,
                    new ItemStack(Content.runeStencil, 1, UxvContent.stencilEternity));
                scribe.wake();
            } else log("NOTE no GT star matter or magmatter plate here: the Rune Scribe's tier-13 cut is not run");

            // ---- Nova: a charged blow bursts over the monsters around, capped; then it charges
            EntityZombie target = zombie(w, x0 + 0.5, 5, z0 + 3.5);
            List<EntityZombie> crowd = new ArrayList<>();
            for (int i = 0; i < 10; i++) crowd.add(zombie(w, x0 - 1.5 + (i % 5), 5, z0 + 2.5 + (i / 5) * 2));
            ItemStack novaHost = host(new ItemStack(Items.diamond_sword), 2, t13);
            int hit0 = UxvContent.NOVA.hit, bursts0 = UxvContent.NOVA.bursts;
            float d1 = UxvContent.NOVA.attack(p, novaHost, target, 10f, power);
            int hit = UxvContent.NOVA.hit - hit0;
            float d2 = UxvContent.NOVA.attack(p, novaHost, target, 10f, power);
            check(
                d1 == 10f && d2 == 10f
                    && hit == Math.min(10, UxvConfig.novaTargets)
                    && UxvContent.NOVA.bursts - bursts0 == 1
                    && !UxvContent.NOVA.charged(p, novaHost)
                    && Math.abs(UxvEffects.Nova.share(power) - UxvConfig.novaCap) < 1e-9,
                "Nova: a charged blow bursts over " + hit
                    + " of 10 monsters for "
                    + Math.round(UxvEffects.Nova.share(power) * 100)
                    + "% of it (capped), then charges "
                    + UxvConfig.novaCharge
                    + " ticks");
            for (EntityZombie z : crowd) z.setDead();
            target.setDead();

            // ---- Hearth: healing and food, capped, once a second, only while its host has heat
            ItemStack cold = host(new ItemStack(Items.diamond_chestplate), 2, t13);
            hearthHost = host(new ItemStack(Items.diamond_chestplate), 2, t13);
            SocketHosts.addHeat(hearthHost, 1);
            p.setHealth(10);
            setFood(p, 10);
            healedStart = UxvContent.HEARTH.healed;
            fedStart = UxvContent.HEARTH.fed;
            boolean coldOk = !UxvEffects.Hearth.warm(cold);
            UxvContent.HEARTH.tick(p, cold, true, power);
            coldOk &= p.getHealth() == 10;
            UxvContent.HEARTH.tick(p, hearthHost, true, power);
            UxvContent.HEARTH.tick(p, hearthHost, true, power); // the same second: nothing more
            check(
                coldOk && UxvEffects.Hearth.warm(hearthHost)
                    && Math.abs(p.getHealth() - (10 + UxvEffects.Hearth.heal(power))) < 1e-3
                    && UxvEffects.Hearth.heal(power) <= UxvConfig.hearthHealCap + 1e-9,
                "Hearth: a warm host gives back " + UxvEffects.Hearth.heal(power)
                    + " health a second (capped), once a second; a cold one nothing");

            // ---- Eternity: no growth lost to a tempering, and faster growth, capped
            ItemStack eh = host(new ItemStack(Items.diamond_pickaxe), 2, t13), control = eh.copy();
            ItemStack crystal = kindled(1);
            boolean in = SocketHosts.insert(eh, crystal)
                && SocketHosts.insert(eh, new ItemStack(UxvContent.runeEternity, 1, t13))
                && SocketHosts.insert(control, crystal);
            setXp(eh, 1000);
            setXp(control, 1000);
            UxvContent.ETERNITY.apply(eh, power); // marks where they stand
            int restored0 = UxvContent.ETERNITY.restored;
            for (ItemStack h : new ItemStack[] { eh, control })
                SocketHosts.addHeat(h, SocketHosts.heatToTemper(SocketHosts.level(h)));
            int before = xp(eh), beforeControl = xp(control);
            boolean tempered = SocketHosts.temper(eh) && SocketHosts.temper(control);
            int afterControl = xp(control);
            UxvContent.ETERNITY.apply(eh, power);
            double b = UxvEffects.Eternity.boost(power);
            int expect = before + (int) Math.floor((before - 1000) * b);
            check(
                in && tempered
                    && afterControl < beforeControl
                    && UxvContent.ETERNITY.restored > restored0
                    && Math.abs(xp(eh) - expect) <= 1
                    && b <= UxvConfig.eternityCap + 1e-9,
                "Eternity: a tempering took " + (beforeControl - afterControl)
                    + " growth from a crystal without it, none with it; and its "
                    + (before - 1000)
                    + " new growth came "
                    + Math.round(b * 100)
                    + "% faster (capped): "
                    + xp(eh)
                    + ", expected "
                    + expect);

            // ---- UXV recipes for every UXV item
            int[] found = { UxvTests.recipes(net.minecraft.item.Item.getItemFromBlock(UxvContent.forge), -1)
                .size(),
                UxvTests.recipes(net.minecraft.item.Item.getItemFromBlock(UxvContent.hearth), -1)
                    .size(),
                UxvTests.recipes(UxvContent.eternalSpark, -1)
                    .size(),
                UxvTests.recipes(UxvContent.stellarHeart, -1)
                    .size(),
                UxvTests.recipes(UxvContent.helm, -1)
                    .size(),
                UxvTests.recipes(UxvContent.chest, -1)
                    .size(),
                UxvTests.recipes(UxvContent.legs, -1)
                    .size(),
                UxvTests.recipes(UxvContent.boots, -1)
                    .size() };
            boolean every = true;
            for (int n : found) every &= n > 0;
            List<GTRecipe> armour = UxvTests.recipes(UxvContent.chest, -1);
            ItemStack made = armour.isEmpty() ? null : armour.get(0).mOutputs[0];
            check(
                every && made != null
                    && SocketHosts.slots(made) == UxvConfig.ascendantSockets
                    && armour.get(0).mEUt >= UxvRecipes.UXV,
                "every UXV item has a UXV assembler recipe (" + UxvRecipes.added
                    + " in all); the armour comes with its sockets open");
        }

        static NBTTagCompound gem(ItemStack host, String id) {
            NBTTagList l = SocketHosts.tag(host)
                .getTagList(SocketHosts.GEMS, 10);
            for (int i = 0; i < l.tagCount(); i++) if (id.equals(
                l.getCompoundTagAt(i)
                    .getString(SocketHosts.ID)))
                return l.getCompoundTagAt(i);
            return null;
        }

        static void setXp(ItemStack host, int xp) {
            NBTTagCompound g = gem(host, com.valier.magic.embers.hybrid.ItemKindledCrystal.ID);
            g.setInteger(SocketHosts.XP, xp);
            g.setInteger(SocketHosts.GRADE, SocketPower.gradeFor(xp));
            g.setDouble(SocketHosts.KEPT, 0); // a crystal of no purity: a tempering takes a fifth of its growth
            NBTTagCompound t = SocketHosts.tag(host);
            t.setTag(
                SocketHosts.GEMS,
                t.getTagList(SocketHosts.GEMS, 10)
                    .copy());
        }

        static int xp(ItemStack host) {
            NBTTagCompound g = gem(host, com.valier.magic.embers.hybrid.ItemKindledCrystal.ID);
            return g == null ? -1 : g.getInteger(SocketHosts.XP);
        }

        @Override
        void step(int t) {
            if (t == 25 || t == 50 || t == 75)
                UxvContent.HEARTH.tick(p, hearthHost, true, SocketPower.power(UxvContent.TIER, 1, 10));
            if (t != 80) return;
            double h = UxvEffects.Hearth.heal(SocketPower.power(UxvContent.TIER, 1, 10));
            int fed = UxvContent.HEARTH.fed - fedStart;
            int expectFed = (int) Math.floor(4 * h / UxvConfig.hearthHpPerFood + 1e-9);
            check(
                Math.abs(UxvContent.HEARTH.healed - healedStart - 4 * h) < 1e-3 && fed == expectFed,
                "four seconds of Hearth: " + (UxvContent.HEARTH.healed - healedStart)
                    + " health and "
                    + fed
                    + " food (one for every "
                    + UxvConfig.hearthHpPerFood
                    + " health)");
            if (scribeTest) {
                ItemStack rune = scribe.getStackInSlot(TileRuneScribe.OUT);
                check(
                    rune != null && rune.getItem() == UxvContent.runeEternity
                        && rune.getItemDamage() == UxvContent.TIER,
                    "the Rune Scribe cut a UXV Rune of Eternity from star matter");
            }
            check(
                !UxvTests.waila(scribe)
                    .isEmpty(),
                "WAILA has lines for the scribe");
            p.inventory.clearInventory(null, -1);
            done();
        }
    }

    // ------------------------------------------------------------------------------------------------ forged
    static final class Forged extends UxvStep {

        Forged() {
            super(974, 904);
        }

        @Override
        public int timeoutTicks() {
            return 100;
        }

        @Override
        void setUp() throws Exception {
            FakePlayer p = player("EmbersUxvForged");
            p.inventory.clearInventory(null, -1);
            p.setPositionAndRotation(x0 + 0.5, 5, z0 + 0.5, 0, 0);
            ToolParts.Core core = ToolParts.core(UxvForged.CORE_CONFLUENCE);
            check(
                core != null && "core_confluence".equals(ToolParts.kindName(UxvForged.CORE_CONFLUENCE))
                    && ToolTraits.effect(UxvForged.TRAIT_CORE) == UxvForged.CORE
                    && ToolTraits.effect(UxvForged.TRAIT_STARMATTER) == UxvForged.STARMATTER_TRAIT
                    && ToolTraits.effect(UxvForged.TRAIT_CONFLUENT) == UxvForged.CONFLUENT_TRAIT,
                "the confluence core is a registered part kind (" + UxvForged.CORE_CONFLUENCE
                    + ") and the UXV traits are registered");
            boolean sm = false, cm = false;
            for (ForgedMaterials.MaterialTrait mt : ForgedMaterials.traits(UxvForged.STARMATTER))
                sm |= UxvForged.TRAIT_STARMATTER.equals(mt.id);
            for (ForgedMaterials.MaterialTrait mt : ForgedMaterials.traits(UxvForged.CONFLUENT))
                cm |= UxvForged.TRAIT_CONFLUENT.equals(mt.id);
            check(sm && cm, "Starmatter Eventide parts carry starmatter, Confluent Magmatter parts confluent");

            // the core carries every other registered trait
            List<String> members = UxvForged.CORE.members();
            java.util.Set<String> coreTraits = new java.util.HashSet<>();
            for (ToolParts.Core c : ToolParts.cores()) coreTraits.add(c.traitId);
            boolean every = !members.contains(UxvForged.TRAIT_CORE);
            int expected = 0;
            for (String id : ToolTraits.ids()) if (!coreTraits.contains(id)) {
                expected++;
                every &= members.contains(id);
            }
            check(
                every && members.size() == expected && members.size() >= 8,
                "the confluence core carries every registered forged trait (" + members.size() + ": " + members + ")");

            String m = UxvForged.metal();
            if (m == null) {
                log("NOTE no metal with tool stats for the Last Hammer here: it is not run");
                done();
                return;
            }
            ItemStack hammer = UxvForged.lastHammer(m);
            if (hammer == null) {
                log("NOTE no forged hammer (LuV) in this build: the Last Hammer is not run");
                done();
                return;
            }
            ToolStats st = ForgedTools.stats(hammer);
            ItemStack head = ForgedTools.part(hammer, ToolParts.HEAD_HAMMER);
            check(
                ForgedTools.kind(hammer) == 4 && hammer.getItem() instanceof com.valier.magic.embers.luv.ItemForgedAoe
                    && head != null
                    && ToolParts.kind(head) == ToolParts.HEAD_HAMMER
                    && UxvForged.hasCore(hammer)
                    && st != null
                    && st.traits.containsKey(UxvForged.TRAIT_CORE)
                    && hammer.getTagCompound()
                        .getBoolean(UxvForged.LAST_HAMMER),
                "the Last Hammer: a forged hammer (head kind 8) of " + ForgedMaterials.displayName(m)
                    + " with the confluence core, harvest level "
                    + (st == null ? -1 : st.harvestLevel));
            double power = st.traits.get(UxvForged.TRAIT_CORE);
            int running = UxvForged.CORE.running(hammer)
                .size();
            check(
                running >= members.size() - st.traits.size() && running > 0,
                "it runs " + running
                    + " traits through the core at power "
                    + Math.round(UxvEffects.Confluence.memberPower(power))
                    + " (capped at "
                    + Math.round(UxvConfig.lastHammerTraitPower)
                    + "; the core's own power "
                    + Math.round(power)
                    + ")");

            // its hooks, capped
            EntityIronGolem golem = new EntityIronGolem(w);
            golem.setPosition(x0 + 0.5, 5, z0 + 2.5);
            w.spawnEntityInWorld(golem);
            long calls0 = UxvForged.CORE.calls;
            float hit = UxvForged.CORE.attack(p, hammer, golem, 10f, power);
            float dig = UxvForged.CORE.breakSpeed(p, hammer, Blocks.stone, 0, 10f, power);
            check(
                hit > 10f && hit <= 10f * (1 + UxvConfig.lastHammerDamageCap) + 1e-3
                    && dig >= 10f
                    && dig <= 10f * (1 + UxvConfig.lastHammerSpeedCap) + 1e-3
                    && UxvForged.CORE.calls - calls0 == 2L * running,
                "a blow of 10 on an iron golem lands as " + hit
                    + ", mining speed 10 becomes "
                    + dig
                    + " (both capped)");
            java.util.ArrayList<ItemStack> drops = new java.util.ArrayList<>();
            drops.add(new ItemStack(Blocks.cobblestone));
            BlockEvent.HarvestDropsEvent he = new BlockEvent.HarvestDropsEvent(
                x0,
                4,
                z0,
                w,
                Blocks.stone,
                0,
                0,
                1f,
                drops,
                p,
                false);
            calls0 = UxvForged.CORE.calls;
            UxvForged.CORE.harvest(p, hammer, he, power);
            UxvForged.CORE.tick(p, hammer, false, power);
            check(
                UxvForged.CORE.calls - calls0 == 2L * running && !drops.isEmpty(),
                "its harvest and tick hooks run every trait (" + drops.get(0)
                    .getDisplayName() + " dropped)");
            p.inventory.mainInventory[0] = hammer;
            p.inventory.currentItem = 0;
            PlayerEvent.BreakSpeed bs = new PlayerEvent.BreakSpeed(p, Blocks.stone, 0, 10f, x0, 4, z0);
            MinecraftForge.EVENT_BUS.post(bs);
            check(bs.newSpeed >= 10f, "through the Forge event too (mining speed 10 -> " + bs.newSpeed + ")");
            List<String> tip = new ArrayList<>();
            UxvForged.CORE.tooltip(hammer, power, tip);
            check(!tip.isEmpty(), "the core's tooltip: " + (tip.isEmpty() ? "-" : tip.get(0)));
            golem.setDead();

            // the core alone fits any forged tool
            String plain = ForgedMaterials.known("Titanium") ? "Titanium" : "Steel";
            ItemStack pickaxe = ForgedTools.make(ToolParts.HEAD_PICKAXE, plain, plain, plain);
            ItemStack back = ForgedTools.swap(pickaxe, UxvForged.core(m));
            check(
                back == null && UxvForged.hasCore(pickaxe)
                    && ForgedTools.stats(pickaxe).traits.containsKey(UxvForged.TRAIT_CORE),
                "the core fits a forged " + ForgedMaterials.displayName(plain) + " pickaxe as a part it lacked");
            List<GTRecipe> made = UxvTests.recipes(hammer.getItem(), -1);
            boolean recipe = false;
            for (GTRecipe r : made) recipe |= r.mOutputs[0].hasTagCompound() && r.mOutputs[0].getTagCompound()
                .getBoolean(UxvForged.LAST_HAMMER);
            check(recipe, "the Last Hammer is made whole in a UXV assembler");

            // the age's alloys, when in the pack
            if (ForgedMaterials.known(UxvForged.CONFLUENT)) {
                ItemStack c = ForgedTools
                    .make(ToolParts.HEAD_HAMMER, UxvForged.CONFLUENT, UxvForged.CONFLUENT, UxvForged.CONFLUENT);
                ToolStats cs = c == null ? null : ForgedTools.stats(c);
                check(
                    cs != null && cs.traits.containsKey(UxvForged.TRAIT_CONFLUENT) && cs.harvestLevel >= 9,
                    "a Confluent Magmatter hammer: harvest level " + (cs == null ? -1 : cs.harvestLevel)
                        + ", the confluent trait");
            } else log("NOTE Confluent Magmatter (Sorcery's Werkstoff) isn't in this pack: its parts are not tested");
            if (ForgedMaterials.known(UxvForged.STARMATTER)) {
                ItemStack s = ForgedTools
                    .make(ToolParts.HEAD_PICKAXE, UxvForged.STARMATTER, UxvForged.STARMATTER, UxvForged.STARMATTER);
                ToolStats ss = s == null ? null : ForgedTools.stats(s);
                check(
                    ss != null && ss.traits.containsKey(UxvForged.TRAIT_STARMATTER),
                    "a Starmatter Eventide pickaxe carries the starmatter trait");
            } else log("NOTE Starmatter Eventide (Sorcery's Werkstoff) isn't in this pack: its parts are not tested");
            p.inventory.clearInventory(null, -1);
            done();
        }
    }

}
