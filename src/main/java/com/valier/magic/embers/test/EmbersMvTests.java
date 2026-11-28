package com.valier.magic.embers.test;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.monster.EntitySpider;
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
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

import com.valier.magic.compat.ValierTweaks;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.EmbersConfig;
import com.valier.magic.embers.augment.CasterOrbEffect;
import com.valier.magic.embers.bridge.TileEmberPrism;
import com.valier.magic.embers.entity.EntityEmberBolt;
import com.valier.magic.embers.hybrid.HybridContent;
import com.valier.magic.embers.hybrid.HybridEffects;
import com.valier.magic.embers.hybrid.TileDawnstoneAnvil;
import com.valier.magic.embers.hybrid.TileRuneScribe;
import com.valier.magic.embers.hybrid.TileSocketingTable;
import com.valier.magic.embers.hybrid.TileStarforge;
import com.valier.magic.embers.item.ItemEmberJar;
import com.valier.magic.embers.tile.TileCopperCell;
import com.valier.magic.energy.starlight.IStarlightStorage;
import com.valier.magic.energy.starlight.StarlightApi;
import com.valier.magic.perf.MagicScheduler;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.sorcery.item.ItemRockCrystal;
import com.valier.magic.test.SelfTests;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.util.GTOreDictUnificator;

/**
 * {@code embers.mv}: batch 2 (MV). The anvil stops at level 2; the Starforge tempers levels 2 -> 3 and 3 -> 4 for both
 * energies and refuses level 4; a Tuned Socket Frame raises a socket to MV; a frame alone with a socketable raises it
 * a tier keeping its NBT (a Kindled Crystal's stats, a Superheater's grade); the Rune Scribe cuts an MV Rune of Vigor
 * from aluminium; Vigor and Sundering work; a Mantle Jar fills from a Copper Cell and a Caster Orb fires a bolt for its
 * ember; an Ember Prism pushes starlight into Sorcery's Starlight Generator; a Valier pipe takes the Starforge's
 * output;
 * idle machines sleep. Chunk 742, 600.
 */
final class EmbersMvTests {

    private EmbersMvTests() {}

    static void register() {
        SelfTests.register("embers.mv", Mv::new);
    }

    /** A host taken to {@code levels} (at most 2: the Steam cap) as the anvil would. */
    static ItemStack host(ItemStack s, int levels, int unused) {
        SocketHosts.enableHeat(s);
        for (int lv = 0; lv < levels; lv++) {
            SocketHosts.addHeat(s, SocketHosts.heatToTemper(lv));
            SocketHosts.temper(s);
        }
        return s;
    }

    static final class Mv extends EmbersStep {

        TileStarforge forge;
        TileSocketingTable table;
        TileRuneScribe scribe;
        TileEmberPrism genPrism;
        IInventory chest;
        boolean pipes;
        FakePlayer p;
        ItemStack kindled, sh;
        Block generator;

        Mv() {
            super(742, 600);
        }

        @Override
        public int timeoutTicks() {
            return 600;
        }

        @Override
        void setUp() throws Exception {
            p = player("EmbersMv");
            // anvil stops at level 2
            put(x0 + 6, 5, z0 - 6, Content.dawnstoneAnvil, 0);
            TileDawnstoneAnvil anvil = tile(x0 + 6, 5, z0 - 6, TileDawnstoneAnvil.class);
            ItemStack lv2 = host(new ItemStack(Items.iron_pickaxe), 2, 0);
            SocketHosts.raiseSocket(lv2, 1);
            SocketHosts.addHeat(lv2, SocketHosts.heatToTemper(2));
            check(SocketHosts.canTemper(lv2), "a level-2 host with an LV socket and full heat could be tempered");
            anvil.setInventorySlotContents(TileDawnstoneAnvil.HOST, lv2);
            anvil.setInventorySlotContents(TileDawnstoneAnvil.MATERIAL, new ItemStack(Content.crystalEmber, 8));
            check(!anvil.strike() && SocketHosts.level(lv2) == 2, "but the Dawnstone Anvil stops at level 2");

            // Starforge: 2 -> 3
            put(x0, 5, z0, Content.starforge, 0);
            forge = tile(x0, 5, z0, TileStarforge.class);
            forge.addEmber(16000, false);
            forge.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(800, false);
            forge.setInventorySlotContents(TileStarforge.HOST, lv2.copy());
            forge.wake();

            // Socketing Table: Tuned frame and tier-ups
            put(x0 - 4, 5, z0, Content.socketingTable, 0);
            table = tile(x0 - 4, 5, z0, TileSocketingTable.class);
            table.addEmber(8000, false);
            table.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(400, false);
            kindled = ItemRockCrystal
                .withProps(new ItemStack(Content.kindledCrystal), new ItemRockCrystal.Props(300, 64, 50));
            table.setInventorySlotContents(TileSocketingTable.HOST, kindled.copy());
            table.setInventorySlotContents(TileSocketingTable.PART, new ItemStack(Content.socketFrame, 1, 2));
            table.wake();

            // Rune Scribe: aluminium -> MV Rune of Vigor
            put(x0 - 4, 5, z0 + 4, Content.runeScribe, 0);
            scribe = tile(x0 - 4, 5, z0 + 4, TileRuneScribe.class);
            scribe.addEmber(4000, false);
            scribe.getStarlightStorage(ForgeDirection.UNKNOWN)
                .addStarlight(200, false);
            ItemStack al = GTOreDictUnificator.get(OrePrefixes.plate, Materials.Aluminium, 2);
            check(al != null && TileRuneScribe.tierOf(al) == 2, "a GT aluminium plate makes an MV rune");
            scribe.setInventorySlotContents(TileRuneScribe.PLATE, al);
            scribe.setInventorySlotContents(TileRuneScribe.STENCIL, new ItemStack(Content.runeStencil, 1, 3));
            scribe.wake();

            // Ember Prism -> Sorcery's Starlight Generator
            generator = GameRegistry.findBlock("valiermagic", "starlight_generator");
            if (generator != null) {
                put(x0 + 4, 5, z0 + 4, Content.emberPrism, 0);
                put(x0 + 5, 5, z0 + 4, generator, 0);
                genPrism = tile(x0 + 4, 5, z0 + 4, TileEmberPrism.class);
                genPrism.addEmber(320, false); // 10 starlight
            } else log("Sorcery's Starlight Generator is not in this build: no generator check");

            // a Valier pipe takes the Starforge's output into a chest
            if (ValierTweaks.loaded()) {
                TileEntity pipe = ValierTweaks.pipe(w, x0, 6, z0, false, 0, EmbersIntegrationTests.OWNER);
                placed.add(new int[] { x0, 6, z0 });
                put(x0, 7, z0, Blocks.chest, 0);
                chest = (IInventory) w.getTileEntity(x0, 7, z0);
                pipes = ValierTweaks.face(pipe, ForgeDirection.DOWN, "EXTRACT", null, 0)
                    && ValierTweaks.face(pipe, ForgeDirection.UP, "INSERT", null, 0);
                check(pipes, "a Valier item pipe joins the Starforge (Pull) and a chest");
            }

            // Mantle Jar and Caster Orb
            put(x0 + 4, 5, z0 - 4, Content.copperCell, 0);
            TileCopperCell cell = tile(x0 + 4, 5, z0 - 4, TileCopperCell.class);
            cell.addEmber(5000, false);
            ItemStack jar = new ItemStack(Content.emberJar);
            ((ItemEmberJar) Content.emberJar).onItemUseFirst(jar, p, w, x0 + 4, 5, z0 - 4, 1, 0.5f, 1f, 0.5f);
            double held = ((ItemEmberJar) Content.emberJar).getEmber(jar);
            check(
                held == EmbersConfig.jarCapacity && cell.getEmber() == 5000 - held,
                "a Mantle Jar fills from a Copper Cell (" + held + ")");
            ItemStack sword = host(new ItemStack(Items.iron_sword), 1, 0);
            SocketHosts.raiseSocket(sword, 1);
            SocketHosts.insert(sword, new ItemStack(Content.casterOrb, 1, 1));
            p.setPosition(x0 + 0.5, 6, z0 - 6.5);
            p.rotationYaw = 180; // facing north, away from the builds
            p.rotationPitch = 0;
            p.inventory.currentItem = 0;
            p.inventory.mainInventory[0] = sword;
            p.inventory.mainInventory[1] = jar;
            CasterOrbEffect orb = (CasterOrbEffect) HybridContent.casterOrb.effect;
            int fired0 = orb.fired;
            MinecraftForge.EVENT_BUS
                .post(new PlayerInteractEvent(p, PlayerInteractEvent.Action.RIGHT_CLICK_AIR, 0, 0, 0, -1, w));
            @SuppressWarnings("unchecked")
            List<EntityEmberBolt> bolts = w.getEntitiesWithinAABB(EntityEmberBolt.class, p.boundingBox.expand(4, 4, 4));
            check(
                orb.fired == fired0 + 1 && !bolts.isEmpty(),
                "right-clicking the air with a Caster Orb fires an ember bolt");
            check(
                Math.abs(((ItemEmberJar) Content.emberJar).getEmber(jar) - (held - EmbersConfig.casterEmber)) < 1e-6,
                "it cost " + EmbersConfig.casterEmber + " ember from the jar");
            MinecraftForge.EVENT_BUS
                .post(new PlayerInteractEvent(p, PlayerInteractEvent.Action.RIGHT_CLICK_AIR, 0, 0, 0, -1, w));
            check(orb.fired == fired0 + 1, "not again within half a second");
            p.inventory.mainInventory[0] = null;
            p.inventory.mainInventory[1] = null;
        }

        ItemStack forgeOut() {
            if (!pipes) {
                ItemStack s = forge.getStackInSlot(TileStarforge.OUT);
                forge.setInventorySlotContents(TileStarforge.OUT, null);
                return s;
            }
            for (int i = 0; i < chest.getSizeInventory(); i++) {
                ItemStack s = chest.getStackInSlot(i);
                if (s != null && SocketHosts.hasHeat(s)) {
                    chest.setInventorySlotContents(i, null);
                    return s;
                }
            }
            return null;
        }

        @Override
        void step(int t) {
            if (t == 60) {
                ItemStack lv3 = forgeOut();
                check(
                    forge.tempered == 1 && lv3 != null && SocketHosts.level(lv3) == 3,
                    "the Starforge tempered the host to level 3" + (pipes ? " and the pipe took it out" : ""));
                check(
                    Math.abs(16000 - forge.getEmber() - TileStarforge.emberCost(2)) < 1e-6,
                    "for " + TileStarforge.emberCost(2) + " ember");
                // 3 -> 4 needs room for 4 sockets: a diamond pick with an MV socket
                ItemStack dia = host(new ItemStack(Items.diamond_pickaxe), 2, 0);
                SocketHosts.raiseSocket(dia, 2);
                SocketHosts.addHeat(dia, SocketHosts.heatToTemper(2));
                SocketHosts.temper(dia); // to level 3 (as the forge just did for the iron pick)
                SocketHosts.addHeat(dia, SocketHosts.heatToTemper(3));
                check(
                    SocketHosts.level(dia) == 3 && SocketHosts.canTemper(dia),
                    "a diamond pick at level 3 with an MV socket and full heat");
                forge.setInventorySlotContents(TileStarforge.HOST, dia);
                forge.wake();
                // tier-up results
                ItemStack k = table.getStackInSlot(TileSocketingTable.OUT);
                check(
                    table.tuned == 1 && k != null && SocketHosts.tierOf(k) == 2,
                    "a Tuned Socket Frame raised the Kindled Crystal to MV");
                if (k != null) {
                    ItemRockCrystal.Props pr = ItemRockCrystal.get(k);
                    check(pr.size == 300 && pr.purity == 64 && pr.cut == 50, "keeping its size, purity and cut");
                }
                table.setInventorySlotContents(TileSocketingTable.OUT, null);
                sh = new ItemStack(Content.superheater, 1, 1);
                sh.setTagCompound(new net.minecraft.nbt.NBTTagCompound());
                sh.getTagCompound()
                    .setInteger(SocketHosts.XP, 500);
                table.setInventorySlotContents(TileSocketingTable.HOST, sh.copy());
                table.setInventorySlotContents(TileSocketingTable.PART, new ItemStack(Content.socketFrame, 1, 2));
                table.wake();
            }
            if (t == 120) {
                ItemStack lv4 = forgeOut();
                check(
                    forge.tempered == 2 && lv4 != null && SocketHosts.level(lv4) == 4,
                    "and a diamond pick from level 3 to 4");
                ItemStack mvSh = table.getStackInSlot(TileSocketingTable.OUT);
                check(
                    mvSh != null && mvSh.getItemDamage() == 2
                        && mvSh.getTagCompound()
                            .getInteger(SocketHosts.XP) == 500,
                    "a Superheater raised to MV keeps its growth");
                table.setInventorySlotContents(TileSocketingTable.OUT, null);
                if (lv4 != null) {
                    SocketHosts.raiseSocket(lv4, 2);
                    SocketHosts.addHeat(lv4, SocketHosts.heatToTemper(4));
                    check(
                        !TileStarforge.handles(SocketHosts.level(lv4)),
                        "level 4 -> 5 is not the Starforge's (the Inferno Forge, HV)");
                }
                // Tuned frame raises a host's socket to MV
                ItemStack pk = host(new ItemStack(Items.iron_pickaxe), 1, 0);
                table.setInventorySlotContents(TileSocketingTable.HOST, pk);
                table.setInventorySlotContents(TileSocketingTable.PART, new ItemStack(Content.socketFrame, 1, 2));
                table.wake();
            }
            if (t == 180) {
                ItemStack pk = table.getStackInSlot(TileSocketingTable.OUT);
                check(
                    pk != null && SocketHosts.highestSocketTier(pk) == 2,
                    "a Tuned Socket Frame raises a host's socket to MV");
                ItemStack rune = scribe.getStackInSlot(TileRuneScribe.OUT);
                check(
                    rune != null && rune.getItem() == Content.runeVigor && rune.getItemDamage() == 2,
                    "the Rune Scribe cut an MV Rune of Vigor from aluminium");
                // Vigor and Sundering
                ItemStack chestplate = host(new ItemStack(Items.iron_chestplate), 1, 0);
                SocketHosts.raiseSocket(chestplate, 2);
                SocketHosts.insert(chestplate, new ItemStack(Content.runeVigor, 1, 2));
                p.inventory.armorInventory[2] = chestplate;
                p.setHealth(10);
                float h0 = p.getHealth();
                MinecraftForge.EVENT_BUS.post(new LivingHurtEvent(p, DamageSource.cactus, 1f));
                double vp = SocketHosts.powerByType(chestplate)
                    .get(HybridContent.vigor);
                check(
                    Math.abs(p.getHealth() - h0 - HybridEffects.Vigor.heal(vp)) < 1e-4,
                    String.format("Vigor: a hit taken healed %.2f", p.getHealth() - h0));
                p.inventory.armorInventory[2] = null;
                ItemStack blade = host(new ItemStack(Items.iron_sword), 1, 0);
                SocketHosts.raiseSocket(blade, 2);
                SocketHosts.insert(blade, new ItemStack(Content.runeSundering, 1, 2));
                double sp = SocketHosts.powerByType(blade)
                    .get(HybridContent.sundering);
                EntitySpider spider = new EntitySpider(w);
                float dmg = HybridContent.sundering.effect.attack(p, blade, spider, 10f, sp);
                check(
                    Math.abs(dmg - 10 * (1 + HybridEffects.Sundering.bonus(sp, false))) < 1e-4,
                    String.format("Sundering: 10 damage -> %.2f", dmg));
                // Prism -> Starlight Generator
                if (genPrism != null) {
                    IStarlightStorage gen = StarlightApi.storage(w, x0 + 4, 5, z0 + 4, ForgeDirection.EAST);
                    check(
                        genPrism.pushedOut && gen != null,
                        "the Ember Prism pushed starlight into Sorcery's Starlight Generator");
                    check(
                        genPrism.getStarlight() < 10,
                        "its own store emptied into it (" + genPrism.getStarlight() + " left)");
                }
            }
            if (t == 220) {
                check(
                    !MagicScheduler.INSTANCE.isScheduled(w, forge) && !MagicScheduler.INSTANCE.isScheduled(w, table),
                    "the idle Starforge and table sleep");
                done();
            }
        }
    }
}
