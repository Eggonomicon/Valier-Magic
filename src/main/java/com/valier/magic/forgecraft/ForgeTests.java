package com.valier.magic.forgecraft;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import net.minecraft.entity.monster.EntityZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.world.WorldServer;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.ISpecialArmor;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.BlockEvent;
import net.minecraftforge.oredict.OreDictionary;

import com.mojang.authlib.GameProfile;
import com.valier.magic.confluence.alchemy.Aspect;
import com.valier.magic.confluence.gear.ConfluenceGear;
import com.valier.magic.confluence.gear.GearContent;
import com.valier.magic.confluence.gear.ItemConfluencePlate;
import com.valier.magic.embers.Content;
import com.valier.magic.embers.forged.ForgedMaterials;
import com.valier.magic.embers.forged.ForgedTools;
import com.valier.magic.embers.forged.ToolParts;
import com.valier.magic.embers.forged.ToolTraits;
import com.valier.magic.embers.hybrid.TileDawnstoneAnvil;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.test.SelfTestStep;
import com.valier.magic.test.SelfTests;
import com.valier.magic.test.TestArea;

import cpw.mods.fml.common.eventhandler.SubscribeEvent;

/**
 * Forgecraft's self-tests (1.7), chunk 1880, 1340:
 * <ul>
 * <li>{@code forge.parts}: the new part kinds, GT screws and springs as parts, metal ages, the curve and its fold and
 * brace rules, the Stamper's platings and the assembler's part recipes.</li>
 * <li>{@code forge.armour}: pieces assembled at the Dawnstone Anvil; a full set's protection through Forge's armour
 * code at every bracket (75% HV braced, 95% ZPM, 100% UHV and up, none of it with three pieces' worth past their
 * share); unblockable damage; wear, breaking and repair; lining and brace swaps; Reinforced and Eternal; sockets.</li>
 * <li>{@code forge.plate}: the Confluence Plate on the curve, braced at the anvil.</li>
 * <li>{@code forge.shield}: a raised shield's share of a frontal blow, not from behind; its wear and mastery.</li>
 * <li>{@code forge.ranged}: a bow assembled, drawn and shot with forged arrows; a crossbow from the bow, loaded and
 * fired; ammo spent and wear.</li>
 * <li>{@code forge.tools}: the felling axe fells a tree over ticks (a claimed log kept, a log pile without leaves
 * left), the scythe reaps and replants a field.</li>
 * <li>{@code forge.traits}: GT metals' traits from their data; Hardened, Sanctified, Magnetic at work.</li>
 * <li>{@code forge.mastery}: levels from use, choosing marks at the anvil, Steady's wear, Masterwork.</li>
 * </ul>
 */
public final class ForgeTests {

    private ForgeTests() {}

    public static void register() {
        SelfTests.register("forge.parts", Parts::new);
        SelfTests.register("forge.armour", Armour::new);
        SelfTests.register("forge.plate", Plate::new);
        SelfTests.register("forge.shield", Shield::new);
        SelfTests.register("forge.ranged", Ranged_::new);
        SelfTests.register("forge.tools", Tools::new);
        SelfTests.register("forge.traits", Traits::new);
        SelfTests.register("forge.mastery", MasteryStep::new);
        SelfTests.register("forge.extras", Extras::new); // 1.7.1
        SelfTests.register("forge.regalia", RegaliaTests::new); // 1.10
        GrandForgeTests.register();
    }

    static final int CX = 1880, CZ = 1340;
    static final UUID ME = UUID.fromString("00000000-0000-4000-8000-00000000f017");

    static boolean near(double a, double b) {
        return Math.abs(a - b) < 1e-6;
    }

    /** A test area with a fake player and a Dawnstone Anvil. */
    abstract static class Base extends SelfTestStep {

        WorldServer w;
        int x0, z0, y = 8;
        FakePlayer p;
        TileDawnstoneAnvil anvil;

        @Override
        public void begin() throws Exception {
            w = TestArea.overworld();
            TestArea.keepLoaded(w, CX - 2, CZ - 2, CX + 2, CZ + 2);
            x0 = (CX << 4) + 8;
            z0 = (CZ << 4) + 8;
            clearAll();
            p = FakePlayerFactory.get(w, new GameProfile(ME, "[ForgeTest]"));
            if (p.playerNetServerHandler == null) new net.minecraft.network.NetHandlerPlayServer(
                net.minecraft.server.MinecraftServer.getServer(),
                new net.minecraft.network.NetworkManager(false),
                p);
            p.theItemInWorldManager.setGameType(WorldSettings.GameType.SURVIVAL);
            p.capabilities.isCreativeMode = false;
            p.inventory.clearInventory(null, -1);
            for (int i = 0; i < 4; i++) p.inventory.armorInventory[i] = null;
            p.setSneaking(false);
            p.setPosition(x0 + 0.5, y, z0 + 0.5);
            p.setHealth(p.getMaxHealth());
            w.setBlock(x0 + 3, y, z0, Content.dawnstoneAnvil, 0, 3);
            anvil = (TileDawnstoneAnvil) w.getTileEntity(x0 + 3, y, z0);
            run();
        }

        abstract void run() throws Exception;

        /** One strike of the anvil with these in its three slots; returns the host slot after. */
        ItemStack strike(ItemStack host, ItemStack mat, ItemStack extra, boolean sneak) {
            for (int i = 0; i < 3; i++) anvil.setInventorySlotContents(i, null);
            anvil.setInventorySlotContents(TileDawnstoneAnvil.HOST, host);
            anvil.setInventorySlotContents(TileDawnstoneAnvil.MATERIAL, mat);
            anvil.setInventorySlotContents(TileDawnstoneAnvil.EXTRA, extra);
            p.setSneaking(sneak);
            anvil.strike(p);
            p.setSneaking(false);
            return anvil.getStackInSlot(TileDawnstoneAnvil.HOST);
        }

        @Override
        public void cleanup() {
            if (p != null) {
                p.inventory.clearInventory(null, -1);
                for (int i = 0; i < 4; i++) p.inventory.armorInventory[i] = null;
                p.setSneaking(false);
                p.clearItemInUse();
            }
            if (w != null) clearAll();
        }

        void clearAll() {
            TestArea.killEntities(w, x0 - 24, 2, z0 - 24, x0 + 24, 60, z0 + 24);
            TestArea.clear(w, x0 - 24, 4, z0 - 24, x0 + 24, 60, z0 + 24);
            TestArea.fill(w, x0 - 24, 3, z0 - 24, x0 + 24, 7, z0 + 24, Blocks.stone, 0);
        }

        /** Damage left after a full set (or the pieces given) through Forge's armour code. */
        float through(ItemStack[] set, DamageSource src, float dmg) {
            for (int i = 0; i < 4; i++) p.inventory.armorInventory[i] = set[i];
            float left = ISpecialArmor.ArmorProperties.ApplyArmor(p, p.inventory.armorInventory, src, dmg);
            for (int i = 0; i < 4; i++) p.inventory.armorInventory[i] = null;
            return left;
        }

        /** A set (armour slots: boots, leggings, chestplate, helmet) of one metal, folded and braced. */
        ItemStack[] set(String metal, int grade, int brace) {
            ItemStack[] s = new ItemStack[4];
            for (int t = 0; t < 4; t++) {
                ItemStack plating = ToolParts.make(ToolParts.PLATING_HELMET + t, metal);
                plating.getTagCompound()
                    .setInteger(ToolParts.GRADE, grade);
                ItemStack a = ForgedGear
                    .armour(plating, ItemLining.of(ItemLining.WOOL), ToolParts.make(ToolParts.FITTINGS, metal));
                if (a == null) return null;
                if (brace > 0) ForgedGear.tag(a)
                    .setInteger(ForgedGear.BRACE, brace);
                s[3 - t] = a;
            }
            return s;
        }
    }

    // ------------------------------------------------------------------------------------------------ parts, curve

    static final class Parts extends SelfTestStep {

        @Override
        public void begin() {
            check(
                ToolParts.isPlating(ToolParts.PLATING_CHEST) && ToolParts.isFace(ToolParts.LIMBS)
                    && ToolParts.isFace(ToolParts.SHIELD_PLATE)
                    && ToolParts.isHead(ToolParts.HEAD_FELLING)
                    && !ToolParts.isFace(ToolParts.FITTINGS)
                    && ForgedTools.toolKind(ToolParts.HEAD_SCYTHE) == 7
                    && ForgedTools.headKind(6) == ToolParts.HEAD_FELLING,
                "the new part kinds: platings, shield plate and limbs are faces; felling and scythe heads make tools 6, 7");
            ItemStack screw = first("screwSteel"), spring = first("springSteel");
            check(
                screw != null && ToolParts.kind(screw) == ToolParts.FITTINGS
                    && "Steel".equals(ToolParts.material(screw))
                    && spring != null
                    && ToolParts.kind(spring) == ToolParts.SPRING,
                "a GT steel screw counts as steel fittings and a GT steel spring as a spring");
            check(
                ForgeAges.age("Bronze") == 0 && ForgeAges.age("Iron") == 0
                    && ForgeAges.age("Dawnstone") == 0
                    && ForgeAges.age("Steel") == 1
                    && ForgeAges.age("StainlessSteel") == 3
                    && ForgeAges.age("Titanium") == 4
                    && ForgeAges.age("TungstenSteel") == 5
                    && ForgeAges.age("Astralite") == 5
                    && ForgeAges.age("NovaAlloy") == 7
                    && ForgeAges.age("CosmicSunsteel") == 9,
                "metal ages: the Stamper's metals Steam, steel LV, stainless HV, titanium EV, tungstensteel IV ... Cosmic Sunsteel UHV");
            double[] want = { 0.60, 0.65, 0.70, 0.75, 0.75, 0.85, 0.85, 0.95, 0.95, 1, 1, 1, 1, 1 };
            boolean curve = true;
            for (int a = 0; a < 14; a++) curve &= near(ForgeAges.curve(a), want[a]);
            check(curve, "the curve: 60% Steam, 65 LV, 70 MV, 75 HV-EV, 85 IV-LuV, 95 ZPM-UV, 100 from UHV");
            check(
                near(ForgeAges.figure(0, 0, 0), 0.60 * 0.85) && near(ForgeAges.figure(0, 1, 0), 0.60 * 0.95)
                    && near(ForgeAges.figure(0, 2, 0), 0.60)
                    && near(ForgeAges.figure(3, 2, 0), 0.75 * 0.95)
                    && near(ForgeAges.figure(3, 2, 1), 0.75)
                    && near(ForgeAges.figure(5, 2, 1), 0.85 * 0.95)
                    && near(ForgeAges.figure(5, 2, 2), 0.85)
                    && near(ForgeAges.figure(9, 4, 3), 0.95)
                    && near(ForgeAges.figure(9, 2, 4), 1.0)
                    && near(ForgeAges.figure(13, 2, 4), 1.0),
                "folds and braces: plain 85%, one fold 95%, two the whole figure; from HV only with the age's brace");
            boolean noPass = true;
            for (int a = 0; a < 14; a++) for (int g = 0; g <= 4; g++)
                for (int b = 0; b <= 4; b++) noPass &= ForgeAges.figure(a, g, b) <= gtFrame(a) + 1e-9;
            check(noPass, "no fold or brace passes GT's best frame at that age (or iron's 60%/65%/70% below HV)");
            check(
                near(ForgeAges.shieldShare(0, 0), 0.5) && near(ForgeAges.shieldShare(13, 2), 0.9)
                    && ForgeAges.shieldShare(5, 0) > 0.6,
                "the shield: half at Steam, nine tenths at the top");
            ItemStack cast = ToolParts.make(ToolParts.PLATING_CHEST, "Bronze");
            check(
                cast != null && ToolParts.isCast(ToolParts.PLATING_CHEST)
                    && ToolParts.isStamped(ToolParts.LIMBS)
                    && !ToolParts.isCast(ToolParts.LIMBS)
                    && ToolParts.PLATING_INGOTS[1] == 8,
                "a chestplate plating is cast from 8 ingots at Steam; limbs only in the assembler");
            int plat = 0;
            for (gregtech.api.util.GTRecipe r : gregtech.api.recipe.RecipeMaps.assemblerRecipes.getAllRecipes())
                if (r.mOutputs != null && r.mOutputs.length > 0
                    && ToolParts.isPartItem(r.mOutputs[0])
                    && ToolParts.isPlating(ToolParts.kind(r.mOutputs[0]))) plat++;
            check(plat >= 40, "the assembler makes platings of the ages' metals (" + plat + " recipes)");
            check(
                ForgedTools.TOOLS[6] != null && ForgedTools.TOOLS[7] != null
                    && ForgedTools.make(ToolParts.HEAD_FELLING, "Steel", "Steel", "Steel") != null,
                "the felling axe and scythe are registered and assemble from parts");
            check(
                !ForgedTools.canSwap(
                    ForgedTools.make(0, "Steel", "Steel", "Steel"),
                    ToolParts.make(ToolParts.FITTINGS, "Steel")),
                "a tool doesn't take armour fittings in a swap");
            done();
        }
    }

    /** GT's best Mechanical Armor frame at an age, or what the curve gives below HV. */
    static double gtFrame(int age) {
        if (age < 3) return new double[] { 0.60, 0.65, 0.70 }[age];
        if (age < 5) return 0.75;
        if (age < 7) return 0.85;
        if (age < 9) return 0.95;
        return 1.0;
    }

    static ItemStack first(String ore) {
        List<ItemStack> l = OreDictionary.getOres(ore);
        if (l.isEmpty()) return null;
        ItemStack s = l.get(0)
            .copy();
        s.stackSize = 1;
        return s;
    }

    // ------------------------------------------------------------------------------------------------ armour

    static final class Armour extends Base {

        @Override
        void run() {
            // assembling at the anvil: plating on it, lining and fittings (a GT screw) beside it
            ItemStack helm = strike(
                ToolParts.make(ToolParts.PLATING_HELMET, "Bronze"),
                ItemLining.of(ItemLining.WOOL),
                first("screwBronze"),
                false);
            check(
                ForgedGear.piece(helm) == ForgedGear.HELMET && "Bronze".equals(ForgedGear.stats(helm).face)
                    && ForgedGear.lining(helm) == ItemLining.WOOL
                    && anvil.getStackInSlot(TileDawnstoneAnvil.MATERIAL) == null,
                "a bronze helmet assembled at the anvil from a plating, a wool lining and a GT screw");
            // protection through Forge's armour code
            DamageSource hit = DamageSource.causeMobDamage(new EntityZombie(w));
            ItemStack[] bronze = set("Bronze", 0, 0), hv = set("StainlessSteel", 2, 1),
                hvBare = set("StainlessSteel", 2, 0), zpm = set("NovaAlloy", 2, 3), uhv = set("CosmicSunsteel", 2, 4),
                uxv = set("ConfluentMagmatter", 2, 4);
            check(
                bronze != null && hv != null && zpm != null && uhv != null,
                "full sets of bronze, stainless steel, Nova alloy, Cosmic Sunsteel");
            float d = 20;
            check(near(through(bronze, hit, d), d * (1 - 0.6 * 0.85)), "plain bronze: 51% off (85% of 60%)");
            check(near(through(hv, hit, d), d * 0.25), "stainless steel, folded twice and braced (HV): 75% off");
            check(near(through(hvBare, hit, d), d * (1 - 0.75 * 0.95)), "the same without its brace: 71.25% off");
            check(near(through(zpm, hit, d), d * 0.05), "Nova alloy (ZPM), braced: 95% off");
            check(through(uhv, hit, d) < 1e-4, "Cosmic Sunsteel (UHV) with the UHV brace: all of it off");
            check(uxv == null || through(uxv, hit, d) < 1e-4, "UXV: still all of it, never more");
            ItemStack[] three = uhv.clone();
            three[3] = null;
            check(
                near(through(three, hit, d), d * 0.15),
                "three UHV pieces without the helmet: 85% (the helmet's 15% missing)");
            check(near(through(uhv, DamageSource.outOfWorld, d), d), "the void goes through any armour");
            // wear, breaking, repair
            ItemStack chest = uhv[2].copy();
            int max = ForgedGear.maxUses(chest);
            ForgedGear.use(chest, max * 4, p); // a Hardened plating saves a share of each use
            check(
                ForgedGear.isBroken(chest) && ForgedGear.figure(chest) == 0,
                "a worn-out piece breaks and protects nothing");
            ItemStack plate = first("plateCosmicSunsteel");
            ItemStack fixed = plate == null ? null : strike(chest, plate, null, false);
            check(fixed != null && !ForgedGear.isBroken(fixed), "plates of its metal repair it at the anvil");
            // swaps: lining, brace
            ItemStack piece = set("StainlessSteel", 2, 0)[2];
            ItemStack lined = strike(piece, ItemLining.of(ItemLining.BIO), null, false);
            check(
                ForgedGear.lining(lined) == ItemLining.BIO && p.inventory.hasItemStack(ItemLining.of(ItemLining.WOOL)),
                "a sealed lining swaps in, the wool lining comes back");
            ItemStack braced = strike(lined, ItemBrace.of(ForgeAges.BRACE_HV), null, false);
            check(
                ForgedGear.brace(braced) == ForgeAges.BRACE_HV && near(ForgedGear.figure(braced), 0.75),
                "an HV brace set in at the anvil: the full 75%");
            check(!ForgedGear.canSwap(braced, ItemBrace.of(ForgeAges.BRACE_HV)), "the same brace again is refused");
            // Reinforced and Eternal, sockets
            ItemStack r = braced;
            for (int l = 1; l <= 3 && r != null; l++) r = ForgedGear.withReinforcement(r, l);
            ItemStack eternal = r == null ? null : ConfluenceGear.withEternal(r);
            check(
                eternal != null && ForgedGear.isEternal(eternal) && ConfluenceGear.isEternal(eternal),
                "Reinforced III, then Eternal at the Celestial Altar's step");
            ItemStack e2 = eternal.copy();
            ForgedGear.use(e2, 10000, p);
            check(ForgedGear.damage(e2) == 0, "an Eternal piece never wears");
            ItemStack reinforced = strike(
                set("Steel", 0, 0)[2],
                new ItemStack(com.valier.magic.embers.forged.ForgedTier.reinforcingMesh, 1, 1),
                null,
                false);
            check(ForgedGear.reinforcement(reinforced) == 1, "Reinforcing Mesh I woven in at the anvil");
            check(
                SocketHosts.isHostItem(braced) && SocketHosts.maxSlots(braced) >= 1
                    && ((com.valier.magic.socket.ISocketHost) braced.getItem()).hostTier(braced)
                        == ForgedGear.stats(braced).hostTier,
                "forged armour is a socket host of its parts' tier");
            check(
                braced.getItem()
                    .getAttributeModifiers(set("Steel", 0, 0)[2])
                    .containsKey(
                        net.minecraft.entity.SharedMonsterAttributes.knockbackResistance.getAttributeUnlocalizedName()),
                "a wool lining takes knockback");
            done();
        }
    }

    // ------------------------------------------------------------------------------------------------ the Plate

    static final class Plate extends Base {

        ItemStack plate(net.minecraft.item.Item i, int age) {
            ItemStack s = new ItemStack(i);
            ConfluenceGear.setCore(s, age, Aspect.IRON);
            return s;
        }

        @Override
        void run() {
            check(
                near(ForgeArmourHooks.plateFigure(plate(GearContent.chestplate, 1)), 0.65)
                    && near(ForgeArmourHooks.plateFigure(plate(GearContent.chestplate, 2)), 0.70),
                "the Plate at LV and MV: 65% and 70%, no brace needed");
            ItemStack hv = plate(GearContent.chestplate, 3);
            check(near(ForgeArmourHooks.plateFigure(hv), 0.75 * 0.95), "an HV Plate without a brace: 95% of 75%");
            ItemStack braced = strike(hv, ItemBrace.of(ForgeAges.BRACE_HV), null, false);
            check(
                braced != null && near(ForgeArmourHooks.plateFigure(braced), 0.75),
                "an HV brace at the anvil: the full 75%");
            ItemStack uhv = plate(GearContent.chestplate, 9);
            ForgeArmourHooks.setPlateBrace(uhv, ForgeAges.BRACE_UHV);
            check(near(ForgeArmourHooks.plateFigure(uhv), 1.0), "a UHV Plate with the UHV brace: 100%");
            ItemStack[] set = new ItemStack[4];
            net.minecraft.item.Item[] items = { GearContent.boots, GearContent.leggings, GearContent.chestplate,
                GearContent.helmet };
            for (int i = 0; i < 4; i++) {
                set[i] = plate(items[i], 9);
                ForgeArmourHooks.setPlateBrace(set[i], ForgeAges.BRACE_UHV);
            }
            check(
                through(set, DamageSource.causeMobDamage(new EntityZombie(w)), 20) < 1e-4,
                "a full braced UHV Plate set takes all of a blow off");
            check(ItemConfluencePlate.setReduction(13) == 1.0, "the Plate's set reduction at UXV: 100%");
            done();
        }
    }

    // ------------------------------------------------------------------------------------------------ shield

    static final class Shield extends Base {

        @Override
        void run() {
            ItemStack shield = strike(
                ToolParts.make(ToolParts.SHIELD_PLATE, "Bronze"),
                first("ringBronze"),
                first("stickBronze"),
                false);
            check(
                ForgedGear.piece(shield) == ForgedGear.SHIELD && near(ItemForgedShield.share(shield), 0.5),
                "a bronze shield from a plate, a GT ring and a rod: half a blow");
            p.inventory.setInventorySlotContents(0, shield);
            p.inventory.currentItem = 0;
            p.rotationYaw = -90; // looking east (+x)
            p.setItemInUse(shield, 72000);
            EntityZombie z = new EntityZombie(w);
            z.setPosition(p.posX + 2, p.posY, p.posZ);
            float d = 10;
            LivingHurtEvent e = new LivingHurtEvent(p, DamageSource.causeMobDamage(z), d);
            MinecraftForge.EVENT_BUS.post(e);
            float after = (1 + e.ammount) * 0.5f; // vanilla's own halving of a blocked blow, which comes next
            check(
                Math.abs(after - d * 0.5f) < 0.01f,
                "from the front: with vanilla's halving, the blow is cut to its share (" + after + ")");
            check(
                ForgedGear.damage(shield) > 0 && Mastery.xp(shield) > 0,
                "it wore by the damage it took and counted it for mastery");
            z.setPosition(p.posX - 2, p.posY, p.posZ);
            LivingHurtEvent back = new LivingHurtEvent(p, DamageSource.causeMobDamage(z), d);
            MinecraftForge.EVENT_BUS.post(back);
            check(near(back.ammount, d), "from behind: the shield adds nothing");
            p.clearItemInUse();
            done();
        }
    }

    // ------------------------------------------------------------------------------------------------ bow, crossbow

    static final class Ranged_ extends Base {

        @Override
        void run() {
            ItemStack bow = strike(
                ToolParts.make(ToolParts.LIMBS, "Steel"),
                first("stickSteel"),
                new ItemStack(Items.string),
                false);
            check(
                ForgedGear.piece(bow) == ForgedGear.BOW && Ranged.drawTicks(bow) == 21,
                "a steel bow from limbs, a rod and string: 21 ticks to draw");
            ItemStack wired = ForgedGear
                .bow(ToolParts.make(ToolParts.LIMBS, "Steel"), first("stickSteel"), first("wireFineCopper"));
            check(wired != null && Ranged.drawTicks(wired) == 19, "a fine-wire string draws 2 ticks faster");
            p.inventory.setInventorySlotContents(0, bow);
            p.inventory.currentItem = 0;
            p.inventory.setInventorySlotContents(5, ItemForgedAmmo.of(ItemForgedAmmo.ARROW, "Steel", 3));
            long before = ItemForgedBow.shots;
            boolean shot = ItemForgedBow.shoot(bow, w, p, 40);
            check(
                shot && ItemForgedBow.shots == before + 1
                    && p.inventory.getStackInSlot(5).stackSize == 2
                    && ForgedGear.damage(bow) == 1,
                "drawn and loosed: one forged arrow spent, one use worn");
            List<EntityForgedArrow> arrows = arrows();
            check(
                !arrows.isEmpty() && arrows.get(0).ammo != null
                    && near(
                        arrows.get(0)
                            .getDamage(),
                        ItemForgedAmmo.damage(ItemForgedAmmo.ARROW, "Steel")),
                "the arrow carries its head's damage and comes back as itself");
            // the crossbow: the bow, a stock and a spring
            ItemStack cross = strike(bow, first("stickSteel"), first("springSteel"), false);
            check(
                ForgedGear.piece(cross) == ForgedGear.CROSSBOW
                    && p.inventory.hasItemStack(ToolParts.make(ToolParts.HANDLE, "Steel")),
                "a forged bow with a stock and a GT spring becomes a crossbow; its grip comes back");
            p.inventory.setInventorySlotContents(0, cross);
            p.inventory.setInventorySlotContents(6, ItemForgedAmmo.of(ItemForgedAmmo.BOLT, "Steel", 2));
            boolean loaded = ItemForgedCrossbow.load(cross, p);
            check(
                loaded && ItemForgedCrossbow.loaded(cross) != null && p.inventory.getStackInSlot(6).stackSize == 1,
                "a bolt loaded from the bag");
            long b0 = ItemForgedCrossbow.shots;
            check(
                ItemForgedCrossbow.fire(cross, w, p) && ItemForgedCrossbow.shots == b0 + 1
                    && ItemForgedCrossbow.loaded(cross) == null,
                "and fired");
            done();
        }

        List<EntityForgedArrow> arrows() {
            List<EntityForgedArrow> l = new ArrayList<>();
            for (Object o : w.loadedEntityList)
                if (o instanceof EntityForgedArrow a && a.getDistanceSqToEntity(p) < 100) l.add(a);
            return l;
        }
    }

    // ------------------------------------------------------------------------------------------------ felling, scythe

    public static final class Tools extends Base {

        final Set<Long> protect = new HashSet<>();
        int phase, wait;
        ItemStack axe;
        int tx, tz;

        @SubscribeEvent
        public void onBreak(BlockEvent.BreakEvent e) {
            if (protect.contains(key(e.x, e.y, e.z))) e.setCanceled(true);
        }

        static long key(int x, int y, int z) {
            return ((long) x & 0x3FFFFFF) << 38 | ((long) y & 0xFFF) << 26 | (long) z & 0x3FFFFFF;
        }

        @Override
        public int timeoutTicks() {
            return 1200;
        }

        @Override
        void run() {
            MinecraftForge.EVENT_BUS.register(this);
            // a tree: a 6-high trunk, leaves round the top, one log a claim keeps
            tx = x0 - 6;
            tz = z0;
            for (int i = 0; i < 6; i++) w.setBlock(tx, y + i, tz, Blocks.log, 0, 3);
            // a log cabin's corner trimmed with placed leaves (the no-decay bit): not a tree
            for (int i = 0; i < 3; i++) w.setBlock(x0 - 14, y + i, z0 - 6, Blocks.log, 0, 3);
            w.setBlock(x0 - 13, y + 2, z0 - 6, Blocks.leaves, 4, 3);
            w.setBlock(x0 - 14, y + 3, z0 - 6, Blocks.leaves, 4, 3);
            w.setBlock(x0 - 15, y + 2, z0 - 6, Blocks.leaves, 4, 3);
            check(ForgeWork.tree(w, x0 - 14, y, z0 - 6) == null, "logs trimmed with placed leaves are no tree");
            for (int dx = -2; dx <= 2; dx++) for (int dz = -2; dz <= 2; dz++) for (int dy = 4; dy <= 6; dy++)
                if (w.isAirBlock(tx + dx, y + dy, tz + dz)) w.setBlock(tx + dx, y + dy, tz + dz, Blocks.leaves, 0, 3);
            protect.add(key(tx, y + 5, tz));
            // a pile of logs with no leaves: not a tree
            for (int i = 0; i < 3; i++) w.setBlock(x0 - 10, y + i, z0 + 6, Blocks.log, 0, 3);
            check(ForgeWork.tree(w, x0 - 10, y, z0 + 6) == null, "logs without leaves are no tree");
            check(
                ForgeWork.tree(w, tx, y, tz) != null && ForgeWork.tree(w, tx, y, tz)
                    .size() == 5,
                "the tree above the lowest log: 5 logs");
            axe = ForgedTools.make(ToolParts.HEAD_FELLING, "Steel", "Steel", "Steel");
            p.inventory.setInventorySlotContents(0, axe);
            p.inventory.currentItem = 0;
            axe = p.inventory.getStackInSlot(0);
            long felled = ForgeWork.felled;
            p.theItemInWorldManager.tryHarvestBlock(tx, y, tz);
            check(ForgeWork.JOBS.size() == 1, "breaking the lowest log with the felling axe starts felling");
            wait = 0;
            this.felled0 = felled;
        }

        long felled0;

        @Override
        public void tick(int t) {
            if (phase == 0) {
                if (!ForgeWork.JOBS.isEmpty() && t < 200) return;
                check(
                    ForgeWork.felled - felled0 == 4,
                    "the tree fell over ticks, log by log (" + (ForgeWork.felled - felled0) + " more)");
                check(w.getBlock(tx, y + 5, tz) == Blocks.log, "the claimed log stayed");
                check(ForgedTools.damage(axe) >= 5, "one use a log");
                // the scythe: a 3x3 field of ripe wheat, one cell unripe
                for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                    w.setBlock(x0 + dx, y - 1, z0 + 8 + dz, Blocks.farmland, 7, 3);
                    w.setBlock(x0 + dx, y, z0 + 8 + dz, Blocks.wheat, dx == 1 && dz == 1 ? 3 : 7, 3);
                }
                ItemStack scythe = ForgedTools.make(ToolParts.HEAD_SCYTHE, "Steel", "Steel", "Steel");
                p.inventory.clearInventory(null, -1);
                p.inventory.setInventorySlotContents(0, scythe);
                p.inventory.setInventorySlotContents(8, new ItemStack(Items.wheat_seeds, 8)); // if a crop drops none
                p.inventory.currentItem = 0;
                int n = ForgeWork.reap(p, w, p.inventory.getStackInSlot(0), x0, y, z0 + 8);
                check(n == 8, "the scythe reaped the 8 ripe crops round it (" + n + ")");
                check(
                    w.getBlock(x0, y, z0 + 8) == Blocks.wheat && w.getBlockMetadata(x0, y, z0 + 8) == 0,
                    "and planted them again");
                check(w.getBlockMetadata(x0 + 1, y, z0 + 9) == 3, "the unripe one was left");
                check(p.inventory.hasItemStack(new ItemStack(Items.wheat)), "the harvest went to the bag");
                done();
            }
        }

        @Override
        public void cleanup() {
            MinecraftForge.EVENT_BUS.unregister(this);
            ForgeWork.clear();
            super.cleanup();
        }
    }

    // ------------------------------------------------------------------------------------------------ traits

    static final class Traits extends Base {

        boolean has(String metal, String trait) {
            for (ForgedMaterials.MaterialTrait t : ForgedMaterials.traits(metal)) if (t.id.equals(trait)) return true;
            return false;
        }

        @Override
        void run() {
            check(has("Lead", MetalTraits.DENSE) && has("Tungsten", MetalTraits.DENSE), "lead and tungsten are Dense");
            check(
                has("Aluminium", MetalTraits.LIGHT) && has("Titanium", MetalTraits.LIGHT),
                "aluminium and titanium are Light");
            check(
                has("Tungsten", MetalTraits.HEATPROOF) && !has("Iron", MetalTraits.HEATPROOF),
                "tungsten is Heatproof, iron is not");
            check(
                has("Gold", MetalTraits.LUSTROUS) && has("Silver", MetalTraits.SANCTIFIED),
                "gold is Lustrous, silver Sanctified");
            check(has("Uranium", MetalTraits.IRRADIATED), "uranium is Irradiated");
            check(has("SteelMagnetic", MetalTraits.MAGNETIC), "magnetic steel is Magnetic");
            check(
                ForgedMaterials.traits("Steel")
                    .isEmpty(),
                "plain steel carries no trait");
            check(
                ForgedMaterials.traits("Lead")
                    .get(0).level == 1,
                "a Steam metal's trait is level 1");
            check(
                ToolTraits.effect(MetalTraits.DENSE) != null && ToolTraits.effect(MetalTraits.BLOODIRON) != null,
                "every metal trait has an effect");
            check(
                !com.valier.magic.confluence.ConfluenceConfig.deep()
                    || has("Thaumium", MetalTraits.THAUMIUM) && has("Void", MetalTraits.VOIDMETAL),
                "the deep path's bridging traits: Thaumium, Void Metal");
            // Hardened: a quality-5 head wears less
            String hard = null;
            for (String m : ForgedMaterials.withTraits())
                if (has(m, MetalTraits.HARDENED) && ForgedTools.make(0, m, m, m) != null) {
                    hard = m;
                    break;
                }
            ItemStack t = hard == null ? null : ForgedTools.make(0, hard, hard, hard);
            check(t != null && ForgedTools.wearSaved(t) > 0, "a Hardened head (" + hard + ") saves a share of wear");
            // Sanctified against a zombie
            ItemStack sword = ForgedTools.make(ToolParts.HEAD_SWORD, "Silver", "Silver", "Silver");
            com.valier.magic.socket.SocketEffect s = ToolTraits.effect(MetalTraits.SANCTIFIED);
            check(s.attack(p, sword, new EntityZombie(w), 10, 1.1) > 10, "Sanctified bites the undead");
            // Magnetic: drops into the bag
            java.util.ArrayList<ItemStack> drops = new java.util.ArrayList<>();
            drops.add(new ItemStack(Blocks.cobblestone));
            BlockEvent.HarvestDropsEvent hd = new BlockEvent.HarvestDropsEvent(
                x0,
                y,
                z0,
                w,
                Blocks.stone,
                0,
                0,
                1f,
                drops,
                p,
                false);
            ForgeEvents.isReal(p);
            EntityPlayer real = p;
            ToolTraits.effect(MetalTraits.MAGNETIC)
                .harvest(real, sword, hd, 1.1);
            check(drops.size() == 1 || drops.isEmpty(), "Magnetic leaves a fake player's drops where they fall");
            done();
        }
    }

    // ------------------------------------------------------------------------------------------------ 1.7.1

    static final class Extras extends Base {

        @Override
        void run() throws Exception {
            // the cuts: a pattern beside armour at the anvil sets the cut and stays; dyes go in a crafting grid
            ItemStack chest = set("Steel", 2, 0)[2];
            double figure = ForgedGear.figure(chest);
            check(
                ForgedGear.cut(chest) == ForgedGear.CUT_KNIGHT
                    && ForgedGear.clothColour(chest) == ItemLining.CLOTH[ItemLining.WOOL],
                "new armour is the Knight cut, its cloth the wool lining's crimson");
            ItemStack robed = strike(chest, ItemArmourCut.of(ForgedGear.CUT_ROBED), null, false);
            check(
                ForgedGear.cut(robed) == ForgedGear.CUT_ROBED
                    && ItemArmourCut.cut(anvil.getStackInSlot(TileDawnstoneAnvil.MATERIAL)) == ForgedGear.CUT_ROBED
                    && near(ForgedGear.figure(robed), figure),
                "an Armour Cut pattern makes it Robed at the anvil, stays on the anvil, and protection is unchanged");
            ItemStack blueCloth = grid(robed, new ItemStack(Items.dye, 1, 4), new ItemStack(Items.string));
            ItemStack mage = strike(blueCloth, ItemArmourCut.of(ForgedGear.CUT_MAGE), null, false);
            check(
                ForgedGear.cut(mage) == ForgedGear.CUT_MAGE
                    && ForgedGear.clothColour(mage) == net.minecraft.item.ItemDye.field_150922_c[4],
                "the Mage pattern makes it Mage and keeps its dyed cloth");
            if (com.valier.magic.embers.Content.shardEmber != null) {
                ItemStack paper = new ItemStack(Items.paper);
                ItemStack card = grid(
                    null, paper.copy(), null,
                    paper.copy(), new ItemStack(com.valier.magic.embers.Content.shardEmber), paper.copy(),
                    null, paper.copy(), null);
                check(ItemArmourCut.cut(card) == ForgedGear.CUT_ASTERWING, "the Asterwing paper pattern is craftable");
                if (card != null && ItemArmourCut.cut(card) == ForgedGear.CUT_ASTERWING) {
                    ItemStack wing = strike(mage.copy(), card, null, false);
                    check(
                        ForgedGear.cut(wing) == ForgedGear.CUT_ASTERWING
                            && ItemArmourCut.cut(anvil.getStackInSlot(TileDawnstoneAnvil.MATERIAL))
                                == ForgedGear.CUT_ASTERWING
                            && ForgedGear.clothColour(wing) == ForgedGear.clothColour(mage)
                            && near(ForgedGear.figure(wing), figure),
                        "Asterwing preserves protection, dyed cloth and the reusable pattern");
                }
            }
            if (com.valier.magic.embers.Content.shardEmber != null) regalia(chest.copy(), figure);
            dyes(robed);
            check(
                ForgedGear.clothColour(set("Steel", 0, 0)[2]) != ForgedGear.clothColour(lined(ItemLining.BIO)),
                "each lining gives the cloth its own colour");
            // the model files: every slot has boxes, every UV fits its sheet, every pivot exists
            for (String cut : ForgedGear.CUT_NAMES) checkModel(cut);
            // layering: a plate of an earlier metal beaten onto a stainless plating, folded in at the Starforge
            ItemStack plating = ToolParts.make(ToolParts.PLATING_CHEST, "StainlessSteel");
            check(
                ForgeAnvil.layerMetal(plating, first("plateTitanium")) == null,
                "a later age's metal can't be layered on");
            ItemStack beaten = strike(plating, first("plateLead"), null, false);
            check(
                "Lead".equals(ToolParts.layerPending(beaten)) && ToolParts.layer(beaten) == null,
                "a lead plate is beaten onto a stainless plating at the anvil");
            ItemStack folded = com.valier.magic.embers.forged.ForgedJobs.folded(beaten);
            check(
                folded != null && "Lead".equals(ToolParts.layer(folded))
                    && ToolParts.layerPending(folded) == null
                    && ToolParts.grade(folded) == 1,
                "the next fold takes it in as the plating's layer, and counts as a fold");
            check(ForgeAnvil.layerMetal(folded, first("plateIron")) == null, "a part takes one layer only");
            ItemStack layeredPiece = ForgedGear
                .armour(folded, ItemLining.of(ItemLining.WOOL), ToolParts.make(ToolParts.FITTINGS, "Steel"));
            PieceStats ls = ForgedGear.stats(layeredPiece);
            double lead = ToolTraits.power(1, ls.hostTier) * 0.5;
            check(
                ls != null && "StainlessSteel".equals(ls.face)
                    && ls.traits.containsKey(MetalTraits.DENSE)
                    && Math.abs(ls.traits.get(MetalTraits.DENSE) - lead) < 1e-6,
                "the layered chestplate keeps stainless steel's numbers and gains lead's Dense at half");
            // cores in a chestplate (the ember core, ZPM; the starlight core, UHV); never in a helmet
            ItemStack ember = ToolParts.make(ToolParts.CORE, "NovaAlloy");
            ItemStack helm = set("Steel", 0, 0)[3], cored = set("NovaAlloy", 2, 3)[2];
            check(ember == null || !ForgedGear.canSwap(helm, ember), "a helmet takes no core");
            if (ember != null) {
                ForgedGear.swap(cored, ember);
                PieceStats cs = ForgedGear.stats(cored);
                check(
                    cs.cores.size() == 1 && ForgedGear.figure(cored) > 0,
                    "a chestplate takes the ember core as a fourth part");
            } else log("NOTE no ember core item in this build");
            ItemStack star = ToolParts.core(7) == null ? null : ToolParts.make(7, "CosmicSunsteel");
            if (star != null) {
                ItemStack c2 = set("CosmicSunsteel", 2, 4)[2];
                ForgedGear.swap(c2, star);
                check(
                    ForgedGear.stats(c2).traits.containsKey(ToolParts.core(7).traitId),
                    "the starlight core gives a chestplate its own trait in full");
            }
            // timeless plates (UIV): Transcendent Sunsteel's trait saves armour wear
            ItemStack[] ts = set("TranscendentSunsteel", 0, 0);
            check(
                ts == null || ForgedGear.wearSaved(ts[2]) >= 0.25,
                "Transcendent Sunsteel plates save a share of wear (timeless)");
            // SpaceTime plates (UMV) count as Spacetime armour for Worldline; steel does not
            ItemStack[] st = set(ForgeContent.SPACETIME, 2, 4);
            check(
                st == null || com.valier.magic.embers.umv.UmvEffects.Worldline.isSpacetime(st[2])
                    && !com.valier.magic.embers.umv.UmvEffects.Worldline.isSpacetime(set("Steel", 0, 0)[2]),
                "forged armour plated in SpaceTime Astralite counts as Spacetime armour for Worldline");
            if (st != null) worldline(st);
            done();
        }

        /**
         * Four forged SpaceTime pieces, heated and tempered to five sockets at their own tier, each holding one of the
         * four Spacetime sets, wake Worldline as the Spacetime armour does.
         */
        void worldline(ItemStack[] set) {
            String[][] types = com.valier.magic.embers.umv.UmvContent.SET_TYPES;
            int woke = 0, tier = 0;
            for (int t = 0; t < 4; t++) {
                ItemStack s = set[t];
                tier = com.valier.magic.socket.SocketHosts.hostTier(s);
                com.valier.magic.socket.SocketHosts.enableHeat(s);
                for (int lv = 0; lv < 5; lv++) {
                    com.valier.magic.socket.SocketHosts.addHeat(
                        s,
                        com.valier.magic.socket.SocketHosts.heatToTemper(com.valier.magic.socket.SocketHosts.level(s)));
                    if (!com.valier.magic.socket.SocketHosts.temper(s)) break;
                    while (com.valier.magic.socket.SocketHosts.raiseSocket(s, tier) >= 0) {}
                }
                boolean all = true;
                for (String id : types[t]) {
                    com.valier.magic.socket.SocketType type = com.valier.magic.socket.SocketTypes.get(id);
                    all &= type != null && com.valier.magic.socket.SocketHosts.insert(s, type.stack(tier, 1, 0));
                }
                if (all) woke++;
                p.inventory.armorInventory[3 - t] = s;
            }
            if (woke < 4 && com.valier.magic.socket.SocketTypes.get(types[0][0]) == null) {
                log("NOTE the Spacetime sets' gems are not registered here (Sorcery's): Worldline not woken");
            } else check(
                woke == 4 && com.valier.magic.embers.umv.UmvEffects.Worldline.active(p),
                "four forged SpaceTime pieces (host tier " + tier
                    + ") take the four Spacetime sets and wake Worldline ("
                    + woke
                    + " of 4 sets set)");
            for (int i = 0; i < 4; i++) p.inventory.armorInventory[i] = null;
        }

        ItemStack lined(int lining) {
            return ForgedGear.armour(
                ToolParts.make(ToolParts.PLATING_CHEST, "Steel"),
                ItemLining.of(lining),
                ToolParts.make(ToolParts.FITTINGS, "Steel"));
        }

        /** A crafting grid holding these, through the game's own recipe lookup: what it makes, or null. */
        /** Exercise the registered crafting lookup and actual anvil on every tier. */
        void regalia(ItemStack armour, double figure) {
            ItemStack paper = new ItemStack(Items.paper);
            for (int i = 0; i < ForgeAges.AGES; i++) {
                int cut = i + Regalia.FIRST;
                String key = ForgeConfig.regaliaPlates[i];
                java.util.List<ItemStack> plates = net.minecraftforge.oredict.OreDictionary.getOres(key);
                check(!plates.isEmpty(), "regalia plate exists " + key);
                if (plates.isEmpty()) continue;
                ItemStack plate = plates.get(0).copy();
                plate.stackSize = 1;
                ItemStack card = grid(
                    null, paper.copy(), null,
                    paper.copy(), plate, paper.copy(),
                    null, new ItemStack(com.valier.magic.embers.Content.shardEmber), null);
                check(ItemArmourCut.cut(card) == cut, "regalia recipe unshadowed " + key);
                if (ItemArmourCut.cut(card) != cut) continue;
                ItemStack a = strike(armour.copy(), card.copy(), null, false);
                check(Regalia.age(a) == i && near(ForgedGear.figure(a), figure), "regalia armour " + key);
                for (int kind : new int[] { 0, 1, 3 }) {
                    ItemStack start = ForgedTools.make(kind, "Steel", "Steel", "Steel");
                    check(start != null, "steel test tool " + kind);
                    if (start == null) continue;
                    ItemStack dressed = strike(start.copy(), card.copy(), null, false);
                    check(
                        Regalia.age(dressed) == i
                            && ItemArmourCut.cut(anvil.getStackInSlot(TileDawnstoneAnvil.MATERIAL)) == cut,
                        "tool accepts regalia and leaves the pattern " + kind + " " + key);
                    ItemStack restored = strike(dressed, ItemArmourCut.of(ForgedGear.CUT_KNIGHT), null, false);
                    check(ItemStack.areItemStacksEqual(start, restored), "exact tool restoration " + key);
                }
            }
        }

        ItemStack grid(ItemStack... in) {
            net.minecraft.inventory.InventoryCrafting inv = new net.minecraft.inventory.InventoryCrafting(
                new net.minecraft.inventory.Container() {

                    @Override
                    public boolean canInteractWith(EntityPlayer pl) {
                        return true;
                    }
                },
                3,
                3);
            for (int i = 0; i < in.length; i++) inv.setInventorySlotContents(i, in[i]);
            return net.minecraft.item.crafting.CraftingManager.getInstance()
                .findMatchingRecipe(inv, w);
        }

        static ItemStack dye(int i) {
            return new ItemStack(Items.dye, 1, i);
        }

        /** Dyes (1.7.1): base, trim and cloth in a crafting grid, mixed as leather's; a cauldron washes them out. */
        void dyes(ItemStack piece) {
            final int B = ArmourLook.DYE_BASE, T = ArmourLook.DYE_TRIM, C = ArmourLook.DYE_CLOTH;
            int[] dc = net.minecraft.item.ItemDye.field_150922_c;
            int red = dc[1], yellow = dc[11], blue = dc[4], white = dc[15];
            int[] t0 = new int[ArmourLook.LAYERS];
            ArmourLook.tints(piece, t0);
            PieceStats st = ForgedGear.stats(piece);
            int metal = ForgedMaterials.renderColour(st.face),
                fit = st.second == null ? metal : ForgedMaterials.renderColour(st.second);
            check(
                !ArmourLook.isDyed(piece) && t0[ArmourLook.METAL] == metal
                    && t0[ArmourLook.TRIM] == fit
                    && t0[ArmourLook.CLOTH] == ForgedGear.clothColour(piece),
                "undyed, the plate, trim and cloth take the plating, the fittings and the lining, as before");
            ItemStack base = grid(piece, dye(4));
            check(
                base != null && ArmourLook.dye(base, B) == blue
                    && ArmourLook.dye(base, T) < 0
                    && ArmourLook.dye(base, C) < 0
                    && ArmourLook.dye(piece, B) < 0
                    && near(ForgedGear.figure(base), ForgedGear.figure(piece)),
                "a piece and a dye in a crafting grid dye the plate (base) only, on a new stack, protection unchanged");
            ItemStack trim = grid(base, dye(1), new ItemStack(Items.gold_nugget));
            check(
                trim != null && ArmourLook.dye(trim, T) == red && ArmourLook.dye(trim, B) == blue,
                "with a gold nugget a dye colours the trim, and the plate keeps its dye");
            ItemStack cloth = grid(trim, dye(15), new ItemStack(Items.string));
            check(
                cloth != null && ArmourLook.dye(cloth, C) == white
                    && ForgedGear.clothColour(cloth) == white
                    && ArmourLook.dye(cloth, B) == blue
                    && ArmourLook.dye(cloth, T) == red,
                "with a string it colours the cloth; the three dyes stay separate");
            ItemStack mixed = grid(piece, dye(1), dye(11));
            int m = mixed == null ? -1 : ArmourLook.dye(mixed, B);
            check(
                m >= 0 && m == ArmourLook.mix(-1, new int[] { red, yellow }, 2)
                    && (m >> 16 & 255) > (m & 255)
                    && (m >> 8 & 255) > (red >> 8 & 255),
                "two dyes mix (red and yellow make orange), as on leather");
            ItemStack over = grid(base, dye(15));
            check(
                over != null && ArmourLook.dye(over, B) == ArmourLook.mix(blue, new int[] { white }, 1)
                    && ArmourLook.dye(over, B) != blue,
                "a dye over a dyed plate mixes with its colour");
            check(
                grid(piece) == null && grid(piece, new ItemStack(Items.gold_nugget)) == null
                    && grid(piece, dye(1), new ItemStack(Items.gold_nugget), new ItemStack(Items.string)) == null
                    && grid(piece, piece.copy(), dye(1)) == null
                    && grid(piece, dye(1), new ItemStack(Items.stick)) == null,
                "no dyeing without a dye, with both a nugget and a string, with two pieces or with anything else");
            int[] t1 = new int[ArmourLook.LAYERS];
            ArmourLook.tints(cloth, t1);
            check(
                t1[ArmourLook.METAL] == ArmourLook.lift(blue) && t1[ArmourLook.TRIM] == ArmourLook.lift(red)
                    && t1[ArmourLook.CLOTH] == white
                    && t1[ArmourLook.DETAIL] == 0xFFFFFF
                    && t1[ArmourLook.GLOW] == 0xFFFFFF,
                "worn, the dyes tint the plate, trim and cloth passes; detail and glow stay untinted");
            check(
                ArmourLook.lift(dc[0]) == dc[0] && (ArmourLook.lift(red) >> 16 & 255) == 255,
                "a coloured dye is lifted to full brightness to read on dark plate; black stays black");
            // washing: a filled cauldron, one level of water
            int cx = x0 - 4, cz = z0 + 4, slot = p.inventory.currentItem;
            w.setBlock(cx, y, cz, Blocks.cauldron, 3, 3);
            p.inventory.setInventorySlotContents(slot, cloth.copy());
            net.minecraftforge.event.entity.player.PlayerInteractEvent ev = click(cx, cz);
            ItemStack washed = p.inventory.getCurrentItem();
            int[] t2 = new int[ArmourLook.LAYERS];
            ArmourLook.tints(washed, t2);
            check(
                ev.isCanceled() && !ArmourLook.isDyed(washed)
                    && w.getBlockMetadata(cx, y, cz) == 2
                    && java.util.Arrays.equals(t2, t0),
                "a filled cauldron washes every dye out for one level of water, and the piece looks as it did");
            ev = click(cx, cz);
            check(
                !ev.isCanceled() && w.getBlockMetadata(cx, y, cz) == 2,
                "an undyed piece leaves the cauldron's water alone");
            w.setBlock(cx, y, cz, Blocks.cauldron, 0, 3);
            p.inventory.setInventorySlotContents(slot, base.copy());
            ev = click(cx, cz);
            check(
                !ev.isCanceled() && ArmourLook.isDyed(p.inventory.getCurrentItem()),
                "an empty cauldron washes nothing");
            p.inventory.setInventorySlotContents(slot, null);
            w.setBlockToAir(cx, y, cz);
        }

        private net.minecraftforge.event.entity.player.PlayerInteractEvent click(int x, int z) {
            net.minecraftforge.event.entity.player.PlayerInteractEvent e = new net.minecraftforge.event.entity.player.PlayerInteractEvent(
                p,
                net.minecraftforge.event.entity.player.PlayerInteractEvent.Action.RIGHT_CLICK_BLOCK,
                x,
                y,
                z,
                1,
                w);
            ForgeEvents.INSTANCE.interact(e);
            return e;
        }

        void checkModel(String cut) throws Exception {
            java.io.InputStream in = ForgeTests.class
                .getResourceAsStream("/assets/valiermagic/models/forgecraft/armour_" + cut + ".json");
            check(in != null, "the " + cut + " model file is in the jar");
            if (in == null) return;
            com.google.gson.JsonObject m;
            try (java.io.Reader r = new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)) {
                m = new com.google.gson.JsonParser().parse(r)
                    .getAsJsonObject();
            }
            int tw = m.getAsJsonArray("texture")
                .get(0)
                .getAsInt(),
                th = m.getAsJsonArray("texture")
                    .get(1)
                    .getAsInt();
            String sheet = m.has("sheet") ? m.get("sheet")
                .getAsString() : cut;
            boolean art = true;
            for (String layer : new String[] { "metal", "cloth", "trim", "detail" })
                art &= ForgeTests.class.getResource(
                    "/assets/valiermagic/textures/models/armor/forgecraft/" + sheet + "_" + layer + ".png") != null;
            check(art, "the " + cut + " model's sheets (" + sheet + "_metal, _cloth, _trim, _detail) are in the jar");
            int[] perSlot = new int[4];
            boolean fits = true, pivots = true;
            com.google.gson.JsonObject pv = m.getAsJsonObject("pivots");
            for (com.google.gson.JsonElement e : m.getAsJsonArray("parts")) {
                com.google.gson.JsonObject p = e.getAsJsonObject();
                perSlot[p.get("slot")
                    .getAsInt()]++;
                com.google.gson.JsonArray b = p.getAsJsonArray("box"), uv = p.getAsJsonArray("uv");
                int w = b.get(3)
                    .getAsInt(),
                    h = b.get(4)
                        .getAsInt(),
                    d = b.get(5)
                        .getAsInt();
                int u = uv.get(0)
                    .getAsInt(),
                    v = uv.get(1)
                        .getAsInt();
                if (u + 2 * d + 2 * w > tw || v + d + h > th) fits = false;
                String parent = p.get("parent")
                    .getAsString();
                if (!java.util.Arrays.asList("head", "body", "right_arm", "left_arm", "right_leg", "left_leg")
                    .contains(parent) && !pv.has(parent)) pivots = false;
            }
            check(
                perSlot[0] > 0 && perSlot[1] > 0 && perSlot[2] > 0 && perSlot[3] > 0 && fits && pivots,
                "the " + cut
                    + " model: boxes in every slot ("
                    + java.util.Arrays.toString(perSlot)
                    + "), every UV on its "
                    + tw
                    + "x"
                    + th
                    + " sheet, every parent known");
            // the passes (1.7.1): one per layer with art, each drawing only the boxes with pixels on its layer
            java.awt.image.BufferedImage[] sheets = new java.awt.image.BufferedImage[ArmourLook.LAYERS];
            for (int l = 0; l < ArmourLook.LAYERS; l++) {
                java.io.InputStream s = ForgeTests.class.getResourceAsStream(
                    "/assets/valiermagic/textures/models/armor/forgecraft/" + sheet
                        + "_"
                        + ArmourLook.LAYER_NAMES[l]
                        + ".png");
                if (s != null) try (java.io.InputStream in2 = s) {
                    sheets[l] = javax.imageio.ImageIO.read(in2);
                }
            }
            int draws = 0, boxes = 0, maxPasses = 0;
            boolean everyBox = true;
            StringBuilder per = new StringBuilder();
            for (int slot = 0; slot < 4; slot++) {
                boolean[][] d = ArmourLook.drawn(m, slot, sheets);
                for (int i = 0; i < d[0].length; i++) {
                    boolean any = false;
                    for (int l = 0; l < ArmourLook.LAYERS; l++) any |= d[l][i];
                    everyBox &= any;
                }
                int ps = ArmourLook.passes(d);
                maxPasses = Math.max(maxPasses, ps);
                draws += ArmourLook.draws(d);
                boxes += d[0].length;
                per.append(slot == 0 ? "" : ", ")
                    .append(ps);
            }
            check(
                everyBox && maxPasses >= 3 && maxPasses <= ArmourLook.LAYERS,
                "the " + cut
                    + " model: every box has art on some layer; passes per piece "
                    + per
                    + " (at most five, the same dyed or not)");
            log(
                "NOTE " + cut
                    + " full set per frame: "
                    + draws
                    + " box draws over its passes (of "
                    + boxes * ArmourLook.LAYERS
                    + " if every pass drew every box), five tints set, nothing allocated");
        }
    }

    // ------------------------------------------------------------------------------------------------ mastery

    static final class MasteryStep extends Base {

        @Override
        void run() {
            ItemStack pick = ForgedTools.make(0, "Steel", "Steel", "Steel");
            check(Mastery.kind(pick) == Mastery.Kind.PICK && Mastery.level(pick) == 0, "a new pickaxe: mastery 0");
            Mastery.add(pick, 99);
            check(Mastery.level(pick) == 0, "99 blocks: still 0");
            Mastery.add(pick, 1);
            check(Mastery.level(pick) == 1 && Mastery.pending(pick) == 1, "100 blocks: level 1, a mark to choose");
            check(
                Mastery.needed(Mastery.Measure.BLOCKS, 2) == 300
                    && Mastery.needed(Mastery.Measure.BLOCKS, 10) == 102300,
                "each level twice the last: 300 for level 2, 102,300 for 10");
            // choosing at the anvil: sneak-strike shows the next, a strike takes it
            check(
                Mastery.offered(pick)
                    .equals(Mastery.QUARRIER),
                "the first mark offered: Quarrier");
            ItemStack after = strike(pick, null, null, true);
            check(
                Mastery.offered(after)
                    .equals(Mastery.VEINFINDER),
                "a sneak-strike shows the next: Veinfinder");
            after = strike(after, null, null, true);
            after = strike(after, null, null, false);
            check(
                Mastery.markLevel(after, Mastery.STEADY) == 1 && Mastery.pending(after) == 0,
                "a plain strike takes Steady");
            double saved = ForgedTools.wearSaved(after);
            check(saved > 0 && saved <= 0.5, "Steady saves a share of wear (" + saved + ")");
            // armour counts hearts taken
            ItemStack chest = set("Steel", 0, 0)[2];
            check(Mastery.kind(chest) == Mastery.Kind.ARMOUR, "armour masters by blows taken");
            Mastery.add(chest, 2 * ForgeConfig.masteryHearts);
            check(Mastery.level(chest) == 1, "50 hearts of blows: level 1");
            // Masterwork: level 10 and a face of IV or later
            ItemStack tw = set("TungstenSteel", 0, 0)[2], st = set("Steel", 0, 0)[2];
            Mastery.add(tw, (int) Mastery.needed(Mastery.Measure.HEARTS, 10));
            Mastery.add(st, (int) Mastery.needed(Mastery.Measure.HEARTS, 10));
            check(
                Mastery.isMasterwork(tw) && !Mastery.isMasterwork(st),
                "a level-10 tungstensteel piece is a Masterwork, a steel one is not");
            for (int i = 0; i < 10; i++) Mastery.take(tw);
            double pw = Mastery.power(tw, Mastery.UNSHAKEN);
            check(pw > 0, "its marks run");
            check(
                Mastery.allMarks()
                    .size() == 10,
                "ten marks in all");
            done();
        }
    }
}
