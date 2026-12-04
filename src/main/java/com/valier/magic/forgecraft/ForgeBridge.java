package com.valier.magic.forgecraft;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.world.World;

/**
 * Everything Forgecraft needs from GregTech, in one place: {@code forgecraft.gt.GtForge} implements it when GregTech is
 * loaded. A build without GregTech (the Magi-Tech fork) gets this plain version: armour without GT's hazard check, no
 * GT recipes, braces or GT metal traits, and supplies its own where it wants them.
 */
public class ForgeBridge {

    private static ForgeBridge instance = new ForgeBridge();

    public static ForgeBridge get() {
        return instance;
    }

    /** Called by the GT bridge in preInit, before Forgecraft registers its items. */
    public static void install(ForgeBridge b) {
        instance = b;
    }

    /** The armour item for a piece type (GT's: one that answers GT's hazard check for its sealed lining). */
    public Item armourItem(int type) {
        return new ItemForgedArmour(type);
    }

    /** postInit: part, lining, pattern and core recipes on the platform's machines. */
    public void recipes() {}

    /** Every mod's recipes exist: braces (from GT's own frame recipes). */
    public void lateRecipes() {}

    /** postInit: the metal traits from the platform's material data. */
    public void traits() {}

    /** Whether the entity wears full radiological protection. */
    public boolean radiationProtected(EntityLivingBase e) {
        return true;
    }

    /** An irradiated item's radiation on its carrier (GT's own effect). */
    public void irradiate(EntityLivingBase e, int level) {}

    /** A GT ore block (the Veinfinder mark)? */
    public boolean isOre(World w, Block b, int meta, int x, int y, int z) {
        return false;
    }

    /** Marks the ore vein round (x, z) on the player's map (VisualProspecting); false if it could not. */
    public boolean markVein(EntityPlayer p, int x, int y, int z) {
        return false;
    }

    /** EU/t of a recipe at this GT voltage tier (1 LV ...). */
    public long voltage(int tier) {
        return 8L << (2 * Math.max(0, tier));
    }

    /** Whether a GT integrated circuit (the Grand Forge's mode can also be a pattern). */
    public boolean isCircuit(net.minecraft.item.ItemStack s) {
        return false;
    }
}
