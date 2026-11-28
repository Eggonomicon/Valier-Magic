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
    public static com.valier.magic.sorcery.item.ItemLookingGlass lookingGlass;
    public static com.valier.magic.sorcery.item.ItemAstralSigil astralSigil;
    public static com.valier.magic.sorcery.item.ItemConstellationPaper constellationPaper;
    /** The 16 constellation gems, by constellation index ({@code valiermagic:gem_<name>}). */
    public static final com.valier.magic.sorcery.socket.ItemConstellationGem[] gems = new com.valier.magic.sorcery.socket.ItemConstellationGem[16];

    static void register() {
        component = reg(new ItemComponent(), "sorcery_component");
        rockCrystal = reg(new ItemRockCrystal(), "rock_crystal");
        wand = reg(new ItemResonatingWand(), "resonating_wand");
        tome = reg(new ItemAstralTome(), "astral_tome");
        starlitCrystal = reg(new com.valier.magic.sorcery.socket.ItemStarlitCrystal(), "starlit_crystal");
        lookingGlass = reg(new com.valier.magic.sorcery.item.ItemLookingGlass(), "looking_glass");
        astralSigil = reg(new com.valier.magic.sorcery.item.ItemAstralSigil(), "astral_sigil");
        constellationPaper = reg(new com.valier.magic.sorcery.item.ItemConstellationPaper(), "constellation_paper");
        for (com.valier.magic.sorcery.sky.Constellation c : com.valier.magic.sorcery.sky.Constellations.ALL)
            gems[c.index] = reg(new com.valier.magic.sorcery.socket.ItemConstellationGem(c), "gem_" + c.name);
        for (com.valier.magic.sorcery.socket.ItemConstellationGem g : gems) // any constellation gem (quests, recipes)
            OreDictionary.registerOre("gemConstellation", new ItemStack(g, 1, OreDictionary.WILDCARD_VALUE));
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
