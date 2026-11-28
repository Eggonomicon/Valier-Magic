package com.valier.magic.sorcery.test;

import static com.valier.magic.sorcery.test.SelfTest.check;

import java.util.UUID;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import com.mojang.authlib.GameProfile;
import com.valier.magic.sorcery.SorceryBlocks;
import com.valier.magic.sorcery.SorceryConfig;
import com.valier.magic.sorcery.altar.AltarRecipe;
import com.valier.magic.sorcery.altar.AltarRecipes;
import com.valier.magic.sorcery.altar.TileLuminousTable;
import com.valier.magic.sorcery.item.ItemComponent;

/**
 * {@code vsorcery selftest altar}: a Luminous Crafting Table at y 200 gathers starlight at midnight, none at noon and
 * none under a roof; crafts Starlit Parchment in the recipe's time, using the inputs and the starlight; doesn't craft
 * without enough starlight, with a wrong pattern or a full output slot; opens Basic Craft for its crafter; and keeps
 * its state through NBT.
 */
final class AltarTest {

    private AltarTest() {}

    static void run() {
        WorldServer w = DimensionManager.getWorld(0);
        int cx = SelfTest.CX + 30, cz = SelfTest.CZ;
        SelfTest.load(w, cx - 1, cz - 1, cx + 1, cz + 1);
        int x = (cx << 4) + 8, y = 200, z = (cz << 4) + 8;
        for (int yy = y; yy < 256; yy++) w.setBlockToAir(x, yy, z);
        w.setBlock(x, y, z, SorceryBlocks.luminousTable);
        TileLuminousTable t = (TileLuminousTable) w.getTileEntity(x, y, z);
        check(t != null, "placing the block makes its tile");
        if (t == null) return;

        long time = w.getWorldTime();
        boolean raining = w.getWorldInfo()
            .isRaining(),
            thundering = w.getWorldInfo()
                .isThundering();
        FakePlayer crafter = FakePlayerFactory
            .get(w, new GameProfile(UUID.fromString("5e1f7e57-0000-4000-8000-00000000a17a"), "vsorcery_crafter"));
        try {
            SkyTest.clearWeather(w);
            w.setWorldTime(18000);
            t.starlight = 0;
            t.gather(4);
            double night = t.starlight;
            check(night > 0, "at midnight it gathers starlight (" + SkyTest.fmt(night) + " in 4 ticks)");
            w.setWorldTime(6000);
            t.starlight = 0;
            t.gather(4);
            check(t.starlight == 0, "at noon it gathers none");
            w.setWorldTime(18000);
            w.setBlock(x, y + 4, z, Blocks.stone);
            t.starlight = 0;
            t.gather(4);
            check(t.starlight == 0, "under a roof it gathers none");
            w.setBlockToAir(x, y + 4, z);
            t.starlight = SorceryConfig.tableBuffer + 50;
            t.gather(4);
            check(t.starlight <= SorceryConfig.tableBuffer, "it holds at most " + SorceryConfig.tableBuffer);

            AltarRecipe r = AltarRecipes.byId("parchment");
            check(r != null, "the parchment recipe exists");
            if (r == null) return;
            crafter.getEntityData()
                .removeTag(net.minecraft.entity.player.EntityPlayer.PERSISTED_NBT_TAG);
            com.valier.magic.codex.Codex.force(crafter, "sorcery.luminous_table"); // what Basic Craft needs
            t.setCrafter(crafter);
            w.playerEntities.add(crafter); // the table finds its crafter among the world's players
            putParchment(t, 2);
            t.starlight = r.starlight + 300;
            w.setWorldTime(6000); // noon: nothing gathered while crafting, so the starlight count is exact
            check(t.recipe() == r, "the grid matches the parchment recipe");
            for (int i = 0; i < r.ticks - 1; i++) t.updateEntity();
            check(
                t.getStackInSlot(TileLuminousTable.OUTPUT) == null && t.progress == r.ticks - 1,
                "nothing yet one tick before the end");
            t.updateEntity();
            ItemStack out = t.getStackInSlot(TileLuminousTable.OUTPUT);
            check(
                out != null && out.getItem() == r.output()
                    .getItem() && out.getItemDamage() == ItemComponent.PARCHMENT && out.stackSize == 4,
                "after " + r.ticks + " ticks: 4 Starlit Parchment");
            check(
                t.getStackInSlot(1) != null && t.getStackInSlot(1).stackSize == 1 && t.getStackInSlot(4).stackSize == 1,
                "one of each input was used");
            check(
                Math.abs(t.starlight - 300) < 1e-6,
                "and " + r.starlight + " starlight (" + SkyTest.fmt(t.starlight) + " left)");
            check(
                com.valier.magic.codex.Codex.knows(crafter, "sorcery.basic_craft"),
                "the first craft unlocked the research Crafting by Starlight for its crafter");

            // Not enough starlight.
            t.setInventorySlotContents(TileLuminousTable.OUTPUT, null);
            t.starlight = r.starlight - 1;
            for (int i = 0; i < r.ticks + 5; i++) t.updateEntity();
            check(t.getStackInSlot(TileLuminousTable.OUTPUT) == null, "with too little starlight nothing is made");
            // A full output slot.
            t.starlight = SorceryConfig.tableBuffer;
            t.setInventorySlotContents(TileLuminousTable.OUTPUT, new ItemStack(Items.stick, 64));
            for (int i = 0; i < r.ticks + 5; i++) t.updateEntity();
            check(
                t.getStackInSlot(TileLuminousTable.OUTPUT)
                    .getItem() == Items.stick && t.getStackInSlot(1).stackSize == 1,
                "with the output slot full of something else nothing is made or used");
            t.setInventorySlotContents(TileLuminousTable.OUTPUT, null);
            // A wrong pattern.
            t.setInventorySlotContents(0, new ItemStack(Items.paper));
            check(t.recipe() == null, "an extra item in a corner breaks the pattern");
            t.setInventorySlotContents(0, null);

            // Starlight from a neighbour (the core starlight API, what lenses and the ember bridge use).
            t.starlight = 100;
            com.valier.magic.energy.starlight.IStarlightStorage st = com.valier.magic.energy.starlight.StarlightApi
                .storage(w, x, y + 1, z, net.minecraftforge.common.util.ForgeDirection.DOWN);
            double added = st == null ? 0 : st.addStarlight(50, false);
            double removed = st == null ? 0 : st.removeStarlight(10, false);
            check(
                st != null && added == 50 && removed == 0 && t.starlight == 150,
                "the table takes starlight from a neighbour through the core API, and gives none back");
            check(
                st != null && st.addStarlight(1e9, true) == SorceryConfig.tableBuffer - 150 && t.starlight == 150,
                "it only takes what fits (a simulated top-up changes nothing)");
            // NBT.
            t.starlight = 123.5;
            NBTTagCompound tag = new NBTTagCompound();
            t.writeToNBT(tag);
            TileLuminousTable copy = new TileLuminousTable();
            copy.readFromNBT(tag);
            check(
                copy.starlight == 123.5 && copy.getStackInSlot(4) != null && copy.getStackInSlot(4).stackSize == 1,
                "starlight and the grid survive saving");
            check(
                t.comparator() == (int) Math.floor(123.5 * 15 / SorceryConfig.tableBuffer),
                "a comparator reads its starlight");
            check(
                t.getAccessibleSlotsFromSide(0).length == 1 && t.canExtractItem(TileLuminousTable.OUTPUT, out, 0),
                "pipes take the output from below");
            check(
                t.getAccessibleSlotsFromSide(1).length == 9 && t.canInsertItem(1, new ItemStack(Items.paper), 1)
                    && t.canInsertItem(4, ItemComponent.make(ItemComponent.AQUAMARINE, 1), 2),
                "pipes from the top or sides may top up cells that hold the same item");
            check(
                !t.canInsertItem(0, new ItemStack(Items.paper), 1) && !t.canInsertItem(1, new ItemStack(Items.stick), 1)
                    && !t.canInsertItem(1, new ItemStack(Items.paper), 0)
                    && !t.canInsertItem(TileLuminousTable.OUTPUT, out, 1),
                "but never fill an empty cell, put in another item, or insert from below or into the output");
        } finally {
            w.playerEntities.remove(crafter);
            w.setWorldTime(time);
            w.getWorldInfo()
                .setRaining(raining);
            w.getWorldInfo()
                .setThundering(thundering);
            for (int i = 0; i < t.getSizeInventory(); i++) t.setInventorySlotContents(i, null);
            w.setBlockToAir(x, y, z);
        }
    }

    static void putParchment(TileLuminousTable t, int sets) {
        for (int i = 0; i < 9; i++) t.setInventorySlotContents(i, null);
        t.setInventorySlotContents(1, new ItemStack(Items.paper, sets));
        t.setInventorySlotContents(3, new ItemStack(Items.paper, sets));
        t.setInventorySlotContents(5, new ItemStack(Items.paper, sets));
        t.setInventorySlotContents(7, new ItemStack(Items.paper, sets));
        t.setInventorySlotContents(4, ItemComponent.make(ItemComponent.AQUAMARINE, sets));
    }
}
