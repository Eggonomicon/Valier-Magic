package com.valier.magic.client.dev;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.registry.GameRegistry;

/**
 * Dev client with {@code -PvalierWiki} only: stand-ins for the GTNH reward items our quests give (Enhanced Loot Bags'
 * tier bags and the core mod's Dark Wizard coins), which the dev client doesn't load, so the quest-page screenshots
 * show the rewards by name instead of BetterQuesting's "Item Placeholder". Never registered in play.
 */
final class DevStubs {

    private DevStubs() {}

    static void register() {
        if (!Loader.isModLoaded("enhancedlootbags"))
            as("enhancedlootbags", () -> GameRegistry.registerItem(new LootBag(), "lootbag"));
        if (!Loader.isModLoaded("dreamcraft")) as("dreamcraft", () -> {
            String[] coins = { "CoinDarkWizard", "CoinDarkWizardI", "CoinDarkWizardII", "CoinDarkWizardIII",
                "CoinDarkWizardIV" };
            for (int i = 0; i < coins.length; i++) GameRegistry.registerItem(new Coin(i), coins[i]);
        });
    }

    /**
     * FML names an item after the mod being loaded and ignores registerItem's mod id (these came out as
     * valiermagic:lootbag, so the quest pages still showed "Item Placeholder"): for a stand-in under another mod's
     * name, a dummy container with that id is the active one for the moment.
     */
    static void as(String modId, Runnable register) {
        Object controller = null, before = null;
        java.lang.reflect.Field active = null;
        try {
            java.lang.reflect.Field f = Loader.class.getDeclaredField("modController");
            f.setAccessible(true);
            controller = f.get(Loader.instance());
            active = controller.getClass()
                .getDeclaredField("activeContainer");
            active.setAccessible(true);
            before = active.get(controller);
            cpw.mods.fml.common.ModMetadata md = new cpw.mods.fml.common.ModMetadata();
            md.modId = modId;
            md.name = modId;
            active.set(controller, new cpw.mods.fml.common.DummyModContainer(md));
        } catch (Throwable t) {
            active = null; // registered under our own id then: the page shows a placeholder, nothing worse
        }
        try {
            register.run();
        } finally {
            if (active != null) try {
                active.set(controller, before);
            } catch (Throwable ignored) {}
        }
    }

    /** GTNH's loot bag groups by damage value, as the quest rewards use them. */
    static String bag(int damage) {
        return switch (damage) {
            case 1 -> "Basic Stone Age";
            case 2 -> "Steam Age";
            case 4 -> "Tier 1 (LV)";
            case 5 -> "Tier 2 (MV)";
            case 6 -> "Tier 3 (HV)";
            case 7 -> "Tier 4 (EV)";
            case 8 -> "Tier 5 (IV)";
            case 41 -> "Tier 6 (LuV)";
            case 42 -> "Tier 7 (ZPM)";
            case 43 -> "Tier 8 (UV)";
            case 44 -> "Tier 9 (UHV)";
            case 12 -> "Grandmaster Magic";
            case 14 -> "Legendary";
            default -> "Group " + damage;
        };
    }

    static final class LootBag extends Item {

        LootBag() {
            setHasSubtypes(true);
            setUnlocalizedName("devstub.lootbag");
            setTextureName("minecraft:leather");
        }

        @Override
        public String getItemStackDisplayName(ItemStack s) {
            return "Loot Bag: " + bag(s.getItemDamage());
        }
    }

    static final class Coin extends Item {

        final int tier;

        Coin(int tier) {
            this.tier = tier;
            setUnlocalizedName("devstub.coin" + tier);
            setTextureName("minecraft:gold_nugget");
        }

        @Override
        public String getItemStackDisplayName(ItemStack s) {
            return "Dark Wizard Coin" + new String[] { "", " I", " II", " III", " IV" }[Math.max(0, Math.min(4, tier))];
        }
    }
}
