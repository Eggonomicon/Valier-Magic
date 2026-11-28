package com.valier.magic.embers.test;

import java.util.ArrayList;

import net.minecraft.entity.monster.EntitySpider;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.DamageSource;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.world.BlockEvent;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.augment.Augments;
import com.valier.magic.embers.augment.BlastingCoreEffect;
import com.valier.magic.embers.augment.SuperheaterEffect;
import com.valier.magic.socket.SocketHosts;
import com.valier.magic.socket.SocketPower;
import com.valier.magic.socket.SocketRecipes;
import com.valier.magic.socket.SocketTypes;
import com.valier.magic.test.SelfTests;

import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipe;

/**
 * {@code embers.augments}: Embers' augments on the core socket framework, through the game's own recipe list and the
 * real Forge events. Chunk 736, 600.
 */
final class EmbersAugmentTests {

    private EmbersAugmentTests() {}

    static void register() {
        SelfTests.register("embers.augments", Augment::new);
    }

    /** A heat-bearing, tempered host with one augment of {@code tier} socketed (through the recipe list). */
    static ItemStack hostWith(EmbersStep s, ItemStack host, ItemStack augment) {
        ItemStack h = SocketRecipes.craftAny(s.w, host, new ItemStack(Content.ancientMotiveCore));
        if (h == null) return null;
        SocketHosts.addHeat(h, SocketHosts.heatToTemper(0));
        h = SocketRecipes.craftAny(s.w, h, new ItemStack(Content.crystalEmber));
        if (h == null) return null;
        int tier = SocketHosts.tierOf(augment);
        if (tier == 0) return SocketRecipes.craftAny(s.w, h, augment); // Steam tier: the grid
        SocketHosts.raiseSocket(h, tier); // what the Socketing Table does (its own test step covers it)
        return SocketHosts.insert(h, augment) ? h : null;
    }

    static final class Augment extends EmbersStep {

        Augment() {
            super(736, 600);
        }

        @Override
        void setUp() {
            // items and recipes
            ItemStack sh0 = new ItemStack(Content.superheater, 1, 0), sh1 = new ItemStack(Content.superheater, 1, 1);
            check(
                SocketTypes.of(sh1) == Augments.superheater
                    && SocketTypes.of(new ItemStack(Content.blastingCore)) == Augments.blastingCore,
                "augments are socketables");
            check(
                sh1.getDisplayName()
                    .endsWith("(LV)")
                    && sh0.getDisplayName()
                        .endsWith("(Steam)"),
                "names show the tier: " + sh0.getDisplayName() + ", " + sh1.getDisplayName());
            boolean crafted = false;
            for (Object o : CraftingManager.getInstance()
                .getRecipeList()) {
                ItemStack out = ((IRecipe) o).getRecipeOutput();
                if (out != null && out.getItem() == Content.superheater && out.getItemDamage() == 0) crafted = true;
            }
            check(crafted, "the Steam Superheater has a crafting recipe");
            boolean lv = false, lvBlast = false;
            for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
                if (r.mOutputs.length == 0 || r.mOutputs[0] == null) continue;
                if (r.mOutputs[0].getItem() == Content.superheater && r.mOutputs[0].getItemDamage() == 1
                    && r.mEUt <= 32) lv = true;
                if (r.mOutputs[0].getItem() == Content.blastingCore && r.mOutputs[0].getItemDamage() == 1)
                    lvBlast = true;
            }
            check(lv && lvBlast, "LV assembler raises both augments to LV");
            boolean mv = false;
            for (GTRecipe r : RecipeMaps.assemblerRecipes.getAllRecipes()) {
                if (r.mOutputs.length == 0 || r.mOutputs[0] == null
                    || r.mOutputs[0].getItem() != Content.superheater
                    || r.mOutputs[0].getItemDamage() != 2) continue;
                for (ItemStack in : r.mInputs)
                    if (in != null && net.minecraftforge.oredict.OreDictionary.getOreIDs(in).length > 0
                        && java.util.Arrays.stream(net.minecraftforge.oredict.OreDictionary.getOreIDs(in))
                            .mapToObj(net.minecraftforge.oredict.OreDictionary::getOreName)
                            .anyMatch("plateStarmetal"::equals))
                        mv = r.mEUt <= 128;
            }
            check(mv, "MV assembler raises the Superheater to MV with Starmetal plates (Sorcery's metal in Embers)");

            // hosts through the grid
            ItemStack pick = new ItemStack(Items.iron_pickaxe);
            check(SocketRecipes.craftAny(w, pick, sh0) == null, "an augment won't go into a host that takes no heat");
            ItemStack heated = SocketRecipes.craftAny(w, pick, new ItemStack(Content.ancientMotiveCore));
            check(heated != null && SocketHosts.hasHeat(heated), "pick + Ancient Motive Core = it takes heat");
            if (heated == null) {
                done();
                return;
            }
            check(
                SocketRecipes.craftAny(w, heated, new ItemStack(Content.crystalEmber)) == null,
                "can't temper before the heat is full");
            SocketHosts.addHeat(heated, SocketHosts.heatToTemper(0));
            check(
                SocketRecipes
                    .craftAny(w, heated, new ItemStack(Content.crystalEmber), new ItemStack(Content.crystalEmber))
                    == null,
                "level 1 takes exactly one Ember Crystal");
            ItemStack lv1 = SocketRecipes.craftAny(w, heated, new ItemStack(Content.crystalEmber));
            check(
                lv1 != null && SocketHosts.level(lv1) == 1 && SocketHosts.slots(lv1) == 1,
                "full heat + 1 crystal = level 1, one socket");

            // Superheater: drops cooked (tier 2 on an iron pick: power 2.56 x 1.2 > 2, so every drop)
            ItemStack shPick = hostWith(
                this,
                new ItemStack(Items.iron_pickaxe),
                new ItemStack(Content.superheater, 1, 2));
            check(
                shPick != null && SocketHosts.gems(shPick)
                    .size() == 1,
                "Superheater socketed through the recipe list");
            if (shPick == null) {
                done();
                return;
            }
            double pw = SocketHosts.powerByType(shPick)
                .get(Augments.superheater);
            check(
                Math.abs(pw - SocketPower.power(2, 1, SocketHosts.hostTier(shPick))) < 1e-9
                    && SuperheaterEffect.cookChance(pw) == 1.0,
                String.format("power %.2f, cooks every drop", pw));
            FakePlayer p = player("EmbersAugments");
            p.setPosition(x0, 4, z0);
            p.inventory.currentItem = 0;
            p.inventory.mainInventory[0] = shPick;
            ArrayList<ItemStack> drops = new ArrayList<>();
            drops.add(new ItemStack(Blocks.cobblestone, 2));
            drops.add(new ItemStack(Blocks.iron_ore));
            int heat0 = SocketHosts.heat(shPick);
            MinecraftForge.EVENT_BUS
                .post(new BlockEvent.HarvestDropsEvent(x0, 4, z0, w, Blocks.stone, 0, 0, 1f, drops, p, false));
            check(
                drops.get(0)
                    .getItem() == Item_.of(Blocks.stone) && drops.get(0).stackSize == 2,
                "2 cobblestone drop as 2 stone");
            log(
                "iron ore drops as " + drops.get(1)
                    .getDisplayName());
            check(SocketHosts.heat(shPick) == heat0 + 1, "mining adds heat");

            // Superheater on a hit: burns
            ItemStack shSword = hostWith(
                this,
                new ItemStack(Items.iron_sword),
                new ItemStack(Content.superheater, 1, 1));
            EntitySpider burn = spider(x0 - 4, z0 - 4);
            p.inventory.mainInventory[0] = shSword;
            float hp0 = burn.getHealth();
            p.attackTargetEntityWithCurrentItem(burn);
            check(
                shSword != null && burn.isBurning() && burn.getHealth() < hp0,
                "a Superheater sword sets the spider alight");

            // Blasting Core on a weapon: monsters near the target hurt, the pig not
            ItemStack bcSword = hostWith(
                this,
                new ItemStack(Items.iron_sword),
                new ItemStack(Content.blastingCore, 1, 2));
            p.inventory.mainInventory[0] = bcSword;
            EntitySpider target = spider(x0 + 3, z0 + 3), near = spider(x0 + 4.5, z0 + 3);
            EntityPig pig = new EntityPig(w);
            pig.setPosition(x0 + 3, 4, z0 + 4.5);
            w.spawnEntityInWorld(pig);
            float nearHp = near.getHealth(), pigHp = pig.getHealth();
            p.attackTargetEntityWithCurrentItem(target);
            double bpw = bcSword == null ? 0
                : SocketHosts.powerByType(bcSword)
                    .get(Augments.blastingCore);
            check(
                near.getHealth() < nearHp - BlastingCoreEffect.blastDamage(bpw) + 0.5f,
                String.format("the blast hurts a spider 1.5 blocks away (%.1f -> %.1f)", nearHp, near.getHealth()));
            check(pig.getHealth() == pigHp, "but not the pig");
            check(target.getHealth() < target.getMaxHealth(), "the target took the hit");

            // Blasting Core on armour: the attacker is blown back
            ItemStack chest = hostWith(
                this,
                new ItemStack(Items.iron_chestplate),
                new ItemStack(Content.blastingCore, 1, 1));
            p.inventory.mainInventory[0] = null;
            p.inventory.armorInventory[2] = chest;
            EntitySpider attacker = spider(x0 + 1, z0);
            float aHp = attacker.getHealth();
            attacker.motionX = attacker.motionZ = 0;
            MinecraftForge.EVENT_BUS.post(new LivingHurtEvent(p, DamageSource.causeMobDamage(attacker), 2f));
            check(
                chest != null && attacker.motionX > 0.1 && attacker.getHealth() < aHp,
                String.format(
                    "armour blows the attacker back (motion %.2f, hp %.1f -> %.1f)",
                    attacker.motionX,
                    aHp,
                    attacker.getHealth()));
            check(chest != null && SocketHosts.heat(chest) == 1, "taking a hit heats the armour");
            p.inventory.armorInventory[2] = null;

            // taking it out again
            ItemStack bare = SocketRecipes.craftAny(w, shPick, com.valier.magic.test.TestArea.gtHammer());
            check(
                bare != null && SocketHosts.gems(bare)
                    .isEmpty() && SocketHosts.slots(bare) == 1,
                "a GregTech hammer takes the Superheater out, the socket stays");
            done();
        }

        EntitySpider spider(double x, double z) {
            EntitySpider s = new EntitySpider(w);
            s.setPosition(x, 4, z);
            w.spawnEntityInWorld(s);
            return s;
        }
    }

    /** Item of a block, for comparisons. */
    static final class Item_ {

        static net.minecraft.item.Item of(net.minecraft.block.Block b) {
            return net.minecraft.item.Item.getItemFromBlock(b);
        }
    }
}
