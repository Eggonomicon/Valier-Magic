package com.valier.magic.socket;

import java.util.List;

import net.minecraft.block.Block;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraftforge.event.world.BlockEvent;

/**
 * What a socketable does. Each hook gets the total {@code power} of every socketed item of its type in the host (see
 * {@link SocketPower}); a hook a type doesn't use is left as the default. Hooks run on the server only, from one core
 * event handler per event ({@link SocketEvents}); the host's sockets are read from a cache, not from NBT each call.
 */
public interface SocketEffect {

    /** Mining speed with the host in hand. Called every tick while mining: keep it cheap. */
    default float breakSpeed(EntityPlayer player, ItemStack host, Block block, int meta, float speed, double power) {
        return speed;
    }

    /** Drops of a block broken with the host in hand (change {@code event.drops} in place). */
    default void harvest(EntityPlayer player, ItemStack host, BlockEvent.HarvestDropsEvent event, double power) {}

    /** Damage dealt by the player with the host in hand; returns the new damage. */
    default float attack(EntityPlayer player, ItemStack host, EntityLivingBase target, float damage, double power) {
        return damage;
    }

    /** Damage taken by a player wearing the host; returns the new damage. */
    default float defend(EntityPlayer player, ItemStack host, DamageSource source, float damage, double power) {
        return damage;
    }

    /** The player right-clicks the air with the host in hand (server side; the Caster Orb fires here). */
    default void use(EntityPlayer player, ItemStack host, double power) {}

    /**
     * Once a second (server side) for the host in the player's hand ({@code worn} false) and each worn armour host
     * ({@code worn} true): lasting effects such as regeneration, speed, night vision or water breathing. Keep it cheap;
     * potion effects should last a little over a second so they don't flicker.
     */
    default void tick(EntityPlayer player, ItemStack host, boolean worn, double power) {}

    /** Multiplies the heat the host gains from use (Kindled crystals, the Hearthfire set). */
    default double heatMultiplier(ItemStack host, double power) {
        return 1.0;
    }

    /** Extra tooltip lines on the host for this socketable (after its name, tier and grade). */
    default void tooltip(ItemStack host, double power, List<String> lines) {}
}
