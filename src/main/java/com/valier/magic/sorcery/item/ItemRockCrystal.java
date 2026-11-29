package com.valier.magic.sorcery.item;

import java.util.List;
import java.util.Random;

import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;

import com.valier.magic.sorcery.SorceryItems;

/**
 * A Rock Crystal. Each one has its own properties in NBT ({@code Crystal: {Size, Purity, Cut}}):
 * <ul>
 * <li>Size 0..400: how much starlight it can carry;</li>
 * <li>Purity 0..100: how little it loses;</li>
 * <li>Cut 0..100: how well it is shaped (raised later on a grindstone).</li>
 * </ul>
 * A crystal without properties (from a machine or the creative menu) gets fresh random ones the first time it sits
 * in a player's inventory. Crystals don't stack: each is different.
 */
public class ItemRockCrystal extends Item {

    /**
     * The largest a crystal grows in the ground; a Crystal Growth Pool (LuV) grows it on to {@link #CULTIVATED_MAX}.
     */
    public static final int MAX_SIZE = 400, CULTIVATED_MAX = 800;

    public ItemRockCrystal() {
        setMaxStackSize(1);
        setUnlocalizedName("valiersorcery.rock_crystal");
        setTextureName("valiermagic:sorcery/rock_crystal");
        setCreativeTab(SorceryItems.TAB);
    }

    public static final class Props {

        public final int size, purity, cut;

        public Props(int size, int purity, int cut) {
            this.size = Math.max(0, Math.min(CULTIVATED_MAX, size));
            this.purity = Math.max(0, Math.min(100, purity));
            this.cut = Math.max(0, Math.min(100, cut));
        }

        /** Overall quality 0..1: size counts most, purity and cut scale it. */
        public double quality() {
            return size / (double) MAX_SIZE * (0.5 + purity / 200.0) * (0.75 + cut / 400.0);
        }
    }

    /** A freshly mined crystal: size 120..320, purity 25..85, uncut (0..15). */
    public static Props roll(Random rand) {
        return new Props(120 + rand.nextInt(201), 25 + rand.nextInt(61), rand.nextInt(16));
    }

    public static ItemStack rollNew(Random rand) {
        return withProps(new ItemStack(SorceryItems.rockCrystal), roll(rand));
    }

    public static Props get(ItemStack stack) {
        if (stack == null || !stack.hasTagCompound()
            || !stack.getTagCompound()
                .hasKey("Crystal", 10))
            return null;
        NBTTagCompound c = stack.getTagCompound()
            .getCompoundTag("Crystal");
        return new Props(c.getInteger("Size"), c.getInteger("Purity"), c.getInteger("Cut"));
    }

    public static ItemStack withProps(ItemStack stack, Props p) {
        if (!stack.hasTagCompound()) stack.setTagCompound(new NBTTagCompound());
        NBTTagCompound c = new NBTTagCompound();
        c.setInteger("Size", p.size);
        c.setInteger("Purity", p.purity);
        c.setInteger("Cut", p.cut);
        stack.getTagCompound()
            .setTag("Crystal", c);
        return stack;
    }

    @Override
    public void onUpdate(ItemStack stack, World world, Entity holder, int slot, boolean held) {
        if (!world.isRemote && get(stack) == null) withProps(stack, roll(world.rand));
    }

    @Override
    @SuppressWarnings({ "rawtypes", "unchecked" })
    public void addInformation(ItemStack stack, EntityPlayer player, List lines, boolean advanced) {
        Props p = get(stack);
        if (p == null) {
            lines.add(StatCollector.translateToLocal("valiersorcery.crystal.unexamined"));
            return;
        }
        lines.add(
            StatCollector.translateToLocalFormatted(
                "valiersorcery.crystal.size",
                p.size,
                p.size > MAX_SIZE ? CULTIVATED_MAX : MAX_SIZE));
        lines.add(StatCollector.translateToLocalFormatted("valiersorcery.crystal.purity", p.purity));
        lines.add(StatCollector.translateToLocalFormatted("valiersorcery.crystal.cut", p.cut));
    }
}
