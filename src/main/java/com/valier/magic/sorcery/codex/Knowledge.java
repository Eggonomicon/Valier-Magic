package com.valier.magic.sorcery.codex;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;

import com.valier.magic.sorcery.ValierSorcery;

/**
 * What a player has learned, shown as open chapters in the Astral Tome. Kept in the player's persisted NBT (survives
 * death) under {@code ValierSorcery}, and sent to their client on login and on every change.
 * <p>
 * Will move into the Valier Magic core's codex once that exists; the NBT stays where it is.
 */
public final class Knowledge {

    private Knowledge() {}

    /** The chapters, in the order they open. */
    public enum Tier {

        /** Having the Astral Tome. */
        DISCOVERY,
        /** The first craft on a Luminous Crafting Table. */
        BASIC_CRAFT,
        /** Later slices. */
        ATTUNEMENT,
        CONSTELLATION,
        RADIANCE;

        public String unlocalizedName() {
            return "valiersorcery.tier." + name().toLowerCase();
        }
    }

    static final String KEY = "ValierSorcery";

    /** On the client: the player's own tier, from the last sync (-1 = nothing learned). */
    public static int clientTier = -1;

    private static NBTTagCompound data(EntityPlayer player) {
        NBTTagCompound persisted = player.getEntityData()
            .getCompoundTag(EntityPlayer.PERSISTED_NBT_TAG);
        if (!player.getEntityData()
            .hasKey(EntityPlayer.PERSISTED_NBT_TAG, 10)) {
            player.getEntityData()
                .setTag(EntityPlayer.PERSISTED_NBT_TAG, persisted);
        }
        NBTTagCompound mine = persisted.getCompoundTag(KEY);
        if (!persisted.hasKey(KEY, 10)) persisted.setTag(KEY, mine);
        return mine;
    }

    /** The highest tier the player has, or -1. Server side (or the client's own, from the sync). */
    public static int tier(EntityPlayer player) {
        if (player.worldObj != null && player.worldObj.isRemote) return clientTier;
        NBTTagCompound d = data(player);
        return d.hasKey("Tier") ? d.getInteger("Tier") : -1;
    }

    public static boolean has(EntityPlayer player, Tier tier) {
        return tier(player) >= tier.ordinal();
    }

    /**
     * Opens {@code tier} (and every chapter before it) for the player; tells them and their client. Returns whether it
     * was new. Server side only.
     */
    public static boolean grant(EntityPlayer player, Tier tier) {
        if (player.worldObj == null || player.worldObj.isRemote) return false;
        if (has(player, tier)) return false;
        data(player).setInteger("Tier", tier.ordinal());
        boolean connected = !(player instanceof EntityPlayerMP)
            || ((EntityPlayerMP) player).playerNetServerHandler != null;
        if (connected) player.addChatMessage(
            new ChatComponentTranslation(
                "valiersorcery.knowledge.gained",
                new ChatComponentTranslation(tier.unlocalizedName()))
                    .setChatStyle(new net.minecraft.util.ChatStyle().setColor(EnumChatFormatting.AQUA)));
        if (player instanceof EntityPlayerMP) sync((EntityPlayerMP) player);
        return true;
    }

    /** For the self-test and admins: forget everything. */
    public static void reset(EntityPlayer player) {
        data(player).removeTag("Tier");
        if (player instanceof EntityPlayerMP) sync((EntityPlayerMP) player);
    }

    public static void sync(EntityPlayerMP player) {
        if (player.playerNetServerHandler == null) return; // a self-test FakePlayer without a connection
        ValierSorcery.NET.sendTo(new KnowledgeMessage(tier(player)), player);
    }
}
