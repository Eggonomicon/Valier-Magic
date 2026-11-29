package com.valier.magic.embers.test;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;

import com.valier.magic.compat.ValierTweaks;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.bridge.TileEmberPrism;
import com.valier.magic.embers.bridge.TileStarfireHearth;
import com.valier.magic.embers.hybrid.HybridContent;
import com.valier.magic.embers.hybrid.HybridEffects;
import com.valier.magic.embers.hybrid.TileDawnstoneAnvil;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.embers.hybrid.TileSocketingTable;
import com.valier.magic.embers.tile.TileInventory;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketTypes;
import com.valier.magic.sorcery.SorceryItems;
import com.valier.magic.sorcery.item.ItemRockCrystal;
import com.valier.magic.test.SelfTests;

import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;

/**
 * {@code embers.hybrids}: batch 1 (Steam/LV). The Dawnstone Anvil prepares and tempers a host by hammer; the Socketing
 * Table (fed ember, starlight pulled from an Ember Prism) raises a socket with a Fitted Socket Frame, sockets an LV
 * augment, and with redstone takes it out again, each for both energies; the Starfire Hearth kindles a Rock Crystal
 * (crystal stats kept, used as socket stats); the Rune Scribe cuts a steel Rune of Haste; Haste, Warding and the
 * Hearthfire set work through the real events; a Valier pipe takes the table's output; idle machines sleep. Chunk 740,
 * 600.
 */
final class EmbersHybridTests {

    private EmbersHybridTests() {}

    static void register() {
        SelfTests.register("embers.hybrids", Hybrids::new);
    }

    static final class Hybrids extends EmbersStep {

        TileSocketingTable table;
        TileEmberPrism prism, prism2;
        TileStarfireHearth hearth;
        TileRuneScribe scribe;
        TileDawnstoneAnvil anvil;
        IInventory chest;
        FakePlayer p;
        ItemStack crystal;
        double ember0;
        boolean pipes;

        Hybrids() {
            super(740, 600);
        }

        @Override
        public int timeoutTicks() {
            return 600;
        }

        @Override
        void setUp() throws Exception {
            p = player("EmbersHybrids");
            // Dawnstone Anvil: prepare and temper by hammer
            put(x0 + 6, 5, z0 - 5, Content.dawnstoneAnvil, 0);
            anvil = tile(x0 + 6, 5, z0 - 5, TileDawnstoneAnvil.class);
            p.inventory.currentItem = 0;
            p.inventory.mainInventory[0] = new ItemStack(Items.iron_sword);
            TileInventory.handClick(w, x0 + 6, 5, z0 - 5, p);
            p.inventory.mainInventory[0] = new ItemStack(Content.ancientMotiveCore);
            TileInventory.handClick(w, x0 + 6, 5, z0 - 5, p);
            p.inventory.mainInventory[0] = new ItemStack(Content.tinkerHammer);
            check(
                anvil.use(p) && SocketHosts.hasHeat(anvil.getStackInSlot(0)),
                "anvil: sword + Ancient Motive Core + hammer = it takes heat");
            ItemStack sword = anvil.getStackInSlot(0);
            p.inventory.mainInventory[0] = new ItemStack(Content.crystalEmber, 3);
            TileInventory.handClick(w, x0 + 6, 5, z0 - 5, p);
            p.inventory.mainInventory[0] = new ItemStack(Content.tinkerHammer);
            check(!anvil.use(p), "no tempering before its heat is full");
            SocketHosts.addHeat(sword, SocketHosts.heatToTemper(0));
            check(
                anvil.use(p) && SocketHosts.level(sword) == 1 && anvil.getStackInSlot(1).stackSize == 2,
                "full heat + hammer: level 1, one Ember Crystal used");
            p.inventory.mainInventory[0] = null;

            // Socketing Table, starlight from an Ember Prism beside it
            put(x0, 5, z0, Content.socketingTable, 0);
            put(x0 + 1, 5, z0, Content.emberPrism, 0);
            table = tile(x0, 5, z0, TileSocketingTable.class);
            prism = tile(x0 + 1, 5, z0, TileEmberPrism.class);
            prism.addEmber(3200, false); // 100 starlight
            table.addEmber(5000, false);
            ember0 = table.getEmber();
            ItemStack pick = new ItemStack(Items.iron_pickaxe);
            SocketHosts.enableHeat(pick);
            SocketHosts.addHeat(pick, SocketHosts.heatToTemper(0));
            SocketHosts.temper(pick);
            table.setInventorySlotContents(TileSocketingTable.HOST, pick);
            table.setInventorySlotContents(TileSocketingTable.PART, new ItemStack(Content.socketFrame, 1, 1));
            table.wake();

            // Starfire Hearth kindles a Rock Crystal
            put(x0 + 3, 5, z0 + 3, Content.starfireHearth, 0);
            hearth = tile(x0 + 3, 5, z0 + 3, TileStarfireHearth.class);
            hearth.addEmber(EmbersConfig.kindleEmber + 100, false);
            crystal = ItemRockCrystal
                .withProps(new ItemStack(SorceryItems.rockCrystal), new ItemRockCrystal.Props(280, 72, 40));
            check(
                hearth.canInsertItem(TileStarfireHearth.CRYSTAL, crystal, 1),
                "the Hearth takes a Rock Crystal from pipes");
            hearth.setInventorySlotContents(TileStarfireHearth.CRYSTAL, crystal.copy());
            hearth.wake();

            // Rune Scribe cuts a steel Rune of Haste
            put(x0 - 4, 5, z0 + 3, Content.runeScribe, 0);
            put(x0 - 3, 5, z0 + 3, Content.emberPrism, 0);
            scribe = tile(x0 - 4, 5, z0 + 3, TileRuneScribe.class);
            prism2 = tile(x0 - 3, 5, z0 + 3, TileEmberPrism.class);
            prism2.addEmber(3200, false);
            scribe.addEmber(2000, false);
            ItemStack plates = GTOreDictUnificator.get(OrePrefixes.plate, Materials.Steel, 2);
            check(plates != null && TileRuneScribe.tierOf(plates) == 1, "a GT steel plate makes an LV rune");
            scribe.setInventorySlotContents(TileRuneScribe.PLATE, plates);
            scribe.setInventorySlotContents(TileRuneScribe.STENCIL, new ItemStack(Content.runeStencil, 1, 1));
            scribe.wake();

            // a Valier item pipe takes the table's finished host into a chest
            if (ValierTweaks.loaded()) {
                TileEntity pipe = ValierTweaks.pipe(w, x0, 6, z0, false, 0, EmbersIntegrationTests.OWNER);
                placed.add(new int[] { x0, 6, z0 });
                put(x0, 7, z0, Blocks.chest, 0);
                chest = (IInventory) w.getTileEntity(x0, 7, z0);
                pipes = ValierTweaks.face(pipe, ForgeDirection.DOWN, "EXTRACT", null, 0)
                    && ValierTweaks.face(pipe, ForgeDirection.UP, "INSERT", null, 0);
                check(pipes, "a Valier item pipe joins the Socketing Table (Pull) and a chest");
            } else log("Valier Tweaks is not loaded: no pipe check");
        }

        ItemStack inChest() {
            if (chest == null) return null;
            for (int i = 0; i < chest.getSizeInventory(); i++) {
                ItemStack s = chest.getStackInSlot(i);
                if (s != null && SocketHosts.hasHeat(s)) {
                    chest.setInventorySlotContents(i, null);
                    return s;
                }
            }
            return null;
        }

        ItemStack hostOut;

        @Override
        void step(int t) {
            if (t == 60) {
                // frame done: the pipe (or we) take it
                hostOut = pipes ? inChest() : table.getStackInSlot(TileSocketingTable.OUT);
                if (!pipes) table.setInventorySlotContents(TileSocketingTable.OUT, null);
                check(
                    table.raised == 1 && hostOut != null && SocketHosts.highestSocketTier(hostOut) == 1,
                    "the table raised a socket to LV with a Fitted Socket Frame"
                        + (pipes ? ", and the pipe took the host out" : ""));
                double cost = TileSocketingTable.emberCost(1) * 2;
                check(
                    Math.abs(ember0 - table.getEmber() - cost) < 1e-6,
                    "it cost " + cost + " ember (" + (ember0 - table.getEmber()) + ")");
                check(table.getStackInSlot(TileSocketingTable.PART) == null, "the frame was used up");
                if (hostOut == null) {
                    done();
                    return;
                }
                table.setInventorySlotContents(TileSocketingTable.HOST, hostOut);
                table.setInventorySlotContents(TileSocketingTable.PART, new ItemStack(Content.superheater, 1, 1));
                table.wake();
            }
            if (t == 120) {
                hostOut = pipes ? inChest() : table.getStackInSlot(TileSocketingTable.OUT);
                if (!pipes) table.setInventorySlotContents(TileSocketingTable.OUT, null);
                check(
                    table.socketed == 1 && hostOut != null
                        && SocketHosts.gems(hostOut)
                            .size() == 1
                        && SocketHosts.tierOf(new ItemStack(Content.superheater, 1, 1)) == 1,
                    "the table socketed an LV Superheater into the LV socket");
                if (hostOut == null) {
                    done();
                    return;
                }
                put(x0 - 1, 5, z0, Blocks.redstone_block, 0); // redstone: take out
                table.setInventorySlotContents(TileSocketingTable.HOST, hostOut);
                table.wake();
            }
            if (t == 180) {
                ItemStack back = table.getStackInSlot(TileSocketingTable.REMOVED);
                if (back == null && chest != null) for (int i = 0; i < chest.getSizeInventory(); i++) {
                    ItemStack s = chest.getStackInSlot(i);
                    if (s != null && s.getItem() == Content.superheater) back = s;
                }
                check(
                    table.removed == 1 && back != null
                        && back.getItem() == Content.superheater
                        && back.getItemDamage() == 1,
                    "with redstone the table took the Superheater out again");
                check(
                    prism.getStarlight() < 100,
                    "starlight came from the Ember Prism (" + prism.getStarlight() + " left)");

                // Kindled Crystal
                ItemStack k = hearth.getStackInSlot(TileStarfireHearth.KINDLED);
                check(
                    hearth.kindled == 1 && k != null && k.getItem() == Content.kindledCrystal,
                    "the Starfire Hearth kindled the Rock Crystal");
                if (k != null) {
                    ItemRockCrystal.Props pr = ItemRockCrystal.get(k);
                    check(
                        pr.size == 280 && pr.purity == 72 && pr.cut == 40,
                        "it kept the crystal's size, purity and cut");
                    // one with no rolled properties (NEI, the creative menu) counts as the lowest roll, no crash
                    ItemStack plain = new ItemStack(Content.kindledCrystal);
                    java.util.List<String> tip = new java.util.ArrayList<>();
                    boolean ok;
                    try {
                        // through the class itself: the server strips vanilla's client-only Item.addInformation
                        com.valier.magic.embers.hybrid.ItemKindledCrystal kc = (com.valier.magic.embers.hybrid.ItemKindledCrystal) plain
                            .getItem();
                        kc.addInformation(plain, null, tip, false);
                        ok = !tip.isEmpty() && kc.xpKeptOnTemper(plain) == 0.25;
                    } catch (RuntimeException ex) {
                        ok = false;
                    }
                    check(
                        ok,
                        "a Kindled Crystal with no rolled properties has a tooltip and counts as the lowest roll");
                    check(
                        SocketTypes.of(k) == HybridContent.kindled && SocketHosts.tierOf(k) == 1,
                        "it is an LV socketable");
                    // Hearthfire: Steam Superheater + Kindled Crystal on one host
                    ItemStack pk = new ItemStack(Items.iron_pickaxe);
                    SocketHosts.enableHeat(pk);
                    for (int lv = 0; lv < 2; lv++) {
                        SocketHosts.addHeat(pk, SocketHosts.heatToTemper(lv));
                        SocketHosts.temper(pk);
                    }
                    SocketHosts.raiseSocket(pk, 1);
                    boolean in = SocketHosts.insert(pk, k)
                        && SocketHosts.insert(pk, new ItemStack(Content.superheater));
                    double q = SocketHosts.gems(pk)
                        .get(0).quality;
                    check(in && Math.abs(q - 1.2) < 1e-9, "socketed with quality 1.2 from its size (" + q + ")");
                    boolean set = false;
                    for (SocketHosts.Active a : SocketHosts.effects(pk))
                        if (a.set == HybridContent.hearthfire) set = true;
                    check(set, "Superheater + Kindled Crystal = the Hearthfire set");
                    int h0 = SocketHosts.heat(pk);
                    SocketHosts.addHeat(pk, 10);
                    double kp = SocketHosts.powerByType(pk)
                        .get(HybridContent.kindled);
                    long expect = Math.round(10 * (1 + 0.15 * kp) * 1.5);
                    check(
                        SocketHosts.heat(pk) - h0 == expect,
                        "heat from use x (1 + 0.15 x power) x 1.5 = " + expect
                            + " ("
                            + (SocketHosts.heat(pk) - h0)
                            + ")");
                }

                // Rune of Haste
                ItemStack rune = scribe.getStackInSlot(TileRuneScribe.OUT);
                check(
                    scribe.cut == 1 && rune != null && rune.getItem() == Content.runeHaste && rune.getItemDamage() == 1,
                    "the Rune Scribe cut an LV Rune of Haste from 2 steel plates");
                check(scribe.getStackInSlot(TileRuneScribe.STENCIL) != null, "the stencil stays");
                if (rune != null) {
                    ItemStack pk = new ItemStack(Items.iron_pickaxe);
                    SocketHosts.enableHeat(pk);
                    SocketHosts.addHeat(pk, SocketHosts.heatToTemper(0));
                    SocketHosts.temper(pk);
                    SocketHosts.raiseSocket(pk, 1);
                    SocketHosts.insert(pk, rune);
                    p.inventory.mainInventory[0] = pk;
                    double pw = SocketHosts.powerByType(pk)
                        .get(HybridContent.haste);
                    // other mods may change the event's speed first: compare with the same pick without the rune
                    PlayerEvent.BreakSpeed ev = new PlayerEvent.BreakSpeed(p, Blocks.dirt, 0, 4f, x0, 5, z0);
                    MinecraftForge.EVENT_BUS.post(ev);
                    p.inventory.mainInventory[0] = new ItemStack(Items.iron_pickaxe);
                    PlayerEvent.BreakSpeed base = new PlayerEvent.BreakSpeed(p, Blocks.dirt, 0, 4f, x0, 5, z0);
                    MinecraftForge.EVENT_BUS.post(base);
                    if (base.newSpeed > 0) check(
                        Math.abs(ev.newSpeed / base.newSpeed - (1 + 0.1 * pw)) < 1e-4,
                        String.format(
                            "Haste: mining speed %.2f -> %.2f (x%.2f)",
                            base.newSpeed,
                            ev.newSpeed,
                            1 + 0.1 * pw));
                    else {
                        float direct = HybridContent.haste.effect.breakSpeed(p, pk, Blocks.dirt, 0, 4f, pw);
                        log("another mod set this fake player's mining speed to 0; checking the effect directly");
                        check(
                            Math.abs(direct - 4f * (1 + 0.1 * pw)) < 1e-4,
                            String.format("Haste: mining speed 4.0 -> %.2f", direct));
                    }
                    p.inventory.mainInventory[0] = null;
                }
                // Rune of Warding on armour
                ItemStack chestplate = new ItemStack(Items.iron_chestplate);
                SocketHosts.enableHeat(chestplate);
                SocketHosts.addHeat(chestplate, SocketHosts.heatToTemper(0));
                SocketHosts.temper(chestplate);
                SocketHosts.raiseSocket(chestplate, 1);
                SocketHosts.insert(chestplate, new ItemStack(Content.runeWarding, 1, 1));
                p.inventory.armorInventory[2] = chestplate;
                LivingHurtEvent hurt = new LivingHurtEvent(p, DamageSource.cactus, 10f);
                MinecraftForge.EVENT_BUS.post(hurt);
                double wp = SocketHosts.powerByType(chestplate)
                    .get(HybridContent.warding);
                check(
                    Math.abs(hurt.ammount - 10 * (1 - HybridEffects.Warding.reduction(wp))) < 1e-4,
                    String.format("Warding: 10 damage -> %.2f", hurt.ammount));
                p.inventory.armorInventory[2] = null;

                // idle machines sleep
                w.setBlockToAir(x0 - 1, 5, z0);
                table.setInventorySlotContents(TileSocketingTable.REMOVED, null);
            }
            if (t == 220) {
                check(
                    !MagicScheduler.INSTANCE.isScheduled(w, anvil) && !MagicScheduler.INSTANCE.isScheduled(w, table),
                    "the anvil and the idle table sleep");
                done();
            }
        }
    }
}
