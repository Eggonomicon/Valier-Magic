package com.valier.magic.sorcery;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.oredict.OreDictionary;

import com.valier.magic.sorcery.item.ItemAstralTome;
import com.valier.magic.sorcery.item.ItemComponent;
import com.valier.magic.sorcery.item.ItemResonatingWand;
import com.valier.magic.sorcery.item.ItemRockCrystal;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/**
 * Valier Sorcery's items and their ore dictionary names. The ores get no {@code ore*} names on purpose: GregTech would
 * add its own processing for "oreAquamarine" (its Aquamarine has no crushed ores), and Valier's Matter Manipulator mod
 * treats {@code ore*} blocks as ores.
 */
public final class SorceryItems {

    private SorceryItems() {}

    public static final CreativeTabs TAB = new CreativeTabs("valiersorcery") {

        @Override
        @SideOnly(Side.CLIENT)
        public Item getTabIconItem() {
            return wand;
        }
    };

    public static ItemComponent component;
    public static ItemRockCrystal rockCrystal;
    public static ItemResonatingWand wand;
    public static ItemAstralTome tome;
    public static com.valier.magic.sorcery.socket.ItemStarlitCrystal starlitCrystal;

    static void register() {
        component = reg(new ItemComponent(), "sorcery_component");
        rockCrystal = reg(new ItemRockCrystal(), "rock_crystal");
        wand = reg(new ItemResonatingWand(), "resonating_wand");
        tome = reg(new ItemAstralTome(), "astral_tome");
        starlitCrystal = reg(new com.valier.magic.sorcery.socket.ItemStarlitCrystal(), "starlit_crystal");
        OreDictionary.registerOre("gemAquamarine", ItemComponent.make(ItemComponent.AQUAMARINE, 1));
        OreDictionary.registerOre("crystalRock", new ItemStack(rockCrystal, 1, OreDictionary.WILDCARD_VALUE));
        OreDictionary.registerOre(
            "blockMarbleBricks",
            new ItemStack(SorceryBlocks.marble, 1, SorceryBlocks.marble.meta("bricks")));
    }

    private static <I extends Item> I reg(I item, String name) {
        GameRegistry.registerItem(item, name);
        return item;
    }
}
