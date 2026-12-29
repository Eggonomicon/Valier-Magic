package com.valier.magic.forgecraft;

import java.util.HashSet;
import java.util.Set;

import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.oredict.ShapedOreRecipe;

import com.valier.magic.embers.Content;
import com.valier.magic.embers.forged.ForgedTools;

import cpw.mods.fml.common.registry.GameRegistry;

/** One re-usable forging card per age. No stats, base materials, damage or socket data are modified. */
public final class Regalia {

    private Regalia() {}

    public static final int FIRST = ForgedGear.CUT_ASTERWING + 1;

    static String[] defaultPlates() {
        return new String[] { "plateBronze", "plateSteel", "plateAluminium", "plateStainlessSteel", "plateTitanium",
            "plateTungstenSteel", "plateHSSG", "plateNaquadahAlloy", "plateNeutronium", "plateCosmicNeutronium",
            "plateInfinity", "plateTranscendentMetal", "plateSpaceTime", "plateMagmatter" };
    }

    static String[] validate(String[] gates) {
        if (gates.length != ForgeAges.AGES) throw new IllegalArgumentException("Regalia needs one plate per age");
        Set<String> seen = new HashSet<>();
        for (String key : gates) {
            if (key == null || !key.matches("plate[A-Z][a-zA-Z0-9]*") || !seen.add(key))
                throw new IllegalArgumentException("Invalid or duplicate Regalia plate " + key);
        }
        return gates.clone();
    }

    static void recipes() {
        if (Content.shardEmber == null) return;
        for (int age = 0; age < ForgeAges.AGES; age++) {
            GameRegistry.addRecipe(
                new ShapedOreRecipe(
                    ItemArmourCut.of(FIRST + age),
                    " P ",
                    "PGP",
                    " S ",
                    'P',
                    Items.paper,
                    'G',
                    ForgeConfig.regaliaPlates[age],
                    'S',
                    Content.shardEmber));
        }
    }

    public static boolean supports(int kind) {
        return kind == 0 || kind == 1 || kind == 3;
    }

    /** Shared graphics contract. Returns the cosmetic set age, or -1 if ordinary, malformed or unsupported. */
    public static int age(ItemStack s) {
        int cut;
        if (ForgedGear.isArmour(s)) cut = ForgedGear.cut(s);
        else {
            if (!supports(ForgedTools.kind(s))) return -1;
            NBTTagCompound tag = ForgedTools.tag(s);
            if (tag == null || !tag.hasKey(ForgedGear.CUT, 3)) return -1;
            cut = tag.getInteger(ForgedGear.CUT);
        }
        return cut >= FIRST && cut < ForgedGear.CUTS ? cut - FIRST : -1;
    }

    static boolean acceptsTool(ItemStack host, int cut) {
        if (!supports(ForgedTools.kind(host)) || host.stackSize != 1 || ForgedTools.tag(host) == null) return false;
        return cut >= FIRST && cut < ForgedGear.CUTS || cut == ForgedGear.CUT_KNIGHT && age(host) >= 0;
    }

    /** The Knight card removes the cosmetic entry, restoring the exact pre-card tool tag. */
    static boolean dressTool(ItemStack host, int cut) {
        if (!acceptsTool(host, cut)) return false;
        NBTTagCompound tag = ForgedTools.tag(host);
        if (cut == ForgedGear.CUT_KNIGHT) tag.removeTag(ForgedGear.CUT);
        else {
            if (age(host) == cut - FIRST) return false;
            tag.setInteger(ForgedGear.CUT, cut);
        }
        return true;
    }
}
