package com.valier.magic.embers.luv;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.living.LivingDeathEvent;

import com.valier.magic.config.MagicConfig;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.augment.ItemAugment;
import com.valier.magic.embers.confluence.ConfluenceTier;
import com.valier.magic.embers.confluence.TileCelestialSocketingAltar;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.hybrid.ItemRune;
import com.valier.magic.embers.hybrid.ItemRuneStencil;
import com.valier.magic.embers.hybrid.ItemSocketFrame;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.embers.hybrid.TileSocketingTable;
import com.valier.magic.embers.item.ItemEmberJar;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketKind;
import com.valier.magic.socket.SocketPower;
import com.valier.magic.socket.SocketType;
import com.valier.magic.socket.SocketTypes;

import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;

/**
 * {@code embers.luv.gear} (chunk 764, 610): the LuV socketables are registered and every LuV assembly-line and
 * assembler recipe exists (socket frame, reactor, augments, charger, cartridge, the augments raised to LuV); the
 * Celestial Socketing Altar raises a socket to LuV (socket tier VII) with the tier-6 frame, and a host of tier 6
 * reaches 7 sockets; the Rune Scribe cuts a Rune of Phasing from HSS-G; each effect called directly: the Cinder Jet
 * (its burst, ember, cooldown, burst cap and height cap), the Inflictor Gem (the chosen kind only, cycled with use),
 * the Rune of Phasing (the window after a big hit, then its cooldown) and the Rune of Rebirth (a death turned away
 * by its death-event handler, then its cooldown, never against the void).
 */
final class LuvGearTests {

    private LuvGearTests() {}

    static final class Gear extends LuvStep {

        FakePlayer p;
        TileCelestialSocketingAltar altar;
        TileRuneScribe scribe;
        ItemStack armour;
        double power;
        long phaseStart;

        Gear() {
            super(764, 610);
        }

        @Override
        public int timeoutTicks() {
            return 300;
        }

        ItemStack jar(double ember) {
            ItemStack j = new ItemStack(Content.emberJar);
            ((ItemEmberJar) Content.emberJar).addEmber(j, ember, false);
            p.inventory.mainInventory[8] = j;
            return j;
        }

        static double jarEmber(ItemStack j) {
            return ((ItemEmberJar) Content.emberJar).getEmber(j);
        }

        static boolean hasOutput(Iterable<GTRecipe> recipes, Item item, int meta) {
            for (GTRecipe r : recipes) {
                if (r.mOutputs == null) continue;
                for (ItemStack o : r.mOutputs)
                    if (o != null && o.getItem() == item && (meta < 0 || o.getItemDamage() == meta)) return true;
            }
            return false;
        }

        static boolean assemblyLine(Item item, int meta) {
            for (GTRecipe.RecipeAssemblyLine r : GTRecipe.RecipeAssemblyLine.sAssemblylineRecipes)
                if (r.mOutput != null && r.mOutput.getItem() == item && r.mOutput.getItemDamage() == meta) return true;
            return false;
        }

        @Override
        void setUp() throws Exception {
            p = player("EmbersLuv");
            p.inventory.clearInventory(null, -1);

            // registries
            String[] ids = { "embers.cinder_jet", "embers.inflictor_gem", "embers.rune_phasing",
                "embers.rune_rebirth" };
            int ok = 0;
            for (String id : ids) {
                SocketType ty = SocketTypes.get(id);
                if (ty != null && ty.kind == (id.contains("rune") ? SocketKind.RUNE : SocketKind.AUGMENT)) ok++;
            }
            check(ok == 4, "the two LuV augments and two HSS-G runes are registered (" + ok + ")");
            check(
                ItemAugment.CRAFTED_TIERS >= 7 && ItemRune.maxTier >= 6
                    && ItemSocketFrame.CRAFTED.contains(6)
                    && Integer.valueOf(6)
                        .equals(TileRuneScribe.PLATES.get("plateHSSG")),
                "augments reach LuV, runes HSS-G (plateHSSG = 6), and the tier-6 Socket Frame is listed");

            // recipes: the assembly line (frame, reactor, LuV augments), the LuV assembler (charger, cartridge, raises)
            boolean line = assemblyLine(Content.socketFrame, 6)
                && assemblyLine(Item.getItemFromBlock(LuvContent.dawnReactor), 0)
                && assemblyLine(LuvContent.cinderJet, 6)
                && assemblyLine(LuvContent.inflictorGem, 6);
            check(line, "assembly-line recipes for the tier-6 frame, the Dawn Reactor and both LuV augments");
            Iterable<GTRecipe> asm = RecipeMaps.assemblerRecipes.getAllRecipes();
            boolean machines = hasOutput(asm, Item.getItemFromBlock(LuvContent.emberCharger), -1)
                && hasOutput(asm, LuvContent.emberCartridge, -1);
            check(machines, "LuV assembler recipes for the Ember Charger and the Ember Cartridge");
            int raised = 0, raisable = 0;
            for (SocketType t : SocketTypes.all()) {
                if (t.kind != SocketKind.AUGMENT || !(t.item instanceof ItemAugment a)
                    || !"embers".equals(t.school())
                    || a.firstTier > 5) continue;
                raisable++;
                if (hasOutput(asm, a, 6)) raised++;
                else log("  no LuV raise for " + new ItemStack(a, 1, 6).getDisplayName());
            }
            check(
                raisable >= 10 && raised == raisable,
                "every Embers augment is raised to LuV in the assembler (" + raised + " of " + raisable + ")");

            // socket tier VII at the Celestial Socketing Altar
            put(x0 - 6, 5, z0 - 6, ConfluenceTier.celestialAltar, 0);
            altar = tile(x0 - 6, 5, z0 - 6, TileCelestialSocketingAltar.class);
            altar.setInventorySlotContents(TileSocketingTable.HOST, host(new ItemStack(Items.diamond_pickaxe), 2));
            altar.setInventorySlotContents(TileSocketingTable.PART, new ItemStack(Content.socketFrame, 1, 6));
            altar.addEmber(64000, false);
            altar.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(3200, false);
            altar.wake();

            // the Rune Scribe: HSS-G plates and the Phasing stencil
            put(x0 - 3, 5, z0 - 6, Content.runeScribe, 0);
            scribe = tile(x0 - 3, 5, z0 - 6, TileRuneScribe.class);
            scribe.addEmber(8000, false);
            scribe.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(400, false);
            ItemStack hssg = GTOreDictUnificator.get(OrePrefixes.plate, Materials.HSSG, 2);
            check(hssg != null && TileRuneScribe.tierOf(hssg) == 6, "a GT HSS-G plate makes a LuV rune");
            ItemStack rune = ItemRuneStencil
                .runeOf(new ItemStack(Content.runeStencil, 1, LuvContent.stencilPhasing), 6);
            check(
                rune != null && rune.getItem() == LuvContent.runePhasing && rune.getItemDamage() == 6,
                "the Phasing stencil cuts a LuV rune");
            scribe.setInventorySlotContents(TileRuneScribe.PLATE, hssg);
            scribe.setInventorySlotContents(
                TileRuneScribe.STENCIL,
                new ItemStack(Content.runeStencil, 1, LuvContent.stencilPhasing));
            scribe.wake();

            // a host of tier 6 reaches 7 sockets once one is raised to LuV
            String m = LuvContent.headMaterial();
            ItemStack head = ToolParts.make(ToolParts.HEAD_HAMMER, m);
            head.getTagCompound()
                .setInteger(ToolParts.GRADE, 2);
            ItemStack big = ForgedTools
                .assemble(head, ToolParts.make(ToolParts.BINDING, m), ToolParts.make(ToolParts.HANDLE, m));
            int ht = big == null ? -1 : SocketHosts.hostTier(big);
            if (big != null && ht >= 6) {
                host(big, 2);
                SocketHosts.raiseSocket(big, 6);
                for (int lv = 2; lv < 7; lv++) {
                    SocketHosts.addHeat(big, SocketHosts.heatToTemper(lv));
                    SocketHosts.temper(big);
                }
                check(
                    SocketHosts.slots(big) == Math.min(7, MagicConfig.socketMaxSlots)
                        && SocketHosts.maxSlots(big) == Math.min(1 + ht, MagicConfig.socketMaxSlots),
                    "a twice-folded " + m
                        + " hammer (host tier "
                        + ht
                        + ") opens "
                        + SocketHosts.slots(big)
                        + " sockets with a LuV socket");
            } else log("NOTE no tier-6 host from " + m + " (host tier " + ht + "): 7 sockets not checked");

            power = SocketPower.power(6, 1, 3); // a LuV socketable in a diamond host
            cinderJet();
            inflictor();
            // Rune of Phasing: a big hit opens the window (checked over the next ticks)
            armour = host(new ItemStack(Items.diamond_chestplate), 1);
            LuvContent.PHASING.reset(p);
            p.setHealth(p.getMaxHealth());
            phaseStart = w.getTotalWorldTime();
            int phased = LuvContent.PHASING.phased;
            float big1 = LuvContent.PHASING.defend(p, armour, DamageSource.generic, 10, power);
            check(
                big1 == 10 && LuvContent.PHASING.phased == phased + 1,
                "Rune of Phasing: a 10-damage hit lands and opens the window");
            rebirth();
        }

        void cinderJet() {
            LuvEffects.CinderJet jet = LuvContent.JET;
            jet.reset(p);
            ItemStack host = host(new ItemStack(Items.diamond_sword), 1);
            ItemStack j = jar(1000);
            // standing on the test world's ground (y 3)
            p.setPosition(x0 + 0.5, 4, z0 + 0.5);
            p.onGround = true;
            p.motionY = 0;
            int before = jet.bursts;
            jet.use(p, host, power);
            boolean burst = jet.bursts == before + 1 && Math.abs(p.motionY - LuvEffects.CinderJet.lift(power)) < 1e-9
                && Math.abs(jarEmber(j) - (1000 - LuvConfig.jetEmber)) < 1e-6;
            jet.use(p, host, power);
            check(
                burst && jet.bursts == before + 1,
                "Cinder Jet: a burst of " + String.format("%.2f", LuvEffects.CinderJet.lift(power))
                    + " for "
                    + Math.round(LuvConfig.jetEmber)
                    + " ember, then a cooldown");
            // the burst cap: no cooldown for the check, in the air two blocks up
            int cd = LuvConfig.jetCooldown;
            try {
                LuvConfig.jetCooldown = 0;
                jet.reset(p);
                p.setPosition(x0 + 0.5, 6, z0 + 0.5);
                p.onGround = false;
                int b0 = jet.bursts;
                for (int i = 0; i < LuvConfig.jetBursts + 2; i++) jet.use(p, host, power);
                check(
                    jet.bursts - b0 == LuvConfig.jetBursts,
                    "at most " + LuvConfig.jetBursts + " bursts before landing (" + (jet.bursts - b0) + ")");
                p.onGround = true;
                jet.tick(p, host, false, power);
                p.onGround = false;
                int b1 = jet.bursts;
                jet.use(p, host, power);
                check(jet.bursts == b1 + 1, "landing gives them back");
                // the height cap: high in the air, no burst and no ember taken
                jet.reset(p);
                p.setPosition(x0 + 0.5, 4 + LuvEffects.CinderJet.maxHeight(power) + 6, z0 + 0.5);
                double e0 = jarEmber(j);
                int b2 = jet.bursts;
                jet.use(p, host, power);
                check(
                    jet.bursts == b2 && Math.abs(jarEmber(j) - e0) < 1e-9,
                    "no burst more than " + LuvEffects.CinderJet.maxHeight(power) + " blocks above the ground");
            } finally {
                LuvConfig.jetCooldown = cd;
                jet.reset(p);
                p.setPosition(x0 + 0.5, 4, z0 + 0.5);
                p.onGround = true;
                p.motionX = p.motionY = p.motionZ = 0;
                p.fallDistance = 0;
                p.inventory.mainInventory[8] = null;
            }
        }

        void inflictor() {
            LuvEffects.InflictorGem gem = LuvContent.INFLICTOR;
            ItemStack chest = host(new ItemStack(Items.diamond_chestplate), 1);
            EntityZombie z = new EntityZombie(w);
            DamageSource melee = DamageSource.causeMobDamage(z);
            float cut = gem.defend(p, chest, melee, 10, power);
            float fire = gem.defend(p, chest, DamageSource.inFire, 10, power);
            double r = LuvEffects.InflictorGem.resist(power);
            check(
                LuvEffects.InflictorGem.chosen(chest) == 0 && Math.abs(cut - 10 * (1 - r)) < 1e-4 && fire == 10,
                "Inflictor Gem: melee chosen, " + Math.round(100 * r) + "% less melee damage, fire as usual");
            gem.use(p, chest, power); // melee -> projectiles
            gem.use(p, chest, power); // too soon: no change
            check(
                LuvEffects.InflictorGem.chosen(chest) == 1 && gem.defend(p, chest, melee, 10, power) == 10,
                "use picks the next kind (projectiles): melee hurts as usual again");
            LuvEffects.InflictorGem.choose(chest, 2);
            check(
                gem.defend(p, chest, DamageSource.inFire, 10, power) < 10
                    && gem.defend(p, chest, DamageSource.outOfWorld, 10, power) == 10
                    && LuvEffects.InflictorGem.kindOf(DamageSource.fall) == 5,
                "fire chosen: fire resisted, the void never");
        }

        void rebirth() {
            ItemStack chest = host(new ItemStack(Items.diamond_chestplate), 1);
            SocketHosts.raiseSocket(chest, 6);
            boolean in = SocketHosts.insert(chest, new ItemStack(LuvContent.runeRebirth, 1, 6));
            p.inventory.armorInventory[2] = chest;
            LuvEffects.Rebirth.clear(p);
            check(in && LuvEvents.rebirthPower(p) > 0, "a Rune of Rebirth socketed into worn armour");
            int before = LuvContent.REBIRTH.reborn;
            check(!LuvEvents.rebirth(p, DamageSource.outOfWorld), "it never turns away the void");
            p.setHealth(0f);
            // the handler itself, not the whole bus: other mods would see a fake player die
            LivingDeathEvent death = new LivingDeathEvent(p, DamageSource.generic);
            LuvEvents.INSTANCE.onDeath(death);
            boolean cancelled = death.isCanceled();
            check(
                cancelled && LuvContent.REBIRTH.reborn == before + 1 && Math.abs(p.getHealth() - 2f) < 1e-6,
                "Rune of Rebirth: a death is turned away by its death-event handler, at one heart");
            p.setHealth(0f);
            check(
                !LuvEvents.rebirth(p, DamageSource.generic) && LuvEffects.Rebirth.readyAt(p) > w.getTotalWorldTime(),
                "then it rests " + Math.round(LuvEffects.Rebirth.cooldown(LuvEvents.rebirthPower(p)) / 1200.0)
                    + " minutes (kept on the player)");
            p.setHealth(p.getMaxHealth());
            LuvEffects.Rebirth.clear(p);
            p.inventory.armorInventory[2] = null;
        }

        @Override
        void step(int t) {
            long now = w.getTotalWorldTime();
            if (t == 3) {
                float small = LuvContent.PHASING.defend(p, armour, DamageSource.generic, 3, power);
                check(
                    now > phaseStart && small == 0 && LuvContent.PHASING.phasing(p, now),
                    "inside the window a hit does nothing");
            }
            if (t == LuvEffects.Phasing.ticks(power) + 6) {
                int phased = LuvContent.PHASING.phased;
                float small = LuvContent.PHASING.defend(p, armour, DamageSource.generic, 3, power);
                float again = LuvContent.PHASING.defend(p, armour, DamageSource.generic, 10, power);
                check(
                    small == 3 && again == 10 && LuvContent.PHASING.phased == phased,
                    "after " + LuvEffects.Phasing.ticks(power)
                        + " ticks hits land, and a big one opens no window for "
                        + LuvConfig.phasingCooldown
                        + " ticks");
                LuvContent.PHASING.reset(p);
            }
            if (t == 80) {
                ItemStack out = altar.getStackInSlot(TileSocketingTable.OUT);
                check(
                    altar.raised == 1 && out != null && SocketHosts.highestSocketTier(out) == 6,
                    "the tier-6 Socket Frame raised a socket to LuV (socket tier VII) at the Celestial Socketing Altar");
                ItemStack rune = scribe.getStackInSlot(TileRuneScribe.OUT);
                check(
                    rune != null && rune.getItem() == LuvContent.runePhasing && rune.getItemDamage() == 6,
                    "the Rune Scribe cut a LuV Rune of Phasing from HSS-G");
                p.inventory.clearInventory(null, -1);
                done();
            }
        }
    }
}
